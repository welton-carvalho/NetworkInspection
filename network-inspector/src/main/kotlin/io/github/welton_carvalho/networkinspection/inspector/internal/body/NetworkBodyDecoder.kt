package io.github.welton_carvalho.networkinspection.inspector.internal.body

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.nio.charset.Charset
import java.util.zip.GZIPInputStream
import java.util.zip.InflaterInputStream

internal object NetworkBodyDecoder {

    private const val GZIP_FIRST_BYTE = 0x1F
    private const val GZIP_SECOND_BYTE = 0x8B
    private const val MAX_UNPRINTABLE_PERCENT = 5
    private const val BUFFER_SIZE = 8 * 1024

    /**
     * Turns captured bytes into displayable text, decompressing gzip/deflate. Never produces more than
     * [maxBodyBytes] of payload, whatever the compression ratio (zip bomb protection).
     */
    fun decode(bytes: ByteArray, headers: Map<String, String>, maxBodyBytes: Long): String? {
        if (bytes.isEmpty()) return null
        val contentType = headers.headerValue(CONTENT_TYPE)
        val limit = maxBodyBytes.coerceIn(0L, Int.MAX_VALUE.toLong() - 1).toInt()
        // One byte beyond the limit is enough to know that the payload was truncated.
        val inflated = bytes.decompress(headers.headerValue(CONTENT_ENCODING), limit + 1)
        val payload = inflated ?: bytes
        val isTruncated = payload.size > limit
        val capped = if (isTruncated) payload.copyOf(limit) else payload
        val text = capped.asText(charsetOf(contentType))
        return when {
            text == null -> capped.asBinaryPreview(
                contentType = contentType,
                totalSize = payload.size,
                sizeIsLowerBound = inflated != null && isTruncated,
            )

            isTruncated -> text + TRUNCATION_MARK
            else -> text
        }
    }

    /** Returns `null` when the bytes are not compressed or cannot be decompressed. */
    private fun ByteArray.decompress(contentEncoding: String?, maxOutput: Int): ByteArray? = when {
        isGzip() -> inflate(maxOutput) { GZIPInputStream(it) }
        contentEncoding.orEmpty().lowercase().contains("deflate") -> inflate(maxOutput) { InflaterInputStream(it) }
        else -> null
    }

    private fun ByteArray.isGzip(): Boolean =
        size > 1 && this[0].toUnsignedInt() == GZIP_FIRST_BYTE && this[1].toUnsignedInt() == GZIP_SECOND_BYTE

    private fun ByteArray.inflate(maxOutput: Int, wrap: (InputStream) -> InputStream): ByteArray? {
        val output = ByteArrayOutputStream()
        return try {
            wrap(ByteArrayInputStream(this)).use { input ->
                val buffer = ByteArray(BUFFER_SIZE)
                while (output.size() < maxOutput) {
                    val read = input.read(buffer, 0, minOf(buffer.size, maxOutput - output.size()))
                    if (read < 0) break
                    output.write(buffer, 0, read)
                }
            }
            output.toByteArray()
        } catch (ignored: IOException) {
            // A truncated stream still yields its decompressed prefix.
            output.toByteArray().takeIf { it.isNotEmpty() }
        }
    }

    private fun ByteArray.asText(charset: Charset): String? {
        val text = toString(charset)
        val unprintable = text.count { it == '�' || (it.isISOControl() && it !in "\n\r\t") }
        return text.takeIf { unprintable * 100L <= it.length.toLong() * MAX_UNPRINTABLE_PERCENT }
    }

    private fun charsetOf(contentType: String?): Charset {
        val name = contentType?.split(';')
            ?.map { it.trim() }
            ?.firstOrNull { it.startsWith("charset", ignoreCase = true) }
            ?.substringAfter('=')
            ?.trim('"')
            ?: return Charsets.UTF_8
        return try {
            Charset.forName(name)
        } catch (ignored: IllegalArgumentException) {
            Charsets.UTF_8
        }
    }
}
