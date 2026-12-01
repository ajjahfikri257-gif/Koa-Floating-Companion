package com.koa.floating

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

enum class KoaAnimationCategory {
    IDLE, EMOTION, BODY, TOUCH, GAZE, EFFECT
}

data class KoaAnimationPose(
    val press: Float = 0f,
    val wobble: Float = 0f,
    val idlePulse: Float = 0f,
    val gazeX: Float = 0f,
    val gazeY: Float = 0f,
    val blink: Float = 0f,
    val mouthOpen: Float = 0f,
    val browTilt: Float = 0f
)

data class KoaAnimationKeyframe(
    val time: Float,
    val pose: KoaAnimationPose
)

data class KoaAnimationClip(
    val id: String,
    val category: KoaAnimationCategory,
    val durationMs: Long,
    val loop: Boolean,
    val keyframes: List<KoaAnimationKeyframe>
)

object KoaAnimationCatalog {
    private val names = listOf(
        KoaAnimationCategory.IDLE to listOf(
            "idle_breathe", "idle_bob", "idle_sway_left", "idle_sway_right",
            "idle_blink", "idle_double_blink", "idle_look_up", "idle_look_down",
            "idle_look_left", "idle_look_right", "idle_sleepy", "idle_curiosity",
            "idle_stretch", "idle_yawn", "idle_shiver", "idle_hop",
            "idle_pulse", "idle_wiggle", "idle_peek", "idle_rest"
        ),
        KoaAnimationCategory.EMOTION to listOf(
            "emotion_happy", "emotion_excited", "emotion_shy", "emotion_curious",
            "emotion_surprised", "emotion_sad", "emotion_angry", "emotion_annoyed",
            "emotion_sleepy", "emotion_confused", "emotion_embarrassed", "emotion_love",
            "emotion_proud", "emotion_worried", "emotion_playful", "emotion_smug",
            "emotion_disappointed", "emotion_scared", "emotion_relaxed", "emotion_determined"
        ),
        KoaAnimationCategory.BODY to listOf(
            "body_squash", "body_stretch", "body_bounce", "body_wobble_left",
            "body_wobble_right", "body_roll_left", "body_roll_right", "body_twist",
            "body_wave", "body_hop", "body_double_hop", "body_drop",
            "body_spring", "body_shake", "body_tilt_left", "body_tilt_right",
            "body_pulse", "body_float", "body_recover", "body_spin"
        ),
        KoaAnimationCategory.TOUCH to listOf(
            "touch_poke", "touch_double_poke", "touch_hold", "touch_pat",
            "touch_tickle", "touch_flick_left", "touch_flick_right", "touch_drag",
            "touch_drag_up", "touch_drag_down", "touch_tap", "touch_press",
            "touch_release", "touch_scratch", "touch_boing"
        ),
        KoaAnimationCategory.GAZE to listOf(
            "gaze_follow_finger", "gaze_left", "gaze_right", "gaze_up",
            "gaze_down", "gaze_upper_left", "gaze_upper_right", "gaze_lower_left",
            "gaze_lower_right", "gaze_scan", "gaze_glance_left", "gaze_glance_right",
            "gaze_peek_up", "gaze_track_fast", "gaze_track_slow"
        ),
        KoaAnimationCategory.EFFECT to listOf(
            "effect_glow", "effect_pulse", "effect_ripple", "effect_sparkle",
            "effect_shimmer", "effect_menu_open", "effect_menu_close", "effect_warp",
            "effect_rebound", "effect_soft_fade"
        )
    )

    val clips: List<KoaAnimationClip> = buildList {
        var globalIndex = 0
        names.forEach { (category, ids) ->
            ids.forEach { id ->
                val index = globalIndex++
                val loop = category == KoaAnimationCategory.IDLE ||
                    (category == KoaAnimationCategory.GAZE && id == "gaze_follow_finger")
                val duration = when (category) {
                    KoaAnimationCategory.IDLE -> 1_500L + (index % 5) * 180L
                    KoaAnimationCategory.EMOTION -> 850L + (index % 4) * 140L
                    KoaAnimationCategory.BODY -> 700L + (index % 6) * 120L
                    KoaAnimationCategory.TOUCH -> 520L + (index % 5) * 110L
                    KoaAnimationCategory.GAZE -> 900L + (index % 4) * 160L
                    KoaAnimationCategory.EFFECT -> 650L + (index % 5) * 130L
                }
                add(
                    KoaAnimationClip(
                        id = id,
                        category = category,
                        durationMs = duration,
                        loop = loop,
                        keyframes = createKeyframes(category, index)
                    )
                )
            }
        }
    }

    private val byId by lazy(LazyThreadSafetyMode.PUBLICATION) { clips.associateBy { it.id } }

    fun find(id: String): KoaAnimationClip? = byId[id]

    private fun createKeyframes(
        category: KoaAnimationCategory,
        index: Int
    ): List<KoaAnimationKeyframe> {
        val phase = (index % 9) * 0.37f
        return listOf(0f, 0.25f, 0.5f, 0.75f, 1f).map { progress ->
            val angle = progress * (2.0 * PI).toFloat() + phase
            val wave = sin(angle.toDouble()).toFloat()
            val cosine = cos(angle.toDouble()).toFloat()
            val envelope = sin(progress * PI.toFloat()).coerceAtLeast(0f)
            val pulse = abs(wave)
            val direction = ((index % 5) - 2) / 2f
            val pose = when (category) {
                KoaAnimationCategory.IDLE -> KoaAnimationPose(
                    wobble = wave * 0.18f,
                    idlePulse = (0.38f + wave * 0.18f).coerceIn(0f, 1f),
                    gazeX = cosine * 0.24f,
                    gazeY = wave * 0.16f,
                    blink = if ((index % 3 == 0) && progress == 0.5f) 0.9f else 0f,
                    mouthOpen = if (index % 7 == 3) pulse * 0.12f else 0f
                )
                KoaAnimationCategory.EMOTION -> KoaAnimationPose(
                    wobble = wave * 0.22f * envelope,
                    idlePulse = pulse * 0.45f,
                    gazeX = direction * 0.48f,
                    gazeY = if (index % 2 == 0) -0.18f else 0.2f,
                    blink = if (index % 4 == 2) envelope * 0.72f else 0f,
                    mouthOpen = ((index % 5) / 4f) * envelope,
                    browTilt = direction * 0.65f * envelope
                )
                KoaAnimationCategory.BODY -> KoaAnimationPose(
                    press = (pulse * envelope * 0.82f).coerceIn(0f, 1f),
                    wobble = wave * 0.82f * envelope,
                    idlePulse = pulse,
                    gazeX = direction * 0.2f,
                    blink = if (index % 6 == 0) envelope * 0.6f else 0f
                )
                KoaAnimationCategory.TOUCH -> KoaAnimationPose(
                    press = (if (progress < 0.5f) progress * 1.7f else (1f - progress) * 1.7f)
                        .coerceIn(0f, 1f),
                    wobble = wave * 0.9f * envelope,
                    idlePulse = pulse * 0.7f,
                    gazeX = direction * 0.6f,
                    gazeY = -0.12f,
                    blink = if (index % 3 == 0) envelope * 0.8f else 0f,
                    mouthOpen = if (index % 4 == 0) envelope * 0.35f else 0f,
                    browTilt = direction * 0.4f * envelope
                )
                KoaAnimationCategory.GAZE -> KoaAnimationPose(
                    wobble = wave * 0.08f,
                    idlePulse = 0.3f,
                    gazeX = (cosine * 0.82f + direction * 0.12f).coerceIn(-1f, 1f),
                    gazeY = (wave * 0.78f).coerceIn(-1f, 1f),
                    blink = if (index % 5 == 0 && progress == 0.5f) 0.75f else 0f
                )
                KoaAnimationCategory.EFFECT -> KoaAnimationPose(
                    press = pulse * 0.35f * envelope,
                    wobble = wave * 0.68f * envelope,
                    idlePulse = (1f - abs(progress * 2f - 1f)).coerceIn(0f, 1f),
                    gazeX = direction * 0.22f,
                    blink = if (index % 2 == 0) envelope * 0.45f else 0f,
                    mouthOpen = if (index % 3 == 1) envelope * 0.28f else 0f
                )
            }
            KoaAnimationKeyframe(progress, pose)
        }
    }
}

class KoaAnimationPlayer {
    private var activeClip: KoaAnimationClip? = null
    private var startedAtMs = 0L

    val currentClipId: String?
        get() = activeClip?.id

    fun play(id: String, nowMs: Long): Boolean {
        val clip = KoaAnimationCatalog.find(id) ?: return false
        activeClip = clip
        startedAtMs = nowMs
        return true
    }

    fun isFinished(nowMs: Long): Boolean {
        val clip = activeClip ?: return true
        return !clip.loop && nowMs - startedAtMs >= clip.durationMs
    }

    fun sample(nowMs: Long): KoaAnimationPose {
        val clip = activeClip ?: return KoaAnimationPose()
        val elapsed = (nowMs - startedAtMs).coerceAtLeast(0L)
        val progress = if (clip.loop) {
            (elapsed % clip.durationMs).toFloat() / clip.durationMs.toFloat()
        } else {
            (elapsed.toFloat() / clip.durationMs.toFloat()).coerceIn(0f, 1f)
        }
        return interpolate(clip.keyframes, progress)
    }

    private fun interpolate(
        frames: List<KoaAnimationKeyframe>,
        progress: Float
    ): KoaAnimationPose {
        if (progress <= frames.first().time) return frames.first().pose
        if (progress >= frames.last().time) return frames.last().pose
        val nextIndex = frames.indexOfFirst { it.time >= progress }.coerceAtLeast(1)
        val before = frames[nextIndex - 1]
        val after = frames[nextIndex]
        val amount = ((progress - before.time) / (after.time - before.time)).coerceIn(0f, 1f)
        fun mix(a: Float, b: Float) = a + (b - a) * amount
        return KoaAnimationPose(
            press = mix(before.pose.press, after.pose.press),
            wobble = mix(before.pose.wobble, after.pose.wobble),
            idlePulse = mix(before.pose.idlePulse, after.pose.idlePulse),
            gazeX = mix(before.pose.gazeX, after.pose.gazeX),
            gazeY = mix(before.pose.gazeY, after.pose.gazeY),
            blink = mix(before.pose.blink, after.pose.blink),
            mouthOpen = mix(before.pose.mouthOpen, after.pose.mouthOpen),
            browTilt = mix(before.pose.browTilt, after.pose.browTilt)
        )
    }
}
