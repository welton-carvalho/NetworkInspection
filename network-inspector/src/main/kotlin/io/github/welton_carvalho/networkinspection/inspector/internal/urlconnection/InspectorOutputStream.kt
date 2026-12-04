package io.github.welton_carvalho.networkinspection.inspector.internal.urlconnection

import java.io.ByteArrayOutputStream
import java.io.OutputStream

/** Forwards every byte and keeps a copy of at most [maxCapturedBytes]. */
internal class InspectorOutputStream(
    private val delegate: OutputStream,
    private val maxCapturedBytes: Long,
    private val onCompleted: (ByteArray) -> Unit,
) : OutputStream() {

    private val buffer = ByteArrayOutputStream()
    private var completed = false

    override fun write(byte: Int) {
        delegate.write(byte)
        if (!completed && buffer.size() < maxCapturedBytes) buffer.write(byte)
    }

    override fun write(bytes: ByteArray, offset: Int, length: Int) {
        delegate.write(bytes, offset, length)
        val remaining = maxCapturedBytes - buffer.size()
        if (!completed && remaining > 0) buffer.write(bytes, offset, minOf(length.toLong(), remaining).toInt())
    }

    override fun flush() = delegate.flush()

    override fun close() {
        complete()
        delegate.close()
    }

    /** Publishes what was written; called on close or when the response is obtained. */
    fun complete() {
        if (completed) return
        completed = true
        onCompleted(buffer.toByteArray())
        buffer.reset()
    }
}
