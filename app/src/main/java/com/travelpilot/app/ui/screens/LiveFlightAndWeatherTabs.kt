package com.travelpilot.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.travelpilot.app.data.local.TripEntity
import com.travelpilot.app.data.local.WatchedFlightEntity
import com.travelpilot.app.data.model.FlightScheduleStatus
import com.travelpilot.app.data.model.TrackedFlightStatus
import com.travelpilot.app.data.remote.LiveAirspaceSnapshot
import com.travelpilot.app.data.remote.LiveFlightState
import com.travelpilot.app.data.remote.wmoCodeToKoreanLabel
import com.travelpilot.app.data.repository.CityWeatherBundle
import com.travelpilot.app.ui.components.IosSearchField
import com.travelpilot.app.ui.components.PixelFlightSprite
import com.travelpilot.app.ui.components.PixelWeatherSkyCanvas
import com.travelpilot.app.ui.components.RetroCardTone
import com.travelpilot.app.ui.components.RetroPixelCard
import com.travelpilot.app.ui.state.UiState
import com.travelpilot.app.ui.theme.AmberGold
import com.travelpilot.app.ui.theme.CoralWarm
import com.travelpilot.app.ui.theme.IosBlue
import com.travelpilot.app.ui.theme.RoseAlert
import com.travelpilot.app.ui.theme.SkyBlue
import com.travelpilot.app.ui.theme.TealSeafoam
import com.travelpilot.app.util.openExternalWebUrl
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun WeatherLiveContent(
    activeTrip: TripEntity?,
    cityQuery: String,
    onCityQueryChange: (String) -> Unit,
    weatherState: UiState<CityWeatherBundle>,
    onSearchCity: (String) -> Unit,
    onRefreshTripWeather: (String, String, Double, Double) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IosSearchField(
                    value = cityQuery,
                    onValueChange = onCityQueryChange,
                    placeholder = "도시 검색 (예: Tokyo, Paris)",
                    leadingIcon = Icons.Rounded.Search,
                    imeAction = ImeAction.Search,
                    onDone = { if (cityQuery.isNotBlank()) onSearchCity(cityQuery) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("weather_city_input")
                )
                Button(
                    onClick = { onSearchCity(cityQuery) },
                    enabled = cityQuery.isNotBlank(),
                    shape = RoundedCornerShape(14.dp),
                    elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp),
                    modifier = Modifier
                        .height(52.dp)
                        .testTag("weather_search_button")
                ) {
                    Text("검색")
                }
            }
        }

        if (activeTrip != null) {
            item {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onRefreshTripWeather(
                                activeTrip.destinationCity,
                                activeTrip.country,
                                activeTrip.latitude,
                                activeTrip.longitude
                            )
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            Icons.Rounded.MyLocation,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${activeTrip.destinationCity} 현재 날씨 새로고침",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        when (weatherState) {
            is UiState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }
            is UiState.Error -> {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.errorContainer
                    ) {
                        Text(
                            text = weatherState.message,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }
            is UiState.Success -> {
                val bundle = weatherState.data
                val current = bundle.forecast.current
                val daily = bundle.forecast.daily

                if (current != null) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(24.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(Color(0xFF42A5F5), Color(0xFF72C6FF))
                                        )
                                    )
                            ) {
                                PixelWeatherSkyCanvas(
                                    wmoCode = current.weatherCode,
                                    modifier = Modifier.matchParentSize()
                                )
                                Column(
                                    modifier = Modifier.padding(22.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Column {
                                            Text(
                                                text = bundle.cityName,
                                                style = MaterialTheme.typography.headlineSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White
                                            )
                                            Text(
                                                text = "${bundle.countryLabel} · ${bundle.forecast.timezoneAbbreviation}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White.copy(alpha = 0.8f)
                                            )
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = Color.White.copy(alpha = 0.22f)
                                        ) {
                                            Text(
                                                text = wmoCodeToKoreanLabel(current.weatherCode),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = Color.White,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                            )
                                        }
                                    }

                                    Text(
                                        text = "${current.temperature2m.toInt()}°",
                                        style = MaterialTheme.typography.displaySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        WeatherMetricChip(
                                            icon = Icons.Rounded.Thermostat,
                                            label = "체감 ${current.apparentTemperature.toInt()}°"
                                        )
                                        WeatherMetricChip(
                                            icon = Icons.Rounded.WaterDrop,
                                            label = "습도 ${current.relativeHumidity2m}%"
                                        )
                                        WeatherMetricChip(
                                            icon = Icons.Rounded.Air,
                                            label = "풍속 ${current.windSpeed10m}km/h"
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (daily != null && daily.time.isNotEmpty()) {
                    item {
                        Text(
                            text = "7일 예보 (일정 매칭)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 4.dp)
                        )
                    }
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surface
                        ) {
                            Column {
                                daily.time.indices.forEach { idx ->
                                    val date = daily.time.getOrNull(idx) ?: ""
                                    val code = daily.weatherCode.getOrNull(idx) ?: 0
                                    val maxT = daily.temperature2mMax.getOrNull(idx) ?: 0.0
                                    val minT = daily.temperature2mMin.getOrNull(idx) ?: 0.0
                                    val rainProb = daily.precipitationProbabilityMax.getOrNull(idx) ?: 0

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 13.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1.2f)) {
                                            Text("D${idx + 1} · $date", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                            Text(
                                                wmoCodeToKoreanLabel(code),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = "강수 ${rainProb}%",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (rainProb >= 60) RoseAlert else SkyBlue,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.weight(0.8f)
                                        )
                                        Text(
                                            text = "${minT.toInt()}° / ${maxT.toInt()}°",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    if (idx < daily.time.lastIndex) {
                                        HorizontalDivider(
                                            modifier = Modifier.padding(start = 16.dp),
                                            thickness = 0.5.dp,
                                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            UiState.Idle -> {
                item {
                    Text(
                        text = "도시명을 검색하거나 목적지 날씨 새로고침을 눌러주세요.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun WeatherMetricChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = Color.White.copy(alpha = 0.18f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White)
        }
    }
}

@Composable
fun WatchedFlightsStatusCard(
    flightStatusesState: UiState<List<TrackedFlightStatus>>,
    onRefreshStatuses: () -> Unit,
    onRequestAiFlightIntel: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    RetroPixelCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("watched_flight_status_card"),
        tone = RetroCardTone.IvoryClean,
        cornerRadius = 18.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Flight,
                        contentDescription = "항공편 현황",
                        tint = IosBlue,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "일정 연동 항공편 현황 (지연·결항 모니터링)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                IconButton(
                    onClick = onRefreshStatuses,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "운항 상태 새로고침",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            when (flightStatusesState) {
                is UiState.Loading -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Text("항공편 지연·결항 및 공항 터미널 상태를 조회 중...", style = MaterialTheme.typography.bodySmall)
                    }
                }
                is UiState.Error -> {
                    Text(
                        text = flightStatusesState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                is UiState.Success -> {
                    val statuses = flightStatusesState.data
                    if (statuses.isEmpty()) {
                        Text(
                            text = "등록된 관심 항공편이 없습니다. 아래에서 콜사인을 조회해 저장해 보세요.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        statuses.forEach { st ->
                            val badgeColor = when (st.status) {
                                FlightScheduleStatus.CANCELLED, FlightScheduleStatus.DIVERTED -> RoseAlert
                                FlightScheduleStatus.DELAYED -> AmberGold
                                FlightScheduleStatus.ON_TIME -> TealSeafoam
                                FlightScheduleStatus.TRACKING -> IosBlue
                            }
                            val statusText = when (st.status) {
                                FlightScheduleStatus.CANCELLED -> "결항 경보"
                                FlightScheduleStatus.DELAYED -> "${st.delayMinutes.coerceAtLeast(15)}분 지연"
                                FlightScheduleStatus.DIVERTED -> "회항"
                                FlightScheduleStatus.ON_TIME -> "정상 운항"
                                FlightScheduleStatus.TRACKING -> if (st.isAirborne) "비행 중" else "추적 중"
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = badgeColor.copy(alpha = 0.08f),
                                border = BorderStroke(0.8.dp, badgeColor.copy(alpha = 0.35f))
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${st.callsign} · ${st.routeLabel}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = badgeColor.copy(alpha = 0.16f)
                                        ) {
                                            Text(
                                                text = statusText,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = badgeColor,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                    if (st.statusNote.isNotBlank() || st.gateOrTerminal.isNotBlank()) {
                                        Text(
                                            text = listOfNotNull(
                                                st.gateOrTerminal.takeIf { it.isNotBlank() },
                                                st.statusNote.takeIf { it.isNotBlank() }
                                            ).joinToString(" · "),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (st.isAirborne && st.altitudeMeters != null && st.speedKmh != null) {
                                        Text(
                                            text = "OpenSky 레이더: 고도 ${st.altitudeMeters}m · 속도 ${st.speedKmh}km/h",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = IosBlue
                                        )
                                    }
                                }
                            }
                        }

                        val sources = statuses.flatMap { it.groundingSources }.distinctBy { it.url }
                        if (sources.isNotEmpty()) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(sources, key = { it.url }) { src ->
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                        modifier = Modifier.clickable { openExternalWebUrl(context, src.url) }
                                    ) {
                                        Text(
                                            text = src.title.take(22),
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (onRequestAiFlightIntel != null) {
                            TextButton(
                                onClick = onRequestAiFlightIntel,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("flight_ai_intel_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("AI 운항·결항 상세 브리핑 조회")
                            }
                        }
                    }
                }
                UiState.Idle -> Unit
            }
        }
    }
}

@Composable
fun FlightRadarLiveContent(
    activeTrip: TripEntity?,
    callsignQuery: String,
    onCallsignQueryChange: (String) -> Unit,
    flightStatusesState: UiState<List<TrackedFlightStatus>>,
    flightsState: UiState<LiveAirspaceSnapshot>,
    watchedFlights: List<WatchedFlightEntity>,
    onRefreshStatuses: () -> Unit,
    onRequestAiFlightIntel: (() -> Unit)? = null,
    onScanDestinationAirspace: (Double, Double) -> Unit,
    onSearchFlightCallsign: (String) -> Unit,
    onAddWatchedFlight: (String, String) -> Unit,
    onDeleteWatchedFlight: (Long) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            WatchedFlightsStatusCard(
                flightStatusesState = flightStatusesState,
                onRefreshStatuses = onRefreshStatuses,
                onRequestAiFlightIntel = onRequestAiFlightIntel
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IosSearchField(
                    value = callsignQuery,
                    onValueChange = onCallsignQueryChange,
                    placeholder = "콜사인 (예: KAL703, JAL005)",
                    leadingIcon = Icons.Rounded.Search,
                    imeAction = ImeAction.Search,
                    onDone = { if (callsignQuery.isNotBlank()) onSearchFlightCallsign(callsignQuery) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("flight_callsign_input")
                )
                Button(
                    onClick = { onSearchFlightCallsign(callsignQuery) },
                    enabled = callsignQuery.isNotBlank(),
                    shape = RoundedCornerShape(14.dp),
                    elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp),
                    modifier = Modifier
                        .height(52.dp)
                        .testTag("flight_search_button")
                ) {
                    Text("조회")
                }
            }
        }

        if (activeTrip != null) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onScanDestinationAirspace(activeTrip.latitude, activeTrip.longitude) }
                            .testTag("scan_airspace_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                Icons.Rounded.Radar,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${activeTrip.destinationCity} 주변 공역 스캔",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    if (callsignQuery.isNotBlank()) {
                        TextButton(
                            onClick = {
                                onAddWatchedFlight(callsignQuery, "${activeTrip.destinationCity} 관심편")
                            },
                            modifier = Modifier.testTag("save_watched_flight_button")
                        ) {
                            Text("저장")
                        }
                    }
                }
            }
        }

        if (watchedFlights.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "관심 항공편",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(watchedFlights, key = { it.id }) { watched ->
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.surface
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
                                ) {
                                    Text(
                                        text = "${watched.callsign} · ${watched.routeLabel}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    IconButton(
                                        onClick = {
                                            onCallsignQueryChange(watched.callsign)
                                            onSearchFlightCallsign(watched.callsign)
                                        },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Refresh,
                                            contentDescription = "조회",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteWatchedFlight(watched.id) },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.DeleteOutline,
                                            contentDescription = "삭제",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        when (flightsState) {
            is UiState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator()
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "OpenSky 실시간 항공기 수신 중...",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            is UiState.Error -> {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.errorContainer
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = flightsState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Text(
                                text = "OpenSky 무료 공개 레이더는 과다 요청 시 일시 제한될 수 있습니다.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            }
            is UiState.Success -> {
                val snapshot = flightsState.data
                val timeStr = SimpleDateFormat("HH:mm:ss", Locale.KOREA)
                    .format(Date(snapshot.snapshotTimeEpochSec * 1000L))

                item {
                    Text(
                        text = "OpenSky 실시간 관측 ($timeStr · ${snapshot.flights.size}대)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }

                if (snapshot.flights.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surface
                        ) {
                            Text(
                                text = "일치하는 실시간 항공기가 없습니다. JAL, ANA, KAL 등의 콜사인이나 공역 스캔을 시도해 보세요.",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(18.dp)
                            )
                        }
                    }
                } else {
                    item {
                        val visibleFlights = snapshot.flights.take(25)
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surface
                        ) {
                            Column {
                                visibleFlights.forEachIndexed { idx, flight ->
                                    FlightTelemetryRow(
                                        flight = flight,
                                        onSaveFlight = {
                                            onAddWatchedFlight(flight.callsign, flight.originCountry)
                                        }
                                    )
                                    if (idx < visibleFlights.lastIndex) {
                                        HorizontalDivider(
                                            modifier = Modifier.padding(start = 16.dp),
                                            thickness = 0.5.dp,
                                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            UiState.Idle -> {
                item {
                    Text(
                        text = "콜사인을 조회하거나 목적지 공역을 스캔하세요.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun FlightTelemetryRow(
    flight: LiveFlightState,
    onSaveFlight: () -> Unit
) {
    val statusLabel = if (flight.onGround) "지상" else "비행 중"
    val statusColor = if (flight.onGround) CoralWarm else TealSeafoam
    val climbText = when {
        (flight.verticalRateMps ?: 0.0) > 1.5 -> "상승"
        (flight.verticalRateMps ?: 0.0) < -1.5 -> "하강"
        else -> "순항"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PixelFlightSprite(isFlying = !flight.onGround)
                Column {
                    Text(
                        text = flight.callsign,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${flight.originCountry} · ${flight.icao24}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = statusColor.copy(alpha = 0.12f)
                ) {
                    Text(
                        text = "$statusLabel · $climbText",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                IconButton(
                    onClick = onSaveFlight,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BookmarkAdd,
                        contentDescription = "관심 항공편 저장",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "고도 ${flight.altitudeMetersInt}m",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "속도 ${flight.speedKmh}km/h",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = if (flight.latitude != null && flight.longitude != null) {
                    "%.2f, %.2f".format(flight.latitude, flight.longitude)
                } else {
                    "위치 대기"
                },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
