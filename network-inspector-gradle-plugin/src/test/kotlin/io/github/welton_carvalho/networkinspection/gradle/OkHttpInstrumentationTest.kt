package io.github.welton_carvalho.networkinspection.gradle

import org.junit.Test
import java.io.File
import java.util.concurrent.Callable
import java.util.zip.ZipFile
import java.util.zip.ZipInputStream
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val CLIENT_ENTRY = "okhttp3/OkHttpClient.class"
private const val CONSTRUCTOR_DESC = "(Lokhttp3/OkHttpClient\$Builder;)V"
private const val HOOK_CALL =
    "184 io/github/welton_carvalho/networkinspection/inspector/hook/OkHttpHook.onClientBuilding(Lokhttp3/OkHttpClient\$Builder;)V"

class OkHttpInstrumentationTest {

    @Test
    fun `okhttp 5 jvm - every construction path calls the hook before interceptors are copied`() {
        runClients(testClasspath)
    }

    @Test
    fun `okhttp 4_12 - every construction path calls the hook before interceptors are copied`() {
        val okhttp4 = File(System.getProperty("test.okhttp4Jar"))
        runClients(listOf(okhttp4) + testClasspath.filterNot { it.name.startsWith("okhttp") })
    }

    @Test
    fun `okhttp android artifact has the hooked constructor and stays verifiable`() {
        val classesJar = ZipFile(System.getProperty("test.okhttpAar")).use { aar ->
            aar.getInputStream(aar.getEntry("classes.jar")).use { it.readBytes() }
        }
        val original = ZipInputStream(classesJar.inputStream()).use { zip ->
            generateSequence { zip.nextEntry }.first { it.name == CLIENT_ENTRY }
            zip.readBytes()
        }

        val transformed = transform(original)

        assertHookIsFirstAfterSuper(transformed)
        assertVerifies(transformed, javaClass.classLoader)
    }

    @Test
    fun `disabled okhttp instrumentation leaves the client untouched`() {
        val original = javaClass.classLoader.getResourceAsStream(CLIENT_ENTRY)!!.use { it.readBytes() }

        assertContentEquals(original, transform(original, instrumentOkHttp = false))
    }

    private fun runClients(classpath: List<File>) {
        TransformingClassLoader(classpath).use { loader ->
            val caller = loader.loadClass("fixture.OkHttpCaller").getDeclaredConstructor().newInstance()

            @Suppress("UNCHECKED_CAST")
            val interceptorCounts = (caller as Callable<IntArray>).call()

            // The interceptor added by the hook is present in the built clients, exactly once.
            assertContentEquals(intArrayOf(1, 1, 1), interceptorCounts)
            assertEquals(3, loader.staticList("io.github.welton_carvalho.networkinspection.inspector.hook.OkHttpHook").size)
            val bytes = loader.transformed.getValue(OKHTTP_CLIENT_CLASS_NAME)
            assertHookIsFirstAfterSuper(bytes)
            assertVerifies(bytes, loader)
        }
    }

    private fun assertHookIsFirstAfterSuper(bytes: ByteArray) {
        val constructorCalls = calls(bytes, "<init>", CONSTRUCTOR_DESC)
        val superIndex = constructorCalls.indexOf("183 java/lang/Object.<init>()V")
        assertTrue(superIndex >= 0, constructorCalls.toString())
        assertEquals(HOOK_CALL, constructorCalls[superIndex + 1])
        assertEquals(1, calls(bytes).count { it == HOOK_CALL })
    }
}
