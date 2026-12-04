@file:OptIn(io.github.welton_carvalho.networkinspection.inspector.InternalNetworkInspectorApi::class)

package io.github.welton_carvalho.networkinspection.inspector.internal.urlconnection

import io.github.welton_carvalho.networkinspection.inspector.NetworkInspector
import io.github.welton_carvalho.networkinspection.inspector.hook.UrlConnectionHook
import io.github.welton_carvalho.networkinspection.inspector.internal.InspectorRuntime
import io.github.welton_carvalho.networkinspection.inspector.internal.body.BodySkipReason
import io.github.welton_carvalho.networkinspection.inspector.internal.body.TRUNCATION_MARK
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.io.FileNotFoundException
import java.net.HttpURLConnection
import java.net.URL

class UrlConnectionInspectorTest {

    private val server = MockWebServer()
    private val repository = InspectorRuntime.repository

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
    fun `when the response is consumed then should log status code and body`() {
        startInspector()
        server.enqueue(MockResponse(code = STATUS_OK, body = RESPONSE_BODY))

        val connection = openConnection()
        val body = connection.inputStream.use { it.readBytes().decodeToString() }
        connection.disconnect()

        assertEquals(RESPONSE_BODY, body)
        val entry = repository.logs.value.single()
        assertEquals(STATUS_OK, entry.statusCode)
        assertEquals(RESPONSE_BODY, entry.responseBody)
        assertTrue(entry.isCompleted)
    }

    @Test
    fun `when a request header is set then should log it`() {
        startInspector()
        server.enqueue(MockResponse(code = STATUS_OK))

        val connection = openConnection()
        connection.setRequestProperty(HEADER_NAME, HEADER_VALUE)
        connection.inputStream.close()
        connection.disconnect()

        assertEquals(HEADER_VALUE, repository.logs.value.single().requestHeaders[HEADER_NAME])
    }

    @Test
    fun `when a request body is written then should log it`() {
        startInspector()
        server.enqueue(MockResponse(code = STATUS_OK))

        val connection = openConnection()
        connection.requestMethod = "POST"
        connection.doOutput = true
        connection.outputStream.use { it.write(REQUEST_BODY.toByteArray()) }
        connection.inputStream.close()
        connection.disconnect()

        val entry = repository.logs.value.single()
        assertEquals("POST", entry.method)
        assertEquals(REQUEST_BODY, entry.requestBody)
    }

    @Test
    fun `when the response exceeds maxBodyBytes then should truncate the logged body`() {
        startInspector(maxBodyBytes = TRUNCATED_LENGTH.toLong())
        server.enqueue(MockResponse(code = STATUS_OK, body = RESPONSE_BODY))

        val connection = openConnection()
        val body = connection.inputStream.use { it.readBytes().decodeToString() }
        connection.disconnect()

        assertEquals(RESPONSE_BODY, body)
        assertEquals(
            RESPONSE_BODY.take(TRUNCATED_LENGTH) + TRUNCATION_MARK,
            repository.logs.value.single().responseBody
        )
    }

    @Test
    fun `when the response is an error then should log the error body`() {
        startInspector()
        server.enqueue(MockResponse(code = STATUS_SERVER_ERROR, body = ERROR_BODY))

        val connection = openConnection()
        connection.responseCode
        val body = connection.errorStream.use { it.readBytes().decodeToString() }
        connection.disconnect()

        assertEquals(ERROR_BODY, body)
        val entry = repository.logs.value.single()
        assertEquals(STATUS_SERVER_ERROR, entry.statusCode)
        assertEquals(ERROR_BODY, entry.responseBody)
    }

    @Test
    fun `when the input stream is requested twice then should return the same stream`() {
        startInspector()
        server.enqueue(MockResponse(code = STATUS_OK, body = RESPONSE_BODY))

        val connection = openConnection()
        val first = connection.inputStream
        val second = connection.inputStream
        val body = first.use { it.readBytes().decodeToString() }
        connection.disconnect()

        assertSame(first, second)
        assertEquals(RESPONSE_BODY, body)
        assertEquals(RESPONSE_BODY, repository.logs.value.single().responseBody)
    }

    @Test
    fun `when the stream is requested twice and read through the second then should log the whole body`() {
        startInspector()
        server.enqueue(MockResponse(code = STATUS_OK, body = RESPONSE_BODY))

        val connection = openConnection()
        connection.inputStream
        val body = connection.inputStream.use { it.readBytes().decodeToString() }
        connection.disconnect()

        assertEquals(RESPONSE_BODY, body)
        assertEquals(RESPONSE_BODY, repository.logs.value.single().responseBody)
    }

    @Test
    fun `when the output stream is requested twice then should return the same stream`() {
        startInspector()
        server.enqueue(MockResponse(code = STATUS_OK))

        val connection = openConnection()
        connection.requestMethod = "POST"
        connection.doOutput = true
        val first = connection.outputStream
        val second = connection.outputStream
        first.use { it.write(REQUEST_BODY.toByteArray()) }
        connection.inputStream.close()
        connection.disconnect()

        assertSame(first, second)
        assertEquals(REQUEST_BODY, repository.logs.value.single().requestBody)
    }

    @Test
    fun `when the error stream is requested twice then should return the same stream`() {
        startInspector()
        server.enqueue(MockResponse(code = STATUS_SERVER_ERROR, body = ERROR_BODY))

        val connection = openConnection()
        connection.responseCode
        val first = connection.errorStream
        val second = connection.errorStream
        first.close()
        connection.disconnect()

        assertSame(first, second)
    }

    @Test
    fun `when the inspector is disabled then should return the original connection`() {
        startInspector(isEnabled = false)

        val connection = UrlConnectionHook.openConnection(server.url("/items").toUrl())

        assertFalse(connection is InspectorHttpUrlConnection)
        assertTrue(repository.logs.value.isEmpty())
    }

    @Test
    fun `when the protocol is not http then should return the original connection`() {
        startInspector()

        val connection = UrlConnectionHook.openConnection(File("build.gradle").toURI().toURL())

        assertFalse(connection is InspectorHttpUrlConnection)
        assertTrue(repository.logs.value.isEmpty())
    }

    @Test
    fun `when the connection is only created then nothing is published`() {
        startInspector()

        openConnection().disconnect()

        assertTrue(repository.logs.value.isEmpty())
    }

    @Test
    fun `when the error stream is asked before connecting then no request is made`() {
        startInspector()

        assertNull(openConnection().errorStream)

        assertEquals(0, server.requestCount)
        assertTrue(repository.logs.value.isEmpty())
    }

    @Test
    fun `when only header fields are read then the response is recorded`() {
        startInspector()
        server.enqueue(MockResponse(code = STATUS_OK))

        val connection = openConnection()
        connection.getHeaderField("Content-Type")

        assertEquals(STATUS_OK, repository.logs.value.single().statusCode)
        connection.disconnect()
        assertTrue(repository.logs.value.single().isCompleted)
    }

    @Test
    fun `when a header is added twice then values are joined, and a null set removes it`() {
        startInspector()
        server.enqueue(MockResponse(code = STATUS_OK))

        val connection = openConnection()
        connection.addRequestProperty("X-Tag", "a")
        connection.addRequestProperty("x-tag", "b")
        connection.setRequestProperty("X-Gone", "1")
        runCatching { connection.setRequestProperty("x-gone", null) }
        connection.inputStream.close()

        val headers = repository.logs.value.single().requestHeaders
        assertEquals("a, b", headers["X-Tag"])
        assertFalse(headers.keys.any { it.equals("X-Gone", ignoreCase = true) })
    }

    @Test
    fun `when the output stream is not closed then the body is recorded with the response`() {
        startInspector()
        server.enqueue(MockResponse(code = STATUS_OK))

        val connection = openConnection()
        connection.doOutput = true
        connection.outputStream.write(REQUEST_BODY.toByteArray())
        connection.responseCode

        val entry = repository.logs.value.single()
        assertEquals("POST", entry.method)
        assertEquals(REQUEST_BODY, entry.requestBody)
        connection.disconnect()
    }

    @Test
    fun `when a 404 throws FileNotFoundException then it is not recorded as an error`() {
        startInspector()
        server.enqueue(MockResponse(code = 404, body = ERROR_BODY))

        val connection = openConnection()
        val thrown = runCatching { connection.inputStream }.exceptionOrNull()

        assertTrue(thrown is FileNotFoundException)
        val entry = repository.logs.value.single()
        assertEquals(404, entry.statusCode)
        assertNull(entry.error)
        assertTrue(entry.isCompleted)
        assertEquals(ERROR_BODY, connection.errorStream.use { it.readBytes().decodeToString() })
        assertEquals(ERROR_BODY, repository.logs.value.single().responseBody)
    }

    @Test
    fun `when the response is an event stream then it is neither wrapped nor captured`() {
        startInspector()
        server.enqueue(
            MockResponse.Builder().addHeader("Content-Type", "text/event-stream").body("data: 1\n\n").build(),
        )

        val connection = openConnection()
        val stream = connection.inputStream

        assertFalse(stream is InspectorInputStream)
        assertEquals(BodySkipReason.STREAMING.marker, repository.logs.value.single().responseBody)
        stream.close()
    }

    @Test
    fun `when a large body is uploaded then it is fully sent and only a prefix is kept`() {
        startInspector(maxBodyBytes = TRUNCATED_LENGTH.toLong())
        server.enqueue(MockResponse(code = STATUS_OK))
        val payload = ByteArray(256 * 1024) { 'a'.code.toByte() }

        val connection = openConnection()
        connection.doOutput = true
        connection.outputStream.use { it.write(payload) }
        connection.inputStream.close()

        assertEquals(payload.size.toLong(), server.takeRequest().bodySize)
        assertEquals("a".repeat(TRUNCATED_LENGTH) + TRUNCATION_MARK, repository.logs.value.single().requestBody)
    }

    @Test
    fun `when openStream is hooked then the exchange is logged`() {
        startInspector()
        server.enqueue(MockResponse(code = STATUS_OK, body = RESPONSE_BODY))

        val body = UrlConnectionHook.openStream(server.url("/items").toUrl()).use { it.readBytes().decodeToString() }

        assertEquals(RESPONSE_BODY, body)
        assertEquals(RESPONSE_BODY, repository.logs.value.single().responseBody)
    }

    @Test
    fun `when URLConnection capture is turned off then the original connection is returned`() {
        NetworkInspector.configure { captureUrlConnection = false }

        assertFalse(openConnection() is InspectorHttpUrlConnection)
    }

    private fun openConnection(): HttpURLConnection =
        UrlConnectionHook.openConnection(server.url("/items").toUrl()) as HttpURLConnection

    private fun startInspector(isEnabled: Boolean = true, maxBodyBytes: Long? = null) {
        NetworkInspector.configure {
            enabled = isEnabled
            maxBodyBytes?.let { this.maxBodyBytes = it }
        }
    }

    private companion object {
        const val STATUS_OK = 200
        const val STATUS_SERVER_ERROR = 500
        const val ERROR_BODY = """{"error":"internal"}"""
        const val TRUNCATED_LENGTH = 5
        const val RESPONSE_BODY = """{"listings":[]}"""
        const val REQUEST_BODY = """{"name":"jane"}"""
        const val HEADER_NAME = "X-Session-Id"
        const val HEADER_VALUE = "abc-123"
    }
}
