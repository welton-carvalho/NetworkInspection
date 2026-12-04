package io.github.welton_carvalho.networkinspection.gradle

import org.junit.Test
import java.util.concurrent.Callable
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class UrlConnectionInstrumentationTest {

    @Test
    fun `url calls are redirected to the hook and the class still runs`() {
        TransformingClassLoader(testClasspath).use { loader ->
            val caller = loader.loadClass("fixture.UrlCaller").getDeclaredConstructor().newInstance()

            val result = (caller as Callable<*>).call()

            assertEquals(84, result)
            val url = "http://example.invalid/path"
            assertEquals(
                listOf("openConnection $url", "openConnection $url DIRECT", "openStream $url", "openStream $url"),
                loader.staticList("io.github.welton_carvalho.networkinspection.inspector.hook.UrlConnectionHook"),
            )
            val bytes = loader.transformed.getValue("fixture.UrlCaller")
            assertTrue(calls(bytes).none { " java/net/URL.open" in it })
            assertVerifies(bytes, loader)
        }
    }

    @Test
    fun `disabled url instrumentation leaves the class untouched`() {
        val original = javaClass.classLoader.getResourceAsStream("fixture/UrlCaller.class")!!.use { it.readBytes() }

        assertContentEquals(original, transform(original, instrumentUrlConnection = false))
    }
}
