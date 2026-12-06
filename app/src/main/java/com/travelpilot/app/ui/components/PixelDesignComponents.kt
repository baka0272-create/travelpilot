package com.travelpilot.app.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.travelpilot.app.ui.theme.IosBlue

// Additional 6-bit Stardew Retro Tokens complementing PixelArtComponents.kt
val PixelWoodHighlight = Color(0xFFD49A6A)
val PixelParchmentClean = Color(0xFFFFFDF8)
val PixelSlateBorder = Color(0xFF94A3B8)
val PixelSlateDark = Color(0xFF475569)
val PixelCobaltDark = Color(0xFF0055B3)
val PixelCobaltHighlight = Color(0xFF5EB3FF)

enum class RetroCardTone {
    Parchment,
    IvoryClean,
    WoodAccent
}

enum class RetroButtonTone {
    Cobalt,
    Gold,
    LeafGreen,
    Wood
}

/**
 * Draws a subtle Stardew-inspired Bayer dot-matrix texture inside the target bounds.
 * Keeps center contrast soft so body text remains crisp and readable.
 */
fun Modifier.retroDotTexture(
    dotColor: Color = PixelWoodWarm,
    dotAlpha: Float = 0.06f,
    edgeDotAlpha: Float = 0.14f,
    dotSize: Dp = 2.dp,
    step: Dp = 8.dp
): Modifier = drawBehind {
    drawBayerDotPattern(
        dotColor = dotColor,
        baseAlpha = dotAlpha,
        edgeAlpha = edgeDotAlpha,
        dotPx = dotSize.toPx(),
        stepPx = step.toPx()
    )
}

private fun DrawScope.drawBayerDotPattern(
    dotColor: Color,
    baseAlpha: Float,
    edgeAlpha: Float,
    dotPx: Float,
    stepPx: Float
) {
    if (size.width <= 0f || size.height <= 0f || stepPx <= 0f) return
    val edgeBand = (stepPx * 2.2f).coerceAtMost(size.height * 0.28f)
    var row = 0
    var y = stepPx * 0.5f
    while (y < size.height - dotPx) {
        val inEdgeBand = y <= edgeBand || y >= (size.height - edgeBand)
        val alpha = if (inEdgeBand) edgeAlpha else baseAlpha
        val xOffset = if (row % 2 == 1) stepPx * 0.5f else 0f
        var x = stepPx * 0.5f + xOffset
        while (x < size.width - dotPx) {
            drawRect(
                color = dotColor.copy(alpha = alpha),
                topLeft = Offset(x, y),
                size = Size(dotPx, dotPx)
            )
            x += stepPx
        }
        y += stepPx
        row++
    }
}

/**
 * Stardew-style 6-bit pixel card with stepped hard pixel shadow, 2-tone bevel border,
 * corner dot accents, and subtle Bayer dot-matrix surface texture.
 */
@Composable
fun RetroPixelCard(
    modifier: Modifier = Modifier,
    tone: RetroCardTone = RetroCardTone.IvoryClean,
    cornerRadius: Dp = 14.dp,
    shadowOffset: Dp = 3.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val bgColor = when (tone) {
        RetroCardTone.Parchment -> PixelParchment
        RetroCardTone.IvoryClean -> PixelParchmentClean
        RetroCardTone.WoodAccent -> Color(0xFFFFF3DC)
    }
    val borderColor = when (tone) {
        RetroCardTone.Parchment -> PixelWoodWarm
        RetroCardTone.IvoryClean -> PixelSlateBorder.copy(alpha = 0.72f)
        RetroCardTone.WoodAccent -> PixelWoodDark
    }
    val shadowColor = when (tone) {
        RetroCardTone.Parchment -> PixelWoodDark.copy(alpha = 0.24f)
        RetroCardTone.IvoryClean -> Color(0xFF1F2D3D).copy(alpha = 0.14f)
        RetroCardTone.WoodAccent -> PixelWoodDark.copy(alpha = 0.34f)
    }
    val dotColor = when (tone) {
        RetroCardTone.Parchment -> PixelWoodWarm
        RetroCardTone.IvoryClean -> PixelSlateDark
        RetroCardTone.WoodAccent -> PixelWoodDark
    }
    val highlightColor = when (tone) {
        RetroCardTone.Parchment -> Color.White.copy(alpha = 0.85f)
        RetroCardTone.IvoryClean -> Color.White.copy(alpha = 0.92f)
        RetroCardTone.WoodAccent -> PixelWoodHighlight.copy(alpha = 0.55f)
    }

    val shape = RoundedCornerShape(cornerRadius)
    val clickableMod = if (onClick != null) {
        Modifier.clickable(onClick = onClick)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .padding(end = shadowOffset, bottom = shadowOffset)
            .drawBehind {
                val off = shadowOffset.toPx()
                val rad = cornerRadius.toPx()
                // Crisp stepped hard pixel drop shadow (no blur)
                drawRoundRect(
                    color = shadowColor,
                    topLeft = Offset(off, off),
                    size = size,
                    cornerRadius = CornerRadius(rad, rad)
                )
            }
            .clip(shape)
            .background(bgColor)
            .then(clickableMod)
            .drawBehind {
                val dotAlpha = if (tone == RetroCardTone.IvoryClean) 0.032f else 0.055f
                val edgeAlpha = if (tone == RetroCardTone.IvoryClean) 0.075f else 0.13f
                val px = 2.dp.toPx()
                val stroke = 1.5.dp.toPx()
                val rad = cornerRadius.toPx()

                // Subtle Bayer dot-matrix texture
                drawBayerDotPattern(
                    dotColor = dotColor,
                    baseAlpha = dotAlpha,
                    edgeAlpha = edgeAlpha,
                    dotPx = px,
                    stepPx = 8.dp.toPx()
                )

                // Top & bottom crisp pixel accent rule inside card
                drawRect(
                    color = highlightColor,
                    topLeft = Offset(px * 2f, stroke),
                    size = Size((size.width - px * 4f).coerceAtLeast(0f), px * 0.8f)
                )

                // 4 corner pixel rivets for tactile RPG panel feel
                val rivetInset = 6.dp.toPx()
                val rivetColor = borderColor.copy(alpha = 0.45f)
                drawRect(rivetColor, Offset(rivetInset, rivetInset), Size(px, px))
                drawRect(rivetColor, Offset(size.width - rivetInset - px, rivetInset), Size(px, px))
                drawRect(rivetColor, Offset(rivetInset, size.height - rivetInset - px), Size(px, px))
                drawRect(rivetColor, Offset(size.width - rivetInset - px, size.height - rivetInset - px), Size(px, px))

                // Crisp outer pixel border
                drawRoundRect(
                    color = borderColor,
                    topLeft = Offset(stroke / 2f, stroke / 2f),
                    size = Size(size.width - stroke, size.height - stroke),
                    cornerRadius = CornerRadius(rad, rad),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke)
                )
            }
    ) {
        Column(content = content)
    }
}

/**
 * Stardew-style 6-bit pixel primary button with dot-matrix top dither highlight,
 * crisp dark pixel border, hard pixel drop shadow, and stepped 2dp press-down physics.
 */
@Composable
fun RetroPixelButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tone: RetroButtonTone = RetroButtonTone.Cobalt,
    cornerRadius: Dp = 12.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    content: @Composable RowScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressOffsetY by animateDpAsState(
        targetValue = if (isPressed && enabled) 2.dp else 0.dp,
        animationSpec = tween(durationMillis = 70),
        label = "retro_btn_press"
    )

    val (bgColor, borderColor, highlightColor, contentColor) = when (tone) {
        RetroButtonTone.Cobalt -> QuadColor(IosBlue, PixelCobaltDark, PixelCobaltHighlight, Color.White)
        RetroButtonTone.Gold -> QuadColor(PixelGold, PixelWoodDark, Color(0xFFFFEC99), Color(0xFF3E2212))
        RetroButtonTone.LeafGreen -> QuadColor(PixelLeafGreen, PixelLeafDark, Color(0xFF81C784), Color.White)
        RetroButtonTone.Wood -> QuadColor(PixelWoodWarm, PixelWoodDark, PixelWoodHighlight, Color.White)
    }

    val effectiveBg = if (enabled) bgColor else bgColor.copy(alpha = 0.55f)
    val effectiveBorder = if (enabled) borderColor else borderColor.copy(alpha = 0.45f)
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .padding(end = 2.dp, bottom = 3.dp)
            .drawBehind {
                if (enabled) {
                    val rad = cornerRadius.toPx()
                    // Hard stepped pixel shadow beneath button
                    drawRoundRect(
                        color = effectiveBorder.copy(alpha = 0.88f),
                        topLeft = Offset(2.dp.toPx(), 3.dp.toPx()),
                        size = size,
                        cornerRadius = CornerRadius(rad, rad)
                    )
                }
            }
            .offset(y = pressOffsetY)
            .clip(shape)
            .background(effectiveBg)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = Color.White.copy(alpha = 0.28f)),
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
            .drawBehind {
                val px = 2.dp.toPx()
                val stroke = 2.dp.toPx()
                val rad = cornerRadius.toPx()

                // Retro checkered pixel dither highlight band along top edge
                var x = px * 2.5f
                var col = 0
                while (x < size.width - px * 3f) {
                    drawRect(
                        color = highlightColor.copy(alpha = 0.45f),
                        topLeft = Offset(x, stroke + px * 0.4f),
                        size = Size(px, px)
                    )
                    if (col % 2 == 0) {
                        drawRect(
                            color = highlightColor.copy(alpha = 0.25f),
                            topLeft = Offset(x + px, stroke + px * 1.6f),
                            size = Size(px, px)
                        )
                    }
                    x += px * 3f
                    col++
                }

                // Subtle bottom shade dots
                var bx = px * 3f
                while (bx < size.width - px * 3f) {
                    drawRect(
                        color = effectiveBorder.copy(alpha = 0.26f),
                        topLeft = Offset(bx, size.height - stroke - px * 1.6f),
                        size = Size(px, px)
                    )
                    bx += px * 4f
                }

                // Crisp outer pixel border
                drawRoundRect(
                    color = effectiveBorder,
                    topLeft = Offset(stroke / 2f, stroke / 2f),
                    size = Size(size.width - stroke, size.height - stroke),
                    cornerRadius = CornerRadius(rad, rad),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke)
                )
            }
            .padding(contentPadding),
        contentAlignment = Alignment.Center
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                content = content
            )
        }
    }
}

/**
 * Dotted 6-bit pixel divider replacing plain flat hairlines in retro cards.
 */
@Composable
fun RetroPixelDottedDivider(
    modifier: Modifier = Modifier,
    color: Color = PixelWoodWarm.copy(alpha = 0.35f)
) {
    androidx.compose.foundation.Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(2.dp)
    ) {
        val dot = 2.dp.toPx()
        val gap = 4.dp.toPx()
        var x = 0f
        while (x < size.width) {
            drawRect(
                color = color,
                topLeft = Offset(x, 0f),
                size = Size(dot, dot)
            )
            x += dot + gap
        }
    }
}

private data class QuadColor(
    val bg: Color,
    val border: Color,
    val highlight: Color,
    val content: Color
)
