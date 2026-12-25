package dev.wick.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

enum class WickGlyph {
    HOME,
    ROUTINES,
    WIDGETS,
    DEVICES,
    SETTINGS,
    POWER,
    BACK,
    CHEVRON,
    PLUS,
    MINUS,
    SUN,
    EVENING,
    MOON,
    LAMP,
    DOWNLIGHT,
    MOVIE,
    WIFI,
    WIFI_OFF,
    KEY,
    SPARK,
    BELL,
    REFRESH,
    ROOM_BED,
    ROOM_SOFA,
    ROOM_DESK,
    ROOM_PENDANT,
    ROOM_DOORWAY,
}

/**
 * Custom sculptural duo-tone lighting icons drawn directly in Compose Canvas
 * so every hardware fixture and mood carries distinct visual character.
 */
@Composable
fun WickIcon(
    glyph: WickGlyph,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = (w * 0.088f).coerceAtLeast(1.6f)
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val fillSoft = tint.copy(alpha = 0.28f)

        when (glyph) {
            WickGlyph.SUN -> {
                val c = Offset(w * 0.5f, h * 0.5f)
                drawCircle(tint, radius = w * 0.21f, center = c)
                for (i in 0 until 8) {
                    val a = Math.toRadians(i * 45.0)
                    val p1 = Offset(c.x + (w * 0.31f * cos(a)).toFloat(), c.y + (h * 0.31f * sin(a)).toFloat())
                    val p2 = Offset(c.x + (w * 0.42f * cos(a)).toFloat(), c.y + (h * 0.42f * sin(a)).toFloat())
                    drawLine(tint, p1, p2, strokeWidth = sw, cap = StrokeCap.Round)
                }
            }
            WickGlyph.EVENING -> {
                val horizonY = h * 0.69f
                drawArc(
                    color = tint,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = Offset(w * 0.27f, h * 0.46f),
                    size = Size(w * 0.46f, h * 0.46f),
                )
                drawLine(tint, Offset(w * 0.14f, horizonY), Offset(w * 0.86f, horizonY), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.28f, h * 0.84f), Offset(w * 0.72f, h * 0.84f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.5f, h * 0.19f), Offset(w * 0.5f, h * 0.32f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.25f, h * 0.31f), Offset(w * 0.33f, h * 0.39f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.75f, h * 0.31f), Offset(w * 0.67f, h * 0.39f), sw, StrokeCap.Round)
            }
            WickGlyph.MOON -> {
                val p = Path().apply {
                    addArc(Rect(w * 0.16f, h * 0.18f, w * 0.80f, h * 0.82f), 55f, 240f)
                    quadraticTo(w * 0.46f, h * 0.50f, w * 0.64f, h * 0.76f)
                    close()
                }
                drawPath(p, fillSoft)
                drawPath(p, tint, style = stroke)
                // 4-point star sparkle
                val sx = w * 0.76f
                val sy = h * 0.27f
                val sr = w * 0.11f
                val star = Path().apply {
                    moveTo(sx, sy - sr)
                    lineTo(sx + sr * 0.32f, sy - sr * 0.32f)
                    lineTo(sx + sr, sy)
                    lineTo(sx + sr * 0.32f, sy + sr * 0.32f)
                    lineTo(sx, sy + sr)
                    lineTo(sx - sr * 0.32f, sy + sr * 0.32f)
                    lineTo(sx - sr, sy)
                    lineTo(sx - sr * 0.32f, sy - sr * 0.32f)
                    close()
                }
                drawPath(star, tint)
            }
            WickGlyph.LAMP -> {
                val dome = Path().apply {
                    moveTo(w * 0.18f, h * 0.54f)
                    cubicTo(w * 0.18f, h * 0.24f, w * 0.34f, h * 0.16f, w * 0.50f, h * 0.16f)
                    cubicTo(w * 0.66f, h * 0.16f, w * 0.82f, h * 0.24f, w * 0.82f, h * 0.54f)
                    close()
                }
                drawPath(dome, fillSoft)
                drawPath(dome, tint, style = stroke)
                drawLine(tint, Offset(w * 0.5f, h * 0.54f), Offset(w * 0.5f, h * 0.85f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.35f, h * 0.85f), Offset(w * 0.65f, h * 0.85f), sw, StrokeCap.Round)
            }
            WickGlyph.DOWNLIGHT -> {
                val cone = Path().apply {
                    moveTo(w * 0.24f, h * 0.42f)
                    lineTo(w * 0.12f, h * 0.84f)
                    lineTo(w * 0.88f, h * 0.84f)
                    lineTo(w * 0.76f, h * 0.42f)
                    close()
                }
                drawPath(cone, fillSoft)
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.16f, h * 0.18f),
                    size = Size(w * 0.68f, h * 0.14f),
                    cornerRadius = CornerRadius(h * 0.07f),
                )
                drawArc(
                    color = tint.copy(alpha = 0.65f),
                    startAngle = 0f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = Offset(w * 0.30f, h * 0.24f),
                    size = Size(w * 0.40f, h * 0.20f),
                )
                drawLine(tint, Offset(w * 0.50f, h * 0.54f), Offset(w * 0.50f, h * 0.72f), sw * 0.85f, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.34f, h * 0.56f), Offset(w * 0.28f, h * 0.72f), sw * 0.85f, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.66f, h * 0.56f), Offset(w * 0.72f, h * 0.72f), sw * 0.85f, StrokeCap.Round)
            }
            WickGlyph.MOVIE -> {
                drawRoundRect(
                    color = fillSoft,
                    topLeft = Offset(w * 0.12f, h * 0.20f),
                    size = Size(w * 0.76f, h * 0.60f),
                    cornerRadius = CornerRadius(w * 0.14f),
                )
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.12f, h * 0.20f),
                    size = Size(w * 0.76f, h * 0.60f),
                    cornerRadius = CornerRadius(w * 0.14f),
                    style = stroke,
                )
                val play = Path().apply {
                    moveTo(w * 0.43f, h * 0.37f)
                    lineTo(w * 0.64f, h * 0.50f)
                    lineTo(w * 0.43f, h * 0.63f)
                    close()
                }
                drawPath(play, tint)
            }
            WickGlyph.HOME -> {
                val p = Path().apply {
                    moveTo(w * 0.16f, h * 0.46f)
                    lineTo(w * 0.50f, h * 0.16f)
                    lineTo(w * 0.84f, h * 0.46f)
                    lineTo(w * 0.84f, h * 0.84f)
                    lineTo(w * 0.16f, h * 0.84f)
                    close()
                }
                drawPath(p, fillSoft)
                drawPath(p, tint, style = stroke)
            }
            WickGlyph.ROUTINES -> {
                drawCircle(fillSoft, radius = w * 0.36f, center = Offset(w * 0.5f, h * 0.5f))
                drawCircle(tint, radius = w * 0.36f, center = Offset(w * 0.5f, h * 0.5f), style = stroke)
                drawLine(tint, Offset(w * 0.5f, h * 0.30f), Offset(w * 0.5f, h * 0.52f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.5f, h * 0.52f), Offset(w * 0.66f, h * 0.60f), sw, StrokeCap.Round)
            }
            WickGlyph.WIDGETS -> {
                drawRoundRect(fillSoft, Offset(w * 0.14f, h * 0.14f), Size(w * 0.44f, h * 0.30f), CornerRadius(w * 0.08f))
                drawRoundRect(tint, Offset(w * 0.14f, h * 0.14f), Size(w * 0.44f, h * 0.30f), CornerRadius(w * 0.08f), style = stroke)
                drawRoundRect(tint, Offset(w * 0.68f, h * 0.14f), Size(w * 0.18f, h * 0.30f), CornerRadius(w * 0.07f), style = stroke)
                drawRoundRect(tint, Offset(w * 0.14f, h * 0.54f), Size(w * 0.28f, h * 0.32f), CornerRadius(w * 0.08f), style = stroke)
                drawRoundRect(fillSoft, Offset(w * 0.52f, h * 0.54f), Size(w * 0.34f, h * 0.32f), CornerRadius(w * 0.08f))
                drawRoundRect(tint, Offset(w * 0.52f, h * 0.54f), Size(w * 0.34f, h * 0.32f), CornerRadius(w * 0.08f), style = stroke)
            }
            WickGlyph.DEVICES, WickGlyph.WIFI -> {
                drawArc(tint, 220f, 100f, false, Offset(w * 0.12f, h * 0.24f), Size(w * 0.76f, h * 0.76f), style = stroke)
                drawArc(tint, 225f, 90f, false, Offset(w * 0.26f, h * 0.42f), Size(w * 0.48f, h * 0.48f), style = stroke)
                drawCircle(tint, radius = w * 0.08f, center = Offset(w * 0.5f, h * 0.78f))
            }
            WickGlyph.WIFI_OFF -> {
                drawArc(tint, 225f, 90f, false, Offset(w * 0.26f, h * 0.42f), Size(w * 0.48f, h * 0.48f), style = stroke)
                drawCircle(tint, radius = w * 0.08f, center = Offset(w * 0.5f, h * 0.78f))
                drawLine(tint, Offset(w * 0.16f, h * 0.16f), Offset(w * 0.84f, h * 0.84f), sw, StrokeCap.Round)
            }
            WickGlyph.POWER -> {
                drawLine(tint, Offset(w * 0.5f, h * 0.14f), Offset(w * 0.5f, h * 0.50f), sw * 1.1f, StrokeCap.Round)
                drawArc(tint, -55f, 290f, false, Offset(w * 0.18f, h * 0.22f), Size(w * 0.64f, h * 0.64f), style = stroke)
            }
            WickGlyph.SETTINGS -> {
                val cx = w * 0.5f
                val cy = h * 0.5f
                val rOuter = w * 0.41f
                val rInner = w * 0.30f
                val teeth = 8
                val gear = Path()
                for (i in 0 until teeth) {
                    val base = i * (2.0 * Math.PI / teeth) - Math.PI / 2.0
                    val step = (2.0 * Math.PI / teeth)
                    val a0 = base - step * 0.24
                    val a1 = base - step * 0.14
                    val a2 = base + step * 0.14
                    val a3 = base + step * 0.24
                    val p0 = Offset(cx + (rInner * cos(a0)).toFloat(), cy + (rInner * sin(a0)).toFloat())
                    val p1 = Offset(cx + (rOuter * cos(a1)).toFloat(), cy + (rOuter * sin(a1)).toFloat())
                    val p2 = Offset(cx + (rOuter * cos(a2)).toFloat(), cy + (rOuter * sin(a2)).toFloat())
                    val p3 = Offset(cx + (rInner * cos(a3)).toFloat(), cy + (rInner * sin(a3)).toFloat())
                    if (i == 0) gear.moveTo(p0.x, p0.y) else gear.lineTo(p0.x, p0.y)
                    gear.lineTo(p1.x, p1.y)
                    gear.lineTo(p2.x, p2.y)
                    gear.lineTo(p3.x, p3.y)
                }
                gear.close()
                drawPath(gear, fillSoft)
                drawPath(gear, tint, style = Stroke(width = sw * 0.92f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawCircle(tint, radius = w * 0.14f, center = Offset(cx, cy), style = Stroke(width = sw * 0.92f))
            }
            WickGlyph.BACK -> {
                val p = Path().apply {
                    moveTo(w * 0.62f, h * 0.22f)
                    lineTo(w * 0.34f, h * 0.50f)
                    lineTo(w * 0.62f, h * 0.78f)
                }
                drawPath(p, tint, style = stroke)
            }
            WickGlyph.CHEVRON -> {
                val p = Path().apply {
                    moveTo(w * 0.38f, h * 0.22f)
                    lineTo(w * 0.66f, h * 0.50f)
                    lineTo(w * 0.38f, h * 0.78f)
                }
                drawPath(p, tint, style = stroke)
            }
            WickGlyph.PLUS -> {
                drawLine(tint, Offset(w * 0.5f, h * 0.22f), Offset(w * 0.5f, h * 0.78f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.22f, h * 0.5f), Offset(w * 0.78f, h * 0.5f), sw, StrokeCap.Round)
            }
            WickGlyph.MINUS -> {
                drawLine(tint, Offset(w * 0.22f, h * 0.5f), Offset(w * 0.78f, h * 0.5f), sw, StrokeCap.Round)
            }
            WickGlyph.KEY -> {
                drawCircle(fillSoft, radius = w * 0.18f, center = Offset(w * 0.33f, h * 0.65f))
                drawCircle(tint, radius = w * 0.18f, center = Offset(w * 0.33f, h * 0.65f), style = stroke)
                drawLine(tint, Offset(w * 0.46f, h * 0.52f), Offset(w * 0.84f, h * 0.16f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.68f, h * 0.32f), Offset(w * 0.80f, h * 0.44f), sw, StrokeCap.Round)
            }
            WickGlyph.SPARK -> {
                val p = Path().apply {
                    moveTo(w * 0.5f, h * 0.12f)
                    lineTo(w * 0.61f, h * 0.39f)
                    lineTo(w * 0.88f, h * 0.5f)
                    lineTo(w * 0.61f, h * 0.61f)
                    lineTo(w * 0.5f, h * 0.88f)
                    lineTo(w * 0.39f, h * 0.61f)
                    lineTo(w * 0.12f, h * 0.5f)
                    lineTo(w * 0.39f, h * 0.39f)
                    close()
                }
                drawPath(p, fillSoft)
                drawPath(p, tint, style = stroke)
            }
            WickGlyph.BELL -> {
                val p = Path().apply {
                    moveTo(w * 0.24f, h * 0.70f)
                    lineTo(w * 0.76f, h * 0.70f)
                    lineTo(w * 0.68f, h * 0.56f)
                    lineTo(w * 0.68f, h * 0.40f)
                    cubicTo(w * 0.68f, h * 0.22f, w * 0.32f, h * 0.22f, w * 0.32f, h * 0.40f)
                    lineTo(w * 0.32f, h * 0.56f)
                    close()
                }
                drawPath(p, fillSoft)
                drawPath(p, tint, style = stroke)
                drawCircle(tint, radius = w * 0.07f, center = Offset(w * 0.5f, h * 0.82f))
            }
            WickGlyph.REFRESH -> {
                drawArc(tint, 35f, 290f, false, Offset(w * 0.18f, h * 0.18f), Size(w * 0.64f, h * 0.64f), style = stroke)
                val arrow = Path().apply {
                    moveTo(w * 0.76f, h * 0.18f)
                    lineTo(w * 0.76f, h * 0.38f)
                    lineTo(w * 0.56f, h * 0.38f)
                }
                drawPath(arrow, tint, style = stroke)
            }
            WickGlyph.ROOM_BED -> {
                drawRoundRect(
                    color = fillSoft,
                    topLeft = Offset(w * 0.14f, h * 0.44f),
                    size = Size(w * 0.72f, h * 0.24f),
                    cornerRadius = CornerRadius(w * 0.08f),
                )
                drawLine(tint, Offset(w * 0.14f, h * 0.28f), Offset(w * 0.14f, h * 0.78f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.14f, h * 0.64f), Offset(w * 0.86f, h * 0.64f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.86f, h * 0.50f), Offset(w * 0.86f, h * 0.78f), sw, StrokeCap.Round)
                val blanket = Path().apply {
                    moveTo(w * 0.14f, h * 0.46f)
                    lineTo(w * 0.74f, h * 0.46f)
                    quadraticTo(w * 0.86f, h * 0.46f, w * 0.86f, h * 0.58f)
                }
                drawPath(blanket, tint, style = stroke)
                drawCircle(tint, radius = w * 0.085f, center = Offset(w * 0.31f, h * 0.36f))
            }
            WickGlyph.ROOM_SOFA -> {
                val back = Path().apply {
                    moveTo(w * 0.20f, h * 0.50f)
                    lineTo(w * 0.20f, h * 0.32f)
                    quadraticTo(w * 0.20f, h * 0.22f, w * 0.30f, h * 0.22f)
                    lineTo(w * 0.70f, h * 0.22f)
                    quadraticTo(w * 0.80f, h * 0.22f, w * 0.80f, h * 0.32f)
                    lineTo(w * 0.80f, h * 0.50f)
                }
                drawPath(back, fillSoft)
                drawPath(back, tint, style = stroke)
                drawRoundRect(
                    color = fillSoft,
                    topLeft = Offset(w * 0.12f, h * 0.46f),
                    size = Size(w * 0.76f, h * 0.28f),
                    cornerRadius = CornerRadius(w * 0.10f),
                )
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.12f, h * 0.46f),
                    size = Size(w * 0.76f, h * 0.28f),
                    cornerRadius = CornerRadius(w * 0.10f),
                    style = stroke,
                )
                drawLine(tint, Offset(w * 0.22f, h * 0.74f), Offset(w * 0.22f, h * 0.82f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.78f, h * 0.74f), Offset(w * 0.78f, h * 0.82f), sw, StrokeCap.Round)
            }
            WickGlyph.ROOM_DESK -> {
                drawCircle(fillSoft, radius = w * 0.26f, center = Offset(w * 0.50f, h * 0.38f))
                drawArc(
                    color = tint,
                    startAngle = 140f,
                    sweepAngle = 260f,
                    useCenter = false,
                    topLeft = Offset(w * 0.24f, h * 0.12f),
                    size = Size(w * 0.52f, h * 0.52f),
                    style = stroke,
                )
                drawLine(tint, Offset(w * 0.38f, h * 0.70f), Offset(w * 0.62f, h * 0.70f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.42f, h * 0.84f), Offset(w * 0.58f, h * 0.84f), sw, StrokeCap.Round)
            }
            WickGlyph.ROOM_PENDANT -> {
                drawLine(tint, Offset(w * 0.50f, h * 0.12f), Offset(w * 0.50f, h * 0.28f), sw, StrokeCap.Round)
                val shade = Path().apply {
                    moveTo(w * 0.18f, h * 0.58f)
                    cubicTo(w * 0.20f, h * 0.34f, w * 0.34f, h * 0.28f, w * 0.50f, h * 0.28f)
                    cubicTo(w * 0.66f, h * 0.28f, w * 0.80f, h * 0.34f, w * 0.82f, h * 0.58f)
                    close()
                }
                drawPath(shade, fillSoft)
                drawPath(shade, tint, style = stroke)
                drawLine(tint, Offset(w * 0.50f, h * 0.70f), Offset(w * 0.50f, h * 0.84f), sw * 0.9f, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.32f, h * 0.70f), Offset(w * 0.28f, h * 0.80f), sw * 0.9f, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.68f, h * 0.70f), Offset(w * 0.72f, h * 0.80f), sw * 0.9f, StrokeCap.Round)
            }
            WickGlyph.ROOM_DOORWAY -> {
                drawRoundRect(
                    color = fillSoft,
                    topLeft = Offset(w * 0.26f, h * 0.16f),
                    size = Size(w * 0.48f, h * 0.68f),
                    cornerRadius = CornerRadius(w * 0.08f),
                )
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.26f, h * 0.16f),
                    size = Size(w * 0.48f, h * 0.68f),
                    cornerRadius = CornerRadius(w * 0.08f),
                    style = stroke,
                )
                drawLine(tint, Offset(w * 0.14f, h * 0.84f), Offset(w * 0.86f, h * 0.84f), sw, StrokeCap.Round)
                drawCircle(tint, radius = w * 0.055f, center = Offset(w * 0.60f, h * 0.52f))
            }
        }
    }
}
