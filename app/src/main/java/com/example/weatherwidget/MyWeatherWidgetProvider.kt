package com.example.weatherwidget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.widget.RemoteViews

class MyWeatherWidgetProvider : AppWidgetProvider() {
    companion object {
        const val PREFS_NAME = "weather_widget_prefs"
        const val PREF_LAST_CONDITION = "last_condition"
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val last = prefs.getString(PREF_LAST_CONDITION, "—") ?: "—"

        for (appWidgetId in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.widget_layout)
            views.setTextViewText(R.id.condition_text, last)
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}