package com.example.studystreak

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.concurrent.TimeUnit

class MainActivity : Activity() {
    private val BG = 0xFF0B1437.toInt()
    private val CARD = 0xFF16224F.toInt()
    private lateinit var root: LinearLayout
    private var tab = 0
    private val open = mutableSetOf<String>()
    private val autoOpened = mutableSetOf<Int>()

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun bg(color: Int, r: Int = 20) = GradientDrawable().apply { setColor(color); cornerRadius = dp(r).toFloat() }
    private fun grad(c1: Int, c2: Int, r: Int = 24) =
        GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(c1, c2)).apply { cornerRadius = dp(r).toFloat() }
    private fun darken(c: Int) = Color.rgb((Color.red(c) * 0.55).toInt(), (Color.green(c) * 0.55).toInt(), (Color.blue(c) * 0.55).toInt())
    private fun lighten(c: Int) = Color.rgb((Color.red(c) + 255) / 2, (Color.green(c) + 255) / 2, (Color.blue(c) + 255) / 2)

    private fun tv(t: String, size: Float, color: Int = Color.WHITE, bold: Boolean = false) = TextView(this).apply {
        text = t; textSize = size; setTextColor(color)
        if (bold) typeface = Typeface.DEFAULT_BOLD
        textAlignment = View.TEXT_ALIGNMENT_VIEW_START
    }

    private fun box(d: Drawable, pad: Int = 16) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; background = d
        setPadding(dp(pad), dp(pad), dp(pad), dp(pad))
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(12) }
    }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        window.statusBarColor = BG
        window.navigationBarColor = BG
        val scroll = ScrollView(this).apply { setBackgroundColor(BG); layoutDirection = View.LAYOUT_DIRECTION_RTL }
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(36), dp(16), dp(32))
        }
        scroll.addView(root)
        setContentView(scroll)
        if (Build.VERSION.SDK_INT >= 33) requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 1)
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "reminder", ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<ReminderWorker>(1, TimeUnit.HOURS).build())
    }

    override fun onResume() { super.onResume(); render() }

    private fun prep(d: Long) = when {
        d == 0L -> "نفس عمیق، مدیریت زمان، اول سؤال‌های راحت 💪"
        d == 1L -> "امشب مرور سبک و خواب کافی 😴"
        d <= 3 -> "وقت مرور فشرده و تست‌زنیه 🔁"
        d <= 7 -> "مباحث این آزمون رو یه دور بخون و تست بزن 📚"
        else -> "از همین الان مباحثش رو تو برنامه‌ی هفته‌ات بچین 🗓️"
    }

    private fun render() {
        root.removeAllViews()
        val today = LocalDate.now()
        val done = Store.isDone(this)

        // کارت زنجیره
        val h = box(grad(0xFF1B4FD8.toInt(), 0xFF0A1F8F.toInt()), 20)
        h.addView(tv("🔥 ${Programs.fa(Store.streak(this))} روز", 34f, 0xFFFFB300.toInt(), true))
        h.addView(tv(Messages.pick(this), 15f).apply { setPadding(0, dp(6), 0, dp(14)); setLineSpacing(0f, 1.2f) })
        h.addView(Button(this).apply {
            text = if (done) "✔ امروز ثبت شد" else "✅ درس خوندم"
            setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD; isEnabled = !done
            background = bg(if (done) 0x55FFFFFF else 0xFF58CC02.toInt(), 16)
            setOnClickListener { Store.markDone(this@MainActivity); render() }
        })
        root.addView(h)

        // شمارش معکوس کنکور
        val k = ChronoUnit.DAYS.between(today, Messages.KONKOOR_DATE)
        if (k >= 0) {
            val start = LocalDate.of(2026, 9, 23)
            val total = ChronoUnit.DAYS.between(start, Messages.KONKOOR_DATE).coerceAtLeast(1)
            val passed = ChronoUnit.DAYS.between(start, today).coerceIn(0, total)
            val b = box(bg(CARD), 16)
            b.addView(tv("⏳ ${Programs.fa(k)} روز تا کنکور", 15f, Color.WHITE, true))
            val bar = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL; background = bg(0x33FFFFFF, 8)
                layoutParams = LinearLayout.LayoutParams(-1, dp(10)).apply { topMargin = dp(10) }
            }
            bar.addView(View(this).apply {
                background = bg(0xFFFFB300.toInt(), 8)
                layoutParams = LinearLayout.LayoutParams(0, -1, passed.toFloat().coerceAtLeast(0.01f))
            })
            bar.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams(0, -1, (total - passed).toFloat().coerceAtLeast(0.01f)) })
            b.addView(bar)
            root.addView(b)
        }

        // آزمون بعدی
        Programs.next(this)?.let { (e, d) ->
            val col = Programs.COLORS[e.program]
            val hero = box(grad(col, darken(col)), 20)
            hero.addView(tv("📝 آزمون بعدی تو", 13f, 0xCCFFFFFF.toInt()))
            hero.addView(tv(when (d) { 0L -> "امروزه! 🏁"; 1L -> "فردا! 🔥"; else -> "${Programs.fa(d)} روز مونده" }, 30f, Color.WHITE, true))
            hero.addView(tv("${Programs.ICONS[e.program]} ${Programs.NAMES[e.program]} · ${e.label} (${Programs.dayName(e.date)})", 15f, Color.WHITE, true))
            hero.addView(tv(e.title, 13f, 0xDDFFFFFF.toInt()))
            hero.addView(tv(prep(d), 13f, 0xFFFFE082.toInt()).apply { setPadding(0, dp(8), 0, 0) })
            root.addView(hero)
        }

        // تب‌ها
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) }
        }
        for (i in 0..2) {
            val sel = i == tab
            row.addView(TextView(this).apply {
                text = "${Programs.ICONS[i]}\n${Programs.NAMES[i]}"; textSize = 13f; gravity = Gravity.CENTER
                setTextColor(if (sel) Color.WHITE else 0xFFB0B8D9.toInt()); typeface = Typeface.DEFAULT_BOLD
                setPadding(dp(4), dp(10), dp(4), dp(10))
                background = bg(if (sel) Programs.COLORS[i] else CARD, 16)
                layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = dp(4); marginEnd = dp(4) }
                setOnClickListener { tab = i; render() }
            })
        }
        root.addView(row)
        root.addView(CheckBox(this).apply {
            text = "یادآوری این برنامه در ویجت و نوتیفیکیشن"; setTextColor(0xFFDDE3FF.toInt()); textSize = 13f
            isChecked = Store.programOn(this@MainActivity, tab)
            setOnCheckedChangeListener { _, on ->
                Store.setProgram(this@MainActivity, tab, on); StudyWidget.refresh(this@MainActivity)
            }
        })
        root.addView(tv(Programs.INFO[tab], 12f, 0xFF9AA5D6.toInt()).apply { setPadding(dp(4), 0, dp(4), dp(12)) })

        // لیست آزمون‌ها
        val list = Programs.upcoming(tab)
        if (list.isEmpty()) root.addView(tv("آزمونی باقی نمونده 🎉", 15f).apply { setPadding(0, dp(16), 0, 0) })
        list.forEachIndexed { idx, e ->
            val key = "${e.program}-${e.date}"
            if (idx == 0 && autoOpened.add(tab)) open.add(key)
            root.addView(examCard(e, key))
        }
    }

    private fun examCard(e: Exam, key: String): View {
        val col = Programs.COLORS[e.program]
        val d = Programs.daysLeft(e)
        val card = box(bg(CARD, 20), 14)
        val top = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val badge = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; background = bg(col, 14)
            setPadding(dp(10), dp(8), dp(10), dp(8)); minimumWidth = dp(64)
        }
        val parts = e.label.split(" ")
        badge.addView(tv(parts[0], 20f, Color.WHITE, true).apply { textAlignment = View.TEXT_ALIGNMENT_CENTER })
        badge.addView(tv(parts.drop(1).joinToString(" "), 12f, Color.WHITE).apply { textAlignment = View.TEXT_ALIGNMENT_CENTER })
        val mid = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        mid.addView(tv(e.title, 15f, Color.WHITE, true))
        mid.addView(tv("${Programs.dayName(e.date)} · ${Programs.when_(d)}", 12f, lighten(col)))
        val arrow = tv("▼", 14f, 0xFFB0B8D9.toInt())
        top.addView(badge)
        top.addView(mid, LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = dp(12); marginEnd = dp(8) })
        top.addView(arrow)
        card.addView(top)

        val details = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(0, dp(12), 0, 0) }
        e.items.forEach { (s, content) ->
            val r = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; background = bg(0x14FFFFFF, 12)
                setPadding(dp(10), dp(8), dp(10), dp(8))
                layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(6) }
            }
            r.addView(tv("${Programs.icon(s)} $s", 13f, lighten(col), true))
            r.addView(tv(content, 13f, 0xFFE8ECFF.toInt()).apply { setLineSpacing(0f, 1.15f) })
            details.addView(r)
        }
        if (e.note.isNotEmpty()) details.addView(tv("ℹ️ ${e.note}", 12f, 0xFF9AA5D6.toInt()).apply { setPadding(dp(4), dp(4), dp(4), 0) })
        val isOpen = key in open
        details.visibility = if (isOpen) View.VISIBLE else View.GONE
        arrow.text = if (isOpen) "▲" else "▼"
        card.addView(details)
        card.setOnClickListener {
            if (key in open) { open.remove(key); details.visibility = View.GONE; arrow.text = "▼" }
            else { open.add(key); details.visibility = View.VISIBLE; arrow.text = "▲" }
        }
        return card
    }
}
