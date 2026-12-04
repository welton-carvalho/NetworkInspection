package io.github.welton_carvalho.networkinspection.sample.weather

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import java.io.IOException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONException

data class WeatherUiState(
    val query: String = "Recife",
    val isLoading: Boolean = false,
    val weather: Weather? = null,
    val error: String? = null,
)

class WeatherViewModel : ViewModel() {

    private val repository = WeatherRepository()
    private val mutableState = MutableStateFlow(WeatherUiState())
    val state: StateFlow<WeatherUiState> = mutableState.asStateFlow()
    private var job: Job? = null

    init {
        search()
    }

    fun onQueryChange(query: String) = mutableState.update { it.copy(query = query) }

    fun search() {
        val query = state.value.query.trim()
        if (query.isEmpty()) return
        load { repository.forecast(repository.findCity(query)) }
    }

    fun triggerError() = load {
        repository.triggerApiError()
        state.value.weather
    }

    private fun load(block: suspend () -> Weather?) {
        job?.cancel()
        job = viewModelScope.launch {
            mutableState.update { it.copy(isLoading = true, error = null) }
            try {
                val weather = block()
                mutableState.update { it.copy(isLoading = false, weather = weather) }
            } catch (error: IOException) {
                mutableState.update { it.copy(isLoading = false, error = error.message) }
            } catch (error: JSONException) {
                mutableState.update { it.copy(isLoading = false, error = error.message) }
            }
        }
    }
}
