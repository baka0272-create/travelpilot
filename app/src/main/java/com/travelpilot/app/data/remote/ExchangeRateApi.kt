package com.travelpilot.app.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

@JsonClass(generateAdapter = true)
data class OpenErExchangeResponse(
    val result: String = "",
    @param:Json(name = "base_code") val baseCode: String = "KRW",
    @param:Json(name = "time_last_update_utc") val timeLastUpdateUtc: String? = null,
    val rates: Map<String, Double> = emptyMap()
)

@JsonClass(generateAdapter = true)
data class FrankfurterResponse(
    val amount: Double = 1.0,
    val base: String = "KRW",
    val date: String = "",
    val rates: Map<String, Double> = emptyMap()
)

interface OpenErExchangeApi {
    @GET("v6/latest/{base}")
    suspend fun getLatestRates(
        @Path("base") baseCurrency: String = "KRW"
    ): OpenErExchangeResponse
}

interface FrankfurterExchangeApi {
    @GET("v1/latest")
    suspend fun getLatestRates(
        @Query("base") baseCurrency: String = "KRW"
    ): FrankfurterResponse
}
