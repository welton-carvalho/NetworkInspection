package io.github.welton_carvalho.networkinspection.sample.weather

data class City(
    val name: String,
    val region: String,
    val latitude: Double,
    val longitude: Double,
)

data class DailyForecast(val date: String, val minC: Double, val maxC: Double)

data class Weather(
    val city: City,
    val temperatureC: Double,
    val humidityPercent: Int,
    val windKmh: Double,
    val daily: List<DailyForecast>,
)
