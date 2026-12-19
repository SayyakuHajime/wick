package dev.wick.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.widget.RemoteViews
import dev.wick.app.MainActivity
import dev.wick.app.R
import dev.wick.app.domain.RoomState
import dev.wick.app.domain.WidgetLinkState
import dev.wick.app.domain.WidgetShortcut
import dev.wick.app.domain.WidgetSize

/**
 * Direct AppWidgetManager RemoteViews renderer for all 4 widget families (4x1, 2x2, 4x2, 4x4).
 * Bypasses Glance's 45s composition session lock for instant, deterministic widget updates.
 */
object WickWidgetRenderer {
    fun updateAllWidgets(context: Context, state: RoomState) {
        val manager = AppWidgetManager.getInstance(context)
        updateFamily(context, manager, WickStripWidgetProvider::class.java, WidgetSize.STRIP_4X1, state)
        updateFamily(context, manager, WickCompactWidgetProvider::class.java, WidgetSize.COMPACT_2X2, state)
        updateFamily(context, manager, WickCommandWidgetProvider::class.java, WidgetSize.COMMAND_4X2, state)
        updateFamily(context, manager, WickDeckWidgetProvider::class.java, WidgetSize.DECK_4X4, state)
    }

    fun updateFamily(
        context: Context,
        manager: AppWidgetManager,
        providerClass: Class<*>,
        size: WidgetSize,
        state: RoomState,
    ) {
        val ids = manager.getAppWidgetIds(ComponentName(context, providerClass))
        if (ids.isEmpty()) return
        val views = buildViews(context, size, state)
        ids.forEach { id -> manager.updateAppWidget(id, views) }
    }

    fun buildViews(context: Context, size: WidgetSize, state: RoomState): RemoteViews {
        val layoutId = when (size) {
            WidgetSize.STRIP_4X1 -> R.layout.widget_4x1
            WidgetSize.COMPACT_2X2 -> R.layout.widget_2x2
            WidgetSize.COMMAND_4X2 -> R.layout.widget_4x2
            WidgetSize.DECK_4X4 -> R.layout.widget_4x4
        }
        val rv = RemoteViews(context.packageName, layoutId)
        val openAppIntent = PendingIntent.getActivity(
            context,
            900 + size.ordinal,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        rv.setOnClickPendingIntent(R.id.wgt_header_tap, openAppIntent)

        val metaText = if (state.power) "${state.brightness}% · ${state.kelvin} K" else "Off · tap any tile"
        val (badgeText, badgeColor) = when (state.widgetLinkState) {
            WidgetLinkState.SYNCED -> "✓ LAN" to Color.parseColor("#34D399")
            WidgetLinkState.SENDING -> "↻ Sending" to Color.parseColor("#FDE68A")
            WidgetLinkState.OFFLINE -> "⚠ Offline" to Color.parseColor("#FCA5A5")
        }

        rv.setTextViewText(R.id.wgt_room, state.roomName)
        rv.setTextViewText(
            R.id.wgt_meta,
            if (size == WidgetSize.COMPACT_2X2) {
                if (state.power) "${state.brightness}% · $badgeText" else "Off · $badgeText"
            } else {
                metaText
            },
        )
        if (size != WidgetSize.COMPACT_2X2) {
            rv.setTextViewText(R.id.wgt_badge, badgeText)
            rv.setTextColor(R.id.wgt_badge, badgeColor)
        }

        rv.setInt(
            R.id.wgt_btn_power,
            "setBackgroundResource",
            if (state.power) R.drawable.bg_widget_power_on else R.drawable.bg_widget_power_off,
        )
        rv.setTextColor(
            R.id.wgt_btn_power,
            Color.parseColor(if (state.power) "#0B0E17" else "#CBD5E1"),
        )
        rv.setOnClickPendingIntent(
            R.id.wgt_btn_power,
            actionPendingIntent(context, 100 + size.ordinal * 20, "power", null),
        )

        val plan = state.widgetPlan.copy(size = size)
        val shortcuts = plan.shown

        when (size) {
            WidgetSize.STRIP_4X1 -> {
                rv.setOnClickPendingIntent(R.id.wgt_btn_dim, actionPendingIntent(context, 201, "nudge", "-15"))
                rv.setOnClickPendingIntent(R.id.wgt_btn_bright, actionPendingIntent(context, 202, "nudge", "15"))
            }
            WidgetSize.COMPACT_2X2 -> {
                bindSlots(
                    context,
                    rv,
                    listOf(R.id.wgt_slot_0, R.id.wgt_slot_1, R.id.wgt_slot_2, R.id.wgt_slot_3),
                    shortcuts,
                    state,
                    baseReqCode = 300,
                    compact = true,
                )
            }
            WidgetSize.COMMAND_4X2 -> {
                bindSlots(
                    context,
                    rv,
                    listOf(R.id.wgt_slot_0, R.id.wgt_slot_1, R.id.wgt_slot_2, R.id.wgt_slot_3, R.id.wgt_slot_4),
                    shortcuts,
                    state,
                    baseReqCode = 400,
                    compact = false,
                )
            }
            WidgetSize.DECK_4X4 -> {
                bindSlots(
                    context,
                    rv,
                    listOf(
                        R.id.wgt_slot_0,
                        R.id.wgt_slot_1,
                        R.id.wgt_slot_2,
                        R.id.wgt_slot_3,
                        R.id.wgt_slot_4,
                        R.id.wgt_slot_5,
                    ),
                    shortcuts,
                    state,
                    baseReqCode = 500,
                    compact = false,
                )
                val footer = state.devices.joinToString(" · ") { d ->
                    "${d.name} (${d.brand}) ${if (d.isOn) "ON" else "OFF"}"
                }
                rv.setTextViewText(R.id.wgt_lamps_footer, footer)
            }
        }
        return rv
    }

    private fun bindSlots(
        context: Context,
        rv: RemoteViews,
        slotIds: List<Int>,
        shortcuts: List<WidgetShortcut>,
        state: RoomState,
        baseReqCode: Int,
        compact: Boolean,
    ) {
        slotIds.forEachIndexed { idx, viewId ->
            val shortcut = shortcuts.getOrNull(idx) ?: WidgetShortcut.DefaultPicks[idx % WidgetShortcut.DefaultPicks.size]
            val active = shortcut.scene != null && state.power && state.activeScene == shortcut.scene
            val text = when {
                compact -> shortcut.compactLabel
                shortcut == WidgetShortcut.DIMMER -> "− Dimmer"
                shortcut == WidgetShortcut.BRIGHTER -> "+ Brighter"
                else -> shortcut.label
            }
            rv.setTextViewText(viewId, text)
            rv.setInt(
                viewId,
                "setBackgroundResource",
                if (active) R.drawable.bg_widget_tile_active else R.drawable.bg_widget_tile,
            )
            rv.setTextColor(
                viewId,
                Color.parseColor(if (active) "#0B0E17" else "#F4F7FC"),
            )
            val kind = if (shortcut.scene != null) "scene" else "nudge"
            val payload = shortcut.scene?.id ?: shortcut.brightnessDelta?.toString()
            rv.setOnClickPendingIntent(viewId, actionPendingIntent(context, baseReqCode + idx, kind, payload))
        }
    }

    private fun actionPendingIntent(
        context: Context,
        requestCode: Int,
        kind: String,
        payload: String?,
    ): PendingIntent {
        val intent = Intent(context, WickWidgetReceiver::class.java).apply {
            action = WickWidgetReceiver.ACTION_WIDGET_COMMAND
            addFlags(Intent.FLAG_RECEIVER_FOREGROUND)
            putExtra(WickWidgetReceiver.EXTRA_KIND, kind)
            putExtra(WickWidgetReceiver.EXTRA_PAYLOAD, payload)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
