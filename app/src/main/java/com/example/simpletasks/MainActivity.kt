package com.example.simpletasks

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.app.TimePickerDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {
    private lateinit var listView: ListView
    private var shown = listOf<Task>()
    private var firstAt = 0L
    private val fmt = SimpleDateFormat("EEE d MMM, HH:mm", Locale.getDefault())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 33) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        }

        val pad = (16 * resources.displayMetrics.density).toInt()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
        }

        val title = EditText(this).apply { hint = "New task"; setSingleLine() }
        val every = EditText(this).apply {
            hint = "Repeat every N minutes (blank = once)"
            inputType = InputType.TYPE_CLASS_NUMBER
        }
        val timeBtn = Button(this).apply { text = "Start time: automatic (tap to pick)" }
        timeBtn.setOnClickListener {
            val now = Calendar.getInstance()
            TimePickerDialog(this, { _, h, m ->
                val cal = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, h); set(Calendar.MINUTE, m)
                    set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
                    if (timeInMillis < System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1)
                }
                firstAt = cal.timeInMillis
                timeBtn.text = "Start: " + fmt.format(Date(firstAt))
            }, now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE), true).show()
        }
        val addBtn = Button(this).apply { text = "Add task" }
        addBtn.setOnClickListener {
            val t = title.text.toString().trim()
            if (t.isEmpty()) { toast("Enter a task"); return@setOnClickListener }
            val rep = every.text.toString().toIntOrNull() ?: 0
            val at = if (firstAt > 0) firstAt
                     else System.currentTimeMillis() + (if (rep > 0) rep else 60) * 60_000L
            addTask(Task(Store.nextId(this), t, fixPast(at, rep), rep))
            title.text.clear(); every.text.clear(); firstAt = 0
            timeBtn.text = "Start time: automatic (tap to pick)"
            refresh()
        }

        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        val importBtn = Button(this).apply { text = "Import plan (JSON)" }
        importBtn.setOnClickListener { showImport() }
        val promptBtn = Button(this).apply { text = "Copy AI prompt" }
        promptBtn.setOnClickListener { copyPrompt() }
        row.addView(importBtn, LinearLayout.LayoutParams(0, -2, 1f))
        row.addView(promptBtn, LinearLayout.LayoutParams(0, -2, 1f))

        listView = ListView(this)
        listView.emptyView = TextView(this).apply { text = "No tasks yet."; gravity = Gravity.CENTER }
        listView.setOnItemClickListener { _, _, pos, _ ->
            val t = shown[pos]
            AlertDialog.Builder(this).setTitle(t.title)
                .setPositiveButton("Delete") { _, _ ->
                    Scheduler.cancel(this, t)
                    Store.save(this, Store.load(this).filter { it.id != t.id })
                    refresh()
                }
                .setNegativeButton("Cancel", null).show()
        }

        root.addView(title); root.addView(every); root.addView(timeBtn); root.addView(addBtn)
        root.addView(row)
        root.addView(listView, LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))
        setContentView(root)
    }

    override fun onResume() { super.onResume(); refresh() }

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_LONG).show()

    private fun addTask(t: Task) {
        Store.save(this, Store.load(this) + t)
        Scheduler.schedule(this, t)
    }

    /** If a time is in the past: repeating tasks jump to the next slot, one-time ones fire shortly. */
    private fun fixPast(at: Long, rep: Int): Long {
        val now = System.currentTimeMillis()
        if (at > now) return at
        if (rep <= 0) return now + 60_000
        var n = at
        while (n <= now) n += rep * 60_000L
        return n
    }

    private fun refresh() {
        shown = Store.load(this).sortedWith(compareBy({ it.nextAt == 0L }, { it.nextAt }))
        val lines = shown.map {
            val next = if (it.nextAt == 0L) "done" else "Next: " + fmt.format(Date(it.nextAt))
            val rep = if (it.repeatMin > 0) "  •  every ${it.repeatMin} min" else ""
            "${it.title}\n$next$rep"
        }
        listView.adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, lines)
    }

    // ---------- AI plan import ----------

    private fun copyPrompt() {
        val today = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())
        val prompt = """Create a task plan for: <DESCRIBE YOUR GOAL HERE>.
Reply with ONLY JSON, no explanation, in exactly this format:
{"tasks":[{"title":"Drink water","time":"yyyy-MM-dd HH:mm","repeatMinutes":120}]}
Rules: "time" is the first reminder in 24h local time (it is now $today). "repeatMinutes" is 0 for a one-time task, otherwise the repeat interval in minutes (1440 = daily, 10080 = weekly)."""
        (getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager)
            .setPrimaryClip(ClipData.newPlainText("prompt", prompt))
        toast("Prompt copied. Paste it into any AI, then import the JSON it returns.")
    }

    private fun showImport() {
        val box = EditText(this).apply {
            hint = "Paste the JSON from the AI here"
            minLines = 6; gravity = Gravity.TOP
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
        }
        AlertDialog.Builder(this).setTitle("Import plan").setView(box)
            .setPositiveButton("Import") { _, _ ->
                try { toast("Imported ${importPlan(box.text.toString())} tasks"); refresh() }
                catch (e: Exception) { toast("Could not read JSON: ${e.message}") }
            }
            .setNegativeButton("Cancel", null).show()
    }

    private fun importPlan(raw: String): Int {
        val s = raw.trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
        val arr = if (s.startsWith("[")) JSONArray(s) else JSONObject(s).getJSONArray("tasks")
        var n = 0
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val title = o.getString("title")
            val rep = o.optInt("repeatMinutes", 0)
            val parsed = parseTime(o.optString("time", ""))
            val at = if (parsed > 0) parsed
                     else System.currentTimeMillis() + (if (rep > 0) rep else 60) * 60_000L
            addTask(Task(Store.nextId(this), title, fixPast(at, rep), rep))
            n++
        }
        return n
    }

    /** Accepts "yyyy-MM-dd HH:mm", "yyyy-MM-ddTHH:mm" or "HH:mm" (next occurrence). 0 if blank/invalid. */
    private fun parseTime(s: String): Long {
        val t = s.trim().replace('T', ' ')
        if (t.isEmpty()) return 0
        try {
            return SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).parse(t)?.time ?: 0
        } catch (_: Exception) {}
        try {
            val d = SimpleDateFormat("HH:mm", Locale.US).parse(t) ?: return 0
            val src = Calendar.getInstance().apply { time = d }
            val cal = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, src.get(Calendar.HOUR_OF_DAY))
                set(Calendar.MINUTE, src.get(Calendar.MINUTE))
                set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
                if (timeInMillis < System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1)
            }
            return cal.timeInMillis
        } catch (_: Exception) {}
        return 0
    }
}
