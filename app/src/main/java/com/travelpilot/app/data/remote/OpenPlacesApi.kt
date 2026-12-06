package com.travelpilot.app.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import okhttp3.ResponseBody
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Query

@JsonClass(generateAdapter = true)
data class WikiGeoSearchResponse(
    val query: WikiQueryPayload? = null
)

@JsonClass(generateAdapter = true)
data class WikiQueryPayload(
    val geosearch: List<WikiGeoEntry>? = null,
    val pages: Map<String, WikiPageDetail>? = null
)

@JsonClass(generateAdapter = true)
data class WikiGeoEntry(
    val pageid: Long = 0L,
    val title: String = "",
    val lat: Double = 0.0,
    val lon: Double = 0.0,
    val dist: Double = 0.0
)

@JsonClass(generateAdapter = true)
data class WikiPageDetail(
    val pageid: Long = 0L,
    val title: String = "",
    val extract: String? = null,
    val fullurl: String? = null,
    val coordinates: List<WikiCoord>? = null
)

@JsonClass(generateAdapter = true)
data class WikiCoord(
    val lat: Double = 0.0,
    val lon: Double = 0.0
)

@JsonClass(generateAdapter = true)
data class NominatimPlaceDto(
    @param:Json(name = "place_id") val placeId: Long = 0L,
    val lat: String = "",
    val lon: String = "",
    val name: String? = null,
    @param:Json(name = "display_name") val displayName: String? = null,
    val category: String? = null,
    val type: String? = null,
    val importance: Double? = null
)

private const val OPEN_DATA_USER_AGENT = "TravelPilot/1.0 (https://github.com/baka0272-create/travelpilot)"

interface WikipediaApi {
    @GET("w/api.php")
    suspend fun geoSearchWithExtracts(
        @Header("User-Agent") userAgent: String = OPEN_DATA_USER_AGENT,
        @Query("action") action: String = "query",
        @Query("generator") generator: String = "geosearch",
        @Query("ggscoord") coords: String,
        @Query("ggsradius") radiusMeters: Int = 10000,
        @Query("ggslimit") limit: Int = 20,
        @Query("prop") prop: String = "coordinates|extracts|info",
        @Query("colimit") colimit: String = "max",
        @Query("exlimit") exlimit: Int = 20,
        @Query("exintro") exintro: Int = 1,
        @Query("explaintext") explaintext: Int = 1,
        @Query("exsentences") exsentences: Int = 2,
        @Query("inprop") inprop: String = "url",
        @Query("format") format: String = "json"
    ): WikiGeoSearchResponse
}

interface OverpassOsmApi {
    @FormUrlEncoded
    @POST("api/interpreter")
    suspend fun queryPlaces(
        @Header("User-Agent") userAgent: String = OPEN_DATA_USER_AGENT,
        @Field("data") query: String
    ): ResponseBody
}

interface NominatimApi {
    @GET("search")
    suspend fun searchPlace(
        @Header("User-Agent") userAgent: String = OPEN_DATA_USER_AGENT,
        @Query("q") query: String,
        @Query("format") format: String = "jsonv2",
        @Query("limit") limit: Int = 1,
        @Query("accept-language") acceptLanguage: String = "ko,en"
    ): List<NominatimPlaceDto>
}
