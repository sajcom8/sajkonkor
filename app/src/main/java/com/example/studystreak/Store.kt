package com.example.studystreak

import android.content.Context
import java.time.LocalDate

object Store {
    private fun p(c: Context) = c.getSharedPreferences("study", Context.MODE_PRIVATE)
    fun days(c: Context): Set<String> = p(c).getStringSet("days", emptySet()) ?: emptySet()
    fun isDone(c: Context, d: LocalDate = LocalDate.now()) = days(c).contains(d.toString())

    fun markDone(c: Context) {
        val s = days(c).toMutableSet(); s.add(LocalDate.now().toString())
        p(c).edit().putStringSet("days", s).apply()
    }

    /** تعداد روزهای پشت‌سرهم. تا آخر امروز، زنجیره‌ی دیروز هنوز زنده است. */
    fun streak(c: Context): Int {
        val s = days(c)
        var d = LocalDate.now()
        if (!s.contains(d.toString())) d = d.minusDays(1)
        var n = 0
        while (s.contains(d.toString())) { n++; d = d.minusDays(1) }
        return n
    }

    fun message(c: Context): String = Messages.pick(c)

    fun programOn(c: Context, prog: Int) = p(c).getBoolean("prog$prog", true)
    fun setProgram(c: Context, prog: Int, on: Boolean) = p(c).edit().putBoolean("prog$prog", on).apply()
    fun lastExamKey(c: Context): String = p(c).getString("lastExam", "") ?: ""
    fun setLastExamKey(c: Context, k: String) = p(c).edit().putString("lastExam", k).apply()
}
