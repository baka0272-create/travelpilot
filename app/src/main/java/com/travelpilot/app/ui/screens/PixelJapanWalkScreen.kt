package com.travelpilot.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.travelpilot.app.data.local.ItineraryItemEntity
import com.travelpilot.app.data.local.TripEntity
import com.travelpilot.app.data.model.EtiquetteCatalog
import com.travelpilot.app.data.model.PixelInteractiveObject
import com.travelpilot.app.data.model.PixelTownNpc
import com.travelpilot.app.data.model.PixelWalkCatalog
import com.travelpilot.app.data.model.PixelWalkRoom
import com.travelpilot.app.data.model.SimulationScenario
import com.travelpilot.app.data.remote.wmoCodeToKoreanLabel
import com.travelpilot.app.data.repository.CityWeatherBundle
import com.travelpilot.app.ui.components.EtiquetteQuizDialog
import com.travelpilot.app.ui.components.Pixel3dJapanWalkViewport
import com.travelpilot.app.ui.components.PixelJapanWalkViewport
import com.travelpilot.app.ui.components.PixelLocalGuidePortrait
import com.travelpilot.app.ui.components.PixelWalkStampBookDialog
import com.travelpilot.app.ui.components.WalkRenderMode
import com.travelpilot.app.ui.components.rememberPixelFrame
import com.travelpilot.app.ui.components.stardewPixelWoodFrame
import com.travelpilot.app.ui.state.UiState
import com.travelpilot.app.ui.theme.GowunDodumFontFamily
import com.travelpilot.app.ui.theme.PixelDotGothicFontFamily
import com.travelpilot.app.ui.theme.PixelSilkscreenFontFamily
import com.travelpilot.app.ui.viewmodel.EtiquetteQuizModalState
import com.travelpilot.app.ui.viewmodel.PixelWalkTripContext
import com.travelpilot.app.ui.viewmodel.PixelWalkViewModel
import com.travelpilot.app.util.CozyPixelSoundPlayer
import com.travelpilot.app.util.CozySoundEffect
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Calendar

// Authentic Stardew Valley Stepped-Pixel Wood & Parchment UI Colors
private val StardewCanvasBg = Color(0xFFF3E4C3)
private val StardewParchmentLight = Color(0xFFFFF6DD)
private val StardewParchmentWarm = Color(0xFFF2DCB4)
private val StardewInnerCream = Color(0xFFFFFCF2)
private val StardewOutline = Color(0xFF3B2214)
private val StardewWoodDark = Color(0xFF5C3419)
private val StardewWoodMid = Color(0xFF8B552B)
private val StardewWoodBevel = Color(0xFFE4B678)
private val StardewOliveDark = Color(0xFF47642E)
private val StardewOliveMid = Color(0xFF6B8E44)
private val StardewOliveLight = Color(0xFF96BA63)
private val StardewOliveSoft = Color(0xFFE3EED1)
private val StardewAmberGold = Color(0xFFFFCF70)
private val StardewAmberWarm = Color(0xFFE38A3E)
private val StardewButterCream = Color(0xFFFFF3BE)
private val StardewRainSage = Color(0xFF4D7D76)
private val StardewRainSoftBg = Color(0xFFD9ECE7)
private val StardewWalnutInk = Color(0xFF3B2214)
private val StardewWalnutMuted = Color(0xFF6F4D32)

@Composable
fun PixelJapanWalkScreen(
    viewModel: PixelWalkViewModel,
    activeTrip: TripEntity?,
    itineraryItems: List<ItineraryItemEntity>,
    weatherState: UiState<CityWeatherBundle>,
    simulationScenario: SimulationScenario,
    onAddSpotToItinerary: (
        title: String,
        placeName: String,
        category: String,
        lat: Double,
        lon: Double,
        costKrw: Long,
        notes: String
    ) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onNavigateBack)

    val selectedRoom by viewModel.selectedRoom.collectAsStateWithLifecycle()
    val activeObjectId by viewModel.activeObjectId.collectAsStateWithLifecycle()
    val activeNpcId by viewModel.activeNpcId.collectAsStateWithLifecycle()
    val pulseCounts by viewModel.pulseCounts.collectAsStateWithLifecycle()
    val rainPreviewOverride by viewModel.rainPreviewOverride.collectAsStateWithLifecycle()
    val soundMuted by viewModel.soundMuted.collectAsStateWithLifecycle()
    val travelerState by viewModel.travelerState.collectAsStateWithLifecycle()
    val immediateActionLine by viewModel.immediateActionLine.collectAsStateWithLifecycle()
    val guideReplyState by viewModel.guideReplyState.collectAsStateWithLifecycle()
    val addedSpotMessage by viewModel.addedSpotMessage.collectAsStateWithLifecycle()
    val stampedObjectIds by viewModel.stampedObjectIds.collectAsStateWithLifecycle()
    val justUnlockedStamp by viewModel.justUnlockedStamp.collectAsStateWithLifecycle()
    val passedScenarioIds by viewModel.passedScenarioIds.collectAsStateWithLifecycle()
    val totalMannerScore by viewModel.totalMannerScore.collectAsStateWithLifecycle()
    val masteredRooms by viewModel.masteredRooms.collectAsStateWithLifecycle()
    val newlyUnlockedBadge by viewModel.newlyUnlockedBadge.collectAsStateWithLifecycle()
    val quizModalState by viewModel.quizModalState.collectAsStateWithLifecycle()
    val deepAiState by viewModel.deepAiState.collectAsStateWithLifecycle()
    val renderMode by viewModel.renderMode.collectAsStateWithLifecycle()
    val camera by viewModel.camera.collectAsStateWithLifecycle()

    var showStampBook by remember { mutableStateOf(false) }

    val currentWeather = (weatherState as? UiState.Success)?.data?.forecast?.current
    val wmoCode = currentWeather?.weatherCode ?: 0
    val isLiveRaining = (wmoCode in 51..67 || wmoCode in 80..99) ||
        simulationScenario == SimulationScenario.SEVERE_WEATHER
    val isRaining = rainPreviewOverride ?: isLiveRaining

    val currentHour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    val isNightTime = currentHour >= 18 || currentHour < 6

    val cityName = activeTrip?.destinationCity ?: "도쿄"
    val weatherSummaryText = if (currentWeather != null) {
        "$cityName ${currentWeather.temperature2m.toInt()}° · ${wmoCodeToKoreanLabel(currentWeather.weatherCode)}"
    } else {
        "$cityName 문화·예절 체험"
    }

    val walkContext = remember(
        activeTrip?.id,
        activeTrip?.destinationCity,
        activeTrip?.title,
        itineraryItems.size,
        weatherSummaryText,
        isLiveRaining
    ) {
        PixelWalkTripContext(
            tripCity = cityName,
            tripTitle = activeTrip?.title ?: "$cityName 여행",
            existingStopTitles = itineraryItems.map { it.title },
            weatherSummary = weatherSummaryText,
            isLiveRaining = isLiveRaining
        )
    }

    LaunchedEffect(Unit) {
        viewModel.ensureInitialGreeting(walkContext)
    }

    val roomObjects = remember(selectedRoom) {
        PixelWalkCatalog.objectsByRoom[selectedRoom].orEmpty()
    }
    val roomScenarios = remember(selectedRoom) {
        EtiquetteCatalog.scenariosByRoom[selectedRoom].orEmpty()
    }
    val roomNpc = remember(selectedRoom) {
        PixelWalkCatalog.npcsByRoom[selectedRoom]
    }
    val activeObject = remember(roomObjects, activeObjectId) {
        roomObjects.firstOrNull { it.id == activeObjectId }
    }
    val nearbyObject = remember(roomObjects, travelerState.nearbyObjectId) {
        roomObjects.firstOrNull { it.id == travelerState.nearbyObjectId }
    }
    val nearbyNpc = remember(roomNpc, travelerState.nearbyNpcId) {
        roomNpc?.takeIf { it.id == travelerState.nearbyNpcId }
    }
    val roomStampedCount = roomObjects.count { it.id in stampedObjectIds }
    val totalStampedCount = stampedObjectIds.size.coerceAtMost(PixelWalkCatalog.TOTAL_STAMP_COUNT)
    val roomPassedCount = roomScenarios.count { it.id in passedScenarioIds }
    val isGrandMaster = totalStampedCount >= PixelWalkCatalog.TOTAL_STAMP_COUNT &&
        masteredRooms.size >= EtiquetteCatalog.TOTAL_BADGE_COUNT

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(StardewCanvasBg)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        // 1. Stardew Pixel Wooden Top Header Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                IconButton(
                    onClick = {
                        CozyPixelSoundPlayer.play(CozySoundEffect.COZY_SELECT, soundMuted)
                        onNavigateBack()
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .stardewPixelWoodFrame(
                            fillColor = StardewParchmentLight,
                            showRivets = false
                        )
                        .testTag("pixel_walk_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "돌아가기",
                        tint = StardewWalnutInk
                    )
                }
                Column {
                    Text(
                        text = "⛩️ 일본 문화·예절 체험",
                        fontFamily = PixelDotGothicFontFamily,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = StardewWalnutInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = weatherSummaryText,
                        fontFamily = GowunDodumFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = StardewOliveDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Sound Toggle Pill
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 42.dp)
                        .stardewPixelWoodFrame(
                            fillColor = if (soundMuted) StardewParchmentWarm else StardewParchmentLight,
                            woodColor = if (soundMuted) StardewWoodMid else StardewOliveMid,
                            bevelLight = if (soundMuted) StardewWoodBevel else StardewOliveLight,
                            bevelShadow = if (soundMuted) StardewWoodDark else StardewOliveDark,
                            showRivets = false
                        )
                        .clickable {
                            val willBeMuted = !soundMuted
                            viewModel.toggleSoundMuted()
                            if (!willBeMuted) {
                                CozyPixelSoundPlayer.play(CozySoundEffect.COZY_SELECT, muted = false)
                            }
                        }
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                        .testTag("pixel_walk_sound_toggle"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (soundMuted) {
                                Icons.AutoMirrored.Rounded.VolumeOff
                            } else {
                                Icons.AutoMirrored.Rounded.VolumeUp
                            },
                            contentDescription = if (soundMuted) "효과음 켜기" else "효과음 끄기",
                            tint = if (soundMuted) StardewWalnutMuted else StardewOliveDark,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (soundMuted) "음소거" else "효과음",
                            fontFamily = PixelDotGothicFontFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (soundMuted) StardewWalnutMuted else StardewWalnutInk
                        )
                    }
                }

                // Rain Ambiance Toggle Pill
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 42.dp)
                        .stardewPixelWoodFrame(
                            fillColor = if (isRaining) StardewRainSoftBg else StardewParchmentLight,
                            woodColor = if (isRaining) StardewRainSage else StardewWoodMid,
                            bevelLight = if (isRaining) Color(0xFF90BFB7) else StardewWoodBevel,
                            bevelShadow = if (isRaining) Color(0xFF365953) else StardewWoodDark,
                            showRivets = false
                        )
                        .clickable {
                            CozyPixelSoundPlayer.play(CozySoundEffect.WATER_BUBBLE, soundMuted)
                            viewModel.toggleRainPreview(walkContext)
                        }
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                        .testTag("pixel_walk_rain_toggle"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WaterDrop,
                            contentDescription = "빗방울 토글",
                            tint = if (isRaining) StardewRainSage else StardewWalnutMuted,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = when {
                                rainPreviewOverride == true -> "봄비 ON"
                                isRaining -> "비 오는 중"
                                else -> "봄비 보기"
                            },
                            fontFamily = PixelDotGothicFontFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isRaining) StardewRainSage else StardewWalnutInk
                        )
                    }
                }
            }
        }

        // 1.5 Stamp & Etiquette Passport HUD Bar + Unlock Banners
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .stardewPixelWoodFrame(
                    fillColor = if (isGrandMaster) StardewButterCream else StardewParchmentWarm,
                    showRivets = false
                )
                .padding(horizontal = 10.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = if (isGrandMaster) {
                        "🏆 칭호: ${PixelWalkCatalog.MASTER_EXPLORER_TITLE}"
                    } else {
                        "${selectedRoom.emoji} ${selectedRoom.tabLabel} 스탬프 $roomStampedCount/${roomObjects.size} · 퀴즈 $roomPassedCount/${roomScenarios.size}"
                    },
                    fontFamily = PixelDotGothicFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = StardewWalnutInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "매너 ${totalMannerScore}pt · 배지 ${masteredRooms.size}/${EtiquetteCatalog.TOTAL_BADGE_COUNT} · AI 버튼 수동 호출",
                    fontFamily = GowunDodumFontFamily,
                    fontSize = 11.sp,
                    color = StardewWalnutMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .heightIn(min = 42.dp)
                    .stardewPixelWoodFrame(
                        fillColor = StardewAmberGold,
                        woodColor = StardewAmberWarm,
                        bevelLight = StardewButterCream,
                        bevelShadow = StardewWoodDark,
                        showRivets = false
                    )
                    .clickable {
                        CozyPixelSoundPlayer.play(CozySoundEffect.COZY_SELECT, soundMuted)
                        showStampBook = true
                    }
                    .padding(horizontal = 10.dp, vertical = 7.dp)
                    .testTag("pixel_walk_stamp_book_button"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "📕 도감 $totalStampedCount/${PixelWalkCatalog.TOTAL_STAMP_COUNT}",
                    fontFamily = PixelDotGothicFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = StardewWalnutInk
                )
            }
        }

        val unlockedStamp = justUnlockedStamp
        if (unlockedStamp != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(StardewOliveDark)
                    .padding(2.dp)
                    .background(StardewButterCream)
                    .clickable {
                        viewModel.dismissJustUnlockedStamp()
                        showStampBook = true
                    }
                    .padding(horizontal = 10.dp, vertical = 7.dp)
                    .testTag("pixel_walk_stamp_unlocked_banner"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "💮 새 스탬프 획득! [${unlockedStamp.title}] ($totalStampedCount/${PixelWalkCatalog.TOTAL_STAMP_COUNT})",
                    fontFamily = PixelDotGothicFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = StardewOutline,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "도감 열기 ▶",
                    fontFamily = PixelDotGothicFontFamily,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = StardewOliveDark
                )
            }
        }

        val unlockedBadge = newlyUnlockedBadge
        if (unlockedBadge != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(StardewOutline)
                    .padding(2.dp)
                    .background(StardewAmberGold)
                    .clickable {
                        viewModel.dismissNewlyUnlockedBadge()
                        showStampBook = true
                    }
                    .padding(horizontal = 10.dp, vertical = 8.dp)
                    .testTag("etiquette_badge_unlocked_banner"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        tint = StardewWoodDark,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "🏅 배지 획득! ${unlockedBadge.badgeEmoji} ${unlockedBadge.badgeTitle}",
                        fontFamily = PixelDotGothicFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = StardewOutline,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "도감 확인 ▶",
                    fontFamily = PixelDotGothicFontFamily,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = StardewWoodDark
                )
            }
        }

        // 2. Scrollable Stepped-Pixel Wooden Tab Bar (6 Japanese Cultural Etiquette Spaces)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            PixelWalkRoom.entries.forEach { room ->
                val selected = room == selectedRoom
                val isMastered = room in masteredRooms
                Box(
                    modifier = Modifier
                        .widthIn(min = 92.dp)
                        .heightIn(min = 48.dp)
                        .stardewPixelWoodFrame(
                            fillColor = when {
                                selected -> StardewAmberGold
                                isMastered -> StardewOliveSoft
                                else -> StardewParchmentWarm
                            },
                            woodColor = if (selected) StardewAmberWarm else StardewWoodMid,
                            bevelLight = if (selected) StardewButterCream else StardewWoodBevel,
                            bevelShadow = StardewWoodDark,
                            showRivets = selected
                        )
                        .clickable {
                            CozyPixelSoundPlayer.play(CozySoundEffect.COZY_SELECT, soundMuted)
                            viewModel.selectRoom(room, walkContext)
                        }
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                        .testTag("walk_tab_${room.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = buildString {
                            append("${room.emoji} ${room.tabLabel}")
                            if (isMastered) append(" 🏅")
                        },
                        fontFamily = PixelDotGothicFontFamily,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = StardewWalnutInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // 3. Interactive 6-Bit + 3D Diorama Viewport (with toggleable HD-2D 3D / Classic 2D)
        if (renderMode == WalkRenderMode.CLASSIC_2D) {
            PixelJapanWalkViewport(
                room = selectedRoom,
                objects = roomObjects,
                activeObjectId = activeObjectId,
                pulseCounts = pulseCounts,
                isRaining = isRaining,
                isNightTime = isNightTime,
                onObjectClick = { obj ->
                    CozyPixelSoundPlayer.playForObjectId(obj.id, soundMuted)
                    viewModel.tapObject(obj, walkContext)
                },
                onObjectHover = {
                    CozyPixelSoundPlayer.playHover(soundMuted)
                },
                travelerState = travelerState,
                onGroundTap = { normX, normY ->
                    CozyPixelSoundPlayer.play(CozySoundEffect.FOOTSTEP, soundMuted)
                    viewModel.walkToPoint(normX, normY)
                },
                activeNpcId = activeNpcId,
                stampedObjectIds = stampedObjectIds,
                onNpcClick = { npc ->
                    CozyPixelSoundPlayer.play(CozySoundEffect.COZY_SELECT, soundMuted)
                    viewModel.tapNpc(npc, walkContext)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(288.dp)
            )
        } else {
            Pixel3dJapanWalkViewport(
                room = selectedRoom,
                objects = roomObjects,
                activeObjectId = activeObjectId,
                pulseCounts = pulseCounts,
                isRaining = isRaining,
                isNightTime = isNightTime,
                renderMode = renderMode,
                camera = camera,
                onRotateCamera = viewModel::rotateCameraBy,
                onTiltCamera = viewModel::tiltCameraBy,
                onObjectClick = { obj ->
                    CozyPixelSoundPlayer.playForObjectId(obj.id, soundMuted)
                    viewModel.tapObject(obj, walkContext)
                },
                onObjectHover = {
                    CozyPixelSoundPlayer.playHover(soundMuted)
                },
                travelerState = travelerState,
                onGroundTap = { normX, normY ->
                    CozyPixelSoundPlayer.play(CozySoundEffect.FOOTSTEP, soundMuted)
                    viewModel.walkToPoint(normX, normY)
                },
                activeNpcId = activeNpcId,
                stampedObjectIds = stampedObjectIds,
                onNpcClick = { npc ->
                    CozyPixelSoundPlayer.play(CozySoundEffect.COZY_SELECT, soundMuted)
                    viewModel.tapNpc(npc, walkContext)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(288.dp)
            )
        }

        // 3.2 6-Bit + 3D Render Mode & Camera Orbit Control Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .heightIn(min = 48.dp)
                    .stardewPixelWoodFrame(
                        fillColor = if (renderMode == WalkRenderMode.BIT6_3D) StardewAmberGold else StardewOliveSoft,
                        woodColor = if (renderMode == WalkRenderMode.BIT6_3D) StardewAmberWarm else StardewOliveMid,
                        bevelLight = StardewButterCream,
                        bevelShadow = StardewWoodDark,
                        showRivets = false
                    )
                    .clickable {
                        CozyPixelSoundPlayer.play(CozySoundEffect.COZY_SELECT, soundMuted)
                        viewModel.cycleRenderMode()
                    }
                    .padding(horizontal = 10.dp, vertical = 8.dp)
                    .testTag("pixel_walk_mode_toggle"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "🎮 ${renderMode.toggleLabel}",
                    fontFamily = PixelDotGothicFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = StardewOutline
                )
            }

            if (renderMode != WalkRenderMode.CLASSIC_2D) {
                PixelCameraControlButton(
                    label = "◀ 좌회전",
                    tag = "pixel_walk_cam_left",
                    onClick = {
                        CozyPixelSoundPlayer.play(CozySoundEffect.COZY_SELECT, soundMuted)
                        viewModel.rotateCameraBy(-14f)
                    }
                )
                PixelCameraControlButton(
                    label = "우회전 ▶",
                    tag = "pixel_walk_cam_right",
                    onClick = {
                        CozyPixelSoundPlayer.play(CozySoundEffect.COZY_SELECT, soundMuted)
                        viewModel.rotateCameraBy(14f)
                    }
                )
                PixelCameraControlButton(
                    label = "📐 시점 ${camera.pitchDeg.toInt()}°",
                    tag = "pixel_walk_cam_tilt",
                    onClick = {
                        CozyPixelSoundPlayer.play(CozySoundEffect.COZY_SELECT, soundMuted)
                        viewModel.toggleCameraTiltPreset()
                    }
                )
                PixelCameraControlButton(
                    label = "⟲ 정면",
                    tag = "pixel_walk_cam_reset",
                    onClick = {
                        CozyPixelSoundPlayer.play(CozySoundEffect.COZY_SELECT, soundMuted)
                        viewModel.resetCamera()
                    }
                )
            }
        }

        // 3.5 Interactive Exploration Deck (Pixel D-Pad ◀ ▲ ▼ ▶ + [조사하기] Button)
        ExplorationControlsDeck(
            nearbyObject = nearbyObject,
            nearbyNpc = nearbyNpc,
            onStepUp = { viewModel.moveByDpad(0f, -0.06f) },
            onStepDown = { viewModel.moveByDpad(0f, 0.06f) },
            onStepLeft = { viewModel.moveByDpad(-0.06f, 0f) },
            onStepRight = { viewModel.moveByDpad(0.06f, 0f) },
            onInvestigate = { viewModel.investigateNearbyObject(walkContext) }
        )

        // 3.7 Cultural Etiquette Quiz Primary CTA Bar
        val isRoomMastered = selectedRoom in masteredRooms
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .heightIn(min = 48.dp)
                .stardewPixelWoodFrame(
                    fillColor = if (isRoomMastered) StardewOliveSoft else StardewAmberGold,
                    woodColor = if (isRoomMastered) StardewOliveDark else StardewAmberWarm,
                    bevelLight = if (isRoomMastered) StardewOliveLight else StardewButterCream,
                    bevelShadow = StardewWoodDark,
                    showRivets = true
                )
                .clickable {
                    CozyPixelSoundPlayer.play(CozySoundEffect.COZY_SELECT, soundMuted)
                    viewModel.openEtiquetteQuiz(selectedRoom)
                }
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .testTag("etiquette_quiz_start_button"),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.School,
                    contentDescription = null,
                    tint = if (isRoomMastered) StardewOliveDark else StardewOutline,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = if (isRoomMastered) {
                        "🏅 ${selectedRoom.tabLabel} 예절 마스터 완료! (다시 복습 / AI 질문)"
                    } else {
                        "🎓 ${selectedRoom.tabLabel} 예절 퀴즈 도전 ($roomPassedCount/${roomScenarios.size})"
                    },
                    fontFamily = PixelDotGothicFontFamily,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isRoomMastered) StardewOliveDark else StardewOutline,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // 4. Stepped-Pixel Inventory Slot Bar (Quick-Tap Interactive Objects)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            roomObjects.forEach { obj ->
                val isSelected = activeObjectId == obj.id
                val slotInteraction = remember(obj.id) { MutableInteractionSource() }
                val isHovered by slotInteraction.collectIsHoveredAsState()
                val isPressed by slotInteraction.collectIsPressedAsState()

                LaunchedEffect(isHovered) {
                    if (isHovered) {
                        CozyPixelSoundPlayer.playHover(soundMuted)
                    }
                }

                val slotScale by animateFloatAsState(
                    targetValue = when {
                        isPressed -> 1.07f
                        isHovered -> 1.04f
                        else -> 1.0f
                    },
                    animationSpec = tween(durationMillis = 150),
                    label = "pixel_slot_scale"
                )
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .scale(slotScale)
                        .heightIn(min = 44.dp)
                        .stardewPixelWoodFrame(
                            fillColor = when {
                                isSelected -> StardewOliveSoft
                                isHovered -> StardewButterCream
                                else -> StardewParchmentLight
                            },
                            woodColor = if (isSelected) StardewOliveMid else StardewWoodMid,
                            bevelLight = if (isSelected) StardewOliveLight else StardewWoodBevel,
                            bevelShadow = if (isSelected) StardewOliveDark else StardewWoodDark,
                            showRivets = false
                        )
                        .hoverable(slotInteraction)
                        .clickable(
                            interactionSource = slotInteraction,
                            indication = null
                        ) {
                            CozyPixelSoundPlayer.playForObjectId(obj.id, soundMuted)
                            viewModel.tapObject(obj, walkContext)
                        }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("walk_quick_${obj.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = buildString {
                            append("${obj.emoji} ${obj.shortLabel}")
                            if (obj.id in stampedObjectIds) append(" 💮")
                        },
                        fontFamily = PixelDotGothicFontFamily,
                        fontSize = 12.5.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        color = if (isSelected) StardewOliveDark else StardewWalnutInk
                    )
                }
            }

            if (roomNpc != null) {
                val npcSelected = activeNpcId == roomNpc.id
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 44.dp)
                        .stardewPixelWoodFrame(
                            fillColor = if (npcSelected) StardewAmberGold else StardewButterCream,
                            woodColor = if (npcSelected) StardewAmberWarm else StardewWoodMid,
                            bevelLight = StardewButterCream,
                            bevelShadow = StardewWoodDark,
                            showRivets = false
                        )
                        .clickable {
                            CozyPixelSoundPlayer.play(CozySoundEffect.COZY_SELECT, soundMuted)
                            viewModel.tapNpc(roomNpc, walkContext)
                        }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("walk_quick_${roomNpc.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${roomNpc.emoji} ${roomNpc.name}",
                        fontFamily = PixelDotGothicFontFamily,
                        fontSize = 12.5.sp,
                        fontWeight = if (npcSelected) FontWeight.Bold else FontWeight.Normal,
                        color = StardewWalnutInk
                    )
                }
            }
        }

        // 5. Stardew Valley Stepped-Pixel Wooden RPG Dialog Window (Local-First + Manual Gemini Button)
        val replyData = (guideReplyState as? UiState.Success)?.data
        val resolvedFallback = remember(selectedRoom, activeObject, cityName) {
            PixelWalkCatalog.resolveSpotForCity(selectedRoom, activeObject, cityName)
        }
        val speakerName = replyData?.speakerName ?: roomNpc?.name ?: selectedRoom.defaultSpeaker
        val rawFullText = when (val state = guideReplyState) {
            is UiState.Success -> {
                if (immediateActionLine != null && (activeObject != null || activeNpcId != null)) {
                    "${immediateActionLine}\n\n\"${state.data.message}\""
                } else {
                    "\"${state.data.message}\""
                }
            }
            is UiState.Loading -> {
                immediateActionLine ?: "[${selectedRoom.fullTitle}] Gemini AI가 골목 숨은 팁을 작성하는 중..."
            }
            is UiState.Error -> {
                val reaction = immediateActionLine ?: selectedRoom.subtitle
                "$reaction\n(${state.message})"
            }
            UiState.Idle -> selectedRoom.subtitle
        }

        StardewPixelDialogBox(
            room = selectedRoom,
            speakerName = speakerName,
            fullText = rawFullText,
            isLoading = guideReplyState is UiState.Loading,
            isSampleMode = replyData?.isSampleMode == true,
            isLocalGuide = replyData?.isLocalGuide == true,
            recommendedPlaceLabel = replyData?.placeName ?: resolvedFallback.placeName,
            addedFeedback = addedSpotMessage,
            onAddSpotToItinerary = {
                CozyPixelSoundPlayer.play(CozySoundEffect.SPARKLE_ADD, soundMuted)
                val placeTitle = replyData?.spotTitle ?: resolvedFallback.title
                val placeName = replyData?.placeName ?: resolvedFallback.placeName
                val category = replyData?.category ?: resolvedFallback.category
                val lat = replyData?.latitude ?: resolvedFallback.latitude
                val lon = replyData?.longitude ?: resolvedFallback.longitude
                val cost = replyData?.estimatedCostKrw ?: resolvedFallback.estimatedCostKrw
                val notes = replyData?.notes ?: "포근한 일본 마을 산책 추천 (${selectedRoom.fullTitle})"
                onAddSpotToItinerary(placeTitle, placeName, category, lat, lon, cost, notes)
                viewModel.notifySpotAdded(placeName)
            },
            onRefreshTip = {
                CozyPixelSoundPlayer.play(CozySoundEffect.COZY_SELECT, soundMuted)
                viewModel.requestManualAiTip(walkContext)
            }
        )
    }

    if (showStampBook) {
        PixelWalkStampBookDialog(
            stampedIds = stampedObjectIds,
            cityName = cityName,
            passedScenarioIds = passedScenarioIds,
            masteredRooms = masteredRooms,
            totalMannerScore = totalMannerScore,
            onAddSecretSpotToItinerary = { secretSpot ->
                CozyPixelSoundPlayer.play(CozySoundEffect.SPARKLE_ADD, soundMuted)
                onAddSpotToItinerary(
                    secretSpot.rewardTitle,
                    secretSpot.spotPlaceName,
                    secretSpot.category,
                    secretSpot.latitude,
                    secretSpot.longitude,
                    secretSpot.estimatedCostKrw,
                    "스탬프 도감 해금 히든 스팟 (${secretSpot.stampTitle})"
                )
                viewModel.notifySpotAdded(secretSpot.spotPlaceName)
                showStampBook = false
            },
            onDismiss = { showStampBook = false }
        )
    }

    if (quizModalState !is EtiquetteQuizModalState.Hidden) {
        val activeQuizRoom = when (val st = quizModalState) {
            is EtiquetteQuizModalState.Presenting -> st.scenario.room
            is EtiquetteQuizModalState.Answered -> st.scenario.room
            EtiquetteQuizModalState.Hidden -> selectedRoom
        }
        EtiquetteQuizDialog(
            modalState = quizModalState,
            scenariosForRoom = EtiquetteCatalog.scenariosByRoom[activeQuizRoom].orEmpty(),
            passedScenarioIds = passedScenarioIds,
            badgeSpec = EtiquetteCatalog.badgesByRoom[activeQuizRoom],
            cityName = cityName,
            deepAiState = deepAiState,
            onSelectScenario = { scenario ->
                CozyPixelSoundPlayer.play(CozySoundEffect.COZY_SELECT, soundMuted)
                viewModel.selectQuizScenario(scenario)
            },
            onSubmitChoice = { choiceIdx ->
                viewModel.submitQuizChoice(choiceIdx)
            },
            onRetryScenario = {
                CozyPixelSoundPlayer.play(CozySoundEffect.COZY_SELECT, soundMuted)
                viewModel.retryCurrentQuizScenario()
            },
            onNextScenario = {
                CozyPixelSoundPlayer.play(CozySoundEffect.COZY_SELECT, soundMuted)
                viewModel.advanceToNextScenario()
            },
            onAskDeepAi = { scenario, question ->
                CozyPixelSoundPlayer.play(CozySoundEffect.COZY_SELECT, soundMuted)
                viewModel.askDeepEtiquetteQuestion(scenario, question, cityName)
            },
            onAddRecommendedSpot = { title, placeName, category, lat, lon, costKrw, notes ->
                CozyPixelSoundPlayer.play(CozySoundEffect.SPARKLE_ADD, soundMuted)
                onAddSpotToItinerary(title, placeName, category, lat, lon, costKrw, notes)
                viewModel.notifySpotAdded(placeName)
                viewModel.dismissQuizModal()
            },
            onDismiss = { viewModel.dismissQuizModal() }
        )
    }
}

@Composable
private fun StardewPixelDialogBox(
    room: PixelWalkRoom,
    speakerName: String,
    fullText: String,
    isLoading: Boolean,
    isSampleMode: Boolean,
    isLocalGuide: Boolean,
    recommendedPlaceLabel: String,
    addedFeedback: String?,
    onAddSpotToItinerary: () -> Unit,
    onRefreshTip: () -> Unit
) {
    val blinkFrame = rememberPixelFrame(frameCount = 4, frameDurationMs = 300)
    var visibleChars by remember(fullText) { mutableIntStateOf(0) }
    var skipTypewriter by remember(fullText) { mutableStateOf(false) }

    LaunchedEffect(fullText, skipTypewriter) {
        if (skipTypewriter) {
            visibleChars = fullText.length
        } else {
            visibleChars = 0
            while (visibleChars < fullText.length) {
                delay(18L)
                visibleChars++
            }
        }
    }

    val isTyping = visibleChars < fullText.length
    val displayedText = fullText.take(visibleChars)

    // Stepped-Pixel Wooden RPG Dialog Window with Brass Corner Rivets
    // NOTE: Never add .clickable on this outer wrapper so child semantics remain unmerged for UI tests.
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .stardewPixelWoodFrame(fillColor = StardewParchmentLight, showRivets = true)
            .padding(14.dp)
            .testTag("pixel_walk_rpg_dialog")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Header Row: Animated Pixel NPC Portrait + Wooden Nameplate + Source Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PixelLocalGuidePortrait(
                    room = room,
                    isTalking = isTyping || isLoading,
                    size = 58.dp,
                    modifier = Modifier.testTag("pixel_walk_guide_avatar")
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .background(StardewOutline)
                                .padding(1.5.dp)
                                .background(StardewAmberGold)
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = speakerName,
                                fontFamily = PixelDotGothicFontFamily,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = StardewWalnutInk
                            )
                        }
                        val badgeBg = when {
                            isLocalGuide -> StardewParchmentWarm
                            isSampleMode -> StardewButterCream
                            else -> StardewOliveSoft
                        }
                        val badgeText = when {
                            isLocalGuide -> "LOCAL GUIDE"
                            isSampleMode -> "SAMPLE"
                            else -> "GEMINI AI"
                        }
                        val badgeFg = when {
                            isLocalGuide || isSampleMode -> StardewWoodDark
                            else -> StardewOliveDark
                        }
                        Box(
                            modifier = Modifier
                                .background(StardewOutline)
                                .padding(1.dp)
                                .background(badgeBg)
                                .padding(horizontal = 5.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = badgeText,
                                fontFamily = PixelSilkscreenFontFamily,
                                fontSize = 8.5.sp,
                                color = badgeFg
                            )
                        }
                    }

                    Text(
                        text = if (isLoading) "Gemini AI 현지 팁을 작성 중..." else "추천 스팟: $recommendedPlaceLabel",
                        fontFamily = GowunDodumFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = StardewOliveDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Inner Stepped Parchment Text Area (tap here skips typewriter)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 82.dp)
                    .background(StardewWoodMid)
                    .padding(2.dp)
                    .background(StardewInnerCream)
                    .clickable { if (isTyping) skipTypewriter = true }
                    .padding(11.dp)
            ) {
                val cursor = if (!isTyping && blinkFrame % 2 == 0) " ▼" else ""
                Text(
                    text = displayedText + cursor,
                    fontFamily = GowunDodumFontFamily,
                    fontSize = 14.5.sp,
                    lineHeight = 22.sp,
                    color = StardewWalnutInk,
                    modifier = Modifier.testTag("pixel_walk_dialog_text")
                )
            }

            if (!addedFeedback.isNullOrBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(StardewOliveDark)
                        .padding(2.dp)
                        .background(StardewOliveSoft)
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                        .testTag("pixel_walk_added_banner"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = StardewOliveDark,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = addedFeedback,
                        fontFamily = PixelDotGothicFontFamily,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = StardewOliveDark
                    )
                }
            }

            // Bottom Stepped-Pixel Wooden Command Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .stardewPixelWoodFrame(
                            fillColor = StardewOliveMid,
                            woodColor = StardewOliveDark,
                            bevelLight = StardewOliveLight,
                            bevelShadow = StardewOutline,
                            showRivets = true
                        )
                        .clickable(onClick = onAddSpotToItinerary)
                        .padding(horizontal = 12.dp, vertical = 11.dp)
                        .testTag("pixel_walk_add_to_itinerary_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = StardewButterCream,
                            modifier = Modifier.size(17.dp)
                        )
                        Text(
                            text = "이 장소 내 일정에 담기",
                            fontFamily = PixelDotGothicFontFamily,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = StardewInnerCream,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .stardewPixelWoodFrame(
                            fillColor = StardewParchmentWarm,
                            woodColor = StardewWoodMid,
                            bevelLight = StardewWoodBevel,
                            bevelShadow = StardewWoodDark,
                            showRivets = false
                        )
                        .clickable(enabled = !isLoading, onClick = onRefreshTip)
                        .padding(horizontal = 14.dp, vertical = 11.dp)
                        .testTag("pixel_walk_new_tip_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = "AI 숨은 팁 받기",
                            tint = StardewAmberWarm,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "AI 팁 듣기",
                            fontFamily = PixelDotGothicFontFamily,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = StardewWalnutInk
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExplorationControlsDeck(
    nearbyObject: PixelInteractiveObject?,
    nearbyNpc: PixelTownNpc?,
    onStepUp: () -> Unit,
    onStepDown: () -> Unit,
    onStepLeft: () -> Unit,
    onStepRight: () -> Unit,
    onInvestigate: () -> Unit
) {
    val hasNearby = nearbyObject != null || nearbyNpc != null
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .stardewPixelWoodFrame(
                fillColor = StardewParchmentWarm,
                showRivets = false
            )
            .padding(10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left: Cute Stepped-Pixel Cross D-Pad (◀ ▲ ▼ ▶)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            PixelDpadKey(
                symbol = "▲",
                contentDesc = "위로 이동",
                tag = "dpad_up",
                onStep = onStepUp
            )
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                PixelDpadKey(
                    symbol = "◀",
                    contentDesc = "왼쪽으로 이동",
                    tag = "dpad_left",
                    onStep = onStepLeft
                )
                PixelDpadKey(
                    symbol = "▼",
                    contentDesc = "아래로 이동",
                    tag = "dpad_down",
                    onStep = onStepDown
                )
                PixelDpadKey(
                    symbol = "▶",
                    contentDesc = "오른쪽으로 이동",
                    tag = "dpad_right",
                    onStep = onStepRight
                )
            }
        }

        // Right: Nearby Discovery Status + [🔍 조사하기 (!)] Button
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (hasNearby) StardewButterCream else StardewParchmentLight)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = when {
                            nearbyObject != null -> "❗ ${nearbyObject.emoji} ${nearbyObject.shortLabel} 발견!"
                            nearbyNpc != null -> "❗ ${nearbyNpc.emoji} ${nearbyNpc.name} 발견!"
                            else -> "🚶 직접 탐험 모드"
                        },
                        fontFamily = PixelDotGothicFontFamily,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (hasNearby) StardewOutline else StardewWalnutInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = when {
                            nearbyObject != null -> "조사하기를 눌러 도장을 찍고 팁을 보세요"
                            nearbyNpc != null -> "대화하기를 눌러 주민 팁을 들어보세요"
                            else -> "방향키나 화면 터치로 걸어보세요"
                        },
                        fontFamily = GowunDodumFontFamily,
                        fontSize = 11.sp,
                        color = StardewWalnutMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .stardewPixelWoodFrame(
                        fillColor = if (hasNearby) StardewAmberGold else StardewParchmentLight,
                        woodColor = if (hasNearby) StardewAmberWarm else StardewWoodMid,
                        bevelLight = if (hasNearby) StardewButterCream else StardewWoodBevel,
                        bevelShadow = StardewWoodDark,
                        showRivets = hasNearby
                    )
                    .clickable(enabled = hasNearby, onClick = onInvestigate)
                    .padding(horizontal = 10.dp, vertical = 9.dp)
                    .testTag("walk_investigate_button"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = if (hasNearby) StardewOutline else StardewWalnutMuted,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = when {
                            nearbyObject != null -> "${nearbyObject.shortLabel} 조사하기 (!)"
                            nearbyNpc != null -> "${nearbyNpc.name}와 대화 (!)"
                            else -> "조사하기 (대기 중)"
                        },
                        fontFamily = PixelDotGothicFontFamily,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (hasNearby) StardewOutline else StardewWalnutMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun PixelDpadKey(
    symbol: String,
    contentDesc: String,
    tag: String,
    onStep: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var isHolding by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .size(48.dp)
            .minimumInteractiveComponentSize()
            .stardewPixelWoodFrame(
                fillColor = if (isHolding) StardewAmberGold else StardewParchmentLight,
                woodColor = if (isHolding) StardewAmberWarm else StardewWoodMid,
                bevelLight = if (isHolding) StardewButterCream else StardewWoodBevel,
                bevelShadow = StardewWoodDark,
                showRivets = false
            )
            .semantics { contentDescription = contentDesc }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    isHolding = true
                    val holdJob = scope.launch {
                        delay(220L)
                        while (isActive) {
                            onStep()
                            delay(95L)
                        }
                    }
                    waitForUpOrCancellation()
                    holdJob.cancel()
                    isHolding = false
                }
            }
            .clickable(onClick = onStep)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = symbol,
            fontFamily = PixelDotGothicFontFamily,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = StardewWalnutInk
        )
    }
}

@Composable
private fun PixelCameraControlButton(
    label: String,
    tag: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 48.dp)
            .stardewPixelWoodFrame(
                fillColor = StardewParchmentLight,
                woodColor = StardewWoodMid,
                bevelLight = StardewWoodBevel,
                bevelShadow = StardewWoodDark,
                showRivets = false
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontFamily = PixelDotGothicFontFamily,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            color = StardewWalnutInk,
            maxLines = 1
        )
    }
}


