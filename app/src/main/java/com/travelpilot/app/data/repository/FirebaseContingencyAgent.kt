package com.travelpilot.app.data.repository

import android.util.Log
import com.travelpilot.app.data.local.ItineraryItemEntity
import com.travelpilot.app.data.local.WatchedFlightEntity
import com.travelpilot.app.data.model.AiDisruptionProposal
import com.travelpilot.app.data.model.AlternativeTransportOption
import com.travelpilot.app.data.model.DetectedDisruption
import com.travelpilot.app.data.model.FlightScheduleStatus
import com.travelpilot.app.data.model.LiveFlightTransitIntel
import com.travelpilot.app.data.model.LocalTransitStation
import com.travelpilot.app.data.model.ReplacementStopSuggestion
import com.travelpilot.app.data.model.TrackedFlightStatus
import com.travelpilot.app.ui.components.normalizeItineraryCategory
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.RequestOptions
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject

internal class FirebaseContingencyAgent(
    private val openPlacesRepository: OpenPlacesRepository,
    private val ensureAppCheckReady: suspend () -> Unit
) {

    private val sampleFallback by lazy { PlaceholderAiRepository() }

    private val aiRequestOptions by lazy {
        RequestOptions(timeoutInMillis = 30_000L)
    }

    private val flightTransitGroundedModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_PRIMARY,
            tools = listOf(Tool.googleSearch()),
            generationConfig = generationConfig {
                maxOutputTokens = 1200
            },
            requestOptions = aiRequestOptions
        )
    }

    private val flightTransitFallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_FAST,
            generationConfig = generationConfig {
                maxOutputTokens = 1000
            },
            requestOptions = aiRequestOptions
        )
    }

    private val disruptionProposalSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "headline" to Schema.string(description = "Urgent clear Korean contingency headline"),
                "situationSummary" to Schema.string(description = "Brief Korean explanation of disruption impact"),
                "alternativeTransports" to Schema.array(
                    description = "2 to 3 concrete alternative transportation options",
                    items = Schema.obj(
                        properties = mapOf(
                            "mode" to Schema.string(description = "Transport mode such as 공항 리무진, 도심 지하철, 특급 열차, 택시"),
                            "routeTitle" to Schema.string(description = "Specific line, station, or transfer corridor"),
                            "durationText" to Schema.string(description = "Estimated travel time e.g. 약 40분"),
                            "estimatedCostKrw" to Schema.integer(description = "Estimated fare in KRW"),
                            "reason" to Schema.string(description = "Why this option avoids the weather/flight disruption")
                        )
                    )
                ),
                "replacementStops" to Schema.array(
                    description = "1 to 3 concrete replacement indoor/rescheduled itinerary stops",
                    items = Schema.obj(
                        properties = mapOf(
                            "targetOriginalStopId" to Schema.integer(description = "Exact original stop ID to replace or reschedule, or 0 if newly added"),
                            "dayNumber" to Schema.integer(description = "Day index starting at 1"),
                            "timeSlot" to Schema.string(description = "24h HH:mm time slot"),
                            "title" to Schema.string(description = "Short Korean activity title"),
                            "placeName" to Schema.string(description = "Real indoor landmark, station hub, or dining venue verifiable on Google Maps"),
                            "category" to Schema.string(description = "One of: 숙소, 관광지, 식당, 카페·바, 액티비티, 쇼핑, 교통, 항공"),
                            "latitude" to Schema.double(description = "Place latitude"),
                            "longitude" to Schema.double(description = "Place longitude"),
                            "estimatedCostKrw" to Schema.integer(description = "Estimated spend in KRW"),
                            "reason" to Schema.string(description = "Short Korean explanation under 35 chars")
                        )
                    )
                )
            )
        )
    }

    private val proposalPrimaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_PRIMARY,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = disruptionProposalSchema
                maxOutputTokens = 1600
            },
            requestOptions = aiRequestOptions
        )
    }

    private val proposalFallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_FAST,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = disruptionProposalSchema
                maxOutputTokens = 1600
            },
            requestOptions = aiRequestOptions
        )
    }

    suspend fun checkLiveFlightsAndTransit(
        cityName: String,
        countryLabel: String,
        flights: List<WatchedFlightEntity>
    ): LiveFlightTransitIntel = withContext(Dispatchers.IO) {
        ensureAppCheckReady()

        val flightListText = if (flights.isNotEmpty()) {
            flights.joinToString(", ") { "${it.callsign} (${it.routeLabel})" }
        } else {
            "$cityName 주요 인천발 항공편"
        }

        val prompt = """
            구글 검색을 통해 오늘 기준 다음 항공편의 실시간 운항 상태(정상/지연/결항/예정)와 "$cityName ($countryLabel)" 현지 대중교통(공항철도, 주요 지하철, 버스 파업/지연 여부) 현황을 조회하세요.
            조회 항공편: $flightListText
            확인된 정보가 없으면 추측하지 말고 'SCHEDULED' 또는 'ON_TIME' 기반 예정 안내로 표시하세요.
            반드시 JSON 객체만 출력하세요:
            {"flights":[{"callsign":"KAL703","routeLabel":"ICN → NRT","status":"ON_TIME|DELAYED|CANCELLED|DIVERTED","delayMinutes":0,"gateOrTerminal":"T2 / NRT T1","statusNote":"실시간 운항 확인 요약 (35자 이내)"}],"transitServiceStatus":"정상 운행|일부 지연 주의|운행 차질","transitServiceNote":"공항철도·도심 지하철 최근 운행 상황 (45자 이내)"}
        """.trimIndent()

        var webSources = emptyList<GroundingSource>()
        val rawText = try {
            runCatching {
                withTimeout(18_000L) {
                    val response = flightTransitGroundedModel.generateContent(prompt)
                    val metadata = response.candidates.firstOrNull()?.groundingMetadata
                    webSources = metadata?.groundingChunks?.mapNotNull { chunk ->
                        val web = chunk.web ?: return@mapNotNull null
                        val uri = web.uri?.trim().orEmpty()
                        val title = web.title?.trim().orEmpty().ifBlank { uri }
                        if (uri.isBlank()) null else GroundingSource(title = title, url = uri)
                    }?.distinctBy { it.url }?.take(4).orEmpty()
                    response.text?.trim().orEmpty()
                }
            }.getOrElse { groundedErr ->
                if (groundedErr is CancellationException && groundedErr !is TimeoutCancellationException) {
                    throw groundedErr
                }
                if (AiErrorClassifier.isQuotaOrBillingDepleted(groundedErr)) {
                    throw groundedErr
                }
                Log.w(TAG, "Grounded flight/transit check failed (${groundedErr.message}); using fast model")
                withTimeout(16_000L) {
                    flightTransitFallbackModel.generateContent(prompt).text?.trim().orEmpty()
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Live flight/transit intel check failed cleanly: ${e.message}")
            return@withContext LiveFlightTransitIntel(
                flightStatuses = flights.map { wf ->
                    TrackedFlightStatus(
                        callsign = wf.callsign,
                        routeLabel = wf.routeLabel,
                        status = FlightScheduleStatus.TRACKING,
                        statusNote = "OpenSky 레이더 감시 중",
                        sourceLabel = "OpenSky"
                    )
                },
                transitServiceStatus = "실시간 역·노선 연동",
                transitServiceNote = "$cityName 주변 OSM 정류장·노선 정보 기준"
            )
        }

        parseLiveIntelJson(rawText, cityName, flights, webSources)
    }

    suspend fun proposeDisruptionAlternatives(
        tripTitle: String,
        cityName: String,
        countryLabel: String,
        remainingBudgetKrw: Long,
        disruption: DetectedDisruption,
        affectedStops: List<ItineraryItemEntity>,
        nearbyTransit: List<LocalTransitStation>
    ): AiDisruptionProposal = withContext(Dispatchers.IO) {
        ensureAppCheckReady()

        val stopsSummary = if (affectedStops.isNotEmpty()) {
            affectedStops.take(5).joinToString("\n") { stop ->
                "- id=${stop.id} | D${stop.dayNumber} ${stop.timeSlot} | [${stop.category}] ${stop.title} (${stop.placeName}, lat=${stop.latitude}, lon=${stop.longitude})"
            }
        } else {
            "- 영향 받는 특정 일정 ID 없음 (city=$cityName 기본 일정 추가용 id=0 사용)"
        }

        val transitSummary = if (nearbyTransit.isNotEmpty()) {
            nearbyTransit.take(5).joinToString("\n") { st ->
                "- ${st.name} (${st.transitType} · ${st.lineLabel}, 도보 ${st.walkMinutes}분)"
            }
        } else {
            "- $cityName 시내 주요 지하철·공항철도 노선 활용"
        }

        val prompt = """
            당신은 실시간 여행 위기 대응 AI 어시스턴트입니다. 아래 돌발상황에 맞춰 여행자에게 즉각 실행 가능한 대체 이동 수단 2~3가지와 대체 일정(실내 스팟 또는 지연 대응 일정) 1~3건을 JSON으로 제안하세요.
            [여행 정보]
            - 제목: $tripTitle / 목적지: $cityName ($countryLabel)
            - 가용 잔여 예산: ${remainingBudgetKrw}원
            [발생한 돌발상황]
            - 유형: ${disruption.title}
            - 상세: ${disruption.description}
            [영향 받는 기존 일정]
            $stopsSummary
            [주변 실시간 대중교통 정류장]
            $transitSummary
            [규칙]
            1. replacementStops의 targetOriginalStopId에는 위 기존 일정의 id 숫자(대체 대상이 없으면 0)를 정확히 넣으세요.
            2. placeName은 Google 지도에 실제 존재하는 ${cityName}의 실내 박물관/미술관/백화점/복합몰/지하상가/공항허브 상호명을 쓰세요.
            3. alternativeTransports는 실제 대중교통 역/노선명과 현실적인 소요시간·예상 요금(KRW)을 제시하세요.
            4. 모든 텍스트는 한국어로 간결하고 실용적으로 작성하세요.
        """.trimIndent()

        val jsonText = try {
            runCatching {
                withTimeout(24_000L) {
                    proposalPrimaryModel.generateContent(prompt).text?.trim().orEmpty()
                }
            }.getOrElse { primaryErr ->
                if (primaryErr is CancellationException && primaryErr !is TimeoutCancellationException) {
                    throw primaryErr
                }
                if (AiErrorClassifier.isQuotaOrBillingDepleted(primaryErr)) {
                    throw primaryErr
                }
                Log.w(TAG, "Primary contingency proposal failed (${primaryErr.message}); falling back to fast model")
                withTimeout(28_000L) {
                    proposalFallbackModel.generateContent(prompt).text?.trim().orEmpty()
                }
            }
        } catch (e: TimeoutCancellationException) {
            Log.w(TAG, "Contingency proposal timed out: ${e.message}")
            throw IllegalStateException("AI 대체 일정 제안 요청이 시간 초과되었습니다. 다시 시도해 주세요.", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (AiErrorClassifier.isQuotaOrBillingDepleted(e)) {
                Log.w(TAG, "Gemini prepayment/quota depleted; returning SAMPLE contingency fallback (${e.message})")
                val fallback = sampleFallback.proposeDisruptionAlternatives(
                    tripTitle = tripTitle,
                    cityName = cityName,
                    countryLabel = countryLabel,
                    remainingBudgetKrw = remainingBudgetKrw,
                    disruption = disruption,
                    affectedStops = affectedStops,
                    nearbyTransit = nearbyTransit
                )
                return@withContext fallback.copy(
                    situationSummary = "※ Gemini AI 크레딧 소진으로 오프라인 기본(SAMPLE) 대체 안을 표시합니다.\n${fallback.situationSummary}",
                    isSampleMode = true
                )
            }
            Log.w(TAG, "Contingency proposal failed: ${e.message}")
            throw IllegalStateException(AiErrorClassifier.toUserFriendlyMessage(e, "AI 대체 일정 생성"), e)
        }

        if (jsonText.isBlank()) {
            throw IllegalStateException("Gemini AI가 대체 일정 응답을 반환하지 않았습니다.")
        }

        val parsed = parseProposalJson(jsonText, cityName, affectedStops)
        val verifiedStops = coroutineScope {
            parsed.replacementStops.map { stop ->
                async {
                    val coords = withTimeoutOrNull(2_000L) {
                        openPlacesRepository.verifySpotCoordinates(cityName, stop.placeName)
                    }
                    if (coords != null) {
                        stop.copy(latitude = coords.first, longitude = coords.second)
                    } else {
                        stop
                    }
                }
            }.awaitAll()
        }
        parsed.copy(replacementStops = verifiedStops)
    }

    private fun parseLiveIntelJson(
        rawText: String,
        cityName: String,
        watchedFlights: List<WatchedFlightEntity>,
        sources: List<GroundingSource>
    ): LiveFlightTransitIntel {
        val cleaned = rawText
            .replace(Regex("""```json\s*"""), "")
            .replace(Regex("""```\s*"""), "")
            .trim()
        val obj = runCatching {
            val s = cleaned.indexOf('{')
            val e = cleaned.lastIndexOf('}')
            if (s != -1 && e > s) JSONObject(cleaned.substring(s, e + 1)) else null
        }.getOrNull()

        if (obj == null) {
            return LiveFlightTransitIntel(
                flightStatuses = watchedFlights.map { wf ->
                    TrackedFlightStatus(
                        callsign = wf.callsign,
                        routeLabel = wf.routeLabel,
                        status = FlightScheduleStatus.TRACKING,
                        statusNote = "OpenSky 레이더 연동 중",
                        sourceLabel = "OpenSky",
                        groundingSources = sources
                    )
                },
                transitServiceStatus = "주변 노선 확인됨",
                transitServiceNote = "$cityName 주요 철도·지하철 정상 안내",
                groundingSources = sources
            )
        }

        val flightArray = obj.optJSONArray("flights")
        val parsedByCallsign = mutableMapOf<String, TrackedFlightStatus>()
        if (flightArray != null) {
            for (i in 0 until flightArray.length()) {
                val item = flightArray.optJSONObject(i) ?: continue
                val cs = item.optString("callsign").trim().uppercase()
                if (cs.isBlank()) continue
                val statusStr = item.optString("status", "ON_TIME").uppercase()
                val status = when {
                    statusStr.contains("CANCEL") -> FlightScheduleStatus.CANCELLED
                    statusStr.contains("DELAY") -> FlightScheduleStatus.DELAYED
                    statusStr.contains("DIVERT") -> FlightScheduleStatus.DIVERTED
                    statusStr.contains("ON_TIME") -> FlightScheduleStatus.ON_TIME
                    else -> FlightScheduleStatus.TRACKING
                }
                parsedByCallsign[cs] = TrackedFlightStatus(
                    callsign = cs,
                    routeLabel = item.optString("routeLabel").ifBlank { "$cityName 노선" },
                    status = status,
                    delayMinutes = item.optInt("delayMinutes", 0).coerceAtLeast(0),
                    statusNote = item.optString("statusNote").ifBlank { "운항 상태 확인됨" },
                    gateOrTerminal = item.optString("gateOrTerminal", ""),
                    sourceLabel = if (sources.isNotEmpty()) "Google·운항조회" else "AI 운항조회",
                    groundingSources = sources
                )
            }
        }

        val mergedFlights = if (watchedFlights.isNotEmpty()) {
            watchedFlights.map { wf ->
                parsedByCallsign[wf.callsign.uppercase()]?.copy(routeLabel = wf.routeLabel)
                    ?: parsedByCallsign.values.firstOrNull()?.copy(
                        callsign = wf.callsign,
                        routeLabel = wf.routeLabel
                    )
                    ?: TrackedFlightStatus(
                        callsign = wf.callsign,
                        routeLabel = wf.routeLabel,
                        status = FlightScheduleStatus.ON_TIME,
                        statusNote = "정상 운항 예정",
                        sourceLabel = "운항조회",
                        groundingSources = sources
                    )
            }
        } else {
            parsedByCallsign.values.toList()
        }

        return LiveFlightTransitIntel(
            flightStatuses = mergedFlights,
            transitServiceStatus = obj.optString("transitServiceStatus", "정상 운행").ifBlank { "정상 운행" },
            transitServiceNote = obj.optString("transitServiceNote", "$cityName 대중교통 정상 운행 안내").ifBlank { "$cityName 대중교통 정상 운행 안내" },
            groundingSources = sources
        )
    }

    private fun parseProposalJson(
        jsonText: String,
        cityName: String,
        affectedStops: List<ItineraryItemEntity>
    ): AiDisruptionProposal {
        val json = JSONObject(jsonText)
        val transportsJson = json.optJSONArray("alternativeTransports")
        val transports = if (transportsJson != null) {
            (0 until transportsJson.length()).mapNotNull { idx ->
                val obj = transportsJson.optJSONObject(idx) ?: return@mapNotNull null
                val mode = obj.optString("mode").trim()
                val route = obj.optString("routeTitle").trim()
                if (mode.isBlank() && route.isBlank()) return@mapNotNull null
                AlternativeTransportOption(
                    mode = mode.ifBlank { "대체 이동" },
                    routeTitle = route.ifBlank { "$cityName 시내 우회 노선" },
                    durationText = obj.optString("durationText", "약 30분").ifBlank { "약 30분" },
                    estimatedCostKrw = obj.optLong("estimatedCostKrw", 10_000L).coerceAtLeast(0L),
                    reason = obj.optString("reason", "기상·운항 지연 회피 이동").ifBlank { "기상·운항 지연 회피 이동" }
                )
            }
        } else {
            emptyList()
        }

        val defaultAnchor = affectedStops.firstOrNull()
        val stopsJson = json.optJSONArray("replacementStops")
        val replacements = if (stopsJson != null) {
            (0 until stopsJson.length()).mapNotNull { idx ->
                val obj = stopsJson.optJSONObject(idx) ?: return@mapNotNull null
                val title = obj.optString("title").trim()
                val place = obj.optString("placeName").trim().ifBlank { title }
                if (title.isBlank()) return@mapNotNull null
                val rawTargetId = obj.optLong("targetOriginalStopId", 0L)
                val matchedId = when {
                    rawTargetId > 0L -> rawTargetId
                    idx < affectedStops.size -> affectedStops[idx].id
                    else -> null
                }
                ReplacementStopSuggestion(
                    targetOriginalStopId = matchedId,
                    dayNumber = obj.optInt("dayNumber", defaultAnchor?.dayNumber ?: 1).coerceAtLeast(1),
                    timeSlot = obj.optString("timeSlot", defaultAnchor?.timeSlot ?: "14:00").ifBlank { "14:00" },
                    title = title,
                    placeName = place,
                    category = normalizeItineraryCategory(obj.optString("category", "액티비티")),
                    latitude = obj.optDouble("latitude", defaultAnchor?.latitude ?: 35.6762),
                    longitude = obj.optDouble("longitude", defaultAnchor?.longitude ?: 139.6503),
                    estimatedCostKrw = obj.optLong("estimatedCostKrw", 25_000L).coerceAtLeast(0L),
                    reason = obj.optString("reason", "실내·대체 동선 최적화").ifBlank { "실내·대체 동선 최적화" }
                )
            }
        } else {
            emptyList()
        }

        return AiDisruptionProposal(
            headline = json.optString("headline", "$cityName 대체 일정·이동 제안").ifBlank { "$cityName 대체 일정·이동 제안" },
            situationSummary = json.optString("situationSummary", "실시간 기상·항공 상황에 맞춰 실내 스팟 및 대체 교통편으로 조정했습니다."),
            alternativeTransports = transports,
            replacementStops = replacements,
            isApplied = false,
            isSampleMode = false
        )
    }

    companion object {
        private const val TAG = "FirebaseContingency"
        private const val MODEL_PRIMARY = "gemini-3.5-flash-lite"
        private const val MODEL_FAST = "gemini-3.5-flash-lite"
    }
}
