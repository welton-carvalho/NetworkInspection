package io.github.welton_carvalho.networkinspection.inspector.internal.ui

import android.content.res.Configuration
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import io.github.welton_carvalho.networkinspection.inspector.NetworkInspectorTheme
import io.github.welton_carvalho.networkinspection.inspector.NetworkInspectorThemeConfig
import kotlinx.collections.immutable.persistentListOf

private val successLog = NetworkInspectorLogUiModel(
    id = "success",
    method = "GET",
    url = "https://api.example.com/items?page=1",
    statusCode = "200",
    statusKind = NetworkInspectorStatusKind.SUCCESS,
    durationMs = 132L,
)

private val failureLog = successLog.copy(
    id = "failure",
    method = "POST",
    statusCode = null,
    statusKind = NetworkInspectorStatusKind.FAILURE,
)

private val detailLog = NetworkInspectorLogDetailUiModel(
    id = "success",
    method = "GET",
    url = successLog.url,
    statusCode = "200",
    statusKind = NetworkInspectorStatusKind.SUCCESS,
    durationMs = 132L,
    curlCommand = "curl -X GET '${successLog.url}'",
    sections = persistentListOf(
        NetworkInspectorLogSectionUiModel(NetworkInspectorLogSectionKind.REQUEST_HEADERS, "Accept: application/json"),
        NetworkInspectorLogSectionUiModel(NetworkInspectorLogSectionKind.RESPONSE_BODY, """{"items":[{"id":"1"}]}"""),
    ),
)

@Composable
private fun PreviewContent(state: NetworkInspectorUiState) {
    NetworkInspectorTheme(NetworkInspectorThemeConfig()) {
        Surface(color = NetworkInspectorTheme.colors.background) {
            NetworkInspectorContent(state = state, onUserIntent = {})
        }
    }
}

@Preview(name = "List - light")
@Preview(name = "List - dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ListPreview() {
    PreviewContent(NetworkInspectorUiState.Success(persistentListOf(successLog, failureLog)))
}

@Preview
@Composable
private fun EmptyPreview() {
    PreviewContent(NetworkInspectorUiState.Empty)
}

@Preview
@Composable
private fun DetailPreview() {
    PreviewContent(NetworkInspectorUiState.Detail(detailLog))
}
