package com.example.simpletasks

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** nextAt = epoch millis of next reminder, 0 = finished. repeatMin = 0 means one-time. */
data class Task(val id: Int, val title: String, val nextAt: Long, val repeatMin: Int)

object Store {
    private fun p(c: Context) = c.getSharedPreferences("tasks", Context.MODE_PRIVATE)

    fun load(c: Context): List<Task> {
        val a = JSONArray(p(c).getString("list", "[]"))
        return (0 until a.length()).map {
            val o = a.getJSONObject(it)
            Task(o.getInt("id"), o.getString("title"), o.getLong("at"), o.getInt("rep"))
        }
    }

    fun save(c: Context, list: List<Task>) {
        val a = JSONArray()
        list.forEach {
            a.put(JSONObject().put("id", it.id).put("title", it.title).put("at", it.nextAt).put("rep", it.repeatMin))
        }
        p(c).edit().putString("list", a.toString()).apply()
    }

    fun nextId(c: Context): Int {
        val n = p(c).getInt("nid", 1)
        p(c).edit().putInt("nid", n + 1).apply()
        return n
    }
}
