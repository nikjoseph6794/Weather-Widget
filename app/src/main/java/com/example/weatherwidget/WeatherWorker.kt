package com.example.weatherwidget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.widget.RemoteViews
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.Locale

class WeatherWorker(appContext: Context, params: WorkerParameters) : CoroutineWorker(appContext, params) {
    private val defaultLat = 28.6139
    private val defaultLon = 77.2090
    private val prefs = applicationContext.getSharedPreferences(MyWeatherWidgetProvider.PREFS_NAME, Context.MODE_PRIVATE)
    private val client = OkHttpClient()

    override suspend fun doWork(): Result {
        return try {
            val condition = fetchCurrentCondition() ?: return Result.retry()
            val token = normalizeCondition(condition)
            val last = prefs.getString(MyWeatherWidgetProvider.PREF_LAST_CONDITION, null)
            if (last != token) {
                prefs.edit().putString(MyWeatherWidgetProvider.PREF_LAST_CONDITION, token).apply()
                updateWidgets(token)
            }
            Result.success()
        } catch (e: Exception) {
            e.printStackTrace()
            Result.retry()
        }
    }

    private fun updateWidgets(text: String) {
        val appWidgetManager = AppWidgetManager.getInstance(applicationContext)
        val thisWidget = ComponentName(applicationContext, MyWeatherWidgetProvider::class.java)
        val ids = appWidgetManager.getAppWidgetIds(thisWidget)
        val views = RemoteViews(applicationContext.packageName, R.layout.widget_layout)
        views.setTextViewText(R.id.condition_text, text)
        for (id in ids) appWidgetManager.updateAppWidget(id, views)
    }

    private fun fetchCurrentCondition(): String? {
        val url = "https://api.open-meteo.com/v1/forecast?latitude=$defaultLat&longitude=$defaultLon&current_weather=true"
        val request = Request.Builder().url(url).get().build()
        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val body = resp.body?.string() ?: return null
            val json = JSONObject(body)
            val current = json.optJSONObject("current_weather") ?: return null
            val code = current.optInt("weathercode", -1)
            return mapWeatherCodeToText(code)
        }
    }

    private fun mapWeatherCodeToText(code: Int): String {
        return when (code) {
            0 -> "Clear"
            1, 2, 3 -> "Clouds"
            45, 48 -> "Fog"
            51, 53, 55, 56, 57 -> "Drizzle"
            61, 63, 65, 80, 81, 82 -> "Rain"
            66, 67 -> "Freezing Rain"
            71, 73, 75, 85, 86, 77 -> "Snow"
            95, 96, 99 -> "Thunderstorm"
            else -> "Unknown"
        }
    }

    private fun normalizeCondition(raw: String): String {
        return raw.lowercase(Locale.ROOT).replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.ROOT) else it.toString() }
    }
}