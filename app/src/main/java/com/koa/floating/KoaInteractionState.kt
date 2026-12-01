package com.koa.floating

enum class KoaMode {
    SPHERE_IDLE,
    SPHERE_PRESSED,
    TRANSFORMING_TO_MENU,
    MENU_OPEN,
    TRANSFORMING_TO_SPHERE
}

data class KoaGeometry(
    val widthFactor: Float,
    val heightFactor: Float,
    val verticalOffsetDp: Float
)

/**
 * Deterministic interaction state shared by the overlay and its renderer.
 * Animation time is supplied by the view; this class owns only semantic state
 * and normalized geometry so a future 3D renderer can reuse the same contract.
 */
class KoaInteractionState {
    var mode: KoaMode = KoaMode.SPHERE_IDLE
        private set

    fun onTap(): KoaMode {
        mode = when (mode) {
            KoaMode.SPHERE_IDLE, KoaMode.SPHERE_PRESSED -> KoaMode.TRANSFORMING_TO_MENU
            KoaMode.MENU_OPEN -> KoaMode.TRANSFORMING_TO_SPHERE
            KoaMode.TRANSFORMING_TO_MENU, KoaMode.TRANSFORMING_TO_SPHERE -> mode
        }
        return mode
    }

    fun onTransitionFinished(): KoaMode {
        mode = when (mode) {
            KoaMode.TRANSFORMING_TO_MENU -> KoaMode.MENU_OPEN
            KoaMode.TRANSFORMING_TO_SPHERE -> KoaMode.SPHERE_IDLE
            else -> mode
        }
        return mode
    }

    fun onPress(isPressed: Boolean): KoaMode {
        mode = when {
            isPressed && mode == KoaMode.SPHERE_IDLE -> KoaMode.SPHERE_PRESSED
            !isPressed && mode == KoaMode.SPHERE_PRESSED -> KoaMode.SPHERE_IDLE
            else -> mode
        }
        return mode
    }

    fun geometry(progress: Float): KoaGeometry {
        val p = progress.coerceIn(0f, 1f)
        return KoaGeometry(
            widthFactor = 1f + (4.2f - 1f) * p,
            heightFactor = 1f + (1.25f - 1f) * p,
            verticalOffsetDp = -3f * p
        )
    }
}
