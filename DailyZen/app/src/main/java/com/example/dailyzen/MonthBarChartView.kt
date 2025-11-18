package com.example.dailyzen

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import kotlin.math.max

class MonthBarChartView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {

    data class DayStat(val day: Int, val count: Int, val topEmoji: String?)

    private val axisPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.DKGRAY; strokeWidth = dp(1.2f) }
    private val barPaint  = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.DKGRAY; textSize = dp(10f) }

    private var stats: List<DayStat> = emptyList()
    private var maxCount = 0

    // same palette as pie
    private val palette = linkedMapOf(
        "😀" to Color.parseColor("#4CAF50"),
        "😐" to Color.parseColor("#FFC107"),
        "😢" to Color.parseColor("#42A5F5"),
        "😠" to Color.parseColor("#EF5350"),
        "😴" to Color.parseColor("#7E57C2")
    )
    private val fallbackColor = Color.parseColor("#9E9E9E")

    fun setData(list: List<DayStat>) {
        stats = list
        maxCount = 0
        for (d in list) maxCount = max(maxCount, d.count)
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w == 0f || h == 0f) return

        val left = dp(16f)
        val right = w - dp(8f)
        val top = dp(8f)
        val bottom = h - dp(20f)

        // axis
        canvas.drawLine(left, bottom, right, bottom, axisPaint)

        if (stats.isEmpty() || maxCount == 0) {
            textPaint.textAlign = Paint.Align.CENTER
            canvas.drawText("No daily data", w / 2f, (top + bottom) / 2f, textPaint)
            return
        }

        val n = stats.size
        val gap = dp(2f)
        val slot = (right - left) / n
        val barW = slot - gap

        for ((idx, s) in stats.withIndex()) {
            val x0 = left + idx * slot + gap / 2f
            val x1 = x0 + barW
            val norm = s.count / maxCount.toFloat()
            val barTop = bottom - norm * (bottom - top - dp(8f))
            barPaint.color = palette[s.topEmoji] ?: fallbackColor
            canvas.drawRect(x0, barTop, x1, bottom, barPaint)

            // day label every 2 days for clarity
            if (s.day % 2 == 1) continue
            textPaint.textAlign = Paint.Align.CENTER
            canvas.drawText(s.day.toString(), (x0 + x1) / 2f, h - dp(6f), textPaint)
        }
    }

    private fun dp(v: Float) = v * resources.displayMetrics.density
}
