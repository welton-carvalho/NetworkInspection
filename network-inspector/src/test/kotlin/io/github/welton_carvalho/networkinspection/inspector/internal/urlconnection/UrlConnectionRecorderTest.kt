package io.github.welton_carvalho.networkinspection.inspector.internal.urlconnection

import io.github.welton_carvalho.networkinspection.inspector.internal.data.NetworkLogEntry
import io.github.welton_carvalho.networkinspection.inspector.internal.data.NetworkLogRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.junit.Assert.assertEquals
import org.junit.Test
import java.net.URL

class UrlConnectionRecorderTest {

    private val repository = CountingRepository()
    private val recorder = UrlConnectionRecorder(repository, maxBodyBytes = 1024L, url = URL(URL_VALUE))

    @Test
    fun `when the connection is not used then nothing is published`() {
        recorder.onMethod("POST")
        recorder.onSetRequestHeader("Accept", "application/json")
        recorder.onFinished()

        assertEquals(0, repository.saveCount)
    }

    @Test
    fun `when the response arrives then the pending headers are published with it`() {
        recorder.onSetRequestHeader("Accept", "application/json")
        recorder.onSetRequestHeader("X-Domain", "app")

        recorder.onResponse(statusCode = 200, headers = emptyMap())

        assertEquals(mapOf("Accept" to "application/json", "X-Domain" to "app"), repository.lastEntry?.requestHeaders)
        assertEquals(URL_VALUE, repository.lastEntry?.url)
    }

    @Test
    fun `when a full request is recorded then it publishes only on the meaningful events`() {
        recorder.onMethod("POST")
        repeat(12) { recorder.onSetRequestHeader("X-Header-$it", "$it") }
        recorder.onStarted()
        recorder.onStarted()
        recorder.onRequestBody(BODY.toByteArray())
        recorder.onResponse(statusCode = 200, headers = emptyMap())
        recorder.onResponse(statusCode = 200, headers = emptyMap())
        recorder.onResponseBody(BODY.toByteArray())
        recorder.onFinished()

        assertEquals(4, repository.saveCount)
        assertEquals(BODY, repository.lastEntry?.responseBody)
    }

    private class CountingRepository : NetworkLogRepository {
        var saveCount = 0
            private set
        var lastEntry: NetworkLogEntry? = null
            private set

        override val logs: StateFlow<List<NetworkLogEntry>> = MutableStateFlow(emptyList())

        override fun add(entry: NetworkLogEntry) = record(entry)
        override fun update(entry: NetworkLogEntry) = record(entry)
        override fun clear() = Unit

        private fun record(entry: NetworkLogEntry) {
            saveCount++
            lastEntry = entry
        }
    }

    private companion object {
        const val URL_VALUE = "https://api.example.com/items"
        const val BODY = """{"id":"123"}"""
    }
}
