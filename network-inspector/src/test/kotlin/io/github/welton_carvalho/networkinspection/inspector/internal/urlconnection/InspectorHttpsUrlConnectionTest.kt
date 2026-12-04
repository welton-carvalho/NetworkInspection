package io.github.welton_carvalho.networkinspection.inspector.internal.urlconnection

import io.github.welton_carvalho.networkinspection.inspector.NetworkInspectorConfig
import io.github.welton_carvalho.networkinspection.inspector.internal.data.InMemoryNetworkLogRepository
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.net.URL
import java.security.Permission
import java.security.Principal
import java.security.cert.Certificate
import javax.net.ssl.HostnameVerifier
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SSLSocketFactory

class InspectorHttpsUrlConnectionTest {

    private val delegate = mockk<HttpsURLConnection>(relaxed = true).also {
        every { it.url } returns URL(URL_VALUE)
    }
    private val repository = InMemoryNetworkLogRepository { NetworkInspectorConfig.Builder().build() }
    private val connection = InspectorHttpsUrlConnection(
        delegate = delegate,
        recorder = UrlConnectionRecorder(
            repository = repository,
            maxBodyBytes = MAX_BODY_BYTES,
            url = URL(URL_VALUE)
        )
    )

    @Test
    fun `when connect is called then should delegate to the wrapped connection`() {
        connection.connect()

        verify { delegate.connect() }
    }

    @Test
    fun `when disconnect is called then should delegate to the wrapped connection`() {
        connection.disconnect()

        verify { delegate.disconnect() }
    }

    @Test
    fun `when using proxy is requested then should delegate to the wrapped connection`() {
        every { delegate.usingProxy() } returns true

        assertTrue(connection.usingProxy())
    }

    @Test
    fun `when output stream is requested then should delegate to the wrapped connection`() {
        val stream = ByteArrayOutputStream()
        every { delegate.outputStream } returns stream

        assertNotNull(connection.outputStream)
        verify { delegate.outputStream }
    }

    @Test
    fun `when input stream is requested then should delegate to the wrapped connection`() {
        val stream = ByteArrayInputStream("payload".toByteArray())
        every { delegate.inputStream } returns stream

        assertNotNull(connection.inputStream)
        verify { delegate.inputStream }
    }

    @Test
    fun `when the error stream is requested then should delegate to the wrapped connection`() {
        connection.errorStream

        verify { delegate.errorStream }
    }

    @Test
    fun `when response code is requested then should delegate to the wrapped connection`() {
        every { delegate.responseCode } returns STATUS_OK

        assertEquals(STATUS_OK, connection.responseCode)
    }

    @Test
    fun `when response message is requested then should delegate to the wrapped connection`() {
        every { delegate.responseMessage } returns "OK"

        assertEquals("OK", connection.responseMessage)
    }

    @Test
    fun `when request method is configured and requested then should delegate to the wrapped connection`() {
        connection.requestMethod = "POST"

        verify { delegate.requestMethod = "POST" }
        every { delegate.requestMethod } returns "POST"
        assertEquals("POST", connection.requestMethod)
    }

    @Test
    fun `when set request property is called then should delegate to the wrapped connection`() {
        connection.setRequestProperty("Authorization", "Bearer token")

        verify { delegate.setRequestProperty("Authorization", "Bearer token") }
    }

    @Test
    fun `when add request property is called then should delegate to the wrapped connection`() {
        connection.addRequestProperty("Accept", "application/json")

        verify { delegate.addRequestProperty("Accept", "application/json") }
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
    fun `when the cipher suite is requested then should delegate to the wrapped connection`() {
        every { delegate.cipherSuite } returns CIPHER_SUITE

        assertEquals(CIPHER_SUITE, connection.cipherSuite)
    }

    @Test
    fun `when certificates are requested then should delegate to the wrapped connection`() {
        val localCerts = arrayOf(mockk<Certificate>())
        val serverCerts = arrayOf(mockk<Certificate>())
        every { delegate.localCertificates } returns localCerts
        every { delegate.serverCertificates } returns serverCerts

        assertArrayEquals(localCerts, connection.localCertificates)
        assertArrayEquals(serverCerts, connection.serverCertificates)
    }

    @Test
    fun `when principals are requested then should delegate to the wrapped connection`() {
        val peerPrincipal = mockk<Principal>()
        val localPrincipal = mockk<Principal>()
        every { delegate.peerPrincipal } returns peerPrincipal
        every { delegate.localPrincipal } returns localPrincipal

        assertSame(peerPrincipal, connection.peerPrincipal)
        assertSame(localPrincipal, connection.localPrincipal)
    }

    @Test
    fun `when the hostname verifier is configured and requested then should delegate to the wrapped connection`() {
        val verifier = HostnameVerifier { _, _ -> true }
        every { delegate.hostnameVerifier } returns verifier

        connection.hostnameVerifier = verifier

        verify { delegate.hostnameVerifier = verifier }
        assertSame(verifier, connection.hostnameVerifier)
    }

    @Test
    fun `when ssl socket factory is configured and requested then should delegate to the wrapped connection`() {
        val factory = mockk<SSLSocketFactory>()
        every { delegate.sslSocketFactory } returns factory

        connection.sslSocketFactory = factory

        verify { delegate.sslSocketFactory = factory }
        assertSame(factory, connection.sslSocketFactory)
    }

    @Test
    fun `when to string is requested then should delegate to the wrapped connection`() {
        every { delegate.toString() } returns "MockHttpsURLConnection"

        assertEquals("MockHttpsURLConnection", connection.toString())
    }

    @Test
    fun `when the connection is created then nothing is recorded until it is used`() {
        assertTrue(repository.logs.value.isEmpty())

        connection.connect()

        assertEquals(URL_VALUE, repository.logs.value.single().url)
    }

    private companion object {
        const val MAX_BODY_BYTES = 1024L
        const val URL_VALUE = "https://example.com/listings"
        const val CIPHER_SUITE = "TLS_AES_128_GCM_SHA256"
        const val TIMEOUT = 5_000
        const val STATUS_OK = 200
    }
}
