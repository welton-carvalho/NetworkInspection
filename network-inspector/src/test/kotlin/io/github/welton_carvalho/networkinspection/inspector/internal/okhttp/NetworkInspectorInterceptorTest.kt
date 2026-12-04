@file:OptIn(io.github.welton_carvalho.networkinspection.inspector.InternalNetworkInspectorApi::class)

package io.github.welton_carvalho.networkinspection.inspector.internal.okhttp

import io.github.welton_carvalho.networkinspection.inspector.NetworkInspector
import io.github.welton_carvalho.networkinspection.inspector.hook.OkHttpHook
import io.github.welton_carvalho.networkinspection.inspector.internal.InspectorRuntime
import io.github.welton_carvalho.networkinspection.inspector.internal.body.BodySkipReason
import io.github.welton_carvalho.networkinspection.inspector.internal.body.TRUNCATION_MARK
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okio.Buffer
import okio.BufferedSink
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException
import java.util.concurrent.TimeUnit

class NetworkInspectorInterceptorTest {

    private val server = MockWebServer()
    private val logs get() = InspectorRuntime.repository.logs.value

    @Before
    fun setup() {
        InspectorRuntime.resetForTest()
        server.start()
    }

    @After
    fun tearDown() {
        server.close()
        InspectorRuntime.resetForTest()
    }

    @Test
    fun `when the request succeeds then status and body are logged and still readable by the caller`() {
        server.enqueue(MockResponse(body = RESPONSE_BODY))

        val body = client().newCall(get()).execute().use { it.body.string() }

        assertEquals(RESPONSE_BODY, body)
        val entry = logs.single()
        assertEquals("GET", entry.method)
        assertEquals(200, entry.statusCode)
        assertEquals(RESPONSE_BODY, entry.responseBody)
        assertTrue(entry.isCompleted)
    }

    @Test
    fun `when the response exceeds maxBodyBytes then the logged body is truncated`() {
        NetworkInspector.configure { maxBodyBytes = 5 }
        server.enqueue(
            MockResponse.Builder().addHeader("Content-Type", "application/json").body(RESPONSE_BODY).build(),
        )

        val body = client().newCall(get()).execute().use { it.body.string() }

        assertEquals(RESPONSE_BODY, body)
        assertEquals(RESPONSE_BODY.take(5) + TRUNCATION_MARK, logs.single().responseBody)
    }

    @Test
    fun `when the request has a body then it is logged`() {
        server.enqueue(MockResponse(body = ""))

        client().newCall(post(RESPONSE_BODY.toRequestBody("application/json".toMediaType()))).execute().close()

        assertEquals("POST", logs.single().method)
        assertEquals(RESPONSE_BODY, logs.single().requestBody)
    }

    @Test
    fun `when sensitive headers are sent and received then they are redacted`() {
        server.enqueue(MockResponse.Builder().addHeader("Set-Cookie", "s=secret").body("ok").build())
        val request = get().newBuilder().header("Authorization", "Bearer secret").build()

        client().newCall(request).execute().close()

        assertEquals("██", logs.single().requestHeaders["Authorization"])
        assertEquals("██", logs.single().responseHeaders["Set-Cookie"])
        assertEquals("Bearer secret", server.takeRequest().headers["Authorization"])
    }

    @Test
    fun `when the request fails then the error is logged and rethrown`() {
        val request = get()
        server.close()

        val thrown = runCatching { client().newCall(request).execute() }.exceptionOrNull()

        assertTrue(thrown is IOException)
        assertNotNull(logs.single().error)
        assertTrue(logs.single().isCompleted)
    }

    @Test
    fun `when a non IOException is thrown downstream then it is logged and rethrown`() {
        val failure = IllegalStateException("boom")
        val client = client().newBuilder().addInterceptor(Interceptor { throw failure }).build()

        val thrown = runCatching { client.newCall(get()).execute() }.exceptionOrNull()

        assertSame(failure, thrown)
        assertEquals("boom", logs.single().error)
    }

    @Test
    fun `when the inspector is disabled then nothing is logged`() {
        NetworkInspector.configure { enabled = false }
        server.enqueue(MockResponse(body = RESPONSE_BODY))

        client().newCall(get()).execute().close()

        assertTrue(logs.isEmpty())
    }

    @Test
    fun `when the response is an event stream then it is not consumed`() {
        server.enqueue(
            MockResponse.Builder()
                .addHeader("Content-Type", "text/event-stream")
                .body("data: 1\n\n".repeat(4))
                .throttleBody(9, 2, TimeUnit.SECONDS)
                .build(),
        )

        val started = System.nanoTime()
        val response = client().newCall(get()).execute()
        val elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - started)

        assertTrue("execute() waited for the stream: $elapsedMs ms", elapsedMs < 3_000)
        assertEquals(BodySkipReason.STREAMING.marker, logs.single().responseBody)
        assertEquals("data: 1", response.body.source().readUtf8LineStrict())
        response.close()
    }

    @Test
    fun `when a binary response has unknown size then it is not captured`() {
        server.enqueue(
            MockResponse.Builder()
                .addHeader("Content-Type", "application/octet-stream")
                .chunkedBody("abcdef", 2)
                .build(),
        )

        val body = client().newCall(get()).execute().use { it.body.string() }

        assertEquals("abcdef", body)
        assertEquals(BodySkipReason.UNKNOWN_BINARY.marker, logs.single().responseBody)
    }

    @Test
    fun `when a non textual response is larger than the limit then it is not captured`() {
        NetworkInspector.configure { maxBodyBytes = 5 }
        server.enqueue(MockResponse.Builder().addHeader("Content-Type", "image/png").body(RESPONSE_BODY).build())

        val body = client().newCall(get()).execute().use { it.body.string() }

        assertEquals(RESPONSE_BODY, body)
        assertEquals(BodySkipReason.UNKNOWN_BINARY.marker, logs.single().responseBody)
    }

    @Test
    fun `when the upload is larger than the limit then it is written only once, to the network`() {
        NetworkInspector.configure { maxBodyBytes = 1024 }
        server.enqueue(MockResponse(body = ""))
        val body = CountingBody(size = 1024 * 1024, declaredLength = 1024L * 1024L)

        client().newCall(post(body)).execute().close()

        assertEquals(1, body.writes)
        assertEquals(BodySkipReason.TOO_LARGE.marker, logs.single().requestBody)
        assertEquals(1024L * 1024L, server.takeRequest().bodySize)
    }

    @Test
    fun `when a large upload has unknown length then capture stops at the limit`() {
        NetworkInspector.configure { maxBodyBytes = 1024 }
        server.enqueue(MockResponse(body = ""))
        val body = CountingBody(size = 64 * 1024, declaredLength = -1L)

        client().newCall(post(body)).execute().close()

        assertEquals(BodySkipReason.TOO_LARGE.marker, logs.single().requestBody)
        assertEquals(64L * 1024L, server.takeRequest().bodySize)
    }

    @Test
    fun `when the body is one shot then it is captured while being sent`() {
        server.enqueue(MockResponse(body = ""))
        val body = CountingBody(size = 10, declaredLength = 10, oneShot = true)

        client().newCall(post(body)).execute().close()

        assertEquals(1, body.writes)
        assertEquals("a".repeat(10), logs.single().requestBody)
    }

    @Test
    fun `when an empty body has unknown length then no marker is recorded`() {
        server.enqueue(MockResponse(body = ""))

        client().newCall(post(CountingBody(size = 0, declaredLength = -1L))).execute().close()

        assertNull(logs.single().requestBody)
    }

    @Test
    fun `when the hook runs repeatedly then a single interceptor is installed, last`() {
        val builder = OkHttpClient.Builder()
        OkHttpHook.onClientBuilding(builder)
        builder.addInterceptor(Interceptor { it.proceed(it.request()) })

        OkHttpHook.onClientBuilding(builder)

        assertEquals(1, builder.interceptors().count { it is NetworkInspectorInterceptor })
        assertTrue(builder.interceptors().last() is NetworkInspectorInterceptor)
    }

    @Test
    fun `when the interceptor was added manually then the hook leaves the builder alone`() {
        val manual = NetworkInspector.interceptor()
        val builder = OkHttpClient.Builder().addInterceptor(manual)

        OkHttpHook.onClientBuilding(builder)

        assertEquals(listOf(manual), builder.interceptors())
    }

    @Test
    fun `when the body comes from a stream then the server receives all of it`() {
        server.enqueue(MockResponse(body = ""))
        val stream = Buffer().writeUtf8(RESPONSE_BODY)
        val body = object : RequestBody() {
            override fun contentType() = "application/json".toMediaType()
            override fun writeTo(sink: BufferedSink) {
                sink.writeAll(stream)
            }
        }

        client().newCall(post(body)).execute().close()

        assertEquals(RESPONSE_BODY, server.takeRequest().body?.utf8())
        assertEquals(RESPONSE_BODY, logs.single().requestBody)
    }

    @Test
    fun `when a textual response has unknown size then it is delivered before it ends`() {
        server.enqueue(
            MockResponse.Builder()
                .addHeader("Content-Type", "text/plain")
                .chunkedBody("first\n".repeat(4), 6)
                .throttleBody(11, 2, TimeUnit.SECONDS)
                .build(),
        )

        val started = System.nanoTime()
        val response = client().newCall(get()).execute()
        val elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - started)

        assertTrue("execute() waited for the body: $elapsedMs ms", elapsedMs < 1_500)
        response.close()
    }

    @Test
    fun `when a response of unknown size is read to the end then it is logged`() {
        server.enqueue(chunkedJson())

        val body = client().newCall(get()).execute().use { it.body.string() }

        assertEquals(RESPONSE_BODY, body)
        assertEquals(RESPONSE_BODY, logs.single().responseBody)
    }

    @Test
    fun `when a response of unknown size is closed unread then it says so`() {
        server.enqueue(chunkedJson())

        client().newCall(get()).execute().close()

        assertEquals(BodySkipReason.NOT_READ.marker, logs.single().responseBody)
    }

    @Test
    fun `when a response of unknown size exceeds the limit then the app still gets all of it`() {
        NetworkInspector.configure { maxBodyBytes = 5 }
        server.enqueue(chunkedJson())

        val body = client().newCall(get()).execute().use { it.body.string() }

        assertEquals(RESPONSE_BODY, body)
        assertEquals(RESPONSE_BODY.take(5) + TRUNCATION_MARK, logs.single().responseBody)
    }

    private fun chunkedJson() =
        MockResponse.Builder().addHeader("Content-Type", "application/json").chunkedBody(RESPONSE_BODY, 3).build()

    private class CountingBody(
        private val size: Int,
        private val declaredLength: Long,
        private val oneShot: Boolean = false,
    ) : RequestBody() {
        var writes = 0
            private set

        override fun contentType() = "text/plain".toMediaType()
        override fun contentLength() = declaredLength
        override fun isOneShot() = oneShot
        override fun writeTo(sink: BufferedSink) {
            writes++
            sink.write(ByteArray(size) { 'a'.code.toByte() })
        }
    }

    private fun client() = OkHttpClient.Builder().addInterceptor(NetworkInspector.interceptor()).build()

    private fun get() = Request.Builder().url(server.url("/items")).build()

    private fun post(body: RequestBody) = Request.Builder().url(server.url("/items")).post(body).build()

    private companion object {
        const val RESPONSE_BODY = """{"items":[]}"""
    }
}
