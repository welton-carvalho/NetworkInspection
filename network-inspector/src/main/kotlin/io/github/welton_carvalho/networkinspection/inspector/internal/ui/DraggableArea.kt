package io.github.welton_carvalho.networkinspection.inspector.internal.ui

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import io.github.welton_carvalho.networkinspection.inspector.NetworkInspectorTheme
import kotlin.math.roundToInt

/** Positions [content] at [alignment] and lets the user drag it inside the safe area. */
@Composable
internal fun NetworkInspectorDraggableArea(
    modifier: Modifier = Modifier,
    alignment: Alignment = Alignment.CenterStart,
    content: @Composable () -> Unit,
) {
    val layoutDirection = LocalLayoutDirection.current
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var contentSize by remember { mutableStateOf(IntSize.Zero) }
    var offsetX by rememberSaveable { mutableFloatStateOf(0f) }
    var offsetY by rememberSaveable { mutableFloatStateOf(0f) }

    fun bounded(x: Float, y: Float): Pair<Float, Float> {
        // Sizes are unknown on the first layout pass: keep the saved offset until then.
        if (containerSize == IntSize.Zero || contentSize == IntSize.Zero) return x to y
        val anchor = alignment.align(contentSize, containerSize, layoutDirection)
        return coerceToBounds(
            value = x,
            minimum = -anchor.x.toFloat(),
            maximum = (containerSize.width - contentSize.width - anchor.x).toFloat(),
        ) to coerceToBounds(
            value = y,
            minimum = -anchor.y.toFloat(),
            maximum = (containerSize.height - contentSize.height - anchor.y).toFloat(),
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(NetworkInspectorTheme.spacing.l)
            .onSizeChanged { containerSize = it },
    ) {
        Box(
            modifier = Modifier
                .align(alignment)
                .offset {
                    // Re-clamped so a rotation or resize cannot leave the button off screen.
                    val (x, y) = bounded(offsetX, offsetY)
                    IntOffset(x.roundToInt(), y.roundToInt())
                }
                .onSizeChanged { contentSize = it }
                .pointerInput(alignment, containerSize, contentSize, layoutDirection) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        val (x, y) = bounded(offsetX + dragAmount.x, offsetY + dragAmount.y)
                        offsetX = x
                        offsetY = y
                    }
                },
        ) {
            content()
        }
    }
}

internal fun coerceToBounds(value: Float, minimum: Float, maximum: Float): Float =
    value.coerceIn(minimum, maxOf(minimum, maximum))
