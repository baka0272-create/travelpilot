package com.travelpilot.app.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

enum class WalkRenderMode(val id: String, val badgeLabel: String, val toggleLabel: String) {
    BIT6_3D(id = "bit6_3d", badgeLabel = "6-BIT 3D", toggleLabel = "6비트 3D"),
    HD2D_3D(id = "hd2d_3d", badgeLabel = "16-BIT 3D", toggleLabel = "HD-2D 3D"),
    CLASSIC_2D(id = "classic_2d", badgeLabel = "2D PIXEL", toggleLabel = "2D 클래식");

    fun next(): WalkRenderMode = when (this) {
        BIT6_3D -> HD2D_3D
        HD2D_3D -> CLASSIC_2D
        CLASSIC_2D -> BIT6_3D
    }
}

data class Pixel3dCamera(
    val yawDeg: Float = -18f,
    val pitchDeg: Float = 38f,
    val zoom: Float = 1.0f
)

data class Vec3(
    val x: Float,
    val y: Float,
    val z: Float
)

data class ProjectedPoint(
    val x: Float,
    val y: Float,
    val depth: Float,
    val scale: Float
)

/**
 * Authentic 6-bit (2^6 = 64 colors) curated Japanese retro hardware color palette.
 * Snaps 3D shaded polygon colors into 64 distinct warm retro tones for crisp 6-bit + 3D styling.
 */
object Retro6BitPalette {

    val COLORS: List<Color> = listOf(
        // 0..7: Deep outlines, night skies & slate roofs
        Color(0xFF18141E), Color(0xFF282028), Color(0xFF382012), Color(0xFF233048),
        Color(0xFF323E58), Color(0xFF47515C), Color(0xFF5F6D7B), Color(0xFF7E8E9D),
        // 8..15: Cedar, walnut & hinoki woods
        Color(0xFF4B2814), Color(0xFF663A1F), Color(0xFF8C532C), Color(0xFFB57644),
        Color(0xFFD9A465), Color(0xFFEBC68B), Color(0xFFF5DFB4), Color(0xFFFFF4D6),
        // 16..23: Tatami, bamboo, moss & pine greens
        Color(0xFF2B4628), Color(0xFF3E6434), Color(0xFF527D3B), Color(0xFF6E9A48),
        Color(0xFF8EB058), Color(0xFFACC66F), Color(0xFFCBDC8D), Color(0xFFE4EDBA),
        // 24..31: Hot spring teal, sky & airport glass blues
        Color(0xFF244956), Color(0xFF366770), Color(0xFF4B8484), Color(0xFF68A6A0),
        Color(0xFF8CC5BE), Color(0xFF5A8EC4), Color(0xFF91C4EC), Color(0xFFD6EEF8),
        // 32..39: Lantern crimson, vermilion torii & warm amber glows
        Color(0xFF6E241E), Color(0xFF9C3628), Color(0xFFD44E3A), Color(0xFFEC7646),
        Color(0xFFF4A246), Color(0xFFFFC85C), Color(0xFFFFE58F), Color(0xFFFFF8CC),
        // 40..47: Stone, cobble, marble & concrete
        Color(0xFF4E4842), Color(0xFF696158), Color(0xFF857B6E), Color(0xFFA49888),
        Color(0xFFC4B8A5), Color(0xFFDAD3C6), Color(0xFFECEFF4), Color(0xFFFFFFFF),
        // 48..55: Sakura, kimono rose, indigo & twilight violet
        Color(0xFF5C2D46), Color(0xFF8F3E5E), Color(0xFFC26C82), Color(0xFFF0A8B8),
        Color(0xFFFCE0E6), Color(0xFF2B3E6B), Color(0xFF425E96), Color(0xFF6E89BF),
        // 56..63: Terracotta, gold accents, skin & shadow tints
        Color(0xFF7A3A2B), Color(0xFFA6553E), Color(0xFFCF7B5E), Color(0xFFE8B498),
        Color(0xFFFFDFC4), Color(0xFFB8862B), Color(0xFF3C544B), Color(0xFF1F2B28)
    )

    private val cache = HashMap<Int, Color>(256)

    fun quantize(color: Color): Color {
        if (color.alpha <= 0.01f) return color
        val r8 = (color.red * 255f).toInt().coerceIn(0, 255)
        val g8 = (color.green * 255f).toInt().coerceIn(0, 255)
        val b8 = (color.blue * 255f).toInt().coerceIn(0, 255)
        // Quantize lookup key slightly to keep cache small and fast
        val key = ((r8 shr 2) shl 12) or ((g8 shr 2) shl 6) or (b8 shr 2)
        val nearest = cache.getOrPut(key) {
            var best = COLORS[0]
            var bestDist = Int.MAX_VALUE
            for (c in COLORS) {
                val cr = (c.red * 255f).toInt()
                val cg = (c.green * 255f).toInt()
                val cb = (c.blue * 255f).toInt()
                val dr = r8 - cr
                val dg = g8 - cg
                val db = b8 - cb
                // Weighted perceptual RGB distance
                val dist = dr * dr * 3 + dg * dg * 4 + db * db * 2
                if (dist < bestDist) {
                    bestDist = dist
                    best = c
                }
            }
            best
        }
        return if (color.alpha < 0.99f) nearest.copy(alpha = color.alpha) else nearest
    }
}

/**
 * Perspective 3D Diorama Camera Projector with exact inverse ray-plane ground picking.
 * World Space:
 *  - X in [-1.05, +1.05] (left -> right)
 *  - Y >= 0 (upwards height)
 *  - Z in [-0.78, +0.78] (back -> front)
 */
class Pixel3dProjector(
    val width: Float,
    val height: Float,
    val camera: Pixel3dCamera
) {
    private val yawRad = camera.yawDeg * (PI.toFloat() / 180f)
    private val pitchRad = camera.pitchDeg * (PI.toFloat() / 180f)
    private val cosY = cos(yawRad)
    private val sinY = sin(yawRad)
    private val cosP = cos(pitchRad)
    private val sinP = sin(pitchRad)

    private val cameraDistance = 3.55f
    private val focal = min(width, height * 1.48f) * 1.24f * camera.zoom
    private val centerX = width * 0.5f
    private val centerY = height * 0.55f

    fun worldFromNorm(normX: Float, normY: Float, y: Float = 0f): Vec3 {
        val wx = (normX - 0.5f) * 2.0f
        val wz = (normY - 0.52f) * 1.45f
        return Vec3(wx, y, wz)
    }

    fun normFromWorld(wx: Float, wz: Float): Pair<Float, Float> {
        val nx = (wx / 2.0f) + 0.5f
        val ny = (wz / 1.45f) + 0.52f
        return nx.coerceIn(0f, 1f) to ny.coerceIn(0f, 1f)
    }

    fun project(v: Vec3): ProjectedPoint {
        // Rotate around Y axis (yaw)
        val rx = v.x * cosY + v.z * sinY
        val rz = -v.x * sinY + v.z * cosY

        // Rotate around X axis (pitch)
        val camY = v.y * cosP - rz * sinP
        val camZ = v.y * sinP + rz * cosP

        val dist = (cameraDistance - camZ).coerceAtLeast(0.45f)
        val scale = focal / dist
        val sx = centerX + rx * scale
        val sy = centerY - camY * scale
        return ProjectedPoint(x = sx, y = sy, depth = dist, scale = scale)
    }

    /**
     * Exact ray-plane intersection with the y = 0 ground plane so tapping anywhere
     * on the rotated 3D diorama walks the traveler to that exact 3D coordinate.
     */
    fun unprojectGround(screenX: Float, screenY: Float): Pair<Float, Float>? {
        if (width <= 0f || height <= 0f) return null
        val nx = (screenX - centerX) / focal
        val ny = (centerY - screenY) / focal

        // Camera space: rx = nx * (D - camZ), camY = ny * (D - camZ)
        // Ground plane y = 0 => camY = -rz * sinP, camZ = rz * cosP
        // Solve: -rz * sinP = ny * (D - rz * cosP) => rz * (ny * cosP - sinP) = ny * D
        val denom = (ny * cosP - sinP)
        if (abs(denom) < 0.0001f) return null
        val rz = (ny * cameraDistance) / denom
        val camZ = rz * cosP
        val dist = cameraDistance - camZ
        if (dist <= 0.25f) return null
        val rx = nx * dist

        // Inverse yaw rotation
        val wx = rx * cosY - rz * sinY
        val wz = rx * sinY + rz * cosY
        return normFromWorld(wx, wz)
    }
}

private sealed class Drawable3d(val sortDepth: Float, val layerBias: Int) {
    class PolygonFace(
        val points: List<ProjectedPoint>,
        val fillColor: Color,
        val outlineColor: Color?,
        val ditherShadow: Boolean,
        depth: Float,
        bias: Int
    ) : Drawable3d(depth, bias)

    class ShadowDisk(
        val center: ProjectedPoint,
        val rxPx: Float,
        val ryPx: Float,
        val alpha: Float,
        depth: Float
    ) : Drawable3d(depth, 1)

    class GlowHalo(
        val center: ProjectedPoint,
        val radiusPx: Float,
        val color: Color,
        val alpha: Float,
        depth: Float
    ) : Drawable3d(depth, 3)

    class SpriteBillboard(
        val anchor: ProjectedPoint,
        val draw: DrawScope.(ProjectedPoint) -> Unit,
        depth: Float,
        bias: Int = 2
    ) : Drawable3d(depth, bias)
}

/**
 * Painter's Algorithm 3D Renderer that collects shaded 3D boxes, floor quads, ambient shadows,
 * volumetric glow halos, and billboard pixel sprites, then draws them back-to-front.
 */
class Pixel3dDrawList(
    val projector: Pixel3dProjector,
    val is6BitMode: Boolean
) {
    private val items = ArrayList<Drawable3d>(192)
    private val outlineInk = Color(0xFF28180E)

    private fun tone(color: Color): Color = if (is6BitMode) Retro6BitPalette.quantize(color) else color

    private fun shade(color: Color, factor: Float): Color {
        val r = (color.red * factor).coerceIn(0f, 1f)
        val g = (color.green * factor).coerceIn(0f, 1f)
        val b = (color.blue * factor).coerceIn(0f, 1f)
        return tone(Color(r, g, b, color.alpha))
    }

    fun addFloorQuad(
        cx: Float,
        cz: Float,
        sx: Float,
        sz: Float,
        color: Color,
        y: Float = 0f,
        borderColor: Color? = null,
        bias: Int = 0
    ) {
        val hx = sx * 0.5f
        val hz = sz * 0.5f
        val p0 = projector.project(Vec3(cx - hx, y, cz - hz))
        val p1 = projector.project(Vec3(cx + hx, y, cz - hz))
        val p2 = projector.project(Vec3(cx + hx, y, cz + hz))
        val p3 = projector.project(Vec3(cx - hx, y, cz + hz))
        val avgDepth = (p0.depth + p1.depth + p2.depth + p3.depth) * 0.25f + 0.45f
        items.add(
            Drawable3d.PolygonFace(
                points = listOf(p0, p1, p2, p3),
                fillColor = tone(color),
                outlineColor = borderColor?.let(::tone),
                ditherShadow = false,
                depth = avgDepth,
                bias = bias
            )
        )
    }

    fun addGroundShadow(cx: Float, cz: Float, rx: Float, rz: Float, alpha: Float = 0.28f, y: Float = 0.002f) {
        val p = projector.project(Vec3(cx, y, cz))
        val rxPx = rx * p.scale
        val ryPx = rz * p.scale * 0.58f
        items.add(Drawable3d.ShadowDisk(p, rxPx, ryPx, alpha, p.depth + 0.12f))
    }

    fun addGlow(cx: Float, cy: Float, cz: Float, radiusWorld: Float, color: Color, alpha: Float = 0.32f) {
        val p = projector.project(Vec3(cx, cy, cz))
        items.add(Drawable3d.GlowHalo(p, radiusWorld * p.scale, tone(color), alpha, p.depth - 0.08f))
    }

    fun addBillboard(
        cx: Float,
        baseY: Float,
        cz: Float,
        bias: Int = 2,
        draw: DrawScope.(ProjectedPoint) -> Unit
    ) {
        val p = projector.project(Vec3(cx, baseY, cz))
        items.add(Drawable3d.SpriteBillboard(p, draw, p.depth, bias))
    }

    /**
     * Adds an extruded 3D cuboid with automatic backface culling, directional lighting,
     * optional 6-bit color quantization, and crisp pixel-art outlines.
     */
    fun addBox(
        cx: Float,
        baseY: Float,
        cz: Float,
        sx: Float,
        sy: Float,
        sz: Float,
        baseColor: Color,
        topColor: Color? = null,
        frontColor: Color? = null,
        sideColor: Color? = null,
        outline: Boolean = true,
        castShadow: Boolean = false
    ) {
        val hx = sx * 0.5f
        val hz = sz * 0.5f
        val y0 = baseY
        val y1 = baseY + sy

        if (castShadow && baseY <= 0.05f) {
            addGroundShadow(cx + sx * 0.08f, cz + sz * 0.08f, hx * 1.15f, hz * 1.15f, alpha = 0.24f)
        }

        // 8 vertices of the 3D box
        val b00 = projector.project(Vec3(cx - hx, y0, cz - hz)) // back-left-bottom
        val b10 = projector.project(Vec3(cx + hx, y0, cz - hz)) // back-right-bottom
        val b11 = projector.project(Vec3(cx + hx, y0, cz + hz)) // front-right-bottom
        val b01 = projector.project(Vec3(cx - hx, y0, cz + hz)) // front-left-bottom

        val t00 = projector.project(Vec3(cx - hx, y1, cz - hz)) // back-left-top
        val t10 = projector.project(Vec3(cx + hx, y1, cz - hz)) // back-right-top
        val t11 = projector.project(Vec3(cx + hx, y1, cz + hz)) // front-right-top
        val t01 = projector.project(Vec3(cx - hx, y1, cz + hz)) // front-left-top

        val cTop = topColor?.let(::tone) ?: shade(baseColor, 1.16f)
        val cFront = frontColor?.let(::tone) ?: shade(baseColor, 0.96f)
        val cBack = sideColor?.let(::tone) ?: shade(baseColor, 0.78f)
        val cLeft = sideColor?.let(::tone) ?: shade(baseColor, 0.86f)
        val cRight = sideColor?.let(::tone) ?: shade(baseColor, 0.70f)
        val strokeCol = if (outline) tone(outlineInk) else null

        val boxCenterDepth = projector.project(Vec3(cx, baseY + sy * 0.5f, cz)).depth

        // Helper: add face only if facing camera (screen-space signed area test)
        fun emitFace(
            verts: List<ProjectedPoint>,
            fill: Color,
            dither: Boolean,
            faceBias: Int
        ) {
            val a = verts[0]
            val b = verts[1]
            val c = verts[2]
            val cross = (b.x - a.x) * (c.y - a.y) - (b.y - a.y) * (c.x - a.x)
            if (cross >= -0.5f) return
            val faceDepth = verts.fold(0f) { acc, pt -> acc + pt.depth } / verts.size
            // Blend box center depth with face depth to eliminate intra-box z-fighting
            val sortD = boxCenterDepth * 0.65f + faceDepth * 0.35f
            items.add(
                Drawable3d.PolygonFace(
                    points = verts,
                    fillColor = fill,
                    outlineColor = strokeCol,
                    ditherShadow = dither && is6BitMode,
                    depth = sortD,
                    bias = faceBias
                )
            )
        }

        // Winding chosen so outward-facing normals produce cross < 0 in Y-down screen coordinates
        // Top (+Y)
        emitFace(listOf(t00, t01, t11, t10), cTop, dither = false, faceBias = 2)
        // Front (+Z)
        emitFace(listOf(t01, b01, b11, t11), cFront, dither = false, faceBias = 2)
        // Back (-Z)
        emitFace(listOf(t10, b10, b00, t00), cBack, dither = true, faceBias = 2)
        // Left (-X)
        emitFace(listOf(t00, b00, b01, t01), cLeft, dither = false, faceBias = 2)
        // Right (+X)
        emitFace(listOf(t11, b11, b10, t10), cRight, dither = true, faceBias = 2)
    }

    fun render(scope: DrawScope) {
        // Sort back-to-front (largest depth first, then lower layerBias first)
        items.sortWith(compareByDescending<Drawable3d> { it.sortDepth }.thenBy { it.layerBias })
        val path = Path()
        for (item in items) {
            when (item) {
                is Drawable3d.ShadowDisk -> {
                    val c = tone(ShadowTint).copy(alpha = item.alpha)
                    scope.drawOval(
                        color = c,
                        topLeft = Offset(item.center.x - item.rxPx, item.center.y - item.ryPx),
                        size = Size(item.rxPx * 2f, item.ryPx * 2f)
                    )
                }
                is Drawable3d.PolygonFace -> {
                    path.reset()
                    val first = item.points[0]
                    path.moveTo(first.x, first.y)
                    for (i in 1 until item.points.size) {
                        path.lineTo(item.points[i].x, item.points[i].y)
                    }
                    path.close()
                    scope.drawPath(path = path, color = item.fillColor)
                    if (item.ditherShadow) {
                        // Subtle 6-bit Bayer stipple accent on shadowed faces
                        var minX = Float.MAX_VALUE
                        var maxX = -Float.MAX_VALUE
                        var minY = Float.MAX_VALUE
                        var maxY = -Float.MAX_VALUE
                        for (pt in item.points) {
                            minX = min(minX, pt.x)
                            maxX = max(maxX, pt.x)
                            minY = min(minY, pt.y)
                            maxY = max(maxY, pt.y)
                        }
                        val cx = (minX + maxX) * 0.5f
                        val cy = (minY + maxY) * 0.5f
                        val span = min(maxX - minX, maxY - minY)
                        if (span > 12f) {
                            scope.drawRect(
                                color = outlineInk.copy(alpha = 0.14f),
                                topLeft = Offset(cx - 2f, cy - 2f),
                                size = Size(2.5f, 2.5f)
                            )
                            scope.drawRect(
                                color = outlineInk.copy(alpha = 0.14f),
                                topLeft = Offset(cx + 3f, cy + 2f),
                                size = Size(2.5f, 2.5f)
                            )
                        }
                    }
                    if (item.outlineColor != null) {
                        scope.drawPath(
                            path = path,
                            color = item.outlineColor,
                            style = Stroke(width = if (is6BitMode) 1.8f else 1.25f)
                        )
                    }
                }
                is Drawable3d.GlowHalo -> {
                    val r = item.radiusPx
                    if (is6BitMode) {
                        // Stepped retro pixel concentric glow blocks
                        val s1 = r * 1.3f
                        val s2 = r * 0.75f
                        scope.drawRect(
                            color = item.color.copy(alpha = item.alpha * 0.45f),
                            topLeft = Offset(item.center.x - s1, item.center.y - s1 * 0.8f),
                            size = Size(s1 * 2f, s1 * 1.6f)
                        )
                        scope.drawRect(
                            color = item.color.copy(alpha = item.alpha * 0.75f),
                            topLeft = Offset(item.center.x - s2, item.center.y - s2 * 0.8f),
                            size = Size(s2 * 2f, s2 * 1.6f)
                        )
                    } else {
                        scope.drawCircle(
                            color = item.color.copy(alpha = item.alpha * 0.42f),
                            radius = r * 1.35f,
                            center = Offset(item.center.x, item.center.y)
                        )
                        scope.drawCircle(
                            color = item.color.copy(alpha = item.alpha * 0.72f),
                            radius = r * 0.75f,
                            center = Offset(item.center.x, item.center.y)
                        )
                    }
                }
                is Drawable3d.SpriteBillboard -> {
                    item.draw(scope, item.anchor)
                }
            }
        }
    }
}
