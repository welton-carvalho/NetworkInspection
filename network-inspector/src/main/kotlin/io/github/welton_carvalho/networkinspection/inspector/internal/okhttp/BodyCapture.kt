package io.github.welton_carvalho.networkinspection.inspector.internal.okhttp

import okhttp3.MediaType
import okhttp3.RequestBody
import okhttp3.ResponseBody
import okio.Buffer
import okio.BufferedSink
import okio.BufferedSource
import okio.ForwardingSink
import okio.ForwardingSource
import okio.Sink
import okio.Source
import okio.buffer
import java.io.IOException

/**
 * Copies a request body while OkHttp sends it. The inspector never calls `writeTo` on its own, so a body
 * backed by a stream, which can only be read once, reaches the server intact.
 */
internal class CapturingRequestBody(
    private val delegate: RequestBody,
    private val limit: Long,
) : RequestBody() {

    private val lock = Any()
    private val captured = Buffer()
    private var exceeded = false

    override fun contentType(): MediaType? = delegate.contentType()
    override fun contentLength(): Long = delegate.contentLength()
    override fun isOneShot(): Boolean = delegate.isOneShot()
    override fun isDuplex(): Boolean = delegate.isDuplex()

    override fun writeTo(sink: BufferedSink) {
        // Retries and follow-ups write again: only the latest attempt is kept.
        synchronized(lock) {
            captured.clear()
            exceeded = false
        }
        val tee = TeeSink(sink)
        val buffered = tee.buffer()
        delegate.writeTo(buffered)
        if (!tee.isClosed) buffered.emit()
    }

    /** What was sent so far, or `null` when it did not fit in the limit. */
    fun capturedBytes(): ByteArray? = synchronized(lock) {
        if (exceeded) null else captured.snapshot().toByteArray()
    }

    private inner class TeeSink(delegate: Sink) : ForwardingSink(delegate) {
        var isClosed = false
            private set

        override fun write(source: Buffer, byteCount: Long) {
            synchronized(lock) {
                if (exceeded || captured.size + byteCount > limit) {
                    exceeded = true
                    captured.clear()
                } else {
                    source.copyTo(captured, 0L, byteCount)
                }
            }
            super.write(source, byteCount)
        }

        override fun close() {
            isClosed = true
            super.close()
        }
    }
}

/**
 * Copies a response body while the app reads it, never reading ahead, so a response without a declared
 * length is delivered as it arrives.
 *
 * [onFinished] runs once: when the end is reached, when more than [limit] bytes were read, when reading
 * fails or when the app closes the body. `complete` is false if the app stopped before the end.
 */
internal class CapturingResponseBody(
    private val delegate: ResponseBody,
    private val limit: Long,
    private val onFinished: (bytes: ByteArray, complete: Boolean, error: IOException?) -> Unit,
) : ResponseBody() {

    private val source: BufferedSource by lazy { TeeSource(delegate.source()).buffer() }

    override fun contentType(): MediaType? = delegate.contentType()
    override fun contentLength(): Long = delegate.contentLength()
    override fun source(): BufferedSource = source

    private inner class TeeSource(delegate: Source) : ForwardingSource(delegate) {
        private val captured = Buffer()
        private var finished = false

        override fun read(sink: Buffer, byteCount: Long): Long {
            val read = try {
                super.read(sink, byteCount)
            } catch (error: IOException) {
                finish(complete = false, error = error)
                throw error
            }
            if (read < 0L) {
                finish(complete = true)
            } else if (!finished) {
                // One byte beyond the limit tells the decoder that the body was truncated.
                val room = limit + 1 - captured.size
                sink.copyTo(captured, sink.size - read, minOf(read, room))
                if (captured.size > limit) finish(complete = true)
            }
            return read
        }

        override fun close() {
            finish(complete = false)
            super.close()
        }

        private fun finish(complete: Boolean, error: IOException? = null) {
            if (finished) return
            finished = true
            val bytes = captured.readByteArray()
            runCatching { onFinished(bytes, complete, error) }
        }
    }
}
