package dev.wick.app.ui.theme

import android.view.HapticFeedbackConstants
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView

enum class Feel {
    TAP,
    TICK,
    TOGGLE,
    CONFIRM,
}

@Composable
fun rememberFeel(): (Feel) -> Unit {
    val view = LocalView.current
    val enabled = LocalHapticsEnabled.current
    return remember(view, enabled) {
        { feel ->
            if (enabled) {
                val constant = when (feel) {
                    Feel.TAP -> HapticFeedbackConstants.VIRTUAL_KEY
                    Feel.TICK -> HapticFeedbackConstants.CLOCK_TICK
                    Feel.TOGGLE -> HapticFeedbackConstants.CONTEXT_CLICK
                    Feel.CONFIRM -> HapticFeedbackConstants.CONFIRM
                }
                view.performHapticFeedback(constant)
            }
        }
    }
}
