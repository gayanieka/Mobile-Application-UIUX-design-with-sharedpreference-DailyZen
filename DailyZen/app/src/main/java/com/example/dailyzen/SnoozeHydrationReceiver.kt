package com.example.dailyzen

import android.app.PendingIntent
import android.content.Context
import android.content.Intent

object PendingIntentCompat {
    fun broadcast(ctx: Context, requestCode: Int, intent: Intent): PendingIntent =
        PendingIntent.getBroadcast(
            ctx, requestCode, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
}

class SnoozeHydrationReceiver(icon: Any, title: String, intent: Any) {

}
