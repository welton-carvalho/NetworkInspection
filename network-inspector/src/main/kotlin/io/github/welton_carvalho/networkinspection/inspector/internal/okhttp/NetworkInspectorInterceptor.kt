package io.github.welton_carvalho.networkinspection.inspector.internal.okhttp

import io.github.welton_carvalho.networkinspection.inspector.NetworkInspectorConfig
import io.github.welton_carvalho.networkinspection.inspector.internal.InspectorRuntime
import io.github.welton_carvalho.networkinspection.inspector.internal.body.BodySkipReason
import io.github.welton_carvalho.networkinspection.inspector.internal.body.CONTENT_TYPE
import io.github.welton_carvalho.networkinspection.inspector.internal.body.NetworkBodyDecoder
import io.github.welton_carvalho.networkinspection.inspector.internal.body.TRUNCATION_MARK
import io.github.welton_carvalho.networkinspection.inspector.internal.body.headerValue
import io.github.welton_carvalho.networkinspection.inspector.internal.body.isStreamingContentType
import io.github.welton_carvalho.networkinspection.inspector.internal.body.isTextualContentType
import io.github.welton_carvalho.networkinspection.inspector.internal.body.isTruncatedBody
import io.github.welton_carvalho.networkinspection.inspector.internal.data.NetworkLogEntry
import io.github.welton_carvalho.networkinspection.inspector.internal.data.NetworkLogRepository
import okhttp3.Headers
import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.Response
import okhttp3.ResponseBody
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Application interceptor. Inspection is isolated in `runCatching`: it never changes or breaks traffic.
 * Only OkHttp APIs that are binary compatible between 4.12 and 5.x may be used here.
 */
internal class NetworkInspectorInterceptor(val automatic: Boolean) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val session = runCatching { startSession(original) }.getOrNull()
        val request = session?.request ?: original
        val response = try {
            chain.proceed(request)
        } catch (error: Throwable) {
            runCatching { session?.fail(error) }
            throw error
        }
        return runCatching { session?.complete(response) }.getOrNull() ?: response
    }

    private fun startSession(request: Request): Session? {
        val config = InspectorRuntime.activeConfig() ?: return null
        val body = request.body
        val skipped = body?.let { runCatching { it.skipReason(config.maxBodyBytes) }.getOrNull() }
        val capture = if (body == null || skipped != null) {
            null
        } else {
            CapturingRequestBody(body, config.maxBodyBytes)
        }
        val entry = NetworkLogEntry(
            url = request.url.toString(),
            method = request.method,
            requestHeaders = runCatching { request.loggedHeaders() }.getOrDefault(emptyMap()),
            requestBody = skipped?.marker,
        )
        val sent = if (capture == null) request else request.newBuilder().method(request.method, capture).build()
        val repository = InspectorRuntime.repository
        repository.add(entry)
        return Session(repository, config, entry, sent, capture)
    }

    private class Session(
        private val repository: NetworkLogRepository,
        private val config: NetworkInspectorConfig,
        private var entry: NetworkLogEntry,
        val request: Request,
        private val capture: CapturingRequestBody?,
    ) {
        private val startNanos = System.nanoTime()

        private fun elapsedMs(): Long = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNanos)

        private fun publish(updated: NetworkLogEntry) {
            entry = updated
            repository.update(updated)
        }

        /** Known only after OkHttp has written the body. */
        private fun sentBody(): String? {
            val capture = capture ?: return entry.requestBody
            val bytes = capture.capturedBytes() ?: return BodySkipReason.TOO_LARGE.marker
            return runCatching { NetworkBodyDecoder.decode(bytes, entry.requestHeaders, config.maxBodyBytes) }
                .getOrNull()
        }

        fun fail(error: Throwable) {
            publish(
                entry.copy(
                    requestBody = sentBody(),
                    error = error.localizedMessage ?: error.toString(),
                    durationMs = elapsedMs(),
                    isCompleted = true,
                ),
            )
        }

        /** Returns the response to hand to the app, which may have a body that records what is read. */
        fun complete(response: Response): Response {
            val headers = response.headers.toLogMap()
            publish(
                entry.copy(
                    requestBody = sentBody(),
                    statusCode = response.code,
                    durationMs = elapsedMs(),
                    responseHeaders = headers,
                    isCompleted = true,
                ),
            )
            // Nullable on OkHttp 4.x.
            val body: ResponseBody? = response.body
            val contentType = headers.headerValue(CONTENT_TYPE) ?: body?.contentType()?.toString()
            val limit = config.maxBodyBytes
            val skipped = when {
                response.code == SWITCHING_PROTOCOLS -> BodySkipReason.PROTOCOL_UPGRADE
                request.body?.isDuplex() == true -> BodySkipReason.DUPLEX
                isStreamingContentType(contentType) -> BodySkipReason.STREAMING
                else -> null
            }
            return when {
                skipped != null -> response.also { publishBody(skipped.marker) }
                body == null -> response
                // The server declared a small size, so reading it here is bounded.
                body.contentLength() in 0..limit -> response.also {
                    val bytes = response.peekBody(limit + 1).bytes()
                    publishBody(NetworkBodyDecoder.decode(bytes, headers, limit))
                }

                isTextualContentType(contentType) -> response.newBuilder()
                    .body(CapturingResponseBody(body, limit) { bytes, complete, error ->
                        onResponseRead(bytes, complete, error)
                    })
                    .build()

                else -> response.also { publishBody(BodySkipReason.UNKNOWN_BINARY.marker) }
            }
        }

        private fun onResponseRead(bytes: ByteArray, complete: Boolean, error: IOException?) {
            val limit = config.maxBodyBytes
            val text = NetworkBodyDecoder.decode(bytes, entry.responseHeaders, limit)
            val body = when {
                complete -> text
                text == null -> BodySkipReason.NOT_READ.marker.takeIf { error == null }
                text.isTruncatedBody() -> text
                else -> text + TRUNCATION_MARK
            }
            publish(
                entry.copy(
                    responseBody = body,
                    error = error?.let { it.localizedMessage ?: it.toString() },
                    durationMs = elapsedMs(),
                ),
            )
        }

        private fun publishBody(body: String?) = publish(entry.copy(responseBody = body, durationMs = elapsedMs()))
    }
}

private fun RequestBody.skipReason(limit: Long): BodySkipReason? = when {
    isDuplex() -> BodySkipReason.DUPLEX
    contentLength() > limit -> BodySkipReason.TOO_LARGE
    else -> null
}

private const val SWITCHING_PROTOCOLS = 101

private fun Headers.toLogMap(): Map<String, String> {
    val result = LinkedHashMap<String, String>(size)
    for (index in 0 until size) {
        val name = name(index)
        val value = value(index)
        val current = result[name]
        result[name] = if (current == null) value else "$current, $value"
    }
    return result
}

private fun Request.loggedHeaders(): Map<String, String> {
    val headers = headers.toLogMap()
    val contentType = body?.contentType()?.toString()
    return if (headers.headerValue(CONTENT_TYPE) != null || contentType == null) {
        headers
    } else {
        headers + (CONTENT_TYPE to contentType)
    }
}
