package com.example.simpletasks

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/**
 * minuteOfDay = first reminder time (minutes after midnight)
 * repeatMin   = 0: remind once at that time; >0: keep reminding every N minutes until done (same day)
 * daily       = true: shows every day from `date`; false: only on `date`
 */
data class Task(
    val id: Int,
    val title: String,
    val minuteOfDay: Int,
    val repeatMin: Int,
    val daily: Boolean,
    val date: String
)

fun Task.dueOn(day: LocalDate): Boolean {
    val start = LocalDate.parse(date)
    return if (daily) !day.isBefore(start) else day == start
}

object Store {
    private fun p(c: Context) = c.getSharedPreferences("tasks2", Context.MODE_PRIVATE)

    fun key(id: Int, day: LocalDate) = "$id|$day"

    fun load(c: Context): List<Task> {
        val a = JSONArray(p(c).getString("list", "[]"))
        return (0 until a.length()).map {
            val o = a.getJSONObject(it)
            Task(o.getInt("id"), o.getString("title"), o.getInt("m"), o.getInt("r"), o.getBoolean("d"), o.getString("date"))
        }
    }

    fun save(c: Context, list: List<Task>) {
        val a = JSONArray()
        list.forEach {
            a.put(
                JSONObject().put("id", it.id).put("title", it.title).put("m", it.minuteOfDay)
                    .put("r", it.repeatMin).put("d", it.daily).put("date", it.date)
            )
        }
        p(c).edit().putString("list", a.toString()).apply()
    }

    fun nextId(c: Context): Int {
        val n = p(c).getInt("nid", 1)
        p(c).edit().putInt("nid", n + 1).apply()
        return n
    }

    fun doneSet(c: Context): MutableSet<String> =
        HashSet(p(c).getStringSet("done", emptySet()) ?: emptySet())

    fun setDone(c: Context, id: Int, day: LocalDate, done: Boolean) {
        val s = doneSet(c)
        if (done) s.add(key(id, day)) else s.remove(key(id, day))
        p(c).edit().putStringSet("done", s).apply()
    }

    fun isDone(c: Context, id: Int, day: LocalDate) = doneSet(c).contains(key(id, day))

    fun deleteTask(c: Context, id: Int) {
        save(c, load(c).filter { it.id != id })
        val s = doneSet(c)
        s.removeAll { it.startsWith("$id|") }
        p(c).edit().putStringSet("done", s).apply()
    }
}
