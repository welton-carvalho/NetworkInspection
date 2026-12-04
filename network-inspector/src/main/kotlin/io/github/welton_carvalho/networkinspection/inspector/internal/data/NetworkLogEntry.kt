package io.github.welton_carvalho.networkinspection.inspector.internal.data

import java.util.UUID

internal data class NetworkLogEntry(
    val id: String = UUID.randomUUID().toString(),
    val url: String,
    val method: String,
    val requestHeaders: Map<String, String> = emptyMap(),
    val requestBody: String? = null,
    val startTimeMs: Long = System.currentTimeMillis(),
    val durationMs: Long = 0L,
    val statusCode: Int? = null,
    val responseHeaders: Map<String, String> = emptyMap(),
    val responseBody: String? = null,
    val error: String? = null,
    val isCompleted: Boolean = false,
)
