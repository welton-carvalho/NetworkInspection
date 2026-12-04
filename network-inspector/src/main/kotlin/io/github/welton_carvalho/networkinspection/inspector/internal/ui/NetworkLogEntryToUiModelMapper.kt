package io.github.welton_carvalho.networkinspection.inspector.internal.ui

import io.github.welton_carvalho.networkinspection.inspector.internal.data.NetworkLogEntry
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList

private val SUCCESS_RANGE = 200..299

internal fun NetworkLogEntry.statusKind(): NetworkInspectorStatusKind = when {
    error != null -> NetworkInspectorStatusKind.FAILURE
    statusCode == null -> NetworkInspectorStatusKind.PENDING
    statusCode in SUCCESS_RANGE -> NetworkInspectorStatusKind.SUCCESS
    else -> NetworkInspectorStatusKind.FAILURE
}

internal class NetworkLogEntryToUiModelMapper(
    private val curlCommandBuilder: CurlCommandBuilder,
) {

    fun map(entry: NetworkLogEntry): NetworkInspectorLogUiModel = NetworkInspectorLogUiModel(
        id = entry.id,
        method = entry.method,
        url = entry.url,
        statusCode = entry.statusCode?.toString(),
        statusKind = entry.statusKind(),
        durationMs = entry.durationMs,
    )

    fun mapDetail(entry: NetworkLogEntry): NetworkInspectorLogDetailUiModel = NetworkInspectorLogDetailUiModel(
        id = entry.id,
        method = entry.method,
        url = entry.url,
        statusCode = entry.statusCode?.toString(),
        statusKind = entry.statusKind(),
        durationMs = entry.durationMs,
        curlCommand = curlCommandBuilder.build(entry),
        sections = entry.sections(),
    )

    private fun NetworkLogEntry.sections(): ImmutableList<NetworkInspectorLogSectionUiModel> = listOfNotNull(
        section(NetworkInspectorLogSectionKind.REQUEST_HEADERS, requestHeaders.toDisplayText()),
        section(NetworkInspectorLogSectionKind.REQUEST_BODY, requestBody),
        section(NetworkInspectorLogSectionKind.RESPONSE_HEADERS, responseHeaders.toDisplayText()),
        section(NetworkInspectorLogSectionKind.RESPONSE_BODY, responseBody),
        section(NetworkInspectorLogSectionKind.ERROR, error),
    ).toImmutableList()

    private fun section(kind: NetworkInspectorLogSectionKind, content: String?): NetworkInspectorLogSectionUiModel? =
        content?.takeIf { it.isNotBlank() }?.let { NetworkInspectorLogSectionUiModel(kind = kind, content = it) }

    private fun Map<String, String>.toDisplayText(): String =
        entries.joinToString("\n") { (name, value) -> "$name: $value" }
}
