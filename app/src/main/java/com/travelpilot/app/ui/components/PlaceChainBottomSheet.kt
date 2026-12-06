package com.travelpilot.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.travelpilot.app.R
import com.travelpilot.app.data.model.AssociatedPlaceRecommendation
import com.travelpilot.app.data.model.PlaceAssociationBundle
import com.travelpilot.app.data.model.PlaceTransitionType
import com.travelpilot.app.data.model.RecommendationOrigin
import com.travelpilot.app.ui.state.UiState
import com.travelpilot.app.ui.theme.CoralWarm
import com.travelpilot.app.ui.theme.IosBlue
import com.travelpilot.app.ui.theme.RoseAlert
import com.travelpilot.app.ui.theme.TealSeafoam
import com.travelpilot.app.util.openGoogleMapsPlace
import com.travelpilot.app.util.openInstagramPlaceSearch
import com.travelpilot.app.util.openXPlaceSearch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PlaceChainBottomSheet(
    sheetState: UiState<PlaceAssociationBundle>,
    totalDays: Int,
    initialSelectedDay: Int,
    manualAiTipState: UiState<String>,
    onDismiss: () -> Unit,
    onSearchNewAnchor: (String) -> Unit,
    onAddRecommendationToDay: (anchorPlaceName: String, rec: AssociatedPlaceRecommendation, dayNumber: Int) -> Unit,
    onRequestManualAiTip: (PlaceAssociationBundle) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val modalSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTab by rememberSaveable { mutableIntStateOf(0) } // 0 = NEXT_VISIT, 1 = CO_SEARCHED
    var selectedDay by rememberSaveable(totalDays, initialSelectedDay) {
        mutableIntStateOf(initialSelectedDay.coerceIn(1, totalDays.coerceAtLeast(1)))
    }
    var searchInput by remember {
        mutableStateOf((sheetState as? UiState.Success)?.data?.anchorPlaceName.orEmpty())
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = modalSheetState,
        containerColor = PixelParchmentClean,
        modifier = modifier.testTag("place_chain_bottom_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    val anchorTitle = (sheetState as? UiState.Success)?.data?.anchorPlaceName
                        ?: "연관 장소 탐색"
                    Text(
                        text = anchorTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${stringResource(R.string.assoc_next_visited_title)} · ${stringResource(R.string.assoc_co_searched_title)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("close_place_chain_sheet")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "연관 장소 시트 닫기"
                    )
                }
            }

            // Specific-place search inside sheet so users can pivot or look up any spot directly
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IosSearchField(
                    value = searchInput,
                    onValueChange = { searchInput = it },
                    placeholder = "다른 장소 이름 검색 (예: 시부야 스카이)",
                    imeAction = ImeAction.Search,
                    onDone = {
                        if (searchInput.isNotBlank()) onSearchNewAnchor(searchInput)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("sheet_place_search_input")
                )
                RetroPixelButton(
                    onClick = {
                        if (searchInput.isNotBlank()) onSearchNewAnchor(searchInput)
                    },
                    enabled = searchInput.isNotBlank(),
                    tone = RetroButtonTone.Cobalt,
                    cornerRadius = 12.dp,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("sheet_place_search_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "연관 장소 검색",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("검색", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
            }

            when (sheetState) {
                is UiState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(28.dp))
                            Text(
                                text = "여행자들의 이동·검색 동선을 조회하는 중...",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                is UiState.Error -> {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = RoseAlert.copy(alpha = 0.10f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = sheetState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = RoseAlert
                            )
                            RetroPixelButton(
                                onClick = {
                                    if (searchInput.isNotBlank()) onSearchNewAnchor(searchInput)
                                },
                                tone = RetroButtonTone.Cobalt,
                                cornerRadius = 10.dp,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text("다시 조회", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
                is UiState.Success -> {
                    val bundle = sheetState.data
                    IosSegmentedControl(
                        options = listOf(
                            "이어서 간 곳 (${bundle.nextVisitedPlaces.size})",
                            "함께 검색한 곳 (${bundle.coSearchedPlaces.size})"
                        ),
                        selectedIndex = selectedTab,
                        onSelect = { selectedTab = it },
                        testTags = listOf("sheet_tab_next_visit", "sheet_tab_co_search")
                    )

                    // Day target picker
                    if (totalDays > 0) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            item {
                                Text(
                                    text = "담을 날짜:",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(end = 2.dp)
                                )
                            }
                            itemsIndexed((1..totalDays.coerceAtLeast(1)).toList()) { _, day ->
                                val isDaySelected = selectedDay == day
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (isDaySelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clickable { selectedDay = day }
                                        .testTag("sheet_target_day_$day")
                                ) {
                                    Text(
                                        text = "Day $day",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isDaySelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }

                    val activeList = if (selectedTab == 0) bundle.nextVisitedPlaces else bundle.coSearchedPlaces

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 380.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (activeList.isEmpty()) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = PixelParchment,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "아직 '${bundle.anchorPlaceName}'와 연결된 기록이 충분하지 않습니다. 아래 AI 팁을 열거나 다른 장소로 탐색해 보세요.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(14.dp)
                                    )
                                }
                            }
                        } else {
                            itemsIndexed(activeList, key = { idx, item -> "${item.id}_$idx" }) { idx, rec ->
                                AssociatedPlaceItemCard(
                                    recommendation = rec,
                                    targetDay = selectedDay,
                                    index = idx,
                                    onAddToDay = {
                                        onAddRecommendationToDay(bundle.anchorPlaceName, rec, selectedDay)
                                    },
                                    onPivotSearch = {
                                        searchInput = rec.name
                                        onSearchNewAnchor(rec.name)
                                    },
                                    onOpenGoogleMaps = {
                                        openGoogleMapsPlace(
                                            context = context,
                                            city = bundle.city,
                                            placeName = rec.name,
                                            latitude = rec.latitude,
                                            longitude = rec.longitude
                                        )
                                    },
                                    onOpenInstagram = {
                                        openInstagramPlaceSearch(context, bundle.city, rec.name)
                                    },
                                    onOpenX = {
                                        openXPlaceSearch(context, bundle.city, rec.name)
                                    }
                                )
                            }
                        }

                        // Manual-only Free-Tier Quota Safe Gemini Tip card
                        item {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color(0xFFFDF7EA),
                                border = BorderStroke(1.dp, PixelWoodWarm.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "AI 연계 동선 팁 (직접 요청 시에만 호출)",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        RetroPixelButton(
                                            onClick = { onRequestManualAiTip(bundle) },
                                            enabled = manualAiTipState !is UiState.Loading,
                                            tone = RetroButtonTone.Gold,
                                            cornerRadius = 10.dp,
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("manual_ai_chain_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.AutoAwesome,
                                                contentDescription = null,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = if (manualAiTipState is UiState.Success) "팁 보기" else "AI 연계 코스 확장",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    when (manualAiTipState) {
                                        is UiState.Loading -> {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                                Text("동선 팁 생성 중...", style = MaterialTheme.typography.bodySmall)
                                            }
                                        }
                                        is UiState.Success -> {
                                            Text(
                                                text = manualAiTipState.data,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.testTag("manual_ai_chain_result")
                                            )
                                        }
                                        is UiState.Error -> {
                                            Text(
                                                text = manualAiTipState.message,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = RoseAlert
                                            )
                                        }
                                        UiState.Idle -> {
                                            Text(
                                                text = "이동 순서와 교통 포인트가 궁금할 때만 버튼을 눌러 무료 할당량을 절약하세요.",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AssociatedPlaceItemCard(
    recommendation: AssociatedPlaceRecommendation,
    targetDay: Int,
    index: Int,
    onAddToDay: () -> Unit,
    onPivotSearch: () -> Unit,
    onOpenGoogleMaps: () -> Unit,
    onOpenInstagram: () -> Unit,
    onOpenX: () -> Unit
) {
    val isCommunity = recommendation.origin == RecommendationOrigin.FIRESTORE_COMMUNITY
    val badgeColor = when {
        isCommunity && recommendation.relationType == PlaceTransitionType.NEXT_VISIT -> CoralWarm
        isCommunity -> IosBlue
        else -> TealSeafoam
    }
    val badgeIcon = when {
        isCommunity && recommendation.relationType == PlaceTransitionType.NEXT_VISIT -> Icons.Rounded.Timeline
        isCommunity -> Icons.Rounded.Group
        else -> Icons.Rounded.NearMe
    }

    RetroPixelCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("assoc_place_card_$index"),
        tone = RetroCardTone.IvoryClean,
        cornerRadius = 14.dp
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = badgeColor.copy(alpha = 0.14f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = badgeIcon,
                            contentDescription = recommendation.reasonLabel,
                            tint = badgeColor,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = recommendation.reasonLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = badgeColor
                        )
                    }
                }
                CategoryPill(category = recommendation.category)
                if (recommendation.district.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                    ) {
                        Text(
                            text = recommendation.district,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Text(
                text = recommendation.name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (recommendation.summary.isNotBlank()) {
                Text(
                    text = recommendation.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = TealSeafoam.copy(alpha = 0.15f),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clickable(onClick = onAddToDay)
                        .testTag("sheet_add_assoc_$index")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "${recommendation.name} Day $targetDay 일정 추가",
                            tint = TealSeafoam,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Day $targetDay 담기",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = TealSeafoam
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = IosBlue.copy(alpha = 0.12f),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable(onClick = onPivotSearch)
                        .testTag("sheet_pivot_assoc_$index")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Explore,
                            contentDescription = "${recommendation.name} 기준 연관 탐색",
                            tint = IosBlue,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "연관 탐색",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = IosBlue
                        )
                    }
                }
            }

            SocialSearchRow(
                placeName = recommendation.name,
                tagPrefix = "assoc_$index",
                onOpenGoogleMaps = onOpenGoogleMaps,
                onOpenInstagram = onOpenInstagram,
                onOpenX = onOpenX
            )
        }
    }
}
