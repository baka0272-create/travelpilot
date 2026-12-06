package com.travelpilot.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.DirectionsSubway
import androidx.compose.material.icons.rounded.DirectionsTransit
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.travelpilot.app.data.model.AiDisruptionProposal
import com.travelpilot.app.data.model.DetectedDisruption
import com.travelpilot.app.data.model.DisruptionSeverity
import com.travelpilot.app.data.model.DisruptionType
import com.travelpilot.app.data.model.ExchangeRateBundle
import com.travelpilot.app.data.model.FlightScheduleStatus
import com.travelpilot.app.data.model.LocalTransitOverview
import com.travelpilot.app.data.model.TrackedFlightStatus
import com.travelpilot.app.data.remote.wmoCodeToKoreanLabel
import com.travelpilot.app.data.repository.CityWeatherBundle
import com.travelpilot.app.ui.state.UiState
import com.travelpilot.app.ui.theme.AmberGold
import com.travelpilot.app.ui.theme.CoralWarm
import com.travelpilot.app.ui.theme.IosBlue
import com.travelpilot.app.ui.theme.PlumViolet
import com.travelpilot.app.ui.theme.RoseAlert
import com.travelpilot.app.ui.theme.SkyBlue
import com.travelpilot.app.ui.theme.TealSeafoam
import com.travelpilot.app.util.openExternalWebUrl
import com.travelpilot.app.util.openGoogleMapsPlace
import com.travelpilot.app.util.openGoogleMapsTransitDirections
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.math.roundToLong

@Composable
fun DashboardOverviewMatrix(
    weatherState: UiState<CityWeatherBundle>,
    flightStatusesState: UiState<List<TrackedFlightStatus>>,
    transitState: UiState<LocalTransitOverview>,
    exchangeRateState: UiState<ExchangeRateBundle>,
    remainingBudgetKrw: Long,
    onOpenWeatherTab: () -> Unit,
    onOpenFlightTab: () -> Unit,
    onOpenTransitCurrencyTab: () -> Unit,
    modifier: Modifier = Modifier
) {
    val weatherMain: String
    val weatherSub: String
    val weatherAlert: Boolean
    when (weatherState) {
        is UiState.Success -> {
            val cur = weatherState.data.forecast.current
            if (cur != null) {
                weatherMain = "${cur.temperature2m.roundToInt()}° · ${wmoCodeToKoreanLabel(cur.weatherCode)}"
                weatherSub = "습도 ${cur.relativeHumidity2m}% · 풍속 ${cur.windSpeed10m.roundToInt()}km/h"
                weatherAlert = cur.weatherCode >= 51 || cur.windSpeed10m >= 32.0
            } else {
                weatherMain = "예보 확인"
                weatherSub = weatherState.data.cityName
                weatherAlert = false
            }
        }
        is UiState.Loading -> {
            weatherMain = "조회 중..."
            weatherSub = "실시간 기상청 수신"
            weatherAlert = false
        }
        is UiState.Error -> {
            weatherMain = "연결 대기"
            weatherSub = "탭하여 재시도"
            weatherAlert = false
        }
        UiState.Idle -> {
            weatherMain = "불러오기"
            weatherSub = "실시간 기상 대기"
            weatherAlert = false
        }
    }

    val flightMain: String
    val flightSub: String
    val flightAlert: Boolean
    when (flightStatusesState) {
        is UiState.Success -> {
            val list = flightStatusesState.data
            val primary = list.firstOrNull()
            if (primary == null) {
                flightMain = "등록편 없음"
                flightSub = "항공편 조회·저장"
                flightAlert = false
            } else {
                flightMain = when (primary.status) {
                    FlightScheduleStatus.CANCELLED -> "${primary.callsign} 결항"
                    FlightScheduleStatus.DELAYED -> "${primary.callsign} ${primary.delayMinutes}분 지연"
                    FlightScheduleStatus.DIVERTED -> "${primary.callsign} 회항"
                    FlightScheduleStatus.ON_TIME -> "${primary.callsign} 정상"
                    FlightScheduleStatus.TRACKING -> "${primary.callsign} 추적중"
                }
                flightSub = primary.routeLabel.ifBlank { primary.statusNote }
                flightAlert = primary.status in listOf(
                    FlightScheduleStatus.DELAYED,
                    FlightScheduleStatus.CANCELLED,
                    FlightScheduleStatus.DIVERTED
                )
            }
        }
        is UiState.Loading -> {
            flightMain = "조회 중..."
            flightSub = "운항·지연 확인"
            flightAlert = false
        }
        is UiState.Error -> {
            flightMain = "조회 오류"
            flightSub = "탭하여 항공 확인"
            flightAlert = false
        }
        UiState.Idle -> {
            flightMain = "항공 대기"
            flightSub = "운항 상태 확인"
            flightAlert = false
        }
    }

    val transitMain: String
    val transitSub: String
    when (transitState) {
        is UiState.Success -> {
            val tr = transitState.data
            val firstStation = tr.stations.firstOrNull()
            transitMain = if (firstStation != null) "${firstStation.name} (${firstStation.walkMinutes}분)" else tr.liveServiceStatus
            transitSub = "주변 정차역 ${tr.stations.size}곳 · ${tr.liveServiceStatus}"
        }
        is UiState.Loading -> {
            transitMain = "탐색 중..."
            transitSub = "주변 지하철·버스"
        }
        is UiState.Error -> {
            transitMain = "노선 안내"
            transitSub = "탭하여 재조회"
        }
        UiState.Idle -> {
            transitMain = "교통 대기"
            transitSub = "주변 정차역 확인"
        }
    }

    val fxMain: String
    val fxSub: String
    when (exchangeRateState) {
        is UiState.Success -> {
            val fx = exchangeRateState.data
            fxMain = "${fx.unitCount} ${fx.localCurrencyCode} = ${String.format(Locale.KOREA, "%,.0f", fx.krwPerUnitCount)}원"
            val convertedRemain = if (fx.krwPerSingleLocal > 0.0) {
                (remainingBudgetKrw / fx.krwPerSingleLocal).roundToLong()
            } else 0L
            val numFmt = NumberFormat.getNumberInstance(Locale.KOREA).format(convertedRemain)
            fxSub = "잔여 ≈ ${fx.localCurrencySymbol}$numFmt"
        }
        is UiState.Loading -> {
            fxMain = "환율 조회 중"
            fxSub = "실시간 시세 반영"
        }
        is UiState.Error -> {
            fxMain = "환율 대기"
            fxSub = "탭하여 새로고침"
        }
        UiState.Idle -> {
            fxMain = "환율 확인"
            fxSub = "실시간 고시 대기"
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("dashboard_overview_matrix"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            DashboardKpiTile(
                icon = Icons.Rounded.WbSunny,
                label = "실시간 날씨",
                value = weatherMain,
                caption = weatherSub,
                accentColor = if (weatherAlert) RoseAlert else SkyBlue,
                isAlert = weatherAlert,
                onClick = onOpenWeatherTab,
                modifier = Modifier
                    .weight(1f)
                    .testTag("kpi_tile_weather")
            )
            DashboardKpiTile(
                icon = Icons.Rounded.Flight,
                label = "항공편 현황",
                value = flightMain,
                caption = flightSub,
                accentColor = if (flightAlert) RoseAlert else TealSeafoam,
                isAlert = flightAlert,
                onClick = onOpenFlightTab,
                modifier = Modifier
                    .weight(1f)
                    .testTag("kpi_tile_flight")
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            DashboardKpiTile(
                icon = Icons.Rounded.DirectionsSubway,
                label = "현지 대중교통",
                value = transitMain,
                caption = transitSub,
                accentColor = IosBlue,
                isAlert = false,
                onClick = onOpenTransitCurrencyTab,
                modifier = Modifier
                    .weight(1f)
                    .testTag("kpi_tile_transit")
            )
            DashboardKpiTile(
                icon = Icons.Rounded.CurrencyExchange,
                label = "실시간 환율",
                value = fxMain,
                caption = fxSub,
                accentColor = PlumViolet,
                isAlert = false,
                onClick = onOpenTransitCurrencyTab,
                modifier = Modifier
                    .weight(1f)
                    .testTag("kpi_tile_exchange")
            )
        }
    }
}

@Composable
private fun DashboardKpiTile(
    icon: ImageVector,
    label: String,
    value: String,
    caption: String,
    accentColor: Color,
    isAlert: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .heightIn(min = 96.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = if (isAlert) accentColor.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (isAlert) 1.2.dp else 0.7.dp,
            color = if (isAlert) accentColor.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = accentColor,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = if (isAlert) accentColor else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = caption,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun AiDisruptionAlertAndProposalCard(
    cityName: String,
    disruption: DetectedDisruption,
    proposalState: UiState<AiDisruptionProposal>,
    onApplyProposal: (AiDisruptionProposal) -> Unit,
    onRegenerateProposal: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    if (disruption.type == DisruptionType.NONE) {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .testTag("ai_disruption_card"),
            shape = RoundedCornerShape(18.dp),
            color = TealSeafoam.copy(alpha = 0.09f),
            border = BorderStroke(1.dp, TealSeafoam.copy(alpha = 0.35f))
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.VerifiedUser,
                    contentDescription = "정상 상태",
                    tint = TealSeafoam,
                    modifier = Modifier.size(22.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = disruption.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "악천후나 항공편 지연·결항 발생 시 AI가 즉시 대체 교통·실내 일정을 자동 제안합니다.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        return
    }

    val alertAccent = if (disruption.severity == DisruptionSeverity.CRITICAL) RoseAlert else AmberGold

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("ai_disruption_card"),
        shape = RoundedCornerShape(20.dp),
        color = alertAccent.copy(alpha = 0.08f),
        border = BorderStroke(1.2.dp, alertAccent.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = "돌발상황 경보",
                        tint = alertAccent,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = disruption.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (disruption.isSimulated) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = AmberGold.copy(alpha = 0.22f)
                    ) {
                        Text(
                            text = "시뮬레이션",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF9A5800),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Text(
                text = disruption.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (disruption.affectedStopNames.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "영향 예상 일정",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = alertAccent
                        )
                        disruption.affectedStopNames.forEach { stopLabel ->
                            Text(
                                text = "• $stopLabel",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            when (proposalState) {
                is UiState.Loading -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text(
                            text = "AI가 대체 교통편 및 실내·순연 일정을 자동 계산하는 중...",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
                is UiState.Error -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = proposalState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onRegenerateProposal) {
                            Text("다시 제안")
                        }
                    }
                }
                is UiState.Success -> {
                    val proposal = proposalState.data
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = IosBlue,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = proposal.headline,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = IosBlue
                                )
                            }

                            Text(
                                text = proposal.situationSummary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            if (proposal.alternativeTransports.isNotEmpty()) {
                                Text(
                                    text = "대체 이동 수단 추천",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                proposal.alternativeTransports.forEach { tr ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                openGoogleMapsTransitDirections(context, "$cityName ${tr.routeTitle}")
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Text(
                                                    text = "[${tr.mode}] ${tr.routeTitle}",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                Text(
                                                    text = "${tr.durationText} · 약 ${formatKrw(tr.estimatedCostKrw)} · ${tr.reason}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Icon(
                                                imageVector = Icons.Rounded.Map,
                                                contentDescription = "대중교통 길찾기",
                                                tint = IosBlue,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            if (proposal.replacementStops.isNotEmpty()) {
                                Text(
                                    text = "대체 일정 추천",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                proposal.replacementStops.forEach { stop ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                openGoogleMapsPlace(
                                                    context = context,
                                                    city = cityName,
                                                    placeName = stop.placeName,
                                                    latitude = stop.latitude,
                                                    longitude = stop.longitude
                                                )
                                            }
                                            .padding(vertical = 4.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        CategoryPill(category = stop.category)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "D${stop.dayNumber} ${stop.timeSlot} · ${stop.title}",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = "${stop.placeName} · ${stop.reason}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = { onApplyProposal(proposal) },
                                    enabled = !proposal.isApplied && proposal.replacementStops.isNotEmpty(),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("apply_disruption_proposal_button")
                                ) {
                                    if (proposal.isApplied) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("내 일정에 반영됨")
                                    } else {
                                        Text("대체 일정 자동 반영")
                                    }
                                }
                                TextButton(
                                    onClick = onRegenerateProposal,
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("다른 대안")
                                }
                            }
                        }
                    }
                }
                UiState.Idle -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "무료 AI 할당량을 아끼기 위해 돌발 감지 시 자동으로 호출하지 않아요. 필요할 때 아래 버튼을 눌러 AI 대안을 생성하세요.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = onRegenerateProposal,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("disruption_request_ai_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("AI 대체 교통·일정 제안받기")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExchangeRateCard(
    exchangeRateState: UiState<ExchangeRateBundle>,
    remainingBudgetKrw: Long,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    var localAmountInput by remember { mutableStateOf("1000") }

    RetroPixelCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("live_exchange_card"),
        tone = RetroCardTone.IvoryClean,
        cornerRadius = 18.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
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
                        imageVector = Icons.Rounded.CurrencyExchange,
                        contentDescription = "실시간 환율",
                        tint = PlumViolet,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "실시간 환율 · 현지 예산 계산기",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        if (exchangeRateState is UiState.Success) {
                            Text(
                                text = "${exchangeRateState.data.providerLabel} · ${exchangeRateState.data.updatedLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "환율 새로고침",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            when (exchangeRateState) {
                is UiState.Loading -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Text("실시간 환율 시세를 수신 중...", style = MaterialTheme.typography.bodySmall)
                    }
                }
                is UiState.Error -> {
                    Text(
                        text = exchangeRateState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                is UiState.Success -> {
                    val fx = exchangeRateState.data
                    val numFormat = NumberFormat.getNumberInstance(Locale.KOREA)
                    val remainingLocal = if (fx.krwPerSingleLocal > 0.0) {
                        (remainingBudgetKrw / fx.krwPerSingleLocal).roundToLong()
                    } else 0L

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = PlumViolet.copy(alpha = 0.09f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "${fx.localCurrencyName} (${fx.localCurrencyCode})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PlumViolet,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${fx.unitCount} ${fx.localCurrencyCode} = ${String.format(Locale.KOREA, "%,.1f", fx.krwPerUnitCount)}원",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "내 잔여 예산 환산",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${fx.localCurrencySymbol}${numFormat.format(remainingLocal)}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = IosBlue
                                )
                            }
                        }
                    }

                    val inputVal = localAmountInput.toDoubleOrNull() ?: 0.0
                    val convertedKrw = (inputVal * fx.krwPerSingleLocal).roundToLong()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = localAmountInput,
                            onValueChange = { raw ->
                                if (raw.length <= 9 && raw.all { it.isDigit() || it == '.' }) {
                                    localAmountInput = raw
                                }
                            },
                            label = { Text("${fx.localCurrencyCode} 금액") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("exchange_amount_input")
                        )
                        Icon(
                            imageVector = Icons.Rounded.SwapHoriz,
                            contentDescription = "원화 환산",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                Text(
                                    text = "원화 (KRW)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = formatKrw(convertedKrw),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    val presets = if (fx.unitCount >= 100) {
                        listOf("1000", "3000", "5000", "10000")
                    } else {
                        listOf("10", "50", "100", "500")
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        presets.forEach { preset ->
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                modifier = Modifier.clickable { localAmountInput = preset }
                            ) {
                                Text(
                                    text = "${fx.localCurrencySymbol}$preset",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    if (fx.majorRates.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(fx.majorRates, key = { it.code }) { rate ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                ) {
                                    Text(
                                        text = "${rate.code} ${rate.unitCount} = ${String.format(Locale.KOREA, "%,.0f", rate.krwPerUnitCount)}원",
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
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
fun PublicTransitCard(
    cityName: String,
    transitState: UiState<LocalTransitOverview>,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    RetroPixelCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("live_transit_card"),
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
                        imageVector = Icons.Rounded.DirectionsTransit,
                        contentDescription = "현지 대중교통",
                        tint = IosBlue,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "$cityName 현지 대중교통 & 주변 역",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        if (transitState is UiState.Success) {
                            Text(
                                text = transitState.data.liveServiceStatus,
                                style = MaterialTheme.typography.labelSmall,
                                color = TealSeafoam,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "대중교통 새로고침",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            when (transitState) {
                is UiState.Loading -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Text("일정 주변 지하철·공항철도 정차역을 탐색 중...", style = MaterialTheme.typography.bodySmall)
                    }
                }
                is UiState.Error -> {
                    Text(
                        text = transitState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                is UiState.Success -> {
                    val data = transitState.data
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = IosBlue.copy(alpha = 0.08f)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "공항 연결: ${data.airportExpressSummary}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "교통카드: ${data.icCardTip}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (data.liveServiceNote.isNotBlank()) {
                                Text(
                                    text = "운행 상태: ${data.liveServiceNote}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = IosBlue
                                )
                            }
                        }
                    }

                    if (data.stations.isNotEmpty()) {
                        data.stations.take(6).forEachIndexed { idx, station ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        openGoogleMapsTransitDirections(
                                            context = context,
                                            destinationQuery = "$cityName ${station.name}",
                                            latitude = station.latitude,
                                            longitude = station.longitude
                                        )
                                    }
                                    .padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${station.name} · ${station.transitType}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${station.lineLabel} · 도보 약 ${station.walkMinutes}분 (${String.format(Locale.US, "%.1f", station.distanceKm)}km)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = IosBlue.copy(alpha = 0.12f)
                                ) {
                                    Text(
                                        text = "길찾기",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = IosBlue,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                            if (idx < data.stations.take(6).lastIndex) {
                                HorizontalDivider(
                                    thickness = 0.5.dp,
                                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                                )
                            }
                        }
                    }

                    AnimatedVisibility(visible = data.groundingSources.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(data.groundingSources, key = { it.url }) { src ->
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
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
                }
                UiState.Idle -> Unit
            }
        }
    }
}
