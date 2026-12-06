package com.travelpilot.app.data.repository

import kotlinx.coroutines.delay

data class GeneratedStopDraft(
    val dayNumber: Int,
    val timeSlot: String,
    val title: String,
    val placeName: String,
    val category: String,
    val latitude: Double,
    val longitude: Double,
    val estimatedCostKrw: Long,
    val notes: String
)

data class GeneratedExpenseDraft(
    val title: String,
    val category: String,
    val amountKrw: Long,
    val dayNumber: Int,
    val note: String
)

data class AiCompleteTripDraft(
    val title: String,
    val destinationCity: String,
    val country: String,
    val latitude: Double,
    val longitude: Double,
    val startDate: String,
    val endDate: String,
    val totalDays: Int,
    val totalBudgetKrw: Long,
    val bannerKey: String,
    val notes: String,
    val flightCallsign: String,
    val flightRouteLabel: String,
    val stops: List<GeneratedStopDraft>,
    val initialExpenses: List<GeneratedExpenseDraft>,
    val summaryMessage: String,
    val isSampleMode: Boolean = true,
    val destinationOverview: DestinationOverview? = null
)

data class AiChatReply(
    val message: String,
    val suggestedFollowUps: List<String>,
    val isSampleMode: Boolean = true
)

data class AiBudgetAdvice(
    val headline: String,
    val tips: List<String>,
    val isSampleMode: Boolean = true
)

data class TripContextSnapshot(
    val tripTitle: String,
    val destinationCity: String,
    val totalDays: Int,
    val totalBudgetKrw: Long,
    val spentKrw: Long,
    val itineraryCount: Int,
    val currentWeatherSummary: String?,
    val baseLatitude: Double,
    val baseLongitude: Double
)

/**
 * Abstraction for AI travel planning capabilities.
 * When Firebase is enabled in AI Studio, swap PlaceholderAiRepository with a
 * Firebase AI Logic implementation using Firebase.ai.generativeModel("gemini-3.5-flash-lite").
 */
interface AiRepository {
    val isSampleMode: Boolean

    suspend fun generateOneTapTrip(
        naturalPrompt: String,
        preferredStyle: String? = null
    ): AiCompleteTripDraft

    suspend fun generateThemedTrip(
        themeCategory: String,
        courseId: String
    ): AiCompleteTripDraft

    suspend fun askTravelAgent(
        prompt: String,
        context: TripContextSnapshot
    ): AiChatReply

    suspend fun optimizeBudget(context: TripContextSnapshot): AiBudgetAdvice

    suspend fun discoverGoogleSnsHotspots(
        cityName: String,
        countryLabel: String,
        latitude: Double,
        longitude: Double
    ): List<DiscoveredPlace>

    suspend fun discoverGoogleSnsHotspotsWithOverview(
        cityName: String,
        countryLabel: String,
        latitude: Double,
        longitude: Double
    ): HotspotDiscoveryResult = HotspotDiscoveryResult(
        overview = null,
        places = discoverGoogleSnsHotspots(cityName, countryLabel, latitude, longitude)
    )

    suspend fun checkLiveFlightsAndTransit(
        cityName: String,
        countryLabel: String,
        flights: List<com.travelpilot.app.data.local.WatchedFlightEntity>
    ): com.travelpilot.app.data.model.LiveFlightTransitIntel

    suspend fun proposeDisruptionAlternatives(
        tripTitle: String,
        cityName: String,
        countryLabel: String,
        remainingBudgetKrw: Long,
        disruption: com.travelpilot.app.data.model.DetectedDisruption,
        affectedStops: List<com.travelpilot.app.data.local.ItineraryItemEntity>,
        nearbyTransit: List<com.travelpilot.app.data.model.LocalTransitStation>
    ): com.travelpilot.app.data.model.AiDisruptionProposal

    suspend fun generatePixelWalkGuideLine(
        room: com.travelpilot.app.data.model.PixelWalkRoom,
        tappedObject: com.travelpilot.app.data.model.PixelInteractiveObject?,
        tripCity: String,
        tripTitle: String,
        existingStopTitles: List<String>,
        weatherSummary: String?,
        isRaining: Boolean
    ): com.travelpilot.app.data.model.PixelWalkGuideReply

    suspend fun expandPlaceAssociations(
        city: String,
        anchorPlace: String,
        relatedPlaces: List<String>
    ): Result<String> = Result.success(
        buildString {
            append("[샘플 AI] '$anchorPlace' 연계 동선 팁 ($city)\n")
            val targets = relatedPlaces.take(3).joinToString(" → ").ifBlank { "인근 명소" }
            append("• 추천 순서: $anchorPlace → $targets\n")
            append("• 혼잡 시간대를 피해 오전/일몰 전 이동하면 대기 시간을 줄일 수 있습니다.")
        }
    )

    suspend fun askEtiquetteDeepQuestion(
        room: com.travelpilot.app.data.model.PixelWalkRoom,
        scenarioTitle: String,
        userQuestion: String,
        tripCity: String
    ): com.travelpilot.app.data.model.EtiquetteAiFollowUpReply
}

private data class CityTemplateData(
    val city: String,
    val country: String,
    val lat: Double,
    val lon: Double,
    val bannerKey: String,
    val defaultDays: Int,
    val defaultBudgetKrw: Long,
    val callsign: String,
    val routeLabel: String,
    val flightEstimateKrw: Long,
    val stayEstimatePerNightKrw: Long,
    val spots: List<GeneratedStopDraft>
)

class PlaceholderAiRepository : AiRepository {
    override val isSampleMode: Boolean = true
    private val overviewHelper = OpenPlacesRepository()

    private val cityTemplates = listOf(
        CityTemplateData(
            city = "도쿄",
            country = "일본",
            lat = 35.6762,
            lon = 139.6503,
            bannerKey = "tokyo",
            defaultDays = 4,
            defaultBudgetKrw = 1_500_000L,
            callsign = "KAL703",
            routeLabel = "ICN → NRT",
            flightEstimateKrw = 410_000L,
            stayEstimatePerNightKrw = 160_000L,
            spots = listOf(
                GeneratedStopDraft(1, "10:00", "나리타 공항 도착 & 스카이라이너", "나리타 국제공항 (NRT)", "항공", 35.7720, 140.3929, 25_000L, "우에노역 직통 이동"),
                GeneratedStopDraft(1, "12:30", "긴자 호텔 체크인 & 짐 보관", "긴자 부티크 호텔", "숙소", 35.6681, 139.7646, 160_000L, "체크인 전 프론트 짐 보관"),
                GeneratedStopDraft(1, "14:00", "센소지 & 나카미세 도리", "아사쿠사 센소지", "관광지", 35.7148, 139.7967, 18_000L, "전통 거리 산책 및 간식"),
                GeneratedStopDraft(1, "18:30", "도쿄 스카이트리 야경", "도쿄 스카이트리", "관광지", 35.7101, 139.8107, 32_000L, "일몰 타임 입장 추천"),
                GeneratedStopDraft(2, "08:30", "츠키지 장외시장 아침 식사", "츠키지 장외시장", "식당", 35.6655, 139.7707, 42_000L, "신선한 카이센동 & 타마고야키"),
                GeneratedStopDraft(2, "13:30", "모리 미술관 & 롯폰기 전망", "모리 미술관", "액티비티", 35.6605, 139.7292, 24_000L, "현대미술 기획전"),
                GeneratedStopDraft(2, "17:30", "시부야 스카이 루프탑", "시부야 스카이", "관광지", 35.6585, 139.7023, 28_000L, "도쿄 360도 파노라마 야경"),
                GeneratedStopDraft(3, "10:30", "메이지 신궁 숲길 산책", "메이지 신궁", "관광지", 35.6764, 139.6993, 12_000L, "도심 속 고즈넉한 산책"),
                GeneratedStopDraft(3, "13:00", "오모테산도 브런치 & 편집샵", "오모테산도 힐즈", "쇼핑", 35.6673, 139.7086, 55_000L, "트렌디 카페 투어"),
                GeneratedStopDraft(4, "11:00", "긴자 식스 & 기념품 쇼핑", "긴자 식스", "쇼핑", 35.6696, 139.7640, 70_000L, "공항 출발 전 쇼핑")
            )
        ),
        CityTemplateData(
            city = "파리",
            country = "프랑스",
            lat = 48.8566,
            lon = 2.3522,
            bannerKey = "paris",
            defaultDays = 5,
            defaultBudgetKrw = 2_800_000L,
            callsign = "AFR267",
            routeLabel = "ICN → CDG",
            flightEstimateKrw = 1_150_000L,
            stayEstimatePerNightKrw = 230_000L,
            spots = listOf(
                GeneratedStopDraft(1, "13:30", "샤를 드골 도착 & 생제르맹 체크인", "생제르맹 데 프레", "숙소", 48.8540, 2.3330, 45_000L, "RER B선 시내 이동"),
                GeneratedStopDraft(1, "17:30", "트로카데로 & 에펠탑 일몰", "에펠탑", "관광지", 48.8584, 2.2945, 35_000L, "매시 정각 화이트 에펠 점등"),
                GeneratedStopDraft(2, "09:30", "루브르 박물관 명작 투어", "루브르 박물관", "액티비티", 48.8606, 2.3376, 32_000L, "사전 타임슬롯 예약 필수"),
                GeneratedStopDraft(2, "14:00", "튈르리 정원 & 오랑주리 미술관", "오랑주리 미술관", "액티비티", 48.8638, 2.3227, 22_000L, "모네 수련 연작 감상"),
                GeneratedStopDraft(3, "10:00", "오르세 미술관 & 센강 산책", "오르세 미술관", "액티비티", 48.8600, 2.3266, 25_000L, "인상파 컬렉션"),
                GeneratedStopDraft(3, "16:30", "마레 지구 빈티지 & 카페", "르 마레 지구", "쇼핑", 48.8575, 2.3622, 60_000L, "보주 광장 피크닉"),
                GeneratedStopDraft(4, "10:30", "몽마르트 언덕 & 사크레쾨르", "몽마르트 사크레쾨르", "관광지", 48.8867, 2.3431, 30_000L, "화가의 광장 거리 감상"),
                GeneratedStopDraft(5, "11:00", "샹젤리제 & 개선문 전망대", "파리 개선문", "관광지", 48.8738, 2.2950, 26_000L, "출국 전 파리 시내 조망")
            )
        ),
        CityTemplateData(
            city = "오사카",
            country = "일본",
            lat = 34.6937,
            lon = 135.5023,
            bannerKey = "tokyo",
            defaultDays = 3,
            defaultBudgetKrw = 1_100_000L,
            callsign = "AAR112",
            routeLabel = "ICN → KIX",
            flightEstimateKrw = 320_000L,
            stayEstimatePerNightKrw = 135_000L,
            spots = listOf(
                GeneratedStopDraft(1, "11:00", "간사이 공항 라피트 난바 이동", "난바역", "교통", 34.6645, 135.5013, 18_000L, "특급 라피트 38분 소요"),
                GeneratedStopDraft(1, "13:00", "난바 호텔 체크인", "난바 스테이션 호텔", "숙소", 34.6658, 135.5009, 135_000L, "체크인 후 도톤보리 도보 이동"),
                GeneratedStopDraft(1, "14:30", "구로몬 시장 & 도톤보리 먹방", "도톤보리 글리코상", "식당", 34.6687, 135.5013, 45_000L, "타코야키 & 오코노미야키"),
                GeneratedStopDraft(2, "09:30", "오사카성 천수각 & 공원", "오사카성", "관광지", 34.6873, 135.5262, 15_000L, "오전 산책 추천"),
                GeneratedStopDraft(2, "15:00", "우메다 공중정원 전망대", "우메다 스카이 빌딩", "관광지", 34.7055, 135.4904, 22_000L, "석양 & 야경 감상"),
                GeneratedStopDraft(3, "10:30", "신세카이 츠텐카쿠 & 쿠시카츠", "츠텐카쿠", "식당", 34.6525, 135.5063, 35_000L, "로컬 점심 식사")
            )
        ),
        CityTemplateData(
            city = "방콕",
            country = "태국",
            lat = 13.7563,
            lon = 100.5018,
            bannerKey = "island",
            defaultDays = 4,
            defaultBudgetKrw = 1_300_000L,
            callsign = "THA657",
            routeLabel = "ICN → BKK",
            flightEstimateKrw = 450_000L,
            stayEstimatePerNightKrw = 120_000L,
            spots = listOf(
                GeneratedStopDraft(1, "15:00", "차오프라야 강변 호텔 체크인", "아이콘시암", "숙소", 13.7267, 100.5105, 40_000L, "실내 수상시장 쑥시암 식사"),
                GeneratedStopDraft(2, "09:00", "왕궁 & 왓포 사원 투어", "왓포 사원", "관광지", 13.7465, 100.4930, 30_000L, "오전 방문으로 더위 피하기"),
                GeneratedStopDraft(2, "17:30", "왓아룬 일몰 리버뷰 디너", "왓 아룬", "식당", 13.7437, 100.4889, 55_000L, "강 건너 루프탑 레스토랑"),
                GeneratedStopDraft(3, "11:00", "시암 파라곤 & 스파 힐링", "시암 파라곤", "쇼핑", 13.7462, 100.5347, 65_000L, "시원한 실내 쇼핑과 마사지"),
                GeneratedStopDraft(4, "10:30", "룸피니 공원 & 로컬 카페", "룸피니 공원", "카페·바", 13.7314, 100.5414, 25_000L, "여유로운 마지막 날")
            )
        ),
        CityTemplateData(
            city = "제주",
            country = "대한민국",
            lat = 33.4996,
            lon = 126.5312,
            bannerKey = "island",
            defaultDays = 3,
            defaultBudgetKrw = 750_000L,
            callsign = "KAL1201",
            routeLabel = "GMP → CJU",
            flightEstimateKrw = 160_000L,
            stayEstimatePerNightKrw = 140_000L,
            spots = listOf(
                GeneratedStopDraft(1, "10:30", "제주공항 도착 & 애월 브런치 카페", "애월 카페거리", "카페·바", 33.4622, 126.3106, 35_000L, "오션뷰 브런치"),
                GeneratedStopDraft(1, "15:00", "애월 오션뷰 스테이 체크인", "애월 스테이", "숙소", 33.4610, 126.3290, 140_000L, "짐 풀고 해안 산책"),
                GeneratedStopDraft(1, "16:30", "협재 해수욕장 산책", "협재 해수욕장", "관광지", 33.3941, 126.2397, 15_000L, "비양도 일몰 감상"),
                GeneratedStopDraft(2, "09:30", "성산일출봉 & 섭지코지", "성산일출봉", "관광지", 33.4581, 126.9425, 20_000L, "해안 절경 트레킹"),
                GeneratedStopDraft(2, "18:00", "흑돼지 저녁 식사", "서귀포 올레시장", "식당", 33.2496, 126.5641, 65_000L, "야시장 간식 & 로컬 맛집"),
                GeneratedStopDraft(3, "10:30", "비자림 숲길 힐링 산책", "비자림", "액티비티", 33.4910, 126.8099, 15_000L, "피톤치드 산책 후 공항 이동")
            )
        ),
        CityTemplateData(
            city = "서울",
            country = "대한민국",
            lat = 37.5665,
            lon = 126.9780,
            bannerKey = "tokyo",
            defaultDays = 2,
            defaultBudgetKrw = 500_000L,
            callsign = "KAL081",
            routeLabel = "ICN → JFK",
            flightEstimateKrw = 0L,
            stayEstimatePerNightKrw = 180_000L,
            spots = listOf(
                GeneratedStopDraft(1, "10:30", "경복궁 & 서촌 한옥 산책", "경복궁", "관광지", 37.5796, 126.9770, 20_000L, "한옥 카페 브런치"),
                GeneratedStopDraft(1, "15:00", "을지로 부티크 호텔 체크인", "을지로 스테이", "숙소", 37.5658, 126.9912, 180_000L, "도심 호캉스 체크인"),
                GeneratedStopDraft(1, "17:30", "남산 서울타워 야경", "N서울타워", "관광지", 37.5512, 126.9882, 26_000L, "케이블카 왕복 추천"),
                GeneratedStopDraft(2, "11:30", "성수동 편집샵 & 베이커리", "성수동 카페거리", "쇼핑", 37.5445, 127.0560, 55_000L, "트렌디 팝업 투어")
            )
        )
    )

    override suspend fun generateOneTapTrip(
        naturalPrompt: String,
        preferredStyle: String?
    ): AiCompleteTripDraft {
        delay(380)
        val trimmed = naturalPrompt.trim()

        val matchedCity = cityTemplates.firstOrNull { tpl ->
            trimmed.contains(tpl.city, ignoreCase = true)
        }

        val parsedDays = Regex("""(\d+)\s*박\s*(\d+)\s*일""").find(trimmed)?.groupValues?.getOrNull(2)?.toIntOrNull()
            ?: Regex("""(\d+)\s*일""").find(trimmed)?.groupValues?.getOrNull(1)?.toIntOrNull()

        val parsedBudget = Regex("""(\d+)\s*만\s*원?""").find(trimmed)?.groupValues?.getOrNull(1)?.toLongOrNull()
            ?.times(10_000L)

        val styleLabel = preferredStyle ?: when {
            trimmed.contains("미식") || trimmed.contains("먹방") || trimmed.contains("맛집") -> "미식 & 로컬"
            trimmed.contains("아트") || trimmed.contains("박물관") || trimmed.contains("감성") -> "아트 & 감성"
            trimmed.contains("힐링") || trimmed.contains("자연") || trimmed.contains("휴양") -> "힐링 & 자연"
            trimmed.contains("쇼핑") || trimmed.contains("야경") -> "쇼핑 & 야경"
            else -> "스마트 밸런스"
        }

        val template = matchedCity
        val city = template?.city ?: extractFallbackCity(trimmed)
        val country = template?.country ?: "해외/국내"
        val lat = template?.lat ?: 35.6762
        val lon = template?.lon ?: 139.6503
        val totalDays = (parsedDays ?: template?.defaultDays ?: 3).coerceIn(1, 7)
        val totalBudget = (parsedBudget ?: template?.defaultBudgetKrw ?: 1_200_000L).coerceAtLeast(100_000L)
        val bannerKey = template?.bannerKey ?: when {
            city.contains("파리") || city.contains("런던") || city.contains("로마") -> "paris"
            city.contains("제주") || city.contains("방콕") || city.contains("발리") || city.contains("하와이") || city.contains("오키나와") -> "island"
            else -> "tokyo"
        }

        val stops = if (template != null) {
            val baseSpots = template.spots.filter { it.dayNumber <= totalDays }.toMutableList()
            val coveredDays = baseSpots.map { it.dayNumber }.toSet()
            for (d in 1..totalDays) {
                if (d !in coveredDays) {
                    baseSpots.add(
                        GeneratedStopDraft(
                            dayNumber = d,
                            timeSlot = "11:00",
                            title = "[샘플] $city ${d}일차 $styleLabel 자유 일정",
                            placeName = "$city 센트럴 구역",
                            category = "관광지",
                            latitude = lat + d * 0.008,
                            longitude = lon - d * 0.006,
                            estimatedCostKrw = 35_000L,
                            notes = "샘플 AI 추천 보완 일정"
                        )
                    )
                }
            }
            baseSpots.sortedWith(compareBy({ it.dayNumber }, { it.timeSlot }))
        } else {
            buildList {
                for (d in 1..totalDays) {
                    add(
                        GeneratedStopDraft(
                            dayNumber = d,
                            timeSlot = "10:00",
                            title = "[샘플] $city ${d}일차 오전 $styleLabel 코스",
                            placeName = "$city 중심가 랜드마크",
                            category = "관광지",
                            latitude = lat + d * 0.009,
                            longitude = lon + d * 0.007,
                            estimatedCostKrw = 30_000L,
                            notes = "샘플 AI 자동 생성 일정"
                        )
                    )
                    add(
                        GeneratedStopDraft(
                            dayNumber = d,
                            timeSlot = "13:00",
                            title = "[샘플] $city 로컬 맛집 점심",
                            placeName = "$city 시그니처 다이닝",
                            category = "식당",
                            latitude = lat - d * 0.005,
                            longitude = lon + d * 0.008,
                            estimatedCostKrw = 40_000L,
                            notes = "현지 추천 메뉴"
                        )
                    )
                }
            }
        }

        val initialExpenses = buildList {
            val flightCost = template?.flightEstimateKrw ?: (totalBudget * 0.25).toLong()
            if (flightCost > 0L) {
                add(
                    GeneratedExpenseDraft(
                        title = "${city} 왕복 항공권 (예상)",
                        category = "항공",
                        amountKrw = flightCost.coerceAtMost((totalBudget * 0.45).toLong()),
                        dayNumber = 1,
                        note = "[샘플 AI] 자동 배정 예산"
                    )
                )
            }
            val nights = (totalDays - 1).coerceAtLeast(1)
            val stayCost = ((template?.stayEstimatePerNightKrw ?: 130_000L) * nights)
                .coerceAtMost((totalBudget * 0.4).toLong())
            add(
                GeneratedExpenseDraft(
                    title = "${city} 숙소 ${nights}박 (예상)",
                    category = "숙박",
                    amountKrw = stayCost,
                    dayNumber = 1,
                    note = "[샘플 AI] 자동 배정 예산"
                )
            )
        }

        val startDay = "2027-11-20"
        val endDay = "2027-11-${20 + (totalDays - 1)}"

        return AiCompleteTripDraft(
            title = "$city ${totalDays}일 · $styleLabel",
            destinationCity = city,
            country = country,
            latitude = lat,
            longitude = lon,
            startDate = startDay,
            endDate = endDay,
            totalDays = totalDays,
            totalBudgetKrw = totalBudget,
            bannerKey = bannerKey,
            notes = "[샘플 AI] 원클릭 생성 ($styleLabel)",
            flightCallsign = template?.callsign ?: "KAL081",
            flightRouteLabel = template?.routeLabel ?: "ICN → $city",
            stops = stops,
            initialExpenses = initialExpenses,
            summaryMessage = "[샘플 AI 응답 · Firebase 필요] '$city ${totalDays}일 ($styleLabel)' 일정 ${stops.size}개, 예상 예산, 관심 항공편 및 실시간 날씨가 한 번에 세팅되었습니다.",
            isSampleMode = true,
            destinationOverview = overviewHelper.buildDestinationOverview(city)
        )
    }

    private fun extractFallbackCity(prompt: String): String {
        val cleaned = prompt
            .replace(Regex("""\d+\s*박\s*\d+\s*일|\d+\s*일|\d+\s*만\s*원?"""), "")
            .replace(Regex("""여행|추천|해줘|짜줘|일정|미식|먹방|힐링|아트|쇼핑|가성비"""), "")
            .trim()
        return cleaned.split(" ").firstOrNull { it.isNotBlank() }?.take(12) ?: "도쿄"
    }

    override suspend fun generateThemedTrip(
        themeCategory: String,
        courseId: String
    ): AiCompleteTripDraft {
        delay(320)
        return when (courseId) {
            "beer_sapporo" -> AiCompleteTripDraft(
                title = "삿포로 맥주원 & 오타루 펍 3일",
                destinationCity = "삿포로",
                country = "일본",
                latitude = 43.0618,
                longitude = 141.3545,
                startDate = "2027-11-22",
                endDate = "2027-11-24",
                totalDays = 3,
                totalBudgetKrw = 1_150_000L,
                bannerKey = "tokyo",
                notes = "[샘플 AI] 맥주 테마 추천 코스",
                flightCallsign = "KAL765",
                flightRouteLabel = "ICN → CTS",
                stops = listOf(
                    GeneratedStopDraft(1, "13:00", "삿포로 맥주 박물관 & 시음 홀", "삿포로 맥주 박물관", "액티비티", 43.0716, 141.3688, 25_000L, "프리미엄 3종 맥주 샘플러"),
                    GeneratedStopDraft(1, "18:00", "맥주원 징기스칸 & 생맥주", "삿포로 비어가든", "식당", 43.0710, 141.3693, 65_000L, "양고기 구이와 갓 뽑은 클래식 생맥주"),
                    GeneratedStopDraft(2, "11:30", "오타루 운하 & 오타루 맥주 창고", "오타루 비어 No.1", "식당", 43.2007, 141.0017, 45_000L, "독일 정통 필스너·둥켈 하우스 브루"),
                    GeneratedStopDraft(2, "20:00", "스스키노 로컬 크래프트 탭룸", "스스키노 맥주거리", "카페·바", 43.0554, 141.3536, 40_000L, "홋카이도 홉 IPA 테이스팅"),
                    GeneratedStopDraft(3, "11:00", "오도리 공원 산책 & 카페", "오도리 공원", "관광지", 43.0598, 141.3470, 20_000L, "공항 이동 전 여유 산책")
                ),
                initialExpenses = listOf(
                    GeneratedExpenseDraft("인천-신치토세 항공권 (예상)", "항공", 390_000L, 1, "[샘플 AI] 맥주 테마 예산"),
                    GeneratedExpenseDraft("스스키노 호텔 2박 (예상)", "숙박", 320_000L, 1, "[샘플 AI] 맥주 테마 예산")
                ),
                summaryMessage = "[샘플 AI 응답 · Firebase 필요] 삿포로 맥주 테마 3일 일정이 완성되었습니다."
            )
            "beer_tokyo" -> AiCompleteTripDraft(
                title = "도쿄 에비스 & 다이칸야마 수제맥주 3일",
                destinationCity = "도쿄",
                country = "일본",
                latitude = 35.6467,
                longitude = 139.7101,
                startDate = "2027-11-22",
                endDate = "2027-11-24",
                totalDays = 3,
                totalBudgetKrw = 1_350_000L,
                bannerKey = "tokyo",
                notes = "[샘플 AI] 맥주 테마 추천 코스",
                flightCallsign = "KAL703",
                flightRouteLabel = "ICN → NRT",
                stops = listOf(
                    GeneratedStopDraft(1, "14:00", "에비스 맥주 기념관 & 테이스팅", "에비스 가든 플레이스", "액티비티", 35.6424, 139.7135, 22_000L, "에비스 생맥주 시음 투어"),
                    GeneratedStopDraft(1, "18:30", "다이칸야마 스프링밸리 브루어리", "스프링밸리 도쿄", "카페·바", 35.6496, 139.7045, 52_000L, "양조장 직영 6종 맥주 페어링"),
                    GeneratedStopDraft(2, "16:30", "아사쿠사 호피 거리 로컬 호프", "아사쿠사 호피 도리", "식당", 35.7140, 139.7944, 48_000L, "레트로 야외 선술집 거리"),
                    GeneratedStopDraft(3, "12:00", "시부야 크래프트 펍 & 쇼핑", "시부야 미야시타 파크", "쇼핑", 35.6620, 139.7021, 55_000L, "루프탑 산책 후 귀국")
                ),
                initialExpenses = listOf(
                    GeneratedExpenseDraft("인천-나리타 항공권 (예상)", "항공", 410_000L, 1, "[샘플 AI] 맥주 테마 예산"),
                    GeneratedExpenseDraft("에비스 숙소 2박 (예상)", "숙박", 340_000L, 1, "[샘플 AI] 맥주 테마 예산")
                ),
                summaryMessage = "[샘플 AI 응답 · Firebase 필요] 도쿄 크래프트 맥주 3일 일정이 완성되었습니다."
            )
            "beer_jeju" -> AiCompleteTripDraft(
                title = "제주 로컬 브루어리 & 애월 펍 2일",
                destinationCity = "제주",
                country = "대한민국",
                latitude = 33.4622,
                longitude = 126.3106,
                startDate = "2027-11-22",
                endDate = "2027-11-23",
                totalDays = 2,
                totalBudgetKrw = 650_000L,
                bannerKey = "island",
                notes = "[샘플 AI] 맥주 테마 추천 코스",
                flightCallsign = "KAL1201",
                flightRouteLabel = "GMP → CJU",
                stops = listOf(
                    GeneratedStopDraft(1, "13:30", "한림 로컬 브루어리 양조장 투어", "제주 한림 양조장", "액티비티", 33.3775, 126.2564, 28_000L, "제주 감귤·유채 에일 시음"),
                    GeneratedStopDraft(1, "18:00", "애월 오션뷰 수제맥주 & 피자", "애월 카페·펍 거리", "카페·바", 33.4622, 126.3106, 48_000L, "노을 보며 즐기는 위트에일"),
                    GeneratedStopDraft(2, "11:30", "동문시장 간식 & 기념품", "제주 동문시장", "쇼핑", 33.5122, 126.5284, 35_000L, "제주 로컬 맥주 캔 포장")
                ),
                initialExpenses = listOf(
                    GeneratedExpenseDraft("김포-제주 항공권 (예상)", "항공", 160_000L, 1, "[샘플 AI] 맥주 테마 예산"),
                    GeneratedExpenseDraft("애월 숙소 1박 (예상)", "숙박", 150_000L, 1, "[샘플 AI] 맥주 테마 예산")
                ),
                summaryMessage = "[샘플 AI 응답 · Firebase 필요] 제주 브루어리 2일 일정이 완성되었습니다."
            )
            "wine_paris" -> AiCompleteTripDraft(
                title = "파리 생제르맹 와인바 & 몽마르트 4일",
                destinationCity = "파리",
                country = "프랑스",
                latitude = 48.8566,
                longitude = 2.3522,
                startDate = "2027-11-22",
                endDate = "2027-11-25",
                totalDays = 4,
                totalBudgetKrw = 2_400_000L,
                bannerKey = "paris",
                notes = "[샘플 AI] 와인 테마 추천 코스",
                flightCallsign = "AFR267",
                flightRouteLabel = "ICN → CDG",
                stops = listOf(
                    GeneratedStopDraft(1, "17:00", "생제르맹 내추럴 와인 바 & 치즈", "생제르맹 데 프레", "카페·바", 48.8540, 2.3330, 68_000L, "부르고뉴·루아르 글라스 와인"),
                    GeneratedStopDraft(2, "14:00", "르 마레 와인 셀러 & 시음", "르 마레 지구", "쇼핑", 48.8575, 2.3622, 75_000L, "소믈리에 추천 내추럴 와인 바틀"),
                    GeneratedStopDraft(2, "18:30", "센강변 바게트·와인 피크닉", "센강 퐁데자르", "관광지", 48.8584, 2.3375, 32_000L, "석양과 함께 즐기는 보르도 레드"),
                    GeneratedStopDraft(3, "11:00", "몽마르트 클로 포도밭 산책", "몽마르트 포도밭", "관광지", 48.8876, 2.3396, 25_000L, "파리 도심 속 숨은 포도밭"),
                    GeneratedStopDraft(4, "12:00", "오르세 비스트로 스테이크 페어링", "오르세 지구", "식당", 48.8600, 2.3266, 80_000L, "귀국 전 클래식 프렌치 런치")
                ),
                initialExpenses = listOf(
                    GeneratedExpenseDraft("인천-파리 항공권 (예상)", "항공", 1_100_000L, 1, "[샘플 AI] 와인 테마 예산"),
                    GeneratedExpenseDraft("생제르맹 호텔 3박 (예상)", "숙박", 660_000L, 1, "[샘플 AI] 와인 테마 예산")
                ),
                summaryMessage = "[샘플 AI 응답 · Firebase 필요] 파리 와인 테마 4일 일정이 완성되었습니다."
            )
            "wine_florence" -> AiCompleteTripDraft(
                title = "피렌체 & 토스카나 키안티 와이너리 3일",
                destinationCity = "피렌체",
                country = "이탈리아",
                latitude = 43.7696,
                longitude = 11.2558,
                startDate = "2027-11-22",
                endDate = "2027-11-24",
                totalDays = 3,
                totalBudgetKrw = 2_100_000L,
                bannerKey = "paris",
                notes = "[샘플 AI] 와인 테마 추천 코스",
                flightCallsign = "ITY759",
                flightRouteLabel = "ICN → FCO",
                stops = listOf(
                    GeneratedStopDraft(1, "13:00", "피렌체 중앙시장 트러플 & 키안티", "메르카토 첸트랄레", "식당", 43.7764, 11.2537, 55_000L, "토스카나 와인 글라스 페어링"),
                    GeneratedStopDraft(2, "10:30", "키안티 클라시코 언덕 와이너리", "그레베 인 키안티", "액티비티", 43.5861, 11.3164, 95_000L, "오크통 숙성 창고 투어 & 시음"),
                    GeneratedStopDraft(2, "18:00", "미켈란젤로 언덕 선셋 와인", "미켈란젤로 광장", "관광지", 43.7629, 11.2651, 30_000L, "두오모 노을과 프로세코 한 잔"),
                    GeneratedStopDraft(3, "12:30", "아르노강 트라토리아 티본스테이크", "베키오 다리 인근", "식당", 43.7680, 11.2531, 85_000L, "브루넬로 디 몬탈치노 페어링")
                ),
                initialExpenses = listOf(
                    GeneratedExpenseDraft("유럽 왕복 항공권 (예상)", "항공", 980_000L, 1, "[샘플 AI] 와인 테마 예산"),
                    GeneratedExpenseDraft("피렌체 숙소 2박 (예상)", "숙박", 420_000L, 1, "[샘플 AI] 와인 테마 예산")
                ),
                summaryMessage = "[샘플 AI 응답 · Firebase 필요] 피렌체 토스카나 와인 3일 일정이 완성되었습니다."
            )
            "sake_kyoto" -> AiCompleteTripDraft(
                title = "교토 후시미 양조장 & 사케 로드 3일",
                destinationCity = "교토",
                country = "일본",
                latitude = 34.9333,
                longitude = 135.7600,
                startDate = "2027-11-22",
                endDate = "2027-11-24",
                totalDays = 3,
                totalBudgetKrw = 1_300_000L,
                bannerKey = "tokyo",
                notes = "[샘플 AI] 니혼슈 테마 추천 코스",
                flightCallsign = "AAR112",
                flightRouteLabel = "ICN → KIX",
                stops = listOf(
                    GeneratedStopDraft(1, "13:30", "겟케이칸 오쿠라 사케 박물관", "후시미 모모야마", "액티비티", 34.9296, 135.7604, 18_000L, "양조 역사 관람 & 순미음양 시음"),
                    GeneratedStopDraft(1, "16:00", "후시미 유메햐쿠슈 18종 사케 시음", "후시미 유메햐쿠슈", "카페·바", 34.9317, 135.7611, 32_000L, "교토 후시미 명수(名水) 사케 비교 시음"),
                    GeneratedStopDraft(2, "18:30", "기온 폰토초 사케 바 & 오반자이", "폰토초 골목", "식당", 35.0046, 135.7711, 68_000L, "교토식 제철 안주와 다이긴죠 페어링"),
                    GeneratedStopDraft(3, "11:00", "니시키 시장 먹거리 & 주류샵", "니시키 시장", "쇼핑", 35.0050, 135.7649, 45_000L, "기념용 교토 지자케 구매")
                ),
                initialExpenses = listOf(
                    GeneratedExpenseDraft("인천-간사이 항공권 (예상)", "항공", 330_000L, 1, "[샘플 AI] 니혼슈 테마 예산"),
                    GeneratedExpenseDraft("교토 가라스마 호텔 2박 (예상)", "숙박", 340_000L, 1, "[샘플 AI] 니혼슈 테마 예산")
                ),
                summaryMessage = "[샘플 AI 응답 · Firebase 필요] 교토 후시미 니혼슈 3일 일정이 완성되었습니다."
            )
            "sake_tokyo" -> AiCompleteTripDraft(
                title = "도쿄 야에스·긴자 사케 타치노미 3일",
                destinationCity = "도쿄",
                country = "일본",
                latitude = 35.6812,
                longitude = 139.7671,
                startDate = "2027-11-22",
                endDate = "2027-11-24",
                totalDays = 3,
                totalBudgetKrw = 1_400_000L,
                bannerKey = "tokyo",
                notes = "[샘플 AI] 니혼슈 테마 추천 코스",
                flightCallsign = "KAL703",
                flightRouteLabel = "ICN → NRT",
                stops = listOf(
                    GeneratedStopDraft(1, "15:00", "도쿄역 사케 스탠드 & 지역 안테나샵", "도쿄역 야에스", "카페·바", 35.6812, 139.7671, 36_000L, "니가타·아키타 명주 한 잔 시음"),
                    GeneratedStopDraft(2, "10:00", "츠키지 시장 사시미 & 아츠캉", "츠키지 장외시장", "식당", 35.6655, 139.7707, 52_000L, "제철 해산물과 따뜻한 사케"),
                    GeneratedStopDraft(2, "18:30", "긴자 니혼슈 페어링 바", "긴자 코리도 거리", "카페·바", 35.6708, 139.7608, 70_000L, "소믈리에 추천 쥰마이 페어링"),
                    GeneratedStopDraft(3, "13:00", "시부야 백화점 주류 코너 쇼핑", "시부야 히카리에", "쇼핑", 35.6590, 139.7035, 65_000L, "면세 사케 보틀 구매")
                ),
                initialExpenses = listOf(
                    GeneratedExpenseDraft("인천-나리타 항공권 (예상)", "항공", 410_000L, 1, "[샘플 AI] 니혼슈 테마 예산"),
                    GeneratedExpenseDraft("긴자 인근 숙소 2박 (예상)", "숙박", 360_000L, 1, "[샘플 AI] 니혼슈 테마 예산")
                ),
                summaryMessage = "[샘플 AI 응답 · Firebase 필요] 도쿄 니혼슈 3일 일정이 완성되었습니다."
            )
            "shochu_kagoshima" -> AiCompleteTripDraft(
                title = "가고시마 사츠마 고구마소츄 & 온천 3일",
                destinationCity = "가고시마",
                country = "일본",
                latitude = 31.5966,
                longitude = 130.5571,
                startDate = "2027-11-22",
                endDate = "2027-11-24",
                totalDays = 3,
                totalBudgetKrw = 1_250_000L,
                bannerKey = "island",
                notes = "[샘플 AI] 소츄 테마 추천 코스",
                flightCallsign = "KAL785",
                flightRouteLabel = "ICN → KOJ",
                stops = listOf(
                    GeneratedStopDraft(1, "14:00", "사츠마 고구마소츄 양조장 견학", "가고시마 양조장", "액티비티", 31.6177, 130.5764, 20_000L, "항아리 숙성 이모쇼추(고구마소주) 시음"),
                    GeneratedStopDraft(1, "18:30", "텐몬칸 흑돼지 샤부 & 오유와리", "텐몬칸 거리", "식당", 31.5916, 130.5546, 58_000L, "따뜻한 물에 타 마시는 정통 소츄"),
                    GeneratedStopDraft(2, "11:00", "이부스키 모래찜질 온천 & 해변", "이부스키 온천", "액티비티", 31.2367, 130.6489, 42_000L, "온천 후 시원한 미즈와리(얼음물 희석) 한 잔"),
                    GeneratedStopDraft(3, "10:30", "센간엔 정원 & 사쿠라지마 전망", "센간엔", "관광지", 31.6184, 130.5784, 24_000L, "화산섬 뷰 감상 후 공항 이동")
                ),
                initialExpenses = listOf(
                    GeneratedExpenseDraft("인천-가고시마 항공권 (예상)", "항공", 360_000L, 1, "[샘플 AI] 소츄 테마 예산"),
                    GeneratedExpenseDraft("텐몬칸 숙소 2박 (예상)", "숙박", 290_000L, 1, "[샘플 AI] 소츄 테마 예산")
                ),
                summaryMessage = "[샘플 AI 응답 · Firebase 필요] 가고시마 고구마 소츄 3일 일정이 완성되었습니다."
            )
            else -> AiCompleteTripDraft(
                title = "후쿠오카 하카타 야타이 & 보리소츄 3일",
                destinationCity = "후쿠오카",
                country = "일본",
                latitude = 33.5902,
                longitude = 130.4017,
                startDate = "2027-11-22",
                endDate = "2027-11-24",
                totalDays = 3,
                totalBudgetKrw = 1_050_000L,
                bannerKey = "tokyo",
                notes = "[샘플 AI] 소츄 테마 추천 코스",
                flightCallsign = "KAL787",
                flightRouteLabel = "ICN → FUK",
                stops = listOf(
                    GeneratedStopDraft(1, "18:00", "나카스·텐진 야타이 모츠나베 & 보리소츄", "나카스 야타이 거리", "식당", 33.5919, 130.4063, 48_000L, "오이타·미야자키 명품 무기쇼추(보리소주) 온더락"),
                    GeneratedStopDraft(2, "10:30", "다자이후 텐만구 & 전통 찻집", "다자이후", "관광지", 33.5215, 130.5349, 22_000L, "한적한 산책과 우메가에모치"),
                    GeneratedStopDraft(2, "19:30", "하카타 야키토리 & 소츄 하이볼", "하카타역 치쿠시구치", "카페·바", 33.5897, 130.4207, 45_000L, "고소한 숯불 꼬치와 레몬 소츄 하이볼"),
                    GeneratedStopDraft(3, "11:30", "텐진 지하상가 & 주류 샵 쇼핑", "텐진 리쿼샵", "쇼핑", 33.5914, 130.3989, 55_000L, "면세 소츄 바틀 구매")
                ),
                initialExpenses = listOf(
                    GeneratedExpenseDraft("인천-후쿠오카 항공권 (예상)", "항공", 290_000L, 1, "[샘플 AI] 소츄 테마 예산"),
                    GeneratedExpenseDraft("하카타 숙소 2박 (예상)", "숙박", 280_000L, 1, "[샘플 AI] 소츄 테마 예산")
                ),
                summaryMessage = "[샘플 AI 응답 · Firebase 필요] 후쿠오카 소츄 테마 3일 일정이 완성되었습니다."
            )
        }.let { draft ->
            draft.copy(destinationOverview = overviewHelper.buildDestinationOverview(draft.destinationCity))
        }
    }

    override suspend fun askTravelAgent(
        prompt: String,
        context: TripContextSnapshot
    ): AiChatReply {
        delay(300)
        val remaining = (context.totalBudgetKrw - context.spentKrw).coerceAtLeast(0L)
        val weatherNote = context.currentWeatherSummary ?: "실시간 날씨를 확인 중입니다"

        val body = when {
            prompt.contains("날씨") || prompt.contains("비") -> {
                "[샘플 AI 응답 · Firebase 필요]\n" +
                    "현재 ${context.destinationCity} 날씨: $weatherNote\n" +
                    "• 비나 강풍 시 야외 전망대 대신 미술관·실내 마켓·백화점 푸드홀 중심으로 동선을 바꾸세요."
            }
            prompt.contains("예산") || prompt.contains("돈") || prompt.contains("싸게") || prompt.contains("절약") -> {
                "[샘플 AI 응답 · Firebase 필요]\n" +
                    "남은 예산: %,d원 (총 %,d원 중 %,d원 사용)\n".format(remaining, context.totalBudgetKrw, context.spentKrw) +
                    "• 하루 가용 예산 약 %,d원 이내로 식비·쇼핑을 배분하면 여유 있게 즐길 수 있습니다.".format(
                        remaining / context.totalDays.coerceAtLeast(1)
                    )
            }
            prompt.contains("항공") || prompt.contains("공항") -> {
                "[샘플 AI 응답 · Firebase 필요]\n" +
                    "• '날씨·항공' 탭에서 관심 항공편의 실시간 고도·속도·공역 위치를 바로 확인할 수 있습니다."
            }
            else -> {
                "[샘플 AI 응답 · Firebase 필요]\n" +
                    "'${context.destinationCity}' ${context.totalDays}일 일정(${context.itineraryCount}개)이 준비되어 있습니다.\n" +
                    "• '일정·지도' 탭에서 동선 폴리라인을 한눈에 확인해 보세요.\n" +
                    "• 실제 Gemini 대화형 맞춤 계획은 Firebase 활성화 후 제공됩니다."
            }
        }

        return AiChatReply(
            message = body,
            suggestedFollowUps = listOf("비 올 때 실내 대안", "예산 절약 팁", "항공편 체크"),
            isSampleMode = true
        )
    }

    override suspend fun optimizeBudget(context: TripContextSnapshot): AiBudgetAdvice {
        delay(220)
        val ratio = if (context.totalBudgetKrw > 0) {
            (context.spentKrw.toDouble() / context.totalBudgetKrw.toDouble() * 100).toInt()
        } else 0
        val remaining = (context.totalBudgetKrw - context.spentKrw).coerceAtLeast(0L)
        return AiBudgetAdvice(
            headline = "[샘플 AI 진단] 예산 ${ratio}% 사용 · 잔여 %,d원".format(remaining),
            tips = listOf(
                "1일 권장 잔여 한도: %,d원".format(remaining / context.totalDays.coerceAtLeast(1)),
                "하단 '빠른 지출' 버튼으로 현지 소액 결제를 원탭 기록하세요.",
                "Firebase AI Logic 연결 시 실제 영수증/내역 기반 맞춤 절감 전략이 제공됩니다."
            ),
            isSampleMode = true
        )
    }

    override suspend fun discoverGoogleSnsHotspots(
        cityName: String,
        countryLabel: String,
        latitude: Double,
        longitude: Double
    ): List<DiscoveredPlace> = emptyList()

    override suspend fun discoverGoogleSnsHotspotsWithOverview(
        cityName: String,
        countryLabel: String,
        latitude: Double,
        longitude: Double
    ): HotspotDiscoveryResult = HotspotDiscoveryResult(
        overview = overviewHelper.buildDestinationOverview(cityName),
        places = emptyList()
    )

    override suspend fun checkLiveFlightsAndTransit(
        cityName: String,
        countryLabel: String,
        flights: List<com.travelpilot.app.data.local.WatchedFlightEntity>
    ): com.travelpilot.app.data.model.LiveFlightTransitIntel {
        val statuses = flights.map { wf ->
            com.travelpilot.app.data.model.TrackedFlightStatus(
                callsign = wf.callsign,
                routeLabel = wf.routeLabel,
                status = com.travelpilot.app.data.model.FlightScheduleStatus.TRACKING,
                statusNote = "OpenSky 레이더 연동 대기 중",
                sourceLabel = "OpenSky"
            )
        }
        return com.travelpilot.app.data.model.LiveFlightTransitIntel(
            flightStatuses = statuses,
            transitServiceStatus = "정상 운행 안내",
            transitServiceNote = "$cityName ($countryLabel) 주요 공항철도·지하철 노선 기준"
        )
    }

    override suspend fun proposeDisruptionAlternatives(
        tripTitle: String,
        cityName: String,
        countryLabel: String,
        remainingBudgetKrw: Long,
        disruption: com.travelpilot.app.data.model.DetectedDisruption,
        affectedStops: List<com.travelpilot.app.data.local.ItineraryItemEntity>,
        nearbyTransit: List<com.travelpilot.app.data.model.LocalTransitStation>
    ): com.travelpilot.app.data.model.AiDisruptionProposal {
        delay(220)
        val firstStation = nearbyTransit.firstOrNull()?.name ?: "$cityName 중앙역"
        val isFlight = disruption.type == com.travelpilot.app.data.model.DisruptionType.FLIGHT_DELAY_OR_CANCEL ||
            disruption.type == com.travelpilot.app.data.model.DisruptionType.COMBINED

        val transports = if (isFlight) {
            listOf(
                com.travelpilot.app.data.model.AlternativeTransportOption(
                    mode = "심야 공항 리무진 / 특급",
                    routeTitle = "$firstStation 직결 공항 리무진 또는 막차 철도 환승",
                    durationText = "약 55분",
                    estimatedCostKrw = 32_000L,
                    reason = "항공 지연 시 철도 막차 종료 대비 유연한 배차 간격 확보"
                ),
                com.travelpilot.app.data.model.AlternativeTransportOption(
                    mode = "인근 공항 호텔·조조 이동",
                    routeTitle = "공항 인접 숙소 체크인 후 익일 오전 첫차 시내 진입",
                    durationText = "익일 06:30 출발",
                    estimatedCostKrw = 95_000L,
                    reason = "장시간 지연·결항 시 체력 소모 최소화 및 항공사 대체편 대기"
                )
            )
        } else {
            listOf(
                com.travelpilot.app.data.model.AlternativeTransportOption(
                    mode = "지하철 위주 실내 환승",
                    routeTitle = "$firstStation 출발 도심 지하철 직결 동선",
                    durationText = "약 20분",
                    estimatedCostKrw = 4_500L,
                    reason = "강우·강풍 영향이 없는 지하 통로 연계 이동"
                ),
                com.travelpilot.app.data.model.AlternativeTransportOption(
                    mode = "도어투도어 택시/콜밴",
                    routeTitle = "백화점·미술관 입구 직결 짧은 구간 탑승",
                    durationText = "약 15분",
                    estimatedCostKrw = 18_000L,
                    reason = "악천후 도보 노출 시간 최소화 (잔여 예산 내 가능)"
                )
            )
        }

        val replacements = affectedStops.take(2).mapIndexed { index, orig ->
            if (isFlight) {
                com.travelpilot.app.data.model.ReplacementStopSuggestion(
                    targetOriginalStopId = orig.id,
                    dayNumber = orig.dayNumber,
                    timeSlot = if (index == 0) "19:30" else "21:00",
                    title = if (index == 0) "리무진 시내 직행 & 레이트 체크인" else "호텔 인근 실내 24시 다이닝",
                    placeName = if (index == 0) "$firstStation 환승 허브" else "$cityName 실내 라운지·다이닝",
                    category = if (index == 0) "교통" else "식당",
                    latitude = orig.latitude,
                    longitude = orig.longitude,
                    estimatedCostKrw = 30_000L,
                    reason = "항공 지연에 맞춰 도착 동선·체크인 시간 순연 조정"
                )
            } else {
                com.travelpilot.app.data.model.ReplacementStopSuggestion(
                    targetOriginalStopId = orig.id,
                    dayNumber = orig.dayNumber,
                    timeSlot = orig.timeSlot,
                    title = if (index == 0) "$cityName 대표 국립박물관·실내 갤러리" else "$cityName 복합 쇼핑몰 & 푸드홀",
                    placeName = if (index == 0) "$cityName 실내 미술관" else "$cityName 센트럴 아케이드",
                    category = if (index == 0) "액티비티" else "쇼핑",
                    latitude = orig.latitude,
                    longitude = orig.longitude,
                    estimatedCostKrw = 25_000L,
                    reason = "우천·강풍 대비 100% 실내 대체 관람지"
                )
            }
        }

        return com.travelpilot.app.data.model.AiDisruptionProposal(
            headline = "[샘플 AI 대안] ${disruption.title}",
            situationSummary = "${disruption.description} — 영향 받는 일정 ${replacements.size}건을 실내·대체 이동 루트로 재구성했습니다.",
            alternativeTransports = transports,
            replacementStops = replacements,
            isApplied = false,
            isSampleMode = true
        )
    }

    override suspend fun generatePixelWalkGuideLine(
        room: com.travelpilot.app.data.model.PixelWalkRoom,
        tappedObject: com.travelpilot.app.data.model.PixelInteractiveObject?,
        tripCity: String,
        tripTitle: String,
        existingStopTitles: List<String>,
        weatherSummary: String?,
        isRaining: Boolean
    ): com.travelpilot.app.data.model.PixelWalkGuideReply {
        delay(220)
        val resolved = com.travelpilot.app.data.model.PixelWalkCatalog.resolveSpotForCity(room, tappedObject, tripCity)
        val rainNote = if (isRaining) " 처마 끝 8비트 빗방울 소리와 어우러져 운치가 배가되네요." else ""
        val itineraryHint = existingStopTitles.firstOrNull()?.let { " ('$it' 동선과 이어서 들르기 딱 좋아요!)" } ?: ""
        val baseMsg = tappedObject?.let {
            "${it.actionSfx}\n${it.fallbackTip}$rainNote$itineraryHint"
        } ?: "${room.fullTitle}에 오신 걸 환영해요!$rainNote ${resolved.placeName} 산책을 일정에 담아볼까요?$itineraryHint"

        return com.travelpilot.app.data.model.PixelWalkGuideReply(
            speakerName = room.defaultSpeaker,
            message = "[샘플 AI] $baseMsg",
            spotTitle = resolved.title,
            placeName = resolved.placeName,
            category = resolved.category,
            latitude = resolved.latitude,
            longitude = resolved.longitude,
            estimatedCostKrw = resolved.estimatedCostKrw,
            notes = "가상 일본 산책 추천 (${room.fullTitle})",
            isSampleMode = true
        )
    }

    override suspend fun askEtiquetteDeepQuestion(
        room: com.travelpilot.app.data.model.PixelWalkRoom,
        scenarioTitle: String,
        userQuestion: String,
        tripCity: String
    ): com.travelpilot.app.data.model.EtiquetteAiFollowUpReply {
        delay(200)
        val resolved = com.travelpilot.app.data.model.PixelWalkCatalog.resolveSpotForCity(room, null, tripCity)
        return com.travelpilot.app.data.model.EtiquetteAiFollowUpReply(
            question = userQuestion,
            answer = "[샘플 AI 가이드 · ${room.defaultSpeaker}] '${scenarioTitle}' 상황에서 궁금해하신 점은 정중한 양해 표현으로 먼저 확인하는 것이 가장 안전해요. ${room.tabLabel}에서는 직원의 안내에 따라 지정 구역을 지키면 실례를 피할 수 있습니다.",
            recommendedSpotName = resolved.placeName,
            recommendedSpotCategory = resolved.category,
            recommendedLat = resolved.latitude,
            recommendedLon = resolved.longitude,
            recommendedCostKrw = resolved.estimatedCostKrw,
            usefulPhraseJp = "すみません、こちらで大丈夫ですか？",
            usefulPhraseKo = "스미마센, 코치라데 다이조부데스카? (실례지만 이렇게 해도 괜찮을까요?)",
            isSampleMode = true
        )
    }
}
