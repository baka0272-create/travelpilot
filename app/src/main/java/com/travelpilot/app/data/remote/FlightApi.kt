package com.travelpilot.app.data.remote

import okhttp3.ResponseBody
import org.json.JSONObject
import retrofit2.http.GET
import retrofit2.http.Query

data class LiveFlightState(
    val icao24: String,
    val callsign: String,
    val originCountry: String,
    val lastContactEpochSec: Long,
    val longitude: Double?,
    val latitude: Double?,
    val baroAltitudeMeters: Double?,
    val onGround: Boolean,
    val velocityMps: Double?,
    val trueTrackDeg: Double?,
    val verticalRateMps: Double?
) {
    val speedKmh: Int
        get() = ((velocityMps ?: 0.0) * 3.6).toInt()

    val altitudeMetersInt: Int
        get() = (baroAltitudeMeters ?: 0.0).toInt()
}

data class LiveAirspaceSnapshot(
    val snapshotTimeEpochSec: Long,
    val flights: List<LiveFlightState>
)

interface OpenSkyApi {
    @GET("api/states/all")
    suspend fun getStatesInBoundingBox(
        @Query("lamin") minLat: Double,
        @Query("lomin") minLon: Double,
        @Query("lamax") maxLat: Double,
        @Query("lomax") maxLon: Double
    ): ResponseBody

    @GET("api/states/all")
    suspend fun getAllStates(): ResponseBody
}

object OpenSkyParser {
    fun parseStates(rawJson: String): LiveAirspaceSnapshot {
        val root = JSONObject(rawJson)
        val timeSec = root.optLong("time", System.currentTimeMillis() / 1000L)
        val statesArray = root.optJSONArray("states") ?: return LiveAirspaceSnapshot(timeSec, emptyList())
        val parsed = ArrayList<LiveFlightState>(statesArray.length())

        for (i in 0 until statesArray.length()) {
            val row = statesArray.optJSONArray(i) ?: continue
            if (row.length() < 12) continue

            val icao24 = row.optString(0, "").trim()
            val callsign = row.optString(1, "").trim()
            val originCountry = row.optString(2, "Unknown").trim()
            val lastContact = row.optLong(4, timeSec)
            val lon = if (row.isNull(5)) null else row.optDouble(5)
            val lat = if (row.isNull(6)) null else row.optDouble(6)
            val baroAlt = if (row.isNull(7)) null else row.optDouble(7)
            val onGround = row.optBoolean(8, false)
            val velocity = if (row.isNull(9)) null else row.optDouble(9)
            val track = if (row.isNull(10)) null else row.optDouble(10)
            val verticalRate = if (row.isNull(11)) null else row.optDouble(11)

            if (icao24.isNotBlank()) {
                parsed.add(
                    LiveFlightState(
                        icao24 = icao24.uppercase(),
                        callsign = if (callsign.isBlank()) icao24.uppercase() else callsign,
                        originCountry = originCountry,
                        lastContactEpochSec = lastContact,
                        longitude = lon,
                        latitude = lat,
                        baroAltitudeMeters = baroAlt,
                        onGround = onGround,
                        velocityMps = velocity,
                        trueTrackDeg = track,
                        verticalRateMps = verticalRate
                    )
                )
            }
        }
        return LiveAirspaceSnapshot(snapshotTimeEpochSec = timeSec, flights = parsed)
    }
}
