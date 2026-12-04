package io.github.welton_carvalho.networkinspection.inspector.internal.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import io.github.welton_carvalho.networkinspection.inspector.NetworkInspectorTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class DraggableAreaTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `default alignment puts the fab at the vertical center start`() {
        launch()

        val container = composeTestRule.onNodeWithTag(CONTAINER).getBoundsInRoot()
        val fab = composeTestRule.onNodeWithTag(TestTags.FAB).getBoundsInRoot()

        assertTrue(fab.left < (container.left + container.right) / 2f)
        assertEquals(((container.top + container.bottom) / 2f).value, ((fab.top + fab.bottom) / 2f).value, 1f)
    }

    @Test
    fun `top end alignment is respected`() {
        launch(Alignment.TopEnd)

        val container = composeTestRule.onNodeWithTag(CONTAINER).getBoundsInRoot()
        val fab = composeTestRule.onNodeWithTag(TestTags.FAB).getBoundsInRoot()

        assertTrue(fab.left > (container.left + container.right) / 2f)
        assertTrue(fab.top < (container.top + container.bottom) / 2f)
    }

    @Test
    fun `dragging moves the fab`() {
        launch()
        val before = composeTestRule.onNodeWithTag(TestTags.FAB).getBoundsInRoot()

        composeTestRule.onNodeWithTag(TestTags.FAB).performTouchInput {
            down(center)
            moveBy(Offset(60f, -60f))
            moveBy(Offset(60f, -60f))
            up()
        }
        composeTestRule.waitForIdle()

        val after = composeTestRule.onNodeWithTag(TestTags.FAB).getBoundsInRoot()
        assertTrue(after.left > before.left)
        assertTrue(after.top < before.top)
    }

    @Test
    fun `offsets are clamped, falling back to the minimum when bounds are inverted`() {
        assertEquals(-100f, coerceToBounds(-500f, -100f, 100f))
        assertEquals(100f, coerceToBounds(500f, -100f, 100f))
        assertEquals(100f, coerceToBounds(0f, 100f, -100f))
    }

    private fun launch(alignment: Alignment = Alignment.CenterStart) {
        composeTestRule.setContent {
            NetworkInspectorTheme {
                Box(modifier = Modifier.size(300.dp).testTag(CONTAINER)) {
                    NetworkInspectorDraggableArea(alignment = alignment) { NetworkInspectorFab(onClick = {}) }
                }
            }
        }
    }

    private companion object {
        const val CONTAINER = "container"
    }
}
