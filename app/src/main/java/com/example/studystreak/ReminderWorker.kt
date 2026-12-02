package com.example.studystreak

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.Worker
import androidx.work.WorkerParameters
import java.time.LocalTime

/** هر ساعت اجرا می‌شه؛ اگه امروز درس نخوندی (بین ۹ صبح تا ۱۲ شب) نوتیف می‌فرسته و ویجت رو هم آپدیت می‌کنه. */
class ReminderWorker(private val c: Context, p: WorkerParameters) : Worker(c, p) {
    override fun doWork(): Result {
        StudyWidget.refresh(c)
        val hour = LocalTime.now().hour
        if (!Store.isDone(c) && hour in START_HOUR..23) notifyNow()
        return Result.success()
    }

    private fun notifyNow() {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(c, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val nm = c.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel("reminder", "یادآوری درس", NotificationManager.IMPORTANCE_HIGH))
        val open = PendingIntent.getActivity(c, 2, Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val n = NotificationCompat.Builder(c, "reminder")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(Messages.title())
            .setContentText(Store.message(c))
            .setStyle(NotificationCompat.BigTextStyle().bigText(Store.message(c)))
            .setContentIntent(open).setAutoCancel(true).build()
        nm.notify(1, n)
    }

    companion object { const val START_HOUR = 9 }
}
