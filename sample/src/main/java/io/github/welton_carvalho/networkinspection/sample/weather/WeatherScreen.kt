package io.github.welton_carvalho.networkinspection.sample.weather

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.welton_carvalho.networkinspection.sample.R

@Composable
fun WeatherRoute(
    onOpenInspector: () -> Unit,
    viewModel: WeatherViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    WeatherScreen(
        state = state,
        onQueryChange = viewModel::onQueryChange,
        onSearch = viewModel::search,
        onTriggerError = viewModel::triggerError,
        onOpenInspector = onOpenInspector,
    )
}

@Composable
private fun WeatherScreen(
    state: WeatherUiState,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    onTriggerError: () -> Unit,
    onOpenInspector: () -> Unit,
) {
    Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(R.string.weather_title), style = MaterialTheme.typography.headlineSmall)
            OutlinedTextField(
                value = state.query,
                onValueChange = onQueryChange,
                label = { Text(stringResource(R.string.weather_city)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSearch() }),
                modifier = Modifier.fillMaxWidth(),
            )
            Button(onClick = onSearch, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.weather_search))
            }
            OutlinedButton(onClick = onTriggerError, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.weather_trigger_error))
            }
            OutlinedButton(onClick = onOpenInspector, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.weather_open_inspector))
            }
            if (state.isLoading) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
            }
            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            state.weather?.let { WeatherCard(it) }
        }
    }
}

@Composable
private fun WeatherCard(weather: Weather) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(weather.city.name, style = MaterialTheme.typography.titleLarge)
            Text(weather.city.region, style = MaterialTheme.typography.bodyMedium)
            Text("${weather.temperatureC} °C", style = MaterialTheme.typography.displaySmall)
            Text(stringResource(R.string.weather_details, weather.humidityPercent, weather.windKmh.toString()))
            weather.daily.forEach { day ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(day.date)
                    Text("${day.minC}° / ${day.maxC}°")
                }
            }
        }
    }
}
