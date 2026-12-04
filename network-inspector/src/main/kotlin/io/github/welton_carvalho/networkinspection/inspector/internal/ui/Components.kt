package io.github.welton_carvalho.networkinspection.inspector.internal.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import io.github.welton_carvalho.networkinspection.inspector.NetworkInspectorFabSize
import io.github.welton_carvalho.networkinspection.inspector.NetworkInspectorTheme
import io.github.welton_carvalho.networkinspection.inspector.R

@Composable
internal fun NetworkInspectorFab(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: NetworkInspectorFabSize = NetworkInspectorFabSize.Default,
    icon: (@Composable () -> Unit)? = null,
) {
    // Described on the button itself so that any custom icon stays accessible.
    val description = stringResource(R.string.netinspect_fab_content_description)
    FloatingActionButton(
        onClick = onClick,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(size.container)
            .testTag(TestTags.FAB)
            .semantics { contentDescription = description },
        shape = NetworkInspectorTheme.shapes.large,
        containerColor = NetworkInspectorTheme.colors.primary,
        contentColor = NetworkInspectorTheme.colors.onPrimary,
    ) {
        Box(modifier = Modifier.size(size.icon), contentAlignment = Alignment.Center, propagateMinConstraints = true) {
            if (icon != null) {
                icon()
            } else {
                Icon(painter = painterResource(R.drawable.ic_inspect), contentDescription = null)
            }
        }
    }
}

@Composable
internal fun NetworkInspectorHeader(logCount: Int, onUserIntent: (NetworkInspectorUserIntent) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.netinspect_title, logCount),
            style = NetworkInspectorTheme.typography.title,
            color = NetworkInspectorTheme.colors.onBackground,
            modifier = Modifier.weight(1f),
        )
        TextButton(
            onClick = { onUserIntent(NetworkInspectorUserIntent.LogsCleared) },
            modifier = Modifier.testTag(TestTags.CLEAR),
        ) {
            Text(
                text = stringResource(R.string.netinspect_clear),
                style = NetworkInspectorTheme.typography.subtitle,
                color = NetworkInspectorTheme.colors.error,
            )
        }
    }
}

@Composable
internal fun statusColorOf(statusKind: NetworkInspectorStatusKind): Color = when (statusKind) {
    NetworkInspectorStatusKind.SUCCESS -> NetworkInspectorTheme.colors.success
    NetworkInspectorStatusKind.FAILURE -> NetworkInspectorTheme.colors.failure
    NetworkInspectorStatusKind.PENDING -> NetworkInspectorTheme.colors.pending
}

@Composable
internal fun NetworkInspectorLogItem(
    log: NetworkInspectorLogUiModel,
    onUserIntent: (NetworkInspectorUserIntent) -> Unit,
) {
    val colors = NetworkInspectorTheme.colors
    val spacing = NetworkInspectorTheme.spacing
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(TestTags.LOG),
        shape = NetworkInspectorTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = colors.surfaceVariant, contentColor = colors.onSurfaceVariant),
    ) {
        Row(
            modifier = Modifier
                .clickable { onUserIntent(NetworkInspectorUserIntent.LogSelected(log.id)) }
                .padding(spacing.m),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                Row(horizontalArrangement = Arrangement.spacedBy(spacing.s)) {
                    Text(
                        text = stringResource(R.string.netinspect_method, log.method),
                        style = NetworkInspectorTheme.typography.subtitle,
                    )
                    Text(
                        text = log.statusCode ?: stringResource(
                            if (log.statusKind == NetworkInspectorStatusKind.FAILURE) {
                                R.string.netinspect_status_failed
                            } else {
                                R.string.netinspect_status_pending
                            },
                        ),
                        style = NetworkInspectorTheme.typography.subtitle,
                        color = statusColorOf(log.statusKind),
                    )
                    Text(
                        text = stringResource(R.string.netinspect_duration, log.durationMs),
                        style = NetworkInspectorTheme.typography.label,
                    )
                }
                Text(
                    text = log.url,
                    style = NetworkInspectorTheme.typography.label,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = colors.outline,
            )
        }
    }
}

@Composable
internal fun NetworkInspectorSearchField(query: String, onUserIntent: (NetworkInspectorUserIntent) -> Unit) {
    val colors = NetworkInspectorTheme.colors
    val spacing = NetworkInspectorTheme.spacing
    val textStyle = NetworkInspectorTheme.typography.body.copy(color = colors.onSurfaceVariant)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(color = colors.surfaceVariant, shape = NetworkInspectorTheme.shapes.small)
            .padding(horizontal = spacing.m, vertical = spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.s),
    ) {
        Icon(imageVector = Icons.Filled.Search, contentDescription = null, tint = colors.onSurfaceVariant)
        BasicTextField(
            value = query,
            onValueChange = { onUserIntent(NetworkInspectorUserIntent.SearchQueryChanged(it)) },
            singleLine = true,
            textStyle = textStyle,
            cursorBrush = SolidColor(colors.primary),
            modifier = Modifier
                .weight(1f)
                .padding(vertical = spacing.m)
                .testTag(TestTags.SEARCH),
            decorationBox = { innerTextField ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) {
                        Text(
                            text = stringResource(R.string.netinspect_search_placeholder),
                            style = textStyle,
                            color = colors.outline,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    innerTextField()
                }
            },
        )
        if (query.isNotEmpty()) {
            IconButton(
                onClick = { onUserIntent(NetworkInspectorUserIntent.SearchQueryChanged("")) },
                modifier = Modifier.testTag(TestTags.SEARCH_CLEAR),
            ) {
                Icon(
                    imageVector = Icons.Filled.Clear,
                    contentDescription = stringResource(R.string.netinspect_search_clear),
                    tint = colors.onSurfaceVariant,
                )
            }
        }
    }
}
