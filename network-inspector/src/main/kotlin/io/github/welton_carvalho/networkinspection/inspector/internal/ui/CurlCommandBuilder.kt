package io.github.welton_carvalho.networkinspection.inspector.internal.ui

import io.github.welton_carvalho.networkinspection.inspector.internal.body.isBinaryPreview
import io.github.welton_carvalho.networkinspection.inspector.internal.body.isOmittedBody
import io.github.welton_carvalho.networkinspection.inspector.internal.body.isTruncatedBody
import io.github.welton_carvalho.networkinspection.inspector.internal.data.NetworkLogEntry

private const val LINE_BREAK = " \\\n  "
private const val BYTE_MASK = 0xFF
private val WIRE_ENCODING_HEADERS = setOf("content-encoding", "content-length", "transfer-encoding")

internal class CurlCommandBuilder {

    fun build(entry: NetworkLogEntry): String = buildString {
        val method = if (entry.method.all { it in 'A'..'Z' }) entry.method else entry.method.quoted()
        append("curl -X $method ${entry.url.quoted()}")
        entry.requestHeaders
            .filterKeys { name -> name.lowercase() !in WIRE_ENCODING_HEADERS }
            .forEach { (name, value) -> append("$LINE_BREAK-H ${"$name: $value".quoted()}") }
        entry.requestBody
            ?.takeIf { body -> body.isReproducible() }
            ?.let { body -> append("$LINE_BREAK--data-raw ${body.quoted()}") }
    }

    private fun String.isReproducible(): Boolean =
        isNotBlank() && !isBinaryPreview() && !isTruncatedBody() && !isOmittedBody()

    /**
     * Single quotes keep everything literal, control characters included, and those can act on the terminal
     * where the command is pasted. Such values use ANSI-C quoting, which spells them out.
     */
    private fun String.quoted(): String =
        if (any { it.isUnsafeControl() }) ansiQuoted() else "'${replace("'", "'\\''")}'"

    private fun Char.isUnsafeControl(): Boolean = isISOControl() && this != '\n' && this != '\t'

    private fun String.ansiQuoted(): String = buildString {
        append("$'")
        for (char in this@ansiQuoted) {
            when {
                char == '\\' -> append("\\\\")
                char == '\'' -> append("\\'")
                char == '\n' -> append("\\n")
                char == '\r' -> append("\\r")
                char == '\t' -> append("\\t")
                // Written byte by byte (UTF-8), which every shell with ANSI-C quoting understands.
                char.isISOControl() -> char.toString().toByteArray().forEach { byte ->
                    append("\\x%02x".format(byte.toInt() and BYTE_MASK))
                }

                else -> append(char)
            }
        }
        append('\'')
    }
}
