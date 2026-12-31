package com.manglishvoice.keyboard

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.TypedValue
import android.view.View
import android.view.animation.LinearInterpolator
import androidx.core.content.ContextCompat
import com.manglishvoice.R
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin

/**
 * Lightweight native Canvas visualizer reproducing the braided double-wave dotted matrix shown
 * in the reference recording.
 *
 * - Driven by real microphone amplitude via [setAudioLevel] (`0f..1f`).
 * - Automatically pauses its animator whenever [setMode] is [Mode.IDLE] or the view is hidden /
 *   detached so it consumes zero CPU/battery during normal keyboard typing.
 */
class VoiceWaveformView(context: Context) : View(context) {

    enum class Mode {
        IDLE,
        LISTENING,
        PROCESSING
    }

    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val colorStart = ContextCompat.getColor(context, R.color.kb_voice_wave_start)
    private val colorEnd = ContextCompat.getColor(context, R.color.kb_voice_wave_end)
    private val colorIdle = ContextCompat.getColor(context, R.color.kb_voice_wave_idle)

    private var mode: Mode = Mode.IDLE
    private var targetLevel: Float = 0f
    private var smoothedLevel: Float = 0f
    private var phase: Float = 0f

    private var animator: ValueAnimator? = null

    fun setMode(newMode: Mode) {
        if (mode == newMode) return
        mode = newMode
        if (newMode == Mode.IDLE) {
            targetLevel = 0f
            smoothedLevel = 0f
            stopAnimation()
            invalidate()
        } else {
            if (newMode == Mode.PROCESSING) {
                targetLevel = 0.28f
            }
            if (isAttachedToWindow && visibility == VISIBLE) {
                startAnimation()
            }
        }
    }

    fun setAudioLevel(level: Float) {
        val clamped = if (level.isFinite()) level.coerceIn(0f, 1f) else 0f
        if (mode == Mode.LISTENING) {
            targetLevel = clamped
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (mode != Mode.IDLE && visibility == VISIBLE) {
            startAnimation()
        }
    }

    override fun onDetachedFromWindow() {
        stopAnimation()
        super.onDetachedFromWindow()
    }

    override fun onVisibilityChanged(changedView: View, visibility: Int) {
        super.onVisibilityChanged(changedView, visibility)
        if (visibility == VISIBLE && mode != Mode.IDLE && isAttachedToWindow) {
            startAnimation()
        } else {
            stopAnimation()
        }
    }

    private fun startAnimation() {
        if (animator?.isRunning == true) return
        animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 1000L
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()
            addUpdateListener {
                val speed = if (mode == Mode.PROCESSING) 0.055f else 0.095f
                phase += speed
                val goal = when (mode) {
                    Mode.LISTENING -> targetLevel.coerceAtLeast(0.18f)
                    Mode.PROCESSING -> 0.30f
                    Mode.IDLE -> 0f
                }
                val lerp = if (goal > smoothedLevel) 0.26f else 0.12f
                smoothedLevel += (goal - smoothedLevel) * lerp
                // Natural decay when no new audio samples arrive.
                if (mode == Mode.LISTENING) {
                    targetLevel *= 0.94f
                }
                invalidate()
            }
            start()
        }
    }

    private fun stopAnimation() {
        animator?.cancel()
        animator = null
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        val cols = 38
        val rows = 9
        val horizPad = dp(8f)
        val usableW = (w - horizPad * 2f).coerceAtLeast(1f)
        val stepX = usableW / (cols - 1).coerceAtLeast(1)
        val centerY = h * 0.5f
        val maxAmp = h * 0.34f
        val rowSpan = h * 0.62f
        val rowStep = rowSpan / (rows - 1).coerceAtLeast(1)
        val baseDotRadius = dp(2.4f).coerceAtLeast(2f)

        val ampFactor = when (mode) {
            Mode.IDLE -> 0f
            Mode.PROCESSING -> 0.36f + 0.06f * sin(phase * 1.4f)
            Mode.LISTENING -> 0.12f + smoothedLevel * 0.88f
        }

        for (c in 0 until cols) {
            val u = c.toFloat() / (cols - 1) // 0..1 across width
            val edgeEnvelope = sin(u * Math.PI).toFloat().coerceAtLeast(0f)
            val x = horizPad + c * stepX

            // Two braided sine curves (counter-phased helix look matching the reference video).
            val wave1 = sin(u * Math.PI * 3.0 - phase).toFloat() * maxAmp * ampFactor * edgeEnvelope
            val wave2 = sin(u * Math.PI * 3.0 + phase * 0.85 + Math.PI * 0.82).toFloat() *
                maxAmp * ampFactor * edgeEnvelope

            val colColor = blendColor(colorStart, colorEnd, u)

            for (r in 0 until rows) {
                val y = centerY + (r - (rows - 1) / 2f) * rowStep
                val dist1 = abs(y - (centerY + wave1))
                val dist2 = abs(y - (centerY + wave2))
                val dist = minOf(dist1, dist2)

                // Gaussian falloff around each wave ribbon.
                val sigma = rowStep * (if (mode == Mode.IDLE) 0.55f else 1.25f)
                val intensity = exp((-(dist * dist) / (2f * sigma * sigma)).toDouble()).toFloat()

                val alphaF = when (mode) {
                    Mode.IDLE -> {
                        val centerLine = if (r == rows / 2) 0.45f else 0.12f
                        centerLine * (0.35f + 0.65f * edgeEnvelope)
                    }
                    Mode.PROCESSING -> (0.08f + intensity * 0.58f) * (0.3f + 0.7f * edgeEnvelope)
                    Mode.LISTENING -> (0.06f + intensity * 0.88f) * (0.25f + 0.75f * edgeEnvelope)
                }

                if (alphaF < 0.04f) continue

                val radius = baseDotRadius * (0.48f + intensity * 0.68f)
                dotPaint.color = if (mode == Mode.IDLE) colorIdle else colColor
                dotPaint.alpha = (alphaF.coerceIn(0f, 1f) * 255).toInt()
                canvas.drawCircle(x, y, radius, dotPaint)
            }
        }
    }

    private fun blendColor(c1: Int, c2: Int, t: Float): Int {
        val ratio = t.coerceIn(0f, 1f)
        val a = ((c1 ushr 24) and 0xFF) + ((((c2 ushr 24) and 0xFF) - ((c1 ushr 24) and 0xFF)) * ratio).toInt()
        val r = ((c1 ushr 16) and 0xFF) + ((((c2 ushr 16) and 0xFF) - ((c1 ushr 16) and 0xFF)) * ratio).toInt()
        val g = ((c1 ushr 8) and 0xFF) + ((((c2 ushr 8) and 0xFF) - ((c1 ushr 8) and 0xFF)) * ratio).toInt()
        val b = (c1 and 0xFF) + (((c2 and 0xFF) - (c1 and 0xFF)) * ratio).toInt()
        return (a shl 24) or (r shl 16) or (g shl 8) or b
    }

    private fun dp(value: Float): Float {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value,
            resources.displayMetrics
        )
    }
}
