package com.example.data

import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

object BrasiliaTime {
    private val tz: TimeZone = TimeZone.getTimeZone("America/Sao_Paulo")

    private fun calendar(nowMs: Long = System.currentTimeMillis()): Calendar =
        Calendar.getInstance(tz, Locale.ROOT).apply {
            timeInMillis = nowMs
            minimalDaysInFirstWeek = 4
            firstDayOfWeek = Calendar.MONDAY
        }

    fun getDateString(nowMs: Long = System.currentTimeMillis()): String {
        val c = calendar(nowMs)
        val y = c.get(Calendar.YEAR)
        val m = c.get(Calendar.MONTH) + 1
        val d = c.get(Calendar.DAY_OF_MONTH)
        return String.format(Locale.ROOT, "%04d-%02d-%02d", y, m, d)
    }

    fun getReadableDate(dateStr: String): String {
        val parts = dateStr.split("-")
        return if (parts.size == 3) "${parts[2]}/${parts[1]}/${parts[0]}" else dateStr
    }

    fun getClockString(nowMs: Long = System.currentTimeMillis()): String {
        val c = calendar(nowMs)
        val h = c.get(Calendar.HOUR_OF_DAY)
        val m = c.get(Calendar.MINUTE)
        val s = c.get(Calendar.SECOND)
        return String.format(Locale.ROOT, "%02d:%02d:%02d", h, m, s)
    }

    fun getWeekKey(nowMs: Long = System.currentTimeMillis()): String {
        val c = calendar(nowMs)
        val year = if (c.isWeekDateSupported) c.weekYear else c.get(Calendar.YEAR)
        val week = c.get(Calendar.WEEK_OF_YEAR)
        return String.format(Locale.ROOT, "%04d-W%02d", year, week)
    }

    fun getSecondsUntilMidnight(nowMs: Long = System.currentTimeMillis()): Int {
        val c = calendar(nowMs)
        val elapsed = c.get(Calendar.HOUR_OF_DAY) * 3600 +
            c.get(Calendar.MINUTE) * 60 +
            c.get(Calendar.SECOND)
        return if (elapsed == 0) 0 else (86400 - elapsed).coerceAtLeast(0)
    }

    fun formatCountdown(totalSeconds: Int): String {
        val safe = totalSeconds.coerceAtLeast(0)
        val h = safe / 3600
        val m = (safe % 3600) / 60
        val s = safe % 60
        return String.format(Locale.ROOT, "%02d:%02d:%02d", h, m, s)
    }

    fun getDaySeed(dateStr: String): Int = dateStr.fold(0) { acc, ch -> (acc * 31 + ch.code) and 0x7FFFFFFF }
}
