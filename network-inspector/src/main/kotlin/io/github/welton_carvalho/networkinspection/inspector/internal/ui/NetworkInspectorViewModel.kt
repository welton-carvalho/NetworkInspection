package io.github.welton_carvalho.networkinspection.inspector.internal.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.welton_carvalho.networkinspection.inspector.internal.InspectorRuntime
import io.github.welton_carvalho.networkinspection.inspector.internal.data.NetworkLogEntry
import io.github.welton_carvalho.networkinspection.inspector.internal.data.NetworkLogRepository
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

private const val STOP_TIMEOUT_MS = 5_000L

internal class NetworkInspectorViewModel(
    private val repository: NetworkLogRepository,
    private val mapper: NetworkLogEntryToUiModelMapper,
    private val logFilter: NetworkLogFilter,
) : ViewModel() {

    private val isInspectorVisible = MutableStateFlow(false)
    private val selectedLogId = MutableStateFlow<String?>(null)
    private val searchQuery = MutableStateFlow("")

    val state: StateFlow<NetworkInspectorUiState> = combine(
        repository.logs,
        isInspectorVisible,
        selectedLogId,
        searchQuery,
    ) { logs, isVisible, selectedId, query -> select(logs, isVisible, selectedId, query) }
        // Avoids mapping a detail (cURL, sections) again when only other requests changed.
        .distinctUntilChanged()
        .map(::toUiState)
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = NetworkInspectorUiState.Closed,
        )

    fun onUserIntent(intent: NetworkInspectorUserIntent) {
        when (intent) {
            NetworkInspectorUserIntent.InspectorOpened -> isInspectorVisible.value = true

            NetworkInspectorUserIntent.InspectorDismissed -> {
                selectedLogId.value = null
                isInspectorVisible.value = false
            }

            NetworkInspectorUserIntent.LogsCleared -> {
                selectedLogId.value = null
                searchQuery.value = ""
                repository.clear()
            }

            is NetworkInspectorUserIntent.LogSelected -> selectedLogId.value = intent.id

            NetworkInspectorUserIntent.DetailDismissed -> selectedLogId.value = null

            is NetworkInspectorUserIntent.SearchQueryChanged -> searchQuery.value = intent.query
        }
    }

    private fun select(
        logs: List<NetworkLogEntry>,
        isVisible: Boolean,
        selectedId: String?,
        query: String,
    ): Selection {
        if (!isVisible) return Selection.Closed
        val selected = selectedId?.let { id -> logs.firstOrNull { it.id == id } }
        return when {
            selected != null -> Selection.Detail(selected)
            logs.isEmpty() -> Selection.Empty
            else -> Selection.Listing(logs, query)
        }
    }

    private fun toUiState(selection: Selection): NetworkInspectorUiState = when (selection) {
        Selection.Closed -> NetworkInspectorUiState.Closed
        Selection.Empty -> NetworkInspectorUiState.Empty
        is Selection.Detail -> NetworkInspectorUiState.Detail(mapper.mapDetail(selection.entry))
        is Selection.Listing -> NetworkInspectorUiState.Success(
            logs = logFilter.apply(selection.logs, selection.query).map(mapper::map).toImmutableList(),
            searchQuery = selection.query,
        )
    }

    private sealed interface Selection {
        data object Closed : Selection
        data object Empty : Selection
        data class Detail(val entry: NetworkLogEntry) : Selection
        data class Listing(val logs: List<NetworkLogEntry>, val query: String) : Selection
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                NetworkInspectorViewModel(
                    repository = InspectorRuntime.repository,
                    mapper = NetworkLogEntryToUiModelMapper(CurlCommandBuilder()),
                    logFilter = NetworkLogFilter(),
                )
            }
        }
    }
}
