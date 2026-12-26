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
import android.view.View
import android.widget.RemoteViews
import dev.wick.app.MainActivity
import dev.wick.app.R
import dev.wick.app.domain.RoomState
import dev.wick.app.domain.SkyTheme
import dev.wick.app.domain.WidgetLinkState
import dev.wick.app.domain.WidgetShortcut
import dev.wick.app.domain.WidgetSize
import java.util.concurrent.ConcurrentHashMap

/**
 * Direct AppWidgetManager RemoteViews renderer supporting ANY resized widget dimension (2x1 through 5x4+).
 * Uses Android 12+ multi-size RemoteViews maps tuned for Samsung One UI & Pixel grids,
 * launcher-matched corner radii, live radial ambient orb glow, and curated In-App Photo Mood Cards
 * scaling progressively from 2 shortcuts (2x2) up to 6 (4x3) and 8 (4x4+).
 */
object WickWidgetRenderer {

    enum class ResponsiveBucket(val actionCount: Int) {
        MINI_2X1(1),          // Power only (1x1, 2x1)
        STRIP_4X1(3),         // Power + circular -/+ (3x1, 4x1, 5x1)
        COMPACT_2X2(5),       // Power + 2 photo cards + compact -/+ (2x2)
        COMMAND_4X2(6),       // Power + header -/+ + 3 square photo cards (shallow 4x2)
        COMMAND_4X2_TALL(7),  // Power + header -/+ + 4 photo cards 2x2 (One UI 4x2 / 3x2)
        TALL_2X3(7),          // Power + 4 photo cards 2x2 + compact -/+ (2x3, 2x4)
        DECK_4X3(9),          // Power + header -/+ + 6 photo cards 2x3 (One UI 4x3)
        DECK_4X4(11),         // Power + header -/+ + 8 photo cards 2x4 (4x4, 5x4+)
    }

    private data class PhotoSlot(
        val containerId: Int,
        val photoId: Int,
        val scrimId: Int,
        val pipId: Int,
        val labelId: Int,
        val subtitleId: Int? = null,
    )

    private val openAppIntentCache = ConcurrentHashMap<Int, PendingIntent>()
    private val actionIntentCache = ConcurrentHashMap<Int, Pair<String, PendingIntent>>()

    private val sizeBreakpoints: List<Pair<Pair<Float, Float>, ResponsiveBucket>> = listOf(
        (110f to 56f) to ResponsiveBucket.MINI_2X1,
        (210f to 56f) to ResponsiveBucket.STRIP_4X1,
        (110f to 120f) to ResponsiveBucket.COMPACT_2X2,
        (220f to 120f) to ResponsiveBucket.COMMAND_4X2,
        (220f to 190f) to ResponsiveBucket.COMMAND_4X2_TALL,
        (110f to 270f) to ResponsiveBucket.TALL_2X3,
        (220f to 280f) to ResponsiveBucket.DECK_4X3,
        (220f to 410f) to ResponsiveBucket.DECK_4X4,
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
            heightDp < 270 -> if (widthDp < 220) ResponsiveBucket.COMPACT_2X2 else ResponsiveBucket.COMMAND_4X2
            else -> if (widthDp < 220) ResponsiveBucket.TALL_2X3 else ResponsiveBucket.DECK_4X4
        }
    }

    /**
     * Matches Android 12+ RemoteViews(sizeMap) selection logic for an exact launcher SizeF,
     * so widget updates build ONLY the 1 active layout instead of all 8 buckets every tap.
     */
    fun resolveExactBucket(
        widthDp: Float,
        heightDp: Float,
        fallback: WidgetSize = WidgetSize.COMMAND_4X2,
    ): ResponsiveBucket {
        if (widthDp <= 0f || heightDp <= 0f) {
            return resolveResponsiveBucket(0, 0, fallback)
        }
        val fitting = sizeBreakpoints.filter { (dims, _) ->
            dims.first <= widthDp + 1f && dims.second <= heightDp + 1f
        }
        if (fitting.isNotEmpty()) {
            return fitting.maxBy { (dims, _) -> dims.first * dims.second }.second
        }
        return sizeBreakpoints.minBy { (dims, _) ->
            val dw = dims.first - widthDp
            val dh = dims.second - heightDp
            dw * dw + dh * dh
        }.second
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
            @Suppress("DEPRECATION")
            val reportedSizes: List<SizeF>? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                options?.getParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES, SizeF::class.java)
            } else {
                options?.getParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES)
            }
            if (!reportedSizes.isNullOrEmpty()) {
                val mapped = reportedSizes.map { sz -> sz to resolveExactBucket(sz.width, sz.height, fallbackSize) }
                val distinctBuckets = mapped.map { it.second }.distinct()
                if (distinctBuckets.size == 1) {
                    return buildViewsForBucket(context, distinctBuckets.first(), state)
                }
                val builtByBucket = distinctBuckets.associateWith { b -> buildViewsForBucket(context, b, state) }
                val sizeMap = linkedMapOf<SizeF, RemoteViews>()
                mapped.forEach { (sz, b) -> sizeMap[sz] = builtByBucket.getValue(b) }
                return RemoteViews(sizeMap)
            }
        }

        val minW = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0) ?: 0
        val minH = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0) ?: 0
        val bucket = resolveExactBucket(minW.toFloat(), minH.toFloat(), fallbackSize)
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
            ResponsiveBucket.COMMAND_4X2_TALL -> R.layout.widget_4x2_tall
            ResponsiveBucket.TALL_2X3 -> R.layout.widget_2x3
            ResponsiveBucket.DECK_4X3 -> R.layout.widget_4x3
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

        // Subtle live radial ambient light wash behind the header orb (calm obsidian when Off)
        if (isPowerOn) {
            rv.setViewVisibility(R.id.wgt_ambient_glow, View.VISIBLE)
            rv.setInt(R.id.wgt_ambient_glow, "setColorFilter", liveAmbientColor(kelvin, rgb))
            rv.setInt(R.id.wgt_ambient_glow, "setImageAlpha", if (isLight) 105 else 195)
        } else {
            rv.setViewVisibility(R.id.wgt_ambient_glow, View.GONE)
        }

        val openAppIntent = openAppIntentCache.computeIfAbsent(bucket.ordinal) {
            val appCtx = context.applicationContext
            PendingIntent.getActivity(
                appCtx,
                900 + bucket.ordinal,
                Intent(appCtx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }
        rv.setOnClickPendingIntent(R.id.wgt_header_tap, openAppIntent)

        // Kelvin or active RGB orb
        if (isPowerOn && rgb != null) {
            rv.setImageViewResource(R.id.wgt_orb, R.drawable.bg_wgt_orb_rgb)
            rv.setInt(R.id.wgt_orb, "setColorFilter", Color.rgb(rgb.first, rgb.second, rgb.third))
        } else {
            rv.setImageViewResource(R.id.wgt_orb, orbDrawable(isPowerOn, kelvin))
            rv.setInt(R.id.wgt_orb, "setColorFilter", 0)
        }

        val dotDrawable = when (state.widgetLinkState) {
            WidgetLinkState.SYNCED -> R.drawable.bg_wgt_dot_mint
            WidgetLinkState.SENDING -> R.drawable.bg_wgt_dot_amber
            WidgetLinkState.OFFLINE -> R.drawable.bg_wgt_dot_tomato
        }
        rv.setImageViewResource(R.id.wgt_status_dot, dotDrawable)

        val isNarrow = bucket == ResponsiveBucket.MINI_2X1 ||
            bucket == ResponsiveBucket.COMPACT_2X2 ||
            bucket == ResponsiveBucket.TALL_2X3

        rv.setTextViewText(R.id.wgt_room, if (isPowerOn) "$brightness%" else "Off")
        rv.setTextColor(
            R.id.wgt_room,
            Color.parseColor(
                when {
                    isPowerOn && isLight -> "#0F172A"
                    isPowerOn -> "#F4F7FC"
                    isLight -> "#64748B"
                    else -> "#94A3B8"
                },
            ),
        )
        val subtitle = when {
            state.widgetLinkState == WidgetLinkState.OFFLINE -> "${state.roomName} (Offline)"
            isNarrow -> state.roomName
            isPowerOn && rgb != null -> "${state.roomName}, Color"
            isPowerOn -> "${state.roomName}, $kelvin K"
            else -> "${state.roomName}, tap to wake"
        }
        rv.setTextViewText(R.id.wgt_meta, subtitle)
        rv.setTextColor(R.id.wgt_meta, Color.parseColor(if (isLight) "#64748B" else "#94A3B8"))

        // Hero Power Toggle Button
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

        when (bucket) {
            ResponsiveBucket.MINI_2X1 -> {
                // Header + Power only
            }
            ResponsiveBucket.STRIP_4X1 -> {
                bindDimmerPair(context, rv, isLight, circular = true, reqBase = 200)
            }
            ResponsiveBucket.COMPACT_2X2 -> {
                bindDimmerPair(context, rv, isLight, circular = false, reqBase = 310)
                val scenes = resolveCuratedScenes(state, 2)
                bindPhotoSlots(
                    context = context,
                    rv = rv,
                    slots = buildSlotBindings(2, hasSubtitle = false),
                    shortcuts = scenes,
                    state = state,
                    baseReqCode = 300,
                    compact = true,
                )
            }
            ResponsiveBucket.COMMAND_4X2 -> {
                bindDimmerPair(context, rv, isLight, circular = true, reqBase = 410)
                val scenes = resolveCuratedScenes(state, 3)
                bindPhotoSlots(
                    context = context,
                    rv = rv,
                    slots = buildSlotBindings(3, hasSubtitle = true),
                    shortcuts = scenes,
                    state = state,
                    baseReqCode = 400,
                    compact = false,
                )
            }
            ResponsiveBucket.COMMAND_4X2_TALL -> {
                bindDimmerPair(context, rv, isLight, circular = true, reqBase = 460)
                val scenes = resolveCuratedScenes(state, 4)
                bindPhotoSlots(
                    context = context,
                    rv = rv,
                    slots = buildSlotBindings(4, hasSubtitle = true),
                    shortcuts = scenes,
                    state = state,
                    baseReqCode = 450,
                    compact = false,
                )
            }
            ResponsiveBucket.TALL_2X3 -> {
                bindDimmerPair(context, rv, isLight, circular = false, reqBase = 510)
                val scenes = resolveCuratedScenes(state, 4)
                bindPhotoSlots(
                    context = context,
                    rv = rv,
                    slots = buildSlotBindings(4, hasSubtitle = false),
                    shortcuts = scenes,
                    state = state,
                    baseReqCode = 500,
                    compact = true,
                )
            }
            ResponsiveBucket.DECK_4X3 -> {
                bindDimmerPair(context, rv, isLight, circular = true, reqBase = 560)
                val scenes = resolveCuratedScenes(state, 6)
                bindPhotoSlots(
                    context = context,
                    rv = rv,
                    slots = buildSlotBindings(6, hasSubtitle = true),
                    shortcuts = scenes,
                    state = state,
                    baseReqCode = 550,
                    compact = false,
                )
            }
            ResponsiveBucket.DECK_4X4 -> {
                bindDimmerPair(context, rv, isLight, circular = true, reqBase = 620)
                val scenes = resolveCuratedScenes(state, 8)
                bindPhotoSlots(
                    context = context,
                    rv = rv,
                    slots = buildSlotBindings(8, hasSubtitle = true),
                    shortcuts = scenes,
                    state = state,
                    baseReqCode = 600,
                    compact = false,
                )
            }
        }
        return rv
    }

    private fun buildSlotBindings(count: Int, hasSubtitle: Boolean): List<PhotoSlot> {
        val all = listOf(
            PhotoSlot(R.id.wgt_slot_0, R.id.wgt_slot_0_photo, R.id.wgt_slot_0_scrim, R.id.wgt_slot_0_pip, R.id.wgt_slot_0_label, if (hasSubtitle) R.id.wgt_slot_0_sub else null),
            PhotoSlot(R.id.wgt_slot_1, R.id.wgt_slot_1_photo, R.id.wgt_slot_1_scrim, R.id.wgt_slot_1_pip, R.id.wgt_slot_1_label, if (hasSubtitle) R.id.wgt_slot_1_sub else null),
            PhotoSlot(R.id.wgt_slot_2, R.id.wgt_slot_2_photo, R.id.wgt_slot_2_scrim, R.id.wgt_slot_2_pip, R.id.wgt_slot_2_label, if (hasSubtitle) R.id.wgt_slot_2_sub else null),
            PhotoSlot(R.id.wgt_slot_3, R.id.wgt_slot_3_photo, R.id.wgt_slot_3_scrim, R.id.wgt_slot_3_pip, R.id.wgt_slot_3_label, if (hasSubtitle) R.id.wgt_slot_3_sub else null),
            PhotoSlot(R.id.wgt_slot_4, R.id.wgt_slot_4_photo, R.id.wgt_slot_4_scrim, R.id.wgt_slot_4_pip, R.id.wgt_slot_4_label, if (hasSubtitle) R.id.wgt_slot_4_sub else null),
            PhotoSlot(R.id.wgt_slot_5, R.id.wgt_slot_5_photo, R.id.wgt_slot_5_scrim, R.id.wgt_slot_5_pip, R.id.wgt_slot_5_label, if (hasSubtitle) R.id.wgt_slot_5_sub else null),
            PhotoSlot(R.id.wgt_slot_6, R.id.wgt_slot_6_photo, R.id.wgt_slot_6_scrim, R.id.wgt_slot_6_pip, R.id.wgt_slot_6_label, if (hasSubtitle) R.id.wgt_slot_6_sub else null),
            PhotoSlot(R.id.wgt_slot_7, R.id.wgt_slot_7_photo, R.id.wgt_slot_7_scrim, R.id.wgt_slot_7_pip, R.id.wgt_slot_7_label, if (hasSubtitle) R.id.wgt_slot_7_sub else null),
        )
        return all.take(count)
    }

    /**
     * Curated scene ordering matching Wicklux Home QUICK PRESETS (Wake Up, Cozy, Bedtime, Bright,
     * Focus, Evening, Movie, Night) unless the user customized their widget plan picks.
     */
    private fun resolveCuratedScenes(state: RoomState, count: Int): List<WidgetShortcut> {
        val isCustom = state.widgetPlan.picks != WidgetShortcut.DefaultPicks
        val pool = if (isCustom) {
            val userScenes = state.widgetPlan.picks.filter { it.scene != null }.distinct()
            userScenes + WidgetShortcut.CuratedSceneOrder.filterNot { it in userScenes }
        } else {
            WidgetShortcut.CuratedSceneOrder
        }
        return pool.take(count)
    }

    private fun bindDimmerPair(
        context: Context,
        rv: RemoteViews,
        isLight: Boolean,
        circular: Boolean,
        reqBase: Int,
    ) {
        val bg = when {
            circular && isLight -> R.drawable.bg_wgt_circle_btn_light
            circular -> R.drawable.bg_wgt_circle_btn
            isLight -> R.drawable.bg_wgt_tile_light_neutral
            else -> R.drawable.bg_wgt_tile_neutral
        }
        // Subtle secondary ink so Power stays the unmistakable primary action
        val tint = Color.parseColor(if (isLight) "#334155" else "#CBD5E1")
        rv.setInt(R.id.wgt_btn_dim, "setBackgroundResource", bg)
        rv.setInt(R.id.wgt_btn_bright, "setBackgroundResource", bg)
        rv.setInt(R.id.wgt_btn_dim, "setColorFilter", tint)
        rv.setInt(R.id.wgt_btn_bright, "setColorFilter", tint)
        rv.setOnClickPendingIntent(R.id.wgt_btn_dim, actionPendingIntent(context, reqBase + 1, "nudge", "-15"))
        rv.setOnClickPendingIntent(R.id.wgt_btn_bright, actionPendingIntent(context, reqBase + 2, "nudge", "15"))
    }

    private fun bindPhotoSlots(
        context: Context,
        rv: RemoteViews,
        slots: List<PhotoSlot>,
        shortcuts: List<WidgetShortcut>,
        state: RoomState,
        baseReqCode: Int,
        compact: Boolean,
    ) {
        slots.forEachIndexed { idx, slot ->
            val shortcut = shortcuts[idx]
            val scene = shortcut.scene
            val active = scene != null && state.displayPower && state.activeScene == scene

            rv.setImageViewResource(slot.photoId, shortcutPhoto(shortcut))
            rv.setImageViewResource(
                slot.scrimId,
                if (active) R.drawable.bg_wgt_photo_scrim_active else R.drawable.bg_wgt_photo_scrim,
            )
            rv.setViewVisibility(slot.pipId, if (active) View.VISIBLE else View.GONE)

            rv.setTextViewText(slot.labelId, if (compact) shortcut.compactLabel else shortcut.label)
            rv.setTextColor(slot.labelId, Color.parseColor("#FFFFFF"))
            rv.setContentDescription(slot.containerId, shortcut.label)

            if (slot.subtitleId != null) {
                val sub = scene?.subtitle.orEmpty()
                rv.setViewVisibility(slot.subtitleId, if (sub.isNotBlank()) View.VISIBLE else View.GONE)
                rv.setTextViewText(slot.subtitleId, sub)
                rv.setTextColor(
                    slot.subtitleId,
                    Color.parseColor(if (active) "#FDE68A" else "#C4D0E2"),
                )
            }

            val payload = scene?.id ?: shortcut.brightnessDelta?.toString()
            rv.setOnClickPendingIntent(
                slot.containerId,
                actionPendingIntent(context, baseReqCode + idx, "scene", payload),
            )
        }
    }

    private fun shortcutPhoto(shortcut: WidgetShortcut): Int = when (shortcut) {
        WidgetShortcut.WAKE_UP -> R.drawable.bg_preset_wakeup
        WidgetShortcut.COZY -> R.drawable.bg_preset_cozy
        WidgetShortcut.BEDTIME -> R.drawable.bg_preset_bedtime
        WidgetShortcut.BRIGHT, WidgetShortcut.DAY -> R.drawable.bg_preset_bright
        WidgetShortcut.FOCUS -> R.drawable.bg_preset_focus
        WidgetShortcut.EVENING -> R.drawable.bg_preset_relax
        WidgetShortcut.MOVIE -> R.drawable.bg_preset_movie
        WidgetShortcut.NIGHT -> R.drawable.bg_preset_fireplace
        else -> R.drawable.bg_preset_cozy
    }

    private fun liveAmbientColor(kelvin: Int, rgb: Triple<Int, Int, Int>?): Int {
        if (rgb != null) {
            return Color.rgb(rgb.first.coerceIn(0, 255), rgb.second.coerceIn(0, 255), rgb.third.coerceIn(0, 255))
        }
        return when {
            kelvin <= 2300 -> Color.parseColor("#FB923C")
            kelvin <= 3200 -> Color.parseColor("#FBBF24")
            kelvin <= 4200 -> Color.parseColor("#FDE68A")
            else -> Color.parseColor("#60A5FA")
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

    private fun actionPendingIntent(
        context: Context,
        requestCode: Int,
        kind: String,
        payload: String?,
    ): PendingIntent {
        val signature = "$kind|${payload.orEmpty()}"
        actionIntentCache[requestCode]?.let { (cachedSig, cachedPi) ->
            if (cachedSig == signature) return cachedPi
        }
        val appCtx = context.applicationContext
        val intent = Intent(appCtx, WickWidgetReceiver::class.java).apply {
            action = WickWidgetReceiver.ACTION_WIDGET_COMMAND
            addFlags(Intent.FLAG_RECEIVER_FOREGROUND)
            putExtra(WickWidgetReceiver.EXTRA_KIND, kind)
            putExtra(WickWidgetReceiver.EXTRA_PAYLOAD, payload)
        }
        val fresh = PendingIntent.getBroadcast(
            appCtx,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        actionIntentCache[requestCode] = signature to fresh
        return fresh
    }
}
