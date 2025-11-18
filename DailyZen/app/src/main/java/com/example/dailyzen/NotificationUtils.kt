package com.example.dailyzen

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Color
import android.os.Build
import androidx.annotation.RequiresPermission
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

object NotificationUtils {

    // Channels
    const val CH_REMINDERS = "reminders"
    const val CH_GOALS     = "goals"

    // IDs (stable ints per type so new posts replace or group nicely)
    private const val ID_HYDRATION_REMINDER = 1001
    private const val ID_HYDRATION_GOAL     = 1002
    private const val ID_HABIT_REMINDER     = 2001

    fun ensureChannels(ctx: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val reminders = NotificationChannel(
                CH_REMINDERS,
                "Reminders",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Time-based nudges for hydration and habits"
                enableVibration(true)
                enableLights(true)
                lightColor = Color.CYAN
            }
            val goals = NotificationChannel(
                CH_GOALS,
                "Goal Achievements",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Celebrations when you hit goals"
                enableVibration(true)
                enableLights(true)
                lightColor = Color.YELLOW
            }

            val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(reminders)
            nm.createNotificationChannel(goals)
        }
    }

    // Open app when tapped
    private fun contentIntent(ctx: Context): PendingIntent {
        val i = Intent(ctx, HomeActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            ctx, 0, i,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    // --- HYDRATION ---

    @RequiresPermission(Manifest.permission.POST_NOTIFICATIONS)
    fun notifyHydrationReminder(ctx: Context, remainingMl: Int) {
        ensureChannels(ctx)
        val title = "Hydration reminder"
        val text  = if (remainingMl > 0)
            "You have $remainingMl ml left to reach today’s goal."
        else
            "A small sip keeps momentum 🌊"

        val n = NotificationCompat.Builder(ctx, CH_REMINDERS)
            .setSmallIcon(R.drawable.ic_water)            // provide this drawable
            .setLargeIcon(BitmapFactory.decodeResource(ctx.resources, R.drawable.logo))
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(contentIntent(ctx))
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(ctx).notify(ID_HYDRATION_REMINDER, n)
    }

    @RequiresPermission(Manifest.permission.POST_NOTIFICATIONS)
    fun notifyHydrationGoalReached(ctx: Context, goalMl: Int) {
        ensureChannels(ctx)
        val title = "Hydration goal reached 🎉"
        val text  = "Great job hitting $goalMl ml today!"

        val n = NotificationCompat.Builder(ctx, CH_GOALS)
            .setSmallIcon(R.drawable.ic_trophy)
            .setLargeIcon(BitmapFactory.decodeResource(ctx.resources, R.drawable.logo))
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(contentIntent(ctx))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        NotificationManagerCompat.from(ctx).notify(ID_HYDRATION_GOAL, n)
    }

    // --- HABITS ---

    // Helper: compute remaining safely
    fun calcRemainingHabits(totalTargets: Int, completed: Int): Int {
        return (totalTargets - completed).coerceAtLeast(0)
    }

    @RequiresPermission(Manifest.permission.POST_NOTIFICATIONS)
    fun notifyHabitReminder(ctx: Context, remaining: Int) {
        ensureChannels(ctx)

        // Be robust to 0 or negative inputs
        val remainingSafe = remaining.coerceAtLeast(0)

        val title = "Daily habits"
        val text = if (remainingSafe <= 0) {
            "All habits done. Nice!"
        } else {
            "You have $remainingSafe habit target(s) left today."
        }

        val n = NotificationCompat.Builder(ctx, CH_REMINDERS)
            .setSmallIcon(R.drawable.ic_habit) // must exist
            .setLargeIcon(BitmapFactory.decodeResource(ctx.resources, R.drawable.logo))
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(contentIntent(ctx))
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .build()

        NotificationManagerCompat.from(ctx).notify(ID_HABIT_REMINDER, n)
    }
}
