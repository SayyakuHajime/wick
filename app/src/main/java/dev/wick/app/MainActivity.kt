package dev.wick.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color as ComposeColor
import dev.wick.app.domain.SkyTheme
import dev.wick.app.ui.screens.WickRoot
import dev.wick.app.ui.theme.WickTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val repository = (application as WickApp).repository

        setContent {
            val state by repository.state.collectAsState()
            val isDark = state.settings.skyTheme == SkyTheme.DARK

            LaunchedEffect(isDark) {
                enableEdgeToEdge(
                    statusBarStyle = if (isDark) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    },
                    navigationBarStyle = if (isDark) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    },
                )
            }

            val materialScheme = if (isDark) {
                darkColorScheme(
                    primary = ComposeColor(0xFFF59E0B),
                    onPrimary = ComposeColor(0xFF0B0E17),
                    background = ComposeColor(0xFF0B0E17),
                    surface = ComposeColor(0xFF131826),
                    onBackground = ComposeColor(0xFFF4F7FC),
                    onSurface = ComposeColor(0xFFF4F7FC),
                )
            } else {
                lightColorScheme(
                    primary = ComposeColor(0xFFB45309),
                    onPrimary = ComposeColor(0xFFFFFFFF),
                    background = ComposeColor(0xFFEDF1F8),
                    surface = ComposeColor(0xFFFFFFFF),
                    onBackground = ComposeColor(0xFF0F172A),
                    onSurface = ComposeColor(0xFF0F172A),
                )
            }

            MaterialTheme(colorScheme = materialScheme) {
                WickTheme(
                    skyTheme = state.settings.skyTheme,
                    motionPreset = state.settings.motionPreset,
                    solidGlass = state.settings.solidGlass,
                    hapticsEnabled = state.settings.hapticsEnabled,
                ) {
                    WickRoot(repository = repository)
                }
            }
        }
    }
}
