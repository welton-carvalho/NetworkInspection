package io.github.welton_carvalho.networkinspection.inspector

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.welton_carvalho.networkinspection.inspector.internal.InspectorRuntime
import io.github.welton_carvalho.networkinspection.inspector.internal.ui.NetworkInspectorDraggableArea
import io.github.welton_carvalho.networkinspection.inspector.internal.ui.NetworkInspectorFab
import io.github.welton_carvalho.networkinspection.inspector.internal.ui.NetworkInspectorSheet
import io.github.welton_carvalho.networkinspection.inspector.internal.ui.NetworkInspectorUiState
import io.github.welton_carvalho.networkinspection.inspector.internal.ui.NetworkInspectorUserIntent
import io.github.welton_carvalho.networkinspection.inspector.internal.ui.NetworkInspectorViewModel

/**
 * Optional floating, draggable button that opens the inspector in a bottom sheet.
 * Place it above the app content. Renders nothing when the inspector is disabled.
 *
 * @param fabSize size of the button, see [NetworkInspectorFabSize].
 * @param fabIcon replaces the default icon. It is laid out in a box of [NetworkInspectorFabSize.icon] and
 * inherits the button content color.
 */
@Composable
public fun NetworkInspectorOverlay(
    modifier: Modifier = Modifier,
    alignment: Alignment = Alignment.CenterStart,
    theme: NetworkInspectorThemeConfig = NetworkInspector.themeConfig,
    fabSize: NetworkInspectorFabSize = NetworkInspectorFabSize.Default,
    fabIcon: (@Composable () -> Unit)? = null,
) {
    val config by InspectorRuntime.config.collectAsStateWithLifecycle()
    if (!config.enabled) return

    val viewModel = viewModel<NetworkInspectorViewModel>(factory = NetworkInspectorViewModel.Factory)
    val state by viewModel.state.collectAsStateWithLifecycle()

    NetworkInspectorTheme(theme) {
        NetworkInspectorDraggableArea(modifier = modifier, alignment = alignment) {
            NetworkInspectorFab(
                onClick = { viewModel.onUserIntent(NetworkInspectorUserIntent.InspectorOpened) },
                size = fabSize,
                icon = fabIcon,
            )
        }

        if (state != NetworkInspectorUiState.Closed) {
            NetworkInspectorSheet(
                state = state,
                onUserIntent = viewModel::onUserIntent,
                onDismiss = { viewModel.onUserIntent(NetworkInspectorUserIntent.InspectorDismissed) },
            )
        }
    }
}
