package com.koa.floating.render

import android.content.Context
import android.util.AttributeSet
import android.util.Log
import android.view.Choreographer
import android.view.TextureView
import com.google.android.filament.Filament
import com.google.android.filament.android.UiHelper
import com.google.android.filament.utils.ModelViewer
import java.nio.ByteBuffer

/**
 * Transparent GLB renderer. ModelViewer owns the Filament engine and releases it
 * when TextureView detaches; this view only owns its frame callback.
 */
class KoaFilamentTextureView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    private val onModelStateChanged: (Boolean) -> Unit = {}
) : TextureView(context, attrs), Choreographer.FrameCallback {

    private var modelViewer: ModelViewer? = null
    private var framePosted = false

    init {
        isOpaque = false
        isClickable = false
        isFocusable = false
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        createViewer()
    }

    override fun onDetachedFromWindow() {
        stopFrames()
        // ModelViewer registers its own detach listener and destroys all Filament
        // resources after this view leaves the window.
        modelViewer = null
        onModelStateChanged(false)
        super.onDetachedFromWindow()
    }

    private fun createViewer() {
        if (modelViewer != null) return
        try {
            Filament.init()
            val helper = UiHelper(UiHelper.ContextErrorPolicy.DONT_CHECK).apply {
                isOpaque = false
            }
            val viewer = ModelViewer(this, uiHelper = helper)
            modelViewer = viewer
            val bytes = context.assets.open("models/koa.glb").use { it.readBytes() }
            val buffer = ByteBuffer.allocateDirect(bytes.size).apply {
                put(bytes)
                flip()
            }
            viewer.loadModelGlb(buffer)
            check(viewer.asset != null) { "Koa GLB could not be loaded" }
            viewer.transformToUnitCube()
            viewer.cameraFocalLength = 20f
            onModelStateChanged(true)
            postFrame()
        } catch (error: Exception) {
            Log.e(TAG, "Unable to initialize Koa 3D model", error)
            stopFrames()
            onModelStateChanged(false)
        } catch (error: LinkageError) {
            Log.e(TAG, "Filament native library is unavailable", error)
            stopFrames()
            onModelStateChanged(false)
        }
    }

    override fun doFrame(frameTimeNanos: Long) {
        framePosted = false
        val viewer = modelViewer ?: return
        try {
            viewer.render(frameTimeNanos)
            postFrame()
        } catch (error: Exception) {
            Log.e(TAG, "Koa 3D frame failed; stopping renderer", error)
            stopFrames()
            onModelStateChanged(false)
        }
    }

    private fun postFrame() {
        if (!framePosted && isAttachedToWindow && modelViewer != null) {
            framePosted = true
            Choreographer.getInstance().postFrameCallback(this)
        }
    }

    private fun stopFrames() {
        if (framePosted) {
            Choreographer.getInstance().removeFrameCallback(this)
            framePosted = false
        }
    }

    companion object {
        private const val TAG = "KoaFilamentView"
    }
}
