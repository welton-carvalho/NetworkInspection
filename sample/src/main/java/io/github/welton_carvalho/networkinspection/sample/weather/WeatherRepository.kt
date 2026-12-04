package io.github.welton_carvalho.networkinspection.sample.weather

import android.net.Uri
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

/**
 * Free weather data from Open-Meteo (https://open-meteo.com), no API key required.
 *
 * There is no Network Inspector code here on purpose: the Gradle plugin instruments both the
 * HttpURLConnection call (city search) and the OkHttp client (forecast).
 */
class WeatherRepository(private val client: OkHttpClient = OkHttpClient()) {

    /** City search using plain HttpURLConnection. */
    suspend fun findCity(name: String): City = withContext(Dispatchers.IO) {
        val url = Uri.parse(GEOCODING_URL).buildUpon()
            .appendQueryParameter("name", name)
            .appendQueryParameter("count", "1")
            .appendQueryParameter("language", "pt")
            .build()
            .toString()

        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.setRequestProperty("Accept", "application/json")
            val status = connection.responseCode
            if (status !in 200..299) throw IOException("City search failed: HTTP $status")
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            val result = JSONObject(body).optJSONArray("results")?.optJSONObject(0)
                ?: throw IOException("City not found: $name")
            City(
                name = result.getString("name"),
                region = listOf(result.optString("admin1"), result.optString("country"))
                    .filter { it.isNotBlank() }
                    .joinToString(", "),
                latitude = result.getDouble("latitude"),
                longitude = result.getDouble("longitude"),
            )
        } finally {
            connection.disconnect()
        }
    }

    /** Forecast using OkHttp. */
    suspend fun forecast(city: City): Weather = withContext(Dispatchers.IO) {
        val json = JSONObject(requestForecast(city.latitude, city.longitude))
        val current = json.getJSONObject("current")
        val daily = json.getJSONObject("daily")
        val dates = daily.getJSONArray("time")
        Weather(
            city = city,
            temperatureC = current.getDouble("temperature_2m"),
            humidityPercent = current.getInt("relative_humidity_2m"),
            windKmh = current.getDouble("wind_speed_10m"),
            daily = List(dates.length()) { index ->
                DailyForecast(
                    date = dates.getString(index),
                    minC = daily.getJSONArray("temperature_2m_min").getDouble(index),
                    maxC = daily.getJSONArray("temperature_2m_max").getDouble(index),
                )
            },
        )
    }

    /** Sends an invalid latitude so the API answers 400, to show an error in the inspector. */
    suspend fun triggerApiError(): Unit = withContext(Dispatchers.IO) {
        requestForecast(latitude = 999.0, longitude = 0.0)
        Unit
    }

    private fun requestForecast(latitude: Double, longitude: Double): String {
        val url = FORECAST_URL.toHttpUrl().newBuilder()
            .addQueryParameter("latitude", latitude.toString())
            .addQueryParameter("longitude", longitude.toString())
            .addQueryParameter("current", "temperature_2m,relative_humidity_2m,wind_speed_10m")
            .addQueryParameter("daily", "temperature_2m_max,temperature_2m_min")
            .addQueryParameter("timezone", "auto")
            .addQueryParameter("forecast_days", "5")
            .build()
        val request = Request.Builder()
            .url(url)
            // Fake credential, only to demonstrate header redaction in the inspector.
            .header("Authorization", "Bearer sample-secret-token")
            .build()
        return client.newCall(request).execute().use { response ->
            val body = response.body.string()
            if (!response.isSuccessful) throw IOException("Forecast failed: HTTP ${response.code}")
            body
        }
    }

    private companion object {
        const val GEOCODING_URL = "https://geocoding-api.open-meteo.com/v1/search"
        const val FORECAST_URL = "https://api.open-meteo.com/v1/forecast"
    }
}
