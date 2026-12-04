package io.github.welton_carvalho.networkinspection.inspector

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext

private val LocalColors = staticCompositionLocalOf { NetworkInspectorColors.light() }
private val LocalTypography = staticCompositionLocalOf { NetworkInspectorTypography.default() }
private val LocalShapes = staticCompositionLocalOf { NetworkInspectorShapes.default() }
private val LocalSpacing = staticCompositionLocalOf { NetworkInspectorSpacing.default() }
private val LocalInsideWrapper = compositionLocalOf { false }

/** Access to the tokens of the current inspector theme. */
public object NetworkInspectorTheme {
    public val colors: NetworkInspectorColors
        @Composable @ReadOnlyComposable
        get() = LocalColors.current

    public val typography: NetworkInspectorTypography
        @Composable @ReadOnlyComposable
        get() = LocalTypography.current

    public val shapes: NetworkInspectorShapes
        @Composable @ReadOnlyComposable
        get() = LocalShapes.current

    public val spacing: NetworkInspectorSpacing
        @Composable @ReadOnlyComposable
        get() = LocalSpacing.current
}

/** Provides the inspector tokens and a matching [MaterialTheme] to [content]. */
@Composable
public fun NetworkInspectorTheme(
    config: NetworkInspectorThemeConfig = NetworkInspector.themeConfig,
    content: @Composable () -> Unit,
) {
    val isDark = when (config.darkMode) {
        NetworkInspectorDarkMode.System -> isSystemInDarkTheme()
        NetworkInspectorDarkMode.Light -> false
        NetworkInspectorDarkMode.Dark -> true
    }
    val tokens = if (isDark) config.darkColors else config.lightColors
    val colors = if (config.useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val context = LocalContext.current
        remember(context, isDark, tokens) {
            tokens.withDynamic(if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context))
        }
    } else {
        tokens
    }

    CompositionLocalProvider(
        LocalColors provides colors,
        LocalTypography provides config.typography,
        LocalShapes provides config.shapes,
        LocalSpacing provides config.spacing,
    ) {
        MaterialTheme(
            colorScheme = colors.toColorScheme(isDark),
            typography = config.typography.toMaterial(),
            shapes = config.shapes.toMaterial(),
        ) {
            val wrapper = config.wrapper
            // A wrapper may call this theme again: it must not be applied recursively.
            if (wrapper == null || LocalInsideWrapper.current) {
                content()
            } else {
                CompositionLocalProvider(LocalInsideWrapper provides true) { wrapper(content) }
            }
        }
    }
}

private fun NetworkInspectorColors.withDynamic(scheme: ColorScheme): NetworkInspectorColors = copy(
    primary = scheme.primary,
    onPrimary = scheme.onPrimary,
    background = scheme.background,
    onBackground = scheme.onBackground,
    surface = scheme.surface,
    onSurface = scheme.onSurface,
    surfaceVariant = scheme.surfaceVariant,
    onSurfaceVariant = scheme.onSurfaceVariant,
    outline = scheme.outline,
    codeBackground = scheme.surfaceVariant,
    onCodeBackground = scheme.onSurfaceVariant,
)

private fun NetworkInspectorColors.toColorScheme(isDark: Boolean): ColorScheme =
    (if (isDark) darkColorScheme() else lightColorScheme()).copy(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primary,
        onPrimaryContainer = onPrimary,
        secondary = primary,
        onSecondary = onPrimary,
        secondaryContainer = surfaceVariant,
        onSecondaryContainer = onSurfaceVariant,
        background = background,
        onBackground = onBackground,
        surface = surface,
        onSurface = onSurface,
        surfaceVariant = surfaceVariant,
        onSurfaceVariant = onSurfaceVariant,
        surfaceTint = primary,
        surfaceContainerLowest = surface,
        surfaceContainerLow = surface,
        surfaceContainer = surface,
        surfaceContainerHigh = surfaceVariant,
        surfaceContainerHighest = surfaceVariant,
        outline = outline,
        outlineVariant = outline,
        error = error,
        onError = onError,
    )

private fun NetworkInspectorTypography.toMaterial(): Typography = Typography().let { base ->
    base.copy(
        titleLarge = title,
        titleMedium = title,
        titleSmall = subtitle,
        bodyLarge = body,
        bodyMedium = body,
        bodySmall = label,
        labelLarge = subtitle,
        labelMedium = label,
        labelSmall = label,
    )
}

private fun NetworkInspectorShapes.toMaterial(): Shapes = Shapes().let { base ->
    base.copy(
        small = small as? CornerBasedShape ?: base.small,
        medium = medium as? CornerBasedShape ?: base.medium,
        large = large as? CornerBasedShape ?: base.large,
    )
}
