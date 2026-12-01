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
                scaleX = (1f + 0.045f * press) * (1f + 5.5625f * menu),
                scaleY = (1f - 0.09f * press) * (1f + 0.25f * menu)
            )
        }
    }
}
