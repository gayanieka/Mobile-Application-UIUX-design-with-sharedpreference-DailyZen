package com.example.dailyzen

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import androidx.core.animation.addListener
import androidx.core.content.ContextCompat
import kotlin.random.Random

class CelebrationOverlay @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {

    private data class Particle(
        var x: Float, var y: Float, var vx: Float, var vy: Float,
        var size: Float, var rot: Float, var vr: Float, var color: Int
    )

    private val rnd = Random(System.nanoTime())
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val particles = ArrayList<Particle>(90)
    private var progress = 0f
    private var anim: ValueAnimator? = null

    private val colors by lazy {
        listOf(
            safeColor(R.color.dz_primary_gold, Color.parseColor("#D4AF37")),
            safeColor(R.color.dz_charcoal, Color.parseColor("#333333")),
            safeColor(R.color.dz_neutral_gray, Color.parseColor("#AAAAAA")),
            Color.parseColor("#F06292"),
            Color.parseColor("#64B5F6"),
            Color.parseColor("#81C784")
        )
    }

    private fun safeColor(res: Int, fb: Int): Int = try {
        ContextCompat.getColor(context, res)
    } catch (_: Exception) { fb }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (width > 0 && height > 0) seed()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        seed()
    }

    private fun seed() {
        particles.clear()
        if (width == 0 || height == 0) return
        val w = width.toFloat()
        val h = height.toFloat()
        repeat(90) {
            val x = rnd.nextFloat() * w
            val y = -rnd.nextFloat() * h * 0.3f // start slightly above
            val vx = (rnd.nextFloat() - 0.5f) * (w * 0.0025f)
            val vy = h * (0.25f + rnd.nextFloat() * 0.35f)
            val size = 6f + rnd.nextFloat() * 10f
            val rot = rnd.nextFloat() * 360f
            val vr = (-90 + rnd.nextInt(180)).toFloat()
            val color = colors[rnd.nextInt(colors.size)]
            particles += Particle(x, y, vx, vy, size, rot, vr, color)
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val w = width.toFloat()
        val h = height.toFloat()
        val t = progress // 0..1

        // Fade out near the end
        val alpha = (if (t < 0.85f) 255 else (255 * (1f - (t - 0.85f) / 0.15f)).toInt().coerceIn(0, 255))

        particles.forEach { p ->
            val x = p.x + p.vx * t * 1000f
            val y = p.y + p.vy * t
            val rot = p.rot + p.vr * t

            paint.color = (p.color and 0x00FFFFFF) or (alpha shl 24)

            canvas.save()
            canvas.translate(x, y)
            canvas.rotate(rot)
            val s = p.size
            canvas.drawRect(-s / 2f, -s / 2f, s / 2f, s / 2f, paint)
            canvas.restore()
        }

    }

    fun play(durationMs: Long = 1500L, onEnd: (() -> Unit)? = null) {
        anim?.cancel()
        progress = 0f
        anim = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = durationMs
            interpolator = DecelerateInterpolator()
            addUpdateListener {
                progress = it.animatedValue as Float
                invalidate()
            }
            addListener(onEnd = { onEnd?.invoke() })
            start()
        }
    }

    companion object {
        fun showOver(activityRoot: View, durationMs: Long = 1500L) {
            val parent = activityRoot as? ViewGroup ?: return
            val overlay = CelebrationOverlay(activityRoot.context).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                isClickable = false
            }
            parent.addView(overlay)
            overlay.play(durationMs) {
                parent.removeView(overlay)
            }
        }
    }
}
