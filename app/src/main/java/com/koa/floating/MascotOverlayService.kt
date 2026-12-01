package com.koa.floating

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.Shader
import android.media.AudioManager
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import android.provider.AlarmClock
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import com.koa.floating.render.KoaFilamentTextureView
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

class MascotOverlayService : Service() {
    private lateinit var windowManager: WindowManager
    private var mascot: KoaSlimeView? = null
    private var params: WindowManager.LayoutParams? = null
    private val channelId = "koa_companion"
    private var flashlightEnabled = false

    override fun onCreate() {
        super.onCreate()
        createChannel()
        startForeground(41, buildNotification())
        if (Settings.canDrawOverlays(this)) showMascot() else stopSelf()
    }

    private fun createChannel() {
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(channelId, "Koa Companion", NotificationManager.IMPORTANCE_LOW)
        )
    }

    private fun buildNotification(): Notification {
        val open = Intent(this, MainActivity::class.java)
        val pending = android.app.PendingIntent.getActivity(
            this, 0, open,
            android.app.PendingIntent.FLAG_IMMUTABLE or android.app.PendingIntent.FLAG_UPDATE_CURRENT
        )
        return Notification.Builder(this, channelId)
            .setContentTitle("Koa sedang aktif")
            .setContentText("Ketuk Koa untuk membuka menu")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentIntent(pending)
            .setOngoing(true)
            .build()
    }

    private fun showMascot() {
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        val overlayParams = WindowManager.LayoutParams(
            dp(72), dp(96),
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                WindowManager.LayoutParams.TYPE_PHONE
            },
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            x = 0
            y = dp(4)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            }
        }
        params = overlayParams
        val view = KoaSlimeView(
            context = this,
            onWidthChanged = { width ->
                overlayParams.width = dp(width)
                val position = KoaOverlayBounds.clamp(
                    x = overlayParams.x,
                    y = overlayParams.y,
                    screenWidthPx = resources.displayMetrics.widthPixels,
                    screenHeightPx = resources.displayMetrics.heightPixels,
                    overlayWidthPx = overlayParams.width,
                    overlayHeightPx = overlayParams.height
                )
                overlayParams.x = position.x
                overlayParams.y = position.y
                mascot?.let { current ->
                    if (current.isAttachedToWindow) windowManager.updateViewLayout(current, overlayParams)
                }
            },
            onDrag = { dx, dy ->
                val position = KoaOverlayBounds.clamp(
                    x = overlayParams.x + dx.roundToInt(),
                    y = overlayParams.y + dy.roundToInt(),
                    screenWidthPx = resources.displayMetrics.widthPixels,
                    screenHeightPx = resources.displayMetrics.heightPixels,
                    overlayWidthPx = overlayParams.width,
                    overlayHeightPx = overlayParams.height
                )
                overlayParams.x = position.x
                overlayParams.y = position.y
                mascot?.let { current ->
                    if (current.isAttachedToWindow) windowManager.updateViewLayout(current, overlayParams)
                }
            },
            onAction = ::runMenuAction
        )
        mascot = view
        windowManager.addView(view, overlayParams)
    }

    private fun runMenuAction(action: KoaSlimeView.MenuAction) {
        when (action) {
            KoaSlimeView.MenuAction.CHATGPT -> openChatGPT()
            KoaSlimeView.MenuAction.VOLUME -> {
                val audio = getSystemService(AUDIO_SERVICE) as AudioManager
                audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_SAME, AudioManager.FLAG_SHOW_UI)
            }
            KoaSlimeView.MenuAction.WIFI -> {
                val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    Intent(Settings.Panel.ACTION_WIFI)
                } else {
                    Intent(Settings.ACTION_WIFI_SETTINGS)
                }
                launchSystemScreen(intent)
            }
            KoaSlimeView.MenuAction.BLUETOOTH ->
                launchSystemScreen(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
            KoaSlimeView.MenuAction.ALARM ->
                launchSystemScreen(Intent(AlarmClock.ACTION_SHOW_ALARMS))
            KoaSlimeView.MenuAction.MUSIC -> {
                val music = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_MUSIC)
                launchSystemScreen(music)
            }
            KoaSlimeView.MenuAction.BRIGHTNESS ->
                launchSystemScreen(Intent(Settings.ACTION_DISPLAY_SETTINGS))
            KoaSlimeView.MenuAction.FLASHLIGHT -> toggleFlashlight()
        }
    }

    private fun toggleFlashlight() {
        val cameraManager = getSystemService(CameraManager::class.java)
        val cameraId = runCatching {
            cameraManager.cameraIdList.firstOrNull { id ->
                cameraManager.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        }.getOrNull()
        if (cameraId == null) {
            launchSystemScreen(Intent(Settings.ACTION_SETTINGS))
            return
        }
        runCatching {
            flashlightEnabled = !flashlightEnabled
            cameraManager.setTorchMode(cameraId, flashlightEnabled)
        }.onFailure {
            flashlightEnabled = false
            launchSystemScreen(Intent(Settings.ACTION_SETTINGS))
        }
    }

    private fun launchSystemScreen(intent: Intent) {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val resolved = if (packageManager.resolveActivity(intent, 0) != null) intent
            else Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { startActivity(resolved) }
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).roundToInt()

    private fun openChatGPT() {
        val launch = packageManager.getLaunchIntentForPackage("com.openai.chatgpt")
        if (launch != null) {
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(launch)
        } else {
            launchSystemScreen(Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://chatgpt.com")))
        }
    }

    override fun onDestroy() {
        mascot?.let {
            it.stopAnimations()
            if (::windowManager.isInitialized && it.isAttachedToWindow) windowManager.removeView(it)
        }
        mascot = null
        params = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}

private class KoaSlimeView(
    context: android.content.Context,
    private val onWidthChanged: (Int) -> Unit,
    private val onDrag: (Float, Float) -> Unit,
    private val onAction: (MenuAction) -> Unit
) : FrameLayout(context) {
    enum class MenuAction { CHATGPT, VOLUME, WIFI, BLUETOOTH, ALARM, MUSIC, BRIGHTNESS, FLASHLIGHT }

    private val density = resources.displayMetrics.density
    private val gestureClassifier = KoaGestureClassifier(ViewConfiguration.get(context).scaledTouchSlop.toFloat())
    private val interactionState = KoaInteractionState()
    private val idleAnimationClips = KoaAnimationCatalog.clips.filter { it.category == KoaAnimationCategory.IDLE }
    private val animationPlayer = KoaAnimationPlayer()
    private var idleAnimationIndex = 0
    private val body = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.5f * density
        color = 0x99FFFFFF.toInt()
    }
    private val shine = Paint(Paint.ANTI_ALIAS_FLAG)
    private val eyeWhite = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
    private val pupil = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(31, 24, 65) }
    private val mouth = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(43, 26, 75)
        style = Paint.Style.STROKE
        strokeWidth = 2f * density
        strokeCap = Paint.Cap.ROUND
    }
    private val menuText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textAlign = Paint.Align.CENTER
        typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL)
    }
    private val subText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xDDEEF2FF.toInt()
        textAlign = Paint.Align.CENTER
        textSize = 8f * density
    }

    private var phase = 0f
    private var expandedFraction = 0f
    private var pressed = false
    private var releaseBounce = 0f
    private var releaseAnimator: ValueAnimator? = null
    private var gazeX = 0f
    private var gazeY = 0f
    private var touchDownAtMs = 0L
    private var emotionCycleIndex = 0
    private var widthDp = 72
    private var filamentReady = false
    private lateinit var filamentView: KoaFilamentTextureView
    private lateinit var menuLayer: View
    private val menuWidthDp = minOf(420f, resources.displayMetrics.widthPixels / density - 16f).coerceAtLeast(280f)
    private var morphAnimator: ValueAnimator? = null

    private val idleAnimator = ValueAnimator.ofFloat(0f, (Math.PI * 2).toFloat()).apply {
        duration = 2800L
        repeatCount = ValueAnimator.INFINITE
        addUpdateListener {
            phase = it.animatedValue as Float
            invalidate()
        }
    }

    init {
        setWillNotDraw(false)
        filamentView = KoaFilamentTextureView(context) { ready ->
            filamentReady = ready
            invalidate()
        }
        filamentView.translationY = 9f * density
        addView(
            filamentView,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )
        menuLayer = object : View(context) {
            override fun onDraw(canvas: Canvas) {
                super.onDraw(canvas)
                if (expandedFraction > 0.35f) {
                    val top = 19f * density + sin(phase.toDouble()).toFloat() * 1.1f * density
                    drawMenu(canvas, width.toFloat(), top, expandedFraction)
                }
            }
        }.apply {
            isClickable = false
            isFocusable = false
        }
        addView(
            menuLayer,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )
        isClickable = true
        contentDescription = "Koa, slime jelly biru ungu. Ketuk untuk membuka menu."
        animationPlayer.play(idleAnimationClips.first().id, SystemClock.uptimeMillis())
        idleAnimator.start()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        val now = SystemClock.uptimeMillis()
        if (animationPlayer.isFinished(now)) {
            idleAnimationIndex = (idleAnimationIndex + 1) % idleAnimationClips.size
            animationPlayer.play(idleAnimationClips[idleAnimationIndex].id, now)
        }
        val pose = animationPlayer.sample(now)
        val f = expandedFraction
        val pressProgress = if (pressed) 1f else pose.press
        val wobble = (releaseBounce + pose.wobble).coerceIn(-1f, 1f)
        val idlePulse = max(
            (sin(phase.toDouble() * 2).toFloat() + 1f) * 0.5f,
            pose.idlePulse
        )
        val eyeGazeX = (gazeX + pose.gazeX).coerceIn(-1f, 1f)
        val eyeGazeY = (gazeY + pose.gazeY).coerceIn(-1f, 1f)
        val top = 19f * density + sin(phase.toDouble()).toFloat() * 1.1f * density
        if (!filamentReady) {
            // Canvas fallback remains available if the device cannot initialize Filament.
            val bodyWidth = lerp(64f, w - 8f * density, f).coerceAtLeast(1f)
            val bodyHeight = 64f * density
            val left = (w - bodyWidth) / 2f
            val right = left + bodyWidth
            val bottom = top + bodyHeight
            val corner = 32f * density
            val rect = RectF(left, top, right, bottom)
            val squashY = (1f - 0.09f * pressProgress) * (1f + sin(phase.toDouble() * 2).toFloat() * 0.018f - releaseBounce * 0.08f)
            val stretchX = 1f + 0.045f * pressProgress + releaseBounce * 0.04f

            canvas.save()
            canvas.scale(stretchX, squashY, w / 2f, (top + bottom) / 2f)
            val silhouette = Path().apply {
                fillType = Path.FillType.EVEN_ODD
                addRoundRect(rect, corner, corner, Path.Direction.CW)
                addCircle(w / 2f, 7f * density, 9.5f * density, Path.Direction.CW)
            }
            body.shader = LinearGradient(
                left, top, right, bottom,
                intArrayOf(0xE9A6B7FF.toInt(), 0xE98278E8.toInt(), 0xE95A9DEB.toInt()),
                floatArrayOf(0f, 0.52f, 1f),
                Shader.TileMode.CLAMP
            )
            body.setShadowLayer(9f * density, 0f, 3f * density, 0x660B0925)
            canvas.drawPath(silhouette, body)
            body.clearShadowLayer()
            body.shader = null
            rim.color = 0x99FFFFFF.toInt()
            canvas.drawPath(silhouette, rim)
            shine.shader = LinearGradient(
                0f, top, 0f, top + 35f * density,
                0x88FFFFFF.toInt(), 0x00FFFFFF, Shader.TileMode.CLAMP
            )
            canvas.drawOval(
                RectF(left + 14f * density, top + 3f * density, right - 14f * density, top + 31f * density),
                shine
            )
            shine.shader = null

            if (f < 0.9f) {
                val faceCenter = lerp(w / 2f, left + 43f * density, f)
                val eyeY = top + 39f * density
                val eyeGap = lerp(11f * density, 10f * density, f)
                val eyeRadius = lerp(8.2f * density, 7.5f * density, f) * (1f - pose.blink * 0.9f)
                for (direction in listOf(-1f, 1f)) {
                    val ex = faceCenter + direction * eyeGap
                    canvas.drawCircle(ex, eyeY, eyeRadius, eyeWhite)
                    canvas.drawCircle(
                        ex + eyeGazeX * 2.1f * density,
                        eyeY + eyeGazeY * 1.8f * density,
                        eyeRadius * 0.48f,
                        pupil
                    )
                    canvas.drawCircle(ex - 1.8f * density, eyeY - 2.4f * density, 1.5f * density, eyeWhite)
                }
                val smile = Path().apply {
                    moveTo(faceCenter - 4.5f * density, eyeY + 10f * density)
                    quadTo(faceCenter, eyeY + (15f + pose.mouthOpen * 5f) * density, faceCenter + 4.5f * density, eyeY + 10f * density)
                }
                canvas.drawPath(smile, mouth)
            }
            canvas.restore()
        }

        menuLayer.invalidate()

        if (filamentReady) {
            filamentView.setDeformation(pressProgress, f, wobble, idlePulse)
            filamentView.setGaze(eyeGazeX, eyeGazeY)
            filamentView.setExpression(pose.blink, pose.mouthOpen, pose.browTilt)
            val transform = KoaRenderTransform.from(pressProgress, f)
            filamentView.scaleX = transform.scaleX * (1f + sin(phase.toDouble()).toFloat() * 0.012f + releaseBounce * 0.04f)
            filamentView.scaleY = transform.scaleY * (1f + sin(phase.toDouble() * 2).toFloat() * 0.018f - releaseBounce * 0.08f)
        }
    }

    private fun drawMenu(canvas: Canvas, w: Float, top: Float, fraction: Float) {
        val alpha = (255f * ((fraction - 0.25f) / 0.75f).coerceIn(0f, 1f)).roundToInt()
        menuText.alpha = alpha
        subText.alpha = alpha
        menuText.textSize = 12f * density
        val time = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(java.util.Date())
        val date = java.text.SimpleDateFormat("EEE, d MMM", java.util.Locale.getDefault()).format(java.util.Date())
        val center = w / 2f
        canvas.drawText(time, center, top + 39f * density, menuText)
        canvas.drawText(date, center, top + 53f * density, subText)

        val actions = listOf(
            Triple(0.08f, "C", "Chat"),
            Triple(0.195f, "V", "Vol"),
            Triple(0.31f, "W", "Wi-Fi"),
            Triple(0.425f, "B", "BT"),
            Triple(0.575f, "A", "Clock"),
            Triple(0.69f, "M", "Musik"),
            Triple(0.805f, "L", "Layar"),
            Triple(0.92f, "F", "Senter")
        )
        val circlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x44FFFFFF }
        for ((xDp, glyph, label) in actions) {
            val x = xDp * w
            val y = top + 34f * density
            canvas.drawCircle(x, y, 10.5f * density, circlePaint)
            menuText.textSize = 10f * density
            canvas.drawText(glyph, x, y + 3.5f * density, menuText)
            subText.textSize = 7f * density
            canvas.drawText(label, x, top + 56f * density, subText)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                gestureClassifier.onDown(event.rawX, event.rawY)
                releaseAnimator?.cancel()
                releaseBounce = 0f
                pressed = true
                touchDownAtMs = SystemClock.uptimeMillis()
                animationPlayer.play("touch_poke", touchDownAtMs)
                interactionState.onPress(true)
                updateGaze(event.x, event.y)
                invalidate()
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                updateGaze(event.x, event.y)
                when (val gesture = gestureClassifier.onMove(event.rawX, event.rawY)) {
                    is Gesture.Drag -> {
                        interactionState.onPress(false)
                        if (animationPlayer.currentClipId != "touch_drag") {
                            animationPlayer.play("touch_drag", SystemClock.uptimeMillis())
                        }
                        onDrag(gesture.deltaX, gesture.deltaY)
                    }
                    else -> Unit
                }
                invalidate()
                return true
            }
            MotionEvent.ACTION_UP -> {
                pressed = false
                animateRelease()
                interactionState.onPress(false)
                val gesture = gestureClassifier.onUp(event.rawX, event.rawY)
                val now = SystemClock.uptimeMillis()
                val heldLongEnough = now - touchDownAtMs >= 650L
                if (gesture == Gesture.Tap && heldLongEnough && interactionState.mode == KoaMode.SPHERE_IDLE) {
                    val emotions = listOf(
                        "emotion_love", "emotion_shy", "emotion_playful",
                        "emotion_surprised", "emotion_happy"
                    )
                    animationPlayer.play(emotions[emotionCycleIndex % emotions.size], now)
                    emotionCycleIndex++
                } else if (gesture == Gesture.Tap) {
                    when (interactionState.mode) {
                        KoaMode.SPHERE_IDLE -> animateExpanded(true)
                        KoaMode.MENU_OPEN -> {
                            val action = hitMenuAction(event.x, event.y)
                            animateExpanded(false)
                            if (action != null) {
                                animationPlayer.play(animationForAction(action), now)
                                onAction(action)
                            }
                        }
                        else -> Unit
                    }
                } else {
                    animationPlayer.play("body_recover", now)
                }
                performClick()
                invalidate()
                return true
            }
            MotionEvent.ACTION_CANCEL -> {
                pressed = false
                animateRelease()
                gestureClassifier.onUp(event.rawX, event.rawY)
                interactionState.onPress(false)
                animationPlayer.play("body_recover", SystemClock.uptimeMillis())
                invalidate()
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    private fun updateGaze(x: Float, y: Float) {
        gazeX = ((x - width / 2f) / (width / 2f)).coerceIn(-1f, 1f)
        gazeY = ((y - height / 2f) / (height / 2f)).coerceIn(-1f, 1f)
        if (filamentReady) filamentView.setGaze(gazeX, gazeY)
    }

    private fun hitMenuAction(x: Float, y: Float): MenuAction? {
        if (y < 12f * density || y > 70f * density) return null
        val centers = listOf(
            0.08f to MenuAction.CHATGPT,
            0.195f to MenuAction.VOLUME,
            0.31f to MenuAction.WIFI,
            0.425f to MenuAction.BLUETOOTH,
            0.575f to MenuAction.ALARM,
            0.69f to MenuAction.MUSIC,
            0.805f to MenuAction.BRIGHTNESS,
            0.92f to MenuAction.FLASHLIGHT
        )
        return centers.firstOrNull { (fraction, _) ->
            abs(x - width * fraction) <= 16f * density
        }?.second
    }

    private fun animateExpanded(expand: Boolean) {
        val target = if (expand) 1f else 0f
        if (expand && interactionState.mode != KoaMode.SPHERE_IDLE) return
        if (!expand && interactionState.mode != KoaMode.MENU_OPEN) return
        interactionState.onTap()
        animationPlayer.play(if (expand) "effect_menu_open" else "effect_menu_close", SystemClock.uptimeMillis())
        morphAnimator?.cancel()
        morphAnimator = ValueAnimator.ofFloat(expandedFraction, target).apply {
            duration = if (expand) 460L else 360L
            interpolator = DecelerateInterpolator()
            addUpdateListener {
                expandedFraction = it.animatedValue as Float
                widthDp = lerp(72f, menuWidthDp, expandedFraction).roundToInt()
                onWidthChanged(widthDp)
                requestLayout()
                invalidate()
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    interactionState.onTransitionFinished()
                }
            })
            start()
        }
    }

    private fun animationForAction(action: MenuAction): String = when (action) {
        MenuAction.CHATGPT -> "emotion_excited"
        MenuAction.VOLUME -> "emotion_happy"
        MenuAction.WIFI -> "emotion_curiosity"
        MenuAction.BLUETOOTH -> "emotion_curious"
        MenuAction.ALARM -> "emotion_sleepy"
        MenuAction.MUSIC -> "emotion_playful"
        MenuAction.BRIGHTNESS -> "emotion_surprised"
        MenuAction.FLASHLIGHT -> "emotion_proud"
    }

    private fun animateRelease() {
        releaseAnimator?.cancel()
        releaseAnimator = ValueAnimator.ofFloat(1f, -0.16f, 0.08f, 0f).apply {
            duration = 560L
            interpolator = DecelerateInterpolator(1.2f)
            addUpdateListener {
                releaseBounce = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    fun stopAnimations() {
        idleAnimator.cancel()
        morphAnimator?.cancel()
        releaseAnimator?.cancel()
    }

    private fun lerp(start: Float, end: Float, amount: Float): Float =
        start + (end - start) * amount
}
