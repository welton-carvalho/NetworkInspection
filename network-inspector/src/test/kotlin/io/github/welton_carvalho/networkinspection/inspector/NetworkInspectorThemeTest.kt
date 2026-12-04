package io.github.welton_carvalho.networkinspection.inspector

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import io.github.welton_carvalho.networkinspection.inspector.internal.InspectorRuntime
import org.junit.After
import org.junit.Before
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class NetworkInspectorThemeTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val custom = NetworkInspectorThemeConfig(
        lightColors = NetworkInspectorColors.light().copy(primary = Color.Magenta, success = Color.Cyan),
        darkColors = NetworkInspectorColors.dark().copy(primary = Color.Yellow),
        spacing = NetworkInspectorSpacing.default().copy(l = 99.dp),
    )

    @Before
    fun setUp() = InspectorRuntime.resetForTest()

    @After
    fun tearDown() = InspectorRuntime.resetForTest()

    @Test
    fun `overridden tokens reach the inspector theme and MaterialTheme`() {
        var values = listOf<Any>()
        composeTestRule.setContent {
            NetworkInspectorTheme(custom) {
                values = listOf(
                    NetworkInspectorTheme.colors.primary,
                    NetworkInspectorTheme.colors.success,
                    NetworkInspectorTheme.spacing.l,
                    MaterialTheme.colorScheme.primary,
                )
            }
        }

        composeTestRule.runOnIdle { assertEquals(listOf(Color.Magenta, Color.Cyan, 99.dp, Color.Magenta), values) }
    }

    @Test
    @Config(qualifiers = "night")
    fun `system dark mode selects the dark colors`() {
        assertPrimary(custom, Color.Yellow)
    }

    @Test
    @Config(qualifiers = "night")
    fun `forced light mode wins over the system`() {
        assertPrimary(custom.copy(darkMode = NetworkInspectorDarkMode.Light), Color.Magenta)
    }

    @Test
    fun `the globally configured theme is the default`() {
        NetworkInspector.configure { theme = custom }
        var primary = Color.Unspecified

        composeTestRule.setContent { NetworkInspectorTheme { primary = NetworkInspectorTheme.colors.primary } }

        composeTestRule.runOnIdle { assertEquals(Color.Magenta, primary) }
    }

    @Test
    fun `the wrapper surrounds the content once, even when it applies the theme again`() {
        var applications = 0
        var primary = Color.Unspecified
        NetworkInspector.configure {
            theme = NetworkInspectorThemeConfig(
                wrapper = { content ->
                    applications++
                    Box(Modifier.testTag("wrapper")) {
                        NetworkInspectorTheme { NetworkInspectorTheme(custom) { content() } }
                    }
                },
            )
        }

        composeTestRule.setContent { NetworkInspectorTheme { primary = NetworkInspectorTheme.colors.primary } }

        composeTestRule.onNodeWithTag("wrapper").assertExists()
        composeTestRule.runOnIdle {
            assertEquals(1, applications)
            assertEquals(Color.Magenta, primary)
        }
    }

    private fun assertPrimary(config: NetworkInspectorThemeConfig, expected: Color) {
        var primary = Color.Unspecified
        composeTestRule.setContent { NetworkInspectorTheme(config) { primary = NetworkInspectorTheme.colors.primary } }

        composeTestRule.runOnIdle { assertEquals(expected, primary) }
    }
}
