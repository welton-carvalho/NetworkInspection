package io.github.welton_carvalho.networkinspection.inspector.internal.body

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.util.zip.DeflaterOutputStream
import java.util.zip.GZIPOutputStream

class NetworkBodyDecoderTest {

    @Test
    fun `when the body is plain text then should keep it unchanged`() {
        val decoded = NetworkBodyDecoder.decode(JSON.toByteArray(), emptyMap(), MAX_BODY_BYTES)

        assertEquals(JSON, decoded)
    }

    @Test
    fun `when the body is empty then should return null`() {
        val decoded = NetworkBodyDecoder.decode(ByteArray(0), emptyMap(), MAX_BODY_BYTES)

        assertNull(decoded)
    }

    @Test
    fun `when the body is gzipped then should return the decompressed text`() {
        val decoded = NetworkBodyDecoder.decode(gzip(JSON), mapOf("Content-Encoding" to "gzip"), MAX_BODY_BYTES)

        assertEquals(JSON, decoded)
    }

    @Test
    fun `when the body is gzipped without the header then should still decompress it`() {
        val decoded = NetworkBodyDecoder.decode(gzip(JSON), emptyMap(), MAX_BODY_BYTES)

        assertEquals(JSON, decoded)
    }

    @Test
    fun `when the body is deflated then should return the decompressed text`() {
        val decoded = NetworkBodyDecoder.decode(deflate(JSON), mapOf("content-encoding" to "deflate"), MAX_BODY_BYTES)

        assertEquals(JSON, decoded)
    }

    @Test
    fun `when the gzipped body is truncated then should return the decompressed prefix`() {
        val truncated = gzip(LONG_JSON).copyOf(TRUNCATED_GZIP_LENGTH)

        val decoded = NetworkBodyDecoder.decode(truncated, mapOf("Content-Encoding" to "gzip"), MAX_BODY_BYTES)

        assertTrue(decoded.orEmpty().startsWith(LONG_JSON.take(PREFIX_LENGTH)))
    }

    @Test
    fun `when the body is binary then should return a readable preview`() {
        val decoded = NetworkBodyDecoder.decode(PROTOBUF_LIKE, mapOf("Content-Type" to PROTOBUF_TYPE), MAX_BODY_BYTES)

        assertTrue(decoded.orEmpty().startsWith("<binary $PROTOBUF_TYPE, ${PROTOBUF_LIKE.size} bytes>"))
        assertTrue(decoded.orEmpty().contains("session_start"))
        assertTrue(decoded.orEmpty().contains("hex:"))
    }

    @Test
    fun `when the content type declares a charset then should decode with it`() {
        val decoded = NetworkBodyDecoder.decode(
            bytes = LATIN_TEXT.toByteArray(Charsets.ISO_8859_1),
            headers = mapOf("Content-Type" to "text/plain; charset=ISO-8859-1"),
            maxBodyBytes = MAX_BODY_BYTES
        )

        assertEquals(LATIN_TEXT, decoded)
    }

    @Test
    fun `when the charset is unknown then should fall back to utf8`() {
        val decoded = NetworkBodyDecoder.decode(
            bytes = JSON.toByteArray(),
            headers = mapOf("Content-Type" to "application/json; charset=potato"),
            maxBodyBytes = MAX_BODY_BYTES
        )

        assertEquals(JSON, decoded)
    }

    @Test
    fun `when the decompressed body exceeds the limit then should keep only the allowed prefix`() {
        val decoded = NetworkBodyDecoder.decode(
            bytes = gzip(LONG_JSON),
            headers = mapOf("Content-Encoding" to "gzip"),
            maxBodyBytes = SMALL_LIMIT
        )

        assertEquals(LONG_JSON.take(SMALL_LIMIT.toInt()) + "\n… <truncated>", decoded)
    }

    @Test
    fun `when the body fits the limit then should not be marked as truncated`() {
        val decoded = NetworkBodyDecoder.decode(JSON.toByteArray(), emptyMap(), MAX_BODY_BYTES)

        assertFalse(decoded.orEmpty().contains("truncated"))
    }

    @Test
    fun `when a binary body is capped then the preview should report the full size`() {
        val payload = PROTOBUF_LIKE + ByteArray(PADDING_SIZE)

        val decoded = NetworkBodyDecoder.decode(
            bytes = payload,
            headers = mapOf("Content-Type" to PROTOBUF_TYPE),
            maxBodyBytes = SMALL_LIMIT
        )

        assertTrue(decoded.orEmpty().startsWith("<binary $PROTOBUF_TYPE, ${payload.size} bytes>"))
    }

    private fun gzip(content: String): ByteArray {
        val output = ByteArrayOutputStream()
        GZIPOutputStream(output).use { it.write(content.toByteArray()) }
        return output.toByteArray()
    }

    private fun deflate(content: String): ByteArray {
        val output = ByteArrayOutputStream()
        DeflaterOutputStream(output).use { it.write(content.toByteArray()) }
        return output.toByteArray()
    }

    private companion object {
        const val JSON = """{"events":[{"name":"push_click"}]}"""
        val LONG_JSON = """{"events":[""" + """{"name":"push_click"},""".repeat(200) + "]}"
        const val MAX_BODY_BYTES = 512L * 1024L
        const val SMALL_LIMIT = 32L
        const val PADDING_SIZE = 64
        const val TRUNCATED_GZIP_LENGTH = 80
        const val PREFIX_LENGTH = 20
        const val PROTOBUF_TYPE = "application/x-protobuf"
        const val LATIN_TEXT = "coração"
        val PROTOBUF_LIKE = byteArrayOf(
            0x0A, 0x0D, 0x73, 0x65, 0x73, 0x73, 0x69, 0x6F, 0x6E, 0x5F, 0x73, 0x74, 0x61, 0x72,
            0x74, 0x12, 0x00.toByte(), 0xFF.toByte(), 0xFE.toByte(), 0x01, 0x80.toByte(),
            0x00, 0x03, 0xC3.toByte(), 0x28
        )
    }
}

class NetworkBodyDecoderZipBombTest {

    @Test
    fun `when a tiny gzip expands hugely then only the limit is inflated`() {
        val output = java.io.ByteArrayOutputStream()
        java.util.zip.GZIPOutputStream(output).use { gzip ->
            val chunk = ByteArray(1024 * 1024) { 'a'.code.toByte() }
            repeat(64) { gzip.write(chunk) }
        }

        val decoded = NetworkBodyDecoder.decode(output.toByteArray(), emptyMap(), 1024L)

        org.junit.Assert.assertEquals("a".repeat(1024) + TRUNCATION_MARK, decoded)
    }
}
