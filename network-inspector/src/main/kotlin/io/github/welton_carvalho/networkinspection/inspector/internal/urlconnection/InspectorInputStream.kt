package io.github.welton_carvalho.networkinspection.inspector.internal.urlconnection

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream

/** Copies up to [maxCapturedBytes] of what the caller reads; never reads on its own. */
internal class InspectorInputStream(
    private val delegate: InputStream,
    private val maxCapturedBytes: Long,
    private val onError: (IOException) -> Unit = {},
    private val onCompleted: (ByteArray) -> Unit,
) : InputStream() {

    private val buffer = ByteArrayOutputStream()
    private var completed = false

    override fun read(): Int {
        val byte = reporting { delegate.read() }
        if (byte < 0) {
            complete()
        } else if (!completed && buffer.size() < maxCapturedBytes) {
            buffer.write(byte)
        }
        return byte
    }

    override fun read(bytes: ByteArray, offset: Int, length: Int): Int {
        val count = reporting { delegate.read(bytes, offset, length) }
        if (count < 0) {
            complete()
        } else {
            val remaining = maxCapturedBytes - buffer.size()
            if (!completed && remaining > 0) buffer.write(bytes, offset, minOf(count.toLong(), remaining).toInt())
        }
        return count
    }

    override fun available(): Int = delegate.available()

    override fun skip(byteCount: Long): Long = delegate.skip(byteCount)

    override fun markSupported(): Boolean = false

    override fun close() {
        complete()
        delegate.close()
    }

    fun complete() {
        if (completed) return
        completed = true
        onCompleted(buffer.toByteArray())
        buffer.reset()
    }

    private inline fun reporting(read: () -> Int): Int = try {
        read()
    } catch (error: IOException) {
        completed = true
        onError(error)
        throw error
    }
}
