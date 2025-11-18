package com.example.dailyzen

import android.content.Context
import androidx.work.*

class HabitReminderWorker(ctx: Context, params: WorkerParameters) : Worker(ctx, params) {

    override fun doWork(): Result {
        val ctx = applicationContext
        if (!Prefs.habitReminderEnabled(ctx)) return Result.success()

        // How many habit units remain?
        Prefs.ensureTodayProgress(ctx)
        val habits = Prefs.loadHabits(ctx)
        var total = 0
        var done  = 0
        for (h in habits) {
            total += h.targetPerDay
            done  += h.completed.coerceAtMost(h.targetPerDay)
        }
        val remaining = (total - done).coerceAtLeast(0)

        NotificationUtils.notifyHabitReminder(ctx, remaining)
        return Result.success()
    }

    companion object {
        // keep your existing scheduleNext() daily-at-time implementation;
        // call this worker there.
        fun scheduleNext(ctx: Context, hour: Int, minute: Int) {
            // Your existing exact time scheduling (AlarmManager or WorkManager + initial delay).
            // ... keep as-is ...
        }
        fun cancel(ctx: Context) {
            // ... keep as-is ...
        }
    }
}
