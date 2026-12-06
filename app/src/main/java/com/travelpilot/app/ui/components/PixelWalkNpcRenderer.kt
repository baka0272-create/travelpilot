package com.travelpilot.app.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.travelpilot.app.data.model.NpcVisualStyle
import com.travelpilot.app.data.model.PixelTownNpc
import kotlin.math.PI
import kotlin.math.sin

private const val NPC_GRID_COLS = 256f
private const val NPC_GRID_ROWS = 160f

private val NpcOutline = Color(0xFF382012)
private val NpcShadow = Color(0xFF2D190D)
private val NpcSkin = Color(0xFFFFDFC4)
private val NpcBlush = Color(0xFFF2B3BC)
private val NpcGold = Color(0xFFFFCF70)
private val NpcCream = Color(0xFFFFF4D6)

private class NpcDrawGrid(private val scope: DrawScope) {
    val ux: Float = scope.size.width / NPC_GRID_COLS
    val uy: Float = scope.size.height / NPC_GRID_ROWS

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

    fun box(
        gx: Float,
        gy: Float,
        gw: Float,
        gh: Float,
        fill: Color,
        topHighlight: Color? = null
    ) {
        rect(gx, gy, gw, gh, NpcOutline)
        if (gw > 2f && gh > 2f) {
            rect(gx + 1f, gy + 1f, gw - 2f, gh - 2f, fill)
            if (topHighlight != null) {
                rect(gx + 1f, gy + 1f, gw - 2f, 1f, topHighlight)
            }
        }
    }
}

/**
 * Draws the animated resident Japanese cultural NPC inside the 256x160 3/4 oblique diorama.
 */
fun DrawScope.drawAnimatedTownNpc(
    npc: PixelTownNpc,
    frame: Int,
    isHighlighted: Boolean
) {
    val g = NpcDrawGrid(this)
    val phase = ((frame % 24) / 24f) * (2f * PI.toFloat())
    val patrolOffsetX = sin(phase) * (npc.patrolRadiusX * NPC_GRID_COLS)
    val cx = npc.baseXFraction * NPC_GRID_COLS + patrolOffsetX
    val cy = npc.baseYFraction * NPC_GRID_ROWS
    val walkBob = if (frame % 6 < 3) -0.9f else 0f
    val topY = cy - 19f + walkBob

    if (isHighlighted) {
        val r = 9f + (if (frame % 4 < 2) 1f else 0f)
        val c = NpcGold
        g.rect(cx - r, cy - 22f, 3.5f, 1.5f, c)
        g.rect(cx - r, cy - 22f, 1.5f, 3.5f, c)
        g.rect(cx + r - 3.5f, cy - 22f, 3.5f, 1.5f, c)
        g.rect(cx + r - 1.5f, cy - 22f, 1.5f, 3.5f, c)
        g.rect(cx - r, cy + 1f, 3.5f, 1.5f, c)
        g.rect(cx + r - 3.5f, cy + 1f, 3.5f, 1.5f, c)
    }

    g.rect(cx - 5.5f, cy - 0.5f, 11f, 3f, NpcShadow.copy(alpha = 0.28f))

    when (npc.style) {
        NpcVisualStyle.HARUKA -> {
            // Okami Haruka: Sakura kimono + plum obi sash + waving folding fan
            g.box(cx - 4f, topY + 15f, 3.5f, 4f, Color(0xFF8F572E))
            g.box(cx + 0.5f, topY + 15f, 3.5f, 4f, Color(0xFF8F572E))
            g.box(cx - 5f, topY + 8f, 10f, 8.5f, Color(0xFFF2B3BC), topHighlight = Color(0xFFFDE0E4))
            g.rect(cx - 4.5f, topY + 11.5f, 9f, 2.5f, Color(0xFF8D3B5E))
            g.box(cx - 4.5f, topY + 2f, 9f, 6.5f, NpcSkin)
            g.box(cx - 2.5f, topY - 1.5f, 5f, 3.5f, Color(0xFF3A241A))
            g.px(cx + 2f, topY + 0.5f, Color(0xFFD85742))
            g.rect(cx - 4f, topY + 2f, 8f, 2f, Color(0xFF3A241A))
            g.px(cx - 2f, topY + 5f, NpcOutline)
            g.px(cx + 1.5f, topY + 5f, NpcOutline)
            g.px(cx - 3f, topY + 6f, NpcBlush)
            g.px(cx + 2.5f, topY + 6f, NpcBlush)
            val fanLift = if (frame % 8 < 4) -1.5f else 0.5f
            g.box(cx + 4.5f, topY + 7f + fanLift, 4.5f, 3.5f, Color(0xFFFFCF70), topHighlight = NpcCream)
        }

        NpcVisualStyle.GEN -> {
            // Onsen Caretaker Gen: Indigo samue robe + white towel around neck + hinoki bucket
            g.box(cx - 4f, topY + 15f, 3.5f, 4f, Color(0xFF663A1F))
            g.box(cx + 0.5f, topY + 15f, 3.5f, 4f, Color(0xFF663A1F))
            g.box(cx - 5f, topY + 8f, 10f, 8f, Color(0xFF426A73), topHighlight = Color(0xFF65939D))
            g.rect(cx - 3.5f, topY + 8.5f, 7f, 2f, NpcCream) // Neck bath towel
            g.box(cx - 4.5f, topY + 2f, 9f, 6.5f, NpcSkin)
            g.rect(cx - 4.5f, topY + 1.5f, 9f, 2f, Color(0xFF5D534B)) // Silver-salt hair
            g.px(cx - 2f, topY + 5f, NpcOutline)
            g.px(cx + 1.5f, topY + 5f, NpcOutline)
            g.rect(cx - 2f, topY + 6.5f, 4f, 1f, Color(0xFF5D534B)) // Friendly beard
            val bucketLift = if (frame % 8 < 4) -1f else 0.5f
            g.box(cx + 4.5f, topY + 10f + bucketLift, 4.5f, 4f, Color(0xFFE4B678), topHighlight = NpcCream)
        }

        NpcVisualStyle.KENJI -> {
            // Master Kenji: Charcoal happi apron + white hachimaki headband + yakitori paddle
            g.box(cx - 4f, topY + 15f, 3.5f, 4f, Color(0xFF363E47))
            g.box(cx + 0.5f, topY + 15f, 3.5f, 4f, Color(0xFF363E47))
            g.box(cx - 5f, topY + 8f, 10f, 8f, Color(0xFF2B4159), topHighlight = Color(0xFF47698E))
            g.rect(cx - 3.5f, topY + 10f, 7f, 5f, NpcCream)
            g.box(cx - 4.5f, topY + 2f, 9f, 6.5f, NpcSkin)
            g.rect(cx - 4.5f, topY + 1.5f, 9f, 2.5f, NpcCream)
            g.px(cx + 4.5f, topY + 2f, Color(0xFFD85742))
            g.px(cx - 2f, topY + 5f, NpcOutline)
            g.px(cx + 1.5f, topY + 5f, NpcOutline)
            g.rect(cx - 2f, topY + 6.5f, 4f, 1f, Color(0xFF4A2E1E))
            val wave = if (frame % 6 < 3) -1.5f else 0.8f
            g.box(cx + 4.5f, topY + 8f + wave, 4f, 4f, Color(0xFFD85742), topHighlight = NpcGold)
        }

        NpcVisualStyle.SAKURA -> {
            // Airport Staff Sakura: Sky-navy airline uniform + crimson scarf + pillbox cap
            val stride = if (frame % 4 < 2) -0.6f else 0.6f
            g.box(cx - 4f, topY + 15f + stride * 0.4f, 3.5f, 4f, Color(0xFF223654))
            g.box(cx + 0.5f, topY + 15f - stride * 0.4f, 3.5f, 4f, Color(0xFF223654))
            g.box(cx - 5f, topY + 8f, 10f, 8f, Color(0xFF2E5B88), topHighlight = Color(0xFF4F84B8))
            g.rect(cx - 1.5f, topY + 8.5f, 3f, 3f, Color(0xFFD85742)) // Scarf knot
            g.box(cx - 4.5f, topY + 2f, 9f, 6.5f, NpcSkin)
            g.box(cx - 4f, topY - 1f, 8f, 3f, Color(0xFF223654), topHighlight = Color(0xFFD85742)) // Airline hat
            g.rect(cx - 4.5f, topY + 2f, 2f, 5f, Color(0xFF3A241A))
            g.rect(cx + 2.5f, topY + 2f, 2f, 5f, Color(0xFF3A241A))
            g.px(cx - 2f, topY + 5f, NpcOutline)
            g.px(cx + 1.5f, topY + 5f, NpcOutline)
            g.px(cx - 3f, topY + 6f, NpcBlush)
            g.px(cx + 2.5f, topY + 6f, NpcBlush)
            val boardLift = if (frame % 10 < 5) -1.5f else 0f
            g.box(cx - 8.5f, topY + 7f + boardLift, 4f, 5f, NpcCream, topHighlight = NpcGold)
        }

        NpcVisualStyle.TAKUMI -> {
            // Hotel Concierge Takumi: Burgundy bellboy blazer + gold lapel buttons + brass key tag
            g.box(cx - 4f, topY + 15f, 3.5f, 4f, Color(0xFF282832))
            g.box(cx + 0.5f, topY + 15f, 3.5f, 4f, Color(0xFF282832))
            g.box(cx - 5f, topY + 8f, 10f, 8f, Color(0xFF7D2E38), topHighlight = Color(0xFFA84754))
            g.rect(cx - 1f, topY + 9f, 2f, 6f, NpcGold)
            g.box(cx - 4.5f, topY + 2f, 9f, 6.5f, NpcSkin)
            g.box(cx - 4.5f, topY - 0.8f, 9f, 3f, Color(0xFF7D2E38), topHighlight = NpcGold) // Concierge cap
            g.px(cx - 2f, topY + 5f, NpcOutline)
            g.px(cx + 1.5f, topY + 5f, NpcOutline)
            val bellWave = if (frame % 8 < 4) -1.2f else 0.4f
            g.box(cx + 4.5f, topY + 9f + bellWave, 3.5f, 3.5f, NpcGold, topHighlight = NpcCream)
        }

        NpcVisualStyle.HAYATO -> {
            // Chef Hayato: Crisp white itamae coat + wooden ladle/chopsticks + green headband
            g.box(cx - 4f, topY + 15f, 3.5f, 4f, Color(0xFF3A3530))
            g.box(cx + 0.5f, topY + 15f, 3.5f, 4f, Color(0xFF3A3530))
            g.box(cx - 5f, topY + 8f, 10f, 8f, NpcCream, topHighlight = Color.White)
            g.rect(cx - 4f, topY + 10f, 8f, 5f, Color(0xFF47642E)) // Olive chef apron
            g.box(cx - 4.5f, topY + 2f, 9f, 6.5f, NpcSkin)
            g.rect(cx - 4.5f, topY + 1.5f, 9f, 2.2f, Color(0xFF47642E)) // Chef hachimaki
            g.px(cx - 2f, topY + 5f, NpcOutline)
            g.px(cx + 1.5f, topY + 5f, NpcOutline)
            val bowlBob = if (frame % 8 < 4) -1.2f else 0.5f
            g.box(cx + 4.5f, topY + 8f + bowlBob, 4.5f, 3.5f, Color(0xFFD85742), topHighlight = NpcCream)
        }
    }
}
