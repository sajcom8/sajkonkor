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

/** هر ساعت اجرا می‌شه: ویجت رو آپدیت می‌کنه، یادآوری آزمون و (اگه درس نخوندی) یادآوری درس می‌فرسته. */
class ReminderWorker(private val c: Context, p: WorkerParameters) : Worker(c, p) {
    override fun doWork(): Result {
        StudyWidget.refresh(c)
        val hour = LocalTime.now().hour
        if (hour in 8..23) examReminder()
        if (!Store.isDone(c) && hour in START_HOUR..23) studyReminder()
        return Result.success()
    }

    private fun canNotify() = Build.VERSION.SDK_INT < 33 ||
        ContextCompat.checkSelfPermission(c, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    private fun send(id: Int, title: String, text: String) {
        if (!canNotify()) return
        val nm = c.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel("reminder", "یادآوری درس و آزمون", NotificationManager.IMPORTANCE_HIGH))
        val open = PendingIntent.getActivity(c, id, Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val n = NotificationCompat.Builder(c, "reminder")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title).setContentText(text.lineSequence().first())
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(open).setAutoCancel(true).build()
        nm.notify(id, n)
    }

    private fun studyReminder() = send(1, Messages.title(), Store.message(c))

    private fun examReminder() {
        val (e, d) = Programs.next(c) ?: return
        if (d !in listOf(0L, 1L, 2L, 3L, 7L)) return
        val key = "${e.program}-${e.date}-$d"
        if (Store.lastExamKey(c) == key) return
        val title = when (d) {
            0L -> "🏁 امروز روز آزمونه!"
            1L -> "⏰ فردا آزمونه!"
            else -> "📝 ${Programs.fa(d)} روز تا آزمون"
        }
        var body = "${Programs.NAMES[e.program]} ${e.label} — ${e.title}\n" + Programs.summary(e)
        if (e.program == 2 && d == 2L) body += "\n📥 جزوه‌ی «معجزه شب آزمون» تو پنل ماز قرار گرفته."
        send(2, title, body)
        if (canNotify()) Store.setLastExamKey(c, key)
    }

    companion object { const val START_HOUR = 9 }
}
