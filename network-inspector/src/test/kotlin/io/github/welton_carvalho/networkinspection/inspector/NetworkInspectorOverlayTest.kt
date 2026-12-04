package io.github.welton_carvalho.networkinspection.inspector

import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.assertTouchWidthIsEqualTo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import io.github.welton_carvalho.networkinspection.inspector.internal.InspectorRuntime
import io.github.welton_carvalho.networkinspection.inspector.internal.ui.TestTags
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class NetworkInspectorOverlayTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Before
    fun setUp() = InspectorRuntime.resetForTest()

    @After
    fun tearDown() = InspectorRuntime.resetForTest()

    @Test
    fun `renders nothing when disabled`() {
        NetworkInspector.configure { enabled = false }

        composeTestRule.setContent { NetworkInspectorOverlay() }

        composeTestRule.onNodeWithTag(TestTags.FAB).assertDoesNotExist()
    }

    @Test
    fun `the fab opens the inspector`() {
        composeTestRule.setContent { NetworkInspectorOverlay() }
        composeTestRule.onNodeWithTag(TestTags.EMPTY).assertDoesNotExist()

        composeTestRule.onNodeWithTag(TestTags.FAB).performClick()

        composeTestRule.onNodeWithTag(TestTags.EMPTY).assertIsDisplayed()
    }

    @Test
    fun `the fab uses the requested size and keeps a 48dp touch target`() {
        composeTestRule.setContent { NetworkInspectorOverlay(fabSize = NetworkInspectorFabSize.ExtraSmall) }

        composeTestRule.onNodeWithTag(TestTags.FAB)
            .assertWidthIsEqualTo(32.dp)
            .assertTouchWidthIsEqualTo(48.dp)
    }

    @Test
    fun `the fab icon can be replaced`() {
        composeTestRule.setContent {
            NetworkInspectorOverlay(fabIcon = { Box(Modifier.testTag("custom-icon")) })
        }

        composeTestRule.onNodeWithTag("custom-icon", useUnmergedTree = true).assertExists()
    }
}

