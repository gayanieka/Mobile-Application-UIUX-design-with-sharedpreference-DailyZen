package com.example.dailyzen

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.max

object Prefs {
    private const val PREFS = "wellness_prefs"

    // ------------------- Auth / Onboarding -------------------
    private const val KEY_SEEN_ONBOARDING = "seen_onboarding"
    private const val KEY_IS_LOGGED_IN    = "is_logged_in"
    private const val KEY_NAME            = "name"
    private const val KEY_EMAIL           = "email"

    // ------------------- Theme / Widget -------------------
    private const val KEY_DARK_MODE   = "dark_mode"
    private const val KEY_WIDGET      = "widget_enabled"

    // ------------------- Hydration (tracking + reminder) -------------------
    private const val KEY_WATER_TARGET_ML  = "water_target_ml"
    private const val KEY_WATER_TODAY_ML   = "water_today_ml"
    private const val KEY_WATER_TODAY_DATE = "water_today_date"
    private const val KEY_HYDRATE_MIN      = "hydrate_minutes"
    private const val KEY_REMINDER_ENABLED = "reminder_enabled"

    // ------------------- Steps (Sensor + History) -------------------
    private const val KEY_STEP_GOAL     = "step_goal"
    private const val KEY_STEP_DAY      = "step_day"        // yyyy-MM-dd
    private const val KEY_STEP_BASE_RAW = "step_base_raw"   // device lifetime baseline at start of day
    private const val KEY_STEPS_TODAY   = "steps_today"
    private const val KEY_STEPS_JSON    = "steps_json"      // history for charts
    private const val KEY_STEPS_TARGET  = "steps_target"    // legacy alias; keep synced with step_goal

    // ------------------- Meals / Eating -------------------
    private const val KEY_MEALS_JSON = "meals_json"
    private const val KEY_CAL_TARGET = "calories_target"

    // ------------------- Habits / Moods -------------------
    private const val KEY_HABITS_JSON        = "habits_json"
    private const val KEY_LAST_PROGRESS_DATE = "last_progress_date"
    private const val KEY_MOODS_JSON         = "moods_json"

    // ------------------- Habit reminder -------------------
    private const val KEY_HABIT_REMINDER_ENABLED = "habit_reminder_enabled"
    private const val KEY_HABIT_REMINDER_HOUR    = "habit_reminder_hour"
    private const val KEY_HABIT_REMINDER_MIN     = "habit_reminder_min"

    private fun sp(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    // =========================================================
    // Auth / Onboarding
    // =========================================================
    fun seenOnboarding(ctx: Context) = sp(ctx).getBoolean(KEY_SEEN_ONBOARDING, false)
    fun setSeenOnboarding(ctx: Context, v: Boolean) = sp(ctx).edit().putBoolean(KEY_SEEN_ONBOARDING, v).apply()

    fun isLoggedIn(ctx: Context) = sp(ctx).getBoolean(KEY_IS_LOGGED_IN, false)
    fun login(ctx: Context, name: String, email: String) {
        sp(ctx).edit()
            .putBoolean(KEY_IS_LOGGED_IN, true)
            .putString(KEY_NAME, name)
            .putString(KEY_EMAIL, email)
            .apply()
    }
    fun logout(ctx: Context) = sp(ctx).edit().putBoolean(KEY_IS_LOGGED_IN, false).apply()
    fun userName(ctx: Context) = sp(ctx).getString(KEY_NAME, "User") ?: "User"
    fun userEmail(ctx: Context) = sp(ctx).getString(KEY_EMAIL, "") ?: ""

    // =========================================================
    // Theme / Widget
    // =========================================================
    fun darkMode(ctx: Context) = sp(ctx).getBoolean(KEY_DARK_MODE, false)
    fun setDarkMode(ctx: Context, enabled: Boolean) = sp(ctx).edit().putBoolean(KEY_DARK_MODE, enabled).apply()

    fun widgetEnabled(ctx: Context) = sp(ctx).getBoolean(KEY_WIDGET, false)
    fun setWidgetEnabled(ctx: Context, enabled: Boolean) = sp(ctx).edit().putBoolean(KEY_WIDGET, enabled).apply()

    // =========================================================
    // Hydration
    // =========================================================
    fun waterTargetMl(ctx: Context) = sp(ctx).getInt(KEY_WATER_TARGET_ML, 2000)
    fun setWaterTargetMl(ctx: Context, ml: Int) = sp(ctx).edit().putInt(KEY_WATER_TARGET_ML, ml.coerceAtLeast(0)).apply()

    fun waterTodayMl(ctx: Context): Int {
        ensureWaterDay(ctx)
        return sp(ctx).getInt(KEY_WATER_TODAY_ML, 0)
    }
    fun addWaterMl(ctx: Context, delta: Int) {
        ensureWaterDay(ctx)
        val cur = sp(ctx).getInt(KEY_WATER_TODAY_ML, 0)
        sp(ctx).edit().putInt(KEY_WATER_TODAY_ML, (cur + delta).coerceAtLeast(0)).apply()
    }
    fun resetTodayWater(ctx: Context) {
        ensureWaterDay(ctx)
        sp(ctx).edit().putInt(KEY_WATER_TODAY_ML, 0).apply()
    }
    private fun ensureWaterDay(ctx: Context) {
        val today = todayKey()
        val last  = sp(ctx).getString(KEY_WATER_TODAY_DATE, null)
        if (last != today) {
            sp(ctx).edit()
                .putString(KEY_WATER_TODAY_DATE, today)
                .putInt(KEY_WATER_TODAY_ML, 0)
                .apply()
        }
    }

    fun setHydration(ctx: Context, minutes: Int, enabled: Boolean) {
        sp(ctx).edit()
            .putInt(KEY_HYDRATE_MIN, minutes)
            .putBoolean(KEY_REMINDER_ENABLED, enabled)
            .apply()
    }
    fun hydrationMinutes(ctx: Context) = sp(ctx).getInt(KEY_HYDRATE_MIN, 1)
    fun hydrationEnabled(ctx: Context) = sp(ctx).getBoolean(KEY_REMINDER_ENABLED, false)

    // =========================================================
    // Steps (Sensor + History)
    // =========================================================
    fun stepGoal(ctx: Context): Int = sp(ctx).getInt(KEY_STEP_GOAL, sp(ctx).getInt(KEY_STEPS_TARGET, 8000))
    fun setStepGoal(ctx: Context, goal: Int) {
        val g = max(goal, 1000)
        sp(ctx).edit()
            .putInt(KEY_STEP_GOAL, g)
            .putInt(KEY_STEPS_TARGET, g) // keep legacy in sync
            .apply()
    }

    fun stepDay(ctx: Context): String = sp(ctx).getString(KEY_STEP_DAY, "") ?: ""
    fun setStepDay(ctx: Context, dayKey: String) {
        sp(ctx).edit()
            .putString(KEY_STEP_DAY, dayKey)
            .putLong(KEY_STEP_BASE_RAW, 0L) // reset baseline for new day
            .apply()
    }

    fun stepBaseRaw(ctx: Context): Long = sp(ctx).getLong(KEY_STEP_BASE_RAW, 0L)
    fun setStepBaseRaw(ctx: Context, raw: Long) = sp(ctx).edit().putLong(KEY_STEP_BASE_RAW, raw).apply()

    fun stepsToday(ctx: Context): Int = sp(ctx).getInt(KEY_STEPS_TODAY, 0)
    fun setStepsToday(ctx: Context, steps: Int) = sp(ctx).edit().putInt(KEY_STEPS_TODAY, steps.coerceAtLeast(0)).apply()

    data class StepEntry(val dateKey: String, val steps: Int)

    fun stepsTarget(ctx: Context): Int = stepGoal(ctx)
    fun setStepsTarget(ctx: Context, target: Int) = setStepGoal(ctx, target)

    fun loadSteps(ctx: Context): MutableList<StepEntry> {
        val arr = JSONArray(sp(ctx).getString(KEY_STEPS_JSON, "[]") ?: "[]")
        val list = mutableListOf<StepEntry>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            list.add(StepEntry(o.optString("dateKey"), o.optInt("steps", 0)))
        }
        return list
    }

    fun saveSteps(ctx: Context, list: List<StepEntry>) {
        val arr = JSONArray()
        list.forEach {
            arr.put(JSONObject().apply {
                put("dateKey", it.dateKey)
                put("steps", it.steps)
            })
        }
        sp(ctx).edit().putString(KEY_STEPS_JSON, arr.toString()).apply()
    }

    /** Manual add for StepsFragment demo/history (separate from sensor-based today). */
    fun addSteps(ctx: Context, delta: Int) {
        val list = loadSteps(ctx)
        val today = todayKey()
        val updated = if (list.any { it.dateKey == today }) {
            list.map { if (it.dateKey == today) it.copy(steps = (it.steps + delta).coerceAtLeast(0)) else it }
        } else {
            list + StepEntry(today, delta.coerceAtLeast(0))
        }
        saveSteps(ctx, updated)
    }

    /** Returns pairs (yyyy-MM-dd, steps) for last N days including today. */
    fun stepsLastNDays(ctx: Context, n: Int): List<Pair<String, Int>> {
        val all = loadSteps(ctx)
        val cal = Calendar.getInstance()
        val out = ArrayList<Pair<String, Int>>(n)
        for (i in n - 1 downTo 0) {
            cal.timeInMillis = System.currentTimeMillis()
            cal.add(Calendar.DAY_OF_YEAR, -i)
            val key = dayKey(cal)
            val steps = all.find { it.dateKey == key }?.steps ?: 0
            out += key to steps
        }
        return out
    }

    // =========================================================
    // Habits
    // =========================================================
    data class Habit(var name: String, var targetPerDay: Int, var completed: Int = 0)

    fun loadHabits(ctx: Context): MutableList<Habit> {
        val arr = JSONArray(sp(ctx).getString(KEY_HABITS_JSON, "[]") ?: "[]")
        val list = mutableListOf<Habit>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            list.add(Habit(o.optString("name"), o.optInt("targetPerDay", 1), o.optInt("completed", 0)))
        }
        return list
    }

    fun saveHabits(ctx: Context, list: List<Habit>) {
        val arr = JSONArray()
        list.forEach {
            arr.put(JSONObject().apply {
                put("name", it.name)
                put("targetPerDay", it.targetPerDay)
                put("completed", it.completed)
            })
        }
        sp(ctx).edit().putString(KEY_HABITS_JSON, arr.toString()).apply()
    }

    /** Reset daily habit progress when the date changes. */
    fun ensureTodayProgress(ctx: Context) {
        val today = todayKey()
        val last = sp(ctx).getString(KEY_LAST_PROGRESS_DATE, null)
        if (last == today) return
        val habits = loadHabits(ctx).onEach { it.completed = 0 }
        saveHabits(ctx, habits)
        sp(ctx).edit().putString(KEY_LAST_PROGRESS_DATE, today).apply()
    }

    // =========================================================
    // Habit reminder prefs
    // =========================================================
    fun setHabitReminderEnabled(ctx: Context, enabled: Boolean) =
        sp(ctx).edit().putBoolean(KEY_HABIT_REMINDER_ENABLED, enabled).apply()
    fun habitReminderEnabled(ctx: Context) = sp(ctx).getBoolean(KEY_HABIT_REMINDER_ENABLED, true)

    fun setHabitReminderTime(ctx: Context, hour24: Int, minute: Int) {
        sp(ctx).edit()
            .putInt(KEY_HABIT_REMINDER_HOUR, hour24)
            .putInt(KEY_HABIT_REMINDER_MIN, minute)
            .apply()
    }
    fun habitReminderTime(ctx: Context): Pair<Int, Int> {
        val h = sp(ctx).getInt(KEY_HABIT_REMINDER_HOUR, 0)
        val m = sp(ctx).getInt(KEY_HABIT_REMINDER_MIN, 5)
        return h to m
    }

    // =========================================================
    // Moods
    // =========================================================
    data class MoodEntry(val emoji: String, val timestamp: Long)

    fun loadMoods(ctx: Context): MutableList<MoodEntry> {
        val arr = JSONArray(sp(ctx).getString(KEY_MOODS_JSON, "[]") ?: "[]")
        val list = mutableListOf<MoodEntry>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            list.add(MoodEntry(o.optString("emoji"), o.optLong("timestamp")))
        }
        return list
    }

    fun saveMoods(ctx: Context, list: List<MoodEntry>) {
        val arr = JSONArray()
        list.forEach {
            arr.put(JSONObject().apply {
                put("emoji", it.emoji)
                put("timestamp", it.timestamp)
            })
        }
        sp(ctx).edit().putString(KEY_MOODS_JSON, arr.toString()).apply()
    }

    // =========================================================
    // Meals / Eating
    // =========================================================
    data class MealEntry(val type: String, val calories: Int, val timestamp: Long)

    fun addMeal(ctx: Context, type: String, calories: Int = 0, ts: Long = System.currentTimeMillis()) {
        val list = loadMeals(ctx)
        list.add(MealEntry(type, calories.coerceAtLeast(0), ts))
        saveMeals(ctx, list)
    }

    fun loadMeals(ctx: Context): MutableList<MealEntry> {
        val arr = JSONArray(sp(ctx).getString(KEY_MEALS_JSON, "[]") ?: "[]")
        val out = mutableListOf<MealEntry>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            out += MealEntry(o.optString("type"), o.optInt("calories", 0), o.optLong("timestamp", 0L))
        }
        return out
    }

    fun saveMeals(ctx: Context, list: List<MealEntry>) {
        val arr = JSONArray()
        list.forEach {
            arr.put(JSONObject().apply {
                put("type", it.type)
                put("calories", it.calories)
                put("timestamp", it.timestamp)
            })
        }
        sp(ctx).edit().putString(KEY_MEALS_JSON, arr.toString()).apply()
    }

    fun caloriesTarget(ctx: Context) = sp(ctx).getInt(KEY_CAL_TARGET, 2000)
    fun setCaloriesTarget(ctx: Context, kcal: Int) =
        sp(ctx).edit().putInt(KEY_CAL_TARGET, kcal.coerceAtLeast(0)).apply()

    /** Sum of today’s calories across all meals. */
    fun todayCalories(ctx: Context): Int {
        val (start, end) = todayBounds()
        return loadMeals(ctx).filter { it.timestamp in start..end }.sumOf { it.calories }
    }

    /** For HomeFragment quick counts (by type, today). */
    fun eatEnsureToday(ctx: Context) { /* day rollover handled via timestamps */ }
    fun eatResetToday(ctx: Context) {
        val (start, end) = todayBounds()
        val rest = loadMeals(ctx).filterNot { it.timestamp in start..end }
        saveMeals(ctx, rest)
    }
    fun eatHealthy(ctx: Context): Int = eatCountByTypeToday(ctx, "Healthy")
    fun eatNeutral(ctx: Context): Int = eatCountByTypeToday(ctx, "Neutral")
    fun eatTreat(ctx: Context): Int   = eatCountByTypeToday(ctx, "Treat")
    private fun eatCountByTypeToday(ctx: Context, type: String): Int {
        val (start, end) = todayBounds()
        return loadMeals(ctx).count { it.timestamp in start..end && it.type.equals(type, true) }
    }

    // =========================================================
    // Date helpers
    // =========================================================
    fun todayKey(): String = dayKey(Calendar.getInstance())
    private fun dayKey(cal: Calendar): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(cal.time)

    private fun todayBounds(): Pair<Long, Long> {
        val c = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val start = c.timeInMillis
        c.add(Calendar.DAY_OF_YEAR, 1)
        return start to (c.timeInMillis - 1)
    }

    // =========================================================
    // ===== Export / Import (clipboard JSON)  =================
    // =========================================================

    /** Export ALL SharedPreferences to clipboard as compact JSON. */
    fun exportAllToClipboard(ctx: Context): Boolean {
        return runCatching {
            val json = exportAll(ctx)
            val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(ClipData.newPlainText("DailyZen Backup", json))
            true
        }.getOrElse { false }
    }

    /** Import ALL SharedPreferences from clipboard JSON. */
    fun importAllFromClipboard(ctx: Context): Boolean {
        val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val text = cm.primaryClip?.getItemAt(0)?.coerceToText(ctx)?.toString()?.trim().orEmpty()
        if (text.isEmpty()) return false
        return runCatching {
            importAll(ctx, text)
            true
        }.getOrElse { false }
    }

    /** Export SharedPreferences -> JSON string. */
    fun exportAll(ctx: Context): String {
        val all = sp(ctx).all
        val root = JSONObject()
        all.forEach { (k, v) ->
            when (v) {
                is Boolean, is Int, is Long, is Double, is String -> root.put(k, v)
                is Set<*> -> {
                    val arr = JSONArray()
                    v.forEach { arr.put(it) }
                    root.put(k, arr)
                }
                else -> root.put(k, v?.toString() ?: JSONObject.NULL)
            }
        }
        return root.toString()
    }

    /** Import JSON -> SharedPreferences (overwrites existing keys). */
    fun importAll(ctx: Context, json: String) {
        val obj = JSONObject(json)
        val e = sp(ctx).edit()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            val v = obj.get(k)
            when (v) {
                is Boolean -> e.putBoolean(k, v)
                is Int -> e.putInt(k, v)
                is Long -> e.putLong(k, v)
                is Double -> {
                    // SharedPreferences has no Double; store as String to preserve exact value
                    e.putString(k, v.toString())
                }
                is String -> e.putString(k, v)
                is JSONArray -> {
                    // restore arrays as Set<String>
                    val set = mutableSetOf<String>()
                    for (i in 0 until v.length()) set += v.optString(i)
                    e.putStringSet(k, set)
                }
                JSONObject.NULL -> e.remove(k)
                else -> e.putString(k, v.toString())
            }
        }
        e.apply()
    }
}
