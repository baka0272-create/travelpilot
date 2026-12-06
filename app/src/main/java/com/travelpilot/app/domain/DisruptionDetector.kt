package com.travelpilot.app.domain

import com.travelpilot.app.data.local.ItineraryItemEntity
import com.travelpilot.app.data.local.TripEntity
import com.travelpilot.app.data.model.DetectedDisruption
import com.travelpilot.app.data.model.DisruptionSeverity
import com.travelpilot.app.data.model.DisruptionType
import com.travelpilot.app.data.model.FlightScheduleStatus
import com.travelpilot.app.data.model.SimulationScenario
import com.travelpilot.app.data.model.TrackedFlightStatus
import com.travelpilot.app.data.remote.wmoCodeToKoreanLabel
import com.travelpilot.app.data.repository.CityWeatherBundle
import kotlin.math.roundToInt

object DisruptionDetector {

    private val outdoorKeywords = listOf(
        "공원", "해변", "해수욕장", "루프탑", "스카이", "전망대", "타워", "산책",
        "신사", "신궁", "성", "거리", "야경", "유람", "트레킹", "숲", "시장", "외곽", "운하"
    )

    private val severeWmoCodes = setOf(55, 56, 57, 63, 65, 66, 67, 73, 75, 77, 81, 82, 85, 86, 95, 96, 99)
    private val rainWmoCodes = setOf(51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82, 95, 96, 99)

    fun evaluate(
        trip: TripEntity?,
        itineraryItems: List<ItineraryItemEntity>,
        weatherBundle: CityWeatherBundle?,
        flightStatuses: List<TrackedFlightStatus>,
        simulationScenario: SimulationScenario
    ): DetectedDisruption {
        if (trip == null) {
            return DetectedDisruption()
        }

        // 1. Explicit simulation modes (only when user manually triggers test mode)
        if (simulationScenario == SimulationScenario.SEVERE_WEATHER) {
            val impacted = findOutdoorImpactedStops(itineraryItems, targetDays = setOf(1, 2))
                .ifEmpty { itineraryItems.take(2) }
            return DetectedDisruption(
                type = DisruptionType.SEVERE_WEATHER,
                severity = DisruptionSeverity.CRITICAL,
                title = "[시뮬레이션] ${trip.destinationCity} 돌발 호우·강풍 경보",
                description = "강수확률 88% · 풍속 44km/h 예상으로 야외 전망대·산책 일정 ${impacted.size}건 및 지상 이동 차질이 감지되었습니다.",
                affectedStopIds = impacted.map { it.id },
                affectedStopNames = impacted.map { "D${it.dayNumber} ${it.timeSlot} ${it.title}" },
                weatherAlertSummary = "강한 비·돌풍 44km/h (루프탑·공원 관람 제한 예상)",
                isSimulated = true
            )
        }

        if (simulationScenario == SimulationScenario.FLIGHT_DISRUPTION) {
            val flight = flightStatuses.firstOrNull()
            val callsign = flight?.callsign ?: "KAL703"
            val route = flight?.routeLabel ?: "ICN → ${trip.destinationCity}"
            val impacted = itineraryItems.filter {
                it.dayNumber == 1 || it.category in listOf("항공", "교통", "숙소")
            }.take(3).ifEmpty { itineraryItems.take(2) }
            return DetectedDisruption(
                type = DisruptionType.FLIGHT_DELAY_OR_CANCEL,
                severity = DisruptionSeverity.CRITICAL,
                title = "[시뮬레이션] 항공편 $callsign ($route) 2시간 40분 지연 경보",
                description = "도착 지연으로 공항 특급 막차 및 1일차 오후 일정 ${impacted.size}건의 시간 조정과 대체 이동 수단이 필요합니다.",
                affectedStopIds = impacted.map { it.id },
                affectedStopNames = impacted.map { "D${it.dayNumber} ${it.timeSlot} ${it.title}" },
                flightAlertSummary = "$callsign 출발·도착 160분 지연 (리무진/심야 철도 또는 일정 순연 권장)",
                isSimulated = true
            )
        }

        // 2. Real Live Weather Detection
        var weatherAlert: String? = null
        var weatherSeverity = DisruptionSeverity.NORMAL
        val affectedDays = mutableSetOf<Int>()

        val current = weatherBundle?.forecast?.current
        if (current != null) {
            val isBadNow = current.weatherCode in rainWmoCodes || current.windSpeed10m >= 32.0
            if (isBadNow) {
                weatherSeverity = if (current.weatherCode in severeWmoCodes || current.windSpeed10m >= 42.0) {
                    DisruptionSeverity.CRITICAL
                } else {
                    DisruptionSeverity.WARNING
                }
                weatherAlert = "현재 ${wmoCodeToKoreanLabel(current.weatherCode)} · ${current.temperature2m.roundToInt()}° · 풍속 ${current.windSpeed10m.roundToInt()}km/h"
                affectedDays.add(1)
            }
        }

        val daily = weatherBundle?.forecast?.daily
        if (daily != null) {
            val checkDays = trip.totalDays.coerceIn(1, daily.time.size.coerceAtLeast(1))
            for (dayIdx in 0 until checkDays) {
                val code = daily.weatherCode.getOrNull(dayIdx) ?: 0
                val rainProb = daily.precipitationProbabilityMax.getOrNull(dayIdx) ?: 0
                if (code in severeWmoCodes || (code in rainWmoCodes && rainProb >= 60) || rainProb >= 70) {
                    affectedDays.add(dayIdx + 1)
                    if (code in severeWmoCodes || rainProb >= 80) {
                        weatherSeverity = DisruptionSeverity.CRITICAL
                    } else if (weatherSeverity == DisruptionSeverity.NORMAL) {
                        weatherSeverity = DisruptionSeverity.WARNING
                    }
                    if (weatherAlert == null) {
                        weatherAlert = "D${dayIdx + 1} ${wmoCodeToKoreanLabel(code)} (강수확률 ${rainProb}%)"
                    }
                }
            }
        }

        // 3. Real Live Flight Delay / Cancellation Detection
        val disruptedFlights = flightStatuses.filter {
            it.status == FlightScheduleStatus.DELAYED ||
                it.status == FlightScheduleStatus.CANCELLED ||
                it.status == FlightScheduleStatus.DIVERTED
        }
        val flightAlert = if (disruptedFlights.isNotEmpty()) {
            disruptedFlights.joinToString(" · ") { fl ->
                when (fl.status) {
                    FlightScheduleStatus.CANCELLED -> "${fl.callsign} 결항 (${fl.statusNote.ifBlank { "대체편 필요" }})"
                    FlightScheduleStatus.DIVERTED -> "${fl.callsign} 회항 (${fl.statusNote})"
                    FlightScheduleStatus.DELAYED -> "${fl.callsign} ${fl.delayMinutes.coerceAtLeast(15)}분 지연"
                    else -> fl.callsign
                }
            }
        } else {
            null
        }

        val hasWeatherIssue = weatherAlert != null
        val hasFlightIssue = flightAlert != null

        if (!hasWeatherIssue && !hasFlightIssue) {
            return DetectedDisruption()
        }

        val impactedStops = buildList {
            if (hasFlightIssue) {
                addAll(itineraryItems.filter { it.dayNumber == 1 || it.category in listOf("항공", "교통") })
            }
            if (hasWeatherIssue) {
                addAll(findOutdoorImpactedStops(itineraryItems, affectedDays))
            }
        }.distinctBy { it.id }

        val type = when {
            hasWeatherIssue && hasFlightIssue -> DisruptionType.COMBINED
            hasFlightIssue -> DisruptionType.FLIGHT_DELAY_OR_CANCEL
            else -> DisruptionType.SEVERE_WEATHER
        }

        val combinedSeverity = when {
            disruptedFlights.any { it.status == FlightScheduleStatus.CANCELLED || it.delayMinutes >= 60 } -> DisruptionSeverity.CRITICAL
            weatherSeverity == DisruptionSeverity.CRITICAL -> DisruptionSeverity.CRITICAL
            else -> DisruptionSeverity.WARNING
        }

        val title = when (type) {
            DisruptionType.COMBINED -> "${trip.destinationCity} 기상·항공 복합 변수 감지"
            DisruptionType.FLIGHT_DELAY_OR_CANCEL -> "관심 항공편 지연/결항 변수 감지"
            DisruptionType.SEVERE_WEATHER -> "${trip.destinationCity} 악천후 예보 · 실내 대안 권장"
            DisruptionType.NONE -> "정상"
        }

        val description = listOfNotNull(weatherAlert, flightAlert).joinToString(" / ")

        return DetectedDisruption(
            type = type,
            severity = combinedSeverity,
            title = title,
            description = description,
            affectedStopIds = impactedStops.map { it.id },
            affectedStopNames = impactedStops.take(4).map { "D${it.dayNumber} ${it.timeSlot} ${it.title}" },
            weatherAlertSummary = weatherAlert,
            flightAlertSummary = flightAlert,
            isSimulated = false
        )
    }

    private fun findOutdoorImpactedStops(
        items: List<ItineraryItemEntity>,
        targetDays: Set<Int>
    ): List<ItineraryItemEntity> {
        val scoped = if (targetDays.isEmpty()) items else items.filter { it.dayNumber in targetDays }
        return scoped.filter { stop ->
            val text = "${stop.title} ${stop.placeName} ${stop.notes}".lowercase()
            stop.category == "관광지" || outdoorKeywords.any { text.contains(it) }
        }
    }
}
