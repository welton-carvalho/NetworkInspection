package io.github.welton_carvalho.networkinspection.inspector.internal.ui

import io.github.welton_carvalho.networkinspection.inspector.internal.data.NetworkLogEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NetworkLogEntryToUiModelMapperTest {

    private val mapper = NetworkLogEntryToUiModelMapper(CurlCommandBuilder())

    @Test
    fun `when the status is in the success range then the kind should be SUCCESS`() {
        val uiModel = mapper.map(entry(statusCode = STATUS_OK))

        assertEquals(NetworkInspectorStatusKind.SUCCESS, uiModel.statusKind)
        assertEquals("200", uiModel.statusCode)
    }

    @Test
    fun `when the status is an error then the kind should be FAILURE`() {
        assertEquals(
            NetworkInspectorStatusKind.FAILURE,
            mapper.map(entry(statusCode = STATUS_SERVER_ERROR)).statusKind
        )
    }

    @Test
    fun `when there is no status then the kind should be PENDING`() {
        val uiModel = mapper.map(entry())

        assertEquals(NetworkInspectorStatusKind.PENDING, uiModel.statusKind)
        assertNull(uiModel.statusCode)
    }

    @Test
    fun `when there is an error then the kind should be FAILURE even with a success status`() {
        val uiModel = mapper.map(entry(statusCode = STATUS_OK, error = ERROR_MESSAGE))

        assertEquals(NetworkInspectorStatusKind.FAILURE, uiModel.statusKind)
    }

    @Test
    fun `when the detail is mapped then headers should render one line per header`() {
        val detail = mapper.mapDetail(
            entry(requestHeaders = mapOf("Accept" to "application/json", "X-Id" to "42"))
        )

        assertEquals(
            "Accept: application/json\nX-Id: 42",
            detail.sectionContent(NetworkInspectorLogSectionKind.REQUEST_HEADERS)
        )
    }

    @Test
    fun `when a section is blank then it should not be listed`() {
        val detail = mapper.mapDetail(entry(requestBody = " "))

        assertTrue(
            detail.sections.none { it.kind == NetworkInspectorLogSectionKind.REQUEST_BODY }
        )
    }

    @Test
    fun `when the detail is mapped then the sections should follow the request response order`() {
        val detail = mapper.mapDetail(
            entry(
                requestHeaders = mapOf("Accept" to "application/json"),
                requestBody = REQUEST_BODY,
                error = ERROR_MESSAGE
            )
        )

        assertEquals(
            listOf(
                NetworkInspectorLogSectionKind.REQUEST_HEADERS,
                NetworkInspectorLogSectionKind.REQUEST_BODY,
                NetworkInspectorLogSectionKind.ERROR
            ),
            detail.sections.map { it.kind }
        )
    }

    @Test
    fun `when the detail is mapped then it should carry the curl command`() {
        val detail = mapper.mapDetail(entry(requestHeaders = mapOf("X-Id" to "42")))

        assertEquals(
            "curl -X GET 'https://example.com/listings' \\\n  -H 'X-Id: 42'",
            detail.curlCommand
        )
    }

    private fun NetworkInspectorLogDetailUiModel.sectionContent(
        kind: NetworkInspectorLogSectionKind
    ): String? = sections.firstOrNull { section -> section.kind == kind }?.content

    private fun entry(
        statusCode: Int? = null,
        error: String? = null,
        requestHeaders: Map<String, String> = emptyMap(),
        requestBody: String? = null
    ) = NetworkLogEntry(
        id = "id",
        url = "https://example.com/listings",
        method = "GET",
        requestHeaders = requestHeaders,
        requestBody = requestBody,
        startTimeMs = 0L,
        statusCode = statusCode,
        error = error
    )

    private companion object {
        const val STATUS_OK = 200
        const val STATUS_SERVER_ERROR = 500
        const val ERROR_MESSAGE = "timeout"
        const val REQUEST_BODY = """{"listingId":"123"}"""
    }
}
