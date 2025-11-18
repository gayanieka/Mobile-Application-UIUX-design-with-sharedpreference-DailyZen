package com.example.dailyzen

import android.content.Context
import android.util.AttributeSet
import android.view.View
import android.view.ViewGroup
import kotlin.math.max

/**
 * Simple flow layout: places children left→right and wraps to next line when width exceeded.
 * Respects child margins. Use WRAP_CONTENT for children to keep chips on the same line.
 */
class FlowLayout @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : ViewGroup(context, attrs) {

    var horizontalSpacingPx = dp(8)
    var verticalSpacingPx = dp(8)

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun generateDefaultLayoutParams(): LayoutParams =
        MarginLayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT)

    override fun generateLayoutParams(attrs: AttributeSet?): LayoutParams =
        MarginLayoutParams(context, attrs)

    override fun generateLayoutParams(p: ViewGroup.LayoutParams?): LayoutParams =
        MarginLayoutParams(p)

    override fun checkLayoutParams(p: ViewGroup.LayoutParams?): Boolean =
        p is MarginLayoutParams

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val widthSize = MeasureSpec.getSize(widthMeasureSpec)
        val widthMode = MeasureSpec.getMode(widthMeasureSpec)
        val maxWidth = if (widthMode == MeasureSpec.UNSPECIFIED) Int.MAX_VALUE else widthSize

        var lineWidth = 0
        var lineHeight = 0
        var totalHeight = paddingTop + paddingBottom
        var maxLineWidth = 0

        val childWidthSpec = MeasureSpec.makeMeasureSpec(maxWidth, MeasureSpec.AT_MOST)
        val childHeightSpec = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)

        for (i in 0 until childCount) {
            val child = getChildAt(i)
            if (child.visibility == View.GONE) continue
            measureChildWithMargins(child, childWidthSpec, 0, childHeightSpec, 0)
            val lp = child.layoutParams as MarginLayoutParams
            val cw = child.measuredWidth + lp.leftMargin + lp.rightMargin
            val ch = child.measuredHeight + lp.topMargin + lp.bottomMargin

            if (paddingLeft + lineWidth + cw + paddingRight > maxWidth) {
                // wrap
                totalHeight += lineHeight + verticalSpacingPx
                maxLineWidth = max(maxLineWidth, lineWidth)
                lineWidth = cw
                lineHeight = ch
            } else {
                lineWidth += if (lineWidth == 0) cw else cw + horizontalSpacingPx
                lineHeight = max(lineHeight, ch)
            }
        }

        if (childCount > 0) {
            totalHeight += lineHeight
            maxLineWidth = max(maxLineWidth, lineWidth)
        }

        val finalW = if (widthMode == MeasureSpec.EXACTLY) widthSize
        else paddingLeft + maxLineWidth + paddingRight

        val heightMode = MeasureSpec.getMode(heightMeasureSpec)
        val heightSize = MeasureSpec.getSize(heightMeasureSpec)
        val finalH = when (heightMode) {
            MeasureSpec.EXACTLY -> heightSize
            MeasureSpec.AT_MOST -> minOf(totalHeight, heightSize)
            else -> totalHeight
        }

        setMeasuredDimension(finalW, finalH)
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        val maxWidth = r - l
        var x = paddingLeft
        var y = paddingTop
        var lineHeight = 0

        for (i in 0 until childCount) {
            val child = getChildAt(i)
            if (child.visibility == View.GONE) continue
            val lp = child.layoutParams as MarginLayoutParams

            val cw = child.measuredWidth
            val ch = child.measuredHeight
            val childW = cw + lp.leftMargin + lp.rightMargin
            val childH = ch + lp.topMargin + lp.bottomMargin

            if (x + childW + paddingRight > maxWidth) {
                // wrap
                x = paddingLeft
                y += lineHeight + verticalSpacingPx
                lineHeight = 0
            }

            val cl = x + lp.leftMargin
            val ct = y + lp.topMargin
            val cr = cl + cw
            val cb = ct + ch
            child.layout(cl, ct, cr, cb)

            x += childW + horizontalSpacingPx
            lineHeight = max(lineHeight, childH)
        }
    }
}
