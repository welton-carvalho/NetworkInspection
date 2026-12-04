package io.github.welton_carvalho.networkinspection.inspector.internal.ui

import io.github.welton_carvalho.networkinspection.inspector.internal.data.NetworkLogEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NetworkLogFilterTest {

    private val logFilter = NetworkLogFilter()

    private val entries = listOf(
        entry(id = "listings", url = "https://api.example.com/listings", method = "GET", statusCode = 200),
        entry(id = "leads", url = "https://api.example.com/leads", method = "POST", statusCode = 500),
        entry(id = "assets", url = "https://cdn.example.com.br/assets", method = "GET", statusCode = null)
    )

    @Test
    fun `when the query is empty then every entry should be kept`() {
        assertEquals(entries, logFilter.apply(entries, query = ""))
    }

    @Test
    fun `when the query has only blanks then every entry should be kept`() {
        assertEquals(entries, logFilter.apply(entries, query = "   "))
    }

    @Test
    fun `when the query matches part of the url then only those entries should be kept`() {
        val filtered = logFilter.apply(entries, query = "cdn.example")

        assertEquals(listOf("assets"), filtered.map { it.id })
    }

    @Test
    fun `when the query matches part of the path then only those entries should be kept`() {
        val filtered = logFilter.apply(entries, query = "lead")

        assertEquals(listOf("leads"), filtered.map { it.id })
    }

    @Test
    fun `when the query matches the method then only those entries should be kept`() {
        val filtered = logFilter.apply(entries, query = "post")

        assertEquals(listOf("leads"), filtered.map { it.id })
    }

    @Test
    fun `when the query matches the status code then only those entries should be kept`() {
        val filtered = logFilter.apply(entries, query = "500")

        assertEquals(listOf("leads"), filtered.map { it.id })
    }

    @Test
    fun `when the query has a different case then it should still match`() {
        val filtered = logFilter.apply(entries, query = "LISTINGS")

        assertEquals(listOf("listings"), filtered.map { it.id })
    }

    @Test
    fun `when the query is surrounded by blanks then it should be trimmed before matching`() {
        val filtered = logFilter.apply(entries, query = "  assets  ")

        assertEquals(listOf("assets"), filtered.map { it.id })
    }

    @Test
    fun `when the query matches nothing then the result should be empty`() {
        assertTrue(logFilter.apply(entries, query = "favorites").isEmpty())
    }

    private fun entry(id: String, url: String, method: String, statusCode: Int?) = NetworkLogEntry(
        id = id,
        url = url,
        method = method,
        startTimeMs = 0L,
        statusCode = statusCode
    )
}
