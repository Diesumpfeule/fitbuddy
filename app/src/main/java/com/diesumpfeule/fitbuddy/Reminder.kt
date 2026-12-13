package com.diesumpfeule.fitbuddy

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import java.time.LocalDateTime
import java.time.ZoneId

private const val CHANNEL = "training"

private fun pending(ctx: Context) = PendingIntent.getBroadcast(
    ctx, 1, Intent(ctx, ReminderReceiver::class.java),
    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
)

/** Schedules the next daily reminder (inexact, no special permission needed). */
fun scheduleReminder(ctx: Context) {
    val s = Store(ctx)
    val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    am.cancel(pending(ctx))
    if (!s.reminderEnabled) return
    var t = LocalDateTime.now().withHour(s.reminderHour).withMinute(s.reminderMinute).withSecond(0).withNano(0)
    if (!t.isAfter(LocalDateTime.now())) t = t.plusDays(1)
    val ms = t.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, pending(ctx))
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val day = PLAN[LocalDateTime.now().dayOfWeek.value - 1]
        if (day.kind != Kind.REST) {
            val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(NotificationChannel(CHANNEL, "Training", NotificationManager.IMPORTANCE_DEFAULT))
            val open = PendingIntent.getActivity(
                ctx, 0, Intent(ctx, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
            )
            nm.notify(1, NotificationCompat.Builder(ctx, CHANNEL)
                .setSmallIcon(android.R.drawable.ic_menu_my_calendar)
                .setContentTitle("Training heute")
                .setContentText(day.title)
                .setContentIntent(open)
                .setAutoCancel(true)
                .build())
        }
        scheduleReminder(ctx)
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) = scheduleReminder(ctx)
}
