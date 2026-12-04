package io.github.welton_carvalho.networkinspection.inspector.internal.urlconnection

import io.github.welton_carvalho.networkinspection.inspector.internal.body.BodySkipReason
import io.github.welton_carvalho.networkinspection.inspector.internal.body.isStreamingContentType
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.Permission

private const val FIRST_ERROR_STATUS = 400

/**
 * Delegating connection. The delegate is always called first and its behaviour (return values and
 * exceptions) is preserved; recording happens afterwards.
 */
@Suppress("TooManyFunctions")
internal class InspectorHttpUrlConnection(
    private val delegate: HttpURLConnection,
    private val recorder: UrlConnectionRecorder,
) : HttpURLConnection(delegate.url) {

    private var recordedOutputStream: InspectorOutputStream? = null
    private var recordedInputStream: InputStream? = null
    private var recordedErrorStream: InputStream? = null

    override fun connect() {
        recording { delegate.connect() }
        recordStart()
    }

    override fun disconnect() {
        recordedOutputStream?.complete()
        (recordedInputStream as? InspectorInputStream)?.complete()
        (recordedErrorStream as? InspectorInputStream)?.complete()
        recorder.onFinished()
        delegate.disconnect()
    }

    override fun usingProxy(): Boolean = delegate.usingProxy()

    override fun getOutputStream(): OutputStream {
        recordedOutputStream?.let { return it }
        val stream = recording { delegate.outputStream }
        // The method may change from GET to POST once the output stream is requested.
        recordStart()
        return InspectorOutputStream(stream, recorder.maxBodyBytes + 1, recorder::onRequestBody)
            .also { recordedOutputStream = it }
    }

    override fun getInputStream(): InputStream {
        recordedInputStream?.let { return it }
        val stream = try {
            delegate.inputStream
        } catch (error: Throwable) {
            onInputStreamFailure(error)
            throw error
        }
        recordResponse()
        return inspected(stream).also { recordedInputStream = it }
    }

    /** A 4xx/5xx makes `getInputStream` throw: that is a response, not a transport error. */
    private fun onInputStreamFailure(error: Throwable) {
        val status = if (error is IOException) runCatching { delegate.responseCode }.getOrDefault(-1) else -1
        if (status >= FIRST_ERROR_STATUS) {
            recordResponse()
            recorder.onFinished()
        } else {
            recordFailure(error)
        }
    }

    override fun getErrorStream(): InputStream? {
        recordedErrorStream?.let { return it }
        // Does not connect: without a response the delegate returns null and nothing is recorded.
        val stream = delegate.errorStream ?: return null
        recordResponse()
        return inspected(stream).also { recordedErrorStream = it }
    }

    private fun inspected(stream: InputStream): InputStream {
        if (isStreamingContentType(runCatching { delegate.contentType }.getOrNull())) {
            recorder.onResponseBodySkipped(BodySkipReason.STREAMING.marker)
            return stream
        }
        return InspectorInputStream(
            delegate = stream,
            maxCapturedBytes = recorder.maxBodyBytes + 1,
            onError = recorder::onError,
            onCompleted = recorder::onResponseBody,
        )
    }

    override fun getResponseCode(): Int {
        val code = recording { delegate.responseCode }
        recordResponse()
        return code
    }

    override fun getResponseMessage(): String? {
        val message = recording { delegate.responseMessage }
        recordResponse()
        return message
    }

    override fun setRequestMethod(method: String) {
        delegate.requestMethod = method
        recorder.onMethod(method)
    }

    override fun getRequestMethod(): String = delegate.requestMethod

    override fun setRequestProperty(key: String?, value: String?) {
        delegate.setRequestProperty(key, value)
        if (key != null) recorder.onSetRequestHeader(key, value)
    }

    override fun addRequestProperty(key: String?, value: String?) {
        delegate.addRequestProperty(key, value)
        if (key != null && value != null) recorder.onAddRequestHeader(key, value)
    }

    override fun getRequestProperty(key: String?): String? = delegate.getRequestProperty(key)

    override fun getRequestProperties(): MutableMap<String, MutableList<String>> = delegate.requestProperties

    override fun getHeaderField(name: String?): String? = responding { delegate.getHeaderField(name) }

    override fun getHeaderField(index: Int): String? = responding { delegate.getHeaderField(index) }

    override fun getHeaderFieldKey(index: Int): String? = responding { delegate.getHeaderFieldKey(index) }

    override fun getHeaderFields(): MutableMap<String, MutableList<String>> =
        responding { delegate.headerFields }

    override fun getHeaderFieldInt(name: String?, defaultValue: Int): Int =
        responding { delegate.getHeaderFieldInt(name, defaultValue) }

    override fun getHeaderFieldLong(name: String?, defaultValue: Long): Long =
        responding { delegate.getHeaderFieldLong(name, defaultValue) }

    override fun getHeaderFieldDate(name: String?, defaultValue: Long): Long =
        responding { delegate.getHeaderFieldDate(name, defaultValue) }

    override fun getContent(): Any? = responding { delegate.content }

    override fun getContent(classes: Array<out Class<*>>): Any? = responding { delegate.getContent(classes) }

    override fun getContentType(): String? = responding { delegate.contentType }

    override fun getContentEncoding(): String? = responding { delegate.contentEncoding }

    override fun getContentLength(): Int = responding { delegate.contentLength }

    override fun getContentLengthLong(): Long = responding { delegate.contentLengthLong }

    override fun getDate(): Long = responding { delegate.date }

    override fun getExpiration(): Long = responding { delegate.expiration }

    override fun getLastModified(): Long = responding { delegate.lastModified }

    override fun getPermission(): Permission = delegate.permission

    override fun setConnectTimeout(timeout: Int) {
        delegate.connectTimeout = timeout
    }

    override fun getConnectTimeout(): Int = delegate.connectTimeout

    override fun setReadTimeout(timeout: Int) {
        delegate.readTimeout = timeout
    }

    override fun getReadTimeout(): Int = delegate.readTimeout

    override fun setDoInput(doInput: Boolean) {
        delegate.doInput = doInput
    }

    override fun getDoInput(): Boolean = delegate.doInput

    override fun setDoOutput(doOutput: Boolean) {
        delegate.doOutput = doOutput
    }

    override fun getDoOutput(): Boolean = delegate.doOutput

    override fun setAllowUserInteraction(allowUserInteraction: Boolean) {
        delegate.allowUserInteraction = allowUserInteraction
    }

    override fun getAllowUserInteraction(): Boolean = delegate.allowUserInteraction

    override fun setUseCaches(useCaches: Boolean) {
        delegate.useCaches = useCaches
    }

    override fun getUseCaches(): Boolean = delegate.useCaches

    override fun setDefaultUseCaches(defaultUseCaches: Boolean) {
        delegate.defaultUseCaches = defaultUseCaches
    }

    override fun getDefaultUseCaches(): Boolean = delegate.defaultUseCaches

    override fun setIfModifiedSince(ifModifiedSince: Long) {
        delegate.ifModifiedSince = ifModifiedSince
    }

    override fun getIfModifiedSince(): Long = delegate.ifModifiedSince

    override fun setInstanceFollowRedirects(followRedirects: Boolean) {
        delegate.instanceFollowRedirects = followRedirects
    }

    override fun getInstanceFollowRedirects(): Boolean = delegate.instanceFollowRedirects

    override fun setChunkedStreamingMode(chunkLength: Int) = delegate.setChunkedStreamingMode(chunkLength)

    override fun setFixedLengthStreamingMode(contentLength: Int) =
        delegate.setFixedLengthStreamingMode(contentLength)

    override fun setFixedLengthStreamingMode(contentLength: Long) =
        delegate.setFixedLengthStreamingMode(contentLength)

    override fun getURL(): URL = delegate.url

    override fun toString(): String = delegate.toString()

    /** Runs a call that may reach the network, recording its failure. */
    private inline fun <T> recording(call: () -> T): T = try {
        call()
    } catch (error: Throwable) {
        recordFailure(error)
        throw error
    }

    /** For header accessors, which implicitly obtain the response. */
    private inline fun <T> responding(call: () -> T): T {
        val result = recording(call)
        recordResponse()
        return result
    }

    private fun recordStart() {
        runCatching { recorder.onMethod(delegate.requestMethod.orEmpty().ifEmpty { "GET" }) }
        recorder.onStarted()
    }

    private fun recordFailure(error: Throwable) {
        recordStart()
        recordedOutputStream?.complete()
        recorder.onError(error)
    }

    private fun recordResponse() {
        if (recorder.isResponseRecorded) return
        try {
            val status = delegate.responseCode
            recordStart()
            recordedOutputStream?.complete()
            recorder.onResponse(status, responseHeaders())
        } catch (error: IOException) {
            recordFailure(error)
        } catch (ignored: RuntimeException) {
            // Inspection must never break the caller.
        }
    }

    private fun responseHeaders(): Map<String, List<String>> {
        val headers: Map<String?, List<String>> = delegate.headerFields ?: return emptyMap()
        val result = LinkedHashMap<String, List<String>>(headers.size)
        for ((name, values) in headers) {
            if (name != null) result[name] = values
        }
        return result
    }
}
