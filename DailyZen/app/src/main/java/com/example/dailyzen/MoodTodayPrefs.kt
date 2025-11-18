package com.example.dailyzen

import android.content.Context
import java.text.SimpleDateFormat
import java.util.*

/**
 * Self-contained "today" counter for mood logs.
 * - Does NOT delete historical logs.
 * - Resets automatically when the day changes.
 */
object MoodTodayPrefs {
    private const val FILE = "mood_today_prefs"
    private const val KEY_DATE = "mood_today_date"
    private const val KEY_COUNT = "mood_today_count"

    private fun sp(ctx: Context) =
        ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    private fun todayKey(): String =
        SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(Date())

    private fun ensureToday(ctx: Context) {
        val s = sp(ctx)
        val today = todayKey()
        val saved = s.getString(KEY_DATE, null)
        if (saved != today) {
            s.edit()
                .putString(KEY_DATE, today)
                .putInt(KEY_COUNT, 0)
                .apply()
        }
    }

    /** Get today's count (auto-resets if new day). */
    fun get(ctx: Context): Int {
        ensureToday(ctx)
        return sp(ctx).getInt(KEY_COUNT, 0)
    }

    /** Increment today's count (auto-resets if new day). */
    fun inc(ctx: Context) {
        ensureToday(ctx)
        val s = sp(ctx)
        val v = s.getInt(KEY_COUNT, 0) + 1
        s.edit().putInt(KEY_COUNT, v).apply()
    }

    /** Optional: set to specific value (kept for completeness). */
    fun set(ctx: Context, value: Int) {
        ensureToday(ctx)
        sp(ctx).edit().putInt(KEY_COUNT, value).apply()
    }
}
