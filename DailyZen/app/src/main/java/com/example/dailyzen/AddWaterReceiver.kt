package com.example.dailyzen

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.edit

class AddWaterReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val addMl = intent.getIntExtra("ml", 200).coerceAtLeast(1)
        // SharedPreferences keys as HydrationFragment
        val sp = ctx.getSharedPreferences("hydration_prefs", Context.MODE_PRIVATE)
        val current = sp.getInt("today_intake_ml", 0)
        sp.edit { putInt("today_intake_ml", current + addMl) }

        // If goal reached
        val goal = sp.getInt("goal_ml", 2000)
        if (current + addMl >= goal) {
            NotificationUtils.notifyHydrationGoalReached(ctx, goal)
            //celebration to avoid duplicates
            ctx.getSharedPreferences("hydration_prefs", Context.MODE_PRIVATE)
                .edit { putString("last_celebration_date", HydrationDayKeys.todayKey()) }
        }
    }

    companion object {
        fun pi(ctx: Context, ml: Int) =
            PendingIntentCompat.broadcast(
                ctx,
                requestCode = 501 + ml, // stable-ish
                Intent(ctx, AddWaterReceiver::class.java).putExtra("ml", ml)
            )
    }
}
