package com.travelpilot.app.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.travelpilot.app.data.model.NpcVisualStyle
import com.travelpilot.app.data.model.PixelInteractiveObject
import com.travelpilot.app.data.model.PixelTownNpc
import com.travelpilot.app.data.model.PixelWalkRoom
import com.travelpilot.app.ui.viewmodel.PixelTravelerState
import com.travelpilot.app.ui.viewmodel.TravelerFacing
import kotlin.math.PI
import kotlin.math.sin

internal fun build3dRoomDiorama(
    drawList: Pixel3dDrawList,
    room: PixelWalkRoom,
    objects: List<PixelInteractiveObject>,
    activeObjectId: String?,
    boostedIds: Map<String, Boolean>,
    hoveredIds: Map<String, Boolean>,
    traveler: PixelTravelerState,
    npc: PixelTownNpc?,
    activeNpcId: String?,
    frame: Int,
    isRaining: Boolean,
    isNight: Boolean
) {
    val p = drawList.projector

    // Helper: fetch exact 3D world (x, z) of an interactive object by ID
    fun objPos(id: String, fallbackX: Float, fallbackY: Float): Vec3 {
        val obj = objects.firstOrNull { it.id == id }
        return p.worldFromNorm(obj?.xFraction ?: fallbackX, obj?.yFraction ?: fallbackY, 0f)
    }

    fun isBoost(id: String): Boolean = boostedIds[id] == true || hoveredIds[id] == true

    // 1. Thick Diorama Floating Wooden/Stone Island Plinth Base (true 3D tabletop feel)
    val plinthColor = when (room) {
        PixelWalkRoom.RYOKAN -> WoodDark
        PixelWalkRoom.ONSEN -> StoneDark
        PixelWalkRoom.NIGHT_IZAKAYA -> CobbleDark
        PixelWalkRoom.AIRPORT -> RoofSlateDark
        PixelWalkRoom.HOTEL -> WoodDeep
        PixelWalkRoom.RESTAURANT -> WoodMid
    }
    drawList.addBox(
        cx = 0f,
        baseY = -0.14f,
        cz = 0f,
        sx = 2.16f,
        sy = 0.14f,
        sz = 1.56f,
        baseColor = plinthColor,
        topColor = plinthColor,
        outline = true
    )

    // 2. Room-Specific 3D Architectural Diorama Geometry
    when (room) {
        PixelWalkRoom.RYOKAN -> buildRyokan3dRoom(drawList, ::objPos, ::isBoost, frame, isNight)
        PixelWalkRoom.ONSEN -> buildOnsen3dRoom(drawList, ::objPos, ::isBoost, frame, isNight)
        PixelWalkRoom.NIGHT_IZAKAYA -> buildIzakaya3dRoom(drawList, ::objPos, ::isBoost, frame)
        PixelWalkRoom.AIRPORT -> buildAirport3dRoom(drawList, ::objPos, ::isBoost, frame, isNight)
        PixelWalkRoom.HOTEL -> buildHotel3dRoom(drawList, ::objPos, ::isBoost, frame)
        PixelWalkRoom.RESTAURANT -> buildRestaurant3dRoom(drawList, ::objPos, ::isBoost, frame)
    }

    // 3. 3D Selection Reticles on active / nearby / hovered objects
    objects.forEach { obj ->
        val highlighted = activeObjectId == obj.id ||
            traveler.nearbyObjectId == obj.id ||
            isBoost(obj.id)
        if (highlighted) {
            val wp = p.worldFromNorm(obj.xFraction, obj.yFraction, 0.02f)
            drawList.addGlow(wp.x, 0.16f, wp.z, 0.16f, WarmGlow, alpha = 0.42f)
            drawList.addBillboard(wp.x, 0.02f, wp.z, bias = 3) { pt ->
                val pulse = if (frame % 6 < 3) 1.08f else 0.96f
                val r = 0.085f * pt.scale * pulse
                val c = if (drawList.is6BitMode) Retro6BitPalette.quantize(WarmGlow) else WarmGlow
                drawRect(c, Offset(pt.x - r, pt.y - r * 0.5f), Size(r * 0.45f, 3f))
                drawRect(c, Offset(pt.x + r * 0.55f, pt.y - r * 0.5f), Size(r * 0.45f, 3f))
                drawRect(c, Offset(pt.x - r, pt.y + r * 0.4f), Size(r * 0.45f, 3f))
                drawRect(c, Offset(pt.x + r * 0.55f, pt.y + r * 0.4f), Size(r * 0.45f, 3f))
            }
        }
    }

    // 4. Patrolling 3D Pixel NPC Billboard
    if (npc != null) {
        val phase = ((frame % 24) / 24f) * (2f * PI.toFloat())
        val patrolNormX = (npc.baseXFraction + sin(phase) * npc.patrolRadiusX).coerceIn(0.08f, 0.92f)
        val npcWorld = p.worldFromNorm(patrolNormX, npc.baseYFraction, 0f)
        val npcHighlight = activeNpcId == npc.id ||
            traveler.nearbyNpcId == npc.id ||
            hoveredIds[npc.id] == true
        add3dNpcBillboard(drawList, npc, npcWorld, frame, npcHighlight)
    }

    // 5. Ground Click-to-Walk Target Beacon in 3D
    val tx = traveler.targetX
    val ty = traveler.targetY
    if (tx != null && ty != null) {
        val targetWorld = p.worldFromNorm(tx, ty, 0.01f)
        drawList.addGlow(targetWorld.x, 0.03f, targetWorld.z, 0.11f, WarmGlow, alpha = 0.50f)
    }

    // 6. Playable 3D Pixel Traveler Character (depth-sorted in 3D world!)
    val travelerWorld = p.worldFromNorm(traveler.xFraction, traveler.yFraction, 0f)
    add3dTravelerBillboard(drawList, traveler, travelerWorld, frame)

    // 7. Ambient 3D Floating Sakura Petals / Golden Fireflies / Rain Streaks
    add3dAtmosphereParticles(drawList, room, frame, isRaining, isNight)
}

private fun buildRyokan3dRoom(
    d: Pixel3dDrawList,
    objPos: (String, Float, Float) -> Vec3,
    isBoost: (String) -> Boolean,
    frame: Int,
    isNight: Boolean
) {
    // Cedar wood perimeter floor + warm plaster back wall + glowing shoji wall
    d.addFloorQuad(0f, 0f, 2.08f, 1.48f, WoodMid, borderColor = WoodDeep)
    d.addBox(0f, 0f, -0.71f, 2.08f, 0.52f, 0.08f, PlasterWall, topColor = WoodDark)
    // Wooden wall pillars
    for (px in listOf(-0.98f, -0.36f, 0.36f, 0.98f)) {
        d.addBox(px, 0f, -0.68f, 0.07f, 0.56f, 0.10f, WoodDeep, topColor = WoodLight)
    }
    // Glowing center shoji sliding doors
    val shojiGlow = if (isNight) WarmGlow else CandleCore
    d.addBox(0f, 0.04f, -0.66f, 0.64f, 0.44f, 0.04f, shojiGlow, topColor = WoodLight)
    d.addGlow(0f, 0.24f, -0.58f, 0.32f, shojiGlow, alpha = if (isNight) 0.36f else 0.18f)

    // 1. Raised 3D Tatami Mats [ryokan_tatami]
    val tatamiPos = objPos("ryokan_tatami", 0.25f, 0.56f)
    val tatamiColor = if (isBoost("ryokan_tatami")) Color(0xFFAAC974) else Color(0xFF8EA960)
    d.addBox(tatamiPos.x, 0f, tatamiPos.z, 0.72f, 0.05f, 0.46f, tatamiColor, topColor = tatamiColor)
    // Black Heri border strips
    d.addFloorQuad(tatamiPos.x, tatamiPos.z, 0.72f, 0.03f, Color(0xFF282B26), y = 0.052f, bias = 2)
    d.addFloorQuad(tatamiPos.x, tatamiPos.z, 0.03f, 0.46f, Color(0xFF282B26), y = 0.052f, bias = 2)

    // 2. 3D Wooden Yukata Rack + Draped Kimono [ryokan_yukata]
    val yukPos = objPos("ryokan_yukata", 0.54f, 0.44f)
    d.addBox(yukPos.x - 0.11f, 0f, yukPos.z, 0.03f, 0.34f, 0.04f, WoodDeep, castShadow = true)
    d.addBox(yukPos.x + 0.11f, 0f, yukPos.z, 0.03f, 0.34f, 0.04f, WoodDeep, castShadow = true)
    d.addBox(yukPos.x, 0.32f, yukPos.z, 0.28f, 0.04f, 0.05f, WoodDark, topColor = WoodHighlight)
    val yukColor = if (isBoost("ryokan_yukata")) Color(0xFF5A8EC4) else Color(0xFF33557A)
    d.addBox(yukPos.x, 0.08f, yukPos.z + 0.01f, 0.18f, 0.24f, 0.05f, yukColor, topColor = ParchmentCream)
    d.addBox(yukPos.x, 0.16f, yukPos.z + 0.02f, 0.19f, 0.04f, 0.06f, LanternRed)

    // 3. 3D Kaiseki Lacquer Table + Bowls + Animated Steam [ryokan_kaiseki]
    val kaiPos = objPos("ryokan_kaiseki", 0.78f, 0.62f)
    d.addBox(kaiPos.x, 0f, kaiPos.z, 0.54f, 0.045f, 0.42f, Color(0xFF93B065))
    d.addBox(kaiPos.x, 0.045f, kaiPos.z, 0.34f, 0.12f, 0.24f, WoodDark, topColor = WoodLight, castShadow = true)
    d.addBox(kaiPos.x - 0.08f, 0.165f, kaiPos.z, 0.08f, 0.05f, 0.08f, ParchmentCream)
    d.addBox(kaiPos.x + 0.07f, 0.165f, kaiPos.z - 0.02f, 0.09f, 0.05f, 0.09f, LanternRed)
    val steamBob = (frame % 8) * 0.014f
    d.addGlow(kaiPos.x + 0.07f, 0.25f + steamBob, kaiPos.z, 0.07f, Color.White, alpha = if (isBoost("ryokan_kaiseki")) 0.65f else 0.38f)

    // 4. 3D Stone Genkan Step & Outbound Geta Clogs [ryokan_geta]
    val getaPos = objPos("ryokan_geta", 0.24f, 0.79f)
    d.addBox(getaPos.x, 0f, getaPos.z, 0.56f, 0.03f, 0.28f, StoneMid, topColor = StoneLight)
    val clogCol = if (isBoost("ryokan_geta")) WarmGlow else WoodHighlight
    d.addBox(getaPos.x - 0.06f, 0.03f, getaPos.z, 0.06f, 0.04f, 0.11f, clogCol, topColor = CandleCore)
    d.addBox(getaPos.x + 0.06f, 0.03f, getaPos.z, 0.06f, 0.04f, 0.11f, clogCol, topColor = CandleCore)
    d.addBox(getaPos.x - 0.06f, 0.07f, getaPos.z, 0.05f, 0.02f, 0.03f, LanternRed)
    d.addBox(getaPos.x + 0.06f, 0.07f, getaPos.z, 0.05f, 0.02f, 0.03f, LanternRed)
}

private fun buildOnsen3dRoom(
    d: Pixel3dDrawList,
    objPos: (String, Float, Float) -> Vec3,
    isBoost: (String) -> Boolean,
    frame: Int,
    isNight: Boolean
) {
    // Mossy garden meadow ground + timber bathhouse veranda + bamboo back wall
    d.addFloorQuad(0f, 0f, 2.08f, 1.48f, MeadowMid, borderColor = MeadowDeep)
    // Bamboo fence across back
    for (i in -8..8) {
        val bx = i * 0.12f
        val h = if (i % 2 == 0) 0.44f else 0.38f
        d.addBox(bx, 0f, -0.68f, 0.06f, h, 0.06f, BambooMid, topColor = BambooLight)
    }
    // Traditional hinoki bathhouse pavilion on upper-left
    d.addBox(-0.62f, 0f, -0.45f, 0.70f, 0.34f, 0.38f, WoodMid, topColor = WoodHighlight, castShadow = true)
    d.addBox(-0.62f, 0.34f, -0.45f, 0.80f, 0.10f, 0.46f, RoofSlateDark, topColor = RoofSlateMid)
    d.addBox(-0.62f, 0.44f, -0.45f, 0.62f, 0.08f, 0.32f, RoofSlateDeep, topColor = RoofSlateLight)

    // 1. 3D Stone Toro Lantern [onsen_lantern]
    val lanPos = objPos("onsen_lantern", 0.24f, 0.46f)
    d.addBox(lanPos.x, 0f, lanPos.z, 0.12f, 0.18f, 0.12f, StoneMid, topColor = StoneLight, castShadow = true)
    val glowCol = if (isBoost("onsen_lantern") || isNight) WarmGlow else LanternAmber
    d.addBox(lanPos.x, 0.18f, lanPos.z, 0.10f, 0.11f, 0.10f, glowCol, topColor = CandleCore)
    d.addBox(lanPos.x, 0.29f, lanPos.z, 0.18f, 0.06f, 0.18f, StoneDark, topColor = StoneLight)
    d.addGlow(lanPos.x, 0.24f, lanPos.z, if (isBoost("onsen_lantern")) 0.28f else 0.19f, WarmGlow, alpha = if (isNight) 0.55f else 0.32f)

    // 2. 3D Hinoki Rotenburo Steaming Hot Spring Pool [onsen_steam]
    val poolPos = objPos("onsen_steam", 0.56f, 0.58f)
    d.addBox(poolPos.x, 0f, poolPos.z, 0.78f, 0.09f, 0.52f, StoneMid, topColor = StoneLight)
    val waterCol = if (frame % 8 < 4) WaterMid else WaterLight
    d.addFloorQuad(poolPos.x, poolPos.z, 0.64f, 0.38f, waterCol, y = 0.092f, bias = 2)
    // Rising 3D steam puffs
    val puffCount = if (isBoost("onsen_steam")) 5 else 3
    for (i in 0 until puffCount) {
        val drift = ((frame + i * 5) % 16) / 16f
        val sx = poolPos.x - 0.18f + i * 0.11f
        d.addGlow(sx, 0.14f + drift * 0.28f, poolPos.z, 0.08f, WaterFoam, alpha = (1f - drift) * 0.55f)
    }

    // 3. 3D Rocking Bamboo Shishiodoshi Fountain [onsen_shishiodoshi]
    val shiPos = objPos("onsen_shishiodoshi", 0.80f, 0.62f)
    d.addBox(shiPos.x, 0f, shiPos.z, 0.18f, 0.08f, 0.18f, StoneDark, topColor = WaterMid, castShadow = true)
    d.addBox(shiPos.x, 0.08f, shiPos.z, 0.04f, 0.20f, 0.04f, BambooDark)
    val tiltLift = if (isBoost("onsen_shishiodoshi") || frame % 12 < 3) 0.06f else 0f
    d.addBox(shiPos.x + 0.04f, 0.18f + tiltLift, shiPos.z, 0.20f, 0.05f, 0.05f, BambooLight, topColor = MeadowSunlit)

    // 4. 3D Wooden Bench + Sleeping Calico Cat [onsen_cat]
    val catPos = objPos("onsen_cat", 0.25f, 0.78f)
    d.addBox(catPos.x, 0f, catPos.z, 0.30f, 0.09f, 0.16f, WoodMid, topColor = WoodHighlight, castShadow = true)
    val purrY = if (isBoost("onsen_cat") && frame % 4 < 2) 0.02f else 0f
    d.addBox(catPos.x, 0.09f + purrY, catPos.z, 0.11f, 0.07f, 0.09f, ParchmentCream, topColor = Color.White)
    d.addBox(catPos.x + 0.03f, 0.13f + purrY, catPos.z, 0.05f, 0.04f, 0.05f, LanternAmber)

    // 3D Voxel Sakura Tree in upper right corner
    d.addBox(0.84f, 0f, -0.46f, 0.09f, 0.32f, 0.09f, WoodDeep, castShadow = true)
    d.addBox(0.84f, 0.30f, -0.46f, 0.36f, 0.22f, 0.32f, SakuraPink, topColor = SakuraLight)
}

private fun buildIzakaya3dRoom(
    d: Pixel3dDrawList,
    objPos: (String, Float, Float) -> Vec3,
    isBoost: (String) -> Boolean,
    frame: Int
) {
    // Rain-glossed twilight cobblestone alley floor
    d.addFloorQuad(0f, 0f, 2.08f, 1.48f, CobbleMid, borderColor = CobbleDark)
    // Glowing warm reflections on alley stones
    d.addFloorQuad(-0.28f, 0.10f, 0.45f, 0.28f, WarmGlow.copy(alpha = 0.22f), y = 0.004f, bias = 1)

    // 3D Two-Story Wooden Izakaya Shopfront along back wall
    d.addBox(-0.24f, 0f, -0.50f, 1.32f, 0.50f, 0.36f, WoodDark, topColor = WoodMid, castShadow = true)
    d.addBox(-0.24f, 0.48f, -0.44f, 1.42f, 0.10f, 0.46f, RoofSlateDark, topColor = RoofSlateMid)
    // Glowing warm shop windows
    d.addBox(-0.56f, 0.12f, -0.31f, 0.30f, 0.22f, 0.03f, WarmGlow, topColor = CandleCore)
    d.addGlow(-0.56f, 0.22f, -0.25f, 0.22f, LanternAmber, alpha = 0.35f)

    // 1. 3D Swaying Red Akachochin Lanterns [izakaya_lantern]
    val lanPos = objPos("izakaya_lantern", 0.22f, 0.38f)
    val sway = sin((frame / 12f) * PI).toFloat() * (if (isBoost("izakaya_lantern")) 0.05f else 0.018f)
    d.addBox(lanPos.x + sway, 0.28f, lanPos.z, 0.12f, 0.18f, 0.12f, LanternRed, topColor = WarmGlow)
    d.addBox(lanPos.x + sway, 0.46f, lanPos.z, 0.09f, 0.03f, 0.09f, PixelOutline)
    d.addGlow(lanPos.x + sway, 0.36f, lanPos.z, if (isBoost("izakaya_lantern")) 0.30f else 0.20f, LanternRed, alpha = 0.48f)

    // 2. 3D Indigo Noren Doorway Curtains [izakaya_noren]
    val norPos = objPos("izakaya_noren", 0.50f, 0.50f)
    val flutter = if (isBoost("izakaya_noren") || frame % 8 < 4) 0.025f else 0f
    for (i in -1..1) {
        d.addBox(
            cx = norPos.x + i * 0.11f,
            baseY = 0.20f + flutter * (i + 2) * 0.3f,
            cz = norPos.z,
            sx = 0.095f,
            sy = 0.18f,
            sz = 0.04f,
            baseColor = Color(0xFF2B3E6B),
            topColor = Color(0xFF5A8EC4)
        )
    }

    // 3. 3D Illuminated Retro Japanese Vending Machine [izakaya_vending]
    val venPos = objPos("izakaya_vending", 0.80f, 0.54f)
    d.addBox(venPos.x, 0f, venPos.z, 0.26f, 0.44f, 0.20f, Color(0xFFD9E6EE), topColor = Color.White, castShadow = true)
    d.addBox(venPos.x, 0.20f, venPos.z + 0.09f, 0.20f, 0.18f, 0.03f, CandleCore, topColor = Color.White)
    d.addBox(venPos.x, 0.05f, venPos.z + 0.09f, 0.18f, 0.07f, 0.03f, LanternRed)
    d.addGlow(venPos.x, 0.28f, venPos.z + 0.12f, if (isBoost("izakaya_vending")) 0.26f else 0.16f, Color(0xFF91C4EC), alpha = 0.38f)

    // 4. 3D Wooden Sake Crates & Ginger Cat [izakaya_cat]
    val catPos = objPos("izakaya_cat", 0.62f, 0.80f)
    d.addBox(catPos.x, 0f, catPos.z, 0.24f, 0.14f, 0.20f, WoodMid, topColor = WoodLight, castShadow = true)
    d.addBox(catPos.x, 0.14f, catPos.z, 0.12f, 0.08f, 0.10f, LanternAmber, topColor = WarmGlow)
}

private fun buildAirport3dRoom(
    d: Pixel3dDrawList,
    objPos: (String, Float, Float) -> Vec3,
    isBoost: (String) -> Boolean,
    frame: Int,
    isNight: Boolean
) {
    // Polished terminal marble concourse floor + yellow tactile guide line
    d.addFloorQuad(0f, 0f, 2.08f, 1.48f, Color(0xFFECEFF4), borderColor = Color(0xFFC4B8A5))
    d.addFloorQuad(0f, 0.26f, 1.90f, 0.05f, WarmGlow, y = 0.004f, bias = 1)

    // Panoramic glass tarmac wall + moving 3D jetliner silhouette outside
    val skyCol = if (isNight) Color(0xFF233048) else Color(0xFF91C4EC)
    d.addBox(0f, 0f, -0.71f, 2.08f, 0.48f, 0.05f, skyCol, topColor = RoofSlateMid)
    for (mx in listOf(-0.85f, -0.28f, 0.28f, 0.85f)) {
        d.addBox(mx, 0f, -0.68f, 0.04f, 0.50f, 0.07f, RoofSlateDark)
    }
    val planeX = -0.95f + ((frame % 24) / 24f) * 1.90f
    d.addBox(planeX, 0.26f, -0.65f, 0.24f, 0.06f, 0.05f, Color.White, topColor = Color.White)
    d.addBox(planeX - 0.08f, 0.32f, -0.65f, 0.05f, 0.05f, 0.04f, LanternRed)

    // 1. 3D Immigration / Check-In Counter [airport_counter]
    val cntPos = objPos("airport_counter", 0.20f, 0.52f)
    d.addBox(cntPos.x, 0f, cntPos.z, 0.34f, 0.22f, 0.22f, Color(0xFF323E58), topColor = Color.White, castShadow = true)
    d.addBox(cntPos.x, 0.22f, cntPos.z - 0.04f, 0.26f, 0.14f, 0.04f, if (isBoost("airport_counter")) WarmGlow else Color(0xFF5A8EC4))

    // 2. 3D Security Screening Arch Gate [airport_security]
    val secPos = objPos("airport_security", 0.48f, 0.48f)
    d.addBox(secPos.x - 0.12f, 0f, secPos.z, 0.05f, 0.36f, 0.10f, RoofSlateMid, castShadow = true)
    d.addBox(secPos.x + 0.12f, 0f, secPos.z, 0.05f, 0.36f, 0.10f, RoofSlateMid, castShadow = true)
    d.addBox(secPos.x, 0.34f, secPos.z, 0.30f, 0.06f, 0.12f, if (isBoost("airport_security")) MeadowLight else Color(0xFF4B8484))

    // 3. 3D Stepped Moving Escalator [airport_escalator]
    val escPos = objPos("airport_escalator", 0.78f, 0.56f)
    for (step in 0..4) {
        val sy = 0.04f + step * 0.055f
        val sz = escPos.z + 0.18f - step * 0.09f
        d.addBox(escPos.x, 0f, sz, 0.26f, sy, 0.09f, RoofSlateMid, topColor = Color(0xFFC4B8A5))
    }
    if (isBoost("airport_escalator")) {
        d.addGlow(escPos.x - 0.06f, 0.22f, escPos.z, 0.16f, WarmGlow, alpha = 0.45f)
    }

    // 4. 3D Suica/PASMO IC Card Kiosk [airport_iccard]
    val icPos = objPos("airport_iccard", 0.26f, 0.78f)
    d.addBox(icPos.x, 0f, icPos.z, 0.22f, 0.34f, 0.16f, Color(0xFF3E6434), topColor = MeadowLight, castShadow = true)
    d.addBox(icPos.x, 0.16f, icPos.z + 0.07f, 0.15f, 0.12f, 0.03f, Color(0xFFD6EEF8))
}

private fun buildHotel3dRoom(
    d: Pixel3dDrawList,
    objPos: (String, Float, Float) -> Vec3,
    isBoost: (String) -> Boolean,
    frame: Int
) {
    // Warm hotel marble & burgundy lobby carpet
    d.addFloorQuad(0f, 0f, 2.08f, 1.48f, ParchmentWarm, borderColor = WoodDark)
    d.addFloorQuad(0f, 0.12f, 1.44f, 0.88f, Color(0xFF8F3E5E), y = 0.004f, borderColor = WarmGlow, bias = 1)
    // Back lobby wood paneling
    d.addBox(0f, 0f, -0.71f, 2.08f, 0.52f, 0.08f, WoodDark, topColor = WoodLight)
    // Warm lobby chandelier glow
    val shimmer = if (frame % 8 < 4) 0.36f else 0.26f
    d.addGlow(0f, 0.42f, -0.30f, 0.34f, WarmGlow, alpha = shimmer)

    // 1. 3D Walnut Front Desk & Brass Bell [hotel_desk]
    val deskPos = objPos("hotel_desk", 0.25f, 0.48f)
    d.addBox(deskPos.x, 0f, deskPos.z, 0.50f, 0.22f, 0.22f, WoodDeep, topColor = ParchmentCream, castShadow = true)
    d.addBox(deskPos.x + 0.12f, 0.22f, deskPos.z + 0.04f, 0.07f, 0.05f, 0.07f, WarmGlow)
    if (isBoost("hotel_desk")) d.addGlow(deskPos.x + 0.12f, 0.28f, deskPos.z + 0.04f, 0.14f, WarmGlow, alpha = 0.55f)

    // 2. 3D Card-Key Elevator Alcove [hotel_key]
    val keyPos = objPos("hotel_key", 0.55f, 0.46f)
    d.addBox(keyPos.x, 0f, keyPos.z, 0.32f, 0.42f, 0.14f, RoofSlateMid, topColor = WarmGlow, castShadow = true)
    d.addBox(keyPos.x, 0.02f, keyPos.z + 0.06f, 0.22f, 0.34f, 0.03f, Color(0xFFC4B8A5))
    d.addBox(keyPos.x + 0.14f, 0.18f, keyPos.z + 0.07f, 0.04f, 0.08f, 0.03f, if (isBoost("hotel_key")) MeadowLight else Color(0xFF5A8EC4))

    // 3. 3D Bath & Slipper Zone Booth [hotel_bath]
    val bathPos = objPos("hotel_bath", 0.80f, 0.62f)
    d.addBox(bathPos.x, 0f, bathPos.z, 0.34f, 0.18f, 0.24f, Color.White, topColor = Color(0xFFD6EEF8), castShadow = true)
    d.addBox(bathPos.x - 0.06f, 0.18f, bathPos.z - 0.08f, 0.20f, 0.22f, 0.04f, Color(0xFF91C4EC))

    // 4. 3D Morning Breakfast Lounge Counter [hotel_breakfast]
    val bfPos = objPos("hotel_breakfast", 0.28f, 0.78f)
    d.addBox(bfPos.x, 0f, bfPos.z, 0.44f, 0.18f, 0.22f, WoodMid, topColor = ParchmentCream, castShadow = true)
    d.addBox(bfPos.x - 0.10f, 0.18f, bfPos.z, 0.10f, 0.06f, 0.10f, LanternAmber)
    d.addBox(bfPos.x + 0.08f, 0.18f, bfPos.z, 0.10f, 0.07f, 0.10f, Color(0xFF6E9A48))
}

private fun buildRestaurant3dRoom(
    d: Pixel3dDrawList,
    objPos: (String, Float, Float) -> Vec3,
    isBoost: (String) -> Boolean,
    frame: Int
) {
    // Warm cypress wood restaurant floor & plaster kitchen back wall
    d.addFloorQuad(0f, 0f, 2.08f, 1.48f, PathTan, borderColor = WoodDark)
    d.addBox(0f, 0f, -0.71f, 2.08f, 0.50f, 0.08f, PlasterWall, topColor = WoodDark)
    // Kitchen Noren banners across top wall
    for (nx in listOf(-0.55f, -0.20f, 0.15f, 0.50f)) {
        d.addBox(nx, 0.28f, -0.65f, 0.26f, 0.18f, 0.04f, LanternRed, topColor = WarmGlow)
    }

    // 1. 3D Meal Ticket Vending Machine (Shokkenki) [restaurant_ticket]
    val ticPos = objPos("restaurant_ticket", 0.18f, 0.52f)
    d.addBox(ticPos.x, 0f, ticPos.z, 0.24f, 0.40f, 0.18f, Color(0xFFECEFF4), topColor = LanternRed, castShadow = true)
    d.addBox(ticPos.x, 0.18f, ticPos.z + 0.08f, 0.18f, 0.16f, 0.03f, if (isBoost("restaurant_ticket")) WarmGlow else CandleCore)

    // 2. 3D Oshibori Hot Towel Warmer & Counter [restaurant_oshibori]
    val oshPos = objPos("restaurant_oshibori", 0.46f, 0.56f)
    d.addBox(oshPos.x, 0f, oshPos.z, 0.44f, 0.20f, 0.22f, WoodLight, topColor = ParchmentCream, castShadow = true)
    d.addBox(oshPos.x, 0.20f, oshPos.z, 0.16f, 0.09f, 0.12f, Color.White, topColor = Color(0xFFD6EEF8))

    // 3. 3D Steaming Ramen Counter & Stools [restaurant_ramen]
    val ramPos = objPos("restaurant_ramen", 0.72f, 0.52f)
    d.addBox(ramPos.x, 0f, ramPos.z, 0.52f, 0.20f, 0.24f, WoodLight, topColor = WoodHighlight, castShadow = true)
    d.addBox(ramPos.x, 0.20f, ramPos.z, 0.14f, 0.07f, 0.14f, LanternRed, topColor = WarmGlow)
    // Counter stools
    d.addBox(ramPos.x - 0.14f, 0f, ramPos.z + 0.24f, 0.10f, 0.13f, 0.10f, WoodDark, topColor = LanternRed)
    d.addBox(ramPos.x + 0.12f, 0f, ramPos.z + 0.24f, 0.10f, 0.13f, 0.10f, WoodDark, topColor = LanternRed)
    val steamDrift = (frame % 10) * 0.014f
    d.addGlow(ramPos.x, 0.30f + steamDrift, ramPos.z, if (isBoost("restaurant_ramen")) 0.15f else 0.09f, Color.White, alpha = 0.52f)

    // 4. 3D Cashier Counter & Payment Tray (Karuton) [restaurant_tray]
    val trayPos = objPos("restaurant_tray", 0.76f, 0.80f)
    d.addBox(trayPos.x, 0f, trayPos.z, 0.32f, 0.18f, 0.20f, WoodDark, topColor = WoodLight, castShadow = true)
    d.addBox(trayPos.x, 0.18f, trayPos.z + 0.02f, 0.14f, 0.03f, 0.10f, if (isBoost("restaurant_tray")) WarmGlow else Color(0xFF425E96))
}

private fun add3dTravelerBillboard(
    d: Pixel3dDrawList,
    traveler: PixelTravelerState,
    worldPos: Vec3,
    frame: Int
) {
    d.addGroundShadow(worldPos.x, worldPos.z, 0.075f, 0.055f, alpha = 0.34f)
    val is6Bit = d.is6BitMode
    fun col(c: Color) = if (is6Bit) Retro6BitPalette.quantize(c) else c

    d.addBillboard(worldPos.x, 0f, worldPos.z, bias = 3) { pt ->
        val px = (pt.scale * 0.0115f).coerceIn(1.8f, 5.2f)
        val bob = if (traveler.isWalking) (if (traveler.stepToggle) -px * 1.4f else 0f) else (if (frame % 12 < 6) -px * 0.5f else 0f)
        val cx = pt.x
        val by = pt.y + bob

        fun block(gx: Float, gy: Float, gw: Float, gh: Float, c: Color) {
            drawRect(
                color = col(c),
                topLeft = Offset(cx + gx * px, by + gy * px),
                size = Size(gw * px + 0.5f, gh * px + 0.5f)
            )
        }

        // Crisp 3D-scaled pixel traveler character (cream cap, teal scarf, backpack, stepping boots)
        val legShift = if (traveler.isWalking && traveler.stepToggle) 1.2f else 0f
        block(-3.5f, -3.5f - legShift, 2.8f, 3.5f, WoodDeep)
        block(0.8f, -3.5f + legShift * 0.6f, 2.8f, 3.5f, WoodDeep)
        // Jacket torso + dark outline
        block(-5f, -12.5f, 10f, 9.5f, PixelOutline)
        block(-4f, -11.5f, 8f, 7.5f, Color(0xFF3E6434)) // Olive traveler coat
        block(-4f, -11.5f, 8f, 2.2f, LanternRed) // Crimson scarf
        // Backpack hint when facing UP or sideways
        if (traveler.facing == TravelerFacing.UP) {
            block(-3.2f, -10.2f, 6.4f, 5.5f, WoodMid)
        }
        // Head + Hair + Cap
        block(-4.8f, -20.5f, 9.6f, 8.5f, PixelOutline)
        block(-3.8f, -19.5f, 7.6f, 6.5f, Color(0xFFFFDFC4))
        block(-4.2f, -21.5f, 8.4f, 3.2f, Color(0xFF5A8EC4)) // Cap crown
        block(-3f, -21.8f, 6f, 1.4f, Color(0xFFD6EEF8))
        if (traveler.facing != TravelerFacing.UP) {
            block(-2.2f, -16.2f, 1.3f, 1.5f, PixelOutline)
            block(1.0f, -16.2f, 1.3f, 1.5f, PixelOutline)
        }

        // Floating golden '!' discovery bubble when near an object or NPC
        if (traveler.nearbyObjectId != null || traveler.nearbyNpcId != null) {
            val lift = if (frame % 6 < 3) -px * 1.2f else 0f
            block(-3f, -29.5f + lift / px, 6f, 6.5f, PixelOutline)
            block(-2.2f, -28.7f + lift / px, 4.4f, 4.8f, WarmGlow)
            block(-0.6f, -27.8f + lift / px, 1.2f, 2.3f, LanternRed)
            block(-0.6f, -24.8f + lift / px, 1.2f, 1.0f, LanternRed)
        }
    }
}

private fun add3dNpcBillboard(
    d: Pixel3dDrawList,
    npc: PixelTownNpc,
    worldPos: Vec3,
    frame: Int,
    isHighlighted: Boolean
) {
    d.addGroundShadow(worldPos.x, worldPos.z, 0.072f, 0.052f, alpha = 0.30f)
    val is6Bit = d.is6BitMode
    fun col(c: Color) = if (is6Bit) Retro6BitPalette.quantize(c) else c

    val robeColor = when (npc.style) {
        NpcVisualStyle.HARUKA -> SakuraPink
        NpcVisualStyle.GEN -> Color(0xFF4B8484)
        NpcVisualStyle.KENJI -> Color(0xFF323E58)
        NpcVisualStyle.SAKURA -> Color(0xFF425E96)
        NpcVisualStyle.TAKUMI -> Color(0xFF282028)
        NpcVisualStyle.HAYATO -> Color(0xFFECEFF4)
    }
    val accentColor = when (npc.style) {
        NpcVisualStyle.HARUKA -> Color(0xFF8F3E5E)
        NpcVisualStyle.GEN -> ParchmentCream
        NpcVisualStyle.KENJI -> LanternRed
        NpcVisualStyle.SAKURA -> WarmGlow
        NpcVisualStyle.TAKUMI -> LanternRed
        NpcVisualStyle.HAYATO -> Color(0xFF323E58)
    }

    if (isHighlighted) {
        d.addGlow(worldPos.x, 0.14f, worldPos.z, 0.14f, WarmGlow, alpha = 0.42f)
    }

    d.addBillboard(worldPos.x, 0f, worldPos.z, bias = 3) { pt ->
        val px = (pt.scale * 0.0112f).coerceIn(1.8f, 5.0f)
        val bob = if (frame % 8 < 4) -px * 0.9f else 0f
        val cx = pt.x
        val by = pt.y + bob

        fun block(gx: Float, gy: Float, gw: Float, gh: Float, c: Color) {
            drawRect(
                color = col(c),
                topLeft = Offset(cx + gx * px, by + gy * px),
                size = Size(gw * px + 0.5f, gh * px + 0.5f)
            )
        }

        block(-3.2f, -3.2f, 2.5f, 3.2f, WoodDark)
        block(0.8f, -3.2f, 2.5f, 3.2f, WoodDark)
        block(-4.8f, -12.2f, 9.6f, 9.2f, PixelOutline)
        block(-3.8f, -11.2f, 7.6f, 7.2f, robeColor)
        block(-3.8f, -8.0f, 7.6f, 2.2f, accentColor)
        block(-4.5f, -19.8f, 9.0f, 8.0f, PixelOutline)
        block(-3.6f, -18.8f, 7.2f, 6.2f, Color(0xFFFFDFC4))
        block(-3.8f, -20.2f, 7.6f, 2.6f, Color(0xFF382012))
        block(-2.0f, -15.8f, 1.2f, 1.4f, PixelOutline)
        block(1.0f, -15.8f, 1.2f, 1.4f, PixelOutline)
    }
}

private fun add3dAtmosphereParticles(
    d: Pixel3dDrawList,
    room: PixelWalkRoom,
    frame: Int,
    isRaining: Boolean,
    isNight: Boolean
) {
    val is6Bit = d.is6BitMode
    if (isRaining) {
        for (i in 0..17) {
            val rx = -0.95f + ((i * 37 + frame * 3) % 190) / 100f
            val rz = -0.60f + ((i * 53) % 120) / 100f
            val ry = 0.85f - (((frame * 4 + i * 11) % 24) / 24f) * 0.85f
            d.addBillboard(rx, ry, rz, bias = 4) { pt ->
                val c = if (is6Bit) Retro6BitPalette.quantize(Color(0xFFD6EEF8)) else Color(0xFFD6EEF8)
                drawRect(
                    color = c.copy(alpha = 0.65f),
                    topLeft = Offset(pt.x, pt.y),
                    size = Size(2f, 9f)
                )
            }
        }
    } else if (room == PixelWalkRoom.ONSEN || room == PixelWalkRoom.RYOKAN || room == PixelWalkRoom.NIGHT_IZAKAYA) {
        val particleCol = if (isNight || room == PixelWalkRoom.NIGHT_IZAKAYA) WarmGlow else SakuraPink
        for (i in 0..7) {
            val phase = ((frame + i * 3) % 24) / 24f
            val px = -0.85f + ((i * 41 + frame * 2) % 170) / 100f
            val pz = -0.50f + ((i * 29) % 100) / 100f
            val py = if (isNight || room == PixelWalkRoom.NIGHT_IZAKAYA) {
                0.15f + sin(phase * 2f * PI).toFloat() * 0.14f + 0.12f
            } else {
                0.78f - phase * 0.72f
            }
            d.addBillboard(px, py, pz, bias = 4) { pt ->
                val c = if (is6Bit) Retro6BitPalette.quantize(particleCol) else particleCol
                drawRect(c, Offset(pt.x, pt.y), Size(4f, 4f))
            }
        }
    }
}
