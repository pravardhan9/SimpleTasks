package com.example.simpletasks

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val id = i.getIntExtra("id", -1)
        val all = Store.load(c)
        val t = all.find { it.id == id } ?: return
        Scheduler.notify(c, t)

        val now = System.currentTimeMillis()
        val updated = if (t.repeatMin > 0) {
            val step = t.repeatMin * 60_000L
            var n = t.nextAt
            while (n <= now) n += step
            t.copy(nextAt = n)
        } else t.copy(nextAt = 0)

        Store.save(c, all.map { if (it.id == id) updated else it })
        Scheduler.schedule(c, updated)
    }
}
