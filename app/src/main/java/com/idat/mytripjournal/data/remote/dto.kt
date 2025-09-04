package com.idat.mytripjournal.data.remote

data class GeocodingResponse(
    val results: List<GeoResult>?
)
data class GeoResult(
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val country: String? = null,
    val timezone: String? = null
)

data class ForecastResponse(
    val current: Current?
)
data class Current(
    val time: String? = null,
    val temperature_2m: Double? = null,
    val weather_code: Int? = null,
    val wind_speed_10m: Double? = null
)
