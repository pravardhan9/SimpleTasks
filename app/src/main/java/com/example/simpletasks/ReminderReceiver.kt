package com.example.simpletasks

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import java.time.LocalDate

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val id = i.getIntExtra("id", -1)
        val t = Store.load(c).find { it.id == id } ?: return
        val today = LocalDate.now()
        if (t.dueOn(today) && !Store.isDone(c, id, today)) Scheduler.notify(c, t)
        Scheduler.schedule(c, t, System.currentTimeMillis() + 5000)
    }
}

/** Handles the "Mark done" button on the notification. */
class DoneReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val id = i.getIntExtra("id", -1)
        val t = Store.load(c).find { it.id == id } ?: return
        Store.setDone(c, id, LocalDate.now(), true)
        c.getSystemService(NotificationManager::class.java).cancel(id)
        Scheduler.schedule(c, t)
    }
}
