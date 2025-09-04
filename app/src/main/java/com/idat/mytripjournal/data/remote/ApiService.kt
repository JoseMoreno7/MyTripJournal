package com.idat.mytripjournal.data.remote

import retrofit2.http.GET
import retrofit2.http.Query

interface GeocodingApi {
    @GET("v1/search")
    suspend fun geocode(
        @Query("name") name: String,
        @Query("count") count: Int = 1,
        @Query("language") lang: String = "es",
        @Query("format") format: String = "json"
    ): GeocodingResponse
}

interface WeatherApi {
    @GET("v1/forecast")
    suspend fun forecast(
        @Query("latitude") lat: Double,
        @Query("longitude") lon: Double,
        // Campos “current” modernos de Open-Meteo
        @Query("current") current: String = "temperature_2m,weather_code,wind_speed_10m",
        @Query("timezone") tz: String = "auto"
    ): ForecastResponse
}
