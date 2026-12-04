package io.github.welton_carvalho.networkinspection.inspector

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Colors used by the inspector UI. Start from [light] or [dark] and override with `copy()`. */
@Immutable
public data class NetworkInspectorColors(
    val primary: Color,
    val onPrimary: Color,
    val background: Color,
    val onBackground: Color,
    val surface: Color,
    val onSurface: Color,
    val surfaceVariant: Color,
    val onSurfaceVariant: Color,
    val outline: Color,
    val success: Color,
    val pending: Color,
    val failure: Color,
    val error: Color,
    val onError: Color,
    val codeBackground: Color,
    val onCodeBackground: Color,
) {
    public companion object {
        public fun light(): NetworkInspectorColors = NetworkInspectorColors(
            primary = Color(0xFF2F5BD3),
            onPrimary = Color(0xFFFFFFFF),
            background = Color(0xFFFBFBFE),
            onBackground = Color(0xFF1A1C22),
            surface = Color(0xFFFFFFFF),
            onSurface = Color(0xFF1A1C22),
            surfaceVariant = Color(0xFFEDEFF5),
            onSurfaceVariant = Color(0xFF454954),
            outline = Color(0xFF767B88),
            success = Color(0xFF1B7F3B),
            pending = Color(0xFF8A5A00),
            failure = Color(0xFFBA1A1A),
            error = Color(0xFFBA1A1A),
            onError = Color(0xFFFFFFFF),
            codeBackground = Color(0xFFF1F3F8),
            onCodeBackground = Color(0xFF23262E),
        )

        public fun dark(): NetworkInspectorColors = NetworkInspectorColors(
            primary = Color(0xFFB3C5FF),
            onPrimary = Color(0xFF05297A),
            background = Color(0xFF111318),
            onBackground = Color(0xFFE3E2E9),
            surface = Color(0xFF191B21),
            onSurface = Color(0xFFE3E2E9),
            surfaceVariant = Color(0xFF282A31),
            onSurfaceVariant = Color(0xFFC4C6D2),
            outline = Color(0xFF8E909B),
            success = Color(0xFF6FDB8B),
            pending = Color(0xFFF5BD5C),
            failure = Color(0xFFFFB4AB),
            error = Color(0xFFFFB4AB),
            onError = Color(0xFF690005),
            codeBackground = Color(0xFF0B0D11),
            onCodeBackground = Color(0xFFD6D8E0),
        )
    }
}

/** Text styles used by the inspector UI. */
@Immutable
public data class NetworkInspectorTypography(
    val title: TextStyle,
    val subtitle: TextStyle,
    val body: TextStyle,
    val label: TextStyle,
    val code: TextStyle,
) {
    public companion object {
        public fun default(): NetworkInspectorTypography = NetworkInspectorTypography(
            title = TextStyle(fontSize = 18.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold),
            subtitle = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold),
            body = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
            label = TextStyle(fontSize = 12.sp, lineHeight = 16.sp),
            code = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontFamily = FontFamily.Monospace),
        )
    }
}

/** Shapes used by the inspector UI. M3 components only inherit them when they are corner based. */
@Immutable
public data class NetworkInspectorShapes(
    val small: Shape,
    val medium: Shape,
    val large: Shape,
) {
    public companion object {
        public fun default(): NetworkInspectorShapes = NetworkInspectorShapes(
            small = RoundedCornerShape(6.dp),
            medium = RoundedCornerShape(12.dp),
            large = RoundedCornerShape(16.dp),
        )
    }
}

/** Spacing scale used by the inspector UI. */
@Immutable
public data class NetworkInspectorSpacing(
    val xs: Dp,
    val s: Dp,
    val m: Dp,
    val l: Dp,
    val xl: Dp,
) {
    public companion object {
        public fun default(): NetworkInspectorSpacing =
            NetworkInspectorSpacing(xs = 4.dp, s = 8.dp, m = 12.dp, l = 16.dp, xl = 32.dp)
    }
}

/** Light/dark selection of the inspector UI. */
public enum class NetworkInspectorDarkMode { System, Light, Dark }

/**
 * Theme of the inspector UI.
 *
 * @property useDynamicColor uses Material You colors on API 31+ (status colors are still taken from the tokens).
 * @property wrapper composes around the inspector content, inside the inspector theme, so the host app
 * can apply its own theme or call [NetworkInspectorTheme] again with tokens derived from it.
 */
@Immutable
public data class NetworkInspectorThemeConfig(
    val lightColors: NetworkInspectorColors = NetworkInspectorColors.light(),
    val darkColors: NetworkInspectorColors = NetworkInspectorColors.dark(),
    val typography: NetworkInspectorTypography = NetworkInspectorTypography.default(),
    val shapes: NetworkInspectorShapes = NetworkInspectorShapes.default(),
    val spacing: NetworkInspectorSpacing = NetworkInspectorSpacing.default(),
    val darkMode: NetworkInspectorDarkMode = NetworkInspectorDarkMode.System,
    val useDynamicColor: Boolean = false,
    val wrapper: (@Composable (content: @Composable () -> Unit) -> Unit)? = null,
)
