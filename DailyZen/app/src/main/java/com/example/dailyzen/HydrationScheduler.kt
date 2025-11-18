package com.example.dailyzen

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.SystemClock

object HydrationScheduler {
    private const val REQ_CODE = 4455

    fun schedule(ctx: Context, minutes: Int) {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = pending(ctx, minutes)
        val triggerAt = SystemClock.elapsedRealtime() + minutes * 60_000L
        am.setExactAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, triggerAt, pi)
        Prefs.setHydrationEnabled(ctx, true)
    }

    fun cancel(ctx: Context) {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        am.cancel(pending(ctx, 0))
        Prefs.setHydrationEnabled(ctx, false)
    }

    private fun pending(ctx: Context, minutes: Int): PendingIntent {
        val i = Intent(ctx, HydrationReceiver::class.java).putExtra("minutes", minutes)
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        return PendingIntent.getBroadcast(ctx, REQ_CODE, i, flags)
    }
}

private fun Prefs.setHydrationEnabled(ctx: android.content.Context, bool: Boolean) {}
