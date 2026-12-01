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
    private data class TrackedFacePart(val instance: Int, val baseTransform: FloatArray, val kind: String)
    private var trackedPupils: List<TrackedPupil> = emptyList()
    private var trackedFaceParts: List<TrackedFacePart> = emptyList()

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
        trackedFaceParts = emptyList()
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
                    val transformManager = viewer.engine.transformManager
                    val transformInstance = transformManager.getInstance(entity)
                    if (transformInstance != 0) {
                        val baseTransform = transformManager.getTransform(transformInstance, FloatArray(16))
                        if (nodeName.contains("Pupil") || nodeName.contains("Glint")) {
                            trackedPupils = trackedPupils + TrackedPupil(transformInstance, baseTransform)
                        }
                        val kind = when {
                            nodeName.startsWith("Koa_Eye_") -> "eye"
                            nodeName.startsWith("Koa_Pupil_") || nodeName.startsWith("Koa_Glint_") -> "eye_detail"
                            nodeName == "Koa_Smile" -> "mouth"
                            nodeName == "Koa_Brow_L" -> "brow_left"
                            nodeName == "Koa_Brow_R" -> "brow_right"
                            else -> null
                        }
                        if (kind != null) {
                            trackedFaceParts = trackedFaceParts + TrackedFacePart(
                                transformInstance,
                                baseTransform,
                                kind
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

    fun setExpression(blink: Float, mouthOpen: Float, browTilt: Float) {
        val viewer = modelViewer ?: return
        val transformManager = viewer.engine.transformManager
        val blinkAmount = blink.coerceIn(0f, 1f)
        val mouthAmount = mouthOpen.coerceIn(0f, 1f)
        val browAmount = browTilt.coerceIn(-1f, 1f)
        trackedFaceParts.forEach { part ->
            val transform = if (part.kind == "eye_detail") {
                transformManager.getTransform(part.instance, FloatArray(16))
            } else {
                part.baseTransform.copyOf()
            }
            when (part.kind) {
                "eye", "eye_detail" -> transform[10] = part.baseTransform[10] * (1f - 0.94f * blinkAmount)
                "mouth" -> {
                    transform[10] = part.baseTransform[10] * (1f + 1.25f * mouthAmount)
                    transform[0] = part.baseTransform[0] * (1f + 0.18f * mouthAmount)
                }
                "brow_left" -> android.opengl.Matrix.rotateM(transform, 0, browAmount * 12f, 0f, 1f, 0f)
                "brow_right" -> android.opengl.Matrix.rotateM(transform, 0, -browAmount * 12f, 0f, 1f, 0f)
            }
            runCatching { transformManager.setTransform(part.instance, transform) }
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
