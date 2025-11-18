package com.example.dailyzen.ui.charts

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import kotlin.math.max

class SimpleLineChartView @JvmOverloads constructor(
    ctx: Context, attrs: AttributeSet? = null
) : View(ctx, attrs) {

    private var data: List<Int> = emptyList()
    private val path = Path()
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 6f
        color = Color.parseColor("#F5B301") // dz_primary_gold
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#1AF5B301")
    }
    private val grid = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#22000000")
        strokeWidth = 1f
    }

    /** ✅ requestLayout when length changes; always invalidate smoothly. */
    fun setData(values: List<Int>) {
        val oldCount = data.size
        data = values.toList()
        if (data.size != oldCount) {
            requestLayout() // spacing depends on count
        }
        // ensure we redraw even during the same frame
        postInvalidateOnAnimation()
    }

    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        if (data.isEmpty()) return

        val left = paddingLeft.toFloat()
        val top = paddingTop.toFloat()
        val right = (width - paddingRight).toFloat()
        val bottom = (height - paddingBottom).toFloat()
        val w = (right - left).coerceAtLeast(1f)
        val h = (bottom - top).coerceAtLeast(1f)

        // grid lines
        repeat(3) { i ->
            val y = top + h * (i + 1) / 4f
            c.drawLine(left, y, right, y, grid)
        }

        val maxV = max(1, data.maxOrNull() ?: 1)
        val dx = if (data.size <= 1) 0f else w / (data.size - 1).toFloat()

        path.reset()
        data.forEachIndexed { i, v ->
            val x = left + i * dx
            val y = bottom - (v / maxV.toFloat() * h)
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }

        // fill under
        val p2 = Path(path).apply {
            lineTo(left + (data.size - 1).coerceAtLeast(0) * dx, bottom)
            lineTo(left, bottom)
            close()
        }
        c.drawPath(p2, fill)
        c.drawPath(path, line)
    }
}
