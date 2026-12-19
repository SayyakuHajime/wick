package dev.wick.app.ui.theme

import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import dev.wick.app.domain.MotionPreset

/**
 * Artefact-inspired physics specifications (Calm / Bouncy / Jelly).
 * Discipline: entrances and presses overshoot via springs; exits and color settles never bounce.
 */
object WickMotion {
    private const val REST = 0.0005f

    fun pressScale(preset: MotionPreset): Float = when (preset) {
        MotionPreset.CALM -> 0.97f
        MotionPreset.BOUNCY -> 0.93f
        MotionPreset.JELLY -> 0.89f
    }

    fun cardPressScale(preset: MotionPreset): Float = when (preset) {
        MotionPreset.CALM -> 0.985f
        MotionPreset.BOUNCY -> 0.965f
        MotionPreset.JELLY -> 0.95f
    }

    fun blobSwell(preset: MotionPreset): Float = when (preset) {
        MotionPreset.CALM -> 1.03f
        MotionPreset.BOUNCY -> 1.10f
        MotionPreset.JELLY -> 1.18f
    }

    fun pop(preset: MotionPreset): SpringSpec<Float> = when (preset) {
        MotionPreset.CALM -> spring(dampingRatio = 0.92f, stiffness = 700f, visibilityThreshold = REST)
        MotionPreset.BOUNCY -> spring(dampingRatio = 0.48f, stiffness = 500f, visibilityThreshold = REST)
        MotionPreset.JELLY -> spring(dampingRatio = 0.36f, stiffness = 420f, visibilityThreshold = REST)
    }

    fun morph(preset: MotionPreset): SpringSpec<Float> = when (preset) {
        MotionPreset.CALM -> spring(dampingRatio = 0.96f, stiffness = 620f, visibilityThreshold = REST)
        MotionPreset.BOUNCY -> spring(dampingRatio = 0.58f, stiffness = 420f, visibilityThreshold = REST)
        MotionPreset.JELLY -> spring(dampingRatio = 0.44f, stiffness = 360f, visibilityThreshold = REST)
    }

    /** Exits and alpha/color transitions are critically damped — never bounce. */
    fun <T> settle(): SpringSpec<T> = spring(dampingRatio = 1f, stiffness = 600f)
}
