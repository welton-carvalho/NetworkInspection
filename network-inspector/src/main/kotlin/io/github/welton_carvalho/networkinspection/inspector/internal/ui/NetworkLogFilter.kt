package io.github.welton_carvalho.networkinspection.inspector.internal.ui

import io.github.welton_carvalho.networkinspection.inspector.internal.data.NetworkLogEntry

internal class NetworkLogFilter {

    fun apply(entries: List<NetworkLogEntry>, query: String): List<NetworkLogEntry> {
        val term = query.trim()
        return if (term.isEmpty()) entries else entries.filter { entry -> entry.contains(term) }
    }

    private fun NetworkLogEntry.contains(term: String): Boolean =
        url.contains(term, ignoreCase = true) ||
            method.contains(term, ignoreCase = true) ||
            statusCode?.toString()?.contains(term) == true
}
