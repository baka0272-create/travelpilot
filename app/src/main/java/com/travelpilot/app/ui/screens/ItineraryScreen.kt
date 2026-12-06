package com.travelpilot.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.rounded.EventNote
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.Umbrella
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.travelpilot.app.data.local.ItineraryItemEntity
import com.travelpilot.app.data.local.TripEntity
import com.travelpilot.app.data.model.DetectedDisruption
import com.travelpilot.app.data.model.DisruptionSeverity
import com.travelpilot.app.data.model.DisruptionType
import com.travelpilot.app.data.remote.WeatherForecastResponse
import com.travelpilot.app.data.remote.wmoCodeToKoreanLabel
import com.travelpilot.app.data.repository.CityWeatherBundle
import com.travelpilot.app.ui.components.CategoryPill
import com.travelpilot.app.ui.components.IosSearchField
import com.travelpilot.app.ui.components.IosSegmentedControl
import com.travelpilot.app.ui.components.PixelStarCheckIcon
import com.travelpilot.app.ui.components.RetroButtonTone
import com.travelpilot.app.ui.components.RetroCardTone
import com.travelpilot.app.ui.components.RetroPixelButton
import com.travelpilot.app.ui.components.RetroPixelCard
import com.travelpilot.app.ui.components.SocialSearchRow
import com.travelpilot.app.ui.components.categoryColor
import com.travelpilot.app.ui.components.categoryIcon
import com.travelpilot.app.ui.components.formatKrw
import com.travelpilot.app.ui.components.normalizeItineraryCategory
import com.travelpilot.app.ui.state.TravelPresets
import com.travelpilot.app.ui.state.UiState
import com.travelpilot.app.ui.theme.AmberGold
import com.travelpilot.app.ui.theme.IosBlue
import com.travelpilot.app.ui.theme.RoseAlert
import com.travelpilot.app.ui.theme.SkyBlue
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.ui.text.style.TextOverflow
import com.travelpilot.app.util.openGoogleMapsPlace
import com.travelpilot.app.util.openInstagramPlaceSearch
import com.travelpilot.app.util.openXPlaceSearch
import kotlin.math.roundToInt

private data class StopWeatherSlot(
    val tempCelsius: Int,
    val wmoCode: Int,
    val label: String,
    val rainProbability: Int,
    val isLive: Boolean
)

private data class DayWeatherSummary(
    val maxTemp: Int,
    val minTemp: Int,
    val wmoCode: Int,
    val label: String,
    val rainProbability: Int,
    val isLive: Boolean
)

private fun parseHourFromTimeSlot(timeSlot: String): Int {
    val match = Regex("""(\d{1,2})""").find(timeSlot)
    val parsed = match?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 12
    return parsed.coerceIn(0, 23)
}

private fun resolveDayWeatherSummary(
    dayNumber: Int,
    destinationCity: String,
    forecast: WeatherForecastResponse?
): DayWeatherSummary {
    val dayIdx = (dayNumber - 1).coerceAtLeast(0)
    val daily = forecast?.daily
    if (daily != null && daily.temperature2mMax.isNotEmpty()) {
        val safeIdx = dayIdx.coerceAtMost(daily.temperature2mMax.lastIndex)
        val maxT = daily.temperature2mMax.getOrNull(safeIdx)?.roundToInt() ?: 20
        val minT = daily.temperature2mMin.getOrNull(safeIdx)?.roundToInt() ?: (maxT - 6)
        val code = daily.weatherCode.getOrNull(safeIdx) ?: (forecast.current?.weatherCode ?: 1)
        val rainProb = daily.precipitationProbabilityMax.getOrNull(safeIdx) ?: 10
        return DayWeatherSummary(
            maxTemp = maxT,
            minTemp = minT,
            wmoCode = code,
            label = wmoCodeToKoreanLabel(code),
            rainProbability = rainProb,
            isLive = true
        )
    }

    val current = forecast?.current
    if (current != null) {
        val base = current.temperature2m.roundToInt()
        return DayWeatherSummary(
            maxTemp = base + 3,
            minTemp = base - 4,
            wmoCode = current.weatherCode,
            label = wmoCodeToKoreanLabel(current.weatherCode),
            rainProbability = if (current.weatherCode >= 51) 60 else 10,
            isLive = true
        )
    }

    val citySeed = destinationCity.fold(0) { acc, c -> acc + c.code } + dayNumber * 7
    val baseMax = when {
        destinationCity.contains("방콕") -> 32
        destinationCity.contains("파리") -> 18
        destinationCity.contains("삿포로") || destinationCity.contains("오타루") -> 13
        destinationCity.contains("가고시마") || destinationCity.contains("후쿠오카") || destinationCity.contains("구마모토") -> 21
        else -> 20
    } + (citySeed % 3 - 1)
    val baseMin = baseMax - 7
    val code = if (dayNumber % 4 == 0) 2 else 1
    return DayWeatherSummary(
        maxTemp = baseMax,
        minTemp = baseMin,
        wmoCode = code,
        label = wmoCodeToKoreanLabel(code),
        rainProbability = if (code == 2) 20 else 10,
        isLive = false
    )
}

private fun resolveStopWeatherSlot(
    stop: ItineraryItemEntity,
    destinationCity: String,
    forecast: WeatherForecastResponse?
): StopWeatherSlot {
    val hour = parseHourFromTimeSlot(stop.timeSlot)
    val dayIdx = (stop.dayNumber - 1).coerceIn(0, 6)
    val hourlyIdx = dayIdx * 24 + hour

    val hourly = forecast?.hourly
    if (hourly != null && hourly.temperature2m.size > hourlyIdx) {
        val temp = hourly.temperature2m[hourlyIdx].roundToInt()
        val code = hourly.weatherCode.getOrElse(hourlyIdx) { forecast.current?.weatherCode ?: 1 }
        val rainProb = hourly.precipitationProbability.getOrElse(hourlyIdx) { 10 }
        return StopWeatherSlot(
            tempCelsius = temp,
            wmoCode = code,
            label = wmoCodeToKoreanLabel(code),
            rainProbability = rainProb,
            isLive = true
        )
    }

    val daySummary = resolveDayWeatherSummary(stop.dayNumber, destinationCity, forecast)
    // Diurnal temperature curve peaking around 14:00-15:00
    val hourFactor = when (hour) {
        in 0..5 -> 0.10
        in 6..8 -> 0.30
        in 9..11 -> 0.65
        in 12..15 -> 1.00
        in 16..18 -> 0.75
        in 19..21 -> 0.45
        else -> 0.25
    }
    val interpolatedTemp = (daySummary.minTemp + (daySummary.maxTemp - daySummary.minTemp) * hourFactor).roundToInt()
    return StopWeatherSlot(
        tempCelsius = interpolatedTemp,
        wmoCode = daySummary.wmoCode,
        label = daySummary.label,
        rainProbability = daySummary.rainProbability,
        isLive = daySummary.isLive
    )
}

private fun weatherIconForWmo(code: Int): ImageVector = when (code) {
    0, 1 -> Icons.Rounded.WbSunny
    2, 3, 45, 48 -> Icons.Rounded.Cloud
    in 51..67, in 80..82 -> Icons.Rounded.Umbrella
    in 71..77, 85, 86 -> Icons.Rounded.AcUnit
    in 95..99 -> Icons.Rounded.Thunderstorm
    else -> Icons.Rounded.WbSunny
}

private fun weatherAccentColor(code: Int): Color = when (code) {
    0, 1 -> AmberGold
    2, 3, 45, 48 -> SkyBlue
    in 51..67, in 80..82 -> IosBlue
    in 71..77, 85, 86 -> SkyBlue
    in 95..99 -> IosBlue
    else -> SkyBlue
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ItineraryScreen(
    activeTrip: TripEntity?,
    items: List<ItineraryItemEntity>,
    weatherState: UiState<CityWeatherBundle>,
    selectedDayFilter: Int?,
    onSelectDayFilter: (Int?) -> Unit,
    onToggleComplete: (Long, Boolean) -> Unit,
    onDeleteItem: (Long) -> Unit,
    onOpenAddDialog: () -> Unit,
    onRefreshWeather: () -> Unit = {},
    modifier: Modifier = Modifier,
    detectedDisruption: DetectedDisruption = DetectedDisruption(),
    onOpenDisruptionDashboard: () -> Unit = {},
    onSearchPlaceAssociations: (String) -> Unit = {},
    onExploreStopAssociations: (ItineraryItemEntity) -> Unit = {}
) {
    val context = LocalContext.current
    var selectedViewMode by rememberSaveable { mutableIntStateOf(0) } // 0 = 타임라인, 1 = 지도 동선
    var selectedCategoryFilter by rememberSaveable { mutableStateOf<String?>(null) }
    var placeSearchDraft by rememberSaveable(activeTrip?.id) { mutableStateOf("") }

    val forecast = (weatherState as? UiState.Success)?.data?.forecast
    val destinationCity = activeTrip?.destinationCity ?: "도쿄"

    val dayScopedItems = if (selectedDayFilter == null) {
        items
    } else {
        items.filter { it.dayNumber == selectedDayFilter }
    }
    val categoryFilteredForAllDays = if (selectedCategoryFilter == null) {
        items
    } else {
        items.filter { normalizeItineraryCategory(it.category) == selectedCategoryFilter }
    }
    val filteredItems = if (selectedCategoryFilter == null) {
        dayScopedItems
    } else {
        dayScopedItems.filter { normalizeItineraryCategory(it.category) == selectedCategoryFilter }
    }
    val completedCount = items.count { it.isCompleted }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // iOS Large Title + Compact Weather Summary + Sliding Pill Segmented Control + Clean Filter Pills
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = activeTrip?.title ?: "여행 일정",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (activeTrip != null) {
                                "${activeTrip.destinationCity} · 완료 $completedCount/${items.size} · 시간대별 날씨 연동"
                            } else {
                                "딸깍 AI 탭에서 여행을 생성해 주세요"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (activeTrip != null) {
                        val headerWeather = resolveDayWeatherSummary(
                            dayNumber = selectedDayFilter ?: 1,
                            destinationCity = destinationCity,
                            forecast = forecast
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .clickable(onClick = onRefreshWeather)
                                .testTag("itinerary_weather_refresh_chip")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = weatherIconForWmo(headerWeather.wmoCode),
                                    contentDescription = headerWeather.label,
                                    tint = weatherAccentColor(headerWeather.wmoCode),
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "${headerWeather.maxTemp}°/${headerWeather.minTemp}°",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "날씨 새로고침",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }

                IosSegmentedControl(
                    options = listOf("타임라인", "지도 동선"),
                    selectedIndex = selectedViewMode,
                    onSelect = { selectedViewMode = it },
                    testTags = listOf("segment_timeline", "segment_map")
                )

                if (detectedDisruption.type != DisruptionType.NONE) {
                    val alertTint = if (detectedDisruption.severity == DisruptionSeverity.CRITICAL) RoseAlert else AmberGold
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = alertTint.copy(alpha = 0.12f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenDisruptionDashboard)
                            .testTag("itinerary_disruption_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = "돌발상황",
                                tint = alertTint,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "${detectedDisruption.title} · 대안 보기 ›",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = alertTint,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                if (activeTrip != null) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            val selected = selectedDayFilter == null
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                modifier = Modifier.clickable { onSelectDayFilter(null) }
                            ) {
                                Text(
                                    text = "전체 (${items.size})",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                )
                            }
                        }
                        items((1..activeTrip.totalDays.coerceAtLeast(1)).toList()) { day ->
                            val selected = selectedDayFilter == day
                            val count = items.count { it.dayNumber == day }
                            val dayWeather = resolveDayWeatherSummary(day, destinationCity, forecast)
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                modifier = Modifier.clickable { onSelectDayFilter(day) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        text = "Day $day ($count)",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                                    )
                                    Icon(
                                        imageVector = weatherIconForWmo(dayWeather.wmoCode),
                                        contentDescription = null,
                                        tint = if (selected) Color.White else weatherAccentColor(dayWeather.wmoCode),
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "${dayWeather.maxTemp}°",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) Color.White.copy(alpha = 0.9f) else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    // Refined Category Filter Row: 숙소, 관광지, 식당, 카페·바, 액티비티, 쇼핑, 교통, 항공
                    val categoryCounts = dayScopedItems.groupingBy { normalizeItineraryCategory(it.category) }.eachCount()
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            val selected = selectedCategoryFilter == null
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.surface,
                                modifier = Modifier
                                    .clickable { selectedCategoryFilter = null }
                                    .testTag("itinerary_cat_전체")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Apps,
                                        contentDescription = null,
                                        tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "전체 ${dayScopedItems.size}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                        items(TravelPresets.itineraryCategories) { cat ->
                            val count = categoryCounts[cat] ?: 0
                            val selected = selectedCategoryFilter == cat
                            val catTint = categoryColor(cat)
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (selected) catTint else MaterialTheme.colorScheme.surface,
                                modifier = Modifier
                                    .clickable {
                                        selectedCategoryFilter = if (selected) null else cat
                                    }
                                    .testTag("itinerary_cat_$cat")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = categoryIcon(cat),
                                        contentDescription = null,
                                        tint = if (selected) Color.White else catTint,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = if (count > 0) "$cat $count" else cat,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = when {
                                            selected -> Color.White
                                            count > 0 -> MaterialTheme.colorScheme.onSurface
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // Compact specific-place association search bar for both Timeline & Map views
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IosSearchField(
                            value = placeSearchDraft,
                            onValueChange = { placeSearchDraft = it },
                            placeholder = "특정 장소 검색 · 함께 찾은 장소 탐색",
                            imeAction = ImeAction.Search,
                            onDone = {
                                if (placeSearchDraft.isNotBlank()) onSearchPlaceAssociations(placeSearchDraft)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("itinerary_place_search_input")
                        )
                        RetroPixelButton(
                            onClick = {
                                if (placeSearchDraft.isNotBlank()) onSearchPlaceAssociations(placeSearchDraft)
                            },
                            enabled = placeSearchDraft.isNotBlank(),
                            tone = RetroButtonTone.Cobalt,
                            cornerRadius = 10.dp,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("itinerary_place_search_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = "연관 장소 검색",
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "연관 찾기",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            if (selectedViewMode == 1) {
                MapScreen(
                    activeTrip = activeTrip,
                    items = categoryFilteredForAllDays,
                    selectedDayFilter = selectedDayFilter,
                    onSelectDayFilter = onSelectDayFilter,
                    showHeader = false,
                    modifier = Modifier.weight(1f),
                    onExploreStopAssociations = onExploreStopAssociations
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("itinerary_lazy_list"),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 2.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (filteredItems.isEmpty()) {
                        item {
                            RetroPixelCard(
                                modifier = Modifier.fillMaxWidth(),
                                tone = RetroCardTone.Parchment,
                                cornerRadius = 16.dp
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(28.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.EventNote,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(36.dp)
                                    )
                                    Text(
                                        text = if (selectedCategoryFilter != null && dayScopedItems.isNotEmpty()) {
                                            "'${selectedCategoryFilter}' 분류의 일정이 없습니다"
                                        } else {
                                            "등록된 일정이 없습니다"
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = if (selectedCategoryFilter != null && dayScopedItems.isNotEmpty()) {
                                            "다른 분류를 고르거나 전체 일정을 확인해 보세요."
                                        } else {
                                            "+ 버튼으로 추가하거나 '딸깍 AI'에서 원클릭 생성해 보세요."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (selectedCategoryFilter != null && dayScopedItems.isNotEmpty()) {
                                        TextButton(onClick = { selectedCategoryFilter = null }) {
                                            Text("전체 분류 보기")
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        // Retro Pixel Grouped Card by Day with Day Weather Summary + Per-Stop Weather Badge
                        val groupedByDay = filteredItems.groupBy { it.dayNumber }.toSortedMap()
                        groupedByDay.forEach { (day, dayStops) ->
                            val dayWeather = resolveDayWeatherSummary(day, destinationCity, forecast)
                            item(key = "header_day_$day") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "DAY $day",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.testTag("day_weather_header_$day")
                                    ) {
                                        Icon(
                                            imageVector = weatherIconForWmo(dayWeather.wmoCode),
                                            contentDescription = dayWeather.label,
                                            tint = weatherAccentColor(dayWeather.wmoCode),
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "${dayWeather.label} · 최고 ${dayWeather.maxTemp}° / 최저 ${dayWeather.minTemp}°",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (dayWeather.rainProbability >= 20) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.WaterDrop,
                                                    contentDescription = "강수확률",
                                                    tint = IosBlue,
                                                    modifier = Modifier.size(11.dp)
                                                )
                                                Text(
                                                    text = "${dayWeather.rainProbability}%",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = IosBlue,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            item(key = "group_day_$day") {
                                RetroPixelCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    tone = RetroCardTone.IvoryClean,
                                    cornerRadius = 16.dp
                                ) {
                                    Column {
                                        dayStops.forEachIndexed { idx, stop ->
                                            val stopWeather = resolveStopWeatherSlot(
                                                stop = stop,
                                                destinationCity = destinationCity,
                                                forecast = forecast
                                            )
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 8.dp, vertical = 12.dp),
                                                verticalAlignment = Alignment.Top
                                            ) {
                                                IconButton(
                                                    onClick = { onToggleComplete(stop.id, !stop.isCompleted) },
                                                    modifier = Modifier
                                                        .size(48.dp)
                                                        .testTag("toggle_stop_${stop.id}")
                                                ) {
                                                    PixelStarCheckIcon(completed = stop.isCompleted)
                                                }
                                                Column(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .padding(top = 6.dp),
                                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                                ) {
                                                    FlowRow(
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        Text(
                                                            text = stop.timeSlot,
                                                            style = MaterialTheme.typography.labelMedium,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = MaterialTheme.colorScheme.primary
                                                        )
                                                        CategoryPill(category = normalizeItineraryCategory(stop.category))
                                                        StopWeatherBadge(
                                                            stopId = stop.id,
                                                            slot = stopWeather
                                                        )
                                                        if (stop.estimatedCostKrw > 0L) {
                                                            Text(
                                                                text = formatKrw(stop.estimatedCostKrw),
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                                            )
                                                        }
                                                    }
                                                    Text(
                                                        text = stop.title,
                                                        style = MaterialTheme.typography.titleMedium,
                                                        fontWeight = FontWeight.SemiBold,
                                                        textDecoration = if (stop.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                                                    )
                                                    Text(
                                                        text = stop.placeName,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                    if (stop.notes.isNotBlank()) {
                                                        Text(
                                                            text = stop.notes,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
                                                        )
                                                    }
                                                    SocialSearchRow(
                                                        placeName = stop.placeName,
                                                        tagPrefix = "stop_${stop.id}",
                                                        onOpenGoogleMaps = {
                                                            openGoogleMapsPlace(
                                                                context = context,
                                                                city = destinationCity,
                                                                placeName = stop.placeName,
                                                                latitude = stop.latitude,
                                                                longitude = stop.longitude
                                                            )
                                                        },
                                                        onOpenInstagram = {
                                                            openInstagramPlaceSearch(context, destinationCity, stop.placeName)
                                                        },
                                                        onOpenX = {
                                                            openXPlaceSearch(context, destinationCity, stop.placeName)
                                                        }
                                                    )
                                                    Surface(
                                                        shape = RoundedCornerShape(10.dp),
                                                        color = IosBlue.copy(alpha = 0.11f),
                                                        modifier = Modifier
                                                            .minimumInteractiveComponentSize()
                                                            .clickable { onExploreStopAssociations(stop) }
                                                            .testTag("stop_assoc_button_${stop.id}")
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Rounded.Explore,
                                                                contentDescription = "${stop.placeName} 이어서 간 곳 · 함께 검색한 곳",
                                                                tint = IosBlue,
                                                                modifier = Modifier.size(14.dp)
                                                            )
                                                            Text(
                                                                text = "이곳 다녀간 사람이 이어서 간 곳 · 함께 검색 ›",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                fontWeight = FontWeight.SemiBold,
                                                                color = IosBlue
                                                            )
                                                        }
                                                    }
                                                }
                                                IconButton(
                                                    onClick = { onDeleteItem(stop.id) },
                                                    modifier = Modifier
                                                        .size(48.dp)
                                                        .testTag("delete_stop_${stop.id}")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.DeleteOutline,
                                                        contentDescription = "일정 삭제",
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                            }
                                            if (idx < dayStops.lastIndex) {
                                                HorizontalDivider(
                                                    modifier = Modifier.padding(start = 56.dp),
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
                }
            }
        }

        if (activeTrip != null && selectedViewMode == 0) {
            FloatingActionButton(
                onClick = onOpenAddDialog,
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White,
                elevation = FloatingActionButtonDefaults.elevation(2.dp, 4.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(20.dp)
                    .testTag("add_itinerary_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "일정 추가")
            }
        }
    }
}

@Composable
private fun StopWeatherBadge(
    stopId: Long,
    slot: StopWeatherSlot
) {
    val accent = weatherAccentColor(slot.wmoCode)
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = SkyBlue.copy(alpha = 0.12f),
        modifier = Modifier.testTag("stop_weather_badge_$stopId")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = weatherIconForWmo(slot.wmoCode),
                contentDescription = slot.label,
                tint = accent,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = "${slot.tempCelsius}° · ${slot.label}",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (slot.rainProbability >= 25) {
                Text(
                    text = "💧${slot.rainProbability}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = IosBlue,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
