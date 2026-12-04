package io.github.welton_carvalho.networkinspection.inspector.internal.urlconnection

import io.github.welton_carvalho.networkinspection.inspector.NetworkInspectorConfig
import io.github.welton_carvalho.networkinspection.inspector.internal.data.InMemoryNetworkLogRepository
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.Permission

class InspectorHttpUrlConnectionTest {

    private val delegate = mockk<HttpURLConnection>(relaxed = true).also {
        every { it.url } returns URL(URL_VALUE)
    }
    private val repository = InMemoryNetworkLogRepository { NetworkInspectorConfig.Builder().build() }
    private val recorder = UrlConnectionRecorder(
        repository = repository,
        maxBodyBytes = MAX_BODY_BYTES,
        url = URL(URL_VALUE)
    )
    private val connection = InspectorHttpUrlConnection(
        delegate = delegate,
        recorder = recorder
    )

    @Test
    fun `when connect is called then should delegate to the wrapped connection`() {
        connection.connect()

        verify { delegate.connect() }
    }

    @Test
    fun `when disconnect is called then should finish recording and delegate disconnect`() {
        connection.connect()

        connection.disconnect()

        verify { delegate.disconnect() }
        assertTrue(repository.logs.value.single().isCompleted)
    }

    @Test
    fun `when using proxy is requested then should delegate to the wrapped connection`() {
        every { delegate.usingProxy() } returns true

        assertTrue(connection.usingProxy())
    }

    @Test
    fun `when output stream is requested then should return and reuse inspector stream`() {
        val outputStream = ByteArrayOutputStream()
        every { delegate.outputStream } returns outputStream

        val first = connection.outputStream
        val second = connection.outputStream

        assertNotNull(first)
        assertSame(first, second)
        verify(exactly = 1) { delegate.outputStream }
    }

    @Test
    fun `when input stream is requested then should record response and return inspector stream`() {
        val inputStream = ByteArrayInputStream("response".toByteArray())
        every { delegate.inputStream } returns inputStream
        every { delegate.responseCode } returns STATUS_OK
        every { delegate.headerFields } returns mapOf("Content-Type" to listOf("application/json"))

        val first = connection.inputStream
        val second = connection.inputStream

        assertNotNull(first)
        assertSame(first, second)
        verify(exactly = 1) { delegate.inputStream }
        assertEquals(STATUS_OK, repository.logs.value.single().statusCode)
    }

    @Test
    fun `when input stream throws IOException then should record error and rethrow`() {
        every { delegate.inputStream } throws IOException("Network error")

        assertThrows(IOException::class.java) {
            connection.inputStream
        }

        assertEquals("Network error", repository.logs.value.single().error)
    }

    @Test
    fun `when error stream is requested and present then should return inspector stream`() {
        val errorStream = ByteArrayInputStream("error".toByteArray())
        every { delegate.errorStream } returns errorStream
        every { delegate.responseCode } returns STATUS_SERVER_ERROR

        val first = connection.errorStream
        val second = connection.errorStream

        assertNotNull(first)
        assertSame(first, second)
        verify(exactly = 1) { delegate.errorStream }
    }

    @Test
    fun `when error stream is requested and null then should return null`() {
        every { delegate.errorStream } returns null

        val stream = connection.errorStream

        assertNull(stream)
    }

    @Test
    fun `when response code is requested then should record response and delegate`() {
        every { delegate.responseCode } returns STATUS_OK
        every { delegate.headerFields } returns null

        assertEquals(STATUS_OK, connection.responseCode)
        assertEquals(STATUS_OK, repository.logs.value.single().statusCode)
    }

    @Test
    fun `when response message is requested then should record response and delegate`() {
        every { delegate.responseCode } returns STATUS_OK
        every { delegate.responseMessage } returns "OK"

        assertEquals("OK", connection.responseMessage)
    }

    @Test
    fun `when record response fails with IOException then should record error`() {
        every { delegate.responseCode } throws IOException("Socket closed")

        assertThrows(IOException::class.java) {
            connection.responseCode
        }

        assertEquals("Socket closed", repository.logs.value.single().error)
    }

    @Test
    fun `when request method is configured and requested then should record method and delegate`() {
        every { delegate.requestMethod } returns "PUT"
        connection.requestMethod = "PUT"
        connection.connect()

        verify { delegate.requestMethod = "PUT" }
        assertEquals("PUT", repository.logs.value.single().method)

        every { delegate.requestMethod } returns "PUT"
        assertEquals("PUT", connection.requestMethod)
    }

    @Test
    fun `when set request property is called then should record header and delegate`() {
        connection.setRequestProperty("X-Token", "Bearer token")
        connection.connect()
        connection.disconnect()

        verify { delegate.setRequestProperty("X-Token", "Bearer token") }
        assertEquals("Bearer token", repository.logs.value.single().requestHeaders["X-Token"])
    }

    @Test
    fun `when set request property is called with nulls then should delegate without recording`() {
        connection.setRequestProperty(null, null)

        verify { delegate.setRequestProperty(null, null) }
    }

    @Test
    fun `when add request property is called then should record header and delegate`() {
        connection.addRequestProperty("Accept", "application/json")
        connection.connect()
        connection.disconnect()

        verify { delegate.addRequestProperty("Accept", "application/json") }
        assertEquals("application/json", repository.logs.value.single().requestHeaders["Accept"])
    }

    @Test
    fun `when add request property is called with nulls then should delegate without recording`() {
        connection.addRequestProperty(null, null)

        verify { delegate.addRequestProperty(null, null) }
    }

    @Test
    fun `when get request property is called then should delegate to the wrapped connection`() {
        every { delegate.getRequestProperty("Accept") } returns "application/json"

        assertEquals("application/json", connection.getRequestProperty("Accept"))
    }

    @Test
    fun `when get request properties is called then should delegate to the wrapped connection`() {
        val properties = mutableMapOf("Accept" to mutableListOf("application/json"))
        every { delegate.requestProperties } returns properties

        assertEquals(properties, connection.requestProperties)
    }

    @Test
    fun `when get header field by name is called then should delegate to the wrapped connection`() {
        every { delegate.getHeaderField("Content-Type") } returns "application/json"

        assertEquals("application/json", connection.getHeaderField("Content-Type"))
    }

    @Test
    fun `when get header field by index is called then should delegate to the wrapped connection`() {
        every { delegate.getHeaderField(0) } returns "HTTP/1.1 200 OK"

        assertEquals("HTTP/1.1 200 OK", connection.getHeaderField(0))
    }

    @Test
    fun `when get header field key by index is called then should delegate to the wrapped connection`() {
        every { delegate.getHeaderFieldKey(1) } returns "Content-Type"

        assertEquals("Content-Type", connection.getHeaderFieldKey(1))
    }

    @Test
    fun `when get header fields is called then should delegate to the wrapped connection`() {
        val fields = mutableMapOf("Content-Type" to mutableListOf("application/json"))
        every { delegate.headerFields } returns fields

        assertEquals(fields, connection.headerFields)
    }

    @Test
    fun `when get header field int is called then should delegate to the wrapped connection`() {
        every { delegate.getHeaderFieldInt("Content-Length", 0) } returns 42

        assertEquals(42, connection.getHeaderFieldInt("Content-Length", 0))
    }

    @Test
    fun `when get header field long is called then should delegate to the wrapped connection`() {
        every { delegate.getHeaderFieldLong("Content-Length", 0L) } returns 100L

        assertEquals(100L, connection.getHeaderFieldLong("Content-Length", 0L))
    }

    @Test
    fun `when get header field date is called then should delegate to the wrapped connection`() {
        every { delegate.getHeaderFieldDate("Date", 0L) } returns 12345L

        assertEquals(12345L, connection.getHeaderFieldDate("Date", 0L))
    }

    @Test
    fun `when get content is called then should delegate to the wrapped connection`() {
        val content = Any()
        every { delegate.content } returns content

        assertSame(content, connection.content)
    }

    @Test
    fun `when get content with classes is called then should delegate to the wrapped connection`() {
        val classes = arrayOf(String::class.java)
        val content = "content-body"
        every { delegate.getContent(classes) } returns content

        assertSame(content, connection.getContent(classes))
    }

    @Test
    fun `when content metadata properties are requested then should delegate to the wrapped connection`() {
        every { delegate.contentType } returns "application/json"
        every { delegate.contentEncoding } returns "gzip"
        every { delegate.contentLength } returns 1024
        every { delegate.contentLengthLong } returns 1024L
        every { delegate.date } returns 123456L
        every { delegate.expiration } returns 654321L
        every { delegate.lastModified } returns 99999L

        assertEquals("application/json", connection.contentType)
        assertEquals("gzip", connection.contentEncoding)
        assertEquals(1024, connection.contentLength)
        assertEquals(1024L, connection.contentLengthLong)
        assertEquals(123456L, connection.date)
        assertEquals(654321L, connection.expiration)
        assertEquals(99999L, connection.lastModified)
    }

    @Test
    fun `when permission is requested then should delegate to the wrapped connection`() {
        val permission = mockk<Permission>()
        every { delegate.permission } returns permission

        assertSame(permission, connection.permission)
    }

    @Test
    fun `when timeouts are configured and requested then should delegate to the wrapped connection`() {
        connection.connectTimeout = TIMEOUT
        connection.readTimeout = TIMEOUT
        every { delegate.connectTimeout } returns TIMEOUT
        every { delegate.readTimeout } returns TIMEOUT

        verify { delegate.connectTimeout = TIMEOUT }
        verify { delegate.readTimeout = TIMEOUT }
        assertEquals(TIMEOUT, connection.connectTimeout)
        assertEquals(TIMEOUT, connection.readTimeout)
    }

    @Test
    fun `when streaming modes are configured then should delegate to the wrapped connection`() {
        connection.setChunkedStreamingMode(1024)
        connection.setFixedLengthStreamingMode(512)
        connection.setFixedLengthStreamingMode(2048L)

        verify { delegate.setChunkedStreamingMode(1024) }
        verify { delegate.setFixedLengthStreamingMode(512) }
        verify { delegate.setFixedLengthStreamingMode(2048L) }
    }

    @Test
    fun `when flags and cache properties are configured and requested then should delegate to the wrapped connection`() {
        connection.doInput = true
        connection.doOutput = true
        connection.allowUserInteraction = true
        connection.useCaches = true
        connection.defaultUseCaches = true
        connection.ifModifiedSince = 1000L
        connection.instanceFollowRedirects = true

        every { delegate.doInput } returns true
        every { delegate.doOutput } returns true
        every { delegate.allowUserInteraction } returns true
        every { delegate.useCaches } returns true
        every { delegate.defaultUseCaches } returns true
        every { delegate.ifModifiedSince } returns 1000L
        every { delegate.instanceFollowRedirects } returns true

        verify { delegate.doInput = true }
        verify { delegate.doOutput = true }
        verify { delegate.allowUserInteraction = true }
        verify { delegate.useCaches = true }
        verify { delegate.defaultUseCaches = true }
        verify { delegate.ifModifiedSince = 1000L }
        verify { delegate.instanceFollowRedirects = true }

        assertTrue(connection.doInput)
        assertTrue(connection.doOutput)
        assertTrue(connection.allowUserInteraction)
        assertTrue(connection.useCaches)
        assertTrue(connection.defaultUseCaches)
        assertEquals(1000L, connection.ifModifiedSince)
        assertTrue(connection.instanceFollowRedirects)
    }

    @Test
    fun `when url is requested then should delegate to the wrapped connection`() {
        assertEquals(URL(URL_VALUE), connection.url)
    }

    @Test
    fun `when to string is requested then should delegate to the wrapped connection`() {
        every { delegate.toString() } returns "MockHttpURLConnection"

        assertEquals("MockHttpURLConnection", connection.toString())
    }

    private companion object {
        const val MAX_BODY_BYTES = 1024L
        const val URL_VALUE = "http://example.com/listings"
        const val TIMEOUT = 5_000
        const val STATUS_OK = 200
        const val STATUS_SERVER_ERROR = 500
    }
}
