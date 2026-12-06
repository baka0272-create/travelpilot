package com.travelpilot.app.data.model

import com.travelpilot.app.data.repository.GroundingSource

data class MajorCurrencyRate(
    val code: String,
    val label: String,
    val symbol: String,
    val unitCount: Int,
    val krwPerUnitCount: Double
)

data class ExchangeRateBundle(
    val baseCurrency: String = "KRW",
    val localCurrencyCode: String,
    val localCurrencyName: String,
    val localCurrencySymbol: String,
    val unitCount: Int,
    val krwPerSingleLocal: Double,
    val krwPerUnitCount: Double,
    val majorRates: List<MajorCurrencyRate>,
    val updatedLabel: String,
    val providerLabel: String
)

data class LocalTransitStation(
    val id: String,
    val name: String,
    val transitType: String, // "지하철", "기차·특급", "노면전차", "버스"
    val lineLabel: String,
    val distanceKm: Double,
    val walkMinutes: Int,
    val latitude: Double,
    val longitude: Double,
    val referenceUrl: String
)

data class LocalTransitOverview(
    val cityName: String,
    val airportExpressSummary: String,
    val icCardTip: String,
    val stations: List<LocalTransitStation>,
    val liveServiceStatus: String = "실시간 역·노선 연동",
    val liveServiceNote: String = "목적지 주변 대중교통 정류장과 공항 철도 노선을 확인하세요.",
    val groundingSources: List<GroundingSource> = emptyList()
)

enum class FlightScheduleStatus {
    ON_TIME,
    DELAYED,
    CANCELLED,
    DIVERTED,
    TRACKING
}

data class TrackedFlightStatus(
    val callsign: String,
    val routeLabel: String,
    val status: FlightScheduleStatus,
    val delayMinutes: Int = 0,
    val statusNote: String = "",
    val gateOrTerminal: String = "",
    val isAirborne: Boolean = false,
    val altitudeMeters: Int? = null,
    val speedKmh: Int? = null,
    val lastContactEpochSec: Long? = null,
    val sourceLabel: String = "OpenSky",
    val groundingSources: List<GroundingSource> = emptyList()
)

data class LiveFlightTransitIntel(
    val flightStatuses: List<TrackedFlightStatus>,
    val transitServiceStatus: String,
    val transitServiceNote: String,
    val groundingSources: List<GroundingSource> = emptyList()
)

enum class DisruptionType {
    NONE,
    SEVERE_WEATHER,
    FLIGHT_DELAY_OR_CANCEL,
    COMBINED
}

enum class DisruptionSeverity {
    NORMAL,
    WARNING,
    CRITICAL
}

enum class SimulationScenario(val label: String) {
    NONE("실시간 모니터링"),
    SEVERE_WEATHER("악천후 테스트"),
    FLIGHT_DISRUPTION("항공 지연·결항 테스트")
}

data class DetectedDisruption(
    val type: DisruptionType = DisruptionType.NONE,
    val severity: DisruptionSeverity = DisruptionSeverity.NORMAL,
    val title: String = "정상 운행 · 양호한 기상",
    val description: String = "현재 예정된 모든 일정이 원활하게 진행될 수 있습니다.",
    val affectedStopIds: List<Long> = emptyList(),
    val affectedStopNames: List<String> = emptyList(),
    val weatherAlertSummary: String? = null,
    val flightAlertSummary: String? = null,
    val isSimulated: Boolean = false
)

data class AlternativeTransportOption(
    val mode: String,
    val routeTitle: String,
    val durationText: String,
    val estimatedCostKrw: Long,
    val reason: String
)

data class ReplacementStopSuggestion(
    val targetOriginalStopId: Long?,
    val dayNumber: Int,
    val timeSlot: String,
    val title: String,
    val placeName: String,
    val category: String,
    val latitude: Double,
    val longitude: Double,
    val estimatedCostKrw: Long,
    val reason: String
)

data class AiDisruptionProposal(
    val headline: String,
    val situationSummary: String,
    val alternativeTransports: List<AlternativeTransportOption>,
    val replacementStops: List<ReplacementStopSuggestion>,
    val isApplied: Boolean = false,
    val isSampleMode: Boolean = false,
    val groundingSources: List<GroundingSource> = emptyList()
)
