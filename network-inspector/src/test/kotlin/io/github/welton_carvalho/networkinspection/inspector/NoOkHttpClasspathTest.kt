package io.github.welton_carvalho.networkinspection.inspector

import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Test
import java.net.HttpURLConnection
import java.net.URL

class NoOkHttpClasspathTest {

    /** Redefines the library classes in isolation and hides OkHttp and Okio from them. */
    private class NoOkHttpClassLoader(parent: ClassLoader) : ClassLoader(parent) {
        override fun loadClass(name: String, resolve: Boolean): Class<*> {
            if (name.startsWith("okhttp3.") || name.startsWith("okio.")) throw ClassNotFoundException(name)
            if (!name.startsWith("io.github.welton_carvalho.networkinspection.inspector.")) return super.loadClass(name, resolve)
            findLoadedClass(name)?.let { return it }
            val resource = parent.getResourceAsStream(name.replace('.', '/') + ".class")
                ?: throw ClassNotFoundException(name)
            val bytes = resource.use { it.readBytes() }
            return defineClass(name, bytes, 0, bytes.size)
        }
    }

    @Test
    fun `URLConnection capture works without OkHttp on the classpath`() {
        val loader = NoOkHttpClassLoader(javaClass.classLoader!!)
        val runtime = loader.loadClass("io.github.welton_carvalho.networkinspection.inspector.internal.InspectorRuntime")
        val instance = runtime.getField("INSTANCE").get(null)
        // The isolated copy starts disabled: simulate a build with networkInspector.enabled=true.
        runtime.getMethod("resetForTest", Boolean::class.javaPrimitiveType).invoke(instance, true)
        val hook = loader.loadClass("io.github.welton_carvalho.networkinspection.inspector.hook.UrlConnectionHook")
        val server = MockWebServer().apply { start() }
        server.enqueue(MockResponse(body = "hello"))

        val connection = hook.getMethod("openConnection", URL::class.java)
            .invoke(null, server.url("/").toUrl()) as HttpURLConnection
        val body = connection.inputStream.use { it.readBytes().decodeToString() }
        connection.disconnect()
        server.close()

        assertEquals("hello", body)
        val repository = runtime.getMethod("getRepository").invoke(instance)
        val flow = loader.loadClass("io.github.welton_carvalho.networkinspection.inspector.internal.data.NetworkLogRepository")
            .getMethod("getLogs").invoke(repository) as kotlinx.coroutines.flow.StateFlow<*>
        assertEquals(1, (flow.value as List<*>).size)
    }
}
