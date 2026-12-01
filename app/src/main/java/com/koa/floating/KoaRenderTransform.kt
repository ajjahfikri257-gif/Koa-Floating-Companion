package com.koa.floating

data class KoaRenderTransform(
    val scaleX: Float,
    val scaleY: Float
) {
    companion object {
        fun from(pressProgress: Float, menuProgress: Float): KoaRenderTransform {
            val press = pressProgress.coerceIn(0f, 1f)
            val menu = menuProgress.coerceIn(0f, 1f)
            return KoaRenderTransform(
                scaleX = (1f + 0.045f * press) * (1f + 3.95f * menu),
                scaleY = (1f - 0.09f * press) * (1f + 0.25f * menu)
            )
        }
    }
}

object KoaMorphWeights {
    fun from(
        pressProgress: Float,
        menuProgress: Float,
        wobble: Float,
        idlePulse: Float
    ): Map<String, Float> {
        val press = pressProgress.coerceIn(0f, 1f)
        val menu = menuProgress.coerceIn(0f, 1f)
        val motion = wobble.coerceIn(-1f, 1f)
        val idle = idlePulse.coerceIn(0f, 1f)
        return mapOf(
            "PressSquash" to press * 0.45f,
            "JumpStretch" to motion.coerceAtLeast(0f) * 0.3f,
            "WideStretch" to menu,
            "WobbleLeft" to ((-motion).coerceAtLeast(0f) * 1.4f).coerceIn(0f, 1f),
            "WobbleRight" to (motion.coerceAtLeast(0f) * 1.4f).coerceIn(0f, 1f),
            "Recover" to kotlin.math.abs(motion) * 0.5f,
            "IdlePulse" to idle * 0.5f
        )
    }
}
