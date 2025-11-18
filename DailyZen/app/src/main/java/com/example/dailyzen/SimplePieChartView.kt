package com.example.dailyzen.ui.charts

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View

class SimplePieChartView @JvmOverloads constructor(
    ctx: Context, attrs: AttributeSet? = null
) : View(ctx, attrs) {

    data class Slice(val label: String, val value: Int, val color: Int)

    private var slices: List<Slice> = emptyList()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()

    fun setData(s: List<Slice>) {
        slices = s
        invalidate()
    }

    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        val total = slices.sumOf { it.value }.coerceAtLeast(1)
        val size = Math.min(width, height).toFloat()
        val pad = 16f
        rect.set(pad, pad, size - pad, size - pad)
        var start = -90f
        slices.forEach {
            val sweep = it.value * 360f / total
            paint.color = it.color
            c.drawArc(rect, start, sweep, true, paint)
            start += sweep
        }
    }
}
