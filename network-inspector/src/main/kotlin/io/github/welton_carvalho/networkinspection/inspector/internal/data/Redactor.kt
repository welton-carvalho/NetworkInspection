package io.github.welton_carvalho.networkinspection.inspector.internal.data

import io.github.welton_carvalho.networkinspection.inspector.NetworkInspectorConfig
import io.github.welton_carvalho.networkinspection.inspector.internal.body.CONTENT_TYPE
import io.github.welton_carvalho.networkinspection.inspector.internal.body.TRUNCATION_MARK
import io.github.welton_carvalho.networkinspection.inspector.internal.body.headerValue
import java.net.URLDecoder

private val URL_USER_INFO = Regex("(://)[^/?#\\s]*@")
private val URL_PARAMETER = Regex("([?&#])([^=&#?\\s]+)=([^&#\\s]*)")
private val MULTIPART_NAME = Regex("[;\\s]name=\"([^\"]*)\"")

/**
 * Masks secrets by header name and by field name. Field names are compared ignoring case, `_` and `-`,
 * so `access_token` also matches `accessToken`.
 */
internal class Redactor(private val config: NetworkInspectorConfig) {

    private val mask = config.redactionMask
    private val fields = config.redactFields.mapTo(HashSet()) { it.normalized() }

    fun redact(entry: NetworkLogEntry): NetworkLogEntry = entry.copy(
        url = url(entry.url),
        requestHeaders = headers(entry.requestHeaders),
        requestBody = entry.requestBody?.let { body(it, entry.requestHeaders.headerValue(CONTENT_TYPE)) },
        responseHeaders = headers(entry.responseHeaders),
        responseBody = entry.responseBody?.let { body(it, entry.responseHeaders.headerValue(CONTENT_TYPE)) },
        error = entry.error?.let(::url),
    )

    private fun headers(headers: Map<String, String>): Map<String, String> = headers.mapValues { (name, value) ->
        if (config.redactHeaders.any { it.equals(name, ignoreCase = true) }) mask else url(value)
    }

    /** Works on a URL or on any text that mentions one, such as an error message or a `Location` header. */
    private fun url(text: String): String {
        if (fields.isEmpty()) return text
        val withoutUser = URL_USER_INFO.replace(text) { it.groupValues[1] + mask + "@" }
        return URL_PARAMETER.replace(withoutUser) { match ->
            val (separator, name) = match.destructured
            if (isSensitive(name)) "$separator$name=$mask" else match.value
        }
    }

    private fun body(body: String, contentType: String?): String {
        if (fields.isEmpty()) return body
        val suffix = if (body.endsWith(TRUNCATION_MARK)) TRUNCATION_MARK else ""
        val content = body.removeSuffix(suffix)
        val type = contentType.orEmpty().lowercase()
        val redacted = when {
            type.startsWith("application/x-www-form-urlencoded") -> form(content)
            type.startsWith("multipart/") -> multipart(content)
            else -> json(content)
        }
        return redacted + suffix
    }

    private fun form(content: String): String = content.split('&').joinToString("&") { pair ->
        val name = pair.substringBefore('=')
        if ('=' in pair && isSensitive(name)) "$name=$mask" else pair
    }

    private fun multipart(content: String): String {
        val boundary = content.lineSequence().first().trimEnd()
        if (!boundary.startsWith("--")) return content
        return content.split(boundary).joinToString(boundary) { part ->
            val headerEnd = part.indexOf("\r\n\r\n")
            val name = if (headerEnd < 0) null else MULTIPART_NAME.find(part.substring(0, headerEnd))
            if (name != null && isSensitive(name.groupValues[1])) {
                part.substring(0, headerEnd + 4) + mask + "\r\n"
            } else {
                part
            }
        }
    }

    /**
     * Replaces the value of every sensitive `"name": value`. A scanner rather than a parser, so that it also
     * works on truncated or line delimited JSON.
     */
    private fun json(content: String): String {
        val result = StringBuilder(content.length)
        var copied = 0
        var index = content.indexOf('"')
        while (index >= 0) {
            val end = content.stringEnd(index)
            var next = content.skipSpaces(end)
            if (content.getOrNull(next) == ':' && isSensitive(content.substring(index + 1, maxOf(index + 1, end - 1)))) {
                next = content.skipSpaces(next + 1)
                val valueEnd = content.valueEnd(next)
                result.append(content, copied, next).append('"').append(mask).append('"')
                copied = valueEnd
                index = content.indexOf('"', valueEnd)
            } else {
                index = content.indexOf('"', end)
            }
        }
        return if (copied == 0) content else result.append(content, copied, content.length).toString()
    }

    private fun isSensitive(name: String): Boolean {
        val decoded = runCatching { URLDecoder.decode(name, "UTF-8") }.getOrDefault(name)
        return decoded.normalized() in fields
    }
}

private fun String.normalized(): String = lowercase().replace("_", "").replace("-", "")

private fun String.skipSpaces(from: Int): Int {
    var index = from
    while (index < length && this[index].isWhitespace()) index++
    return index
}

/** Index after the closing quote of the string opened at [start], or the length if it never closes. */
private fun String.stringEnd(start: Int): Int {
    var index = start + 1
    while (index < length) {
        when (this[index]) {
            '\\' -> index++
            '"' -> return index + 1
        }
        index++
    }
    return length
}

/** Index after the string, number, literal, object or array starting at [start]. */
private fun String.valueEnd(start: Int): Int {
    var depth = 0
    var index = start
    while (index < length) {
        when (this[index]) {
            '"' -> {
                index = stringEnd(index)
                if (depth == 0) return index
                continue
            }

            '{', '[' -> depth++
            '}', ']' -> {
                if (depth == 0) return index
                depth--
                if (depth == 0) return index + 1
            }

            ',' -> if (depth == 0) return index
        }
        index++
    }
    return length
}
