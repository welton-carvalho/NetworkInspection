package io.github.welton_carvalho.networkinspection.inspector.internal.urlconnection

import io.github.welton_carvalho.networkinspection.inspector.internal.body.NetworkBodyDecoder
import io.github.welton_carvalho.networkinspection.inspector.internal.data.NetworkLogEntry
import io.github.welton_carvalho.networkinspection.inspector.internal.data.NetworkLogRepository
import java.net.URL
import java.util.concurrent.TimeUnit

/**
 * Accumulates one connection. Nothing is published until the connection is actually used, and no
 * method ever throws.
 */
internal class UrlConnectionRecorder(
    private val repository: NetworkLogRepository,
    val maxBodyBytes: Long,
    url: URL,
) {

    private val lock = Any()
    private var entry = NetworkLogEntry(url = url.toString(), method = "GET")
    private var startNanos = 0L
    private var published = false

    var isResponseRecorded: Boolean = false
        private set

    fun onMethod(method: String) = edit { it.copy(method = method) }

    fun onSetRequestHeader(key: String, value: String?) = edit {
        val others = it.requestHeaders.filterKeys { name -> !name.equals(key, ignoreCase = true) }
        it.copy(requestHeaders = if (value == null) others else others + (key to value))
    }

    fun onAddRequestHeader(key: String, value: String) = edit {
        val existing = it.requestHeaders.keys.firstOrNull { name -> name.equals(key, ignoreCase = true) }
        val name = existing ?: key
        val joined = it.requestHeaders[name]?.let { current -> "$current, $value" } ?: value
        it.copy(requestHeaders = it.requestHeaders + (name to joined))
    }

    /** Publishes the request, once. */
    fun onStarted() {
        synchronized(lock) {
            if (!published) publish { it }
        }
    }

    fun onRequestBody(body: ByteArray) = publish {
        it.copy(requestBody = NetworkBodyDecoder.decode(body, it.requestHeaders, maxBodyBytes))
    }

    fun onResponse(statusCode: Int, headers: Map<String, List<String>>) {
        synchronized(lock) {
            if (isResponseRecorded || statusCode <= 0) return
            isResponseRecorded = true
            publish {
                it.copy(
                    statusCode = statusCode,
                    responseHeaders = headers.mapValues { (_, values) -> values.joinToString(", ") },
                    durationMs = elapsedMs(),
                )
            }
        }
    }

    fun onResponseBody(body: ByteArray) = publish {
        it.copy(
            responseBody = NetworkBodyDecoder.decode(body, it.responseHeaders, maxBodyBytes) ?: it.responseBody,
            durationMs = elapsedMs(),
            isCompleted = true,
        )
    }

    fun onResponseBodySkipped(marker: String) = publish {
        it.copy(responseBody = marker, durationMs = elapsedMs(), isCompleted = true)
    }

    fun onError(error: Throwable) = publish {
        it.copy(error = error.localizedMessage ?: error.toString(), durationMs = elapsedMs(), isCompleted = true)
    }

    /** Completes a published request; a connection that was never used stays unpublished. */
    fun onFinished() {
        synchronized(lock) {
            if (published && !entry.isCompleted) {
                publish { it.copy(durationMs = elapsedMs(), isCompleted = true) }
            }
        }
    }

    private fun elapsedMs(): Long = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNanos)

    private fun edit(transform: (NetworkLogEntry) -> NetworkLogEntry) {
        runCatching { synchronized(lock) { entry = transform(entry) } }
    }

    private fun publish(transform: (NetworkLogEntry) -> NetworkLogEntry) {
        runCatching {
            synchronized(lock) {
                if (published) {
                    entry = transform(entry)
                    repository.update(entry)
                } else {
                    startNanos = System.nanoTime()
                    entry = transform(entry.copy(startTimeMs = System.currentTimeMillis()))
                    published = true
                    repository.add(entry)
                }
            }
        }
    }
}
