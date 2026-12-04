package io.github.welton_carvalho.networkinspection.inspector.internal.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import io.github.welton_carvalho.networkinspection.inspector.NetworkInspectorTheme
import io.github.welton_carvalho.networkinspection.inspector.R
import kotlinx.collections.immutable.ImmutableList

@Composable
internal fun NetworkInspectorContent(
    state: NetworkInspectorUiState,
    onUserIntent: (NetworkInspectorUserIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    when (state) {
        NetworkInspectorUiState.Closed -> Unit
        NetworkInspectorUiState.Empty -> NetworkInspectorEmpty(onUserIntent, modifier)
        is NetworkInspectorUiState.Detail -> NetworkInspectorDetail(state.log, onUserIntent, modifier)
        is NetworkInspectorUiState.Success ->
            NetworkInspectorList(state.logs, state.searchQuery, onUserIntent, modifier)
    }
}

@Composable
private fun NetworkInspectorEmpty(onUserIntent: (NetworkInspectorUserIntent) -> Unit, modifier: Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(NetworkInspectorTheme.spacing.l),
    ) {
        NetworkInspectorHeader(logCount = 0, onUserIntent = onUserIntent)
        EmptyMessage(text = stringResource(R.string.netinspect_empty), tag = TestTags.EMPTY)
    }
}

@Composable
internal fun NetworkInspectorList(
    logs: ImmutableList<NetworkInspectorLogUiModel>,
    searchQuery: String,
    onUserIntent: (NetworkInspectorUserIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = NetworkInspectorTheme.spacing
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.l)
            .padding(top = spacing.l),
    ) {
        NetworkInspectorHeader(logCount = logs.size, onUserIntent = onUserIntent)
        Spacer(modifier = Modifier.height(spacing.m))
        NetworkInspectorSearchField(query = searchQuery, onUserIntent = onUserIntent)
        Spacer(modifier = Modifier.height(spacing.m))
        if (logs.isEmpty()) {
            EmptyMessage(text = stringResource(R.string.netinspect_search_empty), tag = TestTags.SEARCH_EMPTY)
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(spacing.s),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .testTag(TestTags.LIST),
            ) {
                items(items = logs, key = { log -> log.id }) { log ->
                    NetworkInspectorLogItem(log = log, onUserIntent = onUserIntent)
                }
            }
        }
    }
}

@Composable
private fun EmptyMessage(text: String, tag: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = NetworkInspectorTheme.spacing.xl),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = NetworkInspectorTheme.typography.body,
            color = NetworkInspectorTheme.colors.onBackground,
            textAlign = TextAlign.Center,
            modifier = Modifier.testTag(tag),
        )
    }
}
