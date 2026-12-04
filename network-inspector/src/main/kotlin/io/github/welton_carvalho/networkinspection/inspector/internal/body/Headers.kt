package io.github.welton_carvalho.networkinspection.inspector.internal.body

internal const val CONTENT_TYPE = "Content-Type"
internal const val CONTENT_ENCODING = "Content-Encoding"

internal fun Map<String, String>.headerValue(name: String): String? =
    entries.firstOrNull { it.key.equals(name, ignoreCase = true) }?.value
