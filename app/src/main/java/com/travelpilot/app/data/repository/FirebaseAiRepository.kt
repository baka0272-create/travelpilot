package com.travelpilot.app.data.repository

import android.util.Log
import com.travelpilot.app.ui.components.normalizeItineraryCategory
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.RequestOptions
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.appcheck.FirebaseAppCheck
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import kotlin.coroutines.resume

class FirebaseAiRepository(
    private val openPlacesRepository: OpenPlacesRepository
) : AiRepository {

    override val isSampleMode: Boolean = false

    private val contingencyAgent by lazy {
        FirebaseContingencyAgent(
            openPlacesRepository = openPlacesRepository,
            ensureAppCheckReady = ::ensureAppCheckReady
        )
    }

    private val pixelWalkAgent by lazy {
        FirebasePixelWalkAgent(
            openPlacesRepository = openPlacesRepository,
            ensureAppCheckReady = ::ensureAppCheckReady
        )
    }

    override suspend fun checkLiveFlightsAndTransit(
        cityName: String,
        countryLabel: String,
        flights: List<com.travelpilot.app.data.local.WatchedFlightEntity>
    ): com.travelpilot.app.data.model.LiveFlightTransitIntel =
        contingencyAgent.checkLiveFlightsAndTransit(cityName, countryLabel, flights)

    override suspend fun proposeDisruptionAlternatives(
        tripTitle: String,
        cityName: String,
        countryLabel: String,
        remainingBudgetKrw: Long,
        disruption: com.travelpilot.app.data.model.DetectedDisruption,
        affectedStops: List<com.travelpilot.app.data.local.ItineraryItemEntity>,
        nearbyTransit: List<com.travelpilot.app.data.model.LocalTransitStation>
    ): com.travelpilot.app.data.model.AiDisruptionProposal =
        contingencyAgent.proposeDisruptionAlternatives(
            tripTitle = tripTitle,
            cityName = cityName,
            countryLabel = countryLabel,
            remainingBudgetKrw = remainingBudgetKrw,
            disruption = disruption,
            affectedStops = affectedStops,
            nearbyTransit = nearbyTransit
        )

    override suspend fun generatePixelWalkGuideLine(
        room: com.travelpilot.app.data.model.PixelWalkRoom,
        tappedObject: com.travelpilot.app.data.model.PixelInteractiveObject?,
        tripCity: String,
        tripTitle: String,
        existingStopTitles: List<String>,
        weatherSummary: String?,
        isRaining: Boolean
    ): com.travelpilot.app.data.model.PixelWalkGuideReply =
        pixelWalkAgent.generateGuideLine(
            room = room,
            tappedObject = tappedObject,
            tripCity = tripCity,
            tripTitle = tripTitle,
            existingStopTitles = existingStopTitles,
            weatherSummary = weatherSummary,
            isRaining = isRaining
        )

    override suspend fun askEtiquetteDeepQuestion(
        room: com.travelpilot.app.data.model.PixelWalkRoom,
        scenarioTitle: String,
        userQuestion: String,
        tripCity: String
    ): com.travelpilot.app.data.model.EtiquetteAiFollowUpReply =
        pixelWalkAgent.askEtiquetteDeepQuestion(
            room = room,
            scenarioTitle = scenarioTitle,
            userQuestion = userQuestion,
            tripCity = tripCity
        )

    private val tripDraftSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "title" to Schema.string(description = "Short Korean trip title"),
                "destinationCity" to Schema.string(description = "Destination city name in Korean"),
                "country" to Schema.string(description = "Country name in Korean"),
                "latitude" to Schema.double(description = "City center latitude"),
                "longitude" to Schema.double(description = "City center longitude"),
                "totalDays" to Schema.integer(description = "Number of days (1 to 5)"),
                "totalBudgetKrw" to Schema.integer(description = "Total estimated budget in KRW"),
                "bannerKey" to Schema.string(description = "One of: tokyo, paris, island"),
                "notes" to Schema.string(description = "Concise one-line trip summary in Korean"),
                "flightCallsign" to Schema.string(description = "Representative airline callsign such as KAL703"),
                "flightRouteLabel" to Schema.string(description = "Route label such as ICN -> NRT"),
                "summaryMessage" to Schema.string(description = "Friendly Korean confirmation summary"),
                "stops" to Schema.array(
                    description = "6 to 9 concise itinerary stops across days",
                    items = Schema.obj(
                        properties = mapOf(
                            "dayNumber" to Schema.integer(description = "Day index starting at 1"),
                            "timeSlot" to Schema.string(description = "24-hour HH:mm time slot"),
                            "title" to Schema.string(description = "Short Korean activity title"),
                            "placeName" to Schema.string(description = "Real venue or landmark name"),
                            "category" to Schema.string(description = "One of: 숙소, 관광지, 식당, 카페·바, 액티비티, 쇼핑, 교통, 항공"),
                            "latitude" to Schema.double(description = "Place latitude"),
                            "longitude" to Schema.double(description = "Place longitude"),
                            "estimatedCostKrw" to Schema.integer(description = "Estimated spend in KRW"),
                            "notes" to Schema.string(description = "One short practical Korean tip (under 20 chars)")
                        )
                    )
                ),
                "initialExpenses" to Schema.array(
                    description = "2 to 3 major upfront budget items",
                    items = Schema.obj(
                        properties = mapOf(
                            "title" to Schema.string(description = "Expense title in Korean"),
                            "category" to Schema.string(description = "One of: 항공, 숙박, 식비, 관광, 교통, 쇼핑, 기타"),
                            "amountKrw" to Schema.integer(description = "Amount in KRW"),
                            "dayNumber" to Schema.integer(description = "Day index starting at 1"),
                            "note" to Schema.string(description = "Short note")
                        )
                    )
                ),
                "destinationOverview" to Schema.obj(
                    description = "Concise Korean summary of destination attractions, local food, and cultural traits",
                    properties = mapOf(
                        "keyLandmarks" to Schema.string(description = "Top 3-4 iconic landmarks/attractions"),
                        "signatureFoods" to Schema.string(description = "Top 3-4 signature local dishes or drinks"),
                        "culturalFeatures" to Schema.string(description = "One concise sentence on local culture and atmosphere")
                    )
                )
            ),
            optionalProperties = listOf("destinationOverview")
        )
    }

    private val budgetAdviceSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "headline" to Schema.string(description = "Concise Korean budget diagnosis headline"),
                "tips" to Schema.array(
                    items = Schema.string(),
                    description = "3 actionable Korean budget saving tips"
                )
            )
        )
    }

    private val aiRequestOptions by lazy {
        RequestOptions(timeoutInMillis = 30_000L)
    }

    private val tripModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_PRIMARY,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = tripDraftSchema
                maxOutputTokens = 2048
            },
            requestOptions = aiRequestOptions
        )
    }

    private val tripFastFallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_FAST,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = tripDraftSchema
                maxOutputTokens = 2048
            },
            requestOptions = aiRequestOptions
        )
    }

    private val budgetModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_PRIMARY,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = budgetAdviceSchema
                maxOutputTokens = 800
            },
            requestOptions = aiRequestOptions
        )
    }

    private val budgetFastFallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_FAST,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = budgetAdviceSchema
                maxOutputTokens = 800
            },
            requestOptions = aiRequestOptions
        )
    }

    private val chatModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_PRIMARY,
            generationConfig = generationConfig {
                maxOutputTokens = 700
            },
            requestOptions = aiRequestOptions
        )
    }

    private val chatGroundedModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_PRIMARY,
            tools = listOf(Tool.googleSearch()),
            generationConfig = generationConfig {
                maxOutputTokens = 700
            },
            requestOptions = aiRequestOptions
        )
    }

    private val chatFastFallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_FAST,
            generationConfig = generationConfig {
                maxOutputTokens = 700
            },
            requestOptions = aiRequestOptions
        )
    }

    private val hotspotGroundedModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_PRIMARY,
            tools = listOf(Tool.googleSearch()),
            generationConfig = generationConfig {
                maxOutputTokens = 1600
            },
            requestOptions = aiRequestOptions
        )
    }

    private val hotspotSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "overview" to Schema.obj(
                    description = "Concise Korean summary of the destination's landmarks, food, and culture",
                    properties = mapOf(
                        "keyLandmarks" to Schema.string(description = "Top 3-4 representative landmarks"),
                        "signatureFoods" to Schema.string(description = "Top 3-4 signature local foods"),
                        "culturalFeatures" to Schema.string(description = "Key cultural vibe and local traits")
                    )
                ),
                "spots" to Schema.array(
                    description = "8 famous verified Google Maps & SNS hotspots",
                    items = Schema.obj(
                        properties = mapOf(
                            "name" to Schema.string(description = "Exact official Korean & local venue name"),
                            "category" to Schema.string(description = "One of: 관광지, 식당, 카페·바, 액티비티, 숙소, 쇼핑"),
                            "districtLabel" to Schema.string(description = "Neighborhood or district name"),
                            "summary" to Schema.string(description = "Concise Google Maps rating / SNS buzz reason"),
                            "latitude" to Schema.double(description = "Place latitude"),
                            "longitude" to Schema.double(description = "Place longitude"),
                            "estimatedCostKrw" to Schema.integer(description = "Estimated spend in KRW")
                        )
                    )
                )
            ),
            optionalProperties = listOf("overview")
        )
    }

    private val hotspotFallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_FAST,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = hotspotSchema
                maxOutputTokens = 1600
            },
            requestOptions = aiRequestOptions
        )
    }

    private suspend fun ensureAppCheckReady() {
        val startMs = System.currentTimeMillis()
        val tokenResult = withTimeoutOrNull(8_000L) {
            suspendCancellableCoroutine<Result<String>> { cont ->
                FirebaseAppCheck.getInstance().getAppCheckToken(false)
                    .addOnSuccessListener { token ->
                        if (cont.isActive) cont.resume(Result.success(token.token))
                    }
                    .addOnFailureListener { ex ->
                        if (cont.isActive) cont.resume(Result.failure(ex))
                    }
            }
        }
        val elapsed = System.currentTimeMillis() - startMs
        when {
            tokenResult == null -> {
                Log.e(TAG, "App Check token request timed out after ${elapsed}ms")
                throw IllegalStateException(
                    "Firebase App Check 토큰 응답이 시간 초과되었습니다(${elapsed}ms). 네트워크 연결 및 앱 실행 환경을 확인해 주세요."
                )
            }
            tokenResult.isFailure -> {
                val err = tokenResult.exceptionOrNull()
                Log.w(TAG, "App Check preflight failed in ${elapsed}ms: ${err?.message}")
            }
            else -> {
                Log.d(TAG, "App Check token ready in ${elapsed}ms")
            }
        }
    }

    override suspend fun generateOneTapTrip(
        naturalPrompt: String,
        preferredStyle: String?
    ): AiCompleteTripDraft {
        val cityHint = extractCityHint(naturalPrompt)
        val cached = openPlacesRepository.getCachedPlacesForCity(cityHint)
        val resolved = withTimeoutOrNull(2_500L) {
            openPlacesRepository.resolveCityCoordinates(cityHint)
        }
        val groundingPlaces = if (cached.isNotEmpty()) {
            cached
        } else if (resolved != null) {
            withTimeoutOrNull(3_000L) {
                openPlacesRepository.fetchOpenPlacesNear(
                    cityName = resolved.city,
                    latitude = resolved.latitude,
                    longitude = resolved.longitude
                ).getOrNull()
            }.orEmpty()
        } else {
            emptyList()
        }

        val highProminencePlaces = groundingPlaces
            .filter { it.prominenceScore >= 80 || it.sourceLabel == "명소 검증" || it.sourceLabel == "Wikipedia" || it.isSearchGrounded }
            .take(6)

        val groundingText = if (highProminencePlaces.isNotEmpty()) {
            highProminencePlaces.joinToString("\n") { p ->
                "- [${p.category}] ${p.name} (${p.districtLabel.ifBlank { cityHint }}, ${p.latitude}, ${p.longitude})"
            }
        } else {
            "별도 참고 없음 — 해당 도시의 대표 랜드마크와 검증된 맛집으로만 구성"
        }

        val prompt = buildString {
            appendLine("한국인 여행 플래너로서 Google 지도 평점 4.2 이상 및 인스타그램·X에서 실제 인기 있는 검증된 장소들로만 간결한 JSON 여행 일정을 생성하세요.")
            appendLine("요청: \"$naturalPrompt\"")
            if (!preferredStyle.isNullOrBlank()) {
                appendLine("스타일: $preferredStyle")
            }
            if (resolved != null) {
                appendLine("목적지: ${resolved.city} (${resolved.country}), lat=${resolved.latitude}, lon=${resolved.longitude}")
            }
            appendLine("검증된 대표 명소 참고:")
            appendLine(groundingText)
            appendLine("규칙:")
            appendLine("1. 하루 2~3개 일정, 전체 6~9곳 이내로 핵심만 구성하세요.")
            appendLine("2. placeName은 Google 지도·Instagram 검색 시 바로 조회되는 정확한 공식 상호명(필요시 지점명·영문/현지명 병기, 예: '시부야 스카이 (SHIBUYA SKY)')을 쓰세요. 임의 가상 장소명 금지.")
            appendLine("3. category는 [숙소, 관광지, 식당, 카페·바, 액티비티, 쇼핑, 교통, 항공] 중 하나만 사용하세요.")
            appendLine("4. notes는 지역/동네와 추천 포인트를 25자 이내로 작성하고, initialExpenses는 2~3개만 넣으세요.")
            appendLine("5. bannerKey는 유럽은 paris, 휴양/섬/동남아는 island, 일본/도심/한국은 tokyo 중 선택하세요.")
            appendLine("6. destinationOverview에 여행지의 대표 명소(keyLandmarks), 대표 음식(signatureFoods), 문화적 특징(culturalFeatures)을 각각 간결히 요약하세요.")
        }

        return generateStructuredTrip(prompt)
    }

    override suspend fun generateThemedTrip(
        themeCategory: String,
        courseId: String
    ): AiCompleteTripDraft {
        val (courseDescription, cityHint, lat, lon) = themeCourseSpec(themeCategory, courseId)
        val cached = openPlacesRepository.getCachedPlacesForCity(cityHint)
        val groundingPlaces = if (cached.isNotEmpty()) {
            cached
        } else {
            withTimeoutOrNull(3_000L) {
                openPlacesRepository.fetchOpenPlacesNear(
                    cityName = cityHint,
                    latitude = lat,
                    longitude = lon
                ).getOrNull()
            }.orEmpty()
        }

        val groundingText = if (groundingPlaces.isNotEmpty()) {
            groundingPlaces.take(8).joinToString("\n") { p ->
                "- [${p.category}] ${p.name} (${p.latitude}, ${p.longitude})"
            }
        } else {
            "해당 주류 테마 대표 양조장·바·로컬 맛집 활용"
        }

        val prompt = buildString {
            appendLine("주류·미식 테마 여행 큐레이터로서 간결한 JSON 일정을 생성하세요.")
            appendLine("테마: $themeCategory / 코스: $courseDescription")
            appendLine("중심 좌표: $cityHint (lat=$lat, lon=$lon)")
            appendLine("오픈 데이터 후보:")
            appendLine(groundingText)
            appendLine("규칙: 전체 6~9개 일정(양조장·카페·바·식당·숙소·관광지 균형), notes 20자 이내, initialExpenses 2~3개, destinationOverview에 해당 도시의 주요 명소·음식·문화적 특징 요약 포함.")
        }

        return generateStructuredTrip(prompt)
    }

    private suspend fun generateStructuredTrip(prompt: String): AiCompleteTripDraft = withContext(Dispatchers.IO) {
        ensureAppCheckReady()

        val jsonText = try {
            runCatching {
                val startMs = System.currentTimeMillis()
                withTimeout(25_000L) {
                    val text = tripModel.generateContent(prompt).text?.trim().orEmpty()
                    Log.d(TAG, "$MODEL_PRIMARY responded in ${System.currentTimeMillis() - startMs}ms")
                    text
                }
            }.getOrElse { primaryErr ->
                if (primaryErr is CancellationException && primaryErr !is TimeoutCancellationException) {
                    throw primaryErr
                }
                if (AiErrorClassifier.isQuotaOrBillingDepleted(primaryErr)) {
                    throw primaryErr
                }
                Log.w(TAG, "$MODEL_PRIMARY failed/timed out (${primaryErr.message}); falling back to $MODEL_FAST")
                val fallbackStart = System.currentTimeMillis()
                withTimeout(30_000L) {
                    val builder = StringBuilder()
                    tripFastFallbackModel.generateContentStream(prompt).collect { chunk ->
                        chunk.text?.let { builder.append(it) }
                    }
                    Log.d(TAG, "$MODEL_FAST responded in ${System.currentTimeMillis() - fallbackStart}ms")
                    builder.toString().trim()
                }
            }
        } catch (e: TimeoutCancellationException) {
            Log.w(TAG, "Gemini trip generation timed out across primary and fallback models: ${e.message}")
            throw IllegalStateException("AI 일정 생성 요청이 시간 초과되었습니다. 네트워크 연결을 확인 후 다시 시도해 주세요.", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (AiErrorClassifier.isQuotaOrBillingDepleted(e)) {
                Log.w(TAG, "Firebase AI trip generation blocked by depleted credits/quota: ${e.message}")
            } else {
                Log.e(TAG, "Firebase AI trip generation failed", e)
            }
            throw IllegalStateException(AiErrorClassifier.toUserFriendlyMessage(e, "일정 생성"), e)
        }

        if (jsonText.isBlank()) {
            throw IllegalStateException("Gemini가 빈 응답을 반환했습니다.")
        }
        parseTripDraftJson(jsonText)
    }

    override suspend fun askTravelAgent(
        prompt: String,
        context: TripContextSnapshot
    ): AiChatReply = withContext(Dispatchers.IO) {
        ensureAppCheckReady()
        val weatherInfo = context.currentWeatherSummary ?: "정보 없음"
        val remaining = (context.totalBudgetKrw - context.spentKrw).coerceAtLeast(0L)
        val fullPrompt = """
            당신은 트래블파일럿 AI 여행 컨시어지입니다. 한국어로 간결하고 실용적으로 답변하세요(4줄 이내 불릿 포함).
            [현재 여행]
            - 제목: ${context.tripTitle}
            - 목적지: ${context.destinationCity} (${context.totalDays}일, 일정 ${context.itineraryCount}곳)
            - 예산: 총 %,d원 / 지출 %,d원 / 잔여 %,d원
            - 현지 날씨: $weatherInfo
            [사용자 질문]
            $prompt
        """.trimIndent().format(context.totalBudgetKrw, context.spentKrw, remaining)

        try {
            var sources = emptyList<GroundingSource>()
            val text = runCatching {
                withTimeout(22_000L) {
                    val response = chatGroundedModel.generateContent(fullPrompt)
                    sources = extractGroundingSources(response.candidates.firstOrNull()?.groundingMetadata)
                    response.text?.trim().orEmpty()
                }
            }.getOrElse { groundedErr ->
                if (groundedErr is CancellationException && groundedErr !is TimeoutCancellationException) {
                    throw groundedErr
                }
                if (AiErrorClassifier.isQuotaOrBillingDepleted(groundedErr)) {
                    throw groundedErr
                }
                Log.w(TAG, "Grounded chat failed (${groundedErr.message}); trying standard chatModel")
                runCatching {
                    withTimeout(20_000L) {
                        val replyBuilder = StringBuilder()
                        chatModel.generateContentStream(fullPrompt).collect { chunk ->
                            chunk.text?.let { replyBuilder.append(it) }
                        }
                        replyBuilder.toString().trim()
                    }
                }.getOrElse { primaryErr ->
                    if (primaryErr is CancellationException && primaryErr !is TimeoutCancellationException) {
                        throw primaryErr
                    }
                    if (AiErrorClassifier.isQuotaOrBillingDepleted(primaryErr)) {
                        throw primaryErr
                    }
                    Log.w(TAG, "$MODEL_PRIMARY chat failed (${primaryErr.message}); falling back to $MODEL_FAST")
                    withTimeout(25_000L) {
                        chatFastFallbackModel.generateContent(fullPrompt).text?.trim().orEmpty()
                    }
                }
            }
            if (text.isBlank()) {
                throw IllegalStateException("Gemini가 빈 응답을 반환했습니다.")
            }
            val sourceFooter = if (sources.isNotEmpty()) {
                "\n\n참고 출처: " + sources.take(3).joinToString(" · ") { it.title }
            } else ""
            AiChatReply(
                message = text + sourceFooter,
                suggestedFollowUps = listOf("비 올 때 실내 대안", "예산 절약 팁", "로컬 야경 추천"),
                isSampleMode = false
            )
        } catch (e: TimeoutCancellationException) {
            Log.w(TAG, "Gemini chat timed out: ${e.message}")
            throw IllegalStateException("AI 응답이 시간 초과되었습니다. 잠시 후 다시 시도해 주세요.", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (AiErrorClassifier.isQuotaOrBillingDepleted(e)) {
                Log.w(TAG, "Firebase AI chat blocked by depleted credits/quota: ${e.message}")
            } else {
                Log.e(TAG, "Firebase AI chat failed", e)
            }
            throw IllegalStateException(AiErrorClassifier.toUserFriendlyMessage(e, "AI 대화"), e)
        }
    }

    override suspend fun optimizeBudget(context: TripContextSnapshot): AiBudgetAdvice = withContext(Dispatchers.IO) {
        ensureAppCheckReady()
        val remaining = (context.totalBudgetKrw - context.spentKrw).coerceAtLeast(0L)
        val prompt = """
            여행 예산 분석 전문가로서 아래 데이터를 바탕으로 한국어 예산 진단 헤드라인과 구체적인 절약/배분 팁 3가지를 JSON으로 작성하세요.
            - 여행지: ${context.destinationCity} (${context.totalDays}일, 일정 ${context.itineraryCount}개)
            - 총 예산: ${context.totalBudgetKrw}원
            - 현재 지출: ${context.spentKrw}원
            - 남은 예산: ${remaining}원
        """.trimIndent()

        try {
            val jsonString = runCatching {
                withTimeout(22_000L) {
                    budgetModel.generateContent(prompt).text?.trim().orEmpty()
                }
            }.getOrElse { primaryErr ->
                if (primaryErr is CancellationException && primaryErr !is TimeoutCancellationException) {
                    throw primaryErr
                }
                if (AiErrorClassifier.isQuotaOrBillingDepleted(primaryErr)) {
                    throw primaryErr
                }
                Log.w(TAG, "$MODEL_PRIMARY budget failed/timed out (${primaryErr.message}); falling back to $MODEL_FAST")
                withTimeout(25_000L) {
                    budgetFastFallbackModel.generateContent(prompt).text?.trim().orEmpty()
                }
            }
            if (jsonString.isBlank()) {
                throw IllegalStateException("Gemini 예산 분석 응답이 비어 있습니다.")
            }
            val json = JSONObject(jsonString)
            val headline = json.optString("headline").ifBlank { "예산 분석 완료" }
            val tipsArray = json.optJSONArray("tips")
            val tips = if (tipsArray != null) {
                (0 until tipsArray.length()).mapNotNull { idx ->
                    tipsArray.optString(idx).takeIf { it.isNotBlank() }
                }
            } else {
                emptyList()
            }
            AiBudgetAdvice(
                headline = headline,
                tips = if (tips.isNotEmpty()) tips else listOf("일일 가용 예산을 확인해 균형 있게 지출하세요."),
                isSampleMode = false
            )
        } catch (e: TimeoutCancellationException) {
            Log.w(TAG, "Gemini budget advice timed out: ${e.message}")
            throw IllegalStateException("예산 분석 요청 시간이 초과되었습니다.", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (AiErrorClassifier.isQuotaOrBillingDepleted(e)) {
                Log.w(TAG, "Firebase AI budget advice blocked by depleted credits/quota: ${e.message}")
            } else {
                Log.e(TAG, "Firebase AI budget advice failed", e)
            }
            throw IllegalStateException(AiErrorClassifier.toUserFriendlyMessage(e, "예산 진단"), e)
        }
    }

    override suspend fun discoverGoogleSnsHotspots(
        cityName: String,
        countryLabel: String,
        latitude: Double,
        longitude: Double
    ): List<DiscoveredPlace> =
        discoverGoogleSnsHotspotsWithOverview(cityName, countryLabel, latitude, longitude).places

    override suspend fun discoverGoogleSnsHotspotsWithOverview(
        cityName: String,
        countryLabel: String,
        latitude: Double,
        longitude: Double
    ): HotspotDiscoveryResult = withContext(Dispatchers.IO) {
        ensureAppCheckReady()

        val groundedPrompt = """
            구글 검색을 바탕으로 "$cityName ($countryLabel)"의 핵심 여행 정보(주요 명소, 대표 음식, 문화적 특징)를 요약하고, 구글 지도(Google Maps) 평점이 높고 인스타그램·X(트위터)에서 최근 가장 인기 있는 정확한 실제 여행 스팟 8곳을 추천해 주세요.
            카테고리는 반드시 관광지(2~3곳), 식당(2곳), 카페·바(2곳), 액티비티/쇼핑/숙소(1~2곳)로 균형 있게 구성하세요.
            각 장소의 'name'은 구글 지도에서 바로 검색 가능한 정확한 공식 상호명(필요시 지점명 포함)을 사용하세요.
            반드시 아래 JSON 형식으로만 응답하세요 (설명 문구 없이 JSON만 출력):
            {"overview":{"keyLandmarks":"대표 명소 3~4곳","signatureFoods":"대표 현지 음식 3~4가지","culturalFeatures":"도시 고유의 문화·거리 분위기 요약 (50자 이내)"},"spots":[{"name":"공식 장소명","category":"관광지|식당|카페·바|액티비티|숙소|쇼핑","districtLabel":"지역/동네명","summary":"구글맵 평점 또는 SNS 인기 이유 (35자 이내)","latitude":$latitude,"longitude":$longitude,"estimatedCostKrw":25000}]}
        """.trimIndent()

        var webSources = emptyList<GroundingSource>()
        val rawText = try {
            runCatching {
                val startMs = System.currentTimeMillis()
                withTimeout(24_000L) {
                    val response = hotspotGroundedModel.generateContent(groundedPrompt)
                    webSources = extractGroundingSources(response.candidates.firstOrNull()?.groundingMetadata)
                    Log.d(TAG, "Grounded hotspot search took ${System.currentTimeMillis() - startMs}ms, sources=${webSources.size}")
                    response.text?.trim().orEmpty()
                }
            }.getOrElse { groundedErr ->
                if (groundedErr is CancellationException && groundedErr !is TimeoutCancellationException) {
                    throw groundedErr
                }
                if (AiErrorClassifier.isQuotaOrBillingDepleted(groundedErr)) {
                    throw groundedErr
                }
                Log.w(TAG, "Google Search grounded hotspot call failed (${groundedErr.message}); using fast Gemini fallback")
                withTimeout(22_000L) {
                    hotspotFallbackModel.generateContent(groundedPrompt).text?.trim().orEmpty()
                }
            }
        } catch (e: TimeoutCancellationException) {
            Log.w(TAG, "Hotspot discovery timed out: ${e.message}")
            throw IllegalStateException("Google·SNS 핫플 검색 시간이 초과되었습니다. 다시 시도해 주세요.", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (AiErrorClassifier.isQuotaOrBillingDepleted(e)) {
                Log.w(TAG, "Hotspot discovery blocked by depleted credits/quota: ${e.message}")
            } else {
                Log.e(TAG, "Hotspot discovery failed", e)
            }
            throw IllegalStateException(AiErrorClassifier.toUserFriendlyMessage(e, "Google·SNS 핫플 추천"), e)
        }

        val parsed = parseHotspotsResultJson(
            rawText = rawText,
            cityName = cityName,
            baseLat = latitude,
            baseLon = longitude,
            webSources = webSources
        )
        if (parsed.places.isEmpty()) {
            throw IllegalStateException("정확한 추천 장소 목록을 파싱하지 못했습니다.")
        }

        val verifiedPlaces = coroutineScope {
            parsed.places.map { place ->
                async {
                    val verified = withTimeoutOrNull(2_500L) {
                        openPlacesRepository.verifySpotCoordinates(cityName, place.name)
                    }
                    if (verified != null) {
                        place.copy(latitude = verified.first, longitude = verified.second)
                    } else {
                        place
                    }
                }
            }.awaitAll()
        }

        val finalOverview = parsed.overview?.also { openPlacesRepository.cacheOverview(it) }
            ?: openPlacesRepository.buildDestinationOverview(cityName, verifiedPlaces)

        HotspotDiscoveryResult(
            overview = finalOverview,
            places = verifiedPlaces
        )
    }

    private fun extractGroundingSources(metadata: com.google.firebase.ai.type.GroundingMetadata?): List<GroundingSource> {
        if (metadata == null) return emptyList()
        return metadata.groundingChunks.mapNotNull { chunk ->
            val web = chunk.web ?: return@mapNotNull null
            val uri = web.uri?.trim().orEmpty()
            val title = web.title?.trim().orEmpty().ifBlank { uri }
            if (uri.isBlank()) null else GroundingSource(title = title, url = uri)
        }.distinctBy { it.url }.take(5)
    }

    private fun parseHotspotsResultJson(
        rawText: String,
        cityName: String,
        baseLat: Double,
        baseLon: Double,
        webSources: List<GroundingSource>
    ): HotspotDiscoveryResult {
        val cleaned = rawText
            .replace(Regex("""```json\s*"""), "")
            .replace(Regex("""```\s*"""), "")
            .trim()
        var parsedOverview: DestinationOverview? = null
        val array = runCatching {
            val startObj = cleaned.indexOf('{')
            val startArr = cleaned.indexOf('[')
            when {
                startObj != -1 && (startArr == -1 || startObj < startArr) -> {
                    val endObj = cleaned.lastIndexOf('}')
                    val objStr = if (endObj > startObj) cleaned.substring(startObj, endObj + 1) else cleaned
                    val rootObj = JSONObject(objStr)
                    rootObj.optJSONObject("overview")?.let { ov ->
                        val landmarks = ov.optString("keyLandmarks").trim()
                        val foods = ov.optString("signatureFoods").trim()
                        val culture = ov.optString("culturalFeatures").trim()
                        if (landmarks.isNotBlank() || foods.isNotBlank() || culture.isNotBlank()) {
                            parsedOverview = DestinationOverview(
                                cityName = cityName,
                                keyLandmarks = landmarks.ifBlank { "$cityName 대표 명소" },
                                signatureFoods = foods.ifBlank { "$cityName 대표 미식" },
                                culturalFeatures = culture.ifBlank { "$cityName 고유의 지역 문화" },
                                isAiGrounded = true
                            )
                        }
                    }
                    rootObj.optJSONArray("spots") ?: JSONArray()
                }
                startArr != -1 -> {
                    val endArr = cleaned.lastIndexOf(']')
                    val arrStr = if (endArr > startArr) cleaned.substring(startArr, endArr + 1) else cleaned
                    JSONArray(arrStr)
                }
                else -> JSONArray()
            }
        }.getOrNull() ?: return HotspotDiscoveryResult(overview = null, places = emptyList())

        val places = buildList {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val name = obj.optString("name").trim()
                if (name.isBlank()) continue
                val category = normalizeItineraryCategory(obj.optString("category", "관광지"))
                val district = obj.optString("districtLabel", cityName).ifBlank { cityName }
                val summary = obj.optString("summary", "$cityName Google·SNS 인기 스팟").ifBlank { "$cityName Google·SNS 인기 스팟" }
                val lat = obj.optDouble("latitude", baseLat).takeIf { !it.isNaN() } ?: baseLat
                val lon = obj.optDouble("longitude", baseLon).takeIf { !it.isNaN() } ?: baseLon
                val cost = obj.optLong("estimatedCostKrw", 25_000L).coerceAtLeast(0L)
                add(
                    DiscoveredPlace(
                        id = "gsns_${i}_${name.hashCode()}",
                        name = name,
                        category = category,
                        summary = summary,
                        latitude = lat,
                        longitude = lon,
                        sourceLabel = if (webSources.isNotEmpty()) "Google·SNS" else "AI 핫플",
                        referenceUrl = webSources.firstOrNull()?.url,
                        estimatedCostKrw = cost,
                        districtLabel = district,
                        prominenceScore = 200 - i,
                        isSearchGrounded = webSources.isNotEmpty(),
                        groundingSources = webSources
                    )
                )
            }
        }
        return HotspotDiscoveryResult(overview = parsedOverview, places = places)
    }

    private fun parseTripDraftJson(jsonText: String): AiCompleteTripDraft {
        val json = JSONObject(jsonText)
        val totalDays = json.optInt("totalDays", 3).coerceIn(1, 7)
        val baseLat = json.optDouble("latitude", 35.6762)
        val baseLon = json.optDouble("longitude", 139.6503)

        val stopsJson = json.optJSONArray("stops")
        val stops = if (stopsJson != null) {
            (0 until stopsJson.length()).mapNotNull { idx ->
                val obj = stopsJson.optJSONObject(idx) ?: return@mapNotNull null
                val title = obj.optString("title").trim()
                if (title.isBlank()) return@mapNotNull null
                GeneratedStopDraft(
                    dayNumber = obj.optInt("dayNumber", 1).coerceIn(1, totalDays),
                    timeSlot = obj.optString("timeSlot", "11:00").ifBlank { "11:00" },
                    title = title,
                    placeName = obj.optString("placeName", title).ifBlank { title },
                    category = normalizeItineraryCategory(obj.optString("category", "관광지")),
                    latitude = obj.optDouble("latitude", baseLat),
                    longitude = obj.optDouble("longitude", baseLon),
                    estimatedCostKrw = obj.optLong("estimatedCostKrw", 20_000L).coerceAtLeast(0L),
                    notes = obj.optString("notes", "")
                )
            }
        } else {
            emptyList()
        }

        val expensesJson = json.optJSONArray("initialExpenses")
        val expenses = if (expensesJson != null) {
            (0 until expensesJson.length()).mapNotNull { idx ->
                val obj = expensesJson.optJSONObject(idx) ?: return@mapNotNull null
                val title = obj.optString("title").trim()
                if (title.isBlank()) return@mapNotNull null
                GeneratedExpenseDraft(
                    title = title,
                    category = obj.optString("category", "기타").ifBlank { "기타" },
                    amountKrw = obj.optLong("amountKrw", 0L).coerceAtLeast(0L),
                    dayNumber = obj.optInt("dayNumber", 1).coerceIn(1, totalDays),
                    note = obj.optString("note", "Gemini AI 추천 예산")
                )
            }
        } else {
            emptyList()
        }

        val destinationCity = json.optString("destinationCity", "도쿄").ifBlank { "도쿄" }
        val overviewObj = json.optJSONObject("destinationOverview")
        val destinationOverview = if (overviewObj != null) {
            val landmarks = overviewObj.optString("keyLandmarks").trim()
            val foods = overviewObj.optString("signatureFoods").trim()
            val culture = overviewObj.optString("culturalFeatures").trim()
            if (landmarks.isNotBlank() || foods.isNotBlank() || culture.isNotBlank()) {
                DestinationOverview(
                    cityName = destinationCity,
                    keyLandmarks = landmarks.ifBlank { "$destinationCity 대표 랜드마크" },
                    signatureFoods = foods.ifBlank { "$destinationCity 현지 추천 음식" },
                    culturalFeatures = culture.ifBlank { "$destinationCity 고유의 지역 문화" },
                    isAiGrounded = true
                ).also { openPlacesRepository.cacheOverview(it) }
            } else {
                openPlacesRepository.buildDestinationOverview(destinationCity)
            }
        } else {
            openPlacesRepository.buildDestinationOverview(destinationCity)
        }

        val startDay = "2027-11-20"
        val endDay = "2027-11-${20 + (totalDays - 1)}"

        return AiCompleteTripDraft(
            title = json.optString("title", "AI 맞춤 여행").ifBlank { "AI 맞춤 여행" },
            destinationCity = destinationCity,
            country = json.optString("country", "일본").ifBlank { "일본" },
            latitude = baseLat,
            longitude = baseLon,
            startDate = startDay,
            endDate = endDay,
            totalDays = totalDays,
            totalBudgetKrw = json.optLong("totalBudgetKrw", 1_200_000L).coerceAtLeast(100_000L),
            bannerKey = json.optString("bannerKey", "tokyo").ifBlank { "tokyo" },
            notes = json.optString("notes", "Gemini AI + 오픈 데이터 큐레이션"),
            flightCallsign = json.optString("flightCallsign", "KAL703"),
            flightRouteLabel = json.optString("flightRouteLabel", "ICN → NRT"),
            stops = stops,
            initialExpenses = expenses,
            summaryMessage = json.optString("summaryMessage", "Gemini AI가 실제 장소 데이터를 반영해 일정을 생성했습니다."),
            isSampleMode = false,
            destinationOverview = destinationOverview
        )
    }

    private fun extractCityHint(prompt: String): String {
        val cleaned = prompt
            .replace(Regex("""\d+\s*박\s*\d+\s*일|\d+\s*일|\d+\s*만\s*원?"""), "")
            .replace(Regex("""여행|추천|해줘|짜줘|일정|미식|먹방|힐링|아트|쇼핑|가성비|코스"""), "")
            .trim()
        return cleaned.split(" ").firstOrNull { it.isNotBlank() }?.take(16) ?: "도쿄"
    }

    override suspend fun expandPlaceAssociations(
        city: String,
        anchorPlace: String,
        relatedPlaces: List<String>
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            ensureAppCheckReady()
            val candidateText = if (relatedPlaces.isNotEmpty()) {
                relatedPlaces.take(5).joinToString(", ")
            } else {
                "$city 주변 대표 명소 및 카페"
            }
            val prompt = """
                여행 동선 큐레이터로서 '$city'의 '$anchorPlace'을(를) 방문한 여행자가 다음 후보 스팟과 함께 효율적으로 둘러볼 수 있는 실용 동선 팁을 한국어 3줄 불릿으로 작성하세요.
                - 기준 장소: $anchorPlace
                - 연관·후속 장소 후보: $candidateText
                - 포함 내용: 추천 방문 순서, 도보/대중교통 환승 포인트, 추천 시간대 또는 로컬 팁
                - 전체 180자 이내로 간결하게 작성
            """.trimIndent()

            val text = withTimeout(30_000L) {
                chatFastFallbackModel.generateContent(prompt).text?.trim().orEmpty()
            }
            if (text.isBlank()) {
                Result.failure(IllegalStateException("연계 코스 AI 응답이 비어 있습니다."))
            } else {
                Result.success(text)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "expandPlaceAssociations failed: ${e.message}", e)
            Result.failure(
                IllegalStateException(AiErrorClassifier.toUserFriendlyMessage(e, "연계 코스 추천"), e)
            )
        }
    }

    private data class ThemeSpec(val desc: String, val city: String, val lat: Double, val lon: Double)

    private fun themeCourseSpec(themeCategory: String, courseId: String): ThemeSpec = when (courseId) {
        "beer_sapporo" -> ThemeSpec("삿포로 맥주원 & 오타루 펍 3일", "삿포로", 43.0618, 141.3545)
        "beer_tokyo" -> ThemeSpec("도쿄 에비스 & 다이칸야마 수제맥주 3일", "도쿄", 35.6467, 139.7101)
        "beer_jeju" -> ThemeSpec("제주 로컬 브루어리 & 애월 펍 2일", "제주", 33.4622, 126.3106)
        "wine_paris" -> ThemeSpec("파리 생제르맹 와인바 & 몽마르트 4일", "파리", 48.8566, 2.3522)
        "wine_florence" -> ThemeSpec("피렌체 & 토스카나 키안티 와이너리 3일", "피렌체", 43.7696, 11.2558)
        "sake_kyoto" -> ThemeSpec("교토 후시미 양조장 & 사케 로드 3일", "교토", 34.9333, 135.7600)
        "sake_tokyo" -> ThemeSpec("도쿄 야에스·긴자 사케 타치노미 3일", "도쿄", 35.6812, 139.7671)
        "shochu_kagoshima" -> ThemeSpec("가고시마 사츠마 고구마소츄 & 온천 3일", "가고시마", 31.5966, 130.5571)
        else -> ThemeSpec("$themeCategory 테마 후쿠오카 3일 코스", "후쿠오카", 33.5902, 130.4017)
    }

    companion object {
        private const val TAG = "FirebaseAiRepository"
        private const val MODEL_PRIMARY = "gemini-3.5-flash-lite"
        private const val MODEL_FAST = "gemini-3.5-flash-lite"
    }
}
