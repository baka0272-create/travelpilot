package com.travelpilot.app.data.repository

import android.util.Log
import com.travelpilot.app.data.model.ExchangeRateBundle
import com.travelpilot.app.data.model.LocalTransitOverview
import com.travelpilot.app.data.model.LocalTransitStation
import com.travelpilot.app.data.model.MajorCurrencyRate
import com.travelpilot.app.data.remote.FrankfurterExchangeApi
import com.travelpilot.app.data.remote.NominatimApi
import com.travelpilot.app.data.remote.OpenErExchangeApi
import com.travelpilot.app.data.remote.OverpassOsmApi
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import com.travelpilot.app.BuildConfig
import okhttp3.logging.HttpLoggingInterceptor
import org.json.JSONObject
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

class ExchangeAndTransitRepository {

    private var cachedRatesMap: Map<String, Double> = emptyMap()
    private var cachedRateTimestamp: String = ""
    private var cachedProvider: String = ""
    private var cachedAtEpochMs: Long = 0L

    private val transitCache = ConcurrentHashMap<String, LocalTransitOverview>()

    private val okHttpClient: OkHttpClient by lazy {
        val logging = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BASIC
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
        }
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .addInterceptor(logging)
            .build()
    }

    private val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    private val openErApi: OpenErExchangeApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://open.er-api.com/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(OpenErExchangeApi::class.java)
    }

    private val frankfurterApi: FrankfurterExchangeApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.frankfurter.dev/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(FrankfurterExchangeApi::class.java)
    }

    private val overpassApi: OverpassOsmApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://overpass-api.de/")
            .client(okHttpClient)
            .build()
            .create(OverpassOsmApi::class.java)
    }

    private val nominatimApi: NominatimApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://nominatim.openstreetmap.org/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(NominatimApi::class.java)
    }

    suspend fun fetchLiveExchangeRates(
        country: String,
        city: String
    ): Result<ExchangeRateBundle> = withContext(Dispatchers.IO) {
        try {
            val now = System.currentTimeMillis()
            val shouldRefresh = cachedRatesMap.isEmpty() || (now - cachedAtEpochMs) > 10 * 60_000L
            if (shouldRefresh) {
                val primary = runCatching { openErApi.getLatestRates("KRW") }.getOrNull()
                if (primary != null && primary.rates.isNotEmpty()) {
                    cachedRatesMap = primary.rates
                    cachedRateTimestamp = formatExchangeTimestamp(primary.timeLastUpdateUtc)
                    cachedProvider = "Open Exchange Rates"
                    cachedAtEpochMs = now
                } else {
                    val secondary = frankfurterApi.getLatestRates("KRW")
                    if (secondary.rates.isNotEmpty()) {
                        cachedRatesMap = secondary.rates
                        cachedRateTimestamp = secondary.date.ifBlank { "실시간 ECB 기준" }
                        cachedProvider = "ECB Frankfurter"
                        cachedAtEpochMs = now
                    }
                }
            }

            if (cachedRatesMap.isEmpty()) {
                return@withContext Result.failure(
                    IllegalStateException("실시간 환율 데이터를 불러오지 못했습니다.")
                )
            }

            val spec = resolveCurrencySpec(country, city)
            val ratePerKrw = cachedRatesMap[spec.code]
                ?: cachedRatesMap["USD"]
                ?: return@withContext Result.failure(
                    IllegalStateException("${spec.code} 환율 정보를 찾을 수 없습니다.")
                )
            val krwPerSingle = if (ratePerKrw > 0.0) 1.0 / ratePerKrw else 1.0
            val krwPerUnitCount = krwPerSingle * spec.unitCount

            val benchmarkSpecs = listOf(
                CurrencySpec("USD", "미국 달러", "$", 1),
                CurrencySpec("JPY", "일본 엔", "¥", 100),
                CurrencySpec("EUR", "유럽 유로", "€", 1),
                CurrencySpec("THB", "태국 바트", "฿", 1),
                CurrencySpec("GBP", "영국 파운드", "£", 1),
                CurrencySpec("TWD", "대만 달러", "NT$", 1)
            )
            val majorRates = benchmarkSpecs.mapNotNull { bench ->
                val r = cachedRatesMap[bench.code] ?: return@mapNotNull null
                if (r <= 0.0) return@mapNotNull null
                val perSingle = 1.0 / r
                MajorCurrencyRate(
                    code = bench.code,
                    label = bench.name,
                    symbol = bench.symbol,
                    unitCount = bench.unitCount,
                    krwPerUnitCount = perSingle * bench.unitCount
                )
            }

            Result.success(
                ExchangeRateBundle(
                    baseCurrency = "KRW",
                    localCurrencyCode = spec.code,
                    localCurrencyName = spec.name,
                    localCurrencySymbol = spec.symbol,
                    unitCount = spec.unitCount,
                    krwPerSingleLocal = krwPerSingle,
                    krwPerUnitCount = krwPerUnitCount,
                    majorRates = majorRates,
                    updatedLabel = cachedRateTimestamp,
                    providerLabel = cachedProvider
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Exchange rate fetch failed", e)
            Result.failure(e)
        }
    }

    suspend fun fetchNearbyPublicTransit(
        cityName: String,
        latitude: Double,
        longitude: Double
    ): Result<LocalTransitOverview> = withContext(Dispatchers.IO) {
        val cleanCity = cityName.trim().ifBlank { "도쿄" }
        val cacheKey = "${cleanCity.lowercase(Locale.ROOT)}_${String.format(Locale.US, "%.2f_%.2f", latitude, longitude)}"

        try {
            val latStr = String.format(Locale.US, "%.5f", latitude)
            val lonStr = String.format(Locale.US, "%.5f", longitude)
            val ql = """
                [out:json][timeout:12];
                (
                  node(around:3000,$latStr,$lonStr)["railway"~"^(station|subway_entrance|halt|tram_stop)$"]["name"];
                  node(around:2500,$latStr,$lonStr)["station"="subway"]["name"];
                  node(around:1800,$latStr,$lonStr)["highway"="bus_stop"]["name"];
                );
                out body 30;
            """.trimIndent()

            var stations = runCatching {
                val body = overpassApi.queryPlaces(query = ql)
                parseOverpassTransitStations(body.string(), latitude, longitude)
            }.getOrElse {
                Log.w(TAG, "Overpass transit query failed for $cleanCity: ${it.message}")
                emptyList()
            }

            if (stations.isEmpty()) {
                stations = runCatching {
                    val hits = nominatimApi.searchPlace(query = "$cleanCity subway railway station", limit = 8)
                    hits.mapIndexedNotNull { idx, dto ->
                        val pLat = dto.lat.toDoubleOrNull() ?: return@mapIndexedNotNull null
                        val pLon = dto.lon.toDoubleOrNull() ?: return@mapIndexedNotNull null
                        val distKm = haversineKm(latitude, longitude, pLat, pLon)
                        if (distKm > 40.0) return@mapIndexedNotNull null
                        val name = dto.name?.trim().orEmpty().ifBlank {
                            dto.displayName.orEmpty().split(",").firstOrNull()?.trim().orEmpty()
                        }
                        if (name.isBlank()) return@mapIndexedNotNull null
                        val walkMin = ((distKm * 1000.0) / 75.0).roundToInt().coerceAtLeast(1)
                        val tType = when {
                            dto.type?.contains("subway") == true -> "지하철"
                            dto.type?.contains("bus") == true -> "버스"
                            else -> "기차·지하철"
                        }
                        LocalTransitStation(
                            id = "nom_tr_${dto.placeId}_$idx",
                            name = name,
                            transitType = tType,
                            lineLabel = dto.type ?: "주요 역사",
                            distanceKm = distKm,
                            walkMinutes = walkMin,
                            latitude = pLat,
                            longitude = pLon,
                            referenceUrl = "https://www.openstreetmap.org/?mlat=$pLat&mlon=$pLon"
                        )
                    }.distinctBy { it.name.lowercase(Locale.ROOT) }
                        .sortedBy { it.distanceKm }
                        .take(10)
                }.getOrElse { emptyList() }
            }

            val profile = cityTransitProfile(cleanCity)
            val overview = LocalTransitOverview(
                cityName = cleanCity,
                airportExpressSummary = profile.airportLink,
                icCardTip = profile.icCardTip,
                stations = stations,
                liveServiceStatus = if (stations.isNotEmpty()) "주변 노선 확인됨" else "시내 노선 안내",
                liveServiceNote = if (stations.isNotEmpty()) {
                    "일정 중심 반경 내 대중교통 정차역 ${stations.size}곳 실시간 탐지됨"
                } else {
                    "기본 공항철도·지하철 가이드를 표시합니다."
                }
            )
            transitCache[cacheKey] = overview
            Result.success(overview)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Public transit fetch failed for $cleanCity", e)
            val stale = transitCache[cacheKey]
            if (stale != null) {
                Result.success(stale)
            } else {
                Result.failure(e)
            }
        }
    }

    internal fun parseOverpassTransitStations(
        rawJson: String,
        centerLat: Double,
        centerLon: Double
    ): List<LocalTransitStation> {
        val root = JSONObject(rawJson)
        val elements = root.optJSONArray("elements") ?: return emptyList()
        return buildList {
            for (i in 0 until elements.length()) {
                val el = elements.optJSONObject(i) ?: continue
                val tags = el.optJSONObject("tags") ?: continue
                val pLat = el.optDouble("lat", Double.NaN)
                val pLon = el.optDouble("lon", Double.NaN)
                if (pLat.isNaN() || pLon.isNaN()) continue

                val name = tags.optString("name:ko")
                    .ifBlank { tags.optString("name") }
                    .ifBlank { tags.optString("name:en") }
                    .trim()
                if (name.length < 2) continue

                val railway = tags.optString("railway")
                val station = tags.optString("station")
                val highway = tags.optString("highway")
                val transitType = when {
                    station == "subway" || railway == "subway_entrance" -> "지하철"
                    railway == "tram_stop" -> "노면전차"
                    railway == "station" || railway == "halt" -> "기차·지하철"
                    highway == "bus_stop" -> "버스"
                    else -> "대중교통"
                }
                val lineLabel = listOfNotNull(
                    tags.optString("line").takeIf { it.isNotBlank() },
                    tags.optString("network").takeIf { it.isNotBlank() },
                    tags.optString("operator").takeIf { it.isNotBlank() }
                ).distinct().joinToString(" · ").ifBlank { transitType }

                val distKm = haversineKm(centerLat, centerLon, pLat, pLon)
                val walkMin = ((distKm * 1000.0) / 75.0).roundToInt().coerceAtLeast(1)

                add(
                    LocalTransitStation(
                        id = "osm_tr_${el.optLong("id", i.toLong())}",
                        name = name,
                        transitType = transitType,
                        lineLabel = lineLabel,
                        distanceKm = distKm,
                        walkMinutes = walkMin,
                        latitude = pLat,
                        longitude = pLon,
                        referenceUrl = "https://www.openstreetmap.org/?mlat=$pLat&mlon=$pLon"
                    )
                )
            }
        }
            .sortedWith(
                compareBy<LocalTransitStation> {
                    if (it.transitType == "버스") 1 else 0
                }.thenBy { it.distanceKm }
            )
            .distinctBy { it.name.lowercase(Locale.ROOT) }
            .take(12)
    }

    internal data class CurrencySpec(
        val code: String,
        val name: String,
        val symbol: String,
        val unitCount: Int
    )

    internal fun resolveCurrencySpec(country: String, city: String): CurrencySpec {
        val text = "$country $city".lowercase(Locale.ROOT)
        return when {
            text.contains("일본") || text.contains("도쿄") || text.contains("오사카") ||
                text.contains("교토") || text.contains("후쿠오카") || text.contains("삿포로") ||
                text.contains("가고시마") || text.contains("tokyo") || text.contains("osaka") ->
                CurrencySpec("JPY", "일본 엔", "¥", 100)

            text.contains("프랑스") || text.contains("파리") || text.contains("이탈리아") ||
                text.contains("피렌체") || text.contains("로마") || text.contains("독일") ||
                text.contains("스페인") || text.contains("유럽") ->
                CurrencySpec("EUR", "유럽 유로", "€", 1)

            text.contains("영국") || text.contains("런던") ->
                CurrencySpec("GBP", "영국 파운드", "£", 1)

            text.contains("태국") || text.contains("방콕") || text.contains("푸켓") || text.contains("치앙마이") ->
                CurrencySpec("THB", "태국 바트", "฿", 1)

            text.contains("대만") || text.contains("타이베이") ->
                CurrencySpec("TWD", "대만 달러", "NT$", 1)

            text.contains("베트남") || text.contains("다낭") || text.contains("하노이") || text.contains("호치민") ->
                CurrencySpec("VND", "베트남 동", "₫", 1000)

            text.contains("싱가포르") ->
                CurrencySpec("SGD", "싱가포르 달러", "S$", 1)

            text.contains("미국") || text.contains("뉴욕") || text.contains("하와이") || text.contains("괌") ->
                CurrencySpec("USD", "미국 달러", "$", 1)

            else -> CurrencySpec("USD", "미국 달러", "$", 1)
        }
    }

    private data class CityTransitGuide(val airportLink: String, val icCardTip: String)

    private fun cityTransitProfile(city: String): CityTransitGuide {
        val lower = city.lowercase(Locale.ROOT)
        return when {
            lower.contains("도쿄") || lower.contains("tokyo") -> CityTransitGuide(
                airportLink = "나리타 스카이라이너(우에노 41분) · N'EX(도쿄·시부야 60분) · 하네다 도쿄모노레일",
                icCardTip = "모바일 Suica / PASMO 애플·구글월렛 등록 시 지하철·버스·편의점 원탭 결제"
            )
            lower.contains("오사카") || lower.contains("osaka") -> CityTransitGuide(
                airportLink = "간사이공항 특급 라피트(난바 38분) · 하루카(덴노지·신오사카)",
                icCardTip = "ICOCA 또는 오사카 메트로 1일권으로 도톤보리·우메다 이동 편리"
            )
            lower.contains("파리") || lower.contains("paris") -> CityTransitGuide(
                airportLink = "샤를 드골(CDG) RER B선 파리 북역/생미셸 35~45분 · 르와시버스",
                icCardTip = "Navigo Easy / 일드프랑스 모빌리테 앱으로 지하철(t+) 및 RER 구간 이용"
            )
            lower.contains("방콕") || lower.contains("bangkok") -> CityTransitGuide(
                airportLink = "수완나품 Airport Rail Link(파야타이 26분) · BTS 스카이트레인 환승",
                icCardTip = "Rabbit Card(BTS) 및 EMV 컨택리스(MRT)로 도심 정체 회피 추천"
            )
            lower.contains("제주") || lower.contains("jeju") -> CityTransitGuide(
                airportLink = "제주국제공항 리무진 600번(중문) · 급행 101/102번 · 렌터카 셔틀",
                icCardTip = "카카오T / 티머니 교통카드 및 공항 급행버스로 애월·성산 주요 거점 연결"
            )
            lower.contains("서울") || lower.contains("seoul") -> CityTransitGuide(
                airportLink = "인천공항철도 AREX 직통열차(서울역 43분) · 공항 리무진버스",
                icCardTip = "기후동행카드 / 티머니 교통카드로 서울 전역 지하철·버스 무료 환승"
            )
            else -> CityTransitGuide(
                airportLink = "$city 공항 철도 및 리무진 익스프레스 시내 직결 노선",
                icCardTip = "비접촉 교통카드(EMV/IC카드) 및 Google 지도 대중교통 길찾기 연동 권장"
            )
        }
    }

    private fun formatExchangeTimestamp(utcRaw: String?): String {
        if (utcRaw.isNullOrBlank()) return "실시간 고시"
        return utcRaw.replace(", ", " ").replace(" +0000", " UTC").take(22)
    }

    private fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) + cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
        return 2 * r * asin(sqrt(a))
    }

    companion object {
        private const val TAG = "ExchangeTransitRepo"
    }
}
