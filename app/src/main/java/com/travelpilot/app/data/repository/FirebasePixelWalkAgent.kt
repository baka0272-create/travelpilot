package com.travelpilot.app.data.repository

import android.util.Log
import com.travelpilot.app.data.model.EtiquetteAiFollowUpReply
import com.travelpilot.app.data.model.PixelInteractiveObject
import com.travelpilot.app.data.model.PixelWalkCatalog
import com.travelpilot.app.data.model.PixelWalkGuideReply
import com.travelpilot.app.data.model.PixelWalkRoom
import com.travelpilot.app.ui.components.normalizeItineraryCategory
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.RequestOptions
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject

internal class FirebasePixelWalkAgent(
    private val openPlacesRepository: OpenPlacesRepository,
    private val ensureAppCheckReady: suspend () -> Unit
) {

    private val sampleFallback by lazy { PlaceholderAiRepository() }

    private val aiRequestOptions by lazy {
        RequestOptions(timeoutInMillis = 20_000L)
    }

    private val walkReplySchema by lazy {
        Schema.obj(
            properties = mapOf(
                "speakerName" to Schema.string(description = "Local Japanese guide character name in Korean"),
                "message" to Schema.string(description = "2 short witty and atmospheric Korean sentences reacting to the object/room with a practical tip tailored to the user trip and weather"),
                "spotTitle" to Schema.string(description = "Short Korean itinerary title for this spot"),
                "placeName" to Schema.string(description = "Real Japanese venue/street/station verifiable on Google Maps"),
                "category" to Schema.string(description = "One of: 숙소, 관광지, 식당, 카페·바, 액티비티, 쇼핑, 교통"),
                "latitude" to Schema.double(description = "Venue latitude"),
                "longitude" to Schema.double(description = "Venue longitude"),
                "estimatedCostKrw" to Schema.integer(description = "Estimated spend in KRW"),
                "notes" to Schema.string(description = "Short one-line local walk memo in Korean")
            )
        )
    }

    private val primaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_PRIMARY,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = walkReplySchema
                maxOutputTokens = 700
            },
            requestOptions = aiRequestOptions
        )
    }

    private val fastFallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_FAST,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = walkReplySchema
                maxOutputTokens = 700
            },
            requestOptions = aiRequestOptions
        )
    }

    private val etiquetteFollowUpSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "answer" to Schema.string(description = "Practical 3-sentence Korean cultural etiquette advice addressing the user question in detail"),
                "recommendedSpotName" to Schema.string(description = "Real Japanese venue/district in the user's trip city great for practicing this etiquette"),
                "recommendedSpotCategory" to Schema.string(description = "One of: 숙소, 관광지, 식당, 카페·바, 액티비티, 쇼핑, 교통"),
                "usefulPhraseJp" to Schema.string(description = "Short polite Japanese phrase useful in this situation"),
                "usefulPhraseKo" to Schema.string(description = "Korean pronunciation + meaning of the Japanese phrase")
            )
        )
    }

    private val etiquetteModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_PRIMARY,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = etiquetteFollowUpSchema
                maxOutputTokens = 750
            },
            requestOptions = RequestOptions(timeoutInMillis = 30_000L)
        )
    }

    suspend fun generateGuideLine(
        room: PixelWalkRoom,
        tappedObject: PixelInteractiveObject?,
        tripCity: String,
        tripTitle: String,
        existingStopTitles: List<String>,
        weatherSummary: String?,
        isRaining: Boolean
    ): PixelWalkGuideReply = withContext(Dispatchers.IO) {
        ensureAppCheckReady()

        val resolvedFallback = PixelWalkCatalog.resolveSpotForCity(room, tappedObject, tripCity)
        val stopsContext = if (existingStopTitles.isNotEmpty()) {
            existingStopTitles.take(4).joinToString(", ")
        } else {
            "아직 등록된 세부 일정 없음"
        }
        val objectDesc = tappedObject?.let {
            "사용자가 방금 클릭한 사물: '${it.title}' (${it.openingLine})"
        } ?: "사용자가 방금 '${room.fullTitle}' 공간에 입장했습니다."

        val weatherText = buildString {
            append(weatherSummary ?: "맑고 선선한 산책 날씨")
            if (isRaining) append(" (현재 가상 공간에도 8비트 빗방울이 내리는 중)")
        }

        val prompt = """
            당신은 90년대 레트로 RPG 게임 속 다정하고 재치 있는 일본 현지 가이드 NPC('${room.defaultSpeaker}')입니다.
            현재 여행자의 여행 정보:
            - 여행 제목: $tripTitle / 주요 도시: $tripCity
            - 기존 일정: $stopsContext
            - 현재 현지 날씨: $weatherText
            - 현재 테마 공간: ${room.fullTitle} (${room.subtitle})
            - $objectDesc

            [요청]
            1. message는 90년대 게임 대사처럼 정감 있고 재치 있게 2문장(총 90~140자)으로 작성하세요. 클릭한 사물(${tappedObject?.shortLabel ?: room.tabLabel}) 반응 + 날씨 + 여행자의 도시($tripCity)나 기존 일정에 맞춘 실제 현지 팁을 자연스럽게 녹여내세요.
            2. placeName과 spotTitle은 사용자가 [▶ 이 장소 내 일정에 담기] 버튼을 눌렀을 때 일정에 추가할 수 있도록 '$tripCity'(또는 일본 근교)에 실제 존재하는 유명한 관련 장소(예: ${resolvedFallback.placeName})로 제시하세요.
            3. category는 반드시 [숙소, 관광지, 식당, 카페·바, 액티비티, 쇼핑, 교통] 중 하나로 지정하세요.
        """.trimIndent()

        val rawJson = try {
            runCatching {
                withTimeout(18_000L) {
                    primaryModel.generateContent(prompt).text?.trim().orEmpty()
                }
            }.getOrElse { primaryErr ->
                if (primaryErr is CancellationException && primaryErr !is TimeoutCancellationException) {
                    throw primaryErr
                }
                if (AiErrorClassifier.isQuotaOrBillingDepleted(primaryErr)) {
                    throw primaryErr
                }
                Log.w(TAG, "Primary Pixel Walk model failed (${primaryErr.message}); falling back to fast model")
                withTimeout(18_000L) {
                    fastFallbackModel.generateContent(prompt).text?.trim().orEmpty()
                }
            }
        } catch (e: TimeoutCancellationException) {
            Log.w(TAG, "Pixel walk AI generation timed out: ${e.message}")
            throw IllegalStateException("AI 로컬 가이드 응답이 시간 초과되었습니다. 다시 클릭해 보세요.", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (AiErrorClassifier.isQuotaOrBillingDepleted(e)) {
                Log.w(TAG, "Gemini prepayment/quota depleted; switching Pixel Walk guide to SAMPLE mode (${e.message})")
                val fallback = sampleFallback.generatePixelWalkGuideLine(
                    room = room,
                    tappedObject = tappedObject,
                    tripCity = tripCity,
                    tripTitle = tripTitle,
                    existingStopTitles = existingStopTitles,
                    weatherSummary = weatherSummary,
                    isRaining = isRaining
                )
                return@withContext fallback.copy(
                    notes = "오프라인 기본 가이드 · Gemini 크레딧 소진(SAMPLE)",
                    isSampleMode = true
                )
            }
            Log.w(TAG, "Pixel walk AI generation failed: ${e.message}")
            throw IllegalStateException(AiErrorClassifier.toUserFriendlyMessage(e, "AI 로컬 가이드"), e)
        }

        if (rawJson.isBlank()) {
            throw IllegalStateException("AI 가이드가 빈 응답을 반환했습니다.")
        }

        val json = JSONObject(rawJson)
        val placeName = json.optString("placeName").trim().ifBlank { resolvedFallback.placeName }
        val verifiedCoords = withTimeoutOrNull(2_000L) {
            openPlacesRepository.verifySpotCoordinates(tripCity.ifBlank { "도쿄" }, placeName)
        }

        val lat = verifiedCoords?.first
            ?: json.optDouble("latitude", resolvedFallback.latitude).takeIf { !it.isNaN() }
            ?: resolvedFallback.latitude
        val lon = verifiedCoords?.second
            ?: json.optDouble("longitude", resolvedFallback.longitude).takeIf { !it.isNaN() }
            ?: resolvedFallback.longitude

        PixelWalkGuideReply(
            speakerName = json.optString("speakerName").trim().ifBlank { room.defaultSpeaker },
            message = json.optString("message").trim().ifBlank {
                tappedObject?.fallbackTip ?: resolvedFallback.title
            },
            spotTitle = json.optString("spotTitle").trim().ifBlank { resolvedFallback.title },
            placeName = placeName,
            category = normalizeItineraryCategory(json.optString("category", resolvedFallback.category)),
            latitude = lat,
            longitude = lon,
            estimatedCostKrw = json.optLong("estimatedCostKrw", resolvedFallback.estimatedCostKrw).coerceAtLeast(0L),
            notes = json.optString("notes", "픽셀 일본 산책 AI 추천").ifBlank { "픽셀 일본 산책 AI 추천" },
            isSampleMode = false
        )
    }

    suspend fun askEtiquetteDeepQuestion(
        room: PixelWalkRoom,
        scenarioTitle: String,
        userQuestion: String,
        tripCity: String
    ): EtiquetteAiFollowUpReply = withContext(Dispatchers.IO) {
        ensureAppCheckReady()

        val resolvedFallback = PixelWalkCatalog.resolveSpotForCity(room, null, tripCity)
        val prompt = """
            당신은 일본 현지 문화와 여행 에티켓을 정확하고 친절하게 알려주는 '${room.defaultSpeaker}' (${room.fullTitle})입니다.
            - 여행 도시: ${tripCity.ifBlank { "도쿄" }}
            - 현재 학습 중인 예절 주제: $scenarioTitle
            - 여행자의 예외 상황/심화 질문: $userQuestion

            [작성 지침]
            1. answer: 실제 일본 현지 관습·법규·예절 기준으로 정확하고 실용적인 답변을 한국어 2~3문장(130~210자)으로 명확히 답하세요. (할 수 있는 경우와 피해야 할 경우 구분)
            2. recommendedSpotName: 이 에티켓을 실제로 경험하기 좋은 '${tripCity.ifBlank { "도쿄" }}'의 실제 장소명 1곳 (예: ${resolvedFallback.placeName})
            3. recommendedSpotCategory: 반드시 [숙소, 관광지, 식당, 카페·바, 액티비티, 쇼핑, 교통] 중 하나
            4. usefulPhraseJp / usefulPhraseKo: 현장에서 직원에게 정중히 물어보거나 양해를 구할 때 바로 쓰는 짧은 일본어 문장과 한글 발음·뜻
        """.trimIndent()

        val rawJson = try {
            withTimeout(30_000L) {
                etiquetteModel.generateContent(prompt).text?.trim().orEmpty()
            }
        } catch (e: TimeoutCancellationException) {
            throw IllegalStateException("AI 예절 심화 답변 시간이 초과되었습니다. 잠시 후 다시 시도해 주세요.", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (AiErrorClassifier.isQuotaOrBillingDepleted(e)) {
                val fallback = sampleFallback.askEtiquetteDeepQuestion(room, scenarioTitle, userQuestion, tripCity)
                return@withContext fallback.copy(isSampleMode = true)
            }
            throw IllegalStateException(AiErrorClassifier.toUserFriendlyMessage(e, "AI 현지인 예절 질문"), e)
        }

        if (rawJson.isBlank()) {
            throw IllegalStateException("AI 현지인 답변이 비어 있습니다.")
        }

        val json = JSONObject(rawJson)
        val spotName = json.optString("recommendedSpotName").trim().ifBlank { resolvedFallback.placeName }
        val verifiedCoords = withTimeoutOrNull(2_000L) {
            openPlacesRepository.verifySpotCoordinates(tripCity.ifBlank { "도쿄" }, spotName)
        }

        EtiquetteAiFollowUpReply(
            question = userQuestion,
            answer = json.optString("answer").trim().ifBlank {
                "정중한 양해 표현으로 직원에게 먼저 확인하면 대부분의 예외 상황에서 친절히 안내받을 수 있습니다."
            },
            recommendedSpotName = spotName,
            recommendedSpotCategory = normalizeItineraryCategory(
                json.optString("recommendedSpotCategory", resolvedFallback.category)
            ),
            recommendedLat = verifiedCoords?.first ?: resolvedFallback.latitude,
            recommendedLon = verifiedCoords?.second ?: resolvedFallback.longitude,
            recommendedCostKrw = resolvedFallback.estimatedCostKrw,
            usefulPhraseJp = json.optString("usefulPhraseJp").trim().ifBlank { "すみません、こちらで大丈夫ですか？" },
            usefulPhraseKo = json.optString("usefulPhraseKo").trim().ifBlank { "스미마센, 코치라데 다이조부데스카? (이렇게 해도 괜찮을까요?)" },
            isSampleMode = false
        )
    }

    companion object {
        private const val TAG = "FirebasePixelWalkAgent"
        private const val MODEL_PRIMARY = "gemini-3.5-flash-lite"
        private const val MODEL_FAST = "gemini-3.5-flash-lite"
    }
}
