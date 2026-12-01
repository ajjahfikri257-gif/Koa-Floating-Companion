package com.koa.floating

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import kotlin.math.min
import kotlin.math.sin

data class KoaSlimeCallbacks(
    val onTap: () -> Unit,
    val onDrag: (Float, Float) -> Unit,
    val onPress: (Boolean) -> Unit,
    val onLongPress: () -> Unit = {}
)

/** Small circular interim Canvas renderer. Interaction/state is renderer-agnostic. */
class KoaSlimeView(
    context: Context,
    private val callbacks: KoaSlimeCallbacks
) : View(context) {
    private val density = resources.displayMetrics.density
    private val classifier = KoaGestureClassifier(ViewConfiguration.get(context).scaledTouchSlop.toFloat())
    private val handler = Handler(Looper.getMainLooper())
    private val body = Paint(Paint.ANTI_ALIAS_FLAG)
    private val outline = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.1f * density
        color = 0x99FFFFFF.toInt()
    }
    private val highlight = Paint(Paint.ANTI_ALIAS_FLAG)
    private val eyeWhite = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFDFDFF.toInt() }
    private val pupil = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF201A48.toInt() }
    private val sparkle = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
    private val mouth = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF30204F.toInt()
        style = Paint.Style.STROKE
        strokeWidth = 1.8f * density
        strokeCap = Paint.Cap.ROUND
    }
    private val brow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xCC34245E.toInt()
        style = Paint.Style.STROKE
        strokeWidth = 1.5f * density
        strokeCap = Paint.Cap.ROUND
    }

    private var phase = 0f
    private var pressed = false
    private var longPressed = false
    private var moved = false
    private var gazeX = 0f
    private var gazeY = 0f
    private var downTimeRunnable: Runnable? = null

    private val longPressRunnable = Runnable {
        if (pressed && !moved) {
            longPressed = true
            callbacks.onLongPress()
            invalidate()
        }
    }

    private val idleAnimator = ValueAnimator.ofFloat(0f, (Math.PI * 2).toFloat()).apply {
        duration = 2800L
        repeatCount = ValueAnimator.INFINITE
        addUpdateListener {
            phase = it.animatedValue as Float
            invalidate()
        }
    }

    init {
        isClickable = true
        contentDescription = "Koa, slime jelly biru ungu"
        idleAnimator.start()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f
        val cy = height / 2f
        val radius = min(width, height) * 0.5f - 3f * density
        if (radius <= 0f) return

        val bob = sin(phase.toDouble()).toFloat() * 1.1f * density
        val breathe = sin(phase.toDouble() * 2.0).toFloat() * 0.018f
        val squashX = (if (pressed) 1.075f else 1f) + breathe
        val squashY = (if (pressed) 0.91f else 1f) - breathe * 0.6f

        canvas.save()
        canvas.translate(cx, cy + bob)
        canvas.scale(squashX, squashY)

        body.shader = RadialGradient(
            -radius * 0.28f, -radius * 0.38f, radius * 1.65f,
            intArrayOf(
                0xF0B6C8FF.toInt(),
                0xE47E83F5.toInt(),
                0xE05B45B7.toInt(),
                0xD84A9EDC.toInt()
            ),
            floatArrayOf(0f, 0.42f, 0.76f, 1f),
            Shader.TileMode.CLAMP
        )
        body.setShadowLayer(7f * density, 0f, 2.5f * density, 0x66502E9B)
        canvas.drawCircle(0f, 0f, radius, body)
        body.clearShadowLayer()
        body.shader = null
        canvas.drawCircle(0f, 0f, radius, outline)

        highlight.shader = RadialGradient(
            -radius * 0.32f, -radius * 0.48f, radius * 0.78f,
            intArrayOf(0x99FFFFFF.toInt(), 0x22FFFFFF, 0x00FFFFFF),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawOval(
            RectF(-radius * 0.67f, -radius * 0.78f, radius * 0.42f, -radius * 0.05f),
            highlight
        )
        highlight.shader = null

        val eyeY = radius * 0.02f
        val eyeOffset = radius * 0.34f
        val eyeRadius = radius * 0.245f
        val pupilRadius = radius * 0.112f
        val gx = (gazeX / width.coerceAtLeast(1) - 0.5f).coerceIn(-0.5f, 0.5f) * radius * 0.12f
        val gy = (gazeY / height.coerceAtLeast(1) - 0.5f).coerceIn(-0.5f, 0.5f) * radius * 0.10f

        for (side in listOf(-1f, 1f)) {
            val ex = side * eyeOffset
            canvas.drawCircle(ex, eyeY, eyeRadius, eyeWhite)
            canvas.drawCircle(ex + gx, eyeY + gy, pupilRadius, pupil)
            canvas.drawCircle(ex + gx - pupilRadius * 0.35f, eyeY + gy - pupilRadius * 0.4f, pupilRadius * 0.34f, sparkle)
            val browPath = Path().apply {
                moveTo(ex - eyeRadius * 0.65f, eyeY - eyeRadius * 1.35f)
                quadTo(ex, eyeY - eyeRadius * 1.7f, ex + eyeRadius * 0.65f, eyeY - eyeRadius * 1.32f)
            }
            canvas.drawPath(browPath, brow)
        }

        val smile = Path().apply {
            moveTo(-radius * 0.17f, radius * 0.43f)
            quadTo(0f, radius * 0.57f, radius * 0.17f, radius * 0.43f)
        }
        canvas.drawPath(smile, mouth)
        canvas.restore()
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                classifier.onDown(event.x, event.y)
                pressed = true
                moved = false
                longPressed = false
                gazeX = event.x
                gazeY = event.y
                callbacks.onPress(true)
                handler.removeCallbacks(longPressRunnable)
                handler.postDelayed(longPressRunnable, ViewConfiguration.getLongPressTimeout().toLong())
                invalidate()
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                gazeX = event.x
                gazeY = event.y
                when (val gesture = classifier.onMove(event.x, event.y)) {
                    is Gesture.Drag -> {
                        moved = true
                        handler.removeCallbacks(longPressRunnable)
                        callbacks.onDrag(gesture.deltaX, gesture.deltaY)
                    }
                    else -> Unit
                }
                invalidate()
                return true
            }
            MotionEvent.ACTION_UP -> {
                handler.removeCallbacks(longPressRunnable)
                val gesture = classifier.onUp(event.x, event.y)
                pressed = false
                callbacks.onPress(false)
                if (gesture == Gesture.Tap && !longPressed) callbacks.onTap()
                gazeX = width / 2f
                gazeY = height / 2f
                invalidate()
                performClick()
                return true
            }
            MotionEvent.ACTION_CANCEL -> {
                handler.removeCallbacks(longPressRunnable)
                classifier.onUp(event.x, event.y)
                pressed = false
                callbacks.onPress(false)
                invalidate()
                return true
            }
        }
        return true
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    fun stopAnimation() {
        handler.removeCallbacks(longPressRunnable)
        idleAnimator.cancel()
    }
}
