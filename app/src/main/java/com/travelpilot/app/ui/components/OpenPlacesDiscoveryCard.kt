package com.travelpilot.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.travelpilot.app.data.model.AssociatedPlaceRecommendation
import com.travelpilot.app.data.model.PlaceAssociationBundle
import com.travelpilot.app.data.model.RecommendationOrigin
import com.travelpilot.app.data.repository.DestinationOverview
import com.travelpilot.app.data.repository.DiscoveredPlace
import com.travelpilot.app.ui.state.UiState
import com.travelpilot.app.ui.theme.CoralWarm
import com.travelpilot.app.ui.theme.IosBlue
import com.travelpilot.app.ui.theme.TealSeafoam
import com.travelpilot.app.util.openExternalWebUrl
import com.travelpilot.app.util.openGoogleMapsPlace
import com.travelpilot.app.util.openInstagramPlaceSearch
import com.travelpilot.app.util.openXPlaceSearch

private val openPlaceFilterCategories = listOf("전체", "관광지", "식당", "카페·바", "숙소", "액티비티")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OpenPlacesDiscoveryCard(
    destinationCity: String,
    openPlacesState: UiState<List<DiscoveredPlace>>,
    onRefresh: () -> Unit,
    onAddPlaceToItinerary: (DiscoveredPlace) -> Unit,
    modifier: Modifier = Modifier,
    destinationOverview: DestinationOverview? = null,
    onDiscoverGoogleSnsHotspots: () -> Unit = {},
    placeSearchQuery: String = "",
    inlineAssociationPreview: UiState<PlaceAssociationBundle> = UiState.Idle,
    onPlaceSearchQueryChange: (String) -> Unit = {},
    onSearchPlaceAssociations: (String) -> Unit = {},
    onOpenPlaceAssociationSheet: (DiscoveredPlace) -> Unit = {},
    onAddAssociatedPlace: (anchorPlaceName: String, AssociatedPlaceRecommendation) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    var selectedCategory by rememberSaveable { mutableStateOf("전체") }
    var localSearchDraft by rememberSaveable(destinationCity) { mutableStateOf(placeSearchQuery) }
    val successPlaces = (openPlacesState as? UiState.Success)?.data.orEmpty()
    val isGroundedResult = successPlaces.any { it.isSearchGrounded }
    val groundingSources = successPlaces
        .flatMap { it.groundingSources }
        .distinctBy { it.url }
        .take(4)

    RetroPixelCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("open_places_discovery_card"),
        tone = RetroCardTone.IvoryClean,
        cornerRadius = 16.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Public,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "$destinationCity 구글맵 · SNS 핫플",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isGroundedResult) {
                                "Google 검색 · Instagram · X · 좌표 검증 완료"
                            } else {
                                "명소 우선 오픈데이터 · Google·SNS 핫플 AI 검색 가능"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("open_places_refresh_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "$destinationCity 오픈 데이터 새로고침",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            RetroPixelButton(
                onClick = onDiscoverGoogleSnsHotspots,
                enabled = true,
                tone = RetroButtonTone.Gold,
                cornerRadius = 12.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("google_sns_hotspot_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (openPlacesState is UiState.Loading) {
                        "Google·SNS 핫플 바로 검색"
                    } else {
                        "Google·SNS 핫플 AI 추천"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            if (destinationOverview != null) {
                DestinationOverviewBox(
                    overview = destinationOverview,
                    modifier = Modifier.testTag("destination_overview_box")
                )
            }

            // Specific place search + inline "이어서 간 곳 · 함께 검색한 곳" preview
            AssociationSearchAndPreviewSection(
                destinationCity = destinationCity,
                query = localSearchDraft,
                onQueryChange = {
                    localSearchDraft = it
                    onPlaceSearchQueryChange(it)
                },
                onSearchSubmit = { target ->
                    val clean = target.trim()
                    if (clean.isNotBlank()) {
                        localSearchDraft = clean
                        onSearchPlaceAssociations(clean)
                    }
                },
                quickSuggestions = successPlaces.take(3),
                previewState = inlineAssociationPreview,
                onOpenBundleSheet = { anchorName ->
                    onSearchPlaceAssociations(anchorName)
                },
                onAddAssociatedPlace = onAddAssociatedPlace
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(openPlaceFilterCategories) { cat ->
                    val selected = selectedCategory == cat
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier
                            .clickable { selectedCategory = cat }
                            .testTag("open_place_cat_$cat")
                    ) {
                        Text(
                            text = cat,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            when (openPlacesState) {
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
                            text = "Google · SNS · 오픈데이터에서 정확한 스팟 검증 중...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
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
                            text = openPlacesState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onRefresh) {
                            Text("다시 시도")
                        }
                    }
                }
                is UiState.Success -> {
                    val places = if (selectedCategory == "전체") {
                        openPlacesState.data
                    } else {
                        openPlacesState.data.filter { it.category == selectedCategory }
                    }
                    if (places.isEmpty()) {
                        Text(
                            text = "'$selectedCategory' 분류의 검증된 장소가 아직 없습니다. 전체 탭이나 Google·SNS 핫플 추천을 눌러 보세요.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            val displayedPlaces = places.take(6)
                            displayedPlaces.forEachIndexed { idx, place ->
                                OpenPlaceRow(
                                    place = place,
                                    onAdd = { onAddPlaceToItinerary(place) },
                                    onExploreAssociations = { onOpenPlaceAssociationSheet(place) },
                                    onOpenGoogleMaps = {
                                        openGoogleMapsPlace(
                                            context = context,
                                            city = destinationCity,
                                            placeName = place.name,
                                            latitude = place.latitude,
                                            longitude = place.longitude
                                        )
                                    },
                                    onOpenInstagram = { openInstagramPlaceSearch(context, destinationCity, place.name) },
                                    onOpenX = { openXPlaceSearch(context, destinationCity, place.name) }
                                )
                                if (idx < displayedPlaces.lastIndex) {
                                    RetroPixelDottedDivider()
                                }
                            }

                            if (groundingSources.isNotEmpty()) {
                                RetroPixelDottedDivider()
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "Google 검색 출처",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        groundingSources.forEachIndexed { srcIdx, source ->
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .clickable { openExternalWebUrl(context, source.url) }
                                                    .testTag("grounding_source_$srcIdx")
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                                        contentDescription = source.title,
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                    Text(
                                                        text = source.title.take(24),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.primary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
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
                UiState.Idle -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "실제 명소·맛집과 Google·SNS 핫플을 불러올 수 있습니다.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TextButton(onClick = onRefresh) {
                            Text("불러오기")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AssociationSearchAndPreviewSection(
    destinationCity: String,
    query: String,
    onQueryChange: (String) -> Unit,
    onSearchSubmit: (String) -> Unit,
    quickSuggestions: List<DiscoveredPlace>,
    previewState: UiState<PlaceAssociationBundle>,
    onOpenBundleSheet: (String) -> Unit,
    onAddAssociatedPlace: (anchorPlaceName: String, AssociatedPlaceRecommendation) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = PixelParchment,
        border = BorderStroke(1.dp, PixelWoodWarm.copy(alpha = 0.4f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_place_association_box")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "장소 검색 · 이어서 간 곳 · 함께 검색한 곳",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IosSearchField(
                    value = query,
                    onValueChange = onQueryChange,
                    placeholder = "$destinationCity 특정 장소 검색 (예: 센소지)",
                    imeAction = ImeAction.Search,
                    onDone = { onSearchSubmit(query) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_place_search_input")
                )
                RetroPixelButton(
                    onClick = { onSearchSubmit(query) },
                    enabled = query.isNotBlank(),
                    tone = RetroButtonTone.Cobalt,
                    cornerRadius = 10.dp,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("home_place_search_button")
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

            if (quickSuggestions.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(quickSuggestions) { place ->
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, PixelSlateBorder.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .clickable { onSearchSubmit(place.name) }
                                .testTag("quick_assoc_chip_${place.id}")
                        ) {
                            Text(
                                text = "#${place.name}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = IosBlue,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            when (previewState) {
                is UiState.Loading -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                        Text(
                            text = "실시간 이동·검색 동선을 조회하고 있습니다...",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                is UiState.Success -> {
                    val bundle = previewState.data
                    val nextList = bundle.nextVisitedPlaces.take(2)
                    val coList = bundle.coSearchedPlaces.take(2)
                    if (nextList.isNotEmpty() || coList.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "기준: ${bundle.anchorPlaceName}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "전체 보기 ›",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = IosBlue,
                                    modifier = Modifier
                                        .clickable { onOpenBundleSheet(bundle.anchorPlaceName) }
                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                        .testTag("home_open_assoc_sheet_button")
                                )
                            }

                            if (nextList.isNotEmpty()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Timeline,
                                        contentDescription = "이어서 간 곳",
                                        tint = CoralWarm,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "이어서 간 곳",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = CoralWarm
                                    )
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    nextList.forEachIndexed { idx, rec ->
                                        val isCommunity = rec.origin == RecommendationOrigin.FIRESTORE_COMMUNITY
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = CoralWarm.copy(alpha = 0.11f),
                                            modifier = Modifier
                                                .clickable { onAddAssociatedPlace(bundle.anchorPlaceName, rec) }
                                                .testTag("home_preview_next_$idx")
                                        ) {
                                            Text(
                                                text = if (isCommunity) "+ ${rec.name} (${rec.count}명)" else "+ ${rec.name}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            if (coList.isNotEmpty()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Group,
                                        contentDescription = "함께 검색한 곳",
                                        tint = IosBlue,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "함께 검색한 곳",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = IosBlue
                                    )
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    coList.forEachIndexed { idx, rec ->
                                        val isCommunity = rec.origin == RecommendationOrigin.FIRESTORE_COMMUNITY
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = IosBlue.copy(alpha = 0.11f),
                                            modifier = Modifier
                                                .clickable { onOpenBundleSheet(rec.name) }
                                                .testTag("home_preview_cosearch_$idx")
                                        ) {
                                            Text(
                                                text = if (isCommunity) "${rec.name} (${rec.count}명) ›" else "${rec.name} ›",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = IosBlue,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                is UiState.Error -> {
                    Text(
                        text = previewState.message,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                UiState.Idle -> Unit
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OpenPlaceRow(
    place: DiscoveredPlace,
    onAdd: () -> Unit,
    onExploreAssociations: () -> Unit,
    onOpenGoogleMaps: () -> Unit,
    onOpenInstagram: () -> Unit,
    onOpenX: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onExploreAssociations)
            .padding(vertical = 4.dp)
            .testTag("open_place_row_${place.id}"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            FlowRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                CategoryPill(category = place.category)
                val badgeLabel = when (place.sourceLabel) {
                    "Google·SNS" -> "Google·SNS"
                    "Wikipedia" -> "Wiki"
                    "명소 검증" -> "명소 검증"
                    else -> "OSM 검증"
                }
                val isHighlightBadge = place.sourceLabel == "Google·SNS" || place.sourceLabel == "명소 검증"
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (isHighlightBadge) {
                        IosBlue.copy(alpha = 0.14f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f)
                    }
                ) {
                    Text(
                        text = badgeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isHighlightBadge) IosBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                if (place.districtLabel.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                    ) {
                        Text(
                            text = place.districtLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = IosBlue.copy(alpha = 0.13f),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable(onClick = onExploreAssociations)
                        .testTag("explore_open_place_${place.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Explore,
                            contentDescription = "${place.name} 이어서 간 곳 · 함께 검색한 곳 보기",
                            tint = IosBlue,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "연관 동선",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = IosBlue
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = TealSeafoam.copy(alpha = 0.14f),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable(onClick = onAdd)
                        .testTag("add_open_place_${place.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "${place.name} 일정 추가",
                            tint = TealSeafoam,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "일정 담기",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = TealSeafoam
                        )
                    }
                }
            }
        }

        Text(
            text = place.name,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = place.summary,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        SocialSearchRow(
            placeName = place.name,
            tagPrefix = "open_place_${place.id}",
            onOpenGoogleMaps = onOpenGoogleMaps,
            onOpenInstagram = onOpenInstagram,
            onOpenX = onOpenX
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SocialSearchRow(
    placeName: String,
    tagPrefix: String,
    onOpenInstagram: () -> Unit,
    onOpenX: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenGoogleMaps: (() -> Unit)? = null
) {
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (onOpenGoogleMaps != null) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color(0xFF1E8E3E).copy(alpha = 0.11f),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clickable(onClick = onOpenGoogleMaps)
                    .testTag("${tagPrefix}_google_maps")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Map,
                        contentDescription = "$placeName 구글 지도 검색",
                        tint = Color(0xFF1E8E3E),
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "Google 지도",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF1E8E3E)
                    )
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(999.dp),
            color = Color(0xFFE1306C).copy(alpha = 0.11f),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clickable(onClick = onOpenInstagram)
                .testTag("${tagPrefix}_instagram")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CameraAlt,
                    contentDescription = "$placeName 인스타그램 검색",
                    tint = Color(0xFFC13584),
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = "Instagram",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFC13584)
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(999.dp),
            color = IosBlue.copy(alpha = 0.11f),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clickable(onClick = onOpenX)
                .testTag("${tagPrefix}_x")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tag,
                    contentDescription = "$placeName X 검색",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = "X 검색",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
fun DestinationOverviewBox(
    overview: DestinationOverview,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFFFDF7EA),
        border = BorderStroke(1.dp, PixelWoodWarm.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${overview.cityName} 여행지 요약",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (overview.isAiGrounded) {
                        IosBlue.copy(alpha = 0.14f)
                    } else {
                        TealSeafoam.copy(alpha = 0.14f)
                    }
                ) {
                    Text(
                        text = if (overview.isAiGrounded) "Google·AI 브리핑" else "명소·음식·문화",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (overview.isAiGrounded) IosBlue else TealSeafoam,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            OverviewHighlightRow(
                icon = Icons.Rounded.AccountBalance,
                label = "주요 명소",
                content = overview.keyLandmarks,
                accentColor = IosBlue
            )
            OverviewHighlightRow(
                icon = Icons.Rounded.Restaurant,
                label = "대표 음식",
                content = overview.signatureFoods,
                accentColor = Color(0xFFD97706)
            )
            OverviewHighlightRow(
                icon = Icons.Rounded.Palette,
                label = "문화 특징",
                content = overview.culturalFeatures,
                accentColor = TealSeafoam
            )
        }
    }
}

@Composable
private fun OverviewHighlightRow(
    icon: ImageVector,
    label: String,
    content: String,
    accentColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = accentColor.copy(alpha = 0.13f)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = accentColor,
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = accentColor
                )
            }
        }
        Text(
            text = content,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
    }
}
