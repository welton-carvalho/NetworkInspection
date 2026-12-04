package io.github.welton_carvalho.networkinspection.inspector.internal.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.window.SecureFlagPolicy
import io.github.welton_carvalho.networkinspection.inspector.NetworkInspectorTheme
import io.github.welton_carvalho.networkinspection.inspector.internal.InspectorRuntime

private const val MIN_HEIGHT_FRACTION = 0.5f
private const val MAX_HEIGHT_FRACTION = 0.9f

/** Bottom sheet with the captured traffic, shared by the overlay and the inspector activity. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NetworkInspectorSheet(
    state: NetworkInspectorUiState,
    onUserIntent: (NetworkInspectorUserIntent) -> Unit,
    onDismiss: () -> Unit,
) {
    // The sheet follows its content, between half and almost the whole window.
    val windowHeight = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() }

    val config by InspectorRuntime.config.collectAsState()
    val securePolicy = if (config.secureScreen) SecureFlagPolicy.SecureOn else SecureFlagPolicy.Inherit

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = NetworkInspectorTheme.colors.background,
        contentColor = NetworkInspectorTheme.colors.onBackground,
        properties = ModalBottomSheetProperties(securePolicy = securePolicy),
    ) {
        BackHandler(enabled = state is NetworkInspectorUiState.Detail) {
            onUserIntent(NetworkInspectorUserIntent.DetailDismissed)
        }
        NetworkInspectorContent(
            state = state,
            onUserIntent = onUserIntent,
            modifier = Modifier.heightIn(
                min = windowHeight * MIN_HEIGHT_FRACTION,
                max = windowHeight * MAX_HEIGHT_FRACTION,
            ),
        )
    }
}
