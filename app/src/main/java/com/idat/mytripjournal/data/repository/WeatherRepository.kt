package com.idat.mytripjournal.data.repository

import com.idat.mytripjournal.data.remote.RetrofitClient

class WeatherRepository {
    suspend fun currentByCity(city: String): String {
        val geo = RetrofitClient.geo.geocode(city)
        val first = geo.results?.firstOrNull()
            ?: return "No encontré la ciudad “$city”."
        val w = RetrofitClient.weather.forecast(first.latitude, first.longitude)
        val c = w.current
        return if (c != null) {
            val temp = c.temperature_2m?.let { String.format("%.1f°C", it) } ?: "?"
            val wind = c.wind_speed_10m?.let { String.format("%.0f km/h", it) } ?: "?"
            "${first.name}, ${first.country ?: ""}\n" +
                    "Temp: $temp  ·  Viento: $wind  ·  Código: ${c.weather_code ?: "?"}\n" +
                    "Hora: ${c.time ?: "?"}"
        } else {
            "No pude obtener clima actual para ${first.name}."
        }
    }
}
