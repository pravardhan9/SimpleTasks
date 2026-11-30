package com.example.simpletasks

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.View

/** Bar chart: values are 0..1 (completion), -1 = nothing was due that day. */
class ChartView(c: Context) : View(c) {
    var values: List<Float> = emptyList()
    var labels: List<String> = emptyList()

    private val d = resources.displayMetrics.density
    private val track = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#EEF0F6") }
    private val bar = Paint(Paint.ANTI_ALIAS_FLAG)
    private val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#6B7280")
        textSize = 11 * d
        textAlign = Paint.Align.CENTER
    }
    private val r = RectF()

    override fun onDraw(canvas: Canvas) {
        val n = values.size
        if (n == 0) return
        val labelH = 20 * d
        val chartH = height - labelH
        val slot = width.toFloat() / n
        val bw = slot * 0.62f
        val rad = minOf(bw / 2, 6 * d)
        for (i in 0 until n) {
            val left = i * slot + (slot - bw) / 2
            r.set(left, 0f, left + bw, chartH)
            canvas.drawRoundRect(r, rad, rad, track)
            val v = values[i]
            if (v > 0f) {
                bar.color = when {
                    v >= 0.8f -> Color.parseColor("#10B981")
                    v >= 0.5f -> Color.parseColor("#4F46E5")
                    else -> Color.parseColor("#F59E0B")
                }
                r.set(left, chartH - chartH * v, left + bw, chartH)
                canvas.drawRoundRect(r, rad, rad, bar)
            }
            if (i < labels.size && labels[i].isNotEmpty()) {
                canvas.drawText(labels[i], left + bw / 2, height - 4 * d, txt)
            }
        }
    }
}
