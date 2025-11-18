package com.example.dailyzen

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class HydrationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // Show the notification
        NotificationUtils.showHydration(context.applicationContext)

        // Reschedule the next reminder
        val minutes = intent.getIntExtra("minutes", 60)
        HydrationScheduler.schedule(context.applicationContext, minutes)
    }
}

private fun NotificationUtils.showHydration(applicationContext: android.content.Context) {}
