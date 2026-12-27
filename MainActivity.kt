package com.muhammed.youtubemonitor

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

class MainActivity : Activity() {
    private lateinit var apiKeyInput: EditText
    private lateinit var channelInput: EditText
    private lateinit var statusText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestNotificationPermission()
        val prefs = getSharedPreferences("monitor", Context.MODE_PRIVATE)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 28, 28, 28)
            setBackgroundColor(0xFFF5F6FA.toInt())
        }
        fun heading(text: String, size: Float) = TextView(this).apply {
            this.text = text
            textSize = size
            setTextColor(0xFF172033.toInt())
            setPadding(0, 8, 0, 12)
        }
        apiKeyInput = EditText(this).apply {
            hint = "YouTube Data API key"
            setSingleLine(true)
            setText(prefs.getString("api_key", ""))
        }
        channelInput = EditText(this).apply {
            hint = "YouTube kanal kimliği (UC... ile başlar)"
            setSingleLine(true)
            setText(prefs.getString("channel_id", ""))
        }
        statusText = heading(readStatus(prefs), 15f)

        root.addView(heading("YouTube AI Monitor", 26f))
        root.addView(heading("Kanal istatistiklerini arka planda takip et.", 15f))
        root.addView(apiKeyInput, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        root.addView(channelInput, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        root.addView(makeButton("Bilgileri kaydet") {
            prefs.edit()
                .putString("api_key", apiKeyInput.text.toString().trim())
                .putString("channel_id", channelInput.text.toString().trim())
                .apply()
            statusText.text = "Bilgiler kaydedildi. Şimdi kontrol edebilirsin."
        })
        root.addView(makeButton("Şimdi kontrol et") {
            saveInputs(prefs)
            WorkManager.getInstance(this).enqueue(OneTimeWorkRequestBuilder<ChannelCheckWorker>().build())
            statusText.text = "Kontrol kuyruğa eklendi. Sonuç birazdan burada görünecek."
        })
        root.addView(makeButton("Arka plan takibini başlat") {
            saveInputs(prefs)
            val constraints = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
            val request = PeriodicWorkRequestBuilder<ChannelCheckWorker>(15, TimeUnit.MINUTES)
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(this).enqueueUniquePeriodicWork(
                "youtube_channel_monitor", ExistingPeriodicWorkPolicy.UPDATE, request
            )
            statusText.text = "Arka plan takibi etkin. Kontroller yaklaşık 15 dakikada bir yapılır."
        })
        root.addView(makeButton("Arka plan takibini durdur") {
            WorkManager.getInstance(this).cancelUniqueWork("youtube_channel_monitor")
            statusText.text = "Arka plan takibi durduruldu."
        })
        root.addView(makeButton("Son durumu yenile") {
            statusText.text = readStatus(prefs)
        })
        root.addView(heading("Not: Bu uygulama gerçek kanal istatistiklerini izler. İzlenme veya abone satın almaz/üretmez.", 13f))
        setContentView(root)
    }

    private fun saveInputs(prefs: android.content.SharedPreferences) {
        prefs.edit().putString("api_key", apiKeyInput.text.toString().trim())
            .putString("channel_id", channelInput.text.toString().trim()).apply()
    }

    private fun makeButton(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        isAllCaps = false
        gravity = Gravity.CENTER
        setOnClickListener { action() }
    }

    private fun readStatus(prefs: android.content.SharedPreferences): String {
        val subs = prefs.getString("last_subscribers", null) ?: "Henüz veri yok"
        val views = prefs.getString("last_views", "-") ?: "-"
        val title = prefs.getString("last_title", "Kanal bilgisi bekleniyor") ?: "Kanal bilgisi bekleniyor"
        val time = prefs.getString("last_checked", "-") ?: "-"
        val error = prefs.getString("last_error", null)
        return if (error != null) "Hata: $error\nSon kontrol: $time" else
            "$title\nAboneler: $subs\nToplam görüntüleme: $views\nSon kontrol: $time"
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 41)
        }
    }
}
