package dev.wick.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.widget.RemoteViews
import dev.wick.app.MainActivity
import dev.wick.app.R
import dev.wick.app.domain.RoomState
import dev.wick.app.domain.SkyTheme
import dev.wick.app.domain.WidgetLinkState
import dev.wick.app.domain.WidgetShortcut
import dev.wick.app.domain.WidgetSize

/**
 * Direct AppWidgetManager RemoteViews renderer supporting ANY resized widget dimension (2x1 through 5x4+).
 * Uses Android 12+ multi-size RemoteViews maps + onAppWidgetOptionsChanged so resizing any widget
 * progressively unlocks more controls as width/height grows.
 */
object WickWidgetRenderer {

    enum class ResponsiveBucket(val actionCount: Int) {
        MINI_2X1(1),      // Power only (narrow & short: 1x1, 2x1)
        STRIP_4X1(3),     // Power + Dim / Bright (wide & short: 3x1, 4x1, 5x1)
        COMPACT_2X2(5),   // Power + 4 quick tiles (narrow & medium: 2x2, narrow 3x2)
        COMMAND_4X2(6),   // Power + 3 scenes + 2 dimmers (wide & medium: 4x2, 5x2)
        TALL_2X3(7),      // Power + 4 scenes + 2 dimmers + lamp footer (narrow & tall: 2x3, 2x4)
        DECK_4X4(7),      // Power + 4 rich Bento cards w/ subtitles + 2 dimmers + lamp footer (wide & tall: 4x3, 4x4, 5x4)
    }

    private data class SlotBinding(
        val containerId: Int,
        val iconId: Int,
        val labelId: Int,
        val subtitleId: Int? = null,
    )

    /** Pure breakpoint resolver for any launcher width x height in dp. */
    fun resolveResponsiveBucket(
        widthDp: Int,
        heightDp: Int,
        fallback: WidgetSize = WidgetSize.COMMAND_4X2,
    ): ResponsiveBucket {
        if (widthDp <= 0 || heightDp <= 0) {
            return when (fallback) {
                WidgetSize.STRIP_4X1 -> ResponsiveBucket.STRIP_4X1
                WidgetSize.COMPACT_2X2 -> ResponsiveBucket.COMPACT_2X2
                WidgetSize.COMMAND_4X2 -> ResponsiveBucket.COMMAND_4X2
                WidgetSize.DECK_4X4 -> ResponsiveBucket.DECK_4X4
            }
        }
        return when {
            heightDp < 120 -> if (widthDp < 210) ResponsiveBucket.MINI_2X1 else ResponsiveBucket.STRIP_4X1
            heightDp < 270 -> if (widthDp < 240) ResponsiveBucket.COMPACT_2X2 else ResponsiveBucket.COMMAND_4X2
            else -> if (widthDp < 240) ResponsiveBucket.TALL_2X3 else ResponsiveBucket.DECK_4X4
        }
    }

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
        ids.forEach { id ->
            val options = manager.getAppWidgetOptions(id)
            updateWidgetInstance(context, manager, id, options, size, state)
        }
    }

    fun updateWidgetInstance(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        options: Bundle?,
        fallbackSize: WidgetSize,
        state: RoomState,
    ) {
        val views = buildResponsiveViews(context, options, fallbackSize, state)
        manager.updateAppWidget(appWidgetId, views)
    }

    fun buildResponsiveViews(
        context: Context,
        options: Bundle?,
        fallbackSize: WidgetSize,
        state: RoomState,
    ): RemoteViews {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val sizeMap = linkedMapOf(
                SizeF(110f, 56f) to buildViewsForBucket(context, ResponsiveBucket.MINI_2X1, state),
                SizeF(210f, 56f) to buildViewsForBucket(context, ResponsiveBucket.STRIP_4X1, state),
                SizeF(110f, 120f) to buildViewsForBucket(context, ResponsiveBucket.COMPACT_2X2, state),
                SizeF(240f, 120f) to buildViewsForBucket(context, ResponsiveBucket.COMMAND_4X2, state),
                SizeF(110f, 270f) to buildViewsForBucket(context, ResponsiveBucket.TALL_2X3, state),
                SizeF(240f, 270f) to buildViewsForBucket(context, ResponsiveBucket.DECK_4X4, state),
            )
            return RemoteViews(sizeMap)
        }

        val minW = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0) ?: 0
        val minH = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0) ?: 0
        val bucket = resolveResponsiveBucket(minW, minH, fallbackSize)
        return buildViewsForBucket(context, bucket, state)
    }

    fun buildViews(context: Context, size: WidgetSize, state: RoomState): RemoteViews {
        val bucket = resolveResponsiveBucket(0, 0, size)
        return buildViewsForBucket(context, bucket, state)
    }

    fun buildViewsForBucket(context: Context, bucket: ResponsiveBucket, state: RoomState): RemoteViews {
        val layoutId = when (bucket) {
            ResponsiveBucket.MINI_2X1 -> R.layout.widget_2x1
            ResponsiveBucket.STRIP_4X1 -> R.layout.widget_4x1
            ResponsiveBucket.COMPACT_2X2 -> R.layout.widget_2x2
            ResponsiveBucket.COMMAND_4X2 -> R.layout.widget_4x2
            ResponsiveBucket.TALL_2X3 -> R.layout.widget_2x3
            ResponsiveBucket.DECK_4X4 -> R.layout.widget_4x4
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
            900 + bucket.ordinal,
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

        val isCompactHeader = bucket == ResponsiveBucket.MINI_2X1 ||
            bucket == ResponsiveBucket.COMPACT_2X2 ||
            bucket == ResponsiveBucket.TALL_2X3

        val metaText = if (isPowerOn) {
            if (rgb != null) "$brightness% · Color" else "$brightness% · $kelvin K"
        } else {
            "Off · tap any tile"
        }
        rv.setTextViewText(R.id.wgt_room, state.roomName)
        rv.setTextColor(R.id.wgt_room, Color.parseColor(if (isLight) "#0F172A" else "#F4F7FC"))
        rv.setTextViewText(
            R.id.wgt_meta,
            if (isCompactHeader) {
                if (isPowerOn) "$brightness% · $badgeText" else "Off · $badgeText"
            } else {
                metaText
            },
        )
        rv.setTextColor(R.id.wgt_meta, Color.parseColor(if (isLight) "#475569" else "#B4C0D4"))
        if (!isCompactHeader) {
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
            actionPendingIntent(context, 100 + bucket.ordinal * 20, "power", null),
        )

        val planSize = when (bucket) {
            ResponsiveBucket.MINI_2X1, ResponsiveBucket.STRIP_4X1 -> WidgetSize.STRIP_4X1
            ResponsiveBucket.COMPACT_2X2 -> WidgetSize.COMPACT_2X2
            ResponsiveBucket.COMMAND_4X2 -> WidgetSize.COMMAND_4X2
            ResponsiveBucket.TALL_2X3, ResponsiveBucket.DECK_4X4 -> WidgetSize.DECK_4X4
        }
        val plan = state.widgetPlan.copy(size = planSize)
        val shortcuts = plan.shown

        when (bucket) {
            ResponsiveBucket.MINI_2X1 -> {
                // Header + Power only (cleanest possible 2x1 pill)
            }
            ResponsiveBucket.STRIP_4X1 -> {
                val stripBg = if (isLight) R.drawable.bg_wgt_tile_light_neutral else R.drawable.bg_wgt_tile_neutral
                val stripTint = Color.parseColor(if (isLight) "#0F172A" else "#F4F7FC")
                rv.setInt(R.id.wgt_btn_dim, "setBackgroundResource", stripBg)
                rv.setInt(R.id.wgt_btn_bright, "setBackgroundResource", stripBg)
                rv.setInt(R.id.wgt_btn_dim, "setColorFilter", stripTint)
                rv.setInt(R.id.wgt_btn_bright, "setColorFilter", stripTint)
                rv.setOnClickPendingIntent(R.id.wgt_btn_dim, actionPendingIntent(context, 201, "nudge", "-15"))
                rv.setOnClickPendingIntent(R.id.wgt_btn_bright, actionPendingIntent(context, 202, "nudge", "15"))
            }
            ResponsiveBucket.COMPACT_2X2 -> {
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
            ResponsiveBucket.COMMAND_4X2 -> {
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
            ResponsiveBucket.TALL_2X3 -> {
                val resolved = orderScenesThenNudges(resolveUnique(shortcuts, 6))
                bindSlots(
                    context = context,
                    rv = rv,
                    slots = listOf(
                        SlotBinding(R.id.wgt_slot_0, R.id.wgt_slot_0_icon, R.id.wgt_slot_0_label),
                        SlotBinding(R.id.wgt_slot_1, R.id.wgt_slot_1_icon, R.id.wgt_slot_1_label),
                        SlotBinding(R.id.wgt_slot_2, R.id.wgt_slot_2_icon, R.id.wgt_slot_2_label),
                        SlotBinding(R.id.wgt_slot_3, R.id.wgt_slot_3_icon, R.id.wgt_slot_3_label),
                        SlotBinding(R.id.wgt_slot_4, R.id.wgt_slot_4_icon, R.id.wgt_slot_4_label),
                        SlotBinding(R.id.wgt_slot_5, R.id.wgt_slot_5_icon, R.id.wgt_slot_5_label),
                    ),
                    shortcuts = resolved,
                    state = state,
                    baseReqCode = 500,
                    compact = true,
                    isLight = isLight,
                )
                bindFooter(rv, state, isPowerOn, isLight)
            }
            ResponsiveBucket.DECK_4X4 -> {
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
                    baseReqCode = 600,
                    compact = false,
                    isLight = isLight,
                )
                bindFooter(rv, state, isPowerOn, isLight)
            }
        }
        return rv
    }

    private fun bindFooter(rv: RemoteViews, state: RoomState, isPowerOn: Boolean, isLight: Boolean) {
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
