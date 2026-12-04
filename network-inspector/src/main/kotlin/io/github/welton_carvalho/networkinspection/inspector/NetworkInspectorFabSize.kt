package io.github.welton_carvalho.networkinspection.inspector

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Size of the floating button of [NetworkInspectorOverlay]. Use one of the presets or any custom size.
 * The touch target is never smaller than the platform minimum (48dp), even when the button looks smaller.
 *
 * @property container side of the visible button.
 * @property icon side of the icon inside it.
 */
@Immutable
public data class NetworkInspectorFabSize(val container: Dp, val icon: Dp) {
    public companion object {
        public val ExtraSmall: NetworkInspectorFabSize = NetworkInspectorFabSize(container = 32.dp, icon = 18.dp)
        public val Small: NetworkInspectorFabSize = NetworkInspectorFabSize(container = 40.dp, icon = 24.dp)
        public val Medium: NetworkInspectorFabSize = NetworkInspectorFabSize(container = 56.dp, icon = 24.dp)
        public val Large: NetworkInspectorFabSize = NetworkInspectorFabSize(container = 80.dp, icon = 32.dp)
        public val Default: NetworkInspectorFabSize = Small
    }
}
