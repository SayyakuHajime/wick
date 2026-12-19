package dev.wick.app.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import dev.wick.app.domain.MotionPreset
import dev.wick.app.domain.SkyTheme

@Immutable
data class BentoTone(
    val container: Color,
    val border: Color,
    val accent: Color,
)

@Immutable
data class WickColors(
    val isDark: Boolean,
    val ground: Color,
    val motifStroke: Color,
    val ink: Color,
    val inkSoft: Color,
    val inkMuted: Color,
    val card: Color,
    val cardBorder: Color,
    val cardRim: Color,
    val chip: Color,
    val chipBorder: Color,
    val track: Color,
    val actionBg: Color,
    val actionInk: Color,
    val powerOnBg: Color,
    val powerOnInk: Color,
    val powerOffBg: Color,
    val powerOffInk: Color,
    val glassBar: Color,
    val glassBorder: Color,
    val glassBlob: Color,
    val glassBlobInk: Color,
    val glassRestInk: Color,
    val mint: Color,
    val tomato: Color,
    val amber: BentoTone,
    val peach: BentoTone,
    val plum: BentoTone,
    val jade: BentoTone,
    val sky: BentoTone,
    val tomatoTone: BentoTone,
)

val DarkWickColors = WickColors(
    isDark = true,
    ground = Color(0xFF0B0E17),
    motifStroke = Color(0x16FFFFFF),
    ink = Color(0xFFF4F7FC),
    inkSoft = Color(0xFFB4C0D4),
    inkMuted = Color(0xFF8B98B0),
    card = Color(0xFF131826),
    cardBorder = Color(0x18FFFFFF),
    cardRim = Color(0x1EFFFFFF),
    chip = Color(0x12FFFFFF),
    chipBorder = Color(0x20FFFFFF),
    track = Color(0x22FFFFFF),
    actionBg = Color(0xFFF4F7FC),
    actionInk = Color(0xFF0B0E17),
    powerOnBg = Color(0xFFF59E0B),
    powerOnInk = Color(0xFF0B0E17),
    powerOffBg = Color(0xFF1C2333),
    powerOffInk = Color(0xFFCBD5E1),
    glassBar = Color(0xD8121724),
    glassBorder = Color(0x2EFFFFFF),
    glassBlob = Color(0xFFF4F7FC),
    glassBlobInk = Color(0xFF0B0E17),
    glassRestInk = Color(0xFFC9D4E8),
    mint = Color(0xFF34D399),
    tomato = Color(0xFFFCA5A5),
    amber = BentoTone(Color(0xFF241D14), Color(0x4DFBBF24), Color(0xFFFDE68A)),
    peach = BentoTone(Color(0xFF26181C), Color(0x4DFDBA74), Color(0xFFFDBA74)),
    plum = BentoTone(Color(0xFF1E172B), Color(0x47C4B5FD), Color(0xFFDDD6FE)),
    jade = BentoTone(Color(0xFF102424), Color(0x4734D399), Color(0xFF6EE7B7)),
    sky = BentoTone(Color(0xFF132036), Color(0x477DD3FC), Color(0xFF7DD3FC)),
    tomatoTone = BentoTone(Color(0xFF261319), Color(0x55F87171), Color(0xFFFCA5A5)),
)

val LightWickColors = WickColors(
    isDark = false,
    ground = Color(0xFFEDF1F8),
    motifStroke = Color(0x141E3A8A),
    ink = Color(0xFF0F172A),
    inkSoft = Color(0xFF334155),
    inkMuted = Color(0xFF475569),
    card = Color(0xFFFFFFFF),
    cardBorder = Color(0x170F172A),
    cardRim = Color(0xFFFFFFFF),
    chip = Color(0xDCFFFFFF),
    chipBorder = Color(0x210F172A),
    track = Color(0x210F172A),
    actionBg = Color(0xFF0F172A),
    actionInk = Color(0xFFFFFFFF),
    powerOnBg = Color(0xFFF59E0B),
    powerOnInk = Color(0xFF0B0E17),
    powerOffBg = Color(0xFFE2E8F0),
    powerOffInk = Color(0xFF334155),
    glassBar = Color(0xD4FFFFFF),
    glassBorder = Color(0x220F172A),
    glassBlob = Color(0xFF0F172A),
    glassBlobInk = Color(0xFFFFFFFF),
    glassRestInk = Color(0xFF334155),
    mint = Color(0xFF047857),
    tomato = Color(0xFFB91C1C),
    amber = BentoTone(Color(0xFFFFF7E2), Color(0x38B45309), Color(0xFF92400E)),
    peach = BentoTone(Color(0xFFFFF0E8), Color(0x33C2410C), Color(0xFF9A3412)),
    plum = BentoTone(Color(0xFFF4EEFF), Color(0x336D28D9), Color(0xFF5B21B6)),
    jade = BentoTone(Color(0xFFE8FAF3), Color(0x38047857), Color(0xFF065F46)),
    sky = BentoTone(Color(0xFFECF3FF), Color(0x331D4ED8), Color(0xFF1E40AF)),
    tomatoTone = BentoTone(Color(0xFFFFF1F2), Color(0x42B91C1C), Color(0xFFB91C1C)),
)

val LocalWickColors = staticCompositionLocalOf { DarkWickColors }
val LocalMotionPreset = staticCompositionLocalOf { MotionPreset.BOUNCY }
val LocalSolidGlass = staticCompositionLocalOf { false }
val LocalHapticsEnabled = staticCompositionLocalOf { true }

val wickColors: WickColors
    @Composable get() = LocalWickColors.current

fun kelvinOrbColors(kelvin: Int): Pair<Color, Color> = when {
    kelvin <= 2300 -> Color(0xFFFB923C) to Color(0xFFEA580C)
    kelvin <= 3200 -> Color(0xFFFBBF24) to Color(0xFFD97706)
    kelvin <= 4200 -> Color(0xFFFDE68A) to Color(0xFFCA8A04)
    else -> Color(0xFF93C5FD) to Color(0xFF2563EB)
}

@Composable
fun WickTheme(
    skyTheme: SkyTheme,
    motionPreset: MotionPreset,
    solidGlass: Boolean,
    hapticsEnabled: Boolean,
    content: @Composable () -> Unit,
) {
    val palette = if (skyTheme == SkyTheme.DARK) DarkWickColors else LightWickColors
    CompositionLocalProvider(
        LocalWickColors provides palette,
        LocalMotionPreset provides motionPreset,
        LocalSolidGlass provides solidGlass,
        LocalHapticsEnabled provides hapticsEnabled,
    ) {
        content()
    }
}
