package dev.wick.app.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import dev.wick.app.WickApp
import dev.wick.app.domain.WidgetSize

abstract class BaseWickWidgetProvider(private val size: WidgetSize) : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val state = (context.applicationContext as WickApp).repository.state.value
        val views = WickWidgetRenderer.buildViews(context, size, state)
        appWidgetIds.forEach { id -> appWidgetManager.updateAppWidget(id, views) }
    }
}

class WickStripWidgetProvider : BaseWickWidgetProvider(WidgetSize.STRIP_4X1)
class WickCompactWidgetProvider : BaseWickWidgetProvider(WidgetSize.COMPACT_2X2)
class WickCommandWidgetProvider : BaseWickWidgetProvider(WidgetSize.COMMAND_4X2)
class WickDeckWidgetProvider : BaseWickWidgetProvider(WidgetSize.DECK_4X4)
