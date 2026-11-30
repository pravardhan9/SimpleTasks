package com.example.simpletasks

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import java.time.LocalDate
import java.time.ZoneId

object Scheduler {
    private const val CHANNEL = "reminders"

    private fun pi(c: Context, id: Int) = PendingIntent.getBroadcast(
        c, id, Intent(c, ReminderReceiver::class.java).putExtra("id", id),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )

    /** Next reminder time after `from`, skipping days already completed. 0 = none. */
    fun nextFire(c: Context, t: Task, from: Long = System.currentTimeMillis()): Long {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now()
        val done = Store.doneSet(c)
        for (offset in 0..3650) {
            val day = today.plusDays(offset.toLong())
            if (!t.dueOn(day) || done.contains(Store.key(t.id, day))) continue
            val base = day.atStartOfDay(zone).toInstant().toEpochMilli()
            var m = t.minuteOfDay
            while (m < 24 * 60) {
                val at = base + m * 60_000L
                if (at > from) return at
                if (t.repeatMin <= 0) break
                m += t.repeatMin
            }
        }
        return 0L
    }

    fun schedule(c: Context, t: Task, from: Long = System.currentTimeMillis()) {
        val am = c.getSystemService(AlarmManager::class.java)
        val at = nextFire(c, t, from)
        if (at > 0) am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi(c, t.id))
        else am.cancel(pi(c, t.id))
    }

    fun cancel(c: Context, t: Task) {
        c.getSystemService(AlarmManager::class.java).cancel(pi(c, t.id))
        c.getSystemService(NotificationManager::class.java).cancel(t.id)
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
        val doneIntent = PendingIntent.getBroadcast(
            c, 1_000_000 + t.id, Intent(c, DoneReceiver::class.java).putExtra("id", t.id),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val action = Notification.Action.Builder(
            Icon.createWithResource(c, android.R.drawable.checkbox_on_background), "Mark done", doneIntent
        ).build()
        val n = Notification.Builder(c, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(t.title)
            .setContentText("Time for this task")
            .setContentIntent(open)
            .addAction(action)
            .setAutoCancel(true)
            .build()
        nm.notify(t.id, n)
    }
}
