package com.travelpilot.app.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.travelpilot.app.data.local.ItineraryItemEntity
import com.travelpilot.app.data.local.TripEntity
import com.travelpilot.app.data.local.WatchedFlightEntity
import com.travelpilot.app.data.model.AiDisruptionProposal
import com.travelpilot.app.data.model.DetectedDisruption
import com.travelpilot.app.data.model.DisruptionType
import com.travelpilot.app.data.model.ExchangeRateBundle
import com.travelpilot.app.data.model.FlightScheduleStatus
import com.travelpilot.app.data.model.LocalTransitOverview
import com.travelpilot.app.data.model.PlaceAssociationBundle
import com.travelpilot.app.data.model.PlaceKeyUtils
import com.travelpilot.app.data.model.SimulationScenario
import com.travelpilot.app.data.model.TrackedFlightStatus
import com.travelpilot.app.data.remote.LiveAirspaceSnapshot
import com.travelpilot.app.data.repository.AiErrorClassifier
import com.travelpilot.app.data.repository.AiRepository
import com.travelpilot.app.data.repository.CityWeatherBundle
import com.travelpilot.app.data.repository.DestinationOverview
import com.travelpilot.app.data.repository.DiscoveredPlace
import com.travelpilot.app.data.repository.ExchangeAndTransitRepository
import com.travelpilot.app.data.repository.LiveTelemetryRepository
import com.travelpilot.app.data.repository.OpenPlacesRepository
import com.travelpilot.app.data.repository.PlaceRecommendationRepository
import com.travelpilot.app.domain.DisruptionDetector
import com.travelpilot.app.ui.state.UiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class LiveRadarViewModel(
    private val telemetryRepository: LiveTelemetryRepository,
    private val openPlacesRepository: OpenPlacesRepository = OpenPlacesRepository(),
    private val aiRepository: AiRepository? = null,
    private val exchangeAndTransitRepository: ExchangeAndTransitRepository = ExchangeAndTransitRepository(),
    private val placeRecommendationRepository: PlaceRecommendationRepository? = null
) : ViewModel() {

    private var openPlacesJob: Job? = null
    private var proposalJob: Job? = null
    private var flightIntelJob: Job? = null
    private var associationJob: Job? = null
    private var inlinePreviewJob: Job? = null
    private var aiChainTipJob: Job? = null

    private val _weatherState = MutableStateFlow<UiState<CityWeatherBundle>>(UiState.Idle)
    val weatherState: StateFlow<UiState<CityWeatherBundle>> = _weatherState.asStateFlow()

    private val _flightsState = MutableStateFlow<UiState<LiveAirspaceSnapshot>>(UiState.Idle)
    val flightsState: StateFlow<UiState<LiveAirspaceSnapshot>> = _flightsState.asStateFlow()

    private val _flightStatusesState = MutableStateFlow<UiState<List<TrackedFlightStatus>>>(UiState.Idle)
    val flightStatusesState: StateFlow<UiState<List<TrackedFlightStatus>>> = _flightStatusesState.asStateFlow()

    private val _transitState = MutableStateFlow<UiState<LocalTransitOverview>>(UiState.Idle)
    val transitState: StateFlow<UiState<LocalTransitOverview>> = _transitState.asStateFlow()

    private val _exchangeRateState = MutableStateFlow<UiState<ExchangeRateBundle>>(UiState.Idle)
    val exchangeRateState: StateFlow<UiState<ExchangeRateBundle>> = _exchangeRateState.asStateFlow()

    private val _openPlacesState = MutableStateFlow<UiState<List<DiscoveredPlace>>>(UiState.Idle)
    val openPlacesState: StateFlow<UiState<List<DiscoveredPlace>>> = _openPlacesState.asStateFlow()

    private val _destinationOverview = MutableStateFlow<DestinationOverview?>(null)
    val destinationOverview: StateFlow<DestinationOverview?> = _destinationOverview.asStateFlow()

    private val _simulationScenario = MutableStateFlow(SimulationScenario.NONE)
    val simulationScenario: StateFlow<SimulationScenario> = _simulationScenario.asStateFlow()

    private val _detectedDisruption = MutableStateFlow(DetectedDisruption())
    val detectedDisruption: StateFlow<DetectedDisruption> = _detectedDisruption.asStateFlow()

    private val _aiProposalState = MutableStateFlow<UiState<AiDisruptionProposal>>(UiState.Idle)
    val aiProposalState: StateFlow<UiState<AiDisruptionProposal>> = _aiProposalState.asStateFlow()

    private val _placeSearchQuery = MutableStateFlow("")
    val placeSearchQuery: StateFlow<String> = _placeSearchQuery.asStateFlow()

    private val _inlineAssociationPreview = MutableStateFlow<UiState<PlaceAssociationBundle>>(UiState.Idle)
    val inlineAssociationPreview: StateFlow<UiState<PlaceAssociationBundle>> = _inlineAssociationPreview.asStateFlow()

    private val _associationSheetState = MutableStateFlow<UiState<PlaceAssociationBundle>?>(null)
    val associationSheetState: StateFlow<UiState<PlaceAssociationBundle>?> = _associationSheetState.asStateFlow()

    private val _manualAiChainTipState = MutableStateFlow<UiState<String>>(UiState.Idle)
    val manualAiChainTipState: StateFlow<UiState<String>> = _manualAiChainTipState.asStateFlow()

    private data class AnchoredPlaceRecord(
        val name: String,
        val category: String,
        val latitude: Double,
        val longitude: Double
    )

    private val lastSearchedAnchorByCity = mutableMapOf<String, AnchoredPlaceRecord>()
    private val aiChainTipCache = mutableMapOf<String, String>()

    private var lastSyncedCity: String? = null
    private var lastPlacesCity: String? = null
    private var lastExchangeTripKey: String? = null
    private var lastTransitTripKey: String? = null
    private var lastFlightIntelKey: String? = null
    private var lastProposedSignature: String? = null

    private var latestTrip: TripEntity? = null
    private var latestItinerary: List<ItineraryItemEntity> = emptyList()
    private var latestWatchedFlights: List<WatchedFlightEntity> = emptyList()
    private var latestSpentKrw: Long = 0L

    fun syncForTripDestinationIfNeeded(
        cityName: String,
        countryLabel: String,
        latitude: Double,
        longitude: Double
    ) {
        val currentSuccess = (_weatherState.value as? UiState.Success)?.data
        if (lastSyncedCity != cityName || currentSuccess?.cityName != cityName) {
            lastSyncedCity = cityName
            loadWeatherForCoordinates(cityName, countryLabel, latitude, longitude)
            scanAirspaceNear(latitude, longitude)
        }
        if (lastPlacesCity != cityName || _openPlacesState.value is UiState.Idle) {
            lastPlacesCity = cityName
            loadOpenPlacesNear(cityName, latitude, longitude, countryLabel)
        }
    }

    fun syncDashboardContext(
        trip: TripEntity,
        itineraryItems: List<ItineraryItemEntity>,
        watchedFlights: List<WatchedFlightEntity>,
        spentKrw: Long
    ) {
        latestTrip = trip
        latestItinerary = itineraryItems
        latestWatchedFlights = watchedFlights
        latestSpentKrw = spentKrw

        syncForTripDestinationIfNeeded(
            cityName = trip.destinationCity,
            countryLabel = trip.country,
            latitude = trip.latitude,
            longitude = trip.longitude
        )

        val exchangeKey = "${trip.country}_${trip.destinationCity}"
        if (lastExchangeTripKey != exchangeKey || _exchangeRateState.value is UiState.Idle) {
            lastExchangeTripKey = exchangeKey
            loadExchangeRates(trip.country, trip.destinationCity)
        }

        val anchorStop = itineraryItems.firstOrNull { it.category !in listOf("항공", "교통") } ?: itineraryItems.firstOrNull()
        val transitLat = anchorStop?.latitude ?: trip.latitude
        val transitLon = anchorStop?.longitude ?: trip.longitude
        val transitKey = "${trip.id}_${trip.destinationCity}"
        if (lastTransitTripKey != transitKey || _transitState.value is UiState.Idle) {
            lastTransitTripKey = transitKey
            loadNearbyTransit(trip.destinationCity, transitLat, transitLon)
        }

        val flightsKey = "${trip.id}_${watchedFlights.joinToString(",") { it.callsign }}"
        if (lastFlightIntelKey != flightsKey || _flightStatusesState.value is UiState.Idle) {
            lastFlightIntelKey = flightsKey
            refreshWatchedFlightStatuses(trip.destinationCity, trip.country, watchedFlights)
        }

        reevaluateDisruptionAndAutoPropose()
    }

    fun refreshAllDashboardData() {
        val trip = latestTrip ?: return
        loadWeatherForCoordinates(trip.destinationCity, trip.country, trip.latitude, trip.longitude)
        scanAirspaceNear(trip.latitude, trip.longitude)
        loadExchangeRates(trip.country, trip.destinationCity)
        val anchorStop = latestItinerary.firstOrNull { it.category !in listOf("항공", "교통") } ?: latestItinerary.firstOrNull()
        loadNearbyTransit(
            trip.destinationCity,
            anchorStop?.latitude ?: trip.latitude,
            anchorStop?.longitude ?: trip.longitude
        )
        refreshWatchedFlightStatuses(trip.destinationCity, trip.country, latestWatchedFlights)
    }

    fun setSimulationScenario(scenario: SimulationScenario) {
        if (_simulationScenario.value == scenario) return
        _simulationScenario.value = scenario
        lastProposedSignature = null
        if (_aiProposalState.value !is UiState.Success || !((_aiProposalState.value as? UiState.Success)?.data?.isApplied ?: false)) {
            _aiProposalState.value = UiState.Idle
        }
        reevaluateDisruptionAndAutoPropose(forceProposal = false)
    }

    fun regenerateDisruptionProposal() {
        lastProposedSignature = null
        reevaluateDisruptionAndAutoPropose(forceProposal = true)
    }

    fun requestAiFlightTransitIntel() {
        val trip = latestTrip ?: return
        refreshWatchedFlightStatuses(
            cityName = trip.destinationCity,
            countryLabel = trip.country,
            flights = latestWatchedFlights,
            includeAiIntel = true
        )
    }

    fun markProposalApplied() {
        val current = (_aiProposalState.value as? UiState.Success)?.data ?: return
        _aiProposalState.value = UiState.Success(current.copy(isApplied = true))
        if (_simulationScenario.value != SimulationScenario.NONE) {
            _simulationScenario.value = SimulationScenario.NONE
        }
        reevaluateDisruptionAndAutoPropose()
    }

    fun loadExchangeRates(country: String, city: String) {
        viewModelScope.launch {
            _exchangeRateState.value = UiState.Loading
            try {
                exchangeAndTransitRepository.fetchLiveExchangeRates(country, city)
                    .onSuccess { _exchangeRateState.value = UiState.Success(it) }
                    .onFailure { err ->
                        Log.w(TAG, "Exchange rate fetch failed", err)
                        _exchangeRateState.value = UiState.Error(
                            err.localizedMessage ?: "실시간 환율 정보를 불러오지 못했습니다."
                        )
                    }
            } catch (e: CancellationException) {
                throw e
            }
        }
    }

    fun loadNearbyTransit(cityName: String, latitude: Double, longitude: Double) {
        viewModelScope.launch {
            _transitState.value = UiState.Loading
            try {
                exchangeAndTransitRepository.fetchNearbyPublicTransit(cityName, latitude, longitude)
                    .onSuccess { _transitState.value = UiState.Success(it) }
                    .onFailure { err ->
                        Log.w(TAG, "Public transit fetch failed", err)
                        _transitState.value = UiState.Error(
                            err.localizedMessage ?: "현지 대중교통 정보를 불러오지 못했습니다."
                        )
                    }
            } catch (e: CancellationException) {
                throw e
            }
        }
    }

    fun refreshWatchedFlightStatuses(
        cityName: String,
        countryLabel: String,
        flights: List<WatchedFlightEntity>,
        includeAiIntel: Boolean = false
    ) {
        flightIntelJob?.cancel()
        flightIntelJob = viewModelScope.launch {
            _flightStatusesState.value = UiState.Loading
            try {
                val airspaceSnapshot = (_flightsState.value as? UiState.Success)?.data
                val ai = aiRepository
                val intel = if (includeAiIntel && ai != null) {
                    runCatching {
                        ai.checkLiveFlightsAndTransit(cityName, countryLabel, flights)
                    }.getOrNull()
                } else null

                val baseList = intel?.flightStatuses ?: flights.map { wf ->
                    TrackedFlightStatus(
                        callsign = wf.callsign,
                        routeLabel = wf.routeLabel,
                        status = FlightScheduleStatus.TRACKING,
                        statusNote = "OpenSky 레이더 감시 중 (AI 조회 버튼으로 상세 확인)"
                    )
                }

                val merged = mergeAirspaceTelemetry(baseList, airspaceSnapshot)
                _flightStatusesState.value = UiState.Success(merged)

                if (intel != null) {
                    val currentTransit = (_transitState.value as? UiState.Success)?.data
                    if (currentTransit != null) {
                        _transitState.value = UiState.Success(
                            currentTransit.copy(
                                liveServiceStatus = intel.transitServiceStatus,
                                liveServiceNote = intel.transitServiceNote,
                                groundingSources = intel.groundingSources
                            )
                        )
                    }
                }
                reevaluateDisruptionAndAutoPropose()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Watched flight status check failed", e)
                _flightStatusesState.value = UiState.Error(
                    e.localizedMessage ?: "항공편 운항 현황 조회에 실패했습니다."
                )
            }
        }
    }

    private fun mergeAirspaceTelemetry(
        statuses: List<TrackedFlightStatus>,
        snapshot: LiveAirspaceSnapshot?
    ): List<TrackedFlightStatus> {
        if (snapshot == null || snapshot.flights.isEmpty()) return statuses
        return statuses.map { st ->
            val match = snapshot.flights.firstOrNull {
                it.callsign.equals(st.callsign, ignoreCase = true)
            }
            if (match != null) {
                st.copy(
                    isAirborne = !match.onGround,
                    altitudeMeters = match.altitudeMetersInt,
                    speedKmh = match.speedKmh,
                    lastContactEpochSec = match.lastContactEpochSec
                )
            } else {
                st
            }
        }
    }

    private fun reevaluateDisruptionAndAutoPropose(forceProposal: Boolean = false) {
        val trip = latestTrip ?: return
        val weatherBundle = (_weatherState.value as? UiState.Success)?.data
        val flightStatuses = (_flightStatusesState.value as? UiState.Success)?.data.orEmpty()

        val evaluation = DisruptionDetector.evaluate(
            trip = trip,
            itineraryItems = latestItinerary,
            weatherBundle = weatherBundle,
            flightStatuses = flightStatuses,
            simulationScenario = _simulationScenario.value
        )
        _detectedDisruption.value = evaluation

        if (evaluation.type == DisruptionType.NONE) {
            proposalJob?.cancel()
            lastProposedSignature = null
            if (_aiProposalState.value !is UiState.Success || !((_aiProposalState.value as? UiState.Success)?.data?.isApplied ?: false)) {
                _aiProposalState.value = UiState.Idle
            }
            return
        }

        val signature = "${trip.id}_${evaluation.type}_${evaluation.isSimulated}_${evaluation.affectedStopIds.joinToString(",")}"
        if (!forceProposal) {
            if (signature != lastProposedSignature &&
                (_aiProposalState.value !is UiState.Success || !((_aiProposalState.value as? UiState.Success)?.data?.isApplied ?: false))
            ) {
                _aiProposalState.value = UiState.Idle
            }
            return
        }
        if (signature == lastProposedSignature && _aiProposalState.value is UiState.Success) {
            return
        }
        lastProposedSignature = signature
        triggerAiContingencyProposal(trip, evaluation)
    }

    private fun triggerAiContingencyProposal(
        trip: TripEntity,
        disruption: DetectedDisruption
    ) {
        val ai = aiRepository ?: return
        val affectedIds = disruption.affectedStopIds.toSet()
        val affectedStops = latestItinerary.filter { it.id in affectedIds }
            .ifEmpty { latestItinerary.take(2) }
        val nearbyTransit = (_transitState.value as? UiState.Success)?.data?.stations.orEmpty()
        val remainingBudget = (trip.totalBudgetKrw - latestSpentKrw).coerceAtLeast(0L)

        proposalJob?.cancel()
        proposalJob = viewModelScope.launch {
            _aiProposalState.value = UiState.Loading
            try {
                val proposal = ai.proposeDisruptionAlternatives(
                    tripTitle = trip.title,
                    cityName = trip.destinationCity,
                    countryLabel = trip.country,
                    remainingBudgetKrw = remainingBudget,
                    disruption = disruption,
                    affectedStops = affectedStops,
                    nearbyTransit = nearbyTransit
                )
                _aiProposalState.value = UiState.Success(proposal)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (AiErrorClassifier.isQuotaOrBillingDepleted(e)) {
                    Log.w(TAG, "Auto AI contingency proposal skipped due to quota/billing: ${e.message}")
                } else {
                    Log.w(TAG, "Auto AI contingency proposal failed: ${e.message}", e)
                }
                _aiProposalState.value = UiState.Error(
                    e.localizedMessage ?: "AI 대체 일정 제안 생성에 실패했습니다."
                )
            }
        }
    }

    fun applyExternalOverview(overview: DestinationOverview?) {
        if (overview != null) {
            openPlacesRepository.cacheOverview(overview)
            _destinationOverview.value = overview
        }
    }

    fun loadOpenPlacesNear(
        cityName: String,
        latitude: Double,
        longitude: Double,
        countryLabel: String = "세계"
    ) {
        _destinationOverview.value = openPlacesRepository.buildDestinationOverview(cityName, emptyList())
        openPlacesJob?.cancel()
        openPlacesJob = viewModelScope.launch {
            _openPlacesState.value = UiState.Loading
            try {
                openPlacesRepository.fetchOpenPlacesNear(cityName, latitude, longitude)
                    .onSuccess { places ->
                        _destinationOverview.value = openPlacesRepository.buildDestinationOverview(cityName, places)
                        _openPlacesState.value = UiState.Success(places)
                        val seedPlace = places.firstOrNull()
                        if (seedPlace != null) {
                            val currentPreview = (_inlineAssociationPreview.value as? UiState.Success)?.data
                            if (currentPreview == null || !currentPreview.city.equals(cityName, ignoreCase = true)) {
                                loadInlineAssociationPreview(
                                    city = cityName,
                                    placeName = seedPlace.name,
                                    anchorCategory = seedPlace.category,
                                    cityLat = latitude,
                                    cityLon = longitude,
                                    anchorLat = seedPlace.latitude,
                                    anchorLon = seedPlace.longitude
                                )
                            }
                        }
                    }
                    .onFailure { err ->
                        Log.w(TAG, "Open places fetch failed, checking AI fallback: ${err.message}")
                        val ai = aiRepository
                        if (ai != null && !ai.isSampleMode) {
                            runCatching {
                                ai.discoverGoogleSnsHotspotsWithOverview(
                                    cityName = cityName,
                                    countryLabel = countryLabel,
                                    latitude = latitude,
                                    longitude = longitude
                                )
                            }.onSuccess { result ->
                                val overview = result.overview
                                    ?: openPlacesRepository.buildDestinationOverview(cityName, result.places)
                                openPlacesRepository.cacheOverview(overview)
                                _destinationOverview.value = overview
                                if (result.places.isNotEmpty()) {
                                    _openPlacesState.value = UiState.Success(result.places)
                                } else {
                                    _openPlacesState.value = UiState.Error(
                                        err.localizedMessage ?: "주변 명소 데이터를 불러오지 못했습니다."
                                    )
                                }
                            }.onFailure { aiErr ->
                                if (aiErr is CancellationException) throw aiErr
                                Log.w(TAG, "Both open places and AI fallback failed: ${aiErr.message}")
                                _openPlacesState.value = UiState.Error(
                                    err.localizedMessage ?: "주변 명소 데이터를 불러오지 못했습니다."
                                )
                            }
                        } else {
                            Log.e(TAG, "Open places fetch failed", err)
                            _openPlacesState.value = UiState.Error(
                                err.localizedMessage ?: "주변 오픈 데이터 장소를 불러오지 못했습니다."
                            )
                        }
                    }
            } catch (e: CancellationException) {
                throw e
            }
        }
    }

    fun discoverGoogleSnsHotspots(
        cityName: String,
        countryLabel: String,
        latitude: Double,
        longitude: Double
    ) {
        val ai = aiRepository
        if (ai == null) {
            _openPlacesState.value = UiState.Error("Google·SNS 핫플 AI 검색 모듈이 연결되지 않았습니다.")
            return
        }
        openPlacesJob?.cancel()
        openPlacesJob = viewModelScope.launch {
            _openPlacesState.value = UiState.Loading
            try {
                val result = ai.discoverGoogleSnsHotspotsWithOverview(
                    cityName = cityName,
                    countryLabel = countryLabel,
                    latitude = latitude,
                    longitude = longitude
                )
                val overview = result.overview
                    ?: openPlacesRepository.buildDestinationOverview(cityName, result.places)
                openPlacesRepository.cacheOverview(overview)
                _destinationOverview.value = overview
                if (result.places.isEmpty()) {
                    _openPlacesState.value = UiState.Error("$cityName Google·SNS 핫플 검색 결과가 없습니다. 다시 시도해 주세요.")
                } else {
                    lastPlacesCity = cityName
                    _openPlacesState.value = UiState.Success(result.places)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (AiErrorClassifier.isQuotaOrBillingDepleted(e)) {
                    Log.w(TAG, "Google/SNS hotspot discovery quota/billing depleted: ${e.message}")
                } else {
                    Log.w(TAG, "Google/SNS hotspot discovery failed: ${e.message}", e)
                }
                _openPlacesState.value = UiState.Error(
                    e.localizedMessage ?: "Google·SNS 핫플 검색 중 오류가 발생했습니다."
                )
            }
        }
    }

    fun loadWeatherForCoordinates(
        cityName: String,
        countryLabel: String,
        latitude: Double,
        longitude: Double
    ) {
        viewModelScope.launch {
            _weatherState.value = UiState.Loading
            try {
                telemetryRepository.fetchWeatherForCoordinates(cityName, countryLabel, latitude, longitude)
                    .onSuccess {
                        _weatherState.value = UiState.Success(it)
                        reevaluateDisruptionAndAutoPropose()
                    }
                    .onFailure { err ->
                        Log.e(TAG, "Weather fetch failed", err)
                        _weatherState.value = UiState.Error(err.localizedMessage ?: "날씨 정보를 불러오지 못했습니다.")
                    }
            } catch (e: CancellationException) {
                throw e
            }
        }
    }

    fun searchCityWeather(query: String) {
        if (query.isBlank()) return
        viewModelScope.launch {
            _weatherState.value = UiState.Loading
            try {
                telemetryRepository.searchCityAndFetchWeather(query)
                    .onSuccess {
                        _weatherState.value = UiState.Success(it)
                        reevaluateDisruptionAndAutoPropose()
                    }
                    .onFailure { err ->
                        Log.e(TAG, "City weather search failed", err)
                        _weatherState.value = UiState.Error(err.localizedMessage ?: "도시 날씨 검색에 실패했습니다.")
                    }
            } catch (e: CancellationException) {
                throw e
            }
        }
    }

    fun scanAirspaceNear(latitude: Double, longitude: Double) {
        viewModelScope.launch {
            _flightsState.value = UiState.Loading
            try {
                telemetryRepository.fetchFlightsNearDestination(latitude, longitude)
                    .onSuccess { snapshot ->
                        _flightsState.value = UiState.Success(snapshot)
                        val existing = (_flightStatusesState.value as? UiState.Success)?.data
                        if (!existing.isNullOrEmpty()) {
                            _flightStatusesState.value = UiState.Success(mergeAirspaceTelemetry(existing, snapshot))
                        }
                    }
                    .onFailure { err ->
                        Log.e(TAG, "Airspace scan failed", err)
                        _flightsState.value = UiState.Error(
                            "실시간 항공편 레이더 조회 실패: ${err.localizedMessage ?: "OpenSky 네트워크 응답 오류"}"
                        )
                    }
            } catch (e: CancellationException) {
                throw e
            }
        }
    }

    fun searchCallsign(callsign: String) {
        if (callsign.isBlank()) return
        viewModelScope.launch {
            _flightsState.value = UiState.Loading
            try {
                telemetryRepository.searchLiveFlightByCallsign(callsign)
                    .onSuccess { _flightsState.value = UiState.Success(it) }
                    .onFailure { err ->
                        Log.e(TAG, "Flight callsign search failed", err)
                        _flightsState.value = UiState.Error(
                            "항공편 콜사인 조회 실패: ${err.localizedMessage ?: "네트워크 오류"}"
                        )
                    }
            } catch (e: CancellationException) {
                throw e
            }
        }
    }

    fun syncUserProfile(displayName: String?) {
        val repo = placeRecommendationRepository ?: return
        viewModelScope.launch {
            repo.syncUserProfile(displayName)
                .onFailure { err -> Log.w(TAG, "Profile sync skipped: ${err.message}") }
        }
    }

    fun updatePlaceSearchQuery(query: String) {
        _placeSearchQuery.value = query
    }

    fun loadInlineAssociationPreview(
        city: String,
        placeName: String,
        anchorCategory: String = "관광지",
        cityLat: Double = latestTrip?.latitude ?: 35.6762,
        cityLon: Double = latestTrip?.longitude ?: 139.6503,
        anchorLat: Double? = null,
        anchorLon: Double? = null
    ) {
        val repo = placeRecommendationRepository ?: return
        val cleanName = PlaceKeyUtils.normalizeDisplayName(placeName)
        if (cleanName.isBlank()) return
        val known = (_openPlacesState.value as? UiState.Success)?.data.orEmpty()
        val itinerary = latestItinerary

        inlinePreviewJob?.cancel()
        inlinePreviewJob = viewModelScope.launch {
            _inlineAssociationPreview.value = UiState.Loading
            try {
                repo.fetchPlaceAssociationBundle(
                    city = city,
                    placeName = cleanName,
                    anchorCategory = anchorCategory,
                    cityLatitude = cityLat,
                    cityLongitude = cityLon,
                    anchorLatitude = anchorLat,
                    anchorLongitude = anchorLon,
                    knownPlaces = known,
                    existingItinerary = itinerary
                ).onSuccess { bundle ->
                    _inlineAssociationPreview.value = UiState.Success(bundle)
                }.onFailure { err ->
                    _inlineAssociationPreview.value = UiState.Error(
                        err.localizedMessage ?: "연관 장소 데이터를 불러오지 못했습니다."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            }
        }
    }

    fun explorePlaceAssociations(
        city: String,
        placeName: String,
        anchorCategory: String = "관광지",
        cityLat: Double = latestTrip?.latitude ?: 35.6762,
        cityLon: Double = latestTrip?.longitude ?: 139.6503,
        anchorLat: Double? = null,
        anchorLon: Double? = null,
        openSheet: Boolean = true,
        recordCoSearchIfPreviousDiffers: Boolean = true
    ) {
        val cleanName = PlaceKeyUtils.normalizeDisplayName(placeName).take(100)
        if (cleanName.isBlank()) return

        _placeSearchQuery.value = cleanName
        val tipCacheKey = "${city.trim()}|${PlaceKeyUtils.canonicalPlaceKey(cleanName)}"
        val cachedTip = aiChainTipCache[tipCacheKey]
        _manualAiChainTipState.value = if (cachedTip != null) UiState.Success(cachedTip) else UiState.Idle

        val known = (_openPlacesState.value as? UiState.Success)?.data.orEmpty()
        val itinerary = latestItinerary
        val matchedKnown = known.firstOrNull {
            PlaceKeyUtils.canonicalPlaceKey(it.name) == PlaceKeyUtils.canonicalPlaceKey(cleanName)
        }
        val matchedStop = itinerary.firstOrNull {
            PlaceKeyUtils.canonicalPlaceKey(it.placeName) == PlaceKeyUtils.canonicalPlaceKey(cleanName)
        }
        val resolvedLat = anchorLat ?: matchedKnown?.latitude ?: matchedStop?.latitude ?: cityLat
        val resolvedLon = anchorLon ?: matchedKnown?.longitude ?: matchedStop?.longitude ?: cityLon
        val resolvedCat = matchedKnown?.category ?: matchedStop?.category ?: anchorCategory
        val resolvedDistrict = matchedKnown?.districtLabel ?: ""
        val resolvedSummary = matchedKnown?.summary ?: matchedStop?.notes.orEmpty()

        val cityKey = city.trim().ifBlank { "도쿄" }
        val previousAnchor = lastSearchedAnchorByCity[cityKey]
        if (recordCoSearchIfPreviousDiffers &&
            previousAnchor != null &&
            PlaceKeyUtils.canonicalPlaceKey(previousAnchor.name) != PlaceKeyUtils.canonicalPlaceKey(cleanName)
        ) {
            placeRecommendationRepository?.let { repo ->
                viewModelScope.launch {
                    repo.recordCoSearchPair(
                        city = cityKey,
                        anchorPlaceName = previousAnchor.name,
                        searchedPlaceName = cleanName,
                        searchedCategory = resolvedCat,
                        searchedDistrict = resolvedDistrict,
                        searchedSummary = resolvedSummary,
                        searchedLatitude = resolvedLat,
                        searchedLongitude = resolvedLon,
                        anchorCategory = previousAnchor.category,
                        anchorLatitude = previousAnchor.latitude,
                        anchorLongitude = previousAnchor.longitude
                    ).onFailure { err ->
                        Log.w(TAG, "Co-search record skipped: ${err.message}")
                    }
                }
            }
        }
        lastSearchedAnchorByCity[cityKey] = AnchoredPlaceRecord(
            name = cleanName,
            category = resolvedCat,
            latitude = resolvedLat,
            longitude = resolvedLon
        )

        val repo = placeRecommendationRepository
        if (repo == null) {
            val fallbackError = UiState.Error("연관 장소 추천 저장소가 초기화되지 않았습니다.")
            _inlineAssociationPreview.value = fallbackError
            if (openSheet) _associationSheetState.value = fallbackError
            return
        }

        associationJob?.cancel()
        associationJob = viewModelScope.launch {
            _inlineAssociationPreview.value = UiState.Loading
            if (openSheet) _associationSheetState.value = UiState.Loading
            try {
                repo.fetchPlaceAssociationBundle(
                    city = cityKey,
                    placeName = cleanName,
                    anchorCategory = resolvedCat,
                    cityLatitude = cityLat,
                    cityLongitude = cityLon,
                    anchorLatitude = resolvedLat,
                    anchorLongitude = resolvedLon,
                    knownPlaces = known,
                    existingItinerary = itinerary
                ).onSuccess { bundle ->
                    _inlineAssociationPreview.value = UiState.Success(bundle)
                    if (openSheet) _associationSheetState.value = UiState.Success(bundle)
                }.onFailure { err ->
                    val errState = UiState.Error(err.localizedMessage ?: "연관 장소를 불러오지 못했습니다.")
                    _inlineAssociationPreview.value = errState
                    if (openSheet) _associationSheetState.value = errState
                }
            } catch (e: CancellationException) {
                throw e
            }
        }
    }

    fun dismissPlaceAssociationSheet() {
        associationJob?.cancel()
        aiChainTipJob?.cancel()
        _associationSheetState.value = null
    }

    fun requestManualAiChainTip(bundle: PlaceAssociationBundle) {
        val tipCacheKey = "${bundle.city.trim()}|${PlaceKeyUtils.canonicalPlaceKey(bundle.anchorPlaceName)}"
        val cached = aiChainTipCache[tipCacheKey]
        if (cached != null) {
            _manualAiChainTipState.value = UiState.Success(cached)
            return
        }
        val ai = aiRepository
        if (ai == null) {
            _manualAiChainTipState.value = UiState.Error("AI 모듈이 연결되지 않았습니다.")
            return
        }
        val relatedNames = (bundle.nextVisitedPlaces.map { it.name } + bundle.coSearchedPlaces.map { it.name })
            .distinct()
            .take(5)
        aiChainTipJob?.cancel()
        aiChainTipJob = viewModelScope.launch {
            _manualAiChainTipState.value = UiState.Loading
            try {
                ai.expandPlaceAssociations(
                    city = bundle.city,
                    anchorPlace = bundle.anchorPlaceName,
                    relatedPlaces = relatedNames
                ).onSuccess { tip ->
                    aiChainTipCache[tipCacheKey] = tip
                    _manualAiChainTipState.value = UiState.Success(tip)
                }.onFailure { err ->
                    _manualAiChainTipState.value = UiState.Error(
                        err.localizedMessage ?: "연계 코스 팁을 불러오지 못했습니다."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            }
        }
    }

    fun recordNextVisitTransition(
        city: String,
        fromPlaceName: String,
        toPlaceName: String,
        toCategory: String,
        toDistrict: String = "",
        toSummary: String = "",
        toLatitude: Double,
        toLongitude: Double
    ) {
        val repo = placeRecommendationRepository ?: return
        viewModelScope.launch {
            repo.recordNextVisitTransition(
                city = city,
                fromPlaceName = fromPlaceName,
                toPlaceName = toPlaceName,
                toCategory = toCategory,
                toDistrict = toDistrict,
                toSummary = toSummary,
                toLatitude = toLatitude,
                toLongitude = toLongitude
            ).onFailure { err ->
                Log.w(TAG, "Next-visit transition write skipped: ${err.message}")
            }
        }
    }

    companion object {
        private const val TAG = "LiveRadarViewModel"

        fun factory(
            repository: LiveTelemetryRepository,
            openPlacesRepository: OpenPlacesRepository = OpenPlacesRepository(),
            aiRepository: AiRepository? = null,
            exchangeAndTransitRepository: ExchangeAndTransitRepository = ExchangeAndTransitRepository(),
            placeRecommendationRepository: PlaceRecommendationRepository? = null
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return LiveRadarViewModel(
                        telemetryRepository = repository,
                        openPlacesRepository = openPlacesRepository,
                        aiRepository = aiRepository,
                        exchangeAndTransitRepository = exchangeAndTransitRepository,
                        placeRecommendationRepository = placeRecommendationRepository
                    ) as T
                }
            }
    }
}
