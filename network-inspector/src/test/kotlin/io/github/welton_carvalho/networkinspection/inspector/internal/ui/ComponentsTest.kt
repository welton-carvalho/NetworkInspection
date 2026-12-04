package io.github.welton_carvalho.networkinspection.inspector.internal.ui

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import io.github.welton_carvalho.networkinspection.inspector.NetworkInspectorTheme
import io.github.welton_carvalho.networkinspection.inspector.R
import io.mockk.mockk
import io.mockk.verify
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ComponentsTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val onUserIntent = mockk<(NetworkInspectorUserIntent) -> Unit>(relaxed = true)
    private val placeholder =
        ApplicationProvider.getApplicationContext<Context>().getString(R.string.netinspect_search_placeholder)

    @Test
    fun `when the fab is clicked then the callback runs`() {
        var clicks = 0
        composeTestRule.setContent { NetworkInspectorTheme { NetworkInspectorFab(onClick = { clicks++ }) } }

        composeTestRule.onNodeWithTag(TestTags.FAB).assertIsDisplayed().performClick()

        assertEquals(1, clicks)
    }

    @Test
    fun `when the query is empty then only the placeholder is shown`() {
        launchSearchField("")

        composeTestRule.onNodeWithText(placeholder).assertIsDisplayed()
        composeTestRule.onNodeWithTag(TestTags.SEARCH_CLEAR).assertDoesNotExist()
    }

    @Test
    fun `when text is typed then SearchQueryChanged is emitted`() {
        launchSearchField("")

        composeTestRule.onNodeWithTag(TestTags.SEARCH).performTextInput("leads")

        verify { onUserIntent(NetworkInspectorUserIntent.SearchQueryChanged("leads")) }
    }

    @Test
    fun `when the clear action is clicked then an empty query is emitted`() {
        launchSearchField("leads")

        composeTestRule.onNodeWithText(placeholder).assertDoesNotExist()
        composeTestRule.onNodeWithTag(TestTags.SEARCH_CLEAR).performClick()

        verify { onUserIntent(NetworkInspectorUserIntent.SearchQueryChanged("")) }
    }

    @Test
    fun `status colors come from the theme tokens`() {
        val actual = mutableListOf<Color>()
        val expected = mutableListOf<Color>()

        composeTestRule.setContent {
            NetworkInspectorTheme {
                val colors = NetworkInspectorTheme.colors
                expected += listOf(colors.success, colors.failure, colors.pending)
                actual += listOf(
                    statusColorOf(NetworkInspectorStatusKind.SUCCESS),
                    statusColorOf(NetworkInspectorStatusKind.FAILURE),
                    statusColorOf(NetworkInspectorStatusKind.PENDING),
                )
            }
        }

        composeTestRule.runOnIdle { assertEquals(expected, actual) }
    }

    private fun launchSearchField(query: String) {
        composeTestRule.setContent {
            NetworkInspectorTheme { NetworkInspectorSearchField(query = query, onUserIntent = onUserIntent) }
        }
    }
}
