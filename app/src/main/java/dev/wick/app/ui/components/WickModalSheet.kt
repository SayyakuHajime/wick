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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
    footer: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = wickColors
    val solidGlass = LocalSolidGlass.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    val sheetBg = when {
        solidGlass && c.isDark -> Color(0xFF111622)
        solidGlass -> Color(0xFFF8FAFE)
        c.isDark -> Color(0xFA111622)
        else -> Color(0xFAF8FAFE)
    }
    val topSheenBrush = Brush.verticalGradient(
        colors = if (c.isDark) {
            listOf(Color(0x0AFFFFFF), Color.Transparent)
        } else {
            listOf(Color(0x38FFFFFF), Color.Transparent)
        },
    )
    val rimBorderBrush = Brush.verticalGradient(
        colors = if (c.isDark) {
            listOf(Color(0x36FFFFFF), Color(0x0AFFFFFF))
        } else {
            listOf(Color(0xCCFFFFFF), Color(0x180F172A))
        },
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = Modifier.statusBarsPadding(),
        sheetState = sheetState,
        containerColor = sheetBg,
        contentColor = c.ink,
        scrimColor = Color(0xBA03050A),
        shape = sheetShape,
        dragHandle = null,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
    ) {
        // Ensure the modal's dialog window resizes for the IME + subtle Android 12+ blur behind scrim
        val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect {
            if (dialogWindow != null) {
                runCatching {
                    @Suppress("DEPRECATION")
                    dialogWindow.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !solidGlass) {
                    runCatching {
                        dialogWindow.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                        dialogWindow.attributes = dialogWindow.attributes.apply {
                            blurBehindRadius = 24
                        }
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
                .imePadding()
                .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 18.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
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
            Column(
                modifier = Modifier.padding(bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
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
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                content = content,
            )
            if (footer != null) {
                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = c.chipBorder.copy(alpha = 0.65f))
                Spacer(Modifier.height(12.dp))
                footer()
            }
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
    val focusManager = LocalFocusManager.current
    val fieldBg = if (c.isDark) Color(0xFF1A2132) else Color(0xFFEEF2F8)
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, fontSize = 12.5.sp) },
        placeholder = placeholder?.let { { Text(it, color = c.inkMuted, fontSize = 13.5.sp) } },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = c.ink,
            unfocusedTextColor = c.ink,
            focusedContainerColor = fieldBg,
            unfocusedContainerColor = fieldBg,
            focusedBorderColor = c.amber.accent,
            unfocusedBorderColor = c.chipBorder,
            focusedLabelColor = c.amber.accent,
            unfocusedLabelColor = c.inkSoft,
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
    WickSegmentedBar(
        options = options,
        selected = selected,
        onSelect = onSelect,
        modifier = modifier,
        style = WickSegmentedStyle.AMBER,
        height = 40.dp,
        fontSize = 12.sp,
    )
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
        !enabled -> if (c.isDark) Color(0xFF161C2B) else Color(0xFFE6ECF5)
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
