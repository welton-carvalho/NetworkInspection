package io.github.welton_carvalho.networkinspection.inspector.internal.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import io.github.welton_carvalho.networkinspection.inspector.NetworkInspectorTheme
import io.github.welton_carvalho.networkinspection.inspector.R
import io.github.welton_carvalho.networkinspection.inspector.internal.body.displayRanges
import kotlinx.coroutines.launch

@Composable
internal fun NetworkInspectorDetail(
    log: NetworkInspectorLogDetailUiModel,
    onUserIntent: (NetworkInspectorUserIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val clipboard = LocalClipboard.current
    val coroutineScope = rememberCoroutineScope()
    val clipLabel = stringResource(R.string.netinspect_app_label)
    val spacing = NetworkInspectorTheme.spacing
    val colors = NetworkInspectorTheme.colors
    val chunkedSections = remember(log.sections) {
        log.sections.map { section -> section to section.content.displayRanges() }
    }

    fun copyToClipboard(content: String) {
        coroutineScope.launch {
            // Very large clips can exceed the binder transaction limit.
            runCatching { clipboard.setClipEntry(ClipEntry(sensitiveClipData(clipLabel, content))) }
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.l)
            .padding(top = spacing.s),
    ) {
        DetailHeader(onCurlCopied = { copyToClipboard(log.curlCommand) }, onUserIntent = onUserIntent)
        LazyColumn(modifier = Modifier.fillMaxWidth()) {
            item(key = "summary") {
                DetailSummary(log = log, onUrlCopied = { copyToClipboard(log.url) })
            }
            chunkedSections.forEach { (section, ranges) ->
                item(key = "${section.kind.name}-header") {
                    SectionHeader(kind = section.kind, onCopy = { copyToClipboard(section.content) })
                }
                items(count = ranges.size, key = { index -> "${section.kind.name}-$index" }) { index ->
                    Text(
                        text = section.content.substring(ranges[index]),
                        style = NetworkInspectorTheme.typography.code,
                        color = if (section.kind == NetworkInspectorLogSectionKind.ERROR) {
                            colors.error
                        } else {
                            colors.onCodeBackground
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(colors.codeBackground)
                            .padding(horizontal = spacing.s),
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailHeader(onCurlCopied: () -> Unit, onUserIntent: (NetworkInspectorUserIntent) -> Unit) {
    val colors = NetworkInspectorTheme.colors
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(
            onClick = { onUserIntent(NetworkInspectorUserIntent.DetailDismissed) },
            modifier = Modifier.testTag(TestTags.DETAIL_BACK),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.netinspect_detail_back),
                tint = colors.onBackground,
            )
        }
        Text(
            text = stringResource(R.string.netinspect_detail_title),
            style = NetworkInspectorTheme.typography.title,
            color = colors.onBackground,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onCurlCopied, modifier = Modifier.testTag(TestTags.DETAIL_CURL)) {
            Icon(
                painter = painterResource(R.drawable.netinspect_ic_terminal),
                contentDescription = stringResource(R.string.netinspect_detail_copy_curl),
                tint = colors.primary,
            )
        }
    }
}

@Composable
private fun DetailSummary(log: NetworkInspectorLogDetailUiModel, onUrlCopied: () -> Unit) {
    val colors = NetworkInspectorTheme.colors
    val typography = NetworkInspectorTheme.typography
    val spacing = NetworkInspectorTheme.spacing
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.spacedBy(spacing.s)) {
            Text(
                text = stringResource(R.string.netinspect_method, log.method),
                style = typography.subtitle,
                color = colors.onBackground,
            )
            Text(
                text = log.statusCode ?: stringResource(
                    if (log.statusKind == NetworkInspectorStatusKind.FAILURE) {
                        R.string.netinspect_status_failed
                    } else {
                        R.string.netinspect_status_pending
                    },
                ),
                style = typography.subtitle,
                color = statusColorOf(log.statusKind),
            )
            Text(
                text = stringResource(R.string.netinspect_duration, log.durationMs),
                style = typography.label,
                color = colors.onBackground,
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = log.url,
                style = typography.code,
                color = colors.onBackground,
                modifier = Modifier.weight(1f),
            )
            CopyButton(
                description = stringResource(
                    R.string.netinspect_detail_copy,
                    stringResource(R.string.netinspect_detail_url),
                ),
                tag = TestTags.DETAIL_COPY_URL,
                onClick = onUrlCopied,
            )
        }
    }
}

@Composable
private fun SectionHeader(kind: NetworkInspectorLogSectionKind, onCopy: () -> Unit) {
    val title = stringResource(kind.titleRes())
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = NetworkInspectorTheme.spacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = NetworkInspectorTheme.typography.subtitle,
            color = NetworkInspectorTheme.colors.onBackground,
            modifier = Modifier.weight(1f),
        )
        CopyButton(
            description = stringResource(R.string.netinspect_detail_copy, title),
            tag = TestTags.DETAIL_COPY,
            onClick = onCopy,
        )
    }
}

@Composable
private fun CopyButton(description: String, tag: String, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.testTag(tag)) {
        Icon(
            painter = painterResource(R.drawable.netinspect_ic_copy),
            contentDescription = description,
            tint = NetworkInspectorTheme.colors.primary,
        )
    }
}

@StringRes
private fun NetworkInspectorLogSectionKind.titleRes(): Int = when (this) {
    NetworkInspectorLogSectionKind.REQUEST_HEADERS -> R.string.netinspect_request_headers
    NetworkInspectorLogSectionKind.REQUEST_BODY -> R.string.netinspect_request_body
    NetworkInspectorLogSectionKind.RESPONSE_HEADERS -> R.string.netinspect_response_headers
    NetworkInspectorLogSectionKind.RESPONSE_BODY -> R.string.netinspect_response_body
    NetworkInspectorLogSectionKind.ERROR -> R.string.netinspect_error
}
