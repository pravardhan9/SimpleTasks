package com.example.simpletasks

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent

object Scheduler {
    private const val CHANNEL = "reminders"

    private fun pi(c: Context, id: Int) = PendingIntent.getBroadcast(
        c, id, Intent(c, ReminderReceiver::class.java).putExtra("id", id),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )

    fun schedule(c: Context, t: Task) {
        if (t.nextAt <= 0) return
        val at = maxOf(t.nextAt, System.currentTimeMillis() + 3000)
        // Inexact-while-idle: needs no special permission, may fire a few minutes late.
        c.getSystemService(AlarmManager::class.java)
            .setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi(c, t.id))
    }

    fun cancel(c: Context, t: Task) {
        c.getSystemService(AlarmManager::class.java).cancel(pi(c, t.id))
    }

    fun notify(c: Context, t: Task) {
        val nm = c.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, "Task reminders", NotificationManager.IMPORTANCE_HIGH)
        )
        val open = PendingIntent.getActivity(
            c, 0, Intent(c, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val n: Notification = Notification.Builder(c, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle("Reminder")
            .setContentText(t.title)
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        nm.notify(t.id, n)
    }
}
