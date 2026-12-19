package dev.wick.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import dev.wick.app.ui.theme.wickColors

/**
 * Clean obsidian/daylight ground with a whisper-quiet concentric light-wave architectural motif.
 * Zero muddy radial smudges.
 */
@Composable
fun SkyBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val c = wickColors
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(c.ground),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val origin = Offset(size.width * 0.30f, size.height * 0.26f)
            val secondary = Offset(size.width * 0.84f, size.height * 0.80f)
            val strokeThin = Stroke(width = 1.2f)
            val dashed = Stroke(width = 1.1f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 14f)))

            drawCircle(c.motifStroke, radius = size.width * 0.26f, center = origin, style = strokeThin)
            drawCircle(c.motifStroke.copy(alpha = c.motifStroke.alpha * 0.72f), radius = size.width * 0.48f, center = origin, style = dashed)
            drawCircle(c.motifStroke.copy(alpha = c.motifStroke.alpha * 0.52f), radius = size.width * 0.72f, center = origin, style = strokeThin)
            drawCircle(c.motifStroke.copy(alpha = c.motifStroke.alpha * 0.35f), radius = size.width * 0.98f, center = origin, style = dashed)

            drawCircle(c.motifStroke.copy(alpha = c.motifStroke.alpha * 0.45f), radius = size.width * 0.36f, center = secondary, style = strokeThin)
            drawCircle(c.motifStroke.copy(alpha = c.motifStroke.alpha * 0.25f), radius = size.width * 0.60f, center = secondary, style = strokeThin)

            drawLine(c.motifStroke.copy(alpha = c.motifStroke.alpha * 0.28f), Offset(0f, origin.y), Offset(size.width, origin.y), strokeWidth = 1f)
            drawLine(c.motifStroke.copy(alpha = c.motifStroke.alpha * 0.28f), Offset(origin.x, 0f), Offset(origin.x, size.height), strokeWidth = 1f)
        }
        content()
    }
}
