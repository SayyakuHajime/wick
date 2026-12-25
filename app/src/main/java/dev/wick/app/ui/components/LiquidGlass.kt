package dev.wick.app.ui.components

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import dev.wick.app.ui.theme.LocalSolidGlass
import kotlin.math.roundToInt

@Stable
class LiquidBackdropState(val layer: GraphicsLayer) {
    var rootOrigin by mutableStateOf(Offset.Zero)
}

val LocalLiquidBackdrop = compositionLocalOf<LiquidBackdropState?> { null }

@Composable
fun rememberLiquidBackdropState(): LiquidBackdropState {
    val layer = rememberGraphicsLayer()
    return remember(layer) { LiquidBackdropState(layer) }
}

/**
 * Records the live screen content into a single hardware [GraphicsLayer] with zero double-draw
 * overhead so floating glass controls above it can sample, blur, and optically refract it.
 */
fun Modifier.liquidBackdropSource(state: LiquidBackdropState): Modifier = this
    .onGloballyPositioned { coords ->
        state.rootOrigin = coords.positionInRoot()
    }
    .drawWithContent {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            drawContext.canvas.nativeCanvas.isHardwareAccelerated &&
            size.width >= 1f && size.height >= 1f
        ) {
            state.layer.record {
                this@drawWithContent.drawContent()
            }
            drawLayer(state.layer)
        } else {
            drawContent()
        }
    }

/**
 * Real Android 13+ (API 33+) AGSL Liquid Glass lens refraction + Rec.709 vibrancy + top-lit
 * Fresnel specular rim. Automatically respects [LocalSolidGlass] and gracefully falls back to
 * clean translucent surfaces on API 28-32 or software canvases.
 */
fun Modifier.liquidGlassSurface(
    cornerRadius: Dp,
    tint: Color,
    isDark: Boolean,
    blurRadius: Dp = 18.dp,
    refractionAmount: Dp = 14.dp,
    bezelWidth: Dp = 20.dp,
    chromaticDispersion: Dp = 1.6.dp,
    vibrancy: Float = 1.24f,
    fallbackColor: Color = tint,
): Modifier = composed {
    val backdrop = LocalLiquidBackdrop.current
    val solidGlass = LocalSolidGlass.current
    val density = LocalDensity.current

    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || solidGlass || backdrop == null) {
        return@composed this.drawWithContent {
            drawRect(fallbackColor)
            drawContent()
        }
    }

    val glassLayer = rememberGraphicsLayer()
    val shader = remember { RuntimeShader(LIQUID_GLASS_AGSL) }
    var surfaceOrigin by remember { mutableStateOf(Offset.Zero) }

    val blurPx = with(density) { blurRadius.toPx() }
    val refractPx = with(density) { refractionAmount.toPx() }
    val bezelPx = with(density) { bezelWidth.toPx() }
    val chromaPx = with(density) { chromaticDispersion.toPx() }
    val rimWidthPx = with(density) { 2.4.dp.toPx() }
    val cornerPxRequested = with(density) { cornerRadius.toPx() }

    this
        .onGloballyPositioned { coords ->
            surfaceOrigin = coords.positionInRoot()
        }
        .drawWithContent {
            val w = size.width.roundToInt()
            val h = size.height.roundToInt()
            if (w <= 1 || h <= 1 || !drawContext.canvas.nativeCanvas.isHardwareAccelerated) {
                drawRect(fallbackColor)
                drawContent()
                return@drawWithContent
            }

            val offsetX = surfaceOrigin.x - backdrop.rootOrigin.x
            val offsetY = surfaceOrigin.y - backdrop.rootOrigin.y
            val clampedCorner = cornerPxRequested.coerceAtMost(minOf(size.width, size.height) * 0.5f)

            glassLayer.clip = true
            glassLayer.renderEffect = buildLiquidGlassEffect(
                shader = shader,
                width = size.width,
                height = size.height,
                cornerRadiusPx = clampedCorner,
                blurRadiusPx = blurPx,
                bezelWidthPx = bezelPx.coerceAtMost(minOf(size.width, size.height) * 0.45f),
                refractionPx = refractPx,
                chromaticPx = chromaPx,
                rimWidthPx = rimWidthPx,
                vibrancy = vibrancy,
                tint = tint,
                isDark = isDark,
            )
            glassLayer.record(size = IntSize(w, h)) {
                translate(left = -offsetX, top = -offsetY) {
                    drawLayer(backdrop.layer)
                }
            }
            drawLayer(glassLayer)
            drawContent()
        }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun buildLiquidGlassEffect(
    shader: RuntimeShader,
    width: Float,
    height: Float,
    cornerRadiusPx: Float,
    blurRadiusPx: Float,
    bezelWidthPx: Float,
    refractionPx: Float,
    chromaticPx: Float,
    rimWidthPx: Float,
    vibrancy: Float,
    tint: Color,
    isDark: Boolean,
): androidx.compose.ui.graphics.RenderEffect {
    shader.setFloatUniform("uSize", width, height)
    shader.setFloatUniform("uCornerRadius", cornerRadiusPx)
    shader.setFloatUniform("uBezelWidth", bezelWidthPx)
    shader.setFloatUniform("uRefraction", refractionPx)
    shader.setFloatUniform("uChromatic", chromaticPx)
    shader.setFloatUniform("uRimWidth", rimWidthPx)
    shader.setFloatUniform("uVibrancy", vibrancy)
    shader.setFloatUniform("uTint", tint.red, tint.green, tint.blue, tint.alpha)
    shader.setFloatUniform(
        "uRimSpec",
        if (isDark) 0.09f else 0.22f,  // ambient rim floor
        if (isDark) 0.36f else 0.72f,  // top-left studio specular peak
        if (isDark) 0.14f else 0.28f,  // subtle bottom-right bounce
    )

    val blurEffect = RenderEffect.createBlurEffect(
        blurRadiusPx.coerceAtLeast(1f),
        blurRadiusPx.coerceAtLeast(1f),
        Shader.TileMode.CLAMP,
    )
    val lensEffect = RenderEffect.createRuntimeShaderEffect(shader, "content")
    return RenderEffect.createChainEffect(lensEffect, blurEffect).asComposeRenderEffect()
}

/**
 * AGSL Optical Liquid Glass shader:
 * - Exact rounded-box / capsule SDF and analytical outward normal
 * - Spherical bezel refraction bending live background pixels along the curved lip
 * - Subtle edge-only chromatic dispersion (R/B split strictly inside the curved bezel)
 * - Rec.709 chroma vibrancy boost so blurred colors stay luminous rather than muddy
 * - Dual-directional Fresnel specular rim (top-left studio catch + subtle bottom bounce)
 */
private const val LIQUID_GLASS_AGSL = """
uniform shader content;
uniform float2 uSize;
uniform float uCornerRadius;
uniform float uBezelWidth;
uniform float uRefraction;
uniform float uChromatic;
uniform float uRimWidth;
uniform float uVibrancy;
uniform float4 uTint;
uniform float3 uRimSpec;

float sdRoundedBox(float2 p, float2 b, float r) {
    float2 q = abs(p) - b + float2(r);
    return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r;
}

float2 sdNormal(float2 p, float2 b, float r) {
    float2 s = float2(p.x >= 0.0 ? 1.0 : -1.0, p.y >= 0.0 ? 1.0 : -1.0);
    float2 q = abs(p) - b + float2(r);
    if (q.x > 0.0 && q.y > 0.0) {
        return s * normalize(q);
    }
    return (q.x > q.y) ? float2(s.x, 0.0) : float2(0.0, s.y);
}

half4 sampleClamped(float2 pos) {
    float2 safe = clamp(pos, float2(1.0), max(uSize - float2(1.0), float2(1.0)));
    return content.eval(safe);
}

half4 main(float2 coord) {
    float2 halfSize = uSize * 0.5;
    float2 p = coord - halfSize;
    float sd = sdRoundedBox(p, halfSize, uCornerRadius);
    float d = max(-sd, 0.0);
    float2 n = sdNormal(p, halfSize, uCornerRadius);

    // Smooth spherical bevel curvature: strongest at lip, 0 in center so icons stay razor-sharp
    float edgeT = 1.0 - clamp(d / max(uBezelWidth, 1.0), 0.0, 1.0);
    float bend = edgeT * edgeT * (3.0 - 2.0 * edgeT);
    float2 disp = -n * (bend * uRefraction);

    // Subtle optical chromatic dispersion strictly inside curved edge bezel
    float2 chromaShift = n * (bend * uChromatic);
    half4 cR = sampleClamped(coord + disp + chromaShift);
    half4 cG = sampleClamped(coord + disp);
    half4 cB = sampleClamped(coord + disp - chromaShift);
    float3 rgb = float3(cR.r, cG.g, cB.b);

    // Rec.709 vibrancy expansion so frosted glass stays jewel-like instead of washed-out grey
    float luma = dot(rgb, float3(0.2126, 0.7152, 0.0722));
    rgb = clamp(float3(luma) + uVibrancy * (rgb - float3(luma)), 0.0, 1.0);

    // Apply smoked/frosted material tint + gentle top-to-bottom depth gradient
    float topGrad = 1.0 - clamp(coord.y / max(uSize.y, 1.0), 0.0, 1.0);
    rgb = mix(rgb, uTint.rgb, uTint.a);
    rgb += float3(1.0) * (topGrad * topGrad * 0.055);

    // Dual-directional Fresnel specular lip
    float rim = smoothstep(uRimWidth, 0.0, d);
    float topLight = clamp(dot(n, normalize(float2(-0.32, -0.95))) * 0.5 + 0.5, 0.0, 1.0);
    float bottomBounce = clamp(dot(n, normalize(float2(0.25, 0.97))), 0.0, 1.0);
    float spec = mix(uRimSpec.x, uRimSpec.y, topLight * topLight) + bottomBounce * uRimSpec.z;
    rgb += float3(1.0) * (rim * spec);

    return half4(half3(clamp(rgb, 0.0, 1.0)), 1.0);
}
"""
