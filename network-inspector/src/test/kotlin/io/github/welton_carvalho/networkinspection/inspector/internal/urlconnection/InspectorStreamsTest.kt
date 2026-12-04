package io.github.welton_carvalho.networkinspection.inspector.internal.urlconnection

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

class InspectorStreamsTest {

    @Test
    fun `when the input stream is fully read then should deliver every byte to the caller`() {
        val captured = mutableListOf<String>()
        val stream = inspectorInputStream(CONTENT, MAX_BODY_BYTES, captured)

        val read = stream.use { it.readBytes().decodeToString() }

        assertEquals(CONTENT, read)
        assertEquals(listOf(CONTENT), captured)
    }

    @Test
    fun `when the input exceeds maxBodyBytes then should record only the allowed prefix`() {
        val captured = mutableListOf<String>()
        val stream = inspectorInputStream(CONTENT, TRUNCATED_LENGTH.toLong(), captured)

        val read = stream.use { it.readBytes().decodeToString() }

        assertEquals(CONTENT, read)
        assertEquals(listOf(CONTENT.take(TRUNCATED_LENGTH)), captured)
    }

    @Test
    fun `when the input stream is closed after eof then should record only once`() {
        val captured = mutableListOf<String>()
        val stream = inspectorInputStream(CONTENT, MAX_BODY_BYTES, captured)

        stream.readBytes()
        stream.close()
        stream.close()

        assertEquals(1, captured.size)
    }

    @Test
    fun `when bytes are written then should forward them and record the payload`() {
        val captured = mutableListOf<String>()
        val target = ByteArrayOutputStream()
        val stream = InspectorOutputStream(target, MAX_BODY_BYTES) { captured += it.decodeToString() }

        stream.use { it.write(CONTENT.toByteArray()) }

        assertEquals(CONTENT, target.toByteArray().decodeToString())
        assertEquals(listOf(CONTENT), captured)
    }

    @Test
    fun `when the output exceeds maxBodyBytes then should record only the allowed prefix`() {
        val captured = mutableListOf<String>()
        val target = ByteArrayOutputStream()
        val stream = InspectorOutputStream(target, TRUNCATED_LENGTH.toLong()) { captured += it.decodeToString() }

        stream.use { it.write(CONTENT.toByteArray()) }

        assertEquals(CONTENT, target.toByteArray().decodeToString())
        assertEquals(listOf(CONTENT.take(TRUNCATED_LENGTH)), captured)
    }

    private fun inspectorInputStream(
        content: String,
        maxBodyBytes: Long,
        captured: MutableList<String>
    ) = InspectorInputStream(
        delegate = ByteArrayInputStream(content.toByteArray()),
        maxCapturedBytes = maxBodyBytes,
        onCompleted = { captured += it.decodeToString() }
    )

    private companion object {
        const val CONTENT = """{"listings":[1,2,3]}"""
        const val MAX_BODY_BYTES = 1024L
        const val TRUNCATED_LENGTH = 6
    }
}
