package com.travelpilot.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FlightTakeoff
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Wallet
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.travelpilot.app.R
import com.travelpilot.app.data.local.ItineraryItemEntity
import com.travelpilot.app.data.local.TripEntity
import com.travelpilot.app.data.model.AssociatedPlaceRecommendation
import com.travelpilot.app.data.model.DetectedDisruption
import com.travelpilot.app.data.model.DisruptionSeverity
import com.travelpilot.app.data.model.DisruptionType
import com.travelpilot.app.data.model.ExchangeRateBundle
import com.travelpilot.app.data.model.FlightScheduleStatus
import com.travelpilot.app.data.model.LocalTransitOverview
import com.travelpilot.app.data.model.PlaceAssociationBundle
import com.travelpilot.app.data.model.TrackedFlightStatus
import com.travelpilot.app.data.remote.wmoCodeToKoreanLabel
import com.travelpilot.app.data.repository.AiCompleteTripDraft
import com.travelpilot.app.data.repository.CityWeatherBundle
import com.travelpilot.app.data.repository.DestinationOverview
import com.travelpilot.app.data.repository.DiscoveredPlace
import com.travelpilot.app.data.repository.TripContextSnapshot
import com.travelpilot.app.ui.components.DestinationOverviewBox
import com.travelpilot.app.ui.components.FirebaseSampleAiNoticeBanner
import com.travelpilot.app.ui.components.IosSearchField
import com.travelpilot.app.ui.components.OpenPlacesDiscoveryCard
import com.travelpilot.app.ui.components.PixelHeroAtmosphereOverlay
import com.travelpilot.app.ui.components.PixelPilotPortrait
import com.travelpilot.app.ui.components.PixelPlaneLoadingRow
import com.travelpilot.app.ui.components.PixelSkyLight
import com.travelpilot.app.ui.components.PixelWeatherSkyCanvas
import com.travelpilot.app.ui.components.RetroButtonTone
import com.travelpilot.app.ui.components.RetroCardTone
import com.travelpilot.app.ui.components.RetroPixelButton
import com.travelpilot.app.ui.components.RetroPixelCard
import com.travelpilot.app.ui.components.RetroPixelDottedDivider
import com.travelpilot.app.ui.components.bannerDrawableForKey
import com.travelpilot.app.ui.components.formatKrw
import com.travelpilot.app.ui.components.retroDotTexture
import com.travelpilot.app.ui.state.AiChatMessage
import com.travelpilot.app.ui.state.UiState
import com.travelpilot.app.ui.theme.AmberGold
import com.travelpilot.app.ui.theme.IosBlue
import com.travelpilot.app.ui.theme.PlumViolet
import com.travelpilot.app.ui.theme.RoseAlert
import com.travelpilot.app.ui.theme.SkyBlue
import com.travelpilot.app.ui.theme.TealSeafoam
import androidx.compose.material.icons.rounded.WarningAmber
import java.util.Locale

private data class OneTapPreset(
    val chipLabel: String,
    val prompt: String,
    val style: String
)

private val oneTapPresets = listOf(
    OneTapPreset("🇯🇵 도쿄 3박4일", "도쿄 3박4일 150만원 미식", "미식 & 로컬"),
    OneTapPreset("🇯🇵 오사카 2박3일", "오사카 2박3일 110만원 먹방", "미식 & 로컬"),
    OneTapPreset("🇫🇷 파리 4박5일", "파리 4박5일 280만원 감성", "아트 & 감성"),
    OneTapPreset("🇹🇭 방콕 3박4일", "방콕 3박4일 130만원 힐링", "힐링 & 자연"),
    OneTapPreset("🇰🇷 제주 2박3일", "제주 2박3일 75만원 힐링", "힐링 & 자연"),
    OneTapPreset("🇰🇷 서울 1박2일", "서울 1박2일 50만원 쇼핑", "쇼핑 & 야경")
)

@Composable
fun AgentScreen(
    allTrips: List<TripEntity>,
    activeTrip: TripEntity?,
    itineraryItems: List<ItineraryItemEntity>,
    spentKrw: Long,
    weatherState: UiState<CityWeatherBundle>,
    openPlacesState: UiState<List<DiscoveredPlace>>,
    watchedFlightCount: Int,
    messages: List<AiChatMessage>,
    isChatBusy: Boolean,
    oneTapPlanState: UiState<AiCompleteTripDraft>,
    onSelectTrip: (Long) -> Unit,
    onOpenNewTripDialog: () -> Unit,
    onOneTapGenerate: (prompt: String, style: String?) -> Unit,
    onClearOneTapStatus: () -> Unit,
    onSendPrompt: (String, TripContextSnapshot) -> Unit,
    onRefreshWeather: (city: String, country: String, lat: Double, lon: Double) -> Unit,
    onRefreshOpenPlaces: () -> Unit,
    onAddOpenPlaceToItinerary: (DiscoveredPlace) -> Unit,
    onNavigateToLive: () -> Unit,
    onNavigateToItinerary: () -> Unit,
    modifier: Modifier = Modifier,
    destinationOverview: DestinationOverview? = null,
    onDiscoverGoogleSnsHotspots: () -> Unit = {},
    onOpenPixelWalk: () -> Unit = {},
    flightStatusesState: UiState<List<TrackedFlightStatus>> = UiState.Idle,
    transitState: UiState<LocalTransitOverview> = UiState.Idle,
    exchangeRateState: UiState<ExchangeRateBundle> = UiState.Idle,
    detectedDisruption: DetectedDisruption = DetectedDisruption(),
    placeSearchQuery: String = "",
    inlineAssociationPreview: UiState<PlaceAssociationBundle> = UiState.Idle,
    onPlaceSearchQueryChange: (String) -> Unit = {},
    onSearchPlaceAssociations: (String) -> Unit = {},
    onOpenPlaceAssociationSheet: (DiscoveredPlace) -> Unit = {},
    onAddAssociatedPlace: (anchorPlaceName: String, AssociatedPlaceRecommendation) -> Unit = { _, _ -> },
    onSignOut: (() -> Unit)? = null,
    onRequestSignIn: (() -> Unit)? = null
) {
    var oneTapPrompt by remember { mutableStateOf("") }
    var chatPrompt by remember { mutableStateOf("") }
    var showConciergeChat by remember { mutableStateOf(false) }
    val keyboardController = LocalSoftwareKeyboardController.current

    val weatherSummary = when (weatherState) {
        is UiState.Success -> {
            val current = weatherState.data.forecast.current
            if (current != null) {
                "${current.temperature2m.toInt()}° · ${wmoCodeToKoreanLabel(current.weatherCode)}"
            } else {
                "날씨 확인"
            }
        }
        is UiState.Loading -> "조회 중"
        is UiState.Error -> "오프라인"
        UiState.Idle -> "날씨"
    }

    val tripContext = TripContextSnapshot(
        tripTitle = activeTrip?.title ?: "내 여행",
        destinationCity = activeTrip?.destinationCity ?: "도쿄",
        totalDays = activeTrip?.totalDays ?: 3,
        totalBudgetKrw = activeTrip?.totalBudgetKrw ?: 1_000_000L,
        spentKrw = spentKrw,
        itineraryCount = itineraryItems.size,
        currentWeatherSummary = weatherSummary,
        baseLatitude = activeTrip?.latitude ?: 35.6762,
        baseLongitude = activeTrip?.longitude ?: 139.6503
    )

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("agent_lazy_list"),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // iOS Large Title Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PixelPilotPortrait(
                        isTalking = oneTapPlanState is UiState.Loading || isChatBusy,
                        size = 48.dp
                    )
                    Column {
                        Text(
                            text = "트래블파일럿",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "원하는 여행을 한 줄로 말하거나 탭하세요",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (onSignOut != null) {
                        IconButton(
                            onClick = onSignOut,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("agent_sign_out_button")
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.Logout,
                                        contentDescription = "Google 로그아웃",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    } else if (onRequestSignIn != null) {
                        IconButton(
                            onClick = onRequestSignIn,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("agent_sign_in_button")
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.Login,
                                        contentDescription = "Google 로그인 (선택)",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                    IconButton(
                        onClick = onOpenNewTripDialog,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("agent_new_trip_button")
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Rounded.Add,
                                    contentDescription = "직접 여행 만들기",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Retro 6-bit Pixel Parchment Card + Tactile Pixel CTA for 1-Tap Generation
        item {
            RetroPixelCard(
                modifier = Modifier.fillMaxWidth(),
                tone = RetroCardTone.Parchment,
                cornerRadius = 16.dp
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    IosSearchField(
                        value = oneTapPrompt,
                        onValueChange = { oneTapPrompt = it },
                        placeholder = "도쿄 3박4일 150만원 미식",
                        leadingIcon = Icons.Rounded.Search,
                        imeAction = ImeAction.Done,
                        onDone = {
                            keyboardController?.hide()
                            onOneTapGenerate(oneTapPrompt.ifBlank { "도쿄 3박4일 150만원 미식" }, null)
                        },
                        modifier = Modifier.testTag("one_tap_prompt_input")
                    )

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(oneTapPresets) { preset ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier
                                    .retroDotTexture(dotAlpha = 0.04f, edgeDotAlpha = 0.1f, step = 6.dp)
                                    .clickable(enabled = oneTapPlanState !is UiState.Loading) {
                                        oneTapPrompt = preset.prompt
                                        onOneTapGenerate(preset.prompt, preset.style)
                                    }
                                    .testTag("preset_${preset.prompt}")
                            ) {
                                Text(
                                    text = preset.chipLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }

                    RetroPixelButton(
                        onClick = {
                            keyboardController?.hide()
                            onOneTapGenerate(oneTapPrompt.ifBlank { "도쿄 3박4일 150만원 미식" }, null)
                        },
                        enabled = oneTapPlanState !is UiState.Loading,
                        tone = RetroButtonTone.Cobalt,
                        cornerRadius = 12.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("one_tap_generate_button")
                    ) {
                        if (oneTapPlanState is UiState.Loading) {
                            PixelPlaneLoadingRow(label = "여행 플랜 생성 중...")
                        } else {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (oneTapPrompt.isBlank()) "딸깍! 도쿄 추천 여행 생성" else "딸깍! 맞춤 여행 생성",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    AnimatedVisibility(visible = oneTapPlanState is UiState.Success || oneTapPlanState is UiState.Error) {
                        when (oneTapPlanState) {
                            is UiState.Success -> {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = TealSeafoam.copy(alpha = 0.14f)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                onClearOneTapStatus()
                                                onNavigateToItinerary()
                                            }
                                            .padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.CheckCircle,
                                                contentDescription = null,
                                                tint = TealSeafoam,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "${oneTapPlanState.data.title} 준비 완료",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = "일정 ${oneTapPlanState.data.stops.size}곳 · 지도 · 예산 세팅됨",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            TextButton(
                                                onClick = {
                                                    onClearOneTapStatus()
                                                    onNavigateToItinerary()
                                                },
                                                modifier = Modifier.testTag("open_generated_itinerary_button")
                                            ) {
                                                Text("보기")
                                            }
                                        }
                                        oneTapPlanState.data.destinationOverview?.let { overview ->
                                            DestinationOverviewBox(
                                                overview = overview,
                                                modifier = Modifier.testTag("one_tap_destination_overview")
                                            )
                                        }
                                    }
                                }
                            }
                            is UiState.Error -> {
                                Text(
                                    text = oneTapPlanState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            else -> Unit
                        }
                    }
                }
            }
        }

        // Trip Switcher Pills
        if (allTrips.size > 1) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(allTrips, key = { it.id }) { trip ->
                        val selected = trip.id == activeTrip?.id
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                            modifier = Modifier.clickable { onSelectTrip(trip.id) }
                        ) {
                            Text(
                                text = "${trip.destinationCity} ${trip.totalDays}일",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        // Selected Destination Current Weather Card
        item {
            val targetCity = activeTrip?.destinationCity ?: "도쿄"
            val targetCountry = activeTrip?.country ?: "일본"
            val targetLat = activeTrip?.latitude ?: 35.6762
            val targetLon = activeTrip?.longitude ?: 139.6503
            DestinationWeatherCard(
                destinationCity = targetCity,
                countryLabel = targetCountry,
                weatherState = weatherState,
                onRefresh = {
                    onRefreshWeather(targetCity, targetCountry, targetLat, targetLon)
                },
                onOpenDetails = onNavigateToLive
            )
        }

        // Integrated Live Control Tower Strip (Flights, Local Transit, Exchange Rate) + Auto Disruption Banner
        item {
            HomeLiveDashboardStrip(
                flightStatusesState = flightStatusesState,
                transitState = transitState,
                exchangeRateState = exchangeRateState,
                detectedDisruption = detectedDisruption,
                onOpenDashboard = onNavigateToLive
            )
        }

        // Retro Pixel Japan Virtual Walk Mode Entry Button
        item {
            RetroPixelButton(
                onClick = onOpenPixelWalk,
                tone = RetroButtonTone.Wood,
                cornerRadius = 14.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pixel_japan_walk_entry_button")
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "🕹️ 가상 일본 산책 (6비트 + 3D)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "64색 3D 디오라마 · 료칸·온천·이자카야·공항·호텔·식당 예절 체험",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.88f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = Color.White
                )
            }
        }

        // Retro Pixel Framed Active Trip Card
        if (activeTrip != null) {
            item {
                RetroPixelCard(
                    modifier = Modifier.fillMaxWidth(),
                    tone = RetroCardTone.IvoryClean,
                    cornerRadius = 18.dp
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(186.dp)
                        ) {
                            Image(
                                painter = painterResource(id = bannerDrawableForKey(activeTrip.bannerKey)),
                                contentDescription = "${activeTrip.destinationCity} 배너",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                Color.Transparent,
                                                Color(0xFF18304B).copy(alpha = 0.56f)
                                            )
                                        )
                                    )
                            )
                            PixelHeroAtmosphereOverlay(modifier = Modifier.fillMaxSize())
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = Color.White.copy(alpha = 0.92f),
                                        modifier = Modifier.clickable(onClick = onNavigateToLive)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                Icons.Rounded.Cloud,
                                                contentDescription = "날씨",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text(
                                                text = "${activeTrip.destinationCity} $weatherSummary",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = Color.White.copy(alpha = 0.92f)
                                    ) {
                                        Text(
                                            text = "${activeTrip.totalDays}일",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = activeTrip.title,
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        CleanGlassMetric(
                                            icon = Icons.Rounded.Wallet,
                                            text = "잔여 ${formatKrw((activeTrip.totalBudgetKrw - spentKrw).coerceAtLeast(0L))}",
                                            onClick = onNavigateToItinerary
                                        )
                                        CleanGlassMetric(
                                            icon = Icons.Rounded.FlightTakeoff,
                                            text = "항공 ${watchedFlightCount}편",
                                            onClick = onNavigateToLive
                                        )
                                    }
                                }
                            }
                        }

                        // Inset Preview Rows with Hairline Dividers
                        val previewStops = itineraryItems.take(3)
                        if (previewStops.isNotEmpty()) {
                            Column(modifier = Modifier.padding(top = 6.dp)) {
                                previewStops.forEachIndexed { idx, stop ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable(onClick = onNavigateToItinerary)
                                            .padding(horizontal = 18.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Text(
                                            text = "D${stop.dayNumber} · ${stop.timeSlot}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = stop.title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (idx < previewStops.lastIndex) {
                                        HorizontalDivider(
                                            modifier = Modifier.padding(start = 18.dp),
                                            thickness = 0.5.dp,
                                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                                        )
                                    }
                                }
                            }
                        }

                        RetroPixelDottedDivider(
                            modifier = Modifier.padding(horizontal = 18.dp)
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onNavigateToItinerary)
                                .padding(horizontal = 18.dp, vertical = 14.dp)
                                .testTag("home_open_itinerary_map_button"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "전체 일정 및 지도 동선 보기 (${itineraryItems.size}곳)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        // Real OpenStreetMap & Wikipedia Spot Discovery + Instagram / X Search Card
        item {
            OpenPlacesDiscoveryCard(
                destinationCity = activeTrip?.destinationCity ?: "도쿄",
                openPlacesState = openPlacesState,
                destinationOverview = destinationOverview,
                onRefresh = onRefreshOpenPlaces,
                onDiscoverGoogleSnsHotspots = onDiscoverGoogleSnsHotspots,
                onAddPlaceToItinerary = { place ->
                    onAddOpenPlaceToItinerary(place)
                    onNavigateToItinerary()
                },
                placeSearchQuery = placeSearchQuery,
                inlineAssociationPreview = inlineAssociationPreview,
                onPlaceSearchQueryChange = onPlaceSearchQueryChange,
                onSearchPlaceAssociations = onSearchPlaceAssociations,
                onOpenPlaceAssociationSheet = onOpenPlaceAssociationSheet,
                onAddAssociatedPlace = onAddAssociatedPlace
            )
        }

        // Discreet Retro Pixel AI Quick Ask Card
        item {
            RetroPixelCard(
                modifier = Modifier.fillMaxWidth(),
                tone = RetroCardTone.IvoryClean,
                cornerRadius = 16.dp
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showConciergeChat = !showConciergeChat },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            PixelPilotPortrait(
                                isTalking = isChatBusy,
                                size = 36.dp
                            )
                            Text(
                                text = "AI 빠른 수정 · 질문",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Icon(
                            imageVector = if (showConciergeChat) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = if (showConciergeChat) "접기" else "펼치기",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    val quickPrompts = listOf("비 올 때 실내 변경", "예산 절약 팁", "항공편 체크")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(quickPrompts) { quick ->
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier.clickable {
                                    showConciergeChat = true
                                    onSendPrompt(quick, tripContext)
                                }
                            ) {
                                Text(
                                    text = quick,
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }

                    AnimatedVisibility(visible = showConciergeChat) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            messages.takeLast(3).forEach { msg ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = if (msg.isUser) Arrangement.End else Arrangement.Start
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = if (msg.isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                        modifier = Modifier.fillMaxWidth(0.9f)
                                    ) {
                                        Text(
                                            text = msg.text,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (msg.isUser) Color.White else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(12.dp)
                                        )
                                    }
                                }
                            }
                            if (isChatBusy) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    Text("작성 중...", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                IosSearchField(
                                    value = chatPrompt,
                                    onValueChange = { chatPrompt = it },
                                    placeholder = "질문 입력...",
                                    imeAction = ImeAction.Send,
                                    onDone = {
                                        if (chatPrompt.isNotBlank() && !isChatBusy) {
                                            val text = chatPrompt
                                            chatPrompt = ""
                                            onSendPrompt(text, tripContext)
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("ai_chat_input")
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary
                                ) {
                                    IconButton(
                                        onClick = {
                                            if (chatPrompt.isNotBlank()) {
                                                val text = chatPrompt
                                                chatPrompt = ""
                                                onSendPrompt(text, tripContext)
                                            }
                                        },
                                        enabled = chatPrompt.isNotBlank() && !isChatBusy,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("ai_chat_send_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.Send,
                                            contentDescription = "전송",
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Discreet Sample Notice at Bottom
        item {
            FirebaseSampleAiNoticeBanner()
        }
    }
}

@Composable
private fun CleanGlassMetric(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = Color.White.copy(alpha = 0.2f),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun DestinationWeatherCard(
    destinationCity: String,
    countryLabel: String,
    weatherState: UiState<CityWeatherBundle>,
    onRefresh: () -> Unit,
    onOpenDetails: () -> Unit
) {
    val currentWeather = (weatherState as? UiState.Success)?.data?.forecast?.current
    val dailyWeather = (weatherState as? UiState.Success)?.data?.forecast?.daily
    val wmoCode = currentWeather?.weatherCode ?: 0
    val isRainyOrStormy = wmoCode in 51..67 || wmoCode in 80..99

    val gradientColors = if (isRainyOrStormy) {
        listOf(Color(0xFF4B7BEC), Color(0xFF70A1FF))
    } else {
        listOf(IosBlue, SkyBlue, PixelSkyLight)
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenDetails)
            .testTag("home_weather_card"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.primary
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(colors = gradientColors))
                .retroDotTexture(
                    dotColor = Color.White,
                    dotAlpha = 0.05f,
                    edgeDotAlpha = 0.14f,
                    dotSize = 2.dp,
                    step = 8.dp
                )
        ) {
            PixelWeatherSkyCanvas(
                wmoCode = wmoCode,
                modifier = Modifier.matchParentSize()
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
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
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(
                                text = "$destinationCity 현재 날씨",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val subtitle = when (weatherState) {
                                is UiState.Success -> {
                                    val tz = weatherState.data.forecast.timezoneAbbreviation
                                    if (tz.isNotBlank()) "${weatherState.data.countryLabel} · $tz" else weatherState.data.countryLabel
                                }
                                else -> countryLabel
                            }
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (currentWeather != null) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color.White.copy(alpha = 0.24f)
                            ) {
                                Text(
                                    text = wmoCodeToKoreanLabel(currentWeather.weatherCode),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = onRefresh,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("home_weather_refresh_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "$destinationCity 날씨 새로고침",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                when (weatherState) {
                    is UiState.Success -> {
                        if (currentWeather != null) {
                            val todayMax = dailyWeather?.temperature2mMax?.firstOrNull()
                            val todayMin = dailyWeather?.temperature2mMin?.firstOrNull()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${currentWeather.temperature2m.toInt()}°",
                                    style = MaterialTheme.typography.displaySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Column(horizontalAlignment = Alignment.End) {
                                    if (todayMax != null && todayMin != null) {
                                        Text(
                                            text = "최고 ${todayMax.toInt()}° · 최저 ${todayMin.toInt()}°",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White
                                        )
                                    }
                                    Text(
                                        text = "주간 예보 보기 ›",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.88f)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CleanGlassMetric(
                                    icon = Icons.Rounded.Thermostat,
                                    text = "체감 ${currentWeather.apparentTemperature.toInt()}°",
                                    onClick = onOpenDetails
                                )
                                CleanGlassMetric(
                                    icon = Icons.Rounded.WaterDrop,
                                    text = "습도 ${currentWeather.relativeHumidity2m}%",
                                    onClick = onOpenDetails
                                )
                                CleanGlassMetric(
                                    icon = Icons.Rounded.Air,
                                    text = "${currentWeather.windSpeed10m}km/h",
                                    onClick = onOpenDetails
                                )
                            }
                        } else {
                            Text(
                                text = "현재 기상 상세 데이터가 비어 있습니다.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                        }
                    }
                    is UiState.Loading -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "$destinationCity 실시간 날씨를 불러오는 중...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White
                            )
                        }
                    }
                    is UiState.Error -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "날씨 정보를 불러오지 못했습니다.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.95f),
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color.White.copy(alpha = 0.25f),
                                modifier = Modifier.clickable(onClick = onRefresh)
                            ) {
                                Text(
                                    text = "다시 시도",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                    UiState.Idle -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "선택한 여행지 날씨를 확인할 수 있습니다.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color.White.copy(alpha = 0.25f),
                                modifier = Modifier.clickable(onClick = onRefresh)
                            ) {
                                Text(
                                    text = "불러오기",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeLiveDashboardStrip(
    flightStatusesState: UiState<List<TrackedFlightStatus>>,
    transitState: UiState<LocalTransitOverview>,
    exchangeRateState: UiState<ExchangeRateBundle>,
    detectedDisruption: DetectedDisruption,
    onOpenDashboard: () -> Unit
) {
    val flightLabel = when (flightStatusesState) {
        is UiState.Success -> {
            val primary = flightStatusesState.data.firstOrNull()
            when {
                primary == null -> "항공 대기"
                primary.status == FlightScheduleStatus.CANCELLED -> "${primary.callsign} 결항"
                primary.status == FlightScheduleStatus.DELAYED -> "${primary.callsign} 지연"
                primary.status == FlightScheduleStatus.ON_TIME -> "${primary.callsign} 정상"
                else -> "${primary.callsign} 감시중"
            }
        }
        is UiState.Loading -> "항공 조회중"
        else -> "항공 확인"
    }
    val transitLabel = when (transitState) {
        is UiState.Success -> transitState.data.stations.firstOrNull()?.let { "${it.name} ${it.walkMinutes}분" }
            ?: transitState.data.liveServiceStatus
        is UiState.Loading -> "대중교통 조회"
        else -> "주변 교통"
    }
    val fxLabel = when (exchangeRateState) {
        is UiState.Success -> {
            val fx = exchangeRateState.data
            "${fx.unitCount}${fx.localCurrencyCode}=${String.format(Locale.KOREA, "%,.0f", fx.krwPerUnitCount)}원"
        }
        is UiState.Loading -> "환율 조회"
        else -> "실시간 환율"
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (detectedDisruption.type != DisruptionType.NONE) {
            val alertColor = if (detectedDisruption.severity == DisruptionSeverity.CRITICAL) RoseAlert else AmberGold
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = alertColor.copy(alpha = 0.12f),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenDashboard)
                    .testTag("home_disruption_alert_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = "돌발상황 경보",
                        tint = alertColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = detectedDisruption.title,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = alertColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "AI 대체 이동수단·일정 제안을 확인하고 바로 반영하세요 ›",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        RetroPixelCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("home_live_dashboard_strip"),
            tone = RetroCardTone.IvoryClean,
            cornerRadius = 16.dp,
            onClick = onOpenDashboard
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "실시간 통합 대시보드",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "전체 보기 ›",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = IosBlue
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = TealSeafoam.copy(alpha = 0.1f),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = flightLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = TealSeafoam,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = IosBlue.copy(alpha = 0.1f),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = transitLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = IosBlue,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = PlumViolet.copy(alpha = 0.1f),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = fxLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = PlumViolet,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}
