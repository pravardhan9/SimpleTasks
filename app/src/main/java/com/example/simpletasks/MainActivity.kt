package com.example.simpletasks

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.app.NotificationManager
import android.app.TimePickerDialog
import android.app.DatePickerDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.PopupMenu
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.TextStyle
import java.util.Locale

class MainActivity : Activity() {

    private val INDIGO = Color.parseColor("#4F46E5")
    private val BG = Color.parseColor("#F5F6FA")
    private val TEXT = Color.parseColor("#111827")
    private val MUTED = Color.parseColor("#6B7280")
    private val GREEN = Color.parseColor("#10B981")
    private val AMBER = Color.parseColor("#F59E0B")
    private val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
    private val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT

    private val repeatLabels = listOf("Remind once", "Every 30 min", "Every hour", "Every 2 hours", "Every 3 hours", "Every 4 hours", "Every 8 hours", "Every 12 hours", "Every 24 hours")
    private val repeatValues = listOf(0, 30, 60, 120, 180, 240, 480, 720, 1440)

    private lateinit var titleView: TextView
    private lateinit var subtitleView: TextView
    private lateinit var progressText: TextView
    private lateinit var progressWrap: LinearLayout
    private lateinit var todayList: LinearLayout
    private lateinit var reportList: LinearLayout
    private lateinit var todayScroll: ScrollView
    private lateinit var reportScroll: ScrollView
    private lateinit var fab: TextView
    private lateinit var tabToday: TextView
    private lateinit var tabReport: TextView
    private var tab = 0
    private var rangeDays = 7

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_LONG).show()

    private fun tv(s: String, sp: Int, color: Int, bold: Boolean = false): TextView {
        val t = TextView(this)
        t.text = s
        t.textSize = sp.toFloat()
        t.setTextColor(color)
        if (bold) t.setTypeface(t.typeface, Typeface.BOLD)
        return t
    }

    private fun rounded(color: Int, radiusDp: Int): GradientDrawable {
        val g = GradientDrawable()
        g.setColor(color)
        g.cornerRadius = dp(radiusDp).toFloat()
        return g
    }

    private fun card(): LinearLayout {
        val c = LinearLayout(this)
        c.orientation = LinearLayout.HORIZONTAL
        c.gravity = Gravity.CENTER_VERTICAL
        c.setPadding(dp(14), dp(12), dp(14), dp(12))
        c.background = rounded(Color.WHITE, 16)
        c.elevation = dp(2).toFloat()
        return c
    }

    private fun cardParams(): LinearLayout.LayoutParams {
        val p = LinearLayout.LayoutParams(MATCH, WRAP)
        p.setMargins(0, 0, 0, dp(10))
        return p
    }

    private fun bar(pct: Float, color: Int, trackColor: Int = Color.parseColor("#EEF0F6")): LinearLayout {
        val b = LinearLayout(this)
        b.weightSum = 100f
        b.background = rounded(trackColor, 4)
        val f = View(this)
        f.background = rounded(color, 4)
        b.addView(f, LinearLayout.LayoutParams(0, MATCH, pct.coerceIn(0f, 100f)))
        return b
    }

    private fun fmtTime(m: Int) = String.format(Locale.US, "%02d:%02d", m / 60, m % 60)

    // ------------------------------------------------------------------ UI

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 33) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        }
        window.statusBarColor = INDIGO

        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setBackgroundColor(BG)

        // Header
        val header = LinearLayout(this)
        header.orientation = LinearLayout.VERTICAL
        header.setBackgroundColor(INDIGO)
        header.setPadding(dp(20), dp(16), dp(20), dp(20))

        val top = LinearLayout(this)
        top.orientation = LinearLayout.HORIZONTAL
        top.gravity = Gravity.CENTER_VERTICAL
        titleView = tv("Today", 28, Color.WHITE, true)
        val menuBtn = tv("⋮", 26, Color.WHITE, true)
        menuBtn.setPadding(dp(16), 0, dp(4), 0)
        menuBtn.setOnClickListener { showMenu(it) }
        top.addView(titleView, LinearLayout.LayoutParams(0, WRAP, 1f))
        top.addView(menuBtn)

        subtitleView = tv("PROJECT ME  •  Small steps. Every day.", 14, Color.parseColor("#C7D2FE"))
        progressText = tv("", 14, Color.WHITE, true)
        progressText.setPadding(0, dp(14), 0, dp(6))
        progressWrap = LinearLayout(this)
        progressWrap.orientation = LinearLayout.VERTICAL

        header.addView(top)
        header.addView(subtitleView)
        header.addView(progressWrap)

        // Pages
        val content = FrameLayout(this)
        todayList = LinearLayout(this)
        todayList.orientation = LinearLayout.VERTICAL
        todayList.setPadding(dp(16), dp(16), dp(16), dp(100))
        todayScroll = ScrollView(this)
        todayScroll.addView(todayList)

        reportList = LinearLayout(this)
        reportList.orientation = LinearLayout.VERTICAL
        reportList.setPadding(dp(16), dp(16), dp(16), dp(24))
        reportScroll = ScrollView(this)
        reportScroll.addView(reportList)
        reportScroll.visibility = View.GONE

        fab = tv("+", 30, Color.WHITE, true)
        fab.gravity = Gravity.CENTER
        val oval = GradientDrawable()
        oval.shape = GradientDrawable.OVAL
        oval.setColor(INDIGO)
        fab.background = oval
        fab.elevation = dp(6).toFloat()
        fab.setOnClickListener { showAddDialog() }

        content.addView(todayScroll, FrameLayout.LayoutParams(MATCH, MATCH))
        content.addView(reportScroll, FrameLayout.LayoutParams(MATCH, MATCH))
        val fabLp = FrameLayout.LayoutParams(dp(60), dp(60), Gravity.BOTTOM or Gravity.END)
        fabLp.setMargins(0, 0, dp(20), dp(20))
        content.addView(fab, fabLp)

        // Bottom tabs
        val tabs = LinearLayout(this)
        tabs.orientation = LinearLayout.HORIZONTAL
        tabs.setBackgroundColor(Color.WHITE)
        tabs.elevation = dp(8).toFloat()
        tabToday = tv("✓  Today", 15, INDIGO, true)
        tabReport = tv("▮  Report", 15, MUTED, true)
        for (t in listOf(tabToday, tabReport)) {
            t.gravity = Gravity.CENTER
            t.setPadding(0, dp(14), 0, dp(14))
            tabs.addView(t, LinearLayout.LayoutParams(0, WRAP, 1f))
        }
        tabToday.setOnClickListener { showTab(0) }
        tabReport.setOnClickListener { showTab(1) }

        root.addView(header)
        root.addView(content, LinearLayout.LayoutParams(MATCH, 0, 1f))
        root.addView(tabs)
        setContentView(root)
        showTab(0)
    }

    override fun onResume() {
        super.onResume()
        Store.load(this).forEach { Scheduler.schedule(this, it) } // self-heal alarms
        refresh()
    }

    private fun showTab(i: Int) {
        tab = i
        todayScroll.visibility = if (i == 0) View.VISIBLE else View.GONE
        reportScroll.visibility = if (i == 1) View.VISIBLE else View.GONE
        fab.visibility = if (i == 0) View.VISIBLE else View.GONE
        progressWrap.visibility = if (i == 0) View.VISIBLE else View.GONE
        titleView.text = if (i == 0) "Today" else "Report"
        tabToday.setTextColor(if (i == 0) INDIGO else MUTED)
        tabReport.setTextColor(if (i == 1) INDIGO else MUTED)
        refresh()
    }

    private fun refresh() {
        if (tab == 0) refreshToday() else refreshReport()
    }

    private fun showMenu(anchor: View) {
        val pm = PopupMenu(this, anchor)
        pm.menu.add(0, 1, 0, "Import plan (JSON)")
        pm.menu.add(0, 2, 1, "Copy AI prompt")
        pm.menu.add(0, 3, 2, "How to use Project ME")
        pm.setOnMenuItemClickListener {
            when (it.itemId) {
                1 -> showImport()
                2 -> copyPrompt()
                3 -> showHelp()
            }
            true
        }
        pm.show()
    }

    // ------------------------------------------------------------------ Today

    private fun describe(t: Task): String {
        var s = fmtTime(t.minuteOfDay)
        if (t.repeatMin > 0) {
            val every = if (t.repeatMin % 60 == 0) "${t.repeatMin / 60} h" else "${t.repeatMin} min"
            s += "  •  every $every until done"
        }
        if (!t.daily) s += "  •  one-time"
        return s
    }

    private fun refreshToday() {
        val today = LocalDate.now()
        subtitleView.text = today.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault()) + ", " +
            today.dayOfMonth + " " + today.month.getDisplayName(TextStyle.FULL, Locale.getDefault())

        val tasks = Store.load(this)
        val done = Store.doneSet(this)
        val due = tasks.filter { it.dueOn(today) }.sortedBy { it.minuteOfDay }
        val doneCount = due.count { done.contains(Store.key(it.id, today)) }

        progressText.text = when {
            due.isEmpty() -> "Nothing due today"
            doneCount == due.size -> "All done today 🎉"
            else -> "$doneCount of ${due.size} done"
        }
        val pct = if (due.isEmpty()) 0f else doneCount * 100f / due.size
        progressWrap.removeAllViews()
        progressWrap.addView(progressText)
        progressWrap.addView(
            bar(pct, Color.WHITE, Color.parseColor("#6366F1")),
            LinearLayout.LayoutParams(MATCH, dp(8))
        )

        todayList.removeAllViews()
        for (t in due) todayList.addView(taskRow(t, today, done.contains(Store.key(t.id, today))), cardParams())

        val later = tasks.filter { LocalDate.parse(it.date).isAfter(today) }.sortedWith(compareBy<Task> { it.date }.thenBy { it.minuteOfDay })
        if (later.isNotEmpty()) {
            val h = tv("UPCOMING", 12, MUTED, true)
            h.setPadding(dp(4), dp(10), 0, dp(8))
            todayList.addView(h)
            for (t in later) {
                val row = card()
                val col = LinearLayout(this)
                col.orientation = LinearLayout.VERTICAL
                col.addView(tv(t.title, 16, TEXT, true))
                col.addView(tv(t.date + "  •  " + fmtTime(t.minuteOfDay), 13, MUTED))
                row.addView(col, LinearLayout.LayoutParams(0, WRAP, 1f))
                val actions = tv("⋮", 22, MUTED, true)
                actions.setPadding(dp(14), dp(4), 0, dp(4))
                actions.setOnClickListener { showTaskActions(actions, t) }
                row.addView(actions)
                row.setOnClickListener { showTaskDialog(t) }
                todayList.addView(row, cardParams())
            }
        }

        if (due.isEmpty() && later.isEmpty()) {
            val e = tv("No tasks yet.\nTap + to add one, or use ⋮ to import a plan made by AI.", 15, MUTED)
            e.gravity = Gravity.CENTER
            e.setPadding(dp(16), dp(60), dp(16), 0)
            todayList.addView(e)
        }
    }

    private fun taskRow(t: Task, day: LocalDate, isDone: Boolean): View {
        val row = card()
        val cb = CheckBox(this)
        cb.isChecked = isDone
        cb.buttonTintList = ColorStateList.valueOf(INDIGO)
        cb.scaleX = 1.3f
        cb.scaleY = 1.3f
        cb.setOnCheckedChangeListener { _, checked ->
            Store.setDone(this, t.id, day, checked)
            Scheduler.schedule(this, t)
            if (checked) getSystemService(NotificationManager::class.java).cancel(t.id)
            cb.post { refresh() }
        }

        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        col.setPadding(dp(12), 0, 0, 0)
        val title = tv(t.title, 16, if (isDone) MUTED else TEXT, true)
        if (isDone) title.paintFlags = title.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
        col.addView(title)
        col.addView(tv(describe(t), 13, MUTED))

        row.addView(cb)
        row.addView(col, LinearLayout.LayoutParams(0, WRAP, 1f))
        val actions = tv("⋮", 22, MUTED, true)
        actions.setPadding(dp(12), dp(4), 0, dp(4))
        actions.setOnClickListener { showTaskActions(actions, t) }
        row.addView(actions)
        row.setOnClickListener { cb.toggle() }
        return row
    }

    private fun confirmDelete(t: Task) {
        AlertDialog.Builder(this)
            .setTitle("Delete \"${t.title}\"?")
            .setMessage("Its history will be removed from the report too.")
            .setPositiveButton("Delete") { _, _ ->
                Scheduler.cancel(this, t)
                Store.deleteTask(this, t.id)
                refresh()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    // ------------------------------------------------------------------ Report

    private fun dayStats(tasks: List<Task>, done: Set<String>, day: LocalDate): Pair<Int, Int> {
        var due = 0
        var ok = 0
        for (t in tasks) {
            if (t.dueOn(day)) {
                due++
                if (done.contains(Store.key(t.id, day))) ok++
            }
        }
        return Pair(ok, due)
    }

    private fun taskStreak(t: Task, done: Set<String>, today: LocalDate): Int {
        if (!t.daily) return 0
        val start = LocalDate.parse(t.date)
        var d = today
        if (!done.contains(Store.key(t.id, d))) d = d.minusDays(1)
        var n = 0
        while (!d.isBefore(start) && done.contains(Store.key(t.id, d))) {
            n++
            d = d.minusDays(1)
        }
        return n
    }

    private fun statCard(value: String, label: String): LinearLayout {
        val c = LinearLayout(this)
        c.orientation = LinearLayout.VERTICAL
        c.gravity = Gravity.CENTER
        c.setPadding(dp(8), dp(14), dp(8), dp(14))
        c.background = rounded(Color.WHITE, 16)
        c.elevation = dp(2).toFloat()
        c.addView(tv(value, 22, INDIGO, true))
        c.addView(tv(label, 12, MUTED))
        return c
    }

    private fun rateColor(pct: Int) = if (pct >= 80) GREEN else if (pct >= 50) INDIGO else AMBER

    private fun refreshReport() {
        subtitleView.text = "Last $rangeDays days"
        reportList.removeAllViews()
        val tasks = Store.load(this)
        val done = Store.doneSet(this)
        val today = LocalDate.now()

        // Range chips
        val chips = LinearLayout(this)
        chips.orientation = LinearLayout.HORIZONTAL
        for (n in listOf(7, 30)) {
            val active = n == rangeDays
            val chip = tv("$n days", 14, if (active) Color.WHITE else INDIGO, true)
            chip.setPadding(dp(16), dp(8), dp(16), dp(8))
            chip.background = rounded(if (active) INDIGO else Color.parseColor("#E0E7FF"), 20)
            chip.setOnClickListener { rangeDays = n; refresh() }
            val lp = LinearLayout.LayoutParams(WRAP, WRAP)
            lp.setMargins(0, 0, dp(8), dp(12))
            chips.addView(chip, lp)
        }
        reportList.addView(chips)

        if (tasks.isEmpty()) {
            val e = tv("No data yet.\nAdd tasks and tick them off – your report will appear here.", 15, MUTED)
            e.gravity = Gravity.CENTER
            e.setPadding(dp(16), dp(60), dp(16), 0)
            reportList.addView(e)
            return
        }

        // Daily stats
        var totalDue = 0
        var totalDone = 0
        val values = ArrayList<Float>()
        val labels = ArrayList<String>()
        for (i in rangeDays - 1 downTo 0) {
            val day = today.minusDays(i.toLong())
            val st = dayStats(tasks, done, day)
            totalDone += st.first
            totalDue += st.second
            values.add(if (st.second == 0) -1f else st.first.toFloat() / st.second)
            val idx = rangeDays - 1 - i
            labels.add(
                if (rangeDays <= 7) day.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()).take(3)
                else if (idx % 5 == 0 || i == 0) day.dayOfMonth.toString() else ""
            )
        }

        // Overall streak of "perfect" days
        var streak = 0
        var d = today
        val ts = dayStats(tasks, done, today)
        if (!(ts.second > 0 && ts.first == ts.second)) d = today.minusDays(1)
        for (k in 0 until 365) {
            val st = dayStats(tasks, done, d)
            if (st.second > 0 && st.first == st.second) {
                streak++
                d = d.minusDays(1)
            } else break
        }

        val rate = if (totalDue == 0) "–" else "${totalDone * 100 / totalDue}%"
        val stats = LinearLayout(this)
        stats.orientation = LinearLayout.HORIZONTAL
        val items = listOf(Pair(rate, "Completion"), Pair("$totalDone/$totalDue", "Tasks done"), Pair("$streak", "Perfect-day streak"))
        for (it in items) {
            val lp = LinearLayout.LayoutParams(0, MATCH, 1f)
            lp.setMargins(dp(4), 0, dp(4), 0)
            stats.addView(statCard(it.first, it.second), lp)
        }
        val statsLp = LinearLayout.LayoutParams(MATCH, WRAP)
        statsLp.setMargins(-dp(4), 0, -dp(4), dp(12))
        reportList.addView(stats, statsLp)

        // Chart
        val chartCard = LinearLayout(this)
        chartCard.orientation = LinearLayout.VERTICAL
        chartCard.setPadding(dp(16), dp(14), dp(16), dp(10))
        chartCard.background = rounded(Color.WHITE, 16)
        chartCard.elevation = dp(2).toFloat()
        chartCard.addView(tv("Daily completion", 15, TEXT, true))
        val chart = ChartView(this)
        chart.values = values
        chart.labels = labels
        val chartLp = LinearLayout.LayoutParams(MATCH, dp(170))
        chartLp.setMargins(0, dp(10), 0, 0)
        chartCard.addView(chart, chartLp)
        reportList.addView(chartCard, cardParams())

        // Per task
        val h = tv("PER TASK", 12, MUTED, true)
        h.setPadding(dp(4), dp(10), 0, dp(8))
        reportList.addView(h)
        for (t in tasks.sortedBy { it.title.lowercase() }) {
            var dueDays = 0
            var doneDays = 0
            for (i in 0 until rangeDays) {
                val day = today.minusDays(i.toLong())
                if (t.dueOn(day)) {
                    dueDays++
                    if (done.contains(Store.key(t.id, day))) doneDays++
                }
            }
            if (dueDays == 0) continue
            val pct = doneDays * 100 / dueDays
            val col = rateColor(pct)

            val row = LinearLayout(this)
            row.orientation = LinearLayout.VERTICAL
            row.setPadding(dp(14), dp(12), dp(14), dp(12))
            row.background = rounded(Color.WHITE, 16)
            row.elevation = dp(2).toFloat()

            val head = LinearLayout(this)
            head.orientation = LinearLayout.HORIZONTAL
            head.addView(tv(t.title, 15, TEXT, true), LinearLayout.LayoutParams(0, WRAP, 1f))
            head.addView(tv("$pct%", 15, col, true))
            row.addView(head)

            val barLp = LinearLayout.LayoutParams(MATCH, dp(8))
            barLp.setMargins(0, dp(8), 0, dp(6))
            row.addView(bar(pct.toFloat(), col), barLp)

            val st = taskStreak(t, done, today)
            var info = "$doneDays of $dueDays days"
            if (st > 0) info += "  •  🔥 $st-day streak"
            row.addView(tv(info, 12, MUTED))
            reportList.addView(row, cardParams())
        }
    }

    // ------------------------------------------------------------------ Task create / edit

    private fun saveTask(existing: Task?, title: String, minute: Int, rep: Int, daily: Boolean, date: LocalDate): Task {
        val task = if (existing == null) {
            Task(Store.nextId(this), title, minute, rep, daily, date.toString())
        } else {
            existing.copy(title = title, minuteOfDay = minute, repeatMin = rep, daily = daily, date = date.toString())
        }
        val list = Store.load(this).toMutableList()
        if (existing == null) list.add(task) else {
            Scheduler.cancel(this, existing)
            val index = list.indexOfFirst { it.id == existing.id }
            if (index >= 0) list[index] = task else list.add(task)
        }
        Store.save(this, list)
        Scheduler.schedule(this, task)
        refresh()
        return task
    }

    private fun showAddDialog() = showTaskDialog(null)

    private fun showTaskDialog(existing: Task?) {
        var minute = existing?.minuteOfDay ?: ((LocalTime.now().plusHours(1).hour) * 60 + LocalTime.now().minute)
        var date = existing?.let { LocalDate.parse(it.date) } ?: LocalDate.now()

        val form = LinearLayout(this)
        form.orientation = LinearLayout.VERTICAL
        form.setPadding(dp(20), dp(8), dp(20), 0)

        val title = EditText(this)
        title.hint = "What do you need to do?"
        title.setText(existing?.title ?: "")
        title.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES

        val dateBtn = Button(this)
        fun updateDateLabel() {
            dateBtn.text = "📅  ${date.dayOfMonth} ${date.month.getDisplayName(TextStyle.SHORT, Locale.getDefault())} ${date.year}"
        }
        updateDateLabel()
        dateBtn.setOnClickListener {
            DatePickerDialog(this, { _, y, m, d ->
                date = LocalDate.of(y, m + 1, d)
                updateDateLabel()
            }, date.year, date.monthValue - 1, date.dayOfMonth).show()
        }

        val timeBtn = Button(this)
        fun updateTimeLabel() { timeBtn.text = "⏰  ${fmtTime(minute)}" }
        updateTimeLabel()
        timeBtn.setOnClickListener {
            TimePickerDialog(this, { _, h, m ->
                minute = h * 60 + m
                updateTimeLabel()
            }, minute / 60, minute % 60, true).show()
        }

        val spin = Spinner(this)
        spin.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, repeatLabels)
        spin.setSelection(repeatValues.indexOf(existing?.repeatMin ?: 0).coerceAtLeast(0))

        val daily = CheckBox(this)
        daily.text = "Repeat every day from this date"
        daily.isChecked = existing?.daily ?: true

        form.addView(title)
        form.addView(tv("Schedule date", 12, MUTED).apply { setPadding(0, dp(12), 0, 0) })
        form.addView(dateBtn)
        form.addView(tv("First reminder", 12, MUTED).apply { setPadding(0, dp(8), 0, 0) })
        form.addView(timeBtn)
        form.addView(tv("Repeat reminder until completed", 12, MUTED).apply { setPadding(0, dp(8), 0, 0) })
        form.addView(spin)
        form.addView(daily)

        AlertDialog.Builder(this)
            .setTitle(if (existing == null) "Add task" else "Edit task")
            .setView(form)
            .setPositiveButton(if (existing == null) "Add task" else "Save changes") { _, _ ->
                val name = title.text.toString().trim()
                if (name.isEmpty()) {
                    toast("Enter a task name")
                    return@setPositiveButton
                }
                val unchangedPastDailyStart = existing?.daily == true && date == LocalDate.parse(existing.date)
                if (date.isBefore(LocalDate.now()) && !unchangedPastDailyStart) {
                    toast("Choose today or a future date")
                    return@setPositiveButton
                }
                val saved = saveTask(existing, name, minute, repeatValues[spin.selectedItemPosition], daily.isChecked, date)
                if (Scheduler.nextFire(this, saved, System.currentTimeMillis()) == 0L) {
                    toast("Saved. The reminder time may already have passed for today.")
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showTaskActions(anchor: View, task: Task) {
        val menu = PopupMenu(this, anchor)
        menu.menu.add(0, 1, 0, "Edit task")
        menu.menu.add(0, 2, 1, "Delete task")
        menu.setOnMenuItemClickListener {
            when (it.itemId) {
                1 -> showTaskDialog(task)
                2 -> confirmDelete(task)
            }
            true
        }
        menu.show()
    }

    private fun showHelp() {
        AlertDialog.Builder(this)
            .setTitle("Make today count")
            .setMessage("Use Project ME to turn goals into small actions. Add tasks for today or schedule them for a future date. Edit or delete any task from its ⋮ menu. Tick tasks off as you complete them. Import an AI-generated plan from the top-right menu; dated tasks will appear under Upcoming until their scheduled day.")
            .setPositiveButton("Got it", null)
            .show()
    }

    // ------------------------------------------------------------------ AI plan import

    private fun copyPrompt() {
        val today = LocalDate.now().toString()
        val prompt = """Create a practical task plan for: <DESCRIBE YOUR GOAL HERE>.
Use realistic, actionable tasks. Avoid overloading the day; prioritize what matters most.
Reply with ONLY JSON, no explanation, in exactly this format:
{"tasks":[{"title":"Drink water","time":"09:00","repeatMinutes":120,"daily":true},{"title":"Dentist appointment","time":"2026-12-02 15:30","repeatMinutes":0,"daily":false}]}
Rules: "time" is the first reminder in 24-hour local time. Use "HH:mm" for a daily task starting today, or "yyyy-MM-dd HH:mm" for a task on a specific date. Today is $today. "daily": true repeats every day from that date; false is a one-time task. "repeatMinutes": 0 means one reminder; otherwise repeat every N minutes until marked done that day. Do not schedule tasks in the past. Keep future tasks on their requested dates."""
        (getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager)
            .setPrimaryClip(ClipData.newPlainText("prompt", prompt))
        toast("Prompt copied. Paste it into any AI, then import the JSON it returns.")
    }

    private fun showImport() {
        val box = EditText(this)
        box.hint = "Paste the JSON from the AI here"
        box.minLines = 6
        box.gravity = Gravity.TOP
        box.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
        AlertDialog.Builder(this)
            .setTitle("Import plan")
            .setView(box)
            .setPositiveButton("Import") { _, _ ->
                try {
                    val count = importPlan(box.text.toString())
                    showTab(0)
                    toast("Imported $count tasks. Check Today and Upcoming.")
                } catch (e: Exception) {
                    toast("Could not read JSON: ${e.message}")
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun importPlan(raw: String): Int {
        val cleaned = raw.trim()
            .replace(Regex("^```(?:json)?\\s*", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\s*```$"), "")
            .trim()
        val arr = if (cleaned.startsWith("[")) JSONArray(cleaned) else JSONObject(cleaned).getJSONArray("tasks")
        val parsed = ArrayList<Task>()
        val today = LocalDate.now()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val title = o.optString("title", "").trim()
            if (title.isEmpty()) continue
            val rep = o.optInt("repeatMinutes", 0).coerceAtLeast(0)
            val rawWhen = o.optString("time", "")
            val w = parseWhen(rawWhen)
            val explicitDate = if (o.has("date") && o.optString("date").isNotBlank()) LocalDate.parse(o.getString("date")) else w.first
            val daily = if (o.has("daily")) o.optBoolean("daily", false) else explicitDate == null
            // Plans copied from an older chat may contain yesterday's date. Bring overdue one-time
            // imports forward to today so they are visible and actionable instead of disappearing.
            val effectiveDate = if (!daily && explicitDate != null && explicitDate.isBefore(today)) today else (explicitDate ?: today)
            parsed.add(Task(Store.nextId(this), title, w.second, rep, daily, effectiveDate.toString()))
        }
        if (parsed.isEmpty()) throw IllegalArgumentException("No valid tasks were found")
        Store.save(this, Store.load(this) + parsed)
        parsed.forEach { Scheduler.schedule(this, it) }
        return parsed.size
    }

    /** "HH:mm" or "yyyy-MM-dd HH:mm" (also with 'T'). Blank = 09:00. */
    private fun parseWhen(s: String): Pair<LocalDate?, Int> {
        val t = s.trim().replace('T', ' ')
        if (t.isEmpty()) return Pair(null, 9 * 60)
        val timePart = t.substringAfterLast(' ')
        val date = if (t.contains(' ')) LocalDate.parse(t.substringBefore(' ')) else null
        val hm = timePart.split(":")
        val minute = (hm[0].toInt() * 60 + hm[1].toInt()).coerceIn(0, 24 * 60 - 1)
        return Pair(date, minute)
    }
}
