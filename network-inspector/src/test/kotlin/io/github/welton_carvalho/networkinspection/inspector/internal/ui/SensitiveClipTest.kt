package io.github.welton_carvalho.networkinspection.inspector.internal.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SensitiveClipTest {

    @Test
    fun `when content is copied then the clip is flagged as sensitive`() {
        val clip = sensitiveClipData("label", "secret")

        assertEquals("secret", clip.getItemAt(0).text.toString())
        assertTrue(clip.description.extras.getBoolean(EXTRA_IS_SENSITIVE))
    }
}
