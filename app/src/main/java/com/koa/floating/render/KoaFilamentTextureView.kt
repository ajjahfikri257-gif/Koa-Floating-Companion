package com.koa.floating.render

import android.content.Context
import android.util.AttributeSet
import android.util.Log
import android.view.Choreographer
import android.view.TextureView
import com.google.android.filament.Filament
import com.google.android.filament.IndirectLight
import com.google.android.filament.Renderer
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
    private var ambientLight: IndirectLight? = null
    private var framePosted = false
    private var morphEntityInstance: Int = 0
    private var morphTargetNames: Array<String> = emptyArray()
    private data class TrackedPupil(val instance: Int, val baseTransform: FloatArray)
    private var trackedPupils: List<TrackedPupil> = emptyList()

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
        modelViewer?.let { viewer ->
            ambientLight?.let { light ->
                viewer.scene.indirectLight = null
                viewer.engine.destroyIndirectLight(light)
            }
        }
        ambientLight = null
        // ModelViewer registers its own detach listener and destroys all Filament
        // resources after this view leaves the window.
        modelViewer = null
        morphEntityInstance = 0
        morphTargetNames = emptyArray()
        trackedPupils = emptyList()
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
            viewer.view.blendMode = com.google.android.filament.View.BlendMode.TRANSLUCENT
            viewer.renderer.setClearOptions(
                Renderer.ClearOptions(doubleArrayOf(0.0, 0.0, 0.0, 0.0), 0, true, false)
            )
            val bytes = context.assets.open("models/koa.glb").use { it.readBytes() }
            val buffer = ByteBuffer.allocateDirect(bytes.size).apply {
                put(bytes)
                flip()
            }
            viewer.loadModelGlb(buffer)
            check(viewer.asset != null) { "Koa GLB could not be loaded" }
            viewer.transformToUnitCube()
            viewer.cameraFocalLength = 20f
            ambientLight = IndirectLight.Builder()
                .irradiance(1, floatArrayOf(0.55f, 0.55f, 0.72f))
                .intensity(24_000f)
                .build(viewer.engine)
            viewer.scene.indirectLight = ambientLight
            val asset = viewer.asset
            if (asset != null) {
                for (entity in asset.entities) {
                    val names = asset.getMorphTargetNames(entity)
                    val instance = viewer.engine.renderableManager.getInstance(entity)
                    if (names.isNotEmpty() && instance != 0) {
                        morphEntityInstance = instance
                        morphTargetNames = names
                    }
                    val nodeName = asset.getName(entity).orEmpty()
                    if (nodeName.contains("Pupil") || nodeName.contains("Glint")) {
                        val transformManager = viewer.engine.transformManager
                        val transformInstance = transformManager.getInstance(entity)
                        if (transformInstance != 0) {
                            trackedPupils = trackedPupils + TrackedPupil(
                                transformInstance,
                                transformManager.getTransform(transformInstance, FloatArray(16))
                            )
                        }
                    }
                }
            }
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

    fun setGaze(x: Float, y: Float) {
        val viewer = modelViewer ?: return
        val transformManager = viewer.engine.transformManager
        val horizontal = x.coerceIn(-1f, 1f) * 0.045f
        val vertical = y.coerceIn(-1f, 1f) * -0.045f
        trackedPupils.forEach { pupil ->
            val transform = pupil.baseTransform.copyOf()
            transform[12] += horizontal
            transform[14] += vertical
            runCatching { transformManager.setTransform(pupil.instance, transform) }
        }
    }

    fun setDeformation(press: Float, menu: Float, wobble: Float, idlePulse: Float) {
        val viewer = modelViewer ?: return
        val instance = morphEntityInstance
        if (instance == 0 || morphTargetNames.isEmpty()) return
        val weightsByName = com.koa.floating.KoaMorphWeights.from(press, menu, wobble, idlePulse)
        val weights = FloatArray(morphTargetNames.size)
        morphTargetNames.forEachIndexed { index, name ->
            weights[index] = weightsByName[name] ?: 0f
        }
        runCatching {
            viewer.engine.renderableManager.setMorphWeights(instance, weights)
        }.onFailure { error ->
            Log.w(TAG, "Morph target update unavailable; keeping transform animation", error)
            morphEntityInstance = 0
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
