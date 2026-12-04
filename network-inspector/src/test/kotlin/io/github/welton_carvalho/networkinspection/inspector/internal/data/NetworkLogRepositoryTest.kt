package io.github.welton_carvalho.networkinspection.inspector.internal.data

import io.github.welton_carvalho.networkinspection.inspector.NetworkInspectorConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NetworkLogRepositoryTest {

    private val repository = repository { maxEntries = MAX_ENTRIES }

    @Test
    fun `when entries exceed maxEntries then only the newest are kept, newest first`() {
        repeat(MAX_ENTRIES + 2) { repository.add(entry(it)) }

        assertEquals(listOf("id-4", "id-3", "id-2"), repository.ids())
    }

    @Test
    fun `when an entry is updated then it keeps its position`() {
        repository.add(entry(0))
        repository.add(entry(1))

        repository.update(entry(0).copy(statusCode = 200))

        assertEquals(listOf("id-1", "id-0"), repository.ids())
        assertEquals(200, repository.logs.value.last().statusCode)
    }

    @Test
    fun `when an evicted entry is updated then it is not resurrected`() {
        repeat(MAX_ENTRIES + 1) { repository.add(entry(it)) }

        repository.update(entry(0).copy(statusCode = 200))

        assertEquals(listOf("id-3", "id-2", "id-1"), repository.ids())
    }

    @Test
    fun `when a cleared entry is updated then it is ignored`() {
        repository.add(entry(0))
        repository.clear()

        repository.update(entry(0).copy(statusCode = 200))

        assertTrue(repository.logs.value.isEmpty())
    }

    @Test
    fun `when the bodies exceed the total limit then the oldest are evicted`() {
        val repository = repository { maxTotalBodyBytes = TOTAL_BYTES }

        repeat(3) { repository.add(entry(it).withBody()) }

        assertEquals(listOf("id-2", "id-1"), repository.ids())
    }

    @Test
    fun `when an update makes an old entry too heavy then the others are evicted instead of it`() {
        val repository = repository { maxTotalBodyBytes = TOTAL_BYTES }
        repository.add(entry(0))
        repository.add(entry(1).withBody())

        repository.update(entry(0).copy(responseBody = "x".repeat(1_000)))

        assertEquals(listOf("id-0"), repository.ids())
    }

    @Test
    fun `when sensitive headers are stored then their values are masked whatever the case`() {
        repository.add(
            entry(0).copy(
                requestHeaders = mapOf("authorization" to "Bearer secret", "Accept" to "text/plain", "COOKIE" to "a=1"),
                responseHeaders = mapOf("Set-Cookie" to "session=secret"),
            ),
        )

        val stored = repository.logs.value.single()
        assertEquals(mapOf("authorization" to "██", "Accept" to "text/plain", "COOKIE" to "██"), stored.requestHeaders)
        assertEquals(mapOf("Set-Cookie" to "██"), stored.responseHeaders)
    }

    @Test
    fun `when redaction is customized then the configured headers and mask are used`() {
        val repository = repository {
            redactHeaders = setOf("X-Api-Key")
            redactionMask = "***"
        }
        repository.add(entry(0))

        repository.update(entry(0).copy(requestHeaders = mapOf("x-api-key" to "k", "Authorization" to "visible")))

        assertEquals(
            mapOf("x-api-key" to "***", "Authorization" to "visible"),
            repository.logs.value.single().requestHeaders,
        )
    }

    private fun repository(block: NetworkInspectorConfig.Builder.() -> Unit): InMemoryNetworkLogRepository {
        val config = NetworkInspectorConfig.Builder().apply(block).build()
        return InMemoryNetworkLogRepository { config }
    }

    private fun NetworkLogRepository.ids() = logs.value.map { it.id }

    private fun NetworkLogEntry.withBody() = copy(responseBody = "x".repeat(100))

    private fun entry(index: Int) = NetworkLogEntry(id = "id-$index", url = "https://example.com/$index", method = "GET")

    private companion object {
        const val MAX_ENTRIES = 3
        const val TOTAL_BYTES = 500L
    }
}
