package com.example.studystreak

import android.app.Activity
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

class MainActivity : Activity() {
    private lateinit var streak: TextView
    private lateinit var msg: TextView
    private lateinit var btn: Button

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; setPadding(48, 48, 48, 48)
        }
        streak = TextView(this).apply { textSize = 48f; gravity = Gravity.CENTER }
        msg = TextView(this).apply { textSize = 18f; gravity = Gravity.CENTER; setPadding(0, 24, 0, 48) }
        btn = Button(this).apply { text = "✅ درس خوندم"; setOnClickListener { Store.markDone(this@MainActivity); render() } }
        root.addView(streak); root.addView(msg); root.addView(btn)
        setContentView(root)

        if (Build.VERSION.SDK_INT >= 33) requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 1)
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "reminder", ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<ReminderWorker>(1, TimeUnit.HOURS).build())
    }

    override fun onResume() { super.onResume(); render() }

    private fun render() {
        streak.text = "🔥 ${Store.streak(this)} روز"
        msg.text = Store.message(this)
        btn.isEnabled = !Store.isDone(this)
        StudyWidget.refresh(this)
    }
}
