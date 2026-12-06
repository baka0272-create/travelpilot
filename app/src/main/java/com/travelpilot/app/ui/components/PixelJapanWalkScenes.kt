package com.travelpilot.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.travelpilot.app.data.model.PixelInteractiveObject
import com.travelpilot.app.data.model.PixelTownNpc
import com.travelpilot.app.data.model.PixelWalkCatalog
import com.travelpilot.app.data.model.PixelWalkRoom
import com.travelpilot.app.ui.theme.GowunDodumFontFamily
import com.travelpilot.app.ui.viewmodel.PixelTravelerState
import com.travelpilot.app.ui.viewmodel.TravelerFacing
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

// High-Detail Stardew Valley 3/4 Oblique Diorama Palette
internal val PixelOutline = Color(0xFF382012)
internal val WoodDeep = Color(0xFF4F2C16)
internal val WoodDark = Color(0xFF663A1F)
internal val WoodMid = Color(0xFF8F572E)
internal val WoodLight = Color(0xFFBA7C49)
internal val WoodHighlight = Color(0xFFE2B476)
internal val ParchmentCream = Color(0xFFFFF4D6)
internal val ParchmentWarm = Color(0xFFF2DCB4)
internal val PlasterWall = Color(0xFFF8ECD0)
internal val PlasterShadow = Color(0xFFDDC8A3)

internal val MeadowDeep = Color(0xFF4B6D2B)
internal val MeadowDark = Color(0xFF5E8236)
internal val MeadowMid = Color(0xFF79A04B)
internal val MeadowLight = Color(0xFF93B861)
internal val MeadowSunlit = Color(0xFFB3CE78)

internal val BambooDark = Color(0xFF3F6B36)
internal val BambooMid = Color(0xFF689B4C)
internal val BambooLight = Color(0xFF9AC96B)

internal val StoneDeep = Color(0xFF594F44)
internal val StoneDark = Color(0xFF726659)
internal val StoneMid = Color(0xFF9D8E7C)
internal val StoneLight = Color(0xFFC8B89C)
internal val PathCream = Color(0xFFE3CFAA)
internal val PathTan = Color(0xFFCBB18B)
internal val CobbleDark = Color(0xFF685A4D)
internal val CobbleMid = Color(0xFF837363)
internal val CobbleLight = Color(0xFFA79582)

internal val RoofSlateDeep = Color(0xFF363E47)
internal val RoofSlateDark = Color(0xFF47515C)
internal val RoofSlateMid = Color(0xFF5F6D7B)
internal val RoofSlateLight = Color(0xFF7E8E9D)
internal val RoofTerraDeep = Color(0xFF72352A)
internal val RoofTerraDark = Color(0xFF8F4839)
internal val RoofTerraMid = Color(0xFFB35F4B)
internal val RoofTerraLight = Color(0xFFD57D67)

internal val LanternAmber = Color(0xFFF29C46)
internal val LanternRedDark = Color(0xFFA83E2F)
internal val LanternRed = Color(0xFFD85742)
internal val WarmGlow = Color(0xFFFFCF70)
internal val CandleCore = Color(0xFFFFF4C4)

internal val WaterDeep = Color(0xFF4C807B)
internal val WaterMid = Color(0xFF6BA69E)
internal val WaterLight = Color(0xFF92C9BE)
internal val WaterFoam = Color(0xFFE7F5ED)
internal val SakuraDeep = Color(0xFFBA727D)
internal val SakuraPink = Color(0xFFF2B3BC)
internal val SakuraLight = Color(0xFFFDE0E4)
internal val ShadowTint = Color(0xFF2D190D)

internal const val GRID_COLS = 256f
internal const val GRID_ROWS = 160f

/**
 * Fine 256x160 pixel-snapped drawing grid for Stardew Valley-grade 3/4 diorama sprites.
 */
internal class FineDioramaGrid(
    private val scope: DrawScope
) {
    val ux: Float = scope.size.width / GRID_COLS
    val uy: Float = scope.size.height / GRID_ROWS

    fun rect(gx: Float, gy: Float, gw: Float, gh: Float, color: Color) {
        scope.drawRect(
            color = color,
            topLeft = Offset(gx * ux, gy * uy),
            size = Size(gw * ux + 0.5f, gh * uy + 0.5f)
        )
    }

    fun px(gx: Float, gy: Float, color: Color) {
        rect(gx, gy, 1f, 1f, color)
    }

    fun outlinedBox(
        gx: Float,
        gy: Float,
        gw: Float,
        gh: Float,
        fill: Color,
        outline: Color = PixelOutline,
        topHighlight: Color? = null,
        bottomShade: Color? = null
    ) {
        rect(gx, gy, gw, gh, outline)
        if (gw > 2f && gh > 2f) {
            rect(gx + 1f, gy + 1f, gw - 2f, gh - 2f, fill)
            if (topHighlight != null) {
                rect(gx + 1f, gy + 1f, gw - 2f, 1f, topHighlight)
            }
            if (bottomShade != null && gh > 4f) {
                rect(gx + 1f, gy + gh - 2f, gw - 2f, 1f, bottomShade)
            }
        }
    }

    fun shadowOval(cx: Float, cy: Float, rx: Float, ry: Float, alpha: Float = 0.24f) {
        val c = ShadowTint.copy(alpha = alpha)
        rect(cx - rx + 2f, cy - ry, (rx - 2f) * 2f, ry * 2f, c)
        rect(cx - rx, cy - ry + 1f, rx * 2f, (ry - 1f) * 2f, c)
    }

    fun ditherGlow(cx: Float, cy: Float, radius: Float, color: Color, alpha: Float) {
        rect(cx - radius, cy - radius * 0.7f, radius * 2f, radius * 1.4f, color.copy(alpha = alpha * 0.45f))
        rect(cx - radius * 0.65f, cy - radius * 0.45f, radius * 1.3f, radius * 0.9f, color.copy(alpha = alpha * 0.75f))
    }
}

/**
 * Stepped-pixel Stardew wooden RPG frame with beveled planks and gold corner rivets.
 */
fun Modifier.stardewPixelWoodFrame(
    fillColor: Color = ParchmentCream,
    outerBorder: Color = PixelOutline,
    woodColor: Color = WoodMid,
    bevelLight: Color = WoodHighlight,
    bevelShadow: Color = WoodDark,
    showRivets: Boolean = true
): Modifier = this.drawBehind {
    val p = 2.dp.toPx().roundToInt().toFloat().coerceAtLeast(2f)
    drawRect(outerBorder, Offset(p, 0f), Size(size.width - p * 2f, size.height))
    drawRect(outerBorder, Offset(0f, p), Size(size.width, size.height - p * 2f))

    drawRect(woodColor, Offset(p, p), Size(size.width - p * 2f, size.height - p * 2f))
    drawRect(bevelLight, Offset(p, p), Size(size.width - p * 2f, p))
    drawRect(bevelLight, Offset(p, p), Size(p, size.height - p * 2f))
    drawRect(bevelShadow, Offset(p, size.height - p * 2f), Size(size.width - p * 2f, p))
    drawRect(bevelShadow, Offset(size.width - p * 2f, p), Size(p, size.height - p * 2f))

    drawRect(outerBorder, Offset(p * 2f, p * 2f), Size(size.width - p * 4f, size.height - p * 4f))
    drawRect(fillColor, Offset(p * 3f, p * 3f), Size(size.width - p * 6f, size.height - p * 6f))

    if (showRivets) {
        val rivet = WarmGlow
        val rOff = p * 1.1f
        drawRect(rivet, Offset(rOff, rOff), Size(p, p))
        drawRect(rivet, Offset(size.width - rOff - p, rOff), Size(p, p))
        drawRect(rivet, Offset(rOff, size.height - rOff - p), Size(p, p))
        drawRect(rivet, Offset(size.width - rOff - p, size.height - rOff - p), Size(p, p))
    }
}

/**
 * Interactive High-Detail 256x160 Stardew Valley 3/4 Oblique Japanese Village Diorama Viewport.
 */
@Composable
fun PixelJapanWalkViewport(
    room: PixelWalkRoom,
    objects: List<PixelInteractiveObject>,
    activeObjectId: String?,
    pulseCounts: Map<String, Int>,
    isRaining: Boolean,
    isNightTime: Boolean,
    onObjectClick: (PixelInteractiveObject) -> Unit,
    onObjectHover: (PixelInteractiveObject) -> Unit = {},
    travelerState: PixelTravelerState = PixelTravelerState(),
    onGroundTap: (Float, Float) -> Unit = { _, _ -> },
    activeNpcId: String? = null,
    stampedObjectIds: Set<String> = emptySet(),
    onNpcClick: (PixelTownNpc) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val frame = rememberPixelFrame(frameCount = 24, frameDurationMs = 200)
    val boostedIds = remember { mutableStateMapOf<String, Boolean>() }
    val hoveredIds = remember { mutableStateMapOf<String, Boolean>() }
    val roomNpc = remember(room) { PixelWalkCatalog.npcsByRoom[room] }

    pulseCounts.forEach { (id, count) ->
        if (count > 0) {
            LaunchedEffect(id, count) {
                boostedIds[id] = true
                delay(1800L)
                boostedIds[id] = false
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .stardewPixelWoodFrame(fillColor = WoodDeep)
            .padding(6.dp)
            .testTag("pixel_walk_scene_viewport")
    ) {
        val sceneWidthDp = maxWidth
        val sceneHeightDp = maxHeight

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        if (size.width > 0 && size.height > 0) {
                            val normX = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                            val normY = (offset.y / size.height.toFloat()).coerceIn(0f, 1f)
                            onGroundTap(normX, normY)
                        }
                    }
                }
        ) {
            val g = FineDioramaGrid(this)
            when (room) {
                PixelWalkRoom.RYOKAN -> drawFineRyokanInteriorDiorama(
                    g = g,
                    frame = frame,
                    isRaining = isRaining,
                    isNight = isNightTime,
                    boostTatami = boostedIds["ryokan_tatami"] == true || hoveredIds["ryokan_tatami"] == true,
                    boostYukata = boostedIds["ryokan_yukata"] == true || hoveredIds["ryokan_yukata"] == true,
                    boostKaiseki = boostedIds["ryokan_kaiseki"] == true || hoveredIds["ryokan_kaiseki"] == true,
                    boostGeta = boostedIds["ryokan_geta"] == true || hoveredIds["ryokan_geta"] == true
                )
                PixelWalkRoom.ONSEN -> drawFineOnsenDiorama(
                    g = g,
                    frame = frame,
                    isRaining = isRaining,
                    isNight = isNightTime,
                    boostLantern = boostedIds["onsen_lantern"] == true || hoveredIds["onsen_lantern"] == true,
                    boostSteam = boostedIds["onsen_steam"] == true || hoveredIds["onsen_steam"] == true,
                    boostShishiodoshi = boostedIds["onsen_shishiodoshi"] == true || hoveredIds["onsen_shishiodoshi"] == true,
                    boostCat = boostedIds["onsen_cat"] == true || hoveredIds["onsen_cat"] == true
                )
                PixelWalkRoom.NIGHT_IZAKAYA -> drawFineIzakayaDiorama(
                    g = g,
                    frame = frame,
                    isRaining = isRaining,
                    boostLantern = boostedIds["izakaya_lantern"] == true || hoveredIds["izakaya_lantern"] == true,
                    boostNoren = boostedIds["izakaya_noren"] == true || hoveredIds["izakaya_noren"] == true,
                    boostVending = boostedIds["izakaya_vending"] == true || hoveredIds["izakaya_vending"] == true,
                    boostCat = boostedIds["izakaya_cat"] == true || hoveredIds["izakaya_cat"] == true
                )
                PixelWalkRoom.AIRPORT -> drawFineAirportDiorama(
                    g = g,
                    frame = frame,
                    isNight = isNightTime,
                    boostCounter = boostedIds["airport_counter"] == true || hoveredIds["airport_counter"] == true,
                    boostSecurity = boostedIds["airport_security"] == true || hoveredIds["airport_security"] == true,
                    boostEscalator = boostedIds["airport_escalator"] == true || hoveredIds["airport_escalator"] == true,
                    boostIcCard = boostedIds["airport_iccard"] == true || hoveredIds["airport_iccard"] == true
                )
                PixelWalkRoom.HOTEL -> drawFineHotelDiorama(
                    g = g,
                    frame = frame,
                    boostDesk = boostedIds["hotel_desk"] == true || hoveredIds["hotel_desk"] == true,
                    boostKey = boostedIds["hotel_key"] == true || hoveredIds["hotel_key"] == true,
                    boostBath = boostedIds["hotel_bath"] == true || hoveredIds["hotel_bath"] == true,
                    boostBreakfast = boostedIds["hotel_breakfast"] == true || hoveredIds["hotel_breakfast"] == true
                )
                PixelWalkRoom.RESTAURANT -> drawFineRestaurantDiorama(
                    g = g,
                    frame = frame,
                    boostTicket = boostedIds["restaurant_ticket"] == true || hoveredIds["restaurant_ticket"] == true,
                    boostOshibori = boostedIds["restaurant_oshibori"] == true || hoveredIds["restaurant_oshibori"] == true,
                    boostRamen = boostedIds["restaurant_ramen"] == true || hoveredIds["restaurant_ramen"] == true,
                    boostTray = boostedIds["restaurant_tray"] == true || hoveredIds["restaurant_tray"] == true
                )
            }

            // Crisp Stardew-style golden corner reticles + gentle sparkles on hovered/clicked/nearby items
            objects.forEach { obj ->
                val isHovered = hoveredIds[obj.id] == true
                val isBoosted = boostedIds[obj.id] == true
                val isActive = activeObjectId == obj.id
                val isNearby = travelerState.nearbyObjectId == obj.id
                if (isHovered || isBoosted || isActive || isNearby) {
                    drawSelectionReticleAndSparkles(
                        g = g,
                        cx = obj.xFraction * GRID_COLS,
                        cy = obj.yFraction * GRID_ROWS,
                        frame = frame,
                        intense = isHovered || isBoosted || isNearby
                    )
                }
            }

            // Living animated Japanese village resident NPC inside the diorama
            if (roomNpc != null) {
                val npcHighlight = activeNpcId == roomNpc.id ||
                    travelerState.nearbyNpcId == roomNpc.id ||
                    hoveredIds[roomNpc.id] == true
                drawAnimatedTownNpc(
                    npc = roomNpc,
                    frame = frame,
                    isHighlighted = npcHighlight
                )
            }

            // Ground click-to-walk target marker
            val tx = travelerState.targetX
            val ty = travelerState.targetY
            if (tx != null && ty != null) {
                drawWalkTargetMarker(
                    g = g,
                    cx = tx * GRID_COLS,
                    cy = ty * GRID_ROWS,
                    frame = frame
                )
            }

            // Playable 256x160 Stardew-style Traveler Character + floating '!' bubble
            drawPixelTraveler(
                g = g,
                traveler = travelerState,
                frame = frame
            )

            if (isRaining) {
                drawFineDrizzleOverlay(g = g, frame = frame)
            }
        }

        // Tactile 56dp+ Hoverable & Clickable Pixel Hotspots
        objects.forEach { obj ->
            val interactionSource = remember(obj.id) { MutableInteractionSource() }
            val isHoveredByState by interactionSource.collectIsHoveredAsState()
            val isPressed by interactionSource.collectIsPressedAsState()

            LaunchedEffect(isHoveredByState) {
                if (isHoveredByState) {
                    onObjectHover(obj)
                }
            }
            LaunchedEffect(isHoveredByState, isPressed) {
                hoveredIds[obj.id] = isHoveredByState || isPressed
            }

            val isActiveOrHovered = activeObjectId == obj.id ||
                boostedIds[obj.id] == true ||
                hoveredIds[obj.id] == true
            val badgeScale by animateFloatAsState(
                targetValue = if (isActiveOrHovered) 1.06f else 1f,
                animationSpec = tween(durationMillis = 150),
                label = "diorama_badge_${obj.id}"
            )

            val hotspotSize = 56.dp
            val xDp = (sceneWidthDp * obj.xFraction) - (hotspotSize / 2)
            val yDp = (sceneHeightDp * obj.yFraction) - (hotspotSize / 2)

            Box(
                modifier = Modifier
                    .offset(
                        x = xDp.coerceIn(4.dp, (sceneWidthDp - hotspotSize - 4.dp).coerceAtLeast(4.dp)),
                        y = yDp.coerceIn(4.dp, (sceneHeightDp - hotspotSize - 4.dp).coerceAtLeast(4.dp))
                    )
                    .size(hotspotSize)
                    .minimumInteractiveComponentSize()
                    .testTag("walk_obj_${obj.id}")
                    .semantics {
                        contentDescription = "${obj.title} 클릭하기"
                    }
                    .hoverable(interactionSource = interactionSource)
                    .pointerInput(obj.id) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent()
                                when (event.type) {
                                    PointerEventType.Enter -> {
                                        if (hoveredIds[obj.id] != true) {
                                            hoveredIds[obj.id] = true
                                            onObjectHover(obj)
                                        }
                                    }
                                    PointerEventType.Exit -> hoveredIds[obj.id] = false
                                    else -> Unit
                                }
                            }
                        }
                    }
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
                        Text(
                            text = "💮",
                            fontSize = 8.sp
                        )
                    }
                }
            }
        }

        // Tactile Resident NPC Hotspot + Periodic Floating Pixel Speech Puff
        if (roomNpc != null) {
            val npcInteraction = remember(roomNpc.id) { MutableInteractionSource() }
            val npcHovered by npcInteraction.collectIsHoveredAsState()
            val npcPressed by npcInteraction.collectIsPressedAsState()
            LaunchedEffect(npcHovered, npcPressed) {
                hoveredIds[roomNpc.id] = npcHovered || npcPressed
            }

            val npcHotspotSize = 58.dp
            val npcX = (sceneWidthDp * roomNpc.baseXFraction) - (npcHotspotSize / 2)
            val npcY = (sceneHeightDp * roomNpc.baseYFraction) - (npcHotspotSize / 2)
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
                    .semantics {
                        contentDescription = "${roomNpc.name}와 대화하기"
                    }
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
    }
}

/**
 * High-resolution 24x24 pixel NPC portrait inside Stardew wooden frame.
 */
@Composable
fun PixelLocalGuidePortrait(
    room: PixelWalkRoom,
    isTalking: Boolean,
    size: Dp = 58.dp,
    modifier: Modifier = Modifier
) {
    val frame = rememberPixelFrame(frameCount = 6, frameDurationMs = if (isTalking) 170 else 480)
    val eyeBlink = frame == 5
    val mouthOpen = isTalking && (frame % 2 == 1)

    Canvas(
        modifier = modifier
            .size(size)
            .stardewPixelWoodFrame(fillColor = ParchmentWarm, showRivets = false)
            .padding(5.dp)
    ) {
        val p = this.size.width / 24f
        val bgWarm = when (room) {
            PixelWalkRoom.RYOKAN -> Color(0xFFEAD3A9)
            PixelWalkRoom.ONSEN -> Color(0xFFCDE2DD)
            PixelWalkRoom.NIGHT_IZAKAYA -> Color(0xFFD9E1C2)
            PixelWalkRoom.AIRPORT -> Color(0xFFD2E5F3)
            PixelWalkRoom.HOTEL -> Color(0xFFECD5D8)
            PixelWalkRoom.RESTAURANT -> Color(0xFFF3E2C5)
        }
        drawRect(bgWarm, Offset.Zero, this.size)

        fun pxRect(x: Float, y: Float, w: Float, h: Float, c: Color) {
            drawRect(c, Offset(x * p, y * p), Size(w * p + 0.5f, h * p + 0.5f))
        }

        val hairDark = Color(0xFF3E2417)
        val hairMid = Color(0xFF593524)
        val hairHigh = Color(0xFF7D5037)
        val skinBase = Color(0xFFFFDFC4)
        val skinShadow = Color(0xFFF0C2A2)
        val outfitColor = when (room) {
            PixelWalkRoom.RYOKAN -> Color(0xFFC9605A)
            PixelWalkRoom.ONSEN -> Color(0xFF426A73)
            PixelWalkRoom.NIGHT_IZAKAYA -> Color(0xFF5F7A46)
            PixelWalkRoom.AIRPORT -> Color(0xFF2E5B88)
            PixelWalkRoom.HOTEL -> Color(0xFF7D2E38)
            PixelWalkRoom.RESTAURANT -> Color(0xFF47642E)
        }

        // Back hair & outline
        pxRect(5f, 3f, 14f, 13f, PixelOutline)
        pxRect(6f, 4f, 12f, 10f, hairDark)
        pxRect(7f, 4f, 10f, 3f, hairMid)
        pxRect(8f, 5f, 6f, 1f, hairHigh)

        when (room) {
            PixelWalkRoom.RYOKAN -> {
                // Okami hairpin flower
                pxRect(15f, 4f, 4f, 3f, PixelOutline)
                pxRect(16f, 5f, 2f, 1f, WarmGlow)
                pxRect(17f, 4f, 1f, 2f, SakuraPink)
            }
            PixelWalkRoom.ONSEN -> {
                // Onsen salt-pepper brow + bath towel on head
                pxRect(7f, 3f, 10f, 2.2f, ParchmentCream)
            }
            PixelWalkRoom.NIGHT_IZAKAYA, PixelWalkRoom.RESTAURANT -> {
                // Chef hachimaki headband
                pxRect(6f, 5f, 12f, 2.5f, ParchmentCream)
                pxRect(10f, 5f, 3f, 2.5f, if (room == PixelWalkRoom.NIGHT_IZAKAYA) LanternRed else MeadowDeep)
            }
            PixelWalkRoom.AIRPORT -> {
                // Airline uniform pillbox cap
                pxRect(6f, 2f, 12f, 3.5f, PixelOutline)
                pxRect(7f, 2.5f, 10f, 2.2f, Color(0xFF223654))
                pxRect(10f, 3f, 4f, 1f, LanternRed)
            }
            PixelWalkRoom.HOTEL -> {
                // Hotel concierge cap with gold trim
                pxRect(5f, 2f, 14f, 4f, PixelOutline)
                pxRect(6f, 2.5f, 12f, 2.5f, Color(0xFF7D2E38))
                pxRect(6f, 5f, 12f, 1f, WarmGlow)
                pxRect(11f, 3f, 2f, 1.5f, WarmGlow)
            }
        }

        // Face + jaw shadow + rosy cheeks
        pxRect(7f, 7f, 10f, 9f, skinBase)
        pxRect(7f, 14f, 10f, 2f, skinShadow)
        pxRect(10f, 16f, 4f, 2f, skinShadow)
        pxRect(7.5f, 12f, 2f, 1.5f, SakuraPink)
        pxRect(14.5f, 12f, 2f, 1.5f, SakuraPink)

        // Side bangs
        pxRect(6f, 7f, 2f, 7f, hairDark)
        pxRect(16f, 7f, 2f, 7f, hairDark)

        // Detailed eyes with white specular glint
        if (eyeBlink) {
            pxRect(8.5f, 11f, 2.5f, 1f, PixelOutline)
            pxRect(13f, 11f, 2.5f, 1f, PixelOutline)
        } else {
            pxRect(8.5f, 9.5f, 2f, 2.5f, PixelOutline)
            pxRect(13.5f, 9.5f, 2f, 2.5f, PixelOutline)
            pxRect(8.5f, 9.5f, 1f, 1f, Color.White)
            pxRect(13.5f, 9.5f, 1f, 1f, Color.White)
        }

        // Animated mouth
        if (mouthOpen) {
            pxRect(10.8f, 13.5f, 2.4f, 1.8f, Color(0xFFB55656))
        } else {
            pxRect(10.5f, 14f, 3f, 0.8f, WoodMid)
        }

        // Detailed kimono/uniform collar & torso
        pxRect(4f, 16.5f, 16f, 7.5f, PixelOutline)
        pxRect(5f, 17.5f, 14f, 6.5f, outfitColor)
        pxRect(9f, 17.5f, 6f, 4f, ParchmentCream)
        pxRect(10f, 17.5f, 4f, 3f, outfitColor.copy(alpha = 0.25f))
    }
}

/* ============================================================================
 *  ROOM 1: HIGH-DETAIL 3/4 OBLIQUE ONSEN RYOKAN VILLAGE DIORAMA (256x160)
 * ============================================================================ */
private fun DrawScope.drawFineOnsenDiorama(
    g: FineDioramaGrid,
    frame: Int,
    isRaining: Boolean,
    isNight: Boolean,
    boostLantern: Boolean,
    boostSteam: Boolean,
    boostShishiodoshi: Boolean,
    boostCat: Boolean
) {
    // 1. Distant Mountain Ridge & Sunlit Village Backdrop (top 18 rows)
    val skyColor = when {
        isRaining -> Color(0xFF93A79E)
        isNight -> Color(0xFF646B84)
        else -> Color(0xFFDFEAD0)
    }
    g.rect(0f, 0f, 256f, 20f, skyColor)
    // Soft rolling valley foothills
    g.rect(0f, 10f, 256f, 10f, Color(0xFF9AB080))
    g.rect(40f, 7f, 90f, 6f, Color(0xFF8AA172))
    g.rect(145f, 8f, 95f, 6f, Color(0xFF7B9364))
    g.rect(0f, 16f, 256f, 6f, MeadowDeep)

    // 2. Full 3/4 Oblique Meadow Ground with Textured Grass, Clover & Wildflowers
    drawDetailedMeadowGround(g, frame, topY = 20f)

    // 3. Stepping Stone Courtyard & Curved Cobble Path linking Ryokan Porch -> Onsen -> Cat
    drawDetailedSteppingPath(
        g,
        listOf(
            74f to 86f, 88f to 93f, 95f to 105f, 82f to 116f,
            62f to 124f, 98f to 132f, 134f to 136f, 170f to 133f
        )
    )

    // 4. Low Mossy River-Stone Retaining Walls (`돌담`) with Individual Shaded Boulders & Ivy
    drawDetailedStoneWall(g, startX = 148f, startY = 36f, length = 94f)
    drawDetailedStoneWall(g, startX = 172f, startY = 139f, length = 74f)
    drawWoodenGardenFence(g, startX = 4f, startY = 132f, count = 4)

    // 5. Lush Bamboo Grove behind Shishi-odoshi (Top-Right & Right) + Swaying Trees
    drawBambooGrove(g, startX = 194f, baseY = 58f, stalks = 5, frame = frame)
    drawLushStardewTree(g, cx = 22f, cy = 54f, frame = frame, isSakura = true)
    drawLushStardewTree(g, cx = 232f, cy = 38f, frame = frame + 4, isSakura = false)
    drawLushStardewTree(g, cx = 178f, cy = 28f, frame = frame + 9, isSakura = true)

    // 6. High-Detail 3/4 Wooden Onsen Ryokan Building (`목조 료칸`)
    // Ground ambient shadow
    g.rect(36f, 82f, 108f, 9f, ShadowTint.copy(alpha = 0.25f))
    // 3/4 Right-hand oblique side wall + wooden shoji vent
    g.outlinedBox(122f, 30f, 20f, 52f, WoodDark, topHighlight = WoodMid)
    g.outlinedBox(127f, 44f, 10f, 14f, WoodDeep)
    g.rect(128f, 48f, 8f, 1f, WoodLight)
    g.rect(128f, 52f, 8f, 1f, WoodLight)

    // Front Timber & White Shikkui Plaster Ryokan Facade
    g.outlinedBox(40f, 32f, 83f, 50f, WoodMid, topHighlight = WoodLight)
    g.rect(44f, 44f, 75f, 19f, PlasterWall)
    g.rect(44f, 44f, 75f, 2f, PlasterShadow)
    // Vertical cedar pillar beams
    listOf(44f, 67f, 94f, 117f).forEach { bx ->
        g.rect(bx, 44f, 2.5f, 20f, WoodDark)
    }
    // Glowing Amber Shoji Sliding Doors with Fine Lattice Grid!
    val windowGlow = if (frame % 12 < 6) WarmGlow else CandleCore
    g.outlinedBox(48f, 46f, 17f, 15f, windowGlow)
    for (wx in 52..62 step 4) g.rect(wx.toFloat(), 46f, 1f, 15f, WoodDark)
    for (wy in 50..58 step 4) g.rect(48f, wy.toFloat(), 17f, 1f, WoodDark)

    g.outlinedBox(98f, 46f, 17f, 15f, windowGlow)
    for (wx in 102..112 step 4) g.rect(wx.toFloat(), 46f, 1f, 15f, WoodDark)
    for (wy in 50..58 step 4) g.rect(98f, wy.toFloat(), 17f, 1f, WoodDark)

    // Raised Cedar Engawa Veranda Porch + Plank Seams + Wooden Entrance Steps + Red Zabuton Cushion
    g.outlinedBox(42f, 69f, 80f, 13f, WoodLight, topHighlight = WoodHighlight, bottomShade = WoodDark)
    for (p in 0..14) {
        g.rect(46f + p * 5f, 70f, 1f, 10f, WoodMid)
    }
    // Shoe-stone step & slippers at doorway
    g.outlinedBox(74f, 81f, 16f, 5f, StoneLight, outline = StoneDeep)
    g.px(78f, 82f, LanternRed)
    g.px(83f, 82f, LanternRed)
    // Red tea-seat zabuton + tiny green tea cup on veranda!
    g.outlinedBox(102f, 71f, 11f, 7f, LanternRed, topHighlight = Color(0xFFF4897B))
    g.outlinedBox(115f, 72f, 4f, 4f, ParchmentCream)
    g.px(116f, 73f, BambooMid)

    // Entrance Doorway + Gently Waving Traditional Onsen Noren (ゆ)
    g.outlinedBox(70f, 63f, 24f, 16f, WoodDeep)
    g.rect(72f, 65f, 20f, 12f, windowGlow.copy(alpha = 0.85f))
    val ryokanWave = if (frame % 10 < 5) 0f else 1.2f
    for (n in 0..3) {
        val nx = 71f + n * 5.5f + ryokanWave * 0.5f
        g.outlinedBox(nx, 62f, 5f, 9f, ParchmentCream, topHighlight = Color.White, bottomShade = PlasterShadow)
        g.px(nx + 2f, 66f, LanternRed)
        g.px(nx + 2f, 67f, LanternRed)
    }

    // Intricate Multi-Row Kawara Slate Roof + White Ridge Cap + Timber Rafters
    // Eaves underside rafters
    for (rx in 34..144 step 6) {
        g.rect(rx.toFloat(), 32f, 2f, 3f, WoodDeep)
    }
    g.outlinedBox(32f, 22f, 116f, 12f, RoofSlateMid, topHighlight = RoofSlateLight, bottomShade = RoofSlateDeep)
    g.outlinedBox(40f, 14f, 100f, 10f, RoofSlateDark, topHighlight = RoofSlateMid)
    // Staggered curved roof tile lines
    for (tx in 35..143 step 5) {
        g.rect(tx.toFloat(), 24f, 1.5f, 8f, RoofSlateDeep)
        g.px(tx.toFloat(), 31f, RoofSlateLight)
    }
    // White Plaster Ridge Beam + Shachihoko/Onigawara Roof Finials
    g.outlinedBox(42f, 12f, 96f, 4f, ParchmentCream)
    g.outlinedBox(40f, 10f, 5f, 6f, RoofSlateLight)
    g.outlinedBox(135f, 10f, 5f, 6f, RoofSlateLight)
    // Hanging Wooden Ryokan Onsen Crest (`♨`)
    g.outlinedBox(78f, 25f, 10f, 9f, ParchmentCream, topHighlight = Color.White)
    g.px(80f, 28f, LanternRed)
    g.px(82.5f, 27f, LanternRed)
    g.px(85f, 28f, LanternRed)
    g.rect(80f, 30f, 6f, 1.5f, LanternRed)

    // 7. Porch Hanging Lantern & Wooden Post [Interactive: onsen_lantern at (64, 67.2)]
    drawFineLanternPost(
        g = g,
        x = 61f,
        y = 55f,
        frame = frame,
        isRed = true,
        isBoosted = boostLantern
    )
    // Carved Stone Garden Toro Lantern beside Courtyard Steps
    drawStoneGardenLantern(g, cx = 104f, cy = 84f, frame = frame)

    // 8. 3/4 Oblique Boulder-Lined Outdoor Rotenburo (`노천탕`) [Interactive: onsen_steam at (143.4, 107.2)]
    val bathX = 112f
    val bathY = 86f
    g.shadowOval(146f, 118f, 38f, 16f, alpha = 0.25f)
    // Multi-stone boulder ring with top sunlit moss/stone faces
    val boulders = listOf(
        Triple(108f, 89f, 15f), Triple(121f, 84f, 17f), Triple(137f, 82f, 19f), Triple(155f, 84f, 18f),
        Triple(170f, 90f, 16f), Triple(172f, 101f, 15f), Triple(162f, 111f, 18f), Triple(144f, 114f, 20f),
        Triple(124f, 112f, 18f), Triple(109f, 104f, 15f)
    )
    boulders.forEachIndexed { idx, (bx, by, bw) ->
        g.outlinedBox(bx, by, bw, 11f, StoneMid, topHighlight = StoneLight, bottomShade = StoneDeep)
        if (idx % 3 == 0) {
            g.rect(bx + 2f, by + 2f, 5f, 2f, MeadowDark) // Mossy rock patch
        }
    }
    // Deep & Mid Turquoise Hot Spring Water Basin + Submerged Rock Ledge
    g.outlinedBox(bathX + 5f, bathY + 6f, 60f, 26f, WaterDeep)
    g.rect(bathX + 7f, bathY + 8f, 56f, 21f, WaterMid)
    g.rect(bathX + 10f, bathY + 10f, 50f, 15f, WaterLight.copy(alpha = 0.35f))
    // Hinoki Wood Bath Bucket, Folded White Towel & Floating Yuzu Citrons
    g.outlinedBox(bathX + 12f, bathY + 23f, 9f, 6f, WoodHighlight, topHighlight = ParchmentCream)
    g.rect(bathX + 14f, bathY + 25f, 5f, 2f, WoodDark)
    g.outlinedBox(bathX + 24f, bathY + 26f, 7f, 3f, ParchmentCream) // Folded towel on rock rim
    g.px(bathX + 49f, bathY + 14f, WarmGlow)
    g.px(bathX + 53f, bathY + 18f, WarmGlow)
    g.px(bathX + 44f, bathY + 20f, LanternAmber)

    // Animated Water Shimmer & Concentric Ripple Rings
    for (wIdx in 0..4) {
        val rippleShift = ((frame + wIdx * 5) % 12) * 1.1f
        g.rect(bathX + 14f + rippleShift, bathY + 11f + wIdx * 4f, 11f, 1.5f, WaterFoam)
        g.rect(bathX + 17f + rippleShift, bathY + 12f + wIdx * 4f, 5f, 1f, CandleCore.copy(alpha = 0.55f))
    }

    // Layered Swirling Volumetric Pixel Steam Plumes (`모락모락 피어오르는 픽셀 김`)
    val steamCount = if (boostSteam) 10 else 6
    for (s in 0 until steamCount) {
        val phase = (frame + s * 4) % 18
        val driftX = sin(((frame + s * 3) / 10f) * PI).toFloat() * 3.2f
        val sx = bathX + 13f + (s % 5) * 10.5f + driftX
        val sy = bathY + 14f - phase * (if (boostSteam) 2.2f else 1.7f)
        val alpha = (0.86f - phase * 0.042f).coerceAtLeast(0.14f)
        g.rect(sx, sy, 6f, 3.5f, ParchmentCream.copy(alpha = alpha))
        g.rect(sx + 1.5f, sy - 2f, 4f, 2f, ParchmentCream.copy(alpha = alpha * 0.78f))
        g.px(sx + 3f, sy - 3.5f, Color.White.copy(alpha = alpha * 0.6f))
    }

    // 9. Detailed Bamboo Shishi-odoshi Fountain & Pebble Catch Basin [Interactive: onsen_shishiodoshi at (204.8, 115.2)]
    val shX = 197f
    val shY = 101f
    g.shadowOval(shX + 8f, shY + 18f, 14f, 6f)
    g.outlinedBox(shX - 8f, shY + 9f, 20f, 11f, StoneMid, topHighlight = StoneLight, bottomShade = StoneDeep)
    g.rect(shX - 5f, shY + 11f, 14f, 6f, WaterMid)
    // River pebbles beside basin
    g.outlinedBox(shX - 10f, shY + 16f, 5f, 4f, StoneDark)
    g.outlinedBox(shX + 10f, shY + 15f, 5f, 4f, StoneLight)
    // Bamboo feed spout & segmented pivot tube
    g.outlinedBox(shX + 11f, shY - 4f, 5f, 18f, BambooDark, topHighlight = BambooLight)
    g.rect(shX + 12f, shY + 3f, 3f, 1f, BambooMid)
    val isDipping = boostShishiodoshi || (frame % 16 in 11..13)
    val tiltY = if (isDipping) 4f else 0f
    g.outlinedBox(shX - 2f, shY + 2f + tiltY, 17f, 5f, BambooLight, topHighlight = ParchmentCream)
    g.rect(shX + 5f, shY + 3f + tiltY, 1f, 3f, BambooDark) // Bamboo joint ring
    if (isDipping) {
        g.px(shX - 4f, shY + 7f, WaterFoam)
        g.px(shX - 6f, shY + 10f, WaterFoam)
        g.rect(shX - 4f, shY + 13f, 8f, 1.5f, WaterFoam)
    }

    // 10. Courtyard Calico Cat (`타마`) on Warm Woven Mat [Interactive: onsen_cat at (61.4, 123.2)]
    g.outlinedBox(51f, 125f, 22f, 11f, WoodHighlight, topHighlight = ParchmentCream, bottomShade = WoodMid)
    g.rect(53f, 127f, 18f, 7f, Color(0xFFD7BC8A))
    drawDetailedCat(
        g = g,
        x = 56f,
        y = 113f,
        frame = frame,
        isGinger = false,
        hasStationCap = false,
        isBoosted = boostCat
    )

    // 11. Floating Sakura Petals & Sunlit Firefly Specks
    drawAmbientPetalsAndFireflies(g, frame, includeFireflies = isNight)
}

/* ============================================================================
 *  ROOM 2: HIGH-DETAIL 3/4 OBLIQUE COZY IZAKAYA COURTYARD DIORAMA (256x160)
 * ============================================================================ */
private fun DrawScope.drawFineIzakayaDiorama(
    g: FineDioramaGrid,
    frame: Int,
    isRaining: Boolean,
    boostLantern: Boolean,
    boostNoren: Boolean,
    boostVending: Boolean,
    boostCat: Boolean
) {
    // 1. Warm Evening Twilight Sky & Distant Roof Silhouettes (top 20 rows)
    val duskSky = if (isRaining) Color(0xFF535D6B) else Color(0xFF474966)
    g.rect(0f, 0f, 256f, 22f, duskSky)
    g.rect(145f, 10f, 44f, 12f, Color(0xFF3E464D)) // Distant town roof silhouette
    g.rect(0f, 17f, 256f, 6f, Color(0xFF445736))

    // 2. Full 3/4 Oblique Cobblestone Courtyard + Olive Flowerbed Borders
    g.rect(0f, 22f, 256f, 138f, CobbleDark)
    g.rect(0f, 22f, 22f, 138f, MeadowDeep)
    g.rect(230f, 22f, 26f, 138f, MeadowDeep)
    // Grass overhang tufts
    for (gy in 26..152 step 12) {
        g.rect(19f, gy.toFloat(), 5f, 6f, MeadowDark)
        g.rect(228f, (gy + 4).toFloat(), 5f, 6f, MeadowDark)
    }
    // Hand-laid 3/4 shaded cobblestones
    for (row in 0..17) {
        val py = 24f + row * 7.5f
        val stagger = if (row % 2 == 0) 0f else 6f
        for (col in 0..16) {
            val px = 24f + col * 12f + stagger
            if (px < 224f) {
                val stoneColor = when ((row + col) % 4) {
                    0 -> CobbleLight
                    1 -> CobbleMid
                    2 -> Color(0xFF8E7C6B)
                    else -> CobbleMid
                }
                g.rect(px, py, 10f, 5.5f, stoneColor)
                g.rect(px, py, 10f, 1f, Color(0xFFBBA892))
            }
        }
    }

    // 3. Stone Courtyard Retaining Wall (`돌담`) & Potted Olive Trees
    drawDetailedStoneWall(g, startX = 152f, startY = 34f, length = 76f)
    drawLushStardewTree(g, cx = 232f, cy = 44f, frame = frame, isSakura = false)

    // 4. Intricate 3/4 Wooden Izakaya Tavern (`선술집`)
    g.rect(24f, 84f, 124f, 9f, ShadowTint.copy(alpha = 0.30f))
    // 3/4 Shaded Right Timber Wall
    g.outlinedBox(128f, 28f, 20f, 57f, WoodDeep, topHighlight = WoodDark)
    // Main Tavern Front Timber Wall
    g.outlinedBox(28f, 32f, 101f, 53f, WoodMid, topHighlight = WoodLight)
    // Horizontal cedar siding planks
    for (wy in 38..80 step 5) {
        g.rect(30f, wy.toFloat(), 97f, 1f, WoodDark)
    }

    // Glowing Interior Counter Bar Window with Visible Sake Bottles!
    val interiorGlow = if (boostNoren || frame % 12 < 6) CandleCore else WarmGlow
    g.ditherGlow(66f, 64f, radius = 36f, color = WarmGlow, alpha = 0.16f)
    g.outlinedBox(34f, 49f, 28f, 22f, interiorGlow)
    // Sake bottles silhouette inside window
    for (b in 0..3) {
        g.rect(37f + b * 6f, 57f, 3f, 8f, MeadowDeep)
        g.rect(38f + b * 6f, 54f, 1.5f, 3f, LanternRed)
    }
    g.rect(34f, 65f, 28f, 2f, WoodDark) // Interior bar counter
    g.rect(47f, 49f, 1.5f, 22f, WoodDark) // Window mullion

    // Outdoor Wooden Bar Counter + 2 Round Stools + Menu Board Stand
    g.outlinedBox(35f, 74f, 26f, 6f, WoodLight, topHighlight = WoodHighlight)
    g.outlinedBox(38f, 83f, 7f, 6f, WoodMid, topHighlight = WoodHighlight)
    g.outlinedBox(51f, 83f, 7f, 6f, WoodMid, topHighlight = WoodHighlight)
    // A-frame wooden chalkboard menu outside door
    g.outlinedBox(120f, 72f, 11f, 15f, WoodDark, topHighlight = WoodLight)
    g.rect(122f, 74f, 7f, 8f, MeadowDeep)
    g.rect(123f, 76f, 5f, 1f, ParchmentCream)
    g.rect(123f, 79f, 4f, 1f, WarmGlow)

    // Tavern Doorway + Glowing Welcome
    g.outlinedBox(72f, 54f, 44f, 29f, interiorGlow)

    // Terracotta Clay Tile Roof + White Plaster Ridge + Chimney Smoking Gently
    for (rx in 22..148 step 6) g.rect(rx.toFloat(), 32f, 2f, 3f, WoodDeep)
    g.outlinedBox(20f, 21f, 130f, 12f, RoofTerraMid, topHighlight = RoofTerraLight, bottomShade = RoofTerraDeep)
    g.outlinedBox(28f, 13f, 114f, 10f, RoofTerraDark, topHighlight = RoofTerraMid)
    for (tx in 24..144 step 5) {
        g.rect(tx.toFloat(), 23f, 1.5f, 8f, RoofTerraDeep)
        g.px(tx.toFloat(), 30f, RoofTerraLight)
    }
    g.outlinedBox(30f, 11f, 110f, 3f, ParchmentCream)
    // Brick Chimney + Puffs of Cozy Kitchen Smoke
    g.outlinedBox(46f, 4f, 9f, 9f, StoneDark, topHighlight = StoneMid)
    for (s in 0..2) {
        val off = (frame + s * 4) % 12
        g.rect(48f + off * 0.5f, 2f - off * 0.35f, 5f, 3f, ParchmentCream.copy(alpha = (0.72f - off * 0.05f).coerceAtLeast(0.15f)))
    }

    // 5. Animated Waving 4-Panel Izakaya Noren Curtain (`노렌`) [Interactive: izakaya_noren at (112.6, 89.6)]
    val norenWave = if (boostNoren) sin((frame / 10f) * PI).toFloat() * 2.2f else (if (frame % 8 < 4) 1.0f else -0.4f)
    for (idx in 0..3) {
        val nx = 74f + idx * 10.5f + norenWave
        val nh = if (boostNoren) 14f else 18f
        g.outlinedBox(nx, 54f, 9f, nh, Color(0xFF4B6743), topHighlight = MeadowLight, bottomShade = MeadowDeep)
        g.outlinedBox(nx + 2.5f, 59f, 4f, 4f, ParchmentCream)
    }

    // 6. Glowing Akachochin Lanterns & Timber Eaves [Interactive: izakaya_lantern at (51.2, 68.8)]
    drawFineLanternPost(
        g = g,
        x = 46f,
        y = 52f,
        frame = frame,
        isRed = true,
        isBoosted = boostLantern
    )
    // Second hanging lantern on left corner
    val pairSway = if (boostLantern) sin((frame / 8f) * PI).toFloat() * 1.4f else 0f
    g.outlinedBox(31f + pairSway, 53f, 8f, 12f, LanternRed, topHighlight = WarmGlow, bottomShade = LanternRedDark)
    g.rect(33f + pairSway, 57f, 4f, 4f, CandleCore)

    // 7. Ornate Courtyard Cast-Iron Streetlamp + Overhead Fairy Lights
    drawFineStreetLamp(g, cx = 166f, cy = 44f, frame = frame)
    for (i in 0..14) {
        val fx = 52f + i * 11f
        val sag = sin((i / 14f) * PI).toFloat() * 7f
        val fy = 22f + sag
        g.rect(fx - 2f, fy - 1f, 11f, 1f, PixelOutline)
        val bulbColor = if ((frame + i) % 6 < 4) CandleCore else WarmGlow
        g.rect(fx, fy, 2f, 2f, bulbColor)
    }

    // 8. Detailed 3/4 Retro Beverage Vending Machine [Interactive: izakaya_vending at (199.7, 99.2)]
    val vmX = 186f
    val vmY = 66f
    g.shadowOval(vmX + 14f, vmY + 47f, 18f, 6f)
    g.outlinedBox(vmX + 22f, vmY + 2f, 8f, 44f, StoneMid, bottomShade = StoneDeep) // 3/4 depth side
    g.outlinedBox(vmX, vmY, 24f, 46f, ParchmentWarm, topHighlight = ParchmentCream, bottomShade = PathTan)
    // Illuminated pastel drink showcase + price strips + glowing marquee
    val vmGlow = if (boostVending && frame % 2 == 0) CandleCore else Color(0xFFE0F1CE)
    g.ditherGlow(vmX + 12f, vmY + 14f, radius = 16f, color = vmGlow, alpha = 0.25f)
    g.outlinedBox(vmX + 3f, vmY + 4f, 18f, 16f, vmGlow)
    val canCols = listOf(LanternRed, MeadowMid, WarmGlow, WaterMid)
    for (r in 0..1) {
        for (c in 0..3) {
            g.outlinedBox(
                vmX + 4.5f + c * 4f,
                vmY + 5.5f + r * 6f,
                3f,
                4.5f,
                canCols[(r + c) % canCols.size]
            )
        }
        g.rect(vmX + 4f, vmY + 10.5f + r * 6f, 16f, 1f, PixelOutline)
    }
    // Coin slot, selection panel, & dispensing flap
    g.outlinedBox(vmX + 16f, vmY + 23f, 5f, 7f, StoneMid)
    g.px(vmX + 18f, vmY + 25f, LanternRed)
    g.outlinedBox(vmX + 4f, vmY + 34f, 16f, 7f, PixelOutline)
    if (boostVending) {
        g.outlinedBox(vmX + 9f, vmY + 36f, 6f, 4f, WaterFoam)
    }

    // 9. Wooden Sake Crates with Bottles + Ginger Tabby Cat [Interactive: izakaya_cat at (158.7, 128.0)]
    g.shadowOval(158f, 137f, 16f, 6f)
    g.outlinedBox(146f, 120f, 22f, 16f, WoodMid, topHighlight = WoodLight, bottomShade = WoodDark)
    g.rect(147f, 126f, 20f, 1.5f, WoodDark)
    g.rect(147f, 131f, 20f, 1.5f, WoodDark)
    // Glass bottle necks peeking out from crate side
    g.outlinedBox(169f, 125f, 8f, 10f, WoodDark)
    g.px(171f, 123f, BambooMid)
    g.px(174f, 123f, BambooMid)
    drawDetailedCat(
        g = g,
        x = 152f,
        y = 107f,
        frame = frame,
        isGinger = true,
        hasStationCap = false,
        isBoosted = boostCat
    )

    // Warm golden evening fireflies hovering over side grass & shrubs
    drawAmbientPetalsAndFireflies(g, frame, includeFireflies = true)
}

/* ============================================================================
 *  ROOM 3: HIGH-DETAIL 3/4 OBLIQUE COUNTRYSIDE STATION DIORAMA (256x160)
 * ============================================================================ */
private fun DrawScope.drawFineStationDiorama(
    g: FineDioramaGrid,
    frame: Int,
    isRaining: Boolean,
    isNight: Boolean,
    boostFurin: Boolean,
    boostCrossing: Boolean,
    boostTrain: Boolean,
    boostCat: Boolean
) {
    // 1. Scenic Top Horizon Strip (Snow-Capped Mt. Fuji, Rolling Hills & Puffy Pixel Clouds)
    val skyColor = when {
        isRaining -> Color(0xFF90A39F)
        isNight -> Color(0xFF606782)
        else -> Color(0xFFD6E8D4)
    }
    g.rect(0f, 0f, 256f, 26f, skyColor)
    val drift = (frame / 24f) * 26f
    drawPixelCloud(g, x = 88f + drift, y = 4f)
    drawPixelCloud(g, x = 18f + drift * 0.6f, y = 7f)
    // Distant Mt. Fuji
    g.rect(152f, 16f, 62f, 11f, Color(0xFF7D9385))
    g.rect(162f, 10f, 42f, 7f, Color(0xFF8CA294))
    g.rect(170f, 5f, 26f, 6f, ParchmentCream)
    g.rect(174f, 3f, 18f, 3f, Color.White)

    // 2. Full 3/4 Oblique Countryside Meadow with Wildflowers
    drawDetailedMeadowGround(g, frame, topY = 25f)

    // 3. Raised Cobblestone Station Platform (`승강장`) + Tactile Safety Strip + Side Road
    g.rect(0f, 106f, 156f, 54f, PathCream)
    g.rect(0f, 106f, 156f, 4f, WarmGlow) // Yellow safety blocks
    for (p in 0..14) {
        g.rect(p * 10f + 4f, 107f, 1f, 2f, CobbleDark)
    }
    g.rect(0f, 104f, 156f, 2f, StoneDeep)
    // Platform paver pattern
    for (r in 0..4) {
        val py = 114f + r * 9f
        for (c in 0..11) {
            val px = c * 13f + (if (r % 2 == 0) 0f else 6f)
            if (px < 146f) {
                g.rect(px, py, 10f, 6f, PathTan)
                g.rect(px, py, 10f, 1f, ParchmentCream)
            }
        }
    }
    // Winding cobblestone road approaching crossing on right
    drawDetailedSteppingPath(g, listOf(188f to 118f, 194f to 132f, 200f to 146f))

    // 4. Mossy Stone Wall (`돌담`), Hydrangea Flowerbed & Lush Trees
    drawDetailedStoneWall(g, startX = 162f, startY = 34f, length = 76f)
    drawLushStardewTree(g, cx = 232f, cy = 44f, frame = frame, isSakura = true)
    drawLushStardewTree(g, cx = 14f, cy = 42f, frame = frame + 6, isSakura = false)

    // 5. High-Detail 3/4 Rural Wooden Train Station House (`시골 간이역`)
    g.rect(20f, 70f, 88f, 7f, ShadowTint.copy(alpha = 0.25f))
    // Right oblique side wall
    g.outlinedBox(88f, 28f, 16f, 42f, WoodDark, topHighlight = WoodMid)
    // Cream plaster + lower timber wainscotting front facade
    g.outlinedBox(24f, 30f, 65f, 40f, PlasterWall, topHighlight = Color.White)
    g.outlinedBox(24f, 52f, 65f, 18f, WoodMid, topHighlight = WoodLight)
    for (vx in 28..84 step 5) g.rect(vx.toFloat(), 54f, 1f, 14f, WoodDark)
    // Ticket window with interior lamp + Stationmaster Signboard + Round Analog Clock
    g.outlinedBox(31f, 39f, 17f, 13f, Color(0xFF4F697D))
    g.rect(33f, 41f, 13f, 9f, WarmGlow.copy(alpha = 0.55f))
    g.outlinedBox(55f, 36f, 10f, 10f, ParchmentCream) // Station Clock
    g.px(59.5f, 38f, PixelOutline)
    g.rect(59.5f, 39f, 1f, 3f, PixelOutline)
    g.rect(60f, 41f, 2.5f, 1f, PixelOutline)
    g.outlinedBox(70f, 40f, 17f, 8f, MeadowMid, topHighlight = MeadowLight) // Green station name sign
    g.rect(72f, 43f, 13f, 2f, ParchmentCream)
    // Timber roof with overlapping slate tiles + gable wood trim
    for (rx in 20..102 step 6) g.rect(rx.toFloat(), 30f, 2f, 3f, WoodDeep)
    g.outlinedBox(18f, 21f, 90f, 10f, RoofSlateMid, topHighlight = RoofSlateLight, bottomShade = RoofSlateDeep)
    g.outlinedBox(26f, 14f, 74f, 8f, RoofSlateDark, topHighlight = RoofSlateMid)
    for (tx in 22..102 step 5) {
        g.rect(tx.toFloat(), 22f, 1.5f, 7f, RoofSlateDeep)
    }

    // 6. Detailed Glass Furin Wind Chime (`후린`) hanging from Eaves [Interactive: station_furin at (64.0, 59.2)]
    val fSway = if (boostFurin) sin((frame / 8f) * PI).toFloat() * 3.2f else (if (frame % 10 < 5) 0.9f else -0.6f)
    val fx = 62f
    val fy = 43f
    g.rect(fx + 2f, fy, 1f, 3f, PixelOutline)
    g.outlinedBox(fx - 1f + fSway * 0.4f, fy + 3f, 7f, 6f, WaterFoam, topHighlight = Color.White)
    g.rect(fx + fSway * 0.4f, fy + 6f, 5f, 1.5f, WaterMid) // Painted wave band
    g.outlinedBox(fx + 0.5f + fSway, fy + 10f, 4f, 9f, LanternRed, topHighlight = WarmGlow)
    if (boostFurin || frame % 12 in 0..3) {
        g.px(fx + 8f + fSway, fy + 4f, WarmGlow)
        g.px(fx + 10f + fSway, fy + 2f, LanternAmber)
        g.px(fx + 9f + fSway, fy + 3f, WarmGlow)
    }

    // 7. Gravel Ballast Bed, Wooden Sleepers & Gleaming Steel Rails
    g.rect(0f, 80f, 256f, 20f, StoneMid)
    g.rect(0f, 80f, 256f, 2f, StoneLight)
    for (tie in 0..42) {
        g.rect(tie * 6f, 82f, 3f, 16f, WoodDeep)
    }
    g.rect(0f, 84f, 256f, 2f, StoneLight)
    g.rect(0f, 94f, 256f, 2f, StoneLight)

    // 8. Detailed 2-Car Enoden-Style Olive-Cream Local Train [Interactive: station_train at (133.1, 102.4)]
    val trainStep = if (boostTrain) (frame * 2) % 24 else frame
    val trainX = -96f + (trainStep / 24f) * 372f
    val trainY = 72f
    for (car in 0..1) {
        val cx = trainX + car * 50f
        g.shadowOval(cx + 23f, trainY + 24f, 23f, 3.5f)
        // Roof pantograph & cream vent pods
        g.outlinedBox(cx + 12f, trainY - 3f, 10f, 3f, StoneLight)
        g.rect(cx + 31f, trainY - 4f, 6f, 1.5f, PixelOutline)
        g.rect(cx + 33f, trainY - 3f, 2f, 3f, StoneDark)
        // Olive & Cream Retro Body
        g.outlinedBox(cx, trainY, 47f, 22f, MeadowDeep, topHighlight = MeadowMid)
        g.rect(cx + 1.5f, trainY + 5f, 44f, 9f, ParchmentCream)
        g.rect(cx + 1.5f, trainY + 14f, 44f, 2f, WarmGlow)
        // Windows with warm passenger cabin glow
        for (win in 0..4) {
            g.outlinedBox(cx + 4f + win * 8.2f, trainY + 6f, 6f, 6.5f, Color(0xFF4F6670))
            g.rect(cx + 5f + win * 8.2f, trainY + 7f, 2f, 2f, WarmGlow.copy(alpha = 0.65f))
        }
        // Detailed Wheel Bogies
        g.outlinedBox(cx + 5f, trainY + 21f, 8f, 4f, PixelOutline)
        g.outlinedBox(cx + 33f, trainY + 21f, 8f, 4f, PixelOutline)
        g.px(cx + 7f, trainY + 22.5f, StoneLight)
        g.px(cx + 35f, trainY + 22.5f, StoneLight)
    }
    if (boostTrain) {
        g.ditherGlow(trainX + 105f, trainY + 12f, radius = 16f, color = WarmGlow, alpha = 0.45f)
    }

    // 9. Detailed Fumikiri Railway Crossing (`건널목`) + Crossbuck [Interactive: station_crossing at (199.7, 89.6)]
    val crX = 198f
    val crY = 62f
    g.shadowOval(crX + 2f, crY + 40f, 9f, 4f)
    g.outlinedBox(crX, crY, 5f, 40f, WarmGlow, topHighlight = CandleCore)
    g.rect(crX + 1f, crY + 25f, 3f, 4f, PixelOutline)
    g.rect(crX + 1f, crY + 33f, 3f, 4f, PixelOutline)
    // Diagonal X crossbuck sign on pole top
    g.rect(crX - 3f, crY + 1f, 11f, 2f, ParchmentCream)
    g.rect(crX - 2f, crY + 2f, 9f, 1f, PixelOutline)
    // Alternating red signal lamps
    val leftBlink = if (boostCrossing) frame % 2 == 0 else frame % 8 < 4
    g.outlinedBox(crX - 7f, crY + 7f, 19f, 8f, PixelOutline)
    g.rect(crX - 5f, crY + 9f, 5f, 4f, if (leftBlink) Color(0xFFFF6B5B) else Color(0xFF7D3E38))
    g.rect(crX + 5f, crY + 9f, 5f, 4f, if (!leftBlink) Color(0xFFFF6B5B) else Color(0xFF7D3E38))
    // Striped barrier arm
    val barrierDown = boostCrossing || (frame in 10..18)
    for (seg in 0..6) {
        val barColor = if (seg % 2 == 0) WarmGlow else PixelOutline
        if (barrierDown) {
            g.rect(crX - 6f - seg * 5.2f, crY + 29f, 5.2f, 3.5f, barColor)
        } else {
            g.rect(crX - 3f - seg * 2.5f, crY + 26f - seg * 4f, 4f, 4f, barColor)
        }
    }

    // 10. Vintage Red Japanese Postbox, Platform Bench, Flower Planter & Stationmaster Cat [Interactive: station_cat at (56.3, 120.0)]
    // Vintage Red Cylinder Postbox on Platform
    g.shadowOval(18f, 127f, 6f, 2.5f)
    g.outlinedBox(14f, 108f, 8f, 18f, LanternRed, topHighlight = WarmGlow, bottomShade = LanternRedDark)
    g.rect(16f, 113f, 4f, 1.5f, PixelOutline)
    // Wooden waiting bench + Flowerbed
    g.shadowOval(102f, 131f, 15f, 4f)
    g.outlinedBox(88f, 117f, 28f, 13f, WoodMid, topHighlight = WoodHighlight, bottomShade = WoodDark)
    g.rect(89f, 123f, 26f, 2f, WoodDark)
    // Hydrangea planter next to bench
    g.outlinedBox(120f, 121f, 14f, 9f, WoodDark)
    g.rect(121f, 117f, 12f, 6f, MeadowMid)
    g.px(123f, 118f, WaterLight)
    g.px(127f, 117f, SakuraPink)
    g.px(130f, 119f, WaterLight)

    drawFineStreetLamp(g, cx = 136f, cy = 94f, frame = frame)
    drawDetailedCat(
        g = g,
        x = 52f,
        y = 111f,
        frame = frame,
        isGinger = false,
        hasStationCap = true,
        isBoosted = boostCat
    )
}

/* ============================================================================
 *  HIGH-DETAIL 256x160 PIXEL SPRITE & ENVIRONMENT HELPERS
 * ============================================================================ */

private fun drawDetailedMeadowGround(g: FineDioramaGrid, frame: Int, topY: Float) {
    g.rect(0f, topY, 256f, GRID_ROWS - topY, MeadowMid)
    for (row in (topY / 6f).toInt()..26) {
        for (col in 0..42) {
            val x = col * 6f
            val y = row * 6f
            if ((row + col) % 3 == 0) {
                g.rect(x, y, 6f, 6f, MeadowLight)
            } else if ((row * 5 + col * 7) % 13 == 0) {
                g.rect(x, y, 3f, 3f, MeadowDark)
            }
            // Swaying blades of grass & tiny meadow blossoms
            if ((row * 11 + col * 13) % 23 == 0 && y > topY + 6f) {
                val sway = if (frame % 12 < 6) 0.7f else 0f
                g.px(x + sway, y, MeadowDeep)
                g.px(x + 1.5f + sway, y - 1f, MeadowSunlit)
                if (col % 2 == 0) {
                    g.px(x + 3f, y + 1f, ParchmentCream)
                } else {
                    g.px(x + 3f, y + 1f, SakuraPink)
                }
            }
        }
    }
}

private fun drawDetailedSteppingPath(g: FineDioramaGrid, centers: List<Pair<Float, Float>>) {
    centers.forEachIndexed { idx, (cx, cy) ->
        g.shadowOval(cx, cy + 3f, 8f, 3f, alpha = 0.18f)
        g.outlinedBox(cx - 8f, cy - 4f, 16f, 8f, PathTan, outline = StoneDeep, topHighlight = PathCream)
        g.rect(cx - 5f, cy - 2f, 5f, 3f, StoneLight)
        g.rect(cx + 1f, cy, 4f, 2f, PathCream)
        if (idx % 2 == 0) {
            g.px(cx - 9f, cy + 2f, MeadowDeep)
            g.px(cx - 8f, cy + 1f, MeadowSunlit)
        }
    }
}

private fun drawDetailedStoneWall(g: FineDioramaGrid, startX: Float, startY: Float, length: Float) {
    g.rect(startX, startY + 12f, length, 3.5f, ShadowTint.copy(alpha = 0.25f))
    g.outlinedBox(startX, startY, length, 13f, StoneMid, topHighlight = StoneLight, bottomShade = StoneDeep)
    var sx = startX + 2f
    var idx = 0
    while (sx < startX + length - 6f) {
        val w = if (idx % 2 == 0) 6f else 5f
        g.rect(sx, startY + 4f, w, 4f, if (idx % 2 == 0) StoneDark else StoneLight)
        g.rect(sx + 1f, startY + 8f, w - 1f, 3f, if (idx % 3 == 0) StoneLight else StoneDeep)
        if (idx % 2 == 0) {
            g.rect(sx, startY + 1f, 4f, 2.5f, MeadowDark)
            g.px(sx + 2f, startY + 2f, MeadowSunlit)
        }
        sx += w + 2f
        idx++
    }
}

private fun drawWoodenGardenFence(g: FineDioramaGrid, startX: Float, startY: Float, count: Int) {
    g.rect(startX, startY + 5f, count * 12f, 2.5f, WoodDark)
    g.rect(startX, startY + 10f, count * 12f, 2.5f, WoodDeep)
    for (i in 0 until count) {
        val fx = startX + i * 12f
        g.shadowOval(fx + 2.5f, startY + 16f, 4f, 1.5f)
        g.outlinedBox(fx, startY, 5f, 16f, WoodMid, topHighlight = WoodHighlight, bottomShade = WoodDark)
    }
}

private fun drawBambooGrove(g: FineDioramaGrid, startX: Float, baseY: Float, stalks: Int, frame: Int) {
    for (i in 0 until stalks) {
        val bx = startX + i * 9f
        val sway = sin(((frame + i * 4) / 24f) * 2 * PI).toFloat() * 1.1f
        val topY = baseY - 26f - (i % 2) * 8f
        g.shadowOval(bx + 2f, baseY + 2f, 4f, 2f)
        g.outlinedBox(bx, topY, 4f, baseY - topY, BambooMid, topHighlight = BambooLight)
        for (seg in 0..3) {
            g.rect(bx + 0.5f, topY + 6f + seg * 7f, 3f, 1f, BambooDark)
        }
        // Swaying narrow bamboo leaf clusters
        g.outlinedBox(bx - 5f + sway, topY - 4f, 14f, 6f, BambooMid, topHighlight = BambooLight)
        g.rect(bx - 3f + sway, topY - 6f, 10f, 4f, BambooLight)
    }
}

private fun drawLushStardewTree(
    g: FineDioramaGrid,
    cx: Float,
    cy: Float,
    frame: Int,
    isSakura: Boolean
) {
    val sway = sin((frame / 24f) * 2 * PI).toFloat() * 1.2f
    g.shadowOval(cx, cy + 23f, 13f, 5.5f)
    // Outlined Textured Cedar Trunk + Root Flare
    g.outlinedBox(cx - 4f, cy + 5f, 8f, 19f, WoodMid, topHighlight = WoodLight, bottomShade = WoodDeep)
    g.rect(cx - 6f, cy + 20f, 12f, 4f, WoodDark)
    g.rect(cx - 1f, cy + 9f, 2f, 10f, WoodDark)

    val darkLeaf = if (isSakura) SakuraDeep else MeadowDeep
    val midLeaf = if (isSakura) SakuraPink else MeadowMid
    val sunLeaf = if (isSakura) SakuraLight else MeadowSunlit
    // Multi-cluster rounded Stardew foliage canopy
    g.outlinedBox(cx - 15f + sway, cy - 8f, 30f, 17f, darkLeaf)
    g.outlinedBox(cx - 11f + sway, cy - 13f, 22f, 14f, darkLeaf)
    g.rect(cx - 13f + sway, cy - 7f, 26f, 13f, midLeaf)
    g.rect(cx - 9f + sway * 1.1f, cy - 12f, 18f, 10f, sunLeaf)
    // Leaf cluster highlights & flower dots
    g.rect(cx - 6f + sway, cy - 10f, 7f, 4f, if (isSakura) Color.White.copy(alpha = 0.7f) else MeadowSunlit)
    g.px(cx + 7f + sway, cy - 3f, if (isSakura) CandleCore else MeadowLight)
    g.px(cx - 8f + sway, cy - 1f, if (isSakura) Color.White else MeadowDeep)
}

private fun drawFineLanternPost(
    g: FineDioramaGrid,
    x: Float,
    y: Float,
    frame: Int,
    isRed: Boolean,
    isBoosted: Boolean
) {
    val sway = if (isBoosted) sin((frame / 10f) * PI).toFloat() * 1.8f else (if (frame % 12 < 6) 0.5f else -0.5f)
    val glowAlpha = if (isBoosted) 0.50f else (0.24f + 0.08f * sin((frame / 12f) * PI).toFloat())
    g.ditherGlow(x + 4.5f, y + 8f, radius = 14f, color = WarmGlow, alpha = glowAlpha)
    g.rect(x + 3.5f, y - 4f, 2f, 5f, PixelOutline)
    g.outlinedBox(x + sway, y + 1f, 9f, 13f, if (isRed) LanternRed else LanternAmber, topHighlight = WarmGlow, bottomShade = LanternRedDark)
    // Horizontal bamboo ribs on lantern
    g.rect(x + 1f + sway, y + 5f, 7f, 1f, LanternRedDark)
    g.rect(x + 1f + sway, y + 9f, 7f, 1f, LanternRedDark)
    g.rect(x + 2.5f + sway, y + 6f, 4f, 3f, CandleCore)
}

private fun drawStoneGardenLantern(g: FineDioramaGrid, cx: Float, cy: Float, frame: Int) {
    val pulse = if (frame % 8 < 4) WarmGlow else CandleCore
    g.shadowOval(cx + 3f, cy + 16f, 6f, 2.5f)
    g.outlinedBox(cx, cy + 11f, 7f, 5f, StoneMid, bottomShade = StoneDeep)
    g.outlinedBox(cx + 1.5f, cy + 5f, 4f, 7f, StoneMid)
    g.outlinedBox(cx, cy, 7f, 6f, StoneLight, bottomShade = StoneDark)
    g.rect(cx + 2f, cy + 2f, 3f, 3f, pulse)
    g.outlinedBox(cx - 2f, cy - 3f, 11f, 4f, StoneDark, topHighlight = StoneLight)
    g.px(cx + 1f, cy - 2f, MeadowDark) // Moss on lantern roof
}

private fun drawFineStreetLamp(g: FineDioramaGrid, cx: Float, cy: Float, frame: Int) {
    val pulse = if (frame % 10 < 5) 0.28f else 0.40f
    g.shadowOval(cx + 2f, cy + 31f, 7f, 3f)
    g.ditherGlow(cx + 2f, cy + 4f, radius = 15f, color = WarmGlow, alpha = pulse)
    g.outlinedBox(cx, cy + 7f, 4f, 24f, RoofSlateDark, topHighlight = RoofSlateLight)
    g.outlinedBox(cx - 3f, cy, 10f, 9f, LanternAmber, topHighlight = CandleCore, bottomShade = WoodMid)
    g.rect(cx - 1f, cy + 3f, 6f, 4f, CandleCore)
    g.outlinedBox(cx - 4f, cy - 2f, 12f, 3f, RoofSlateDeep)
}

private fun drawPixelCloud(g: FineDioramaGrid, x: Float, y: Float) {
    g.rect(x + 4f, y, 12f, 3f, ParchmentCream.copy(alpha = 0.85f))
    g.rect(x, y + 2f, 20f, 4f, Color.White.copy(alpha = 0.88f))
    g.rect(x + 2f, y + 5f, 16f, 2f, ParchmentWarm.copy(alpha = 0.85f))
}

private fun drawDetailedCat(
    g: FineDioramaGrid,
    x: Float,
    y: Float,
    frame: Int,
    isGinger: Boolean,
    hasStationCap: Boolean,
    isBoosted: Boolean
) {
    val body = if (isGinger) Color(0xFFE7A25F) else ParchmentCream
    val patch = if (isGinger) WoodMid else Color(0xFFD68649)
    val hopY = if (isBoosted && frame % 2 == 0) -2f else 0f
    val cy = y + hopY

    g.shadowOval(x + 6f, y + 15f, 7f, 3f)
    // Outlined plump body + patches + cute paw tips
    g.outlinedBox(x + 1f, cy + 7f, 10f, 8f, body)
    g.rect(x + 6f, cy + 8f, 4f, 4f, patch)
    g.px(x + 2f, cy + 13f, Color.White)
    g.px(x + 7f, cy + 13f, Color.White)
    // Collar & golden bell!
    g.rect(x + 2f, cy + 7f, 7f, 1.5f, LanternRed)
    g.px(x + 5f, cy + 8f, WarmGlow)
    // Head + ears
    g.outlinedBox(x, cy + 1f, 11f, 7f, body)
    g.outlinedBox(x + 0.5f, cy - 1.5f, 3f, 3f, patch)
    g.outlinedBox(x + 7.5f, cy - 1.5f, 3f, 3f, body)
    if (hasStationCap) {
        g.outlinedBox(x + 2f, cy - 3f, 7f, 3.5f, MeadowDeep, topHighlight = WarmGlow)
        g.px(x + 5f, cy - 2f, CandleCore)
    }
    // Expressive eyes & pink nose/blush
    if (frame % 16 != 15) {
        g.px(x + 2.5f, cy + 3.5f, PixelOutline)
        g.px(x + 7.5f, cy + 3.5f, PixelOutline)
    }
    g.px(x + 5f, cy + 5f, SakuraPink)
    // Animated curled tail
    val tailUp = frame % 8 < 4 || isBoosted
    g.outlinedBox(x + 10f, cy + (if (tailUp) 4f else 8f), 3.5f, 6f, patch)
    if (isBoosted) {
        // Stardew pink floating heart bubble!
        g.rect(x + 3f, cy - 7f, 2f, 2f, LanternRed)
        g.rect(x + 6f, cy - 7f, 2f, 2f, LanternRed)
        g.rect(x + 4f, cy - 5f, 3f, 2f, LanternRed)
        g.px(x + 5f, cy - 4f, LanternRed)
    }
}

private fun drawSelectionReticleAndSparkles(
    g: FineDioramaGrid,
    cx: Float,
    cy: Float,
    frame: Int,
    intense: Boolean
) {
    val expand = if (frame % 6 < 3) 0f else 1.4f
    val r = (if (intense) 14f else 12f) + expand
    val reticleColor = if (intense) CandleCore else WarmGlow

    g.rect(cx - r, cy - r, 5f, 1.5f, reticleColor)
    g.rect(cx - r, cy - r, 1.5f, 5f, reticleColor)

    g.rect(cx + r - 5f, cy - r, 5f, 1.5f, reticleColor)
    g.rect(cx + r - 1.5f, cy - r, 1.5f, 5f, reticleColor)

    g.rect(cx - r, cy + r - 1.5f, 5f, 1.5f, reticleColor)
    g.rect(cx - r, cy + r - 5f, 1.5f, 5f, reticleColor)

    g.rect(cx + r - 5f, cy + r - 1.5f, 5f, 1.5f, reticleColor)
    g.rect(cx + r - 1.5f, cy + r - 5f, 1.5f, 5f, reticleColor)

    if (intense) {
        val bob = sin((frame / 8f) * PI).toFloat() * 2.5f
        g.rect(cx - 10f, cy - 11f - bob, 2f, 2f, ParchmentCream)
        g.rect(cx + 9f, cy - 13f + bob, 2f, 2f, SakuraPink)
        g.rect(cx, cy - 15f - bob, 2f, 2f, WarmGlow)
    }
}

private fun drawAmbientPetalsAndFireflies(
    g: FineDioramaGrid,
    frame: Int,
    includeFireflies: Boolean
) {
    for (p in 0..7) {
        val px = ((frame * 4 + p * 31) % 250).toFloat()
        val py = ((frame * 2 + p * 23) % 152).toFloat()
        g.px(px, py, SakuraLight)
    }
    if (includeFireflies) {
        for (f in 0..4) {
            val fx = 28f + f * 48f + sin(((frame + f * 3) / 12f) * PI).toFloat() * 6f
            val fy = 40f + ((f * 29) % 85) + sin(((frame + f) / 8f) * PI).toFloat() * 4f
            val alpha = if ((frame + f) % 6 < 4) 0.9f else 0.35f
            g.rect(fx, fy, 1.8f, 1.8f, CandleCore.copy(alpha = alpha))
        }
    }
}

private fun drawWalkTargetMarker(
    g: FineDioramaGrid,
    cx: Float,
    cy: Float,
    frame: Int
) {
    val pulse = if (frame % 6 < 3) 1f else 0f
    val r = 6f + pulse * 1.5f
    g.rect(cx - r, cy - r * 0.5f, r * 2f, r, CandleCore.copy(alpha = 0.28f))
    g.rect(cx - r, cy - r * 0.5f, 3f, 1.5f, CandleCore)
    g.rect(cx + r - 3f, cy - r * 0.5f, 3f, 1.5f, CandleCore)
    g.rect(cx - r, cy + r * 0.5f - 1.5f, 3f, 1.5f, CandleCore)
    g.rect(cx + r - 3f, cy + r * 0.5f - 1.5f, 3f, 1.5f, CandleCore)
}

/**
 * Draws the playable 3/4 oblique pixel traveler wearing an adventure hat, brown backpack,
 * green-gold scarf, walking stride animation, dust puffs, and a floating '!' discovery bubble.
 */
private fun drawPixelTraveler(
    g: FineDioramaGrid,
    traveler: PixelTravelerState,
    frame: Int
) {
    val cx = traveler.xFraction * GRID_COLS
    val cy = traveler.yFraction * GRID_ROWS
    val bob = if (traveler.isWalking) (if (traveler.stepToggle) -1.2f else 0f) else (if (frame % 12 < 6) -0.4f else 0f)
    val leftFootShift = if (traveler.isWalking && traveler.stepToggle) -1.5f else 0f
    val rightFootShift = if (traveler.isWalking && !traveler.stepToggle) -1.5f else 0f

    // Ground drop shadow & walking dust puff
    g.shadowOval(cx, cy + 1f, 6.5f, 2.8f, alpha = 0.30f)
    if (traveler.isWalking) {
        val dustX = when (traveler.facing) {
            TravelerFacing.LEFT -> cx + 6f
            TravelerFacing.RIGHT -> cx - 8f
            else -> cx - 2f
        }
        g.rect(dustX, cy - 1f, 3f, 2f, ParchmentCream.copy(alpha = 0.55f))
    }

    val topY = cy - 19f + bob

    // Brown adventure backpack (visible behind shoulders or side!)
    when (traveler.facing) {
        TravelerFacing.UP -> {
            g.outlinedBox(cx - 5f, topY + 8f, 10f, 8f, WoodMid, topHighlight = WoodHighlight, bottomShade = WoodDeep)
            g.rect(cx - 4f, topY + 7f, 8f, 2f, ParchmentCream) // Bedroll on top of pack
        }
        TravelerFacing.LEFT -> {
            g.outlinedBox(cx + 2f, topY + 8f, 5f, 7f, WoodMid, topHighlight = WoodHighlight, bottomShade = WoodDeep)
        }
        TravelerFacing.RIGHT -> {
            g.outlinedBox(cx - 7f, topY + 8f, 5f, 7f, WoodMid, topHighlight = WoodHighlight, bottomShade = WoodDeep)
        }
        TravelerFacing.DOWN -> Unit
    }

    // Animated legs & boots
    g.outlinedBox(cx - 4f, topY + 15f + leftFootShift, 3.5f, 4f, WoodDeep)
    g.outlinedBox(cx + 0.5f, topY + 15f + rightFootShift, 3.5f, 4f, WoodDeep)

    // Olive adventurer tunic + crimson cozy scarf
    g.outlinedBox(cx - 5f, topY + 8f, 10f, 8f, MeadowDark, topHighlight = MeadowMid)
    g.rect(cx - 4f, topY + 8f, 8f, 2.5f, LanternRed)
    if (traveler.facing == TravelerFacing.DOWN) {
        g.rect(cx - 1f, topY + 10f, 2.5f, 3f, LanternRed)
    }

    // Swinging arms
    val armSwing = if (traveler.isWalking) (if (traveler.stepToggle) 1.2f else -1.2f) else 0f
    g.outlinedBox(cx - 6.5f, topY + 9f + armSwing, 2.5f, 5f, Color(0xFFFFDFC4))
    g.outlinedBox(cx + 4f, topY + 9f - armSwing, 2.5f, 5f, Color(0xFFFFDFC4))

    // Head + hair + cute eyes
    g.outlinedBox(cx - 4.5f, topY + 2f, 9f, 7f, Color(0xFFFFDFC4))
    when (traveler.facing) {
        TravelerFacing.UP -> {
            g.rect(cx - 4f, topY + 2.5f, 8f, 6f, Color(0xFF4A2E1E))
        }
        TravelerFacing.LEFT -> {
            g.rect(cx - 1f, topY + 2.5f, 5f, 5.5f, Color(0xFF4A2E1E))
            g.px(cx - 3f, topY + 5f, PixelOutline)
        }
        TravelerFacing.RIGHT -> {
            g.rect(cx - 4f, topY + 2.5f, 5f, 5.5f, Color(0xFF4A2E1E))
            g.px(cx + 2f, topY + 5f, PixelOutline)
        }
        TravelerFacing.DOWN -> {
            g.rect(cx - 4f, topY + 2.5f, 8f, 2f, Color(0xFF4A2E1E))
            g.px(cx - 2f, topY + 5.5f, PixelOutline)
            g.px(cx + 1.5f, topY + 5.5f, PixelOutline)
            g.px(cx - 3f, topY + 6.5f, SakuraPink)
            g.px(cx + 2.5f, topY + 6.5f, SakuraPink)
        }
    }

    // Straw sun-hat with olive ribbon (signature Stardew explorer vibe!)
    g.outlinedBox(cx - 7f, topY + 1f, 14f, 3f, WarmGlow, topHighlight = CandleCore, bottomShade = WoodLight)
    g.outlinedBox(cx - 4.5f, topY - 2f, 9f, 3.5f, ParchmentWarm, topHighlight = CandleCore)
    g.rect(cx - 4f, topY + 0.5f, 8f, 1.2f, MeadowDark)

    // Floating Bouncy '!' Exclamation Bubble when near an interactive object or resident NPC!
    if (traveler.nearbyObjectId != null || traveler.nearbyNpcId != null) {
        val alertBob = if (frame % 6 < 3) -1.8f else 0f
        val bx = cx - 4.5f
        val by = topY - 14f + alertBob
        g.outlinedBox(bx, by, 9f, 9f, CandleCore, topHighlight = Color.White, bottomShade = WarmGlow)
        // Triangle tail pointer
        g.rect(cx - 1.5f, by + 8.5f, 3f, 2f, PixelOutline)
        g.px(cx - 0.5f, by + 8f, CandleCore)
        // Bright red-orange pixel '!'
        g.rect(cx - 1f, by + 2f, 2f, 4f, LanternRed)
        g.rect(cx - 1f, by + 6.8f, 2f, 1.5f, LanternRed)
    }
}

private fun drawFineDrizzleOverlay(g: FineDioramaGrid, frame: Int) {
    val dropColor = ParchmentCream.copy(alpha = 0.60f)
    val rippleColor = WaterFoam.copy(alpha = 0.55f)
    for (col in 0..24) {
        val x = col * 10.5f + 3f
        val step = (frame * 2 + col * 3) % 16
        val y = (step / 16f) * 145f
        g.rect(x, y, 1.2f, 3.8f, dropColor)
        if (step >= 14) {
            g.rect(x - 2f, 128f + (col % 3) * 8f, 5f, 1.2f, rippleColor)
        }
    }
}
