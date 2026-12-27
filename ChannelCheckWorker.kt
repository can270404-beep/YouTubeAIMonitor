package com.muhammed.youtubemonitor

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.Worker
import androidx.work.WorkerParameters
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ChannelCheckWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result {
        val prefs = applicationContext.getSharedPreferences("monitor", Context.MODE_PRIVATE)
        val key = prefs.getString("api_key", "").orEmpty()
        val channelId = prefs.getString("channel_id", "").orEmpty()
        if (key.isBlank() || channelId.isBlank()) {
            prefs.edit().putString("last_error", "API anahtarı ve kanal kimliği gerekli.").apply()
            return Result.failure()
        }
        return try {
            val url = URL("https://www.googleapis.com/youtube/v3/channels?part=snippet,statistics&id=${channelId.encodeURL()}&key=${key.encodeURL()}")
            val connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 15000
                readTimeout = 15000
            }
            val code = connection.responseCode
            val body = (if (code in 200..299) connection.inputStream else connection.errorStream)
                .bufferedReader().use { it.readText() }
            connection.disconnect()
            if (code !in 200..299) throw IllegalStateException("YouTube API HTTP $code: ${body.take(220)}")
            val root = JSONObject(body)
            val items = root.getJSONArray("items")
            if (items.length() == 0) throw IllegalStateException("Kanal bulunamadı; kanal kimliğini kontrol et.")
            val item = items.getJSONObject(0)
            val snippet = item.getJSONObject("snippet")
            val stats = item.getJSONObject("statistics")
            val title = snippet.optString("title", "YouTube kanalı")
            val subscribers = stats.optString("subscriberCount", "Gizli")
            val views = stats.optString("viewCount", "0")
            val previousSubs = prefs.getString("last_subscribers", null)
            val previousViews = prefs.getString("last_views", null)
            val now = SimpleDateFormat("dd.MM.yyyy HH:mm:ss", Locale("tr", "TR")).format(Date())
            prefs.edit().putString("last_title", title)
                .putString("last_subscribers", formatCount(subscribers))
                .putString("last_views", formatCount(views))
                .putString("last_checked", now)
                .remove("last_error").apply()

            if (previousSubs != null && previousSubs != formatCount(subscribers) && subscribers != "Gizli") {
                showNotification("Abone sayısı değişti", "$title: ${formatCount(previousSubs)} → ${formatCount(subscribers)}")
            }
            if (previousViews != null && previousViews != formatCount(views)) {
                showNotification("Görüntüleme sayısı değişti", "$title: ${formatCount(previousViews)} → ${formatCount(views)}")
            }
            Result.success()
        } catch (e: Exception) {
            prefs.edit().putString("last_error", e.message ?: "Bilinmeyen hata")
                .putString("last_checked", SimpleDateFormat("dd.MM.yyyy HH:mm:ss", Locale("tr", "TR")).format(Date())).apply()
            Result.retry()
        }
    }

    private fun showNotification(title: String, message: String) {
        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(NotificationChannel("yt_monitor", "YouTube takip", NotificationManager.IMPORTANCE_DEFAULT))
        }
        val notification = NotificationCompat.Builder(applicationContext, "yt_monitor")
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setAutoCancel(true).build()
        manager.notify((System.currentTimeMillis() % Int.MAX_VALUE).toInt(), notification)
    }

    private fun formatCount(value: String): String = try {
        NumberFormat.getIntegerInstance(Locale("tr", "TR")).format(value.toLong())
    } catch (_: Exception) { value }

    private fun String.encodeURL(): String = java.net.URLEncoder.encode(this, "UTF-8")
}
