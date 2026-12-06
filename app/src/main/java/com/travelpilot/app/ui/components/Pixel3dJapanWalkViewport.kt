package com.travelpilot.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.travelpilot.app.data.model.PixelInteractiveObject
import com.travelpilot.app.data.model.PixelTownNpc
import com.travelpilot.app.data.model.PixelWalkCatalog
import com.travelpilot.app.data.model.PixelWalkRoom
import com.travelpilot.app.ui.theme.GowunDodumFontFamily
import com.travelpilot.app.ui.theme.PixelSilkscreenFontFamily
import com.travelpilot.app.ui.viewmodel.PixelTravelerState
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Interactive 6-Bit / HD-2D 3D Diorama Viewport supporting drag-to-orbit camera rotation,
 * ray-plane ground tap-to-walk, Painter's Algorithm 3D architecture for all 6 rooms,
 * and perspective-projected clickable object & NPC hotspots.
 */
@Composable
fun Pixel3dJapanWalkViewport(
    room: PixelWalkRoom,
    objects: List<PixelInteractiveObject>,
    activeObjectId: String?,
    pulseCounts: Map<String, Int>,
    isRaining: Boolean,
    isNightTime: Boolean,
    renderMode: WalkRenderMode,
    camera: Pixel3dCamera,
    onRotateCamera: (Float) -> Unit,
    onTiltCamera: (Float) -> Unit,
    onObjectClick: (PixelInteractiveObject) -> Unit,
    onObjectHover: (PixelInteractiveObject) -> Unit = {},
    travelerState: PixelTravelerState = PixelTravelerState(),
    onGroundTap: (Float, Float) -> Unit = { _, _ -> },
    activeNpcId: String? = null,
    stampedObjectIds: Set<String> = emptySet(),
    onNpcClick: (PixelTownNpc) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val frame = rememberPixelFrame(frameCount = 24, frameDurationMs = 190)
    val boostedIds = remember { mutableStateMapOf<String, Boolean>() }
    val hoveredIds = remember { mutableStateMapOf<String, Boolean>() }
    val roomNpc = remember(room) { PixelWalkCatalog.npcsByRoom[room] }
    val is6Bit = renderMode == WalkRenderMode.BIT6_3D

    pulseCounts.forEach { (id, count) ->
        if (count > 0) {
            LaunchedEffect(id, count) {
                boostedIds[id] = true
                delay(1800L)
                boostedIds[id] = false
            }
        }
    }

    val backdropTop = when {
        room == PixelWalkRoom.NIGHT_IZAKAYA || isNightTime -> Color(0xFF1A2238)
        isRaining -> Color(0xFF6B8185)
        room == PixelWalkRoom.AIRPORT -> Color(0xFF5A8EC4)
        else -> Color(0xFF8CC5BE)
    }
    val backdropBottom = when {
        room == PixelWalkRoom.NIGHT_IZAKAYA || isNightTime -> Color(0xFF323E58)
        isRaining -> Color(0xFF9EB0AD)
        else -> Color(0xFFF5DFB4)
    }

    BoxWithConstraints(
        modifier = modifier
            .stardewPixelWoodFrame(fillColor = WoodDeep)
            .padding(6.dp)
            .testTag("pixel_walk_3d_viewport")
    ) {
        val density = LocalDensity.current
        val widthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val heightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
        val sceneWidthDp = maxWidth
        val sceneHeightDp = maxHeight

        val projector = remember(widthPx, heightPx, camera) {
            Pixel3dProjector(width = widthPx, height = heightPx, camera = camera)
        }

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            if (is6Bit) Retro6BitPalette.quantize(backdropTop) else backdropTop,
                            if (is6Bit) Retro6BitPalette.quantize(backdropBottom) else backdropBottom
                        )
                    )
                )
                .pointerInput(projector) {
                    detectTapGestures { offset ->
                        val ground = projector.unprojectGround(offset.x, offset.y)
                        if (ground != null) {
                            onGroundTap(ground.first, ground.second)
                        }
                    }
                }
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        onRotateCamera(dragAmount.x * 0.28f)
                        onTiltCamera(dragAmount.y * 0.16f)
                    }
                }
        ) {
            val liveProjector = Pixel3dProjector(width = size.width, height = size.height, camera = camera)
            val drawList = Pixel3dDrawList(projector = liveProjector, is6BitMode = is6Bit)
            build3dRoomDiorama(
                drawList = drawList,
                room = room,
                objects = objects,
                activeObjectId = activeObjectId,
                boostedIds = boostedIds,
                hoveredIds = hoveredIds,
                traveler = travelerState,
                npc = roomNpc,
                activeNpcId = activeNpcId,
                frame = frame,
                isRaining = isRaining,
                isNight = isNightTime
            )
            drawList.render(this)

            // Subtle 6-bit retro scanline texture overlay when in 6-BIT 3D mode
            if (is6Bit) {
                var sy = 0f
                while (sy < size.height) {
                    drawRect(
                        color = Color(0xFF18141E).copy(alpha = 0.055f),
                        topLeft = Offset(0f, sy),
                        size = Size(size.width, 1.5f)
                    )
                    sy += 6f
                }
            }
        }

        // Perspective-Projected Tactile 56dp+ Hotspots for Interactive 3D Objects
        objects.forEach { obj ->
            val interactionSource = remember(obj.id) { MutableInteractionSource() }
            val isHoveredByState by interactionSource.collectIsHoveredAsState()
            val isPressed by interactionSource.collectIsPressedAsState()

            LaunchedEffect(isHoveredByState) {
                if (isHoveredByState) onObjectHover(obj)
            }
            LaunchedEffect(isHoveredByState, isPressed) {
                hoveredIds[obj.id] = isHoveredByState || isPressed
            }

            val isActiveOrHovered = activeObjectId == obj.id ||
                boostedIds[obj.id] == true ||
                hoveredIds[obj.id] == true
            val badgeScale by animateFloatAsState(
                targetValue = if (isActiveOrHovered) 1.07f else 1f,
                animationSpec = tween(durationMillis = 150),
                label = "diorama_3d_badge_${obj.id}"
            )

            val projected = projector.project(projector.worldFromNorm(obj.xFraction, obj.yFraction, y = 0.14f))
            val hotspotSize = 56.dp
            val xDp = with(density) { projected.x.toDp() } - (hotspotSize / 2)
            val yDp = with(density) { projected.y.toDp() } - (hotspotSize / 2)

            Box(
                modifier = Modifier
                    .offset(
                        x = xDp.coerceIn(4.dp, (sceneWidthDp - hotspotSize - 4.dp).coerceAtLeast(4.dp)),
                        y = yDp.coerceIn(4.dp, (sceneHeightDp - hotspotSize - 4.dp).coerceAtLeast(4.dp))
                    )
                    .size(hotspotSize)
                    .minimumInteractiveComponentSize()
                    .testTag("walk_obj_${obj.id}")
                    .semantics { contentDescription = "${obj.title} 클릭하기" }
                    .hoverable(interactionSource = interactionSource)
                    .clickable(
                        interactionSource = interactionSource,
                        indication = ripple(bounded = false, color = WarmGlow),
                        role = Role.Button,
                        onClick = { onObjectClick(obj) }
                    ),
                contentAlignment = Alignment.BottomCenter
            ) {
                val isStamped = obj.id in stampedObjectIds
                if (isActiveOrHovered) {
                    Box(
                        modifier = Modifier
                            .scale(badgeScale)
                            .background(PixelOutline)
                            .padding(1.5.dp)
                            .background(ParchmentCream)
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = if (isStamped) "${obj.shortLabel} 💮" else obj.shortLabel,
                            fontFamily = GowunDodumFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = PixelOutline
                        )
                    }
                } else if (isStamped) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .background(PixelOutline)
                            .padding(1.dp)
                            .background(CandleCore)
                            .padding(horizontal = 3.dp, vertical = 0.5.dp)
                    ) {
                        Text(text = "💮", fontSize = 8.sp)
                    }
                }
            }
        }

        // Perspective-Projected Tactile NPC Hotspot + Speech Puff
        if (roomNpc != null) {
            val npcInteraction = remember(roomNpc.id) { MutableInteractionSource() }
            val npcHovered by npcInteraction.collectIsHoveredAsState()
            val npcPressed by npcInteraction.collectIsPressedAsState()
            LaunchedEffect(npcHovered, npcPressed) {
                hoveredIds[roomNpc.id] = npcHovered || npcPressed
            }

            val phase = ((frame % 24) / 24f) * (2f * PI.toFloat())
            val patrolNormX = (roomNpc.baseXFraction + sin(phase) * roomNpc.patrolRadiusX).coerceIn(0.08f, 0.92f)
            val npcProj = projector.project(projector.worldFromNorm(patrolNormX, roomNpc.baseYFraction, y = 0.24f))
            val npcHotspotSize = 58.dp
            val npcX = with(density) { npcProj.x.toDp() } - (npcHotspotSize / 2)
            val npcY = with(density) { npcProj.y.toDp() } - (npcHotspotSize / 2)
            val currentPuff = roomNpc.speechPuffs[(frame / 8) % roomNpc.speechPuffs.size]
            val npcSelected = activeNpcId == roomNpc.id || travelerState.nearbyNpcId == roomNpc.id

            Box(
                modifier = Modifier
                    .offset(
                        x = npcX.coerceIn(4.dp, (sceneWidthDp - npcHotspotSize - 4.dp).coerceAtLeast(4.dp)),
                        y = npcY.coerceIn(4.dp, (sceneHeightDp - npcHotspotSize - 4.dp).coerceAtLeast(4.dp))
                    )
                    .size(npcHotspotSize)
                    .minimumInteractiveComponentSize()
                    .testTag("walk_npc_${roomNpc.id}")
                    .semantics { contentDescription = "${roomNpc.name}와 대화하기" }
                    .hoverable(interactionSource = npcInteraction)
                    .clickable(
                        interactionSource = npcInteraction,
                        indication = ripple(bounded = false, color = WarmGlow),
                        role = Role.Button,
                        onClick = { onNpcClick(roomNpc) }
                    ),
                contentAlignment = Alignment.TopCenter
            ) {
                Box(
                    modifier = Modifier
                        .background(PixelOutline)
                        .padding(1.dp)
                        .background(if (npcSelected) WarmGlow else CandleCore)
                        .padding(horizontal = 5.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = currentPuff,
                        fontFamily = GowunDodumFontFamily,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = PixelOutline
                    )
                }
            }
        }

        // Top-Left Retro Engine HUD Chip (6-BIT 3D / 64 COLORS + Camera Angle)
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(6.dp)
                .background(PixelOutline.copy(alpha = 0.86f))
                .padding(horizontal = 7.dp, vertical = 3.dp)
                .testTag("pixel_walk_3d_hud_badge")
        ) {
            Text(
                text = "${renderMode.badgeLabel} · ${camera.yawDeg.roundToInt()}°",
                fontFamily = PixelSilkscreenFontFamily,
                fontSize = 8.5.sp,
                color = WarmGlow
            )
        }

        // Top-Right Hint Chip
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(6.dp)
                .background(PixelOutline.copy(alpha = 0.72f))
                .padding(horizontal = 6.dp, vertical = 3.dp)
        ) {
            Text(
                text = "드래그 3D 회전",
                fontFamily = GowunDodumFontFamily,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                color = ParchmentCream
            )
        }
    }
}
