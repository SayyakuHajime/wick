package dev.wick.app.ui.components

import android.os.Build
import android.view.WindowManager
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogWindowProvider
import dev.wick.app.ui.theme.Feel
import dev.wick.app.ui.theme.LocalSolidGlass
import dev.wick.app.ui.theme.rememberFeel
import dev.wick.app.ui.theme.wickColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WickBottomSheet(
    title: String,
    subtitle: String? = null,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = wickColors
    val solidGlass = LocalSolidGlass.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    val sheetBg = when {
        solidGlass && c.isDark -> Color(0xFF141824)
        solidGlass -> Color(0xFFF7FAFF)
        c.isDark -> Color(0xDF101420)
        else -> Color(0xE8F7FAFF)
    }
    val topSheenBrush = Brush.verticalGradient(
        colors = if (c.isDark) {
            listOf(Color(0x1EFFFFFF), Color.Transparent)
        } else {
            listOf(Color(0x66FFFFFF), Color.Transparent)
        },
    )
    val rimBorderBrush = Brush.verticalGradient(
        colors = if (c.isDark) {
            listOf(Color(0x45FFFFFF), Color(0x0AFFFFFF))
        } else {
            listOf(Color(0xCCFFFFFF), Color(0x180F172A))
        },
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetBg,
        contentColor = c.ink,
        scrimColor = Color(0x8804060C),
        shape = sheetShape,
        dragHandle = null,
    ) {
        // Enable native Android 12+ cross-window compositor blur behind modal sheets
        val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect {
            if (dialogWindow != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !solidGlass) {
                runCatching {
                    dialogWindow.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                    dialogWindow.attributes = dialogWindow.attributes.apply {
                        blurBehindRadius = 38
                    }
                }
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(sheetShape)
                .background(topSheenBrush)
                .border(1.dp, rimBorderBrush, sheetShape)
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 2.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .width(38.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(c.inkMuted.copy(alpha = 0.45f)),
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    color = c.ink,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        color = c.inkSoft,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
            content()
        }
    }
}

@Composable
fun WickTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
) {
    val c = wickColors
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, fontSize = 12.5.sp) },
        placeholder = placeholder?.let { { Text(it, color = c.inkMuted, fontSize = 13.5.sp) } },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = c.ink,
            unfocusedTextColor = c.ink,
            focusedContainerColor = c.chip,
            unfocusedContainerColor = c.chip,
            focusedBorderColor = c.amber.accent,
            unfocusedBorderColor = c.chipBorder,
            focusedLabelColor = c.amber.accent,
            unfocusedLabelColor = c.inkMuted,
            cursorColor = c.amber.accent,
        ),
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
fun <T> WickChoiceRow(
    options: List<Pair<String, T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = wickColors
    val feel = rememberFeel()
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEach { (label, value) ->
            val active = selected == value
            val bg by animateColorAsState(
                if (active) c.amber.container else c.chip,
                tween(160),
                label = "choiceBg_$label",
            )
            val border by animateColorAsState(
                if (active) c.amber.accent else c.chipBorder,
                tween(160),
                label = "choiceBorder_$label",
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(38.dp)
                    .clip(CircleShape)
                    .background(bg)
                    .border(1.dp, border, CircleShape)
                    .springPressable {
                        feel(Feel.TICK)
                        onSelect(value)
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    color = if (active) c.amber.accent else c.inkSoft,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun WickSheetButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    primary: Boolean = true,
    destructive: Boolean = false,
) {
    val c = wickColors
    val feel = rememberFeel()
    val bg = when {
        !enabled -> c.chip.copy(alpha = 0.5f)
        destructive -> c.tomatoTone.container
        primary -> c.actionBg
        else -> c.chip
    }
    val fg = when {
        !enabled -> c.inkMuted
        destructive -> c.tomatoTone.accent
        primary -> c.actionInk
        else -> c.ink
    }
    val border = when {
        !enabled -> c.chipBorder.copy(alpha = 0.5f)
        destructive -> c.tomatoTone.border
        primary -> Color.Transparent
        else -> c.chipBorder
    }
    Box(
        modifier = modifier
            .height(46.dp)
            .clip(CircleShape)
            .background(bg)
            .border(1.dp, border, CircleShape)
            .then(
                if (enabled) {
                    Modifier.springPressable {
                        feel(Feel.TICK)
                        onClick()
                    }
                } else {
                    Modifier
                },
            )
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = fg,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
        )
    }
}
