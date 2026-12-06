package com.travelpilot.app.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import kotlin.math.PI
import kotlin.math.sin

/* ============================================================================
 *  ROOM A: HIGH-DETAIL 3/4 TRADITIONAL TATAMI RYOKAN INTERIOR (256x160)
 * ============================================================================ */
internal fun DrawScope.drawFineRyokanInteriorDiorama(
    g: FineDioramaGrid,
    frame: Int,
    isRaining: Boolean,
    isNight: Boolean,
    boostTatami: Boolean,
    boostYukata: Boolean,
    boostKaiseki: Boolean,
    boostGeta: Boolean
) {
    // Soft garden view seen through top shoji balcony windows
    val sky = if (isRaining) Color(0xFF8EA19B) else if (isNight) Color(0xFF323956) else Color(0xFFCFDFC2)
    g.rect(0f, 0f, 256f, 28f, sky)
    g.rect(12f, 6f, 28f, 18f, BambooDark)
    g.rect(210f, 5f, 32f, 20f, MeadowDeep)

    // Warm Cedar Plank Hallway & Shoji Back Wall
    g.rect(0f, 26f, 256f, 134f, WoodMid)
    g.rect(0f, 26f, 256f, 30f, PlasterWall)
    g.rect(0f, 54f, 256f, 3f, WoodDark)

    // Left Bamboo Lattice Window + Glowing Shoji Center Doors
    g.outlinedBox(18f, 28f, 44f, 24f, Color(0xFFDCE5C9))
    for (x in 24..56 step 7) g.rect(x.toFloat(), 28f, 1.5f, 24f, WoodDark)
    val glow = if (isNight) WarmGlow else CandleCore
    g.outlinedBox(108f, 22f, 62f, 34f, glow)
    for (x in 118..164 step 10) g.rect(x.toFloat(), 22f, 1.5f, 34f, WoodDark)
    for (y in 30..48 step 8) g.rect(108f, y.toFloat(), 62f, 1.2f, WoodDark)

    // Tatami Woven Mats Mat Floor [Interactive: ryokan_tatami at (0.25, 0.56) -> (64, 90)]
    val tatamiHighlight = if (boostTatami) Color(0xFFA7C678) else Color(0xFF8EA960)
    g.outlinedBox(24f, 62f, 96f, 52f, tatamiHighlight, outline = WoodDeep, topHighlight = MeadowSunlit)
    // Black Heri borders (never step on borders!)
    g.rect(24f, 62f, 96f, 3f, Color(0xFF282B26))
    g.rect(24f, 86f, 96f, 3f, Color(0xFF282B26))
    g.rect(24f, 111f, 96f, 3f, Color(0xFF282B26))
    g.rect(72f, 62f, 3f, 52f, Color(0xFF282B26))
    // Woven tatami straw lines
    for (ty in 67..109 step 4) {
        g.rect(28f, ty.toFloat(), 40f, 1f, MeadowMid.copy(alpha = 0.4f))
        g.rect(78f, ty.toFloat(), 38f, 1f, MeadowMid.copy(alpha = 0.4f))
    }

    // Hanging Yukata Rack [Interactive: ryokan_yukata at (0.54, 0.44) -> (138, 70)]
    g.shadowOval(138f, 84f, 13f, 4f)
    g.outlinedBox(126f, 48f, 24f, 4f, WoodDark, topHighlight = WoodHighlight)
    g.rect(128f, 52f, 2.5f, 32f, WoodDeep)
    g.rect(145f, 52f, 2.5f, 32f, WoodDeep)
    val yukataColor = if (boostYukata) Color(0xFF4C7EB3) else Color(0xFF33557A)
    g.outlinedBox(131f, 51f, 14f, 26f, yukataColor, topHighlight = Color(0xFF78A9D8))
    // Left-over-right 'y' collar detail
    g.rect(134f, 51f, 8f, 3f, ParchmentCream)
    g.rect(132f, 65f, 12f, 3f, LanternRed) // Crimson Obi sash

    // Kaiseki Lacquer Table & Steam [Interactive: ryokan_kaiseki at (0.78, 0.62) -> (200, 99)]
    g.outlinedBox(166f, 70f, 68f, 44f, Color(0xFF93B065), outline = WoodDeep)
    g.rect(166f, 70f, 68f, 3f, Color(0xFF282B26))
    g.shadowOval(200f, 108f, 22f, 7f)
    g.outlinedBox(182f, 88f, 36f, 18f, WoodDark, topHighlight = WoodHighlight)
    g.outlinedBox(186f, 90f, 10f, 7f, ParchmentCream) // Rice bowl
    g.outlinedBox(200f, 90f, 12f, 7f, Color(0xFFC24B38)) // Miso lacquer bowl
    g.outlinedBox(189f, 99f, 22f, 4f, StoneLight) // Grilled fish plate
    // Animated miso steam
    val steamDrift = if (boostKaiseki || frame % 8 < 4) -2f else 0f
    g.rect(203f, 84f + steamDrift, 3f, 2f, Color.White.copy(alpha = 0.7f))
    g.rect(207f, 81f + steamDrift, 2.5f, 2f, CandleCore.copy(alpha = 0.6f))

    // Genkan Entrance Stone & Geta Clogs [Interactive: ryokan_geta at (0.24, 0.79) -> (61, 126)]
    g.outlinedBox(20f, 118f, 82f, 34f, StoneMid, outline = StoneDeep, topHighlight = StoneLight)
    for (sx in 28..92 step 16) {
        g.rect(sx.toFloat(), 120f, 1f, 30f, StoneDark)
    }
    // Pair of neat outbound geta clogs (facing outside!)
    val getaGlow = if (boostGeta) WarmGlow else WoodHighlight
    g.outlinedBox(50f, 124f, 8f, 12f, getaGlow, topHighlight = CandleCore)
    g.rect(51f, 128f, 6f, 2f, LanternRed)
    g.outlinedBox(62f, 124f, 8f, 12f, getaGlow, topHighlight = CandleCore)
    g.rect(63f, 128f, 6f, 2f, LanternRed)
}

/* ============================================================================
 *  ROOM B: HIGH-DETAIL 3/4 JAPAN AIRPORT TERMINAL DIORAMA (256x160)
 * ============================================================================ */
internal fun DrawScope.drawFineAirportDiorama(
    g: FineDioramaGrid,
    frame: Int,
    isNight: Boolean,
    boostCounter: Boolean,
    boostSecurity: Boolean,
    boostEscalator: Boolean,
    boostIcCard: Boolean
) {
    // 1. Panoramic Glass Window Showing Runway & Animated Plane
    val sky = if (isNight) Color(0xFF283A5E) else Color(0xFF9ED0F2)
    g.rect(0f, 0f, 256f, 44f, sky)
    g.rect(0f, 36f, 256f, 8f, Color(0xFF6B7785)) // Runway tarmac
    // Subtle cruising pixel airplane across tarmac glass
    val planeX = ((frame * 7) % 240).toFloat()
    g.outlinedBox(planeX, 16f, 24f, 6f, Color.White, outline = RoofSlateDeep)
    g.rect(planeX + 4f, 12f, 5f, 4f, LanternRed) // Tail fin
    g.rect(planeX + 8f, 21f, 10f, 3f, Color(0xFFC5D5E4)) // Wing
    // Window Mullion Beams
    for (mx in 0..256 step 42) {
        g.rect(mx.toFloat(), 0f, 2.5f, 44f, RoofSlateDark)
    }

    // 2. Polished Pale-Marble Terminal Concourse Floor
    g.rect(0f, 44f, 256f, 116f, Color(0xFFECEFF4))
    for (row in 0..5) {
        val y = 48f + row * 19f
        g.rect(0f, y, 256f, 1f, Color(0xFFD5DCE6))
    }
    for (col in 0..9) {
        val x = col * 26f
        g.rect(x, 44f, 1f, 116f, Color(0xFFDCE3EC))
    }
    // Tactile yellow guide strip along floor (`점자 유도블록`)
    g.rect(14f, 106f, 228f, 4f, Color(0xFFEFC64F))

    // 3. LED Departure Flight Board Top-Center
    g.outlinedBox(94f, 46f, 70f, 16f, Color(0xFF1F2B3A), topHighlight = RoofSlateMid)
    val blink = if (frame % 6 < 3) WarmGlow else Color(0xFF6CE5B1)
    g.rect(98f, 50f, 22f, 2f, blink)
    g.rect(126f, 50f, 32f, 2f, Color.White)
    g.rect(98f, 55f, 18f, 2f, CandleCore)
    g.rect(122f, 55f, 36f, 2f, blink)

    // 4. Immigration Counter & No-Camera Sign [Interactive: airport_counter at (0.24, 0.45) -> (61, 72)]
    val boothTint = if (boostCounter) Color(0xFF5683B5) else Color(0xFF395D87)
    g.shadowOval(61f, 92f, 28f, 5f)
    g.outlinedBox(34f, 54f, 54f, 34f, boothTint, topHighlight = Color(0xFF83B1E3))
    g.outlinedBox(42f, 58f, 22f, 12f, Color(0xFFCDE7FF)) // Glass screen
    // Bright Red No-Photo Sign
    g.outlinedBox(72f, 58f, 11f, 11f, LanternRed, topHighlight = Color.White)
    g.rect(74f, 63f, 7f, 2f, Color.White)

    // 5. Luggage Cart & Battery Tray [Interactive: airport_security at (0.54, 0.56) -> (138, 90)]
    val cartTone = if (boostSecurity) WarmGlow else Color(0xFF9EB0C2)
    g.shadowOval(138f, 101f, 16f, 4f)
    g.outlinedBox(122f, 78f, 32f, 18f, cartTone, topHighlight = Color.White)
    g.outlinedBox(125f, 68f, 14f, 14f, Color(0xFF456D96), topHighlight = Color(0xFF7CA7D6)) // Suitcase 1
    g.outlinedBox(140f, 73f, 11f, 10f, LanternRed, topHighlight = WarmGlow) // Carry-on

    // 6. Airport Escalator with Step Motion [Interactive: airport_escalator at (0.80, 0.52) -> (205, 83)]
    val escTone = if (boostEscalator) Color(0xFF7EC5C4) else RoofSlateMid
    g.outlinedBox(182f, 52f, 44f, 44f, RoofSlateDark, topHighlight = escTone)
    val stepShift = (frame % 6) * 1.5f
    for (s in 0..4) {
        g.rect(187f, 57f + s * 7f + stepShift * 0.4f, 34f, 3f, Color(0xFFB5C2CF))
    }
    g.rect(204f, 52f, 3f, 44f, Color(0xFF363E47)) // Center divider rail

    // 7. IC Card Gate & Ticket Kiosk [Interactive: airport_iccard at (0.25, 0.78) -> (64, 125)]
    val gateGlow = if (boostIcCard) Color(0xFF6FE8A5) else Color(0xFF4EA8DE)
    g.shadowOval(64f, 138f, 22f, 5f)
    g.outlinedBox(40f, 112f, 16f, 24f, Color(0xFF395D87), topHighlight = Color(0xFF83B1E3))
    g.outlinedBox(72f, 112f, 16f, 24f, Color(0xFF395D87), topHighlight = Color(0xFF83B1E3))
    g.rect(44f, 115f, 8f, 5f, gateGlow)
    g.rect(76f, 115f, 8f, 5f, gateGlow)
    g.rect(56f, 123f, 16f, 4f, LanternRed) // Flap door
}

/* ============================================================================
 *  ROOM C: HIGH-DETAIL 3/4 CITY HOTEL LOBBY DIORAMA (256x160)
 * ============================================================================ */
internal fun DrawScope.drawFineHotelDiorama(
    g: FineDioramaGrid,
    frame: Int,
    boostDesk: Boolean,
    boostKey: Boolean,
    boostBath: Boolean,
    boostBreakfast: Boolean
) {
    // 1. Marble Wall Backdrop + Warm Chandelier Light
    g.rect(0f, 0f, 256f, 44f, Color(0xFFF3E7D3))
    g.rect(0f, 40f, 256f, 5f, WoodDark)
    // Brass wall sconces
    listOf(44f, 128f, 212f).forEach { lx ->
        g.ditherGlow(lx, 20f, 12f, WarmGlow, 0.30f)
        g.outlinedBox(lx - 4f, 14f, 8f, 10f, CandleCore, topHighlight = WarmGlow)
    }

    // 2. Crimson Burgundy Plush Lobby Carpet + Cream Marble Trim
    g.rect(0f, 45f, 256f, 115f, Color(0xFF7B2D39))
    g.rect(14f, 54f, 228f, 94f, Color(0xFF8E3745))
    g.rect(18f, 58f, 220f, 86f, Color(0xFFEADBC0).copy(alpha = 0.14f))

    // 3. Concierge Desk & Silver Call Bell [Interactive: hotel_desk at (0.28, 0.48) -> (72, 77)]
    val deskFill = if (boostDesk) WoodLight else WoodMid
    g.shadowOval(72f, 96f, 34f, 5f)
    g.outlinedBox(38f, 58f, 68f, 34f, deskFill, topHighlight = WoodHighlight, bottomShade = WoodDeep)
    g.rect(42f, 58f, 60f, 5f, Color(0xFFFDF5E6)) // Marble counter top
    // Brass bell on desk
    g.outlinedBox(68f, 52f, 8f, 6f, WarmGlow, topHighlight = Color.White)

    // 4. Keycard Stand & Slipper Zone Mat [Interactive: hotel_key at (0.56, 0.56) -> (143, 90)]
    val keyFill = if (boostKey) WarmGlow else ParchmentCream
    g.shadowOval(143f, 102f, 16f, 4f)
    g.outlinedBox(126f, 76f, 34f, 22f, Color(0xFF5A3727), topHighlight = WoodHighlight)
    g.outlinedBox(132f, 79f, 11f, 8f, keyFill) // Room keycard
    g.outlinedBox(146f, 83f, 8f, 11f, Color.White) // Room-only slippers

    // 5. Unit-Bath Curtained Corner Model [Interactive: hotel_bath at (0.79, 0.62) -> (202, 99)]
    val tileFill = if (boostBath) Color(0xFFB5E3EA) else Color(0xFFD5EFF2)
    g.outlinedBox(176f, 64f, 52f, 46f, tileFill, topHighlight = Color.White)
    g.outlinedBox(182f, 84f, 40f, 18f, Color.White, outline = RoofSlateMid) // Porcelain tub
    // Striped shower curtain tucked neatly inside tub
    for (cx in 185..215 step 5) {
        g.rect(cx.toFloat(), 68f, 3f, 24f, Color(0xFF7EBEC9))
    }

    // 6. Breakfast Lounge Table & Croissant Tray [Interactive: hotel_breakfast at (0.25, 0.78) -> (64, 125)]
    val tableGlow = if (boostBreakfast) WarmGlow else ParchmentCream
    g.shadowOval(64f, 138f, 24f, 5f)
    g.outlinedBox(40f, 112f, 48f, 24f, WoodMid, topHighlight = tableGlow)
    g.rect(44f, 114f, 40f, 12f, Color.White) // Tablecloth
    g.outlinedBox(50f, 116f, 10f, 6f, Color(0xFFE39E4C)) // Croissant
    g.outlinedBox(66f, 116f, 8f, 7f, Color(0xFF523525)) // Coffee mug
}

/* ============================================================================
 *  ROOM D: HIGH-DETAIL 3/4 LOCAL RAMEN & SUSHI RESTAURANT (256x160)
 * ============================================================================ */
internal fun DrawScope.drawFineRestaurantDiorama(
    g: FineDioramaGrid,
    frame: Int,
    boostTicket: Boolean,
    boostOshibori: Boolean,
    boostRamen: Boolean,
    boostTray: Boolean
) {
    // 1. Warm Cedar Shop Wall + Navy Noren Banners
    g.rect(0f, 0f, 256f, 42f, PlasterWall)
    g.rect(0f, 38f, 256f, 4f, WoodDark)
    // Hanging Restaurant Noren Curtains Top-Center
    val sway = if (frame % 12 < 6) 0f else 1f
    for (n in 0..4) {
        g.outlinedBox(86f + n * 18f + sway * 0.4f, 8f, 15f, 24f, Color(0xFF28466E), topHighlight = Color(0xFF4774AD))
        g.rect(90f + n * 18f + sway * 0.4f, 15f, 7f, 7f, ParchmentCream)
    }

    // 2. Warm Tile & Timber Restaurant Floor
    g.rect(0f, 42f, 256f, 118f, Color(0xFFD8B88E))
    for (y in 44..156 step 12) g.rect(0f, y.toFloat(), 256f, 1f, WoodLight.copy(alpha = 0.45f))

    // 3. Shokkenki Meal Ticket Vending Machine [Interactive: restaurant_ticket at (0.22, 0.50) -> (56, 80)]
    val vmTone = if (boostTicket) WarmGlow else Color(0xFFD7483B)
    g.shadowOval(56f, 102f, 16f, 4f)
    g.outlinedBox(38f, 46f, 36f, 52f, Color(0xFFC43D31), topHighlight = vmTone)
    for (r in 0..2) {
        for (c in 0..3) {
            val btnColor = if ((r + c + frame / 8) % 5 == 0) WarmGlow else CandleCore
            g.rect(42f + c * 7f, 52f + r * 8f, 5f, 5f, btnColor)
        }
    }
    g.outlinedBox(44f, 82f, 24f, 9f, RoofSlateDeep) // Ticket dispenser slot

    // 4. Long Hinoki Wood Counter (`다찌석`)
    g.shadowOval(162f, 102f, 68f, 5f)
    g.outlinedBox(94f, 68f, 136f, 28f, WoodHighlight, topHighlight = CandleCore, bottomShade = WoodMid)
    // Round wooden counter stools
    listOf(114f, 146f, 178f, 210f).forEach { sx ->
        g.outlinedBox(sx - 6f, 98f, 12f, 10f, WoodMid, topHighlight = WoodHighlight)
    }

    // 5. Steaming Oshibori Towel Basket [Interactive: restaurant_oshibori at (0.49, 0.57) -> (125, 91)]
    val oshTone = if (boostOshibori) WarmGlow else Color.White
    g.outlinedBox(115f, 75f, 20f, 10f, WoodDark, topHighlight = WoodLight)
    g.outlinedBox(118f, 77f, 14f, 5f, oshTone)

    // 6. Hot Tonkotsu Ramen Bowl & Steam [Interactive: restaurant_ramen at (0.72, 0.58) -> (184, 93)]
    g.outlinedBox(172f, 74f, 24f, 13f, Color(0xFF282830), topHighlight = LanternRed)
    g.rect(175f, 76f, 18f, 7f, WarmGlow) // Broth & noodles
    g.rect(178f, 77f, 4f, 4f, Color(0xFFF6A5A5)) // Chashu pork
    val steamRise = if (boostRamen || frame % 8 < 4) -2f else 0f
    g.rect(178f, 66f + steamRise, 3f, 4f, Color.White.copy(alpha = 0.78f))
    g.rect(185f, 64f + steamRise, 3f, 4f, CandleCore.copy(alpha = 0.72f))

    // 7. Register & Blue Coin Cash Tray (`카시톤`) [Interactive: restaurant_tray at (0.65, 0.80) -> (166, 128)]
    val trayGlow = if (boostTray) WarmGlow else Color(0xFF4C80BA)
    g.shadowOval(166f, 142f, 24f, 5f)
    g.outlinedBox(142f, 114f, 48f, 24f, WoodMid, topHighlight = WoodHighlight)
    g.outlinedBox(146f, 116f, 18f, 14f, RoofSlateMid, topHighlight = RoofSlateLight) // Register
    g.outlinedBox(168f, 120f, 16f, 10f, trayGlow, topHighlight = CandleCore) // Cash tray
    g.px(174f, 124f, WarmGlow) // Coin on tray
    g.px(178f, 124f, ParchmentCream)
}
