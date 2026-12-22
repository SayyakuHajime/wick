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
import dev.wick.app.domain.SkyTheme
import dev.wick.app.domain.WidgetLinkState
import dev.wick.app.domain.WidgetShortcut
import dev.wick.app.domain.WidgetSize

/**
 * Direct AppWidgetManager RemoteViews renderer for all 4 widget families (4x1, 2x2, 4x2, 4x4).
 * Uses vector ImageView/ImageButton drawables (no Unicode tofu glyphs), semantic Bento tiles,
 * and glowing Kelvin orbs matching the in-app Liquid Glass UI.
 */
object WickWidgetRenderer {

    private data class SlotBinding(
        val containerId: Int,
        val iconId: Int,
        val labelId: Int,
        val subtitleId: Int? = null,
    )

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
        val isLight = state.settings.skyTheme == SkyTheme.LIGHT
        val isPowerOn = state.displayPower
        val brightness = state.displayBrightness
        val kelvin = state.displayKelvin
        val rgb = state.displayRgb

        rv.setInt(
            R.id.wgt_root,
            "setBackgroundResource",
            if (isLight) R.drawable.bg_widget_card_light else R.drawable.bg_widget_card,
        )

        val openAppIntent = PendingIntent.getActivity(
            context,
            900 + size.ordinal,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        rv.setOnClickPendingIntent(R.id.wgt_header_tap, openAppIntent)

        // Kelvin or active RGB orb
        if (isPowerOn && rgb != null) {
            rv.setImageViewResource(R.id.wgt_orb, R.drawable.bg_wgt_orb_rgb)
            rv.setInt(R.id.wgt_orb, "setColorFilter", Color.rgb(rgb.first, rgb.second, rgb.third))
        } else {
            rv.setImageViewResource(R.id.wgt_orb, orbDrawable(isPowerOn, kelvin))
            rv.setInt(R.id.wgt_orb, "setColorFilter", 0)
        }

        // Status indicator (dot + clean text, no raw Unicode glyphs)
        val (badgeText, badgeColor, dotDrawable) = when (state.widgetLinkState) {
            WidgetLinkState.SYNCED -> Triple(
                "LAN",
                Color.parseColor(if (isLight) "#047857" else "#34D399"),
                R.drawable.bg_wgt_dot_mint,
            )
            WidgetLinkState.SENDING -> Triple(
                "Syncing",
                Color.parseColor(if (isLight) "#B45309" else "#FDE68A"),
                R.drawable.bg_wgt_dot_amber,
            )
            WidgetLinkState.OFFLINE -> Triple(
                "Offline",
                Color.parseColor(if (isLight) "#B91C1C" else "#FCA5A5"),
                R.drawable.bg_wgt_dot_tomato,
            )
        }
        rv.setImageViewResource(R.id.wgt_status_dot, dotDrawable)

        val metaText = if (isPowerOn) {
            if (rgb != null) "$brightness% · Color" else "$brightness% · $kelvin K"
        } else {
            "Off · tap any tile"
        }
        rv.setTextViewText(R.id.wgt_room, state.roomName)
        rv.setTextColor(R.id.wgt_room, Color.parseColor(if (isLight) "#0F172A" else "#F4F7FC"))
        rv.setTextViewText(
            R.id.wgt_meta,
            if (size == WidgetSize.COMPACT_2X2) {
                if (isPowerOn) "$brightness% · $badgeText" else "Off · $badgeText"
            } else {
                metaText
            },
        )
        rv.setTextColor(R.id.wgt_meta, Color.parseColor(if (isLight) "#475569" else "#B4C0D4"))
        if (size != WidgetSize.COMPACT_2X2) {
            rv.setTextViewText(R.id.wgt_badge, badgeText)
            rv.setTextColor(R.id.wgt_badge, badgeColor)
        }

        // Vector Power ImageButton
        rv.setInt(
            R.id.wgt_btn_power,
            "setBackgroundResource",
            when {
                isPowerOn -> R.drawable.bg_widget_power_on
                isLight -> R.drawable.bg_widget_power_off_light
                else -> R.drawable.bg_widget_power_off
            },
        )
        rv.setInt(
            R.id.wgt_btn_power,
            "setColorFilter",
            Color.parseColor(
                when {
                    isPowerOn -> "#0B0E17"
                    isLight -> "#334155"
                    else -> "#CBD5E1"
                },
            ),
        )
        rv.setOnClickPendingIntent(
            R.id.wgt_btn_power,
            actionPendingIntent(context, 100 + size.ordinal * 20, "power", null),
        )

        val plan = state.widgetPlan.copy(size = size)
        val shortcuts = plan.shown

        when (size) {
            WidgetSize.STRIP_4X1 -> {
                val stripBg = if (isLight) R.drawable.bg_wgt_tile_light_neutral else R.drawable.bg_wgt_tile_neutral
                val stripTint = Color.parseColor(if (isLight) "#0F172A" else "#F4F7FC")
                rv.setInt(R.id.wgt_btn_dim, "setBackgroundResource", stripBg)
                rv.setInt(R.id.wgt_btn_bright, "setBackgroundResource", stripBg)
                rv.setInt(R.id.wgt_btn_dim, "setColorFilter", stripTint)
                rv.setInt(R.id.wgt_btn_bright, "setColorFilter", stripTint)
                rv.setOnClickPendingIntent(R.id.wgt_btn_dim, actionPendingIntent(context, 201, "nudge", "-15"))
                rv.setOnClickPendingIntent(R.id.wgt_btn_bright, actionPendingIntent(context, 202, "nudge", "15"))
            }
            WidgetSize.COMPACT_2X2 -> {
                bindSlots(
                    context = context,
                    rv = rv,
                    slots = listOf(
                        SlotBinding(R.id.wgt_slot_0, R.id.wgt_slot_0_icon, R.id.wgt_slot_0_label),
                        SlotBinding(R.id.wgt_slot_1, R.id.wgt_slot_1_icon, R.id.wgt_slot_1_label),
                        SlotBinding(R.id.wgt_slot_2, R.id.wgt_slot_2_icon, R.id.wgt_slot_2_label),
                        SlotBinding(R.id.wgt_slot_3, R.id.wgt_slot_3_icon, R.id.wgt_slot_3_label),
                    ),
                    shortcuts = resolveUnique(shortcuts, 4),
                    state = state,
                    baseReqCode = 300,
                    compact = true,
                    isLight = isLight,
                )
            }
            WidgetSize.COMMAND_4X2 -> {
                // Keep scenes on top row (3) and dimmer controls on bottom row (2)
                val resolved = orderScenesThenNudges(resolveUnique(shortcuts, 5))
                bindSlots(
                    context = context,
                    rv = rv,
                    slots = listOf(
                        SlotBinding(R.id.wgt_slot_0, R.id.wgt_slot_0_icon, R.id.wgt_slot_0_label),
                        SlotBinding(R.id.wgt_slot_1, R.id.wgt_slot_1_icon, R.id.wgt_slot_1_label),
                        SlotBinding(R.id.wgt_slot_2, R.id.wgt_slot_2_icon, R.id.wgt_slot_2_label),
                        SlotBinding(R.id.wgt_slot_3, R.id.wgt_slot_3_icon, R.id.wgt_slot_3_label),
                        SlotBinding(R.id.wgt_slot_4, R.id.wgt_slot_4_icon, R.id.wgt_slot_4_label),
                    ),
                    shortcuts = resolved,
                    state = state,
                    baseReqCode = 400,
                    compact = false,
                    isLight = isLight,
                )
            }
            WidgetSize.DECK_4X4 -> {
                // 4 unique Bento mood tiles in the 2x2 grid + 2 dimmer tiles in the fixed bottom bar
                val resolved = orderScenesThenNudges(resolveUnique(shortcuts, 6))
                bindSlots(
                    context = context,
                    rv = rv,
                    slots = listOf(
                        SlotBinding(R.id.wgt_slot_0, R.id.wgt_slot_0_icon, R.id.wgt_slot_0_label, R.id.wgt_slot_0_sub),
                        SlotBinding(R.id.wgt_slot_1, R.id.wgt_slot_1_icon, R.id.wgt_slot_1_label, R.id.wgt_slot_1_sub),
                        SlotBinding(R.id.wgt_slot_2, R.id.wgt_slot_2_icon, R.id.wgt_slot_2_label, R.id.wgt_slot_2_sub),
                        SlotBinding(R.id.wgt_slot_3, R.id.wgt_slot_3_icon, R.id.wgt_slot_3_label, R.id.wgt_slot_3_sub),
                        SlotBinding(R.id.wgt_slot_4, R.id.wgt_slot_4_icon, R.id.wgt_slot_4_label),
                        SlotBinding(R.id.wgt_slot_5, R.id.wgt_slot_5_icon, R.id.wgt_slot_5_label),
                    ),
                    shortcuts = resolved,
                    state = state,
                    baseReqCode = 500,
                    compact = false,
                    isLight = isLight,
                )
                val placeDevs = state.placeDevices
                val footerText = when (placeDevs.size) {
                    0 -> "No lights saved · tap to scan"
                    1 -> {
                        val d = placeDevs.first()
                        "${d.name} · ${d.brand} · ${if (d.isOn) "On" else "Off"}"
                    }
                    else -> "${placeDevs.count { it.isOn }} of ${placeDevs.size} lamps on"
                }
                rv.setImageViewResource(
                    R.id.wgt_footer_dot,
                    if (isPowerOn && placeDevs.isNotEmpty()) R.drawable.bg_wgt_dot_mint else R.drawable.bg_wgt_dot_amber,
                )
                rv.setTextViewText(R.id.wgt_lamps_footer, footerText)
                rv.setTextColor(R.id.wgt_lamps_footer, Color.parseColor(if (isLight) "#475569" else "#B4C0D4"))
            }
        }
        return rv
    }

    /** Guarantees every slot receives a unique shortcut (never wraps/duplicates Day). */
    private fun resolveUnique(shortcuts: List<WidgetShortcut>, count: Int): List<WidgetShortcut> {
        val unique = shortcuts.distinct()
        val fallbackPool = WidgetShortcut.entries.filterNot { it in unique }
        return (unique + fallbackPool).take(count)
    }

    /** Keeps scene presets in top grid slots and Dimmer/Brighter in the bottom bar. */
    private fun orderScenesThenNudges(shortcuts: List<WidgetShortcut>): List<WidgetShortcut> {
        val scenes = shortcuts.filter { it.scene != null }
        val nudges = shortcuts.filter { it.scene == null }
        return scenes + nudges
    }

    private fun bindSlots(
        context: Context,
        rv: RemoteViews,
        slots: List<SlotBinding>,
        shortcuts: List<WidgetShortcut>,
        state: RoomState,
        baseReqCode: Int,
        compact: Boolean,
        isLight: Boolean,
    ) {
        slots.forEachIndexed { idx, slot ->
            val shortcut = shortcuts[idx]
            val active = shortcut.scene != null && state.displayPower && state.activeScene == shortcut.scene

            rv.setImageViewResource(slot.iconId, shortcutIcon(shortcut))
            rv.setTextViewText(slot.labelId, if (compact) shortcut.compactLabel else shortcut.label)

            rv.setInt(
                slot.containerId,
                "setBackgroundResource",
                when {
                    active && isLight -> R.drawable.bg_wgt_tile_light_active
                    active -> R.drawable.bg_widget_tile_active
                    else -> shortcutRestBg(shortcut, isLight)
                },
            )
            rv.setInt(
                slot.iconId,
                "setColorFilter",
                if (active) {
                    Color.parseColor(if (isLight) "#FFFFFF" else "#0B0E17")
                } else {
                    shortcutAccentColor(shortcut, isLight)
                },
            )
            rv.setTextColor(
                slot.labelId,
                Color.parseColor(
                    when {
                        active && isLight -> "#FFFFFF"
                        active -> "#0B0E17"
                        isLight -> "#0F172A"
                        else -> "#F4F7FC"
                    },
                ),
            )

            if (slot.subtitleId != null) {
                val sub = shortcut.scene?.subtitle ?: when (shortcut) {
                    WidgetShortcut.DIMMER -> "-15% step"
                    WidgetShortcut.BRIGHTER -> "+15% step"
                    else -> ""
                }
                rv.setTextViewText(slot.subtitleId, sub)
                rv.setTextColor(
                    slot.subtitleId,
                    Color.parseColor(
                        when {
                            active && isLight -> "#CBD5E1"
                            active -> "#475569"
                            isLight -> "#475569"
                            else -> "#94A3B8"
                        },
                    ),
                )
            }

            val kind = if (shortcut.scene != null) "scene" else "nudge"
            val payload = shortcut.scene?.id ?: shortcut.brightnessDelta?.toString()
            rv.setOnClickPendingIntent(slot.containerId, actionPendingIntent(context, baseReqCode + idx, kind, payload))
        }
    }

    private fun orbDrawable(power: Boolean, kelvin: Int): Int {
        if (!power) return R.drawable.bg_wgt_orb_off
        return when {
            kelvin <= 2300 -> R.drawable.bg_wgt_orb_candle
            kelvin <= 3200 -> R.drawable.bg_wgt_orb_warm
            kelvin <= 4200 -> R.drawable.bg_wgt_orb_neutral
            else -> R.drawable.bg_wgt_orb_cool
        }
    }

    private fun shortcutIcon(shortcut: WidgetShortcut): Int = when (shortcut) {
        WidgetShortcut.DAY -> R.drawable.ic_wgt_sun
        WidgetShortcut.NIGHT -> R.drawable.ic_wgt_moon
        WidgetShortcut.COZY -> R.drawable.ic_wgt_lamp
        WidgetShortcut.MOVIE -> R.drawable.ic_wgt_movie
        WidgetShortcut.DIMMER -> R.drawable.ic_wgt_minus
        WidgetShortcut.BRIGHTER -> R.drawable.ic_wgt_plus
    }

    private fun shortcutRestBg(shortcut: WidgetShortcut, isLight: Boolean): Int = if (isLight) {
        when (shortcut) {
            WidgetShortcut.DAY -> R.drawable.bg_wgt_tile_light_jade
            WidgetShortcut.NIGHT -> R.drawable.bg_wgt_tile_light_plum
            WidgetShortcut.COZY -> R.drawable.bg_wgt_tile_light_peach
            WidgetShortcut.MOVIE -> R.drawable.bg_wgt_tile_light_sky
            WidgetShortcut.DIMMER, WidgetShortcut.BRIGHTER -> R.drawable.bg_wgt_tile_light_neutral
        }
    } else {
        when (shortcut) {
            WidgetShortcut.DAY -> R.drawable.bg_wgt_tile_jade
            WidgetShortcut.NIGHT -> R.drawable.bg_wgt_tile_plum
            WidgetShortcut.COZY -> R.drawable.bg_wgt_tile_peach
            WidgetShortcut.MOVIE -> R.drawable.bg_wgt_tile_sky
            WidgetShortcut.DIMMER, WidgetShortcut.BRIGHTER -> R.drawable.bg_wgt_tile_neutral
        }
    }

    private fun shortcutAccentColor(shortcut: WidgetShortcut, isLight: Boolean): Int = if (isLight) {
        when (shortcut) {
            WidgetShortcut.DAY -> Color.parseColor("#065F46")
            WidgetShortcut.NIGHT -> Color.parseColor("#5B21B6")
            WidgetShortcut.COZY -> Color.parseColor("#9A3412")
            WidgetShortcut.MOVIE -> Color.parseColor("#1E40AF")
            WidgetShortcut.DIMMER, WidgetShortcut.BRIGHTER -> Color.parseColor("#92400E")
        }
    } else {
        when (shortcut) {
            WidgetShortcut.DAY -> Color.parseColor("#6EE7B7")
            WidgetShortcut.NIGHT -> Color.parseColor("#DDD6FE")
            WidgetShortcut.COZY -> Color.parseColor("#FDBA74")
            WidgetShortcut.MOVIE -> Color.parseColor("#7DD3FC")
            WidgetShortcut.DIMMER, WidgetShortcut.BRIGHTER -> Color.parseColor("#FDE68A")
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
