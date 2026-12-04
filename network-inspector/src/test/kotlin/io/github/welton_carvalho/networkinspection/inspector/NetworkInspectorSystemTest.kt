package io.github.welton_carvalho.networkinspection.inspector

import android.app.Application
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import io.github.welton_carvalho.networkinspection.inspector.internal.InspectorRuntime
import io.github.welton_carvalho.networkinspection.inspector.internal.InspectorShortcut
import io.github.welton_carvalho.networkinspection.inspector.internal.NetworkInspectorInitializer
import io.github.welton_carvalho.networkinspection.inspector.internal.ui.NetworkInspectorActivity
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class NetworkInspectorSystemTest {

    private val context = ApplicationProvider.getApplicationContext<Application>()

    @Before
    fun setUp() = InspectorRuntime.resetForTest()

    @After
    fun tearDown() = InspectorRuntime.resetForTest()

    @Test
    fun `install adds the shortcut`() {
        install()

        assertEquals(listOf(InspectorShortcut.SHORTCUT_ID), shortcutIds())
    }

    @Test
    fun `without the build flag the inspector stays off and configure cannot enable it`() {
        InspectorRuntime.useResourceFlagForTest()

        install()
        NetworkInspector.configure { enabled = true }
        shadowOf(context.mainLooper).idle()

        assertFalse(NetworkInspector.isEnabled)
        assertTrue(shortcutIds().isEmpty())
        NetworkInspector.launch(context)
        assertNull(shadowOf(context).nextStartedActivity)
    }

    @Test
    fun `nothing is enabled before the flag is read`() {
        InspectorRuntime.useResourceFlagForTest()

        NetworkInspector.configure { enabled = true }

        assertFalse(NetworkInspector.isEnabled)
    }

    @Test
    fun `a build with the flag off removes the shortcut of a previous install`() {
        install()

        InspectorRuntime.resetForTest(flag = false)
        install()

        assertTrue(shortcutIds().isEmpty())
    }

    @Test
    fun `disabling removes the shortcut and enabling again restores it`() {
        install()

        configureAndIdle(enabled = false)
        assertTrue(shortcutIds().isEmpty())

        configureAndIdle(enabled = true)
        assertEquals(listOf(InspectorShortcut.SHORTCUT_ID), shortcutIds())
    }

    @Test
    fun `launch starts the inspector activity only when enabled`() {
        NetworkInspector.configure { enabled = false }
        NetworkInspector.launch(context)
        assertNull(shadowOf(context).nextStartedActivity)

        NetworkInspector.configure { enabled = true }
        NetworkInspector.launch(context)

        assertEquals(
            NetworkInspectorActivity::class.java.name,
            shadowOf(context).nextStartedActivity.component?.className,
        )
    }

    @Test
    fun `the activity starts`() {
        ActivityScenario.launch(NetworkInspectorActivity::class.java).use { scenario ->
            scenario.onActivity { assertTrue(!it.isFinishing) }
        }
    }

    @Test
    fun `configure keeps the values that were not changed`() {
        NetworkInspector.configure { maxEntries = 5 }
        NetworkInspector.configure { captureUrlConnection = false }

        assertEquals(5, InspectorRuntime.current.maxEntries)
    }

    private fun shortcutIds() = ShortcutManagerCompat.getDynamicShortcuts(context).map { it.id }

    private fun configureAndIdle(enabled: Boolean) {
        NetworkInspector.configure { this.enabled = enabled }
        shadowOf(context.mainLooper).idle()
    }

    private fun install() {
        NetworkInspectorInitializer().create(context)
        shadowOf(context.mainLooper).idle()
    }
}
