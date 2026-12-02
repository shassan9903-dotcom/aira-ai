package com.aira.ai

import android.content.Context
import android.graphics.*
import android.view.View
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** 0..1: Aira kitni "jaag rahi" hai (bol rahi > soch rahi > sun rahi > so rahi). */
fun targetLevel(): Float = if (Voice.speaking) 1f else if (Agent.busy) 0.7f else if (AiraService.active) 0.4f else 0.15f

/** Rang-birangi jaali wala animated gola (design wala orb). */
class OrbView(c: Context) : View(c) {
    private var level = 0.15f; private var phase = 0f; private var rot = 0f
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2.2f }
    private val glow = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path(); private val m = Matrix()
    private var sweep: SweepGradient? = null

    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) {
        val cx = w / 2f; val cy = h / 2f; val r = min(w, h) * 0.36f
        sweep = SweepGradient(cx, cy, intArrayOf(0xFF7C3AED.toInt(), 0xFFEC4899.toInt(), 0xFFFF8A3D.toInt(), 0xFF3B82F6.toInt(), 0xFF7C3AED.toInt()), null)
        glow.shader = RadialGradient(cx, cy, r * 1.6f, intArrayOf(0x55B13CFF, 0x00000000), null, Shader.TileMode.CLAMP)
    }

    override fun onDraw(cv: Canvas) {
        val cx = width / 2f; val cy = height / 2f; val r = min(width, height) * 0.36f
        level += (targetLevel() - level) * 0.07f
        phase += 0.03f + level * 0.06f; rot += 0.5f
        cv.drawCircle(cx, cy, r * 1.6f, glow)
        sweep?.let { m.setRotate(rot, cx, cy); it.setLocalMatrix(m); paint.shader = it }
        val rings = 18; val amp = r * (0.03f + 0.10f * level); val pi = PI.toFloat()
        for (k in 0 until rings) {
            val th = pi * (k + 0.5f) / rings
            val rad = r * sin(th); val yo = -r * cos(th) * 0.85f
            path.reset(); val n = 96
            for (i in 0..n) {
                val a = 2f * pi * i / n
                val wob = (amp * sin(3 * a + phase * 2 + k * 0.6f) + amp * 0.6f * sin(5 * a - phase * 1.5f)) * sin(th)
                val rr = rad + wob
                val x = cx + rr * cos(a); val y = cy + yo + rr * 0.30f * sin(a)
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            paint.alpha = (110 + 120 * sin(th)).toInt().coerceIn(0, 255)
            cv.drawPath(path, paint)
        }
        postInvalidateOnAnimation()
    }
}

/** Awaaz ki lehrein (voice screen). */
class WaveView(c: Context) : View(c) {
    private var level = 0.15f; private var phase = 0f
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2f }
    private val path = Path()

    override fun onDraw(cv: Canvas) {
        val w = width.toFloat(); val h = height.toFloat()
        level += (targetLevel() - level) * 0.07f; phase += 0.08f
        paint.shader = LinearGradient(0f, 0f, w, 0f, intArrayOf(0xFF7C3AED.toInt(), 0xFFEC4899.toInt(), 0xFF60A5FA.toInt()), null, Shader.TileMode.CLAMP)
        val amp = h * 0.32f * (0.15f + level)
        for (k in 0 until 5) {
            path.reset(); var x = 0f
            while (x <= w) {
                val nx = x / w; val env = sin(PI.toFloat() * nx).let { it * it }
                val y = h / 2 + env * amp * (sin(nx * 10 + phase * (1 + k * 0.3f) + k) + 0.5f * sin(nx * 23 - phase * 1.7f + k * 2))
                if (x == 0f) path.moveTo(x, y) else path.lineTo(x, y)
                x += 8f
            }
            paint.alpha = 230 - k * 40
            cv.drawPath(path, paint)
        }
        postInvalidateOnAnimation()
    }
}
