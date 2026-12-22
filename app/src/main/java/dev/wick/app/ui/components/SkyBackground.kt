package dev.wick.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import dev.wick.app.ui.theme.wickColors

/**
 * Living obsidian/daylight ground with a breathing ambient lamp halo and concentric
 * light-wave architectural rings that gently expand and settle when your lights are on.
 */
@Composable
fun SkyBackground(
    modifier: Modifier = Modifier,
    ambientColor: Color? = null,
    ambientPower: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    val c = wickColors
    val animatedAmbient by animateColorAsState(
        targetValue = if (ambientPower && ambientColor != null) ambientColor else Color.Transparent,
        animationSpec = tween(durationMillis = 520),
        label = "skyAmbientHalo",
    )

    val infinite = rememberInfiniteTransition(label = "skyBreath")
    val breath by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "skyBreathPhase",
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(c.ground),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val pulse = if (ambientPower) breath else 0f
            val peakAlpha = (if (c.isDark) 0.16f else 0.10f) * (0.86f + 0.14f * pulse) * animatedAmbient.alpha
            if (peakAlpha > 0.001f) {
                val haloCenter = Offset(size.width * 0.5f, size.height * 0.13f)
                val haloRadius = size.width * (0.86f + 0.06f * pulse)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            animatedAmbient.copy(alpha = peakAlpha),
                            animatedAmbient.copy(alpha = peakAlpha * 0.35f),
                            Color.Transparent,
                        ),
                        center = haloCenter,
                        radius = haloRadius,
                    ),
                    radius = haloRadius,
                    center = haloCenter,
                )
            }

            val origin = Offset(size.width * 0.30f, size.height * 0.26f)
            val secondary = Offset(size.width * 0.84f, size.height * 0.80f)
            val strokeThin = Stroke(width = 1.2f)
            val dashed = Stroke(width = 1.1f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 14f)))
            val ringScale = 1f + 0.018f * pulse
            val ringTint = if (ambientPower && animatedAmbient.alpha > 0.05f) {
                c.motifStroke.copy(alpha = c.motifStroke.alpha * (1f + 0.35f * pulse))
            } else {
                c.motifStroke
            }

            drawCircle(ringTint, radius = size.width * 0.26f * ringScale, center = origin, style = strokeThin)
            drawCircle(ringTint.copy(alpha = ringTint.alpha * 0.72f), radius = size.width * 0.48f * ringScale, center = origin, style = dashed)
            drawCircle(ringTint.copy(alpha = ringTint.alpha * 0.52f), radius = size.width * 0.72f * ringScale, center = origin, style = strokeThin)
            drawCircle(ringTint.copy(alpha = ringTint.alpha * 0.35f), radius = size.width * 0.98f * ringScale, center = origin, style = dashed)

            drawCircle(c.motifStroke.copy(alpha = c.motifStroke.alpha * 0.45f), radius = size.width * 0.36f, center = secondary, style = strokeThin)
            drawCircle(c.motifStroke.copy(alpha = c.motifStroke.alpha * 0.25f), radius = size.width * 0.60f, center = secondary, style = strokeThin)

            drawLine(c.motifStroke.copy(alpha = c.motifStroke.alpha * 0.28f), Offset(0f, origin.y), Offset(size.width, origin.y), strokeWidth = 1f)
            drawLine(c.motifStroke.copy(alpha = c.motifStroke.alpha * 0.28f), Offset(origin.x, 0f), Offset(origin.x, size.height), strokeWidth = 1f)
        }
        content()
    }
}
