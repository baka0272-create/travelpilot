package com.travelpilot.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.travelpilot.app.BuildConfig
import com.travelpilot.app.data.local.ItineraryItemEntity
import com.travelpilot.app.data.local.TripEntity
import com.travelpilot.app.ui.components.CategoryPill
import com.travelpilot.app.ui.components.normalizeItineraryCategory
import com.travelpilot.app.ui.components.PixelGold
import com.travelpilot.app.ui.components.PixelLeafDark
import com.travelpilot.app.ui.components.PixelLeafGreen
import com.travelpilot.app.ui.components.PixelParchment
import com.travelpilot.app.ui.components.PixelWoodWarm
import com.travelpilot.app.ui.components.rememberPixelFrame
import com.travelpilot.app.ui.theme.CoralWarm
import com.travelpilot.app.ui.theme.IosBlue
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberCameraPositionState
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.Locale
import java.util.concurrent.TimeUnit

@Composable
fun MapScreen(
    activeTrip: TripEntity?,
    items: List<ItineraryItemEntity>,
    selectedDayFilter: Int?,
    onSelectDayFilter: (Int?) -> Unit,
    showHeader: Boolean = true,
    modifier: Modifier = Modifier,
    onExploreStopAssociations: (ItineraryItemEntity) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val dayItems = remember(items, selectedDayFilter) {
        if (selectedDayFilter == null) items else items.filter { it.dayNumber == selectedDayFilter }
    }
    val defaultLatLng = LatLng(
        activeTrip?.latitude ?: 35.6762,
        activeTrip?.longitude ?: 139.6503
    )
    val firstStopLatLng = dayItems.firstOrNull()?.let { LatLng(it.latitude, it.longitude) } ?: defaultLatLng

    val mapsApiKey = BuildConfig.MAPS_API_KEY.trim()
    val hasGoogleMapsKey = mapsApiKey.startsWith("AIza") && mapsApiKey.length >= 30
    val hasMapboxToken = mapsApiKey.startsWith("pk.") && mapsApiKey.length >= 20

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(firstStopLatLng, 12.2f)
    }

    var selectedStopId by remember { mutableStateOf<Long?>(dayItems.firstOrNull()?.id) }
    var isMapLoaded by remember { mutableStateOf(false) }

    LaunchedEffect(activeTrip?.id, selectedDayFilter, dayItems.firstOrNull()?.id, hasGoogleMapsKey, isMapLoaded) {
        if (hasGoogleMapsKey && isMapLoaded) {
            val target = dayItems.firstOrNull()?.let { LatLng(it.latitude, it.longitude) } ?: defaultLatLng
            runCatching {
                cameraPositionState.animate(CameraUpdateFactory.newLatLngZoom(target, 12.2f))
            }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Header + Day Filter Chips
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = if (showHeader) 10.dp else 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (showHeader) {
                Text(
                    text = "${activeTrip?.destinationCity ?: "여행지"} 동선 지도",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                if (activeTrip != null) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = selectedDayFilter == null,
                                onClick = { onSelectDayFilter(null) },
                                label = { Text("전체 (${items.size})") }
                            )
                        }
                        items(activeTrip.totalDays.coerceAtLeast(1)) { idx ->
                            val day = idx + 1
                            FilterChip(
                                selected = selectedDayFilter == day,
                                onClick = { onSelectDayFilter(day) },
                                label = { Text("Day $day") }
                            )
                        }
                    }
                }
            }
            if (!hasGoogleMapsKey) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Key,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        val noticeText = when {
                            hasMapboxToken -> "Mapbox 정적 지도 · 인터랙티브 Google 지도는 AIza... 키 설정 시 활성화됩니다."
                            mapsApiKey.isNotBlank() && mapsApiKey != "YOUR_GOOGLE_MAPS_API_KEY" ->
                                "Google Maps 키(AIza...) 형식이 아니어서 16비트 동선 프리뷰 보드로 표시합니다."
                            else -> "실시간 지도 타일은 Secrets에 Google Maps 키(AIza...) 설정 시 표시됩니다. 현재는 동선 프리뷰 보드입니다."
                        }
                        Text(
                            text = noticeText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Map Area + Bottom Stop Carousel
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (hasGoogleMapsKey) {
                GoogleMap(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("google_map_view"),
                    cameraPositionState = cameraPositionState,
                    uiSettings = MapUiSettings(
                        zoomControlsEnabled = true,
                        compassEnabled = true,
                        mapToolbarEnabled = true
                    ),
                    onMapLoaded = { isMapLoaded = true }
                ) {
                    dayItems.forEachIndexed { index, stop ->
                        val pos = LatLng(stop.latitude, stop.longitude)
                        Marker(
                            state = MarkerState(position = pos),
                            title = "${index + 1}. ${stop.placeName}",
                            snippet = "Day ${stop.dayNumber} · ${stop.timeSlot} (${stop.category})",
                            onClick = {
                                selectedStopId = stop.id
                                false
                            }
                        )
                    }

                    if (dayItems.size >= 2) {
                        Polyline(
                            points = dayItems.map { LatLng(it.latitude, it.longitude) },
                            color = IosBlue,
                            width = 8f
                        )
                    }
                }
            } else if (hasMapboxToken) {
                MapboxStaticMapOrFallback(
                    accessToken = mapsApiKey,
                    stops = dayItems,
                    defaultCenter = defaultLatLng,
                    selectedStopId = selectedStopId,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                RoutePreviewCanvas(
                    stops = dayItems,
                    selectedStopId = selectedStopId,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("route_preview_canvas")
                )
            }

            if (dayItems.isNotEmpty()) {
                LazyRow(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(bottom = 14.dp),
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    itemsIndexed(dayItems, key = { _, item -> item.id }) { index, stop ->
                        val isSelected = selectedStopId == stop.id
                        Card(
                            modifier = Modifier
                                .width(270.dp)
                                .clickable {
                                    selectedStopId = stop.id
                                    if (hasGoogleMapsKey && isMapLoaded) {
                                        scope.launch {
                                            runCatching {
                                                cameraPositionState.animate(
                                                    CameraUpdateFactory.newLatLngZoom(
                                                        LatLng(stop.latitude, stop.longitude),
                                                        14.5f
                                                    )
                                                )
                                            }
                                        }
                                    }
                                },
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
                            ),
                            border = if (isSelected) BorderStroke(1.5.dp, IosBlue) else null,
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "#${index + 1} Day ${stop.dayNumber} · ${stop.timeSlot}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        CategoryPill(category = normalizeItineraryCategory(stop.category))
                                    }
                                    Text(
                                        text = stop.placeName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = stop.title,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = IosBlue.copy(alpha = 0.12f),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clickable { onExploreStopAssociations(stop) }
                                            .testTag("map_stop_assoc_${stop.id}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Explore,
                                                contentDescription = "${stop.placeName} 이어서 간 곳 · 함께 검색한 곳",
                                                tint = IosBlue,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = "이어서 간 곳 · 함께 검색",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = IosBlue
                                            )
                                        }
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        val uri = Uri.parse(
                                            "geo:${stop.latitude},${stop.longitude}?q=${stop.latitude},${stop.longitude}(${Uri.encode(stop.placeName)})"
                                        )
                                        val mapIntent = Intent(Intent.ACTION_VIEW, uri)
                                        if (mapIntent.resolveActivity(context.packageManager) != null) {
                                            context.startActivity(mapIntent)
                                        }
                                    },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Directions,
                                        contentDescription = "외부 지도에서 열기",
                                        tint = IosBlue
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(20.dp),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Place, contentDescription = null, tint = IosBlue)
                        Text(
                            text = "선택한 날짜에 등록된 장소가 없습니다.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RoutePreviewCanvas(
    stops: List<ItineraryItemEntity>,
    selectedStopId: Long?,
    modifier: Modifier = Modifier
) {
    val frame = rememberPixelFrame(frameCount = 4, frameDurationMs = 360)

    Box(
        modifier = modifier
            .padding(horizontal = 20.dp, vertical = 10.dp)
            .background(Color(0xFFEBF7FF), RoundedCornerShape(22.dp))
            .border(2.dp, PixelWoodWarm.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val px = (w / 64f).coerceIn(4f, 9f)

            // 16-bit sunlit meadow island backdrop patch
            val islandColor = Color(0xFFDDF4D8)
            drawRect(
                color = islandColor,
                topLeft = Offset(w * 0.08f, h * 0.12f),
                size = Size(w * 0.84f, h * 0.62f)
            )
            drawRect(
                color = PixelParchment.copy(alpha = 0.72f),
                topLeft = Offset(w * 0.13f, h * 0.17f),
                size = Size(w * 0.74f, h * 0.52f)
            )

            // Crisp pixel grid lines
            val gridColor = Color(0xFFDCE7F2).copy(alpha = 0.7f)
            for (i in 1..5) {
                val x = w * i / 6f
                drawLine(gridColor, Offset(x, 0f), Offset(x, h), strokeWidth = 1.5f)
            }
            for (j in 1..6) {
                val y = h * j / 7f
                drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1.5f)
            }

            // Cute Stardew-style pixel trees on map corners
            val treeOffsets = listOf(
                Offset(w * 0.11f, h * 0.16f),
                Offset(w * 0.84f, h * 0.18f),
                Offset(w * 0.12f, h * 0.60f)
            )
            treeOffsets.forEach { t ->
                drawRect(PixelWoodWarm, Offset(t.x + px, t.y + px * 2f), Size(px, px * 1.5f))
                drawRect(PixelLeafDark, Offset(t.x, t.y + px), Size(px * 3f, px * 1.4f))
                drawRect(PixelLeafGreen, Offset(t.x + px * 0.4f, t.y), Size(px * 2.2f, px * 1.4f))
            }

            // Drifting tiny 16-bit pixel cloud
            val cloudX = w * 0.52f + (frame * px * 1.4f)
            val cloudY = h * 0.06f
            drawRect(Color.White.copy(alpha = 0.9f), Offset(cloudX + px, cloudY), Size(px * 4f, px))
            drawRect(Color.White.copy(alpha = 0.9f), Offset(cloudX, cloudY + px), Size(px * 6f, px))

            if (stops.isEmpty()) return@Canvas

            val minLat = stops.minOf { it.latitude }
            val maxLat = stops.maxOf { it.latitude }
            val minLon = stops.minOf { it.longitude }
            val maxLon = stops.maxOf { it.longitude }
            val latSpan = (maxLat - minLat).takeIf { it > 0.0005 } ?: 0.02
            val lonSpan = (maxLon - minLon).takeIf { it > 0.0005 } ?: 0.02

            val padX = w * 0.18f
            val padTop = h * 0.20f
            val padBottom = h * 0.36f
            val usableW = (w - padX * 2f).coerceAtLeast(10f)
            val usableH = (h - padTop - padBottom).coerceAtLeast(10f)

            val points = stops.map { stop ->
                val nx = ((stop.longitude - minLon) / lonSpan).toFloat().coerceIn(0f, 1f)
                val ny = (1f - ((stop.latitude - minLat) / latSpan).toFloat()).coerceIn(0f, 1f)
                Offset(padX + nx * usableW, padTop + ny * usableH)
            }

            // Stepped pixel trail route between stops
            for (i in 0 until points.lastIndex) {
                drawLine(
                    color = PixelWoodWarm.copy(alpha = 0.78f),
                    start = points[i],
                    end = points[i + 1],
                    strokeWidth = px * 0.9f,
                    cap = StrokeCap.Butt,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(px * 2.2f, px * 1.4f), 0f)
                )
            }

            // 16-bit Pixel Flag / Marker Pins
            points.forEachIndexed { idx, pt ->
                val isSelected = stops[idx].id == selectedStopId
                val bobY = if (isSelected && frame % 2 == 1) -px * 0.6f else 0f
                val pinColor = if (isSelected) CoralWarm else IosBlue
                val pSize = if (isSelected) px * 2.2f else px * 1.6f

                // Pixel drop shadow
                drawRect(
                    color = Color.Black.copy(alpha = 0.14f),
                    topLeft = Offset(pt.x - pSize * 0.6f, pt.y + pSize * 0.3f),
                    size = Size(pSize * 1.2f, px * 0.6f)
                )
                // Pixel pin outer square
                drawRect(
                    color = Color.White,
                    topLeft = Offset(pt.x - pSize * 0.7f, pt.y - pSize * 0.7f + bobY),
                    size = Size(pSize * 1.4f, pSize * 1.4f)
                )
                // Inner color pixel
                drawRect(
                    color = pinColor,
                    topLeft = Offset(pt.x - pSize * 0.45f, pt.y - pSize * 0.45f + bobY),
                    size = Size(pSize * 0.9f, pSize * 0.9f)
                )
                if (isSelected) {
                    drawRect(
                        color = PixelGold,
                        topLeft = Offset(pt.x - px * 0.35f, pt.y - pSize * 1.15f + bobY),
                        size = Size(px * 0.7f, px * 0.7f)
                    )
                }
            }
        }
    }
}

@Composable
private fun MapboxStaticMapOrFallback(
    accessToken: String,
    stops: List<ItineraryItemEntity>,
    defaultCenter: LatLng,
    selectedStopId: Long?,
    modifier: Modifier = Modifier
) {
    val httpClient = remember {
        OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .build()
    }

    val mapUrl = remember(accessToken, stops, defaultCenter, selectedStopId) {
        val limitedStops = stops.take(15)
        if (limitedStops.isEmpty()) {
            String.format(
                Locale.US,
                "https://api.mapbox.com/styles/v1/mapbox/streets-v12/static/%.5f,%.5f,12,0/720x640@2x?access_token=%s",
                defaultCenter.longitude,
                defaultCenter.latitude,
                accessToken
            )
        } else {
            val overlays = limitedStops.mapIndexed { idx, stop ->
                val color = if (stop.id == selectedStopId) "ff6b57" else "0a84ff"
                val labelPart = if (idx < 9) "-${idx + 1}" else ""
                String.format(
                    Locale.US,
                    "pin-s%s+%s(%.5f,%.5f)",
                    labelPart,
                    color,
                    stop.longitude,
                    stop.latitude
                )
            }.joinToString(",")

            if (limitedStops.size == 1) {
                val only = limitedStops.first()
                String.format(
                    Locale.US,
                    "https://api.mapbox.com/styles/v1/mapbox/streets-v12/static/%s/%.5f,%.5f,13.5,0/720x640@2x?access_token=%s",
                    overlays,
                    only.longitude,
                    only.latitude,
                    accessToken
                )
            } else {
                "https://api.mapbox.com/styles/v1/mapbox/streets-v12/static/$overlays/auto/720x640@2x?padding=50,50,150,50&access_token=$accessToken"
            }
        }
    }

    var mapBitmap by remember(mapUrl) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(mapUrl) {
        mapBitmap = withContext(Dispatchers.IO) {
            runCatching {
                val request = Request.Builder().url(mapUrl).build()
                httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@use null
                    val bytes = response.body?.bytes() ?: return@use null
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                }
            }.getOrNull()
        }
    }

    val loadedBitmap = mapBitmap
    if (loadedBitmap != null) {
        Box(
            modifier = modifier
                .padding(horizontal = 20.dp, vertical = 10.dp)
                .background(Color(0xFFEBF7FF), RoundedCornerShape(22.dp))
                .border(2.dp, PixelWoodWarm.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
        ) {
            Image(
                bitmap = loadedBitmap.asImageBitmap(),
                contentDescription = "여행 동선 Mapbox 지도",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(22.dp))
                    .testTag("mapbox_map_view")
            )
        }
    } else {
        RoutePreviewCanvas(
            stops = stops,
            selectedStopId = selectedStopId,
            modifier = modifier.testTag("route_preview_canvas")
        )
    }
}

