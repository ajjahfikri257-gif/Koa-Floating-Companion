package com.koa.floating

import android.animation.ValueAnimator
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.Shader
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import kotlin.math.sin

class MascotOverlayService : Service() {
    private lateinit var windowManager: WindowManager
    private var mascot: KoaSlimeView? = null
    private val channelId = "koa_companion"

    override fun onCreate() {
        super.onCreate()
        createChannel()
        startForeground(41, buildNotification())
        if (Settings.canDrawOverlays(this)) showMascot() else stopSelf()
    }

    private fun createChannel() {
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel(channelId, "Koa Companion", NotificationManager.IMPORTANCE_LOW))
    }

    private fun buildNotification(): Notification {
        val open = Intent(this, MainActivity::class.java)
        val pending = android.app.PendingIntent.getActivity(
            this, 0, open,
            android.app.PendingIntent.FLAG_IMMUTABLE or android.app.PendingIntent.FLAG_UPDATE_CURRENT
        )
        return Notification.Builder(this, channelId)
            .setContentTitle("Koa sedang aktif")
            .setContentText("Ketuk Koa untuk membuka ChatGPT")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentIntent(pending)
            .setOngoing(true)
            .build()
    }

    private fun showMascot() {
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        val view = KoaSlimeView(this).apply { setOnClickListener { openChatGPT() } }
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            WindowManager.LayoutParams.TYPE_PHONE
        }
        val params = WindowManager.LayoutParams(
            dp(190), dp(82), type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            x = 0
            y = 0
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            }
        }
        mascot = view
        windowManager.addView(view, params)
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun openChatGPT() {
        val launch = packageManager.getLaunchIntentForPackage("com.openai.chatgpt")
        if (launch != null) {
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(launch)
        } else {
            val web = Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://chatgpt.com"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(web)
        }
    }

    override fun onDestroy() {
        mascot?.let {
            it.stopAnimation()
            if (::windowManager.isInitialized) windowManager.removeView(it)
        }
        mascot = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}

private class KoaSlimeView(context: android.content.Context) : View(context) {
    private val density = resources.displayMetrics.density
    private val body = Paint(Paint.ANTI_ALIAS_FLAG)
    private val shine = Paint(Paint.ANTI_ALIAS_FLAG)
    private val eyeWhite = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
    private val pupil = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(27, 24, 57) }
    private val mouth = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(48, 24, 76)
        style = Paint.Style.STROKE
        strokeWidth = 2.2f * density
        strokeCap = Paint.Cap.ROUND
    }
    private var phase = 0f
    private val animator = ValueAnimator.ofFloat(0f, (Math.PI * 2).toFloat()).apply {
        duration = 2600L
        repeatCount = ValueAnimator.INFINITE
        addUpdateListener {
            phase = it.animatedValue as Float
            invalidate()
        }
    }

    init {
        setLayerType(View.LAYER_TYPE_SOFTWARE, null)
        animator.start()
        contentDescription = "Koa, maskot slime biru ungu"
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        val cx = w / 2f
        val bob = sin(phase.toDouble()).toFloat() * 1.5f * density
        val squash = 1f + sin(phase.toDouble() * 2).toFloat() * 0.025f
        val left = 5f * density
        val right = w - 5f * density
        val top = 3f * density + bob
        val bottom = h - 2f * density
        val rect = RectF(left, top, right, bottom)

        // A transparent circular opening keeps the centered selfie camera visible.
        val silhouette = Path().apply {
            fillType = Path.FillType.EVEN_ODD
            addRoundRect(rect, 34f * density, 34f * density, Path.Direction.CW)
            addOval(
                RectF(cx - 10f * density, top - 1f * density, cx + 10f * density, top + 19f * density),
                Path.Direction.CW
            )
        }
        canvas.save()
        canvas.scale(1f, squash, cx, h * 0.55f)
        body.shader = LinearGradient(
            0f, top, w, bottom,
            intArrayOf(Color.rgb(116, 119, 255), Color.rgb(91, 67, 190), Color.rgb(48, 160, 230)),
            null, Shader.TileMode.CLAMP
        )
        body.setShadowLayer(8f * density, 0f, 3f * density, 0x660D0B2D)
        canvas.drawPath(silhouette, body)
        body.clearShadowLayer()
        body.shader = null

        // Soft glass-like highlight.
        shine.shader = LinearGradient(
            0f, top, 0f, top + 32f * density,
            0x66FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP
        )
        canvas.drawOval(
            RectF(left + 18f * density, top + 5f * density, right - 18f * density, top + 34f * density),
            shine
        )
        shine.shader = null

        // Expressive eyes sit below and to either side of the camera opening.
        val eyeY = top + 48f * density
        val eyeOffset = 33f * density
        val eyeRadius = 7.2f * density
        for (direction in listOf(-1f, 1f)) {
            val ex = cx + direction * eyeOffset
            canvas.drawCircle(ex, eyeY, eyeRadius, eyeWhite)
            canvas.drawCircle(ex + direction * 1.1f * density, eyeY + 1f * density, 3.7f * density, pupil)
            canvas.drawCircle(ex - 1.5f * density, eyeY - 2.1f * density, 1.3f * density, eyeWhite)
        }
        val smile = Path().apply {
            moveTo(cx - 5f * density, eyeY + 9f * density)
            quadTo(cx, eyeY + 14f * density, cx + 5f * density, eyeY + 9f * density)
        }
        canvas.drawPath(smile, mouth)
        canvas.restore()
    }

    fun stopAnimation() {
        animator.cancel()
    }
}
