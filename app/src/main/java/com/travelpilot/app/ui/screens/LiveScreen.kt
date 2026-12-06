package com.travelpilot.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.travelpilot.app.data.local.TripEntity
import com.travelpilot.app.data.local.WatchedFlightEntity
import com.travelpilot.app.data.model.AiDisruptionProposal
import com.travelpilot.app.data.model.DetectedDisruption
import com.travelpilot.app.data.model.ExchangeRateBundle
import com.travelpilot.app.data.model.LocalTransitOverview
import com.travelpilot.app.data.model.SimulationScenario
import com.travelpilot.app.data.model.TrackedFlightStatus
import com.travelpilot.app.data.remote.LiveAirspaceSnapshot
import com.travelpilot.app.data.repository.CityWeatherBundle
import com.travelpilot.app.ui.components.AiDisruptionAlertAndProposalCard
import com.travelpilot.app.ui.components.DashboardOverviewMatrix
import com.travelpilot.app.ui.components.ExchangeRateCard
import com.travelpilot.app.ui.components.IosSegmentedControl
import com.travelpilot.app.ui.components.PublicTransitCard
import com.travelpilot.app.ui.state.UiState
import com.travelpilot.app.ui.theme.AmberGold

@Composable
fun LiveScreen(
    activeTrip: TripEntity?,
    remainingBudgetKrw: Long,
    weatherState: UiState<CityWeatherBundle>,
    flightsState: UiState<LiveAirspaceSnapshot>,
    flightStatusesState: UiState<List<TrackedFlightStatus>>,
    transitState: UiState<LocalTransitOverview>,
    exchangeRateState: UiState<ExchangeRateBundle>,
    watchedFlights: List<WatchedFlightEntity>,
    simulationScenario: SimulationScenario,
    detectedDisruption: DetectedDisruption,
    aiProposalState: UiState<AiDisruptionProposal>,
    onRefreshAll: () -> Unit,
    onSearchCityWeather: (String) -> Unit,
    onRefreshTripWeather: (String, String, Double, Double) -> Unit,
    onRefreshFlightStatuses: () -> Unit,
    onScanDestinationAirspace: (Double, Double) -> Unit,
    onSearchFlightCallsign: (String) -> Unit,
    onAddWatchedFlight: (String, String) -> Unit,
    onDeleteWatchedFlight: (Long) -> Unit,
    onRefreshTransit: () -> Unit,
    onRefreshExchangeRate: () -> Unit,
    onSelectSimulationScenario: (SimulationScenario) -> Unit,
    onApplyDisruptionProposal: (AiDisruptionProposal) -> Unit,
    onRegenerateDisruptionProposal: () -> Unit,
    onRequestAiFlightIntel: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var cityQuery by rememberSaveable { mutableStateOf("") }
    var callsignQuery by rememberSaveable { mutableStateOf("") }
    val destinationCity = activeTrip?.destinationCity ?: "도쿄"

    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "실시간 대시보드",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    val scheduleText = if (activeTrip != null) {
                        "${activeTrip.destinationCity} ${activeTrip.totalDays}일 · ${activeTrip.startDate} ~ ${activeTrip.endDate}"
                    } else {
                        "실시간 기상 · 항공 · 교통 · 환율 통합 모니터링"
                    }
                    Text(
                        text = scheduleText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onRefreshAll,
                    modifier = Modifier.testTag("live_dashboard_refresh_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "전체 실시간 정보 새로고침",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            IosSegmentedControl(
                options = listOf("통합", "날씨", "항공", "교통·환율"),
                selectedIndex = selectedTab,
                onSelect = { selectedTab = it },
                testTags = listOf(
                    "live_tab_overview",
                    "live_tab_weather",
                    "live_tab_flight",
                    "live_tab_transit_fx"
                )
            )
        }

        when (selectedTab) {
            0 -> IntegratedDashboardOverview(
                destinationCity = destinationCity,
                remainingBudgetKrw = remainingBudgetKrw,
                weatherState = weatherState,
                flightStatusesState = flightStatusesState,
                transitState = transitState,
                exchangeRateState = exchangeRateState,
                simulationScenario = simulationScenario,
                detectedDisruption = detectedDisruption,
                aiProposalState = aiProposalState,
                onOpenWeatherTab = { selectedTab = 1 },
                onOpenFlightTab = { selectedTab = 2 },
                onOpenTransitCurrencyTab = { selectedTab = 3 },
                onRefreshFlightStatuses = onRefreshFlightStatuses,
                onRefreshTransit = onRefreshTransit,
                onRefreshExchangeRate = onRefreshExchangeRate,
                onSelectSimulationScenario = onSelectSimulationScenario,
                onApplyDisruptionProposal = onApplyDisruptionProposal,
                onRegenerateDisruptionProposal = onRegenerateDisruptionProposal,
                onRequestAiFlightIntel = onRequestAiFlightIntel
            )
            1 -> WeatherLiveContent(
                activeTrip = activeTrip,
                cityQuery = cityQuery,
                onCityQueryChange = { cityQuery = it },
                weatherState = weatherState,
                onSearchCity = onSearchCityWeather,
                onRefreshTripWeather = onRefreshTripWeather
            )
            2 -> FlightRadarLiveContent(
                activeTrip = activeTrip,
                callsignQuery = callsignQuery,
                onCallsignQueryChange = { callsignQuery = it },
                flightStatusesState = flightStatusesState,
                flightsState = flightsState,
                watchedFlights = watchedFlights,
                onRefreshStatuses = onRefreshFlightStatuses,
                onRequestAiFlightIntel = onRequestAiFlightIntel,
                onScanDestinationAirspace = onScanDestinationAirspace,
                onSearchFlightCallsign = onSearchFlightCallsign,
                onAddWatchedFlight = onAddWatchedFlight,
                onDeleteWatchedFlight = onDeleteWatchedFlight
            )
            else -> TransitAndExchangeContent(
                cityName = destinationCity,
                remainingBudgetKrw = remainingBudgetKrw,
                transitState = transitState,
                exchangeRateState = exchangeRateState,
                onRefreshTransit = onRefreshTransit,
                onRefreshExchangeRate = onRefreshExchangeRate
            )
        }
    }
}

@Composable
private fun IntegratedDashboardOverview(
    destinationCity: String,
    remainingBudgetKrw: Long,
    weatherState: UiState<CityWeatherBundle>,
    flightStatusesState: UiState<List<TrackedFlightStatus>>,
    transitState: UiState<LocalTransitOverview>,
    exchangeRateState: UiState<ExchangeRateBundle>,
    simulationScenario: SimulationScenario,
    detectedDisruption: DetectedDisruption,
    aiProposalState: UiState<AiDisruptionProposal>,
    onOpenWeatherTab: () -> Unit,
    onOpenFlightTab: () -> Unit,
    onOpenTransitCurrencyTab: () -> Unit,
    onRefreshFlightStatuses: () -> Unit,
    onRefreshTransit: () -> Unit,
    onRefreshExchangeRate: () -> Unit,
    onSelectSimulationScenario: (SimulationScenario) -> Unit,
    onApplyDisruptionProposal: (AiDisruptionProposal) -> Unit,
    onRegenerateDisruptionProposal: () -> Unit,
    onRequestAiFlightIntel: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("live_overview_list"),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            DashboardOverviewMatrix(
                weatherState = weatherState,
                flightStatusesState = flightStatusesState,
                transitState = transitState,
                exchangeRateState = exchangeRateState,
                remainingBudgetKrw = remainingBudgetKrw,
                onOpenWeatherTab = onOpenWeatherTab,
                onOpenFlightTab = onOpenFlightTab,
                onOpenTransitCurrencyTab = onOpenTransitCurrencyTab
            )
        }

        // Monitoring / Explicit Disruption Simulation Mode Switcher
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "돌발상황 감지 및 테스트 모드",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp)
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(SimulationScenario.entries, key = { it.name }) { scenario ->
                        val selected = scenario == simulationScenario
                        val isTestScenario = scenario != SimulationScenario.NONE
                        val chipColor = when {
                            selected && isTestScenario -> AmberGold
                            selected -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.surface
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = chipColor,
                            modifier = Modifier
                                .clickable { onSelectSimulationScenario(scenario) }
                                .testTag("sim_scenario_${scenario.name}")
                        ) {
                            Text(
                                text = scenario.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        item {
            AiDisruptionAlertAndProposalCard(
                cityName = destinationCity,
                disruption = detectedDisruption,
                proposalState = aiProposalState,
                onApplyProposal = onApplyDisruptionProposal,
                onRegenerateProposal = onRegenerateDisruptionProposal
            )
        }

        item {
            WatchedFlightsStatusCard(
                flightStatusesState = flightStatusesState,
                onRefreshStatuses = onRefreshFlightStatuses,
                onRequestAiFlightIntel = onRequestAiFlightIntel
            )
        }

        item {
            ExchangeRateCard(
                exchangeRateState = exchangeRateState,
                remainingBudgetKrw = remainingBudgetKrw,
                onRefresh = onRefreshExchangeRate
            )
        }

        item {
            PublicTransitCard(
                cityName = destinationCity,
                transitState = transitState,
                onRefresh = onRefreshTransit
            )
        }
    }
}

@Composable
private fun TransitAndExchangeContent(
    cityName: String,
    remainingBudgetKrw: Long,
    transitState: UiState<LocalTransitOverview>,
    exchangeRateState: UiState<ExchangeRateBundle>,
    onRefreshTransit: () -> Unit,
    onRefreshExchangeRate: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            ExchangeRateCard(
                exchangeRateState = exchangeRateState,
                remainingBudgetKrw = remainingBudgetKrw,
                onRefresh = onRefreshExchangeRate
            )
        }
        item {
            PublicTransitCard(
                cityName = cityName,
                transitState = transitState,
                onRefresh = onRefreshTransit
            )
        }
    }
}
