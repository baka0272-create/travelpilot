package com.travelpilot.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.travelpilot.app.R
import kotlin.math.roundToInt

// Cozy Stardew-inspired 16-bit Pixel Palette Accents
val PixelWoodDark = Color(0xFF6B3E26)
val PixelWoodWarm = Color(0xFFA86B3E)
val PixelParchment = Color(0xFFFFF7E6)
val PixelGold = Color(0xFFFFC93C)
val PixelGoldShadow = Color(0xFFE09F1F)
val PixelLeafGreen = Color(0xFF4CAF50)
val PixelLeafDark = Color(0xFF2E7D32)
val PixelSkyLight = Color(0xFF72C6FF)

/**
 * Quantized 16-bit stepped animation frame (0..frameCount-1), avoiding blurry tweening
 * so sprites bob and animate on discrete RPG ticks like Stardew Valley.
 */
@Composable
fun rememberPixelFrame(frameCount: Int = 4, frameDurationMs: Int = 340): Int {
    val transition = rememberInfiniteTransition(label = "pixel_tick")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = frameCount.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = frameCount * frameDurationMs,
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "pixel_progress"
    )
    return progress.toInt().coerceIn(0, frameCount - 1)
}

/**
 * Framed Stardew-style 16-bit NPC character portrait with discrete 2-frame idle bobbing.
 */
@Composable
fun PixelPilotPortrait(
    isTalking: Boolean = false,
    size: Dp = 46.dp,
    modifier: Modifier = Modifier
) {
    val frame = rememberPixelFrame(frameCount = 4, frameDurationMs = if (isTalking) 190 else 420)
    val bobY = if (frame % 2 == 1) -2 else 0

    Box(
        modifier = modifier
            .size(size)
            .offset { IntOffset(0, bobY) }
            .clip(RoundedCornerShape(10.dp))
            .background(PixelParchment)
            .border(2.dp, PixelWoodWarm, RoundedCornerShape(10.dp))
            .padding(2.dp)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_ai_pilot_avatar),
            contentDescription = "16비트 픽셀 파일럿 아바타",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .matchParentSize()
                .clip(RoundedCornerShape(7.dp))
        )
    }
}

/**
 * 16-bit stepped sparkle + drifting pixel clouds overlay for hero banners.
 */
@Composable
fun PixelHeroAtmosphereOverlay(
    modifier: Modifier = Modifier
) {
    val frame = rememberPixelFrame(frameCount = 8, frameDurationMs = 320)

    Canvas(modifier = modifier) {
        val px = (size.width / 80f).coerceIn(3f, 7f)

        // Two cozy 16-bit pixel sparkles that twinkle on discrete frames
        val sparkle1Active = frame == 1 || frame == 2 || frame == 5
        val sparkle2Active = frame == 3 || frame == 4 || frame == 7

        if (sparkle1Active) {
            drawPixelSparkle(
                origin = Offset(size.width * 0.14f, size.height * 0.30f),
                px = px,
                color = Color.White.copy(alpha = 0.9f)
            )
        }
        if (sparkle2Active) {
            drawPixelSparkle(
                origin = Offset(size.width * 0.84f, size.height * 0.24f),
                px = px,
                color = PixelGold.copy(alpha = 0.95f)
            )
        }

        // Tiny 16-bit pixel bird / butterfly bobbing in upper sky
        val birdX = ((frame * 0.08f) + 0.48f) * size.width
        val birdY = size.height * 0.20f + (if (frame % 2 == 0) 0f else -px)
        val wingUp = frame % 2 == 0
        val birdColor = Color.White.copy(alpha = 0.85f)
        drawRect(birdColor, Offset(birdX, birdY), Size(px * 2f, px))
        drawRect(
            birdColor,
            Offset(birdX - px, if (wingUp) birdY - px else birdY + px),
            Size(px, px)
        )
        drawRect(
            birdColor,
            Offset(birdX + px * 2f, if (wingUp) birdY - px else birdY + px),
            Size(px, px)
        )
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawPixelSparkle(
    origin: Offset,
    px: Float,
    color: Color
) {
    drawRect(color, Offset(origin.x, origin.y - px), Size(px, px))
    drawRect(color, Offset(origin.x, origin.y + px), Size(px, px))
    drawRect(color, Offset(origin.x - px, origin.y), Size(px, px))
    drawRect(color, Offset(origin.x + px, origin.y), Size(px, px))
    drawRect(Color.White, origin, Size(px, px))
}

/**
 * 4-frame 16-bit flying pixel plane animation for loading / generating states.
 */
@Composable
fun PixelPlaneLoadingRow(
    label: String,
    modifier: Modifier = Modifier
) {
    val frame = rememberPixelFrame(frameCount = 4, frameDurationMs = 180)
    val planeStep = frame

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Canvas(modifier = Modifier.size(width = 56.dp, height = 22.dp)) {
            val px = size.height / 7f
            // Dotted pixel sky trail
            for (dot in 0..3) {
                val alpha = if (dot <= planeStep) 0.9f else 0.3f
                drawRect(
                    color = Color.White.copy(alpha = alpha),
                    topLeft = Offset(dot * px * 3.2f, px * 3f),
                    size = Size(px * 1.4f, px * 1.2f)
                )
            }
            // Pixel plane advancing in discrete stepped chunks
            val startX = px * (5f + planeStep * 2.2f)
            val bobY = if (planeStep % 2 == 0) 0f else -px * 0.8f
            val bodyColor = Color.White
            val accentColor = PixelGold
            // Fuselage
            drawRect(bodyColor, Offset(startX, px * 3f + bobY), Size(px * 5f, px * 1.4f))
            // Nose
            drawRect(accentColor, Offset(startX + px * 5f, px * 3f + bobY), Size(px, px * 1.4f))
            // Wing
            drawRect(bodyColor, Offset(startX + px * 1.5f, px * 1.6f + bobY), Size(px * 2f, px * 1.4f))
            // Tail
            drawRect(accentColor, Offset(startX, px * 1.8f + bobY), Size(px * 1.2f, px * 1.2f))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
    }
}

/**
 * Stardew-style 16-bit pixel sky backdrop (sun/rain/snow + drifting pixel clouds)
 * placed over the Live Weather card.
 */
@Composable
fun PixelWeatherSkyCanvas(
    wmoCode: Int,
    modifier: Modifier = Modifier
) {
    val frame = rememberPixelFrame(frameCount = 8, frameDurationMs = 300)
    val isRainy = wmoCode in 51..67 || wmoCode in 80..99
    val isSnow = wmoCode in 71..77 || wmoCode in 85..86
    val isCloudy = wmoCode in 2..48

    Canvas(modifier = modifier) {
        val px = (size.height / 24f).coerceIn(4f, 8f)

        // Pixel Sun (unless heavy storm)
        if (!isRainy) {
            val sunX = size.width - px * 9f
            val sunY = px * 2.5f
            val pulse = if (frame % 2 == 0) 0f else px * 0.5f
            drawRect(
                color = PixelGold.copy(alpha = 0.25f),
                topLeft = Offset(sunX - px - pulse, sunY - px - pulse),
                size = Size(px * 6f + pulse * 2f, px * 6f + pulse * 2f)
            )
            drawRect(
                color = PixelGold,
                topLeft = Offset(sunX, sunY),
                size = Size(px * 4f, px * 4f)
            )
            drawRect(
                color = Color(0xFFFFEC99),
                topLeft = Offset(sunX + px, sunY + px),
                size = Size(px * 2f, px * 2f)
            )
        }

        // Drifting 16-bit pixel clouds
        val cloud1X = size.width * 0.42f + (frame * px * 1.3f)
        val cloud2X = size.width * 0.72f - (frame * px * 0.9f)
        val cloudColor = Color.White.copy(alpha = if (isCloudy || isRainy) 0.42f else 0.28f)
        drawPixelCloud(Offset(cloud1X, px * 3f), px, cloudColor)
        drawPixelCloud(Offset(cloud2X, px * 7f), px * 0.85f, cloudColor)

        // Falling stepped pixel rain or snow
        if (isRainy || isSnow) {
            val dropColor = if (isSnow) Color.White.copy(alpha = 0.9f) else Color(0xFFBAE6FD)
            val cols = 8
            for (i in 0 until cols) {
                val x = size.width * (0.15f + i * 0.1f)
                val yStep = (frame + i * 2) % 6
                val y = px * (8f + yStep * 2.4f)
                drawRect(
                    color = dropColor,
                    topLeft = Offset(x, y),
                    size = if (isSnow) Size(px, px) else Size(px * 0.7f, px * 1.8f)
                )
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawPixelCloud(
    topLeft: Offset,
    px: Float,
    color: Color
) {
    drawRect(color, Offset(topLeft.x + px * 2f, topLeft.y), Size(px * 4f, px * 1.5f))
    drawRect(color, Offset(topLeft.x + px, topLeft.y + px), Size(px * 6f, px * 1.6f))
    drawRect(color, Offset(topLeft.x, topLeft.y + px * 2f), Size(px * 8f, px * 1.5f))
}

/**
 * 16-bit pixel airplane badge with discrete 2-frame bobbing for Flight Radar rows.
 */
@Composable
fun PixelFlightSprite(
    isFlying: Boolean,
    modifier: Modifier = Modifier
) {
    val frame = rememberPixelFrame(frameCount = 4, frameDurationMs = 260)
    val bobY = if (isFlying && frame % 2 == 1) -1.5f else 0f

    Canvas(modifier = modifier.size(28.dp)) {
        val px = size.width / 8f
        val body = Color(0xFF0A84FF)
        val wing = Color(0xFF72C6FF)
        val tail = Color(0xFFFF6B57)
        val yOff = bobY * (px * 0.45f)

        // Main fuselage
        drawRect(body, Offset(px * 1f, px * 3.5f + yOff), Size(px * 5.5f, px * 1.4f))
        // Cockpit nose
        drawRect(Color(0xFFEAF4FF), Offset(px * 5.5f, px * 3.5f + yOff), Size(px * 1f, px * 0.9f))
        // Wings
        drawRect(wing, Offset(px * 2.8f, px * 1.7f + yOff), Size(px * 1.8f, px * 1.8f))
        drawRect(wing, Offset(px * 2.8f, px * 4.9f + yOff), Size(px * 1.5f, px * 1.4f))
        // Red pixel tail fin
        drawRect(tail, Offset(px * 1f, px * 2.2f + yOff), Size(px * 1.1f, px * 1.3f))
    }
}

/**
 * 16-bit pixel-art gold coin icon for Stardew-style budget charm.
 */
@Composable
fun PixelCoinBadge(
    animateSpin: Boolean = true,
    modifier: Modifier = Modifier
) {
    val frame = rememberPixelFrame(frameCount = 4, frameDurationMs = 340)
    val widthFactor = if (!animateSpin) 1f else when (frame) {
        1, 3 -> 0.72f
        2 -> 0.48f
        else -> 1f
    }

    Canvas(modifier = modifier.size(20.dp)) {
        val px = size.width / 8f
        val coinW = (px * 6f) * widthFactor
        val left = (size.width - coinW) / 2f
        drawRect(PixelGoldShadow, Offset(left, px), Size(coinW, px * 6f))
        drawRect(PixelGold, Offset(left + px * 0.5f, px * 1.5f), Size((coinW - px).coerceAtLeast(px), px * 5f))
        drawRect(Color(0xFFFFF3B0), Offset(left + px, px * 2.2f), Size(px, px * 2.2f))
    }
}

/**
 * 16-bit pixel heart / star toggle sprite for Itinerary stop completion.
 */
@Composable
fun PixelStarCheckIcon(
    completed: Boolean,
    modifier: Modifier = Modifier
) {
    val scalePct by animateIntAsState(
        targetValue = if (completed) 100 else 86,
        animationSpec = tween(durationMillis = 150),
        label = "pixel_check"
    )

    Canvas(modifier = modifier.size(22.dp)) {
        val px = (size.width / 7f) * (scalePct / 100f)
        val ox = (size.width - px * 7f) / 2f
        val oy = (size.height - px * 7f) / 2f
        val fill = if (completed) PixelLeafGreen else Color(0xFFCBD5E1)
        val border = if (completed) PixelLeafDark else Color(0xFF94A3B8)

        // Pixel badge frame
        drawRect(border, Offset(ox + px, oy), Size(px * 5f, px * 7f))
        drawRect(border, Offset(ox, oy + px), Size(px * 7f, px * 5f))
        drawRect(fill, Offset(ox + px, oy + px), Size(px * 5f, px * 5f))

        if (completed) {
            val check = Color.White
            drawRect(check, Offset(ox + px * 1.6f, oy + px * 3.4f), Size(px, px))
            drawRect(check, Offset(ox + px * 2.6f, oy + px * 4.4f), Size(px, px))
            drawRect(check, Offset(ox + px * 3.6f, oy + px * 3.2f), Size(px, px))
            drawRect(check, Offset(ox + px * 4.5f, oy + px * 2.2f), Size(px, px))
        }
    }
}

/**
 * 16-bit Stardew-style pixel heart icon with snappy stepped bounce when liked.
 */
@Composable
fun PixelHeartIcon(
    liked: Boolean,
    modifier: Modifier = Modifier
) {
    val scalePct by animateIntAsState(
        targetValue = if (liked) 108 else 92,
        animationSpec = tween(durationMillis = 140),
        label = "pixel_heart"
    )

    Canvas(modifier = modifier.size(20.dp)) {
        val px = (size.width / 7f) * (scalePct / 100f)
        val ox = (size.width - px * 7f) / 2f
        val oy = (size.height - px * 6f) / 2f
        val fill = if (liked) Color(0xFFFF4D6D) else Color(0xFFCBD5E1)
        val highlight = if (liked) Color(0xFFFFB3C1) else Color(0xFFE2E8F0)

        // Row 0
        drawRect(fill, Offset(ox + px * 1f, oy), Size(px * 2f, px))
        drawRect(fill, Offset(ox + px * 4f, oy), Size(px * 2f, px))
        // Row 1
        drawRect(fill, Offset(ox, oy + px), Size(px * 7f, px))
        drawRect(highlight, Offset(ox + px, oy + px), Size(px, px))
        // Row 2
        drawRect(fill, Offset(ox, oy + px * 2f), Size(px * 7f, px))
        // Row 3
        drawRect(fill, Offset(ox + px, oy + px * 3f), Size(px * 5f, px))
        // Row 4
        drawRect(fill, Offset(ox + px * 2f, oy + px * 4f), Size(px * 3f, px))
        // Row 5
        drawRect(fill, Offset(ox + px * 3f, oy + px * 5f), Size(px, px))
    }
}

/**
 * 16-bit RPG villager avatar badge for Community posts.
 */
@Composable
fun PixelTravelerBadge(
    seedText: String,
    isMine: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = listOf(
        Color(0xFF389BFF),
        Color(0xFFFF7A59),
        Color(0xFF28C76F),
        Color(0xFF9C6ADE),
        Color(0xFFFFA726)
    )
    val shirtColor = if (isMine) Color(0xFF0A84FF) else palette[(seedText.hashCode().let { if (it < 0) -it else it }) % palette.size]

    Canvas(modifier = modifier.size(34.dp)) {
        val px = size.width / 8f
        // Parchment square frame
        drawRect(PixelWoodWarm, Offset.Zero, Size(size.width, size.height))
        drawRect(PixelParchment, Offset(px * 0.6f, px * 0.6f), Size(size.width - px * 1.2f, size.height - px * 1.2f))
        // Hair
        drawRect(PixelWoodDark, Offset(px * 2f, px * 1.4f), Size(px * 4f, px * 1.4f))
        // Face
        drawRect(Color(0xFFFFD5B8), Offset(px * 2.2f, px * 2.6f), Size(px * 3.6f, px * 2.4f))
        // Eyes
        drawRect(PixelWoodDark, Offset(px * 2.9f, px * 3.5f), Size(px * 0.7f, px * 0.8f))
        drawRect(PixelWoodDark, Offset(px * 4.4f, px * 3.5f), Size(px * 0.7f, px * 0.8f))
        // Shirt / Scarf
        drawRect(shirtColor, Offset(px * 1.6f, px * 5.0f), Size(px * 4.8f, px * 2.2f))
    }
}

/**
 * 16-bit Stardew-style animated drink theme sprite (Beer, Wine, Nihonshu, Shochu).
 */
@Composable
fun PixelDrinkThemeSprite(
    theme: String,
    modifier: Modifier = Modifier
) {
    val frame = rememberPixelFrame(frameCount = 4, frameDurationMs = 300)
    val bob = if (frame % 2 == 1) 1f else 0f

    Canvas(modifier = modifier.size(46.dp)) {
        val px = size.width / 12f
        // Cozy parchment tile background
        drawRect(PixelWoodWarm, Offset.Zero, Size(size.width, size.height))
        drawRect(PixelParchment, Offset(px * 0.7f, px * 0.7f), Size(size.width - px * 1.4f, size.height - px * 1.4f))

        when (theme) {
            "맥주" -> {
                // Wooden handle
                drawRect(PixelGoldShadow, Offset(px * 8.2f, px * 5f), Size(px * 1.8f, px * 3.5f))
                drawRect(PixelParchment, Offset(px * 8.2f, px * 5.8f), Size(px * 1.0f, px * 1.9f))
                // Golden beer mug body
                drawRect(PixelGold, Offset(px * 3f, px * 4.5f), Size(px * 5.2f, px * 5.5f))
                drawRect(PixelGoldShadow, Offset(px * 6.8f, px * 4.5f), Size(px * 1.4f, px * 5.5f))
                // Frothy pixel foam (bobbing)
                drawRect(Color.White, Offset(px * 2.6f, px * (3.2f - bob * 0.4f)), Size(px * 6f, px * 1.8f))
                drawRect(Color.White, Offset(px * 3.4f, px * (2.2f - bob * 0.6f)), Size(px * 2.6f, px * 1.2f))
                drawRect(Color(0xFFFFF3B0), Offset(px * 4f, px * 6f), Size(px, px))
            }
            "와인" -> {
                // Glass stem & base
                drawRect(Color(0xFF94A3B8), Offset(px * 5.4f, px * 6.8f), Size(px * 1.2f, px * 2.6f))
                drawRect(Color(0xFF94A3B8), Offset(px * 3.6f, px * 9.2f), Size(px * 4.8f, px * 1.0f))
                // Cup rim & bowl
                drawRect(Color(0xFFE2E8F0), Offset(px * 3.2f, px * 2.4f), Size(px * 5.6f, px * 4.5f))
                // Ruby wine fill
                drawRect(Color(0xFFB91C1C), Offset(px * 3.7f, px * 4.0f), Size(px * 4.6f, px * 2.6f))
                drawRect(Color(0xFFEF4444), Offset(px * 4.2f, px * 4.3f), Size(px * 1.4f, px * 1.2f))
                // Twinkling pixel glint
                if (frame % 2 == 0) {
                    drawRect(Color.White, Offset(px * 4.2f, px * 3.0f), Size(px, px))
                }
            }
            "니혼슈" -> {
                // Ceramic tokkuri carafe
                drawRect(Color(0xFFCBD5E1), Offset(px * 3.2f, px * 4.6f), Size(px * 4.2f, px * 5.2f))
                drawRect(Color.White, Offset(px * 3.8f, px * 5.0f), Size(px * 2.4f, px * 4.4f))
                drawRect(Color(0xFF389BFF), Offset(px * 3.2f, px * 6.5f), Size(px * 4.2f, px * 1.0f))
                drawRect(Color(0xFF94A3B8), Offset(px * 4.2f, px * 3.2f), Size(px * 2.2f, px * 1.6f))
                // Tiny ochoko cup beside carafe
                drawRect(Color.White, Offset(px * 8.0f, px * 7.6f), Size(px * 2.2f, px * 2.2f))
                drawRect(Color(0xFF389BFF), Offset(px * 8.0f, px * 8.3f), Size(px * 2.2f, px * 0.7f))
                // Rising pixel steam
                drawRect(
                    Color(0xFF72C6FF).copy(alpha = 0.85f),
                    Offset(px * 4.8f, px * (1.8f - bob * 0.6f)),
                    Size(px * 0.9f, px * 1.0f)
                )
            }
            else -> {
                // Earthenware Shochu bottle & rock glass with ice
                drawRect(PixelWoodDark, Offset(px * 2.6f, px * 4.2f), Size(px * 4.2f, px * 5.6f))
                drawRect(PixelWoodWarm, Offset(px * 3.2f, px * 4.8f), Size(px * 2.6f, px * 4.4f))
                drawRect(PixelGold, Offset(px * 3.6f, px * 3.0f), Size(px * 2.2f, px * 1.4f))
                // On-the-rocks glass + pixel ice cube
                drawRect(Color(0xFFBAE6FD), Offset(px * 7.4f, px * 6.4f), Size(px * 3.0f, px * 3.4f))
                drawRect(Color.White, Offset(px * (8.1f), px * (7.0f + bob * 0.4f)), Size(px * 1.4f, px * 1.4f))
            }
        }
    }
}

/**
 * 16-bit pixel banner selector matching our Stardew Valley generated drawables.
 */
fun pixelBannerForKey(key: String): Int = when (key.lowercase()) {
    "paris" -> R.drawable.img_dest_paris
    "island", "jeju", "bangkok" -> R.drawable.img_dest_island
    else -> R.drawable.img_dest_tokyo
}
