package com.example.dailyzen.ui.charts

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import kotlin.math.max

class SimpleBarChartView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {

    private var values: List<Int> = emptyList()
    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF8BC34A.toInt() }
    private val axisPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x33000000; strokeWidth = 2f
    }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.DKGRAY; textSize = 28f
    }

    fun setValues(v: List<Int>) {
        values = v
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (values.isEmpty()) return

        val w = width.toFloat()
        val h = height.toFloat()
        val leftPad = 40f
        val bottomPad = 36f
        val topPad = 10f
        val rightPad = 10f

        val chartW = w - leftPad - rightPad
        val chartH = h - topPad - bottomPad

        val maxV = max(1, values.maxOrNull() ?: 1)
        val barW = chartW / values.size * 0.6f
        val step = chartW / values.size

        // baseline
        canvas.drawLine(leftPad, h - bottomPad, w - rightPad, h - bottomPad, axisPaint)

        values.forEachIndexed { i, v ->
            val bh = (v.toFloat() / maxV) * chartH
            val cx = leftPad + step * i + step / 2f
            val l = cx - barW / 2f
            val t = h - bottomPad - bh
            val r = cx + barW / 2f
            val b = h - bottomPad

            canvas.drawRoundRect(RectF(l, t, r, b), 10f, 10f, barPaint)
        }

        // simple 0..max label
        canvas.drawText("0", 8f, h - bottomPad + 24f, text)
        canvas.drawText(maxV.toString(), 8f, topPad + 24f, text)
    }
}
