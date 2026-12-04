package io.github.welton_carvalho.networkinspection.inspector.internal.data

import io.github.welton_carvalho.networkinspection.inspector.NetworkInspectorConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

internal interface NetworkLogRepository {

    /** Newest request first. */
    val logs: StateFlow<List<NetworkLogEntry>>

    /** Registers a new request. */
    fun add(entry: NetworkLogEntry)

    /** Replaces a registered request. Ignored if it was evicted or cleared in the meantime. */
    fun update(entry: NetworkLogEntry)

    fun clear()
}

/** Single point where redaction is applied, so that what it masks is never stored. */
internal class InMemoryNetworkLogRepository(
    private val config: () -> NetworkInspectorConfig,
) : NetworkLogRepository {

    private val mutableLogs = MutableStateFlow<List<NetworkLogEntry>>(emptyList())

    override val logs: StateFlow<List<NetworkLogEntry>> = mutableLogs.asStateFlow()

    override fun add(entry: NetworkLogEntry) {
        val config = config()
        val redacted = entry.redacted(config)
        mutableLogs.update { current ->
            (listOf(redacted) + current.filterNot { it.id == redacted.id }).trimmed(config, redacted.id)
        }
    }

    override fun update(entry: NetworkLogEntry) {
        val config = config()
        val redacted = entry.redacted(config)
        mutableLogs.update { current ->
            val index = current.indexOfFirst { it.id == redacted.id }
            if (index < 0) {
                current
            } else {
                current.toMutableList().also { it[index] = redacted }.trimmed(config, redacted.id)
            }
        }
    }

    override fun clear() {
        mutableLogs.value = emptyList()
    }

    /** Evicts the oldest entries (never [keptId]) until both the count and the memory budget fit. */
    private fun List<NetworkLogEntry>.trimmed(
        config: NetworkInspectorConfig,
        keptId: String,
    ): List<NetworkLogEntry> {
        var count = size
        var bytes = sumOf { it.bodyBytes() }
        if (count <= config.maxEntries && bytes <= config.maxTotalBodyBytes) return this
        val result = toMutableList()
        var index = result.lastIndex
        while (index >= 0 && count > 1 && (count > config.maxEntries || bytes > config.maxTotalBodyBytes)) {
            if (result[index].id != keptId) {
                bytes -= result.removeAt(index).bodyBytes()
                count--
            }
            index--
        }
        return result
    }

    private fun NetworkLogEntry.bodyBytes(): Long =
        ((requestBody?.length ?: 0) + (responseBody?.length ?: 0)).toLong() * Char.SIZE_BYTES

    /** Fails closed: if redaction itself fails, the content is dropped instead of stored in clear. */
    private fun NetworkLogEntry.redacted(config: NetworkInspectorConfig): NetworkLogEntry =
        runCatching { Redactor(config).redact(this) }.getOrElse {
            NetworkLogEntry(
                id = id,
                url = config.redactionMask,
                method = method,
                startTimeMs = startTimeMs,
                durationMs = durationMs,
                statusCode = statusCode,
                isCompleted = isCompleted,
            )
        }
}
