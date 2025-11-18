package com.example.dailyzen

import android.content.Context
import androidx.work.*
import java.util.concurrent.TimeUnit

class HydrationWorker(ctx: Context, params: WorkerParameters) : Worker(ctx, params) {

    override fun doWork(): Result {
        val ctx = applicationContext

        // Respect Prefs enable toggle
        val enabled = Prefs.hydrationEnabled(ctx) // if you store toggle; else assume enabled when scheduled
        val intervalMin = Prefs.hydrationMinutes(ctx)
        if (!enabled || intervalMin <= 0) return Result.success()

        // Read current numbers to build a meaningful nudge
        val sp = ctx.getSharedPreferences("hydration_prefs", Context.MODE_PRIVATE)
        HydrationDayKeys.rolloverIfNewDay(sp) // ensure correct bucket
        val goal = sp.getInt("goal_ml", 2000)
        val today = sp.getInt("today_intake_ml", 0)
        val remaining = (goal - today).coerceAtLeast(0)

        if (remaining > 0) {
            NotificationUtils.notifyHydrationReminder(ctx, remaining)
        } else {
            // Already met
        }


        return Result.success()
    }

    companion object {
        fun schedule(ctx: Context, everyMinutes: Long) {
            val req = PeriodicWorkRequestBuilder<HydrationWorker>(everyMinutes, TimeUnit.MINUTES)
                .addTag("hydration_periodic")
                .setConstraints(
                    Constraints.Builder()
                        .setRequiresBatteryNotLow(false)
                        .setRequiresCharging(false)
                        .build()
                )
                .build()

            WorkManager.getInstance(ctx).enqueueUniquePeriodicWork(
                "hydration_periodic",
                ExistingPeriodicWorkPolicy.UPDATE,
                req
            )
        }

        fun scheduleOneTime(ctx: Context, delayMinutes: Long) {
            val req = OneTimeWorkRequestBuilder<HydrationWorker>()
                .setInitialDelay(delayMinutes, TimeUnit.MINUTES)
                .addTag("hydration_one_time")
                .build()
            WorkManager.getInstance(ctx).enqueue(req)
        }

        fun cancel(ctx: Context) {
            WorkManager.getInstance(ctx).cancelAllWorkByTag("hydration_periodic")
            WorkManager.getInstance(ctx).cancelAllWorkByTag("hydration_one_time")
        }
    }
}

// Small day helper to share with receiver
object HydrationDayKeys {
    fun todayKey(): String = java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.getDefault())
        .format(java.util.Date())

    fun rolloverIfNewDay(sp: android.content.SharedPreferences) {
        val TODAY = todayKey()
        val saved = sp.getString("today_yyyymmdd", null)
        if (saved != TODAY) {
            sp.edit()
                .putString("today_yyyymmdd", TODAY)
                .putInt("today_intake_ml", 0)
                .remove("last_celebration_date")
                .apply()
        }
    }
}
