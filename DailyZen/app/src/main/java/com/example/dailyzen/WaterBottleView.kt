package com.example.dailyzen

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.View
import kotlin.math.min

class WaterBottleView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val outlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = dp(2f)
        color = Color.parseColor("#333333")
    }

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        // Nice watery blue; change to your brand if you want:
        color = Color.parseColor("#4FC3F7")
    }

    private val neckPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.TRANSPARENT
    }

    private var level = 0f // 0f..1f

    fun setLevel(value: Float) {
        level = value.coerceIn(0f, 1f)
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val w = width.toFloat()
        val h = height.toFloat()
        val pad = dp(8f)

        // Bottle proportions
        val neckH = h * 0.12f
        val bodyTop = pad + neckH
        val bodyBottom = h - pad
        val bodyLeft = pad
        val bodyRight = w - pad
        val bodyW = bodyRight - bodyLeft
        val bodyH = bodyBottom - bodyTop
        val corner = min(bodyW, bodyH) * 0.08f

        // Outline path
        val p = Path().apply {
            // neck
            val neckW = bodyW * 0.35f
            val neckLeft = (w - neckW) / 2f
            val neckRight = neckLeft + neckW
            moveTo(neckLeft, pad)
            lineTo(neckLeft, bodyTop)
            // left body
            lineTo(bodyLeft, bodyTop)
            // round rect body (left to bottom to right to top)
            lineTo(bodyLeft, bodyBottom - corner)
            quadTo(bodyLeft, bodyBottom, bodyLeft + corner, bodyBottom)
            lineTo(bodyRight - corner, bodyBottom)
            quadTo(bodyRight, bodyBottom, bodyRight, bodyBottom - corner)
            lineTo(bodyRight, bodyTop)
            // right neck
            lineTo(neckRight, bodyTop)
            lineTo(neckRight, pad)
            // top line between neck sides (cap hint)
            // (optional cap)
        }

        // Fill rect clipped to body area (simple)
        val fillTop = bodyBottom - bodyH * level
        canvas.save()
        // Simple clip: body rectangle with rounded bottom look by leaving corner margin
        canvas.clipRect(bodyLeft, bodyTop, bodyRight, bodyBottom)
        canvas.drawRect(bodyLeft, fillTop, bodyRight, bodyBottom, fillPaint)
        canvas.restore()

        // Neck (just to clear any overdraw)
        canvas.drawRect((w - bodyW * 0.35f) / 2f, pad, (w + bodyW * 0.35f) / 2f, bodyTop, neckPaint)

        // Outline last
        canvas.drawPath(p, outlinePaint)
    }

    private fun dp(v: Float) = v * resources.displayMetrics.density
}
