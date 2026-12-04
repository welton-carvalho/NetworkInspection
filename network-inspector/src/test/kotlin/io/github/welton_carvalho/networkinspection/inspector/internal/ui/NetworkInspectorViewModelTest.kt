package io.github.welton_carvalho.networkinspection.inspector.internal.ui

import io.github.welton_carvalho.networkinspection.inspector.NetworkInspectorConfig
import io.github.welton_carvalho.networkinspection.inspector.internal.data.InMemoryNetworkLogRepository
import io.github.welton_carvalho.networkinspection.inspector.internal.data.NetworkLogEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class NetworkInspectorViewModelTest {

    private val repository = InMemoryNetworkLogRepository { NetworkInspectorConfig.Builder().build() }
    private lateinit var viewModel: NetworkInspectorViewModel

    @Before
    fun setup() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        viewModel = NetworkInspectorViewModel(
            repository = repository,
            mapper = NetworkLogEntryToUiModelMapper(CurlCommandBuilder()),
            logFilter = NetworkLogFilter()
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `when the inspector was not opened then state should be Closed`() = runTest {
        observeState()

        assertEquals(NetworkInspectorUiState.Closed, currentState())
    }

    @Test
    fun `when the inspector is opened without logs then state should be Empty`() = runTest {
        observeState()

        viewModel.onUserIntent(NetworkInspectorUserIntent.InspectorOpened)

        assertEquals(NetworkInspectorUiState.Empty, currentState())
    }

    @Test
    fun `when the inspector is opened with logs then state should be Success`() = runTest {
        observeState()
        repository.add(entry("id-1"))

        viewModel.onUserIntent(NetworkInspectorUserIntent.InspectorOpened)

        assertEquals(listOf("id-1"), successLogs().map { it.id })
    }

    @Test
    fun `when the inspector is dismissed then state should be Closed again`() = runTest {
        observeState()
        repository.add(entry("id-1"))
        viewModel.onUserIntent(NetworkInspectorUserIntent.InspectorOpened)

        viewModel.onUserIntent(NetworkInspectorUserIntent.InspectorDismissed)

        assertEquals(NetworkInspectorUiState.Closed, currentState())
    }

    @Test
    fun `when a log is selected then state should be Detail with its content`() = runTest {
        observeState()
        repository.add(entry("id-1", requestBody = REQUEST_BODY))
        viewModel.onUserIntent(NetworkInspectorUserIntent.InspectorOpened)

        viewModel.onUserIntent(NetworkInspectorUserIntent.LogSelected("id-1"))

        val detail = (currentState() as NetworkInspectorUiState.Detail).log
        assertEquals("id-1", detail.id)
        assertEquals(
            listOf(NetworkInspectorLogSectionKind.REQUEST_BODY),
            detail.sections.map { it.kind }
        )
        assertTrue(detail.curlCommand.startsWith("curl -X GET"))
    }

    @Test
    fun `when the detail is dismissed then state should be the list again`() = runTest {
        observeState()
        repository.add(entry("id-1"))
        viewModel.onUserIntent(NetworkInspectorUserIntent.InspectorOpened)
        viewModel.onUserIntent(NetworkInspectorUserIntent.LogSelected("id-1"))

        viewModel.onUserIntent(NetworkInspectorUserIntent.DetailDismissed)

        assertEquals(listOf("id-1"), successLogs().map { it.id })
    }

    @Test
    fun `when the selected log receives a response then the detail should be updated`() = runTest {
        observeState()
        val entry = entry("id-1")
        repository.add(entry)
        viewModel.onUserIntent(NetworkInspectorUserIntent.InspectorOpened)
        viewModel.onUserIntent(NetworkInspectorUserIntent.LogSelected("id-1"))

        repository.update(entry.copy(statusCode = STATUS_OK, responseBody = RESPONSE_BODY))

        val detail = (currentState() as NetworkInspectorUiState.Detail).log
        assertEquals("200", detail.statusCode)
        assertTrue(
            detail.sections.any { it.kind == NetworkInspectorLogSectionKind.RESPONSE_BODY }
        )
    }

    @Test
    fun `when the inspector is dismissed while in the detail then it should reopen on the list`() = runTest {
        observeState()
        repository.add(entry("id-1"))
        viewModel.onUserIntent(NetworkInspectorUserIntent.InspectorOpened)
        viewModel.onUserIntent(NetworkInspectorUserIntent.LogSelected("id-1"))

        viewModel.onUserIntent(NetworkInspectorUserIntent.InspectorDismissed)
        viewModel.onUserIntent(NetworkInspectorUserIntent.InspectorOpened)

        assertEquals(listOf("id-1"), successLogs().map { it.id })
    }

    @Test
    fun `when the logs are cleared then the repository should be emptied`() = runTest {
        observeState()
        repository.add(entry("id-1"))
        viewModel.onUserIntent(NetworkInspectorUserIntent.InspectorOpened)

        viewModel.onUserIntent(NetworkInspectorUserIntent.LogsCleared)

        assertTrue(repository.logs.value.isEmpty())
        assertEquals(NetworkInspectorUiState.Empty, currentState())
    }

    @Test
    fun `when a query is typed then only the logs that contain it should remain`() = runTest {
        observeState()
        repository.add(entry(id = "get-1"))
        repository.add(entry(id = "post-1", method = "POST"))
        viewModel.onUserIntent(NetworkInspectorUserIntent.InspectorOpened)

        viewModel.onUserIntent(NetworkInspectorUserIntent.SearchQueryChanged("post"))

        assertEquals(listOf("post-1"), successLogs().map { it.id })
    }

    @Test
    fun `when a query is typed then the state should expose it`() = runTest {
        observeState()
        repository.add(entry(id = "get-1"))
        viewModel.onUserIntent(NetworkInspectorUserIntent.InspectorOpened)

        viewModel.onUserIntent(NetworkInspectorUserIntent.SearchQueryChanged("get"))

        assertEquals("get", (currentState() as NetworkInspectorUiState.Success).searchQuery)
    }

    @Test
    fun `when the query matches no log then the success logs should be empty`() = runTest {
        observeState()
        repository.add(entry(id = "get-1"))
        viewModel.onUserIntent(NetworkInspectorUserIntent.InspectorOpened)

        viewModel.onUserIntent(NetworkInspectorUserIntent.SearchQueryChanged("favorites"))

        assertTrue(successLogs().isEmpty())
        assertTrue(currentState() is NetworkInspectorUiState.Success)
    }

    @Test
    fun `when the query is cleared then every log should be listed again`() = runTest {
        observeState()
        repository.add(entry(id = "get-1"))
        repository.add(entry(id = "post-1", method = "POST"))
        viewModel.onUserIntent(NetworkInspectorUserIntent.InspectorOpened)
        viewModel.onUserIntent(NetworkInspectorUserIntent.SearchQueryChanged("post"))

        viewModel.onUserIntent(NetworkInspectorUserIntent.SearchQueryChanged(""))

        assertEquals(listOf("get-1", "post-1"), successLogs().map { it.id }.sorted())
        assertEquals("", (currentState() as NetworkInspectorUiState.Success).searchQuery)
    }

    @Test
    fun `when the logs are cleared then the query should be reset`() = runTest {
        observeState()
        repository.add(entry(id = "post-1", method = "POST"))
        viewModel.onUserIntent(NetworkInspectorUserIntent.InspectorOpened)
        viewModel.onUserIntent(NetworkInspectorUserIntent.SearchQueryChanged("post"))

        viewModel.onUserIntent(NetworkInspectorUserIntent.LogsCleared)
        repository.add(entry(id = "get-1"))

        assertEquals(listOf("get-1"), successLogs().map { it.id })
    }

    private fun TestScope.observeState() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.state.collect { }
        }
        runCurrent()
    }

    private fun TestScope.currentState(): NetworkInspectorUiState {
        runCurrent()
        return viewModel.state.value
    }

    private fun TestScope.successLogs() =
        (currentState() as NetworkInspectorUiState.Success).logs

    private fun entry(
        id: String,
        method: String = "GET",
        requestBody: String? = null
    ) = NetworkLogEntry(
        id = id,
        url = "https://example.com/$id",
        method = method,
        requestBody = requestBody,
        startTimeMs = 0L
    )

    private companion object {
        const val STATUS_OK = 200
        const val REQUEST_BODY = """{"listingId":"123"}"""
        const val RESPONSE_BODY = """{"listings":[]}"""
    }
}
