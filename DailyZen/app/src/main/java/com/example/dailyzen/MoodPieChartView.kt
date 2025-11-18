package com.example.dailyzen

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import kotlin.math.min

class MoodPieChartView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {

    private val piePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.DKGRAY
        textSize = dp(12f)
    }
    private val legendPaint = Paint(Paint.ANTI_ALIAS_FLAG)

    private var counts: Map<String, Int> = emptyMap()
    private var total: Int = 0

    // Stable palette per emoji
    private val palette = linkedMapOf(
        "😀" to Color.parseColor("#4CAF50"), // green
        "😐" to Color.parseColor("#FFC107"), // amber
        "😢" to Color.parseColor("#42A5F5"), // blue
        "😠" to Color.parseColor("#EF5350"), // red
        "😴" to Color.parseColor("#7E57C2")  // purple
    )
    private val fallbackColor = Color.parseColor("#9E9E9E")

    fun setPalette(map: Map<String, Int>) {
        palette.clear()
        palette.putAll(map)
        invalidate()
    }

    fun setData(entries: List<Prefs.MoodEntry>) {
        counts = entries.groupingBy { it.emoji }.eachCount()
        total = counts.values.sum()
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width
        val h = height
        if (w == 0 || h == 0) return

        if (total <= 0) {
            drawEmpty(canvas)
            return
        }

        val cx = w / 2f
        val cy = h * 0.45f
        val radius = min(w, h) * 0.30f

        val rect = RectF(cx - radius, cy - radius, cx + radius, cy + radius)

        var start = -90f
        counts.entries.sortedByDescending { it.value }.forEach { (emoji, value) ->
            val sweep = 360f * (value.toFloat() / total.toFloat())
            piePaint.color = palette[emoji] ?: fallbackColor
            canvas.drawArc(rect, start, sweep, true, piePaint)
            start += sweep
        }

        // Title
        val title = "Mood mix ($total)"
        textPaint.textAlign = Paint.Align.CENTER
        textPaint.typeface = Typeface.create(Typeface.DEFAULT_BOLD, Typeface.BOLD)
        canvas.drawText(title, cx, cy - radius - dp(12f), textPaint)

        // Legend under pie
        drawLegend(canvas, cy + radius + dp(12f))
    }

    private fun drawEmpty(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val cx = w / 2f
        val cy = h / 2f
        val r = min(w, h) * 0.25f
        piePaint.color = Color.LTGRAY
        canvas.drawCircle(cx, cy, r, piePaint)

        textPaint.textAlign = Paint.Align.CENTER
        canvas.drawText("No data", cx, cy + dp(5f), textPaint)
    }

    private fun drawLegend(canvas: Canvas, top: Float) {
        val box = dp(12f)
        val pad = dp(8f)
        val lineH = box + pad
        val textX = dp(24f)
        val startX = width * 0.15f

        textPaint.textAlign = Paint.Align.LEFT
        var y = top

        counts.entries.sortedByDescending { it.value }.forEach { (emoji, v) ->
            legendPaint.color = palette[emoji] ?: fallbackColor
            canvas.drawRect(startX, y - box, startX + box, y, legendPaint)
            canvas.drawText("$emoji  $v", startX + textX, y - box * 0.15f, textPaint)
            y += lineH
        }
    }

    private fun dp(v: Float) = v * resources.displayMetrics.density
}
