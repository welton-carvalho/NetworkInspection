package io.github.welton_carvalho.networkinspection.inspector.internal.body

private val STREAMING_TYPES = setOf(
    "text/event-stream",
    "multipart/x-mixed-replace",
    "application/x-ndjson",
    "application/ndjson",
    "application/stream+json",
)
private val TEXTUAL_APPLICATION_SUBTYPES = setOf(
    "json", "xml", "javascript", "x-www-form-urlencoded", "graphql", "yaml", "x-yaml", "csv",
)

private fun String?.mimeType(): String = this?.substringBefore(';')?.trim()?.lowercase().orEmpty()

/** Responses that may stay open indefinitely: their bodies are never read for inspection. */
internal fun isStreamingContentType(contentType: String?): Boolean {
    val mime = contentType.mimeType()
    return mime in STREAMING_TYPES || mime.startsWith("application/grpc")
}

internal fun isTextualContentType(contentType: String?): Boolean {
    val mime = contentType.mimeType()
    val subtype = mime.substringAfter('/', "")
    return mime.startsWith("text/") ||
        subtype in TEXTUAL_APPLICATION_SUBTYPES ||
        subtype.endsWith("+json") ||
        subtype.endsWith("+xml")
}
