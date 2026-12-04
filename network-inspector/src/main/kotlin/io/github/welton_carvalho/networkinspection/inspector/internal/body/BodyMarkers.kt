package io.github.welton_carvalho.networkinspection.inspector.internal.body

internal const val TRUNCATION_MARK = "\n… <truncated>"
private const val NOT_CAPTURED_PREFIX = "<body not captured"

internal enum class BodySkipReason(private val description: String) {
    STREAMING("streaming content"),
    DUPLEX("duplex request"),
    NOT_READ("not read by the app"),
    TOO_LARGE("larger than maxBodyBytes"),
    UNKNOWN_BINARY("non textual content of unknown or excessive size"),
    PROTOCOL_UPGRADE("protocol upgrade"),
    ;

    val marker: String get() = "$NOT_CAPTURED_PREFIX: $description>"
}

internal fun String.isTruncatedBody(): Boolean = endsWith(TRUNCATION_MARK)

internal fun String.isOmittedBody(): Boolean = startsWith(NOT_CAPTURED_PREFIX)
