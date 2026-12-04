package io.github.welton_carvalho.networkinspection.inspector.internal.ui

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableList

internal enum class NetworkInspectorStatusKind { SUCCESS, FAILURE, PENDING }

internal enum class NetworkInspectorLogSectionKind {
    REQUEST_HEADERS,
    REQUEST_BODY,
    RESPONSE_HEADERS,
    RESPONSE_BODY,
    ERROR,
}

@Immutable
internal data class NetworkInspectorLogUiModel(
    val id: String,
    val method: String,
    val url: String,
    val statusCode: String?,
    val statusKind: NetworkInspectorStatusKind,
    val durationMs: Long,
)

@Immutable
internal data class NetworkInspectorLogSectionUiModel(
    val kind: NetworkInspectorLogSectionKind,
    val content: String,
)

@Immutable
internal data class NetworkInspectorLogDetailUiModel(
    val id: String,
    val method: String,
    val url: String,
    val statusCode: String?,
    val statusKind: NetworkInspectorStatusKind,
    val durationMs: Long,
    val curlCommand: String,
    val sections: ImmutableList<NetworkInspectorLogSectionUiModel>,
)

internal sealed interface NetworkInspectorUiState {

    data object Closed : NetworkInspectorUiState

    data object Empty : NetworkInspectorUiState

    @Immutable
    data class Success(
        val logs: ImmutableList<NetworkInspectorLogUiModel>,
        val searchQuery: String = "",
    ) : NetworkInspectorUiState

    @Immutable
    data class Detail(val log: NetworkInspectorLogDetailUiModel) : NetworkInspectorUiState
}

internal sealed interface NetworkInspectorUserIntent {
    data object InspectorOpened : NetworkInspectorUserIntent
    data object InspectorDismissed : NetworkInspectorUserIntent
    data object LogsCleared : NetworkInspectorUserIntent
    data class LogSelected(val id: String) : NetworkInspectorUserIntent
    data object DetailDismissed : NetworkInspectorUserIntent
    data class SearchQueryChanged(val query: String) : NetworkInspectorUserIntent
}
