package com.travelpilot.app.data.repository

import android.util.Log
import com.travelpilot.app.data.remote.NominatimApi
import com.travelpilot.app.data.remote.OpenMeteoGeocodingApi
import com.travelpilot.app.data.remote.OverpassOsmApi
import com.travelpilot.app.data.remote.WikipediaApi
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.withContext
import org.json.JSONObject
import okhttp3.OkHttpClient
import com.travelpilot.app.BuildConfig
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

data class GroundingSource(
    val title: String,
    val url: String
)

data class DiscoveredPlace(
    val id: String,
    val name: String,
    val category: String,
    val summary: String,
    val latitude: Double,
    val longitude: Double,
    val sourceLabel: String, // "Google·SNS", "Wikipedia", or "OpenStreetMap"
    val referenceUrl: String? = null,
    val estimatedCostKrw: Long = 20_000L,
    val districtLabel: String = "",
    val prominenceScore: Int = 0,
    val isSearchGrounded: Boolean = false,
    val groundingSources: List<GroundingSource> = emptyList()
)

data class DestinationOverview(
    val cityName: String,
    val keyLandmarks: String,
    val signatureFoods: String,
    val culturalFeatures: String,
    val isAiGrounded: Boolean = false
)

data class HotspotDiscoveryResult(
    val overview: DestinationOverview?,
    val places: List<DiscoveredPlace>
)

data class ResolvedDestination(
    val city: String,
    val country: String,
    val latitude: Double,
    val longitude: Double
)

class OpenPlacesRepository {

    private val cityCache = ConcurrentHashMap<String, ResolvedDestination>()
    private val placesCache = ConcurrentHashMap<String, List<DiscoveredPlace>>()
    private val coordVerifyCache = ConcurrentHashMap<String, Pair<Double, Double>>()
    private val overviewCache = ConcurrentHashMap<String, DestinationOverview>()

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
            .readTimeout(16, TimeUnit.SECONDS)
            .addInterceptor(logging)
            .build()
    }

    private val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    private val koWikiApi: WikipediaApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://ko.wikipedia.org/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(WikipediaApi::class.java)
    }

    private val enWikiApi: WikipediaApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://en.wikipedia.org/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(WikipediaApi::class.java)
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

    private val geocodingApi: OpenMeteoGeocodingApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://geocoding-api.open-meteo.com/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(OpenMeteoGeocodingApi::class.java)
    }

    fun getCachedPlacesForCity(cityName: String): List<DiscoveredPlace> =
        placesCache[cityName.trim().lowercase(Locale.ROOT)].orEmpty()

    fun cacheOverview(overview: DestinationOverview) {
        val key = overview.cityName.trim().lowercase(Locale.ROOT)
        if (key.isNotBlank()) {
            overviewCache[key] = overview
        }
    }

    fun getCachedOverview(cityName: String): DestinationOverview? =
        overviewCache[cityName.trim().lowercase(Locale.ROOT)]

    fun buildDestinationOverview(
        cityName: String,
        places: List<DiscoveredPlace> = emptyList()
    ): DestinationOverview {
        val cleanCity = cityName.trim().ifBlank { "도쿄" }
        val existing = overviewCache[cleanCity.lowercase(Locale.ROOT)]
        if (existing != null && (existing.isAiGrounded || places.isEmpty())) {
            return existing
        }

        val liveLandmarks = places
            .filter { it.category in listOf("관광지", "액티비티") }
            .map { it.name }
            .distinct()
            .take(3)
        val liveFoods = places
            .filter { it.category in listOf("식당", "카페·바") }
            .map { it.name }
            .distinct()
            .take(3)

        val curated = curatedCityOverview(cleanCity)
        val overview = if (curated != null) {
            val enrichedLandmarks = if (liveLandmarks.isNotEmpty() && places.any { it.isSearchGrounded }) {
                "${curated.keyLandmarks} · 추천: ${liveLandmarks.joinToString(", ")}"
            } else {
                curated.keyLandmarks
            }
            curated.copy(keyLandmarks = enrichedLandmarks)
        } else {
            val landmarkSummary = if (liveLandmarks.isNotEmpty()) {
                liveLandmarks.joinToString(", ")
            } else {
                "${cleanCity} 대표 랜드마크·전망 스팟 및 역사 지구"
            }
            val foodSummary = if (liveFoods.isNotEmpty()) {
                "${liveFoods.joinToString(", ")} 등 현지 인기 맛집·로컬 시장"
            } else {
                "${cleanCity} 지역 향토 요리와 로컬 시장 길거리 음식·카페"
            }
            val wikiNote = places.firstOrNull { it.sourceLabel == "Wikipedia" && it.summary.isNotBlank() }?.summary
            val cultureSummary = if (!wikiNote.isNullOrBlank()) {
                "${cleanCity} 고유의 지역 문화와 활기찬 거리 분위기 ($wikiNote)"
            } else {
                "${cleanCity}만의 역사적 건축물과 현지 일상이 어우러진 로컬 라이프스타일"
            }
            DestinationOverview(
                cityName = cleanCity,
                keyLandmarks = landmarkSummary,
                signatureFoods = foodSummary,
                culturalFeatures = cultureSummary,
                isAiGrounded = false
            )
        }

        overviewCache.putIfAbsent(cleanCity.lowercase(Locale.ROOT), overview)
        return overview
    }

    private fun curatedCityOverview(city: String): DestinationOverview? = when {
        city.contains("도쿄") || city.equals("tokyo", ignoreCase = true) -> DestinationOverview(
            cityName = city,
            keyLandmarks = "아사쿠사 센소지 · 시부야 스카이 · 메이지 신궁 · 도쿄 타워",
            signatureFoods = "츠키지 카이센동(해산물 덮밥) · 정통 라멘 · 몬자야키 · 말차 디저트",
            culturalFeatures = "에도 시대 전통 사찰 문화와 첨단 네온 도심, 섬세한 장인·오모테나시 서비스가 공존"
        )
        city.contains("오사카") || city.equals("osaka", ignoreCase = true) -> DestinationOverview(
            cityName = city,
            keyLandmarks = "오사카성 천수각 · 도톤보리 · 우메다 공중정원 · 신세카이",
            signatureFoods = "타코야키 · 오코노미야키 · 쿠시카츠(꼬치튀김) · 하코즈시",
            culturalFeatures = "'쿠이다오레(먹다 망한다)'로 불릴 만큼 활기찬 식도락과 유쾌한 간사이 상인 문화"
        )
        city.contains("교토") || city.equals("kyoto", ignoreCase = true) -> DestinationOverview(
            cityName = city,
            keyLandmarks = "기요미즈데라(청수사) · 후시미 이나리 신사 · 아라시야마 대나무숲 · 금각사",
            signatureFoods = "유도후(두부 전골) · 교토 오반자이 · 장어덮밥 · 우지 말차 화과자",
            culturalFeatures = "천년 고도의 목조 사찰·기온 게이샤 거리와 정갈한 다도·가이세키 전통이 살아있는 도시"
        )
        city.contains("삿포로") || city.equals("sapporo", ignoreCase = true) -> DestinationOverview(
            cityName = city,
            keyLandmarks = "오도리 공원 · 삿포로 맥주 박물관 · 모이와산 전망대 · 오타루 운하",
            signatureFoods = "미소 라멘 · 징기스칸(양고기 구이) · 수프 카레 · 홋카이도 유제품·털게",
            culturalFeatures = "개척 시대 붉은 벽돌 건축과 설경 축제, 신선한 북방 식재료·맥주 양조 문화가 특징"
        )
        city.contains("후쿠오카") || city.equals("fukuoka", ignoreCase = true) -> DestinationOverview(
            cityName = city,
            keyLandmarks = "오호리 공원 · 다자이후 텐만구 · 모모치 해변 · 나카스 강변",
            signatureFoods = "하카타 돈코츠 라멘 · 모츠나베(곱창전골) · 명란 요리 · 야키토리",
            culturalFeatures = "공항과 도심이 가까운 컴팩트한 휴식 도시로, 밤마다 강변 야타이(포장마차) 문화가 활기참"
        )
        city.contains("가고시마") || city.equals("kagoshima", ignoreCase = true) -> DestinationOverview(
            cityName = city,
            keyLandmarks = "사쿠라지마 화산섬 · 센간엔 정원 · 이부스키 모래찜질 온천 · 텐몬칸",
            signatureFoods = "가고시마 흑돼지 샤부샤부 · 고구마 소츄(이모쇼추) · 사츠마아게(어묵)",
            culturalFeatures = "활화산 사쿠라지마를 마주한 남규슈 온천 문화와 사츠마 번의 강인한 역사·증류주 전통"
        )
        city.contains("서울") || city.equals("seoul", ignoreCase = true) -> DestinationOverview(
            cityName = city,
            keyLandmarks = "경복궁 · 북촌 한옥마을 · N서울타워 · 성수동·청계천",
            signatureFoods = "광장시장 육회·빈대떡 · 한우 불고기 · K-디저트·스페셜티 카페",
            culturalFeatures = "조선 고궁·한옥 골목과 24시간 활기찬 팝업·K-컬처 트렌드가 공존하는 역동적 메트로폴리스"
        )
        city.contains("제주") || city.equals("jeju", ignoreCase = true) -> DestinationOverview(
            cityName = city,
            keyLandmarks = "성산일출봉 · 한라산 · 협재·월정리 해변 · 비자림 숲길",
            signatureFoods = "제주 흑돼지 구이 · 갈치조림·옥돔구이 · 고기국수 · 감귤·땅콩 디저트",
            culturalFeatures = "현무암 돌담과 해녀 유산, 오름·올레길을 따라 느리게 걷는 섬 고유의 자연 힐링 문화"
        )
        city.contains("부산") || city.equals("busan", ignoreCase = true) -> DestinationOverview(
            cityName = city,
            keyLandmarks = "해운대·광안리 해수욕장 · 감천문화마을 · 태종대 · 해동용궁사",
            signatureFoods = "돼지국밥 · 밀면 · 동래 파전 · 자갈치 회·씨앗호떡",
            culturalFeatures = "산과 바다가 어우러진 항구 도시 특유의 개방감과 언덕 계단 마을·야경 문화"
        )
        city.contains("파리") || city.equals("paris", ignoreCase = true) -> DestinationOverview(
            cityName = city,
            keyLandmarks = "에펠탑 · 루브르·오르세 미술관 · 몽마르트 언덕 · 개선문",
            signatureFoods = "크루아상·바게트 · 에스카르고·스테이크 프리트 · 마카롱 · 내추럴 와인",
            culturalFeatures = "노천 테라스 카페에서 여유를 즐기는 살롱·예술 문화와 센강변 보행 친화적 산책 감성"
        )
        city.contains("피렌체") || city.equals("florence", ignoreCase = true) -> DestinationOverview(
            cityName = city,
            keyLandmarks = "두오모 성당(산타 마리아 델 피오레) · 우피치 미술관 · 베키오 다리 · 미켈란젤로 광장",
            signatureFoods = "비스테카 알라 피오렌티나(티본스테이크) · 트러플 파스타 · 젤라또 · 키안티 와인",
            culturalFeatures = "르네상스 예술과 가죽 공방 장인 정신, 언덕 와이너리의 미식 전통이 살아 숨 쉬는 도시"
        )
        city.contains("방콕") || city.equals("bangkok", ignoreCase = true) -> DestinationOverview(
            cityName = city,
            keyLandmarks = "왕궁·왓포·왓아룬 사원 · 차오프라야 강 · 아이콘시암 · 룸피니 공원",
            signatureFoods = "팟타이 · 똠얌꿍 · 솜땀(파파야 샐러드) · 망고 스티키 라이스",
            culturalFeatures = "황금빛 불교 사원과 현대 루프탑 바·야시장·타이 마사지 힐링이 공존하는 동남아 대표 허브"
        )
        city.contains("로마") || city.equals("rome", ignoreCase = true) -> DestinationOverview(
            cityName = city,
            keyLandmarks = "콜로세움 · 트레비 분수 · 판테온 · 바티칸 박물관",
            signatureFoods = "카르보나라·카치오 에 페페 · 로마식 화덕 피자 · 수플리 · 에스프레소",
            culturalFeatures = "고대 로마 유적과 바로크 광장이 일상 공간 속에 그대로 펼쳐지는 '노천 박물관' 도시"
        )
        city.contains("런던") || city.equals("london", ignoreCase = true) -> DestinationOverview(
            cityName = city,
            keyLandmarks = "대영박물관 · 타워 브리지 · 빅벤·버킹엄 궁전 · 코벤트 가든",
            signatureFoods = "피시 앤 칩스 · 선데이 로스트 · 버로우 마켓 길거리 음식 · 애프터눈 티",
            culturalFeatures = "무료 국립 박물관·웨스트엔드 뮤지컬과 다문화 마켓·전통 펍 문화가 발달한 도시"
        )
        else -> null
    }

    suspend fun verifySpotCoordinates(
        cityName: String,
        placeName: String
    ): Pair<Double, Double>? = withContext(Dispatchers.IO) {
        val query = listOf(placeName.trim(), cityName.trim()).filter { it.isNotBlank() }.joinToString(" ")
        if (query.isBlank()) return@withContext null
        val key = query.lowercase(Locale.ROOT)
        coordVerifyCache[key]?.let { return@withContext it }

        runCatching {
            val hit = nominatimApi.searchPlace(query = query).firstOrNull()
            val lat = hit?.lat?.toDoubleOrNull()
            val lon = hit?.lon?.toDoubleOrNull()
            if (lat != null && lon != null) {
                val pair = lat to lon
                coordVerifyCache[key] = pair
                pair
            } else {
                null
            }
        }.getOrNull()
    }

    suspend fun resolveCityCoordinates(query: String): ResolvedDestination? = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.isBlank()) return@withContext null
        val cacheKey = clean.lowercase(Locale.ROOT)
        cityCache[cacheKey]?.let { return@withContext it }

        try {
            val response = geocodingApi.searchCity(name = clean, count = 1)
            val first = response.results?.firstOrNull() ?: return@withContext null
            val resolved = ResolvedDestination(
                city = first.name.ifBlank { clean },
                country = first.country ?: "세계",
                latitude = first.latitude,
                longitude = first.longitude
            )
            cityCache[cacheKey] = resolved
            cityCache[resolved.city.lowercase(Locale.ROOT)] = resolved
            resolved
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Geocoding lookup failed for $clean", e)
            null
        }
    }

    suspend fun fetchOpenPlacesNear(
        cityName: String,
        latitude: Double,
        longitude: Double
    ): Result<List<DiscoveredPlace>> = withContext(Dispatchers.IO) {
        val cacheKey = cityName.trim().lowercase(Locale.ROOT)
        try {
            val wikiDeferred = async { fetchWikiLandmarks(cityName, latitude, longitude) }
            val osmDeferred = async { fetchOsmVenues(cityName, latitude, longitude) }

            val wikiPlaces = wikiDeferred.await()
            val osmPlaces = osmDeferred.await()

            var combined = (wikiPlaces + osmPlaces)
                .distinctBy { it.name.lowercase(Locale.ROOT) }

            if (combined.size < 4) {
                val nominatimFallback = fetchNominatimCityPois(cityName, latitude, longitude)
                combined = (combined + nominatimFallback)
                    .distinctBy { it.name.lowercase(Locale.ROOT) }
            }

            val ranked = combined
                .sortedByDescending { it.prominenceScore }
                .take(20)

            if (ranked.isEmpty()) {
                val stale = placesCache[cacheKey]
                if (!stale.isNullOrEmpty()) {
                    Result.success(stale)
                } else {
                    Result.failure(IllegalStateException("'$cityName' 주변 명소 데이터를 불러오지 못했습니다."))
                }
            } else {
                placesCache[cacheKey] = ranked
                Result.success(ranked)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Open places fetch failed for $cityName", e)
            Result.failure(e)
        }
    }

    private suspend fun fetchNominatimCityPois(
        cityName: String,
        baseLat: Double,
        baseLon: Double
    ): List<DiscoveredPlace> = withContext(Dispatchers.IO) {
        val attractionHits = runCatching {
            nominatimApi.searchPlace(query = "$cityName landmark attraction", limit = 8)
        }.getOrElse { emptyList() }
        val foodHits = if (attractionHits.size < 6) {
            runCatching {
                nominatimApi.searchPlace(query = "$cityName restaurant cafe", limit = 6)
            }.getOrElse { emptyList() }
        } else {
            emptyList()
        }

        val hits = attractionHits + foodHits
        hits.mapIndexedNotNull { idx, dto ->
            val lat = dto.lat.toDoubleOrNull() ?: return@mapIndexedNotNull null
            val lon = dto.lon.toDoubleOrNull() ?: return@mapIndexedNotNull null
            if (kotlin.math.abs(lat - baseLat) > 1.0 || kotlin.math.abs(lon - baseLon) > 1.0) {
                return@mapIndexedNotNull null
            }
            val displayParts = dto.displayName.orEmpty().split(",").map { it.trim() }.filter { it.isNotBlank() }
            val rawName = dto.name?.trim().orEmpty().ifBlank { displayParts.firstOrNull().orEmpty() }
            if (rawName.length < 2 || rawName.equals(cityName, ignoreCase = true)) return@mapIndexedNotNull null

            val district = displayParts.getOrNull(1)?.take(18).orEmpty().ifBlank { cityName }
            val cat = when (dto.category?.lowercase(Locale.ROOT)) {
                "amenity" -> if (dto.type in listOf("cafe", "bar", "pub")) "카페·바" else "식당"
                "tourism" -> when (dto.type) {
                    "hotel", "hostel" -> "숙소"
                    "museum", "gallery", "theme_park" -> "액티비티"
                    else -> "관광지"
                }
                else -> "관광지"
            }
            val score = 70 + ((dto.importance ?: 0.3) * 100).toInt()
            DiscoveredPlace(
                id = "nom_${dto.placeId}_$idx",
                name = rawName,
                category = cat,
                summary = "$district ${dto.type ?: cat} 추천 스팟",
                latitude = lat,
                longitude = lon,
                sourceLabel = "OSM 검증",
                referenceUrl = "https://www.openstreetmap.org/?mlat=${
                    (lat * 10000).roundToInt() / 10000.0
                }&mlon=${(lon * 10000).roundToInt() / 10000.0}",
                estimatedCostKrw = estimateCostForCategory(cat),
                districtLabel = district,
                prominenceScore = score
            )
        }
    }

    private suspend fun fetchWikiLandmarks(cityName: String, lat: Double, lon: Double): List<DiscoveredPlace> {
        val coordStr = String.format(Locale.US, "%.5f|%.5f", lat, lon)
        val koPages = runCatching {
            koWikiApi.geoSearchWithExtracts(coords = coordStr, limit = 20).query?.pages?.values.orEmpty()
        }.getOrElse {
            Log.w(TAG, "ko.wikipedia geoSearch failed", it)
            emptyList()
        }

        val pages = if (koPages.size >= 8) {
            koPages
        } else {
            val enPages = runCatching {
                enWikiApi.geoSearchWithExtracts(coords = coordStr, limit = 20).query?.pages?.values.orEmpty()
            }.getOrElse {
                Log.w(TAG, "en.wikipedia geoSearch failed", it)
                emptyList()
            }
            (koPages + enPages).distinctBy { it.title }
        }

        return pages.mapNotNull { page ->
            val coord = page.coordinates?.firstOrNull() ?: return@mapNotNull null
            val title = page.title.trim()
            val extract = page.extract?.replace("\n", " ")?.trim().orEmpty()
            if (title.isBlank() || isAdministrativeOrNoiseTitle(title, extract, cityName)) return@mapNotNull null

            val category = inferCategoryFromTitle(title, extract)
            val touristBoost = computeWikiTouristScore(title, extract)
            if (touristBoost < 20) return@mapNotNull null

            val summary = extract.take(105).ifBlank { "$cityName 대표 랜드마크" }
            DiscoveredPlace(
                id = "wiki_${page.pageid}",
                name = title,
                category = category,
                summary = summary,
                latitude = coord.lat,
                longitude = coord.lon,
                sourceLabel = "Wikipedia",
                referenceUrl = page.fullurl,
                estimatedCostKrw = estimateCostForCategory(category),
                districtLabel = cityName,
                prominenceScore = touristBoost
            )
        }
    }

    private suspend fun fetchOsmVenues(
        cityName: String,
        lat: Double,
        lon: Double
    ): List<DiscoveredPlace> {
        val latStr = String.format(Locale.US, "%.5f", lat)
        val lonStr = String.format(Locale.US, "%.5f", lon)
        val ql = """
            [out:json][timeout:12];
            (
              node(around:4500,$latStr,$lonStr)["wikipedia"]["name"];
              node(around:3500,$latStr,$lonStr)["tourism"~"^(attraction|museum|viewpoint|gallery)$"]["name"];
              node(around:3500,$latStr,$lonStr)["historic"~"^(castle|monument|palace|temple|shrine)$"]["name"];
              node(around:2500,$latStr,$lonStr)["amenity"~"^(restaurant|cafe|bar)$"]["website"]["name"];
            );
            out body 40;
        """.trimIndent()

        return runCatching {
            val body = overpassApi.queryPlaces(query = ql)
            val raw = body.string()
            val root = JSONObject(raw)
            val elements = root.optJSONArray("elements") ?: return@runCatching emptyList()
            buildList {
                for (i in 0 until elements.length()) {
                    val el = elements.optJSONObject(i) ?: continue
                    val tags = el.optJSONObject("tags") ?: continue
                    val nameKo = tags.optString("name:ko")
                    val nameEn = tags.optString("name:en")
                    val rawName = tags.optString("name")
                    val displayName = nameKo.ifBlank { rawName }.ifBlank { nameEn }.trim()
                    if (displayName.isBlank() || displayName.length < 2) continue

                    val center = el.optJSONObject("center")
                    val pLat = el.optDouble("lat", Double.NaN).takeIf { !it.isNaN() }
                        ?: center?.optDouble("lat", Double.NaN)
                        ?: Double.NaN
                    val pLon = el.optDouble("lon", Double.NaN).takeIf { !it.isNaN() }
                        ?: center?.optDouble("lon", Double.NaN)
                        ?: Double.NaN
                    if (pLat.isNaN() || pLon.isNaN()) continue

                    val amenity = tags.optString("amenity")
                    val tourism = tags.optString("tourism")
                    val historic = tags.optString("historic")
                    val cuisine = tags.optString("cuisine")
                    val hasWiki = tags.has("wikipedia") || tags.has("wikidata")
                    val hasWebsite = tags.has("website") || tags.has("contact:website") || tags.has("contact:instagram")
                    val hasHours = tags.has("opening_hours")

                    val category = when {
                        tourism == "hotel" -> "숙소"
                        tourism in listOf("museum", "gallery", "theme_park") -> "액티비티"
                        tourism in listOf("attraction", "viewpoint") || historic.isNotBlank() -> "관광지"
                        amenity in listOf("cafe", "bar", "pub") -> "카페·바"
                        amenity == "restaurant" -> "식당"
                        else -> "관광지"
                    }

                    val district = tags.optString("addr:suburb")
                        .ifBlank { tags.optString("addr:quarter") }
                        .ifBlank { tags.optString("addr:neighbourhood") }
                        .ifBlank { tags.optString("addr:street") }
                        .ifBlank { cityName }

                    val score = (if (hasWiki) 120 else 0) +
                        (if (tourism.isNotBlank() || historic.isNotBlank()) 65 else 0) +
                        (if (hasWebsite) 45 else 0) +
                        (if (hasHours || cuisine.isNotBlank()) 25 else 0) +
                        (if (district != cityName) 15 else 0)

                    val detailParts = listOfNotNull(
                        cuisine.takeIf { it.isNotBlank() }?.replace(";", ", "),
                        district.takeIf { it.isNotBlank() && it != cityName },
                        tags.optString("opening_hours").takeIf { it.isNotBlank() }?.take(22)
                    )
                    val summary = if (detailParts.isNotEmpty()) {
                        detailParts.joinToString(" · ")
                    } else {
                        "$district 주요 $category 스팟"
                    }

                    add(
                        DiscoveredPlace(
                            id = "osm_${el.optLong("id", i.toLong())}",
                            name = displayName,
                            category = category,
                            summary = summary,
                            latitude = pLat,
                            longitude = pLon,
                            sourceLabel = if (hasWiki) "명소 검증" else "OSM 검증",
                            referenceUrl = tags.optString("website").ifBlank {
                                "https://www.openstreetmap.org/?mlat=${
                                    (pLat * 10000).roundToInt() / 10000.0
                                }&mlon=${(pLon * 10000).roundToInt() / 10000.0}"
                            },
                            estimatedCostKrw = estimateCostForCategory(category),
                            districtLabel = district,
                            prominenceScore = score
                        )
                    )
                }
            }
        }.getOrElse {
            Log.w(TAG, "Overpass OSM fetch failed for $cityName", it)
            emptyList()
        }
    }

    internal fun isAdministrativeOrNoiseTitle(title: String, extract: String, cityName: String): Boolean {
        val lower = title.lowercase(Locale.ROOT)
        if (title.equals(cityName, ignoreCase = true)) return true
        val noisePatterns = listOf(
            "구청", "시청", "초등학교", "중학교", "고등학교", "대학교", "병원",
            "행정구역", "선거구", "도도부현", "특별구", "대교", "터널", "고속도로",
            "ward of", "wards of", "municipality", "prefecture", "high school", "hospital", "railway station"
        )
        if (noisePatterns.any { lower.contains(it) }) return true
        if ((title.endsWith("구") || title.endsWith("동") || title.endsWith("현")) &&
            (extract.contains("행정구역") || extract.contains("특별구") || extract.contains("자치구") || extract.contains("법정동"))
        ) {
            return true
        }
        return false
    }

    private fun computeWikiTouristScore(title: String, extract: String): Int {
        val text = "$title $extract".lowercase(Locale.ROOT)
        var score = 25
        val positive = listOf(
            "관광", "명소", "타워", "전망대", "신사", "사원", "성", "궁", "박물관", "미술관", "시장", "공원", "광장", "거리", "해수욕장", "온천",
            "landmark", "tower", "observatory", "temple", "shrine", "castle", "palace", "museum", "gallery", "market", "park", "square", "beach", "district"
        )
        positive.forEach { kw ->
            if (text.contains(kw)) score += 35
        }
        return score
    }

    private fun inferCategoryFromTitle(title: String, extract: String): String {
        val text = "$title $extract".lowercase(Locale.ROOT)
        return when {
            text.contains("미술관") || text.contains("박물관") || text.contains("museum") || text.contains("gallery") -> "액티비티"
            text.contains("호텔") || text.contains("hotel") || text.contains("resort") -> "숙소"
            text.contains("시장") || text.contains("백화점") || text.contains("쇼핑") || text.contains("market") || text.contains("shopping") -> "쇼핑"
            else -> "관광지"
        }
    }

    private fun estimateCostForCategory(category: String): Long = when (category) {
        "숙소" -> 150_000L
        "식당" -> 35_000L
        "카페·바" -> 22_000L
        "액티비티" -> 25_000L
        "쇼핑" -> 50_000L
        "교통" -> 15_000L
        "항공" -> 350_000L
        else -> 18_000L
    }

    companion object {
        private const val TAG = "OpenPlacesRepository"
    }
}
