package dev.wick.app.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.os.Bundle
import dev.wick.app.WickApp
import dev.wick.app.domain.WidgetSize

abstract class BaseWickWidgetProvider(private val fallbackSize: WidgetSize) : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val app = context.applicationContext as? WickApp ?: return
        val state = app.repository.state.value
        appWidgetIds.forEach { id ->
            val options = appWidgetManager.getAppWidgetOptions(id)
            WickWidgetRenderer.updateWidgetInstance(context, appWidgetManager, id, options, fallbackSize, state)
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle,
    ) {
        val app = context.applicationContext as? WickApp ?: return
        val state = app.repository.state.value
        WickWidgetRenderer.updateWidgetInstance(context, appWidgetManager, appWidgetId, newOptions, fallbackSize, state)
    }
}

class WickStripWidgetProvider : BaseWickWidgetProvider(WidgetSize.STRIP_4X1)
class WickCompactWidgetProvider : BaseWickWidgetProvider(WidgetSize.COMPACT_2X2)
class WickCommandWidgetProvider : BaseWickWidgetProvider(WidgetSize.COMMAND_4X2)
class WickDeckWidgetProvider : BaseWickWidgetProvider(WidgetSize.DECK_4X4)
