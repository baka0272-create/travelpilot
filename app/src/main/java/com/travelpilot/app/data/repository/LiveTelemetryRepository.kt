package com.travelpilot.app.data.repository

import com.travelpilot.app.data.remote.LiveAirspaceSnapshot
import com.travelpilot.app.data.remote.OpenMeteoForecastApi
import com.travelpilot.app.data.remote.OpenMeteoGeocodingApi
import com.travelpilot.app.data.remote.OpenSkyApi
import com.travelpilot.app.data.remote.OpenSkyParser
import com.travelpilot.app.data.remote.WeatherForecastResponse
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import com.travelpilot.app.BuildConfig
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

data class CityWeatherBundle(
    val cityName: String,
    val countryLabel: String,
    val forecast: WeatherForecastResponse
)

class LiveTelemetryRepository {

    private val okHttpClient: OkHttpClient by lazy {
        val logging = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BASIC
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
        }
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .addInterceptor(logging)
            .build()
    }

    private val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    private val geocodingApi: OpenMeteoGeocodingApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://geocoding-api.open-meteo.com/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(OpenMeteoGeocodingApi::class.java)
    }

    private val forecastApi: OpenMeteoForecastApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.open-meteo.com/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(OpenMeteoForecastApi::class.java)
    }

    private val openSkyApi: OpenSkyApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://opensky-network.org/")
            .client(okHttpClient)
            .build()
            .create(OpenSkyApi::class.java)
    }

    suspend fun fetchWeatherForCoordinates(
        cityName: String,
        countryLabel: String,
        latitude: Double,
        longitude: Double
    ): Result<CityWeatherBundle> = withContext(Dispatchers.IO) {
        try {
            val response = forecastApi.getForecast(latitude = latitude, longitude = longitude)
            Result.success(
                CityWeatherBundle(
                    cityName = cityName,
                    countryLabel = countryLabel,
                    forecast = response
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun searchCityAndFetchWeather(query: String): Result<CityWeatherBundle> =
        withContext(Dispatchers.IO) {
            try {
                val geo = geocodingApi.searchCity(name = query.trim())
                val first = geo.results?.firstOrNull()
                    ?: return@withContext Result.failure(
                        IllegalStateException("'$query' 도시를 찾을 수 없습니다. 영문 또는 한글 도시명을 확인해 주세요.")
                    )
                val forecast = forecastApi.getForecast(
                    latitude = first.latitude,
                    longitude = first.longitude
                )
                val countryText = listOfNotNull(first.country, first.admin1)
                    .filter { it.isNotBlank() }
                    .joinToString(" · ")
                Result.success(
                    CityWeatherBundle(
                        cityName = first.name,
                        countryLabel = countryText.ifBlank { "실시간 기상" },
                        forecast = forecast
                    )
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun fetchFlightsNearDestination(
        latitude: Double,
        longitude: Double,
        radiusDegrees: Double = 2.2
    ): Result<LiveAirspaceSnapshot> = withContext(Dispatchers.IO) {
        try {
            val body = openSkyApi.getStatesInBoundingBox(
                minLat = (latitude - radiusDegrees).coerceAtLeast(-85.0),
                minLon = (longitude - radiusDegrees).coerceAtLeast(-180.0),
                maxLat = (latitude + radiusDegrees).coerceAtMost(85.0),
                maxLon = (longitude + radiusDegrees).coerceAtMost(180.0)
            )
            val raw = body.string()
            val snapshot = OpenSkyParser.parseStates(raw)
            Result.success(snapshot)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun searchLiveFlightByCallsign(callsignQuery: String): Result<LiveAirspaceSnapshot> =
        withContext(Dispatchers.IO) {
            try {
                val clean = callsignQuery.trim().uppercase()
                if (clean.length < 2) {
                    return@withContext Result.failure(
                        IllegalArgumentException("항공편 콜사인(예: KAL703, JAL005)을 2자 이상 입력하세요.")
                    )
                }
                val body = openSkyApi.getAllStates()
                val raw = body.string()
                val snapshot = OpenSkyParser.parseStates(raw)
                val matched = snapshot.flights.filter {
                    it.callsign.uppercase().contains(clean) || it.icao24.uppercase().contains(clean)
                }.take(30)
                Result.success(snapshot.copy(flights = matched))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
}
