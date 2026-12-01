# Koa 3D Jelly Renderer Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox ([]) syntax.

**Goal:** Replace the interim Canvas mascot with one lightweight, animated 3D jelly character in the existing Android floating overlay.

**Architecture:** Keep the native Kotlin service, interaction state machine, gesture classifier, and separate menu layer. Add a Filament-backed transparent TextureView renderer that loads one GLB character and maps interaction states to model morph targets and facial controls.

**Tech Stack:** Kotlin, Android Views/WindowManager, Google Filament 1.81.0, glTF 2.0/GLB, Blender Python export script, JUnit 4, GitHub Actions, JDK 17.

**Spec:** docs/superpowers/specs/2026-12-01-koa-3d-renderer.md

## Global Constraints

- compileSdk = 37, minSdk = 26, Java/JVM target 17.
- Keep native Kotlin Views; do not migrate to Jetpack Compose.
- Resting mascot diameter is approximately 64 dp.
- Preserve existing KoaInteractionState, KoaGestureClassifier, and overlay bounds behavior.
- Use Filament artifacts pinned consistently to 1.81.0.
- No camera capture, microphone, screen-reading, AI API, or broad new permissions.
- Menu text and hit targets remain separate from the 3D render.
- A CI build does not count as visual verification on OPPO A60 / Android 10.

## Review Focus

- Transparent TextureView compositing over arbitrary app content and Android 10 OEM behavior.
- GLB loading failures or missing/corrupt assets must fail visibly and safely, not crash the foreground service.
- Filament resource lifecycle on service stop, overlay detach, screen-off, and recreation.
- Transparent PBR material sorting and legibility on bright/dark backgrounds.
- GPU/CPU load and frame scheduling on a mid-range Android device.

---

### Task 1: Filament dependency and renderer lifecycle shell

**Files:**
- Modify: app/build.gradle.kts
- Create: app/src/main/java/com/koa/floating/render/KoaFilamentRenderer.kt
- Create: app/src/main/java/com/koa/floating/render/KoaRenderSurface.kt
- Test: app/src/test/java/com/koa/floating/render/KoaRenderConfigTest.kt

**Interfaces:**
- KoaRenderSurface(context, renderer) owns TextureView lifecycle callbacks and forwards surface availability/size changes.
- KoaFilamentRenderer(context) exposes attach(surface: Surface), resize(width: Int, height: Int), setAnimationState(state: KoaRenderState), pause(), and idempotent destroy().
- KoaRenderState contains normalized idle/press/menu progress and gaze coordinates; it is renderer-only data and has no Android service actions.

- [ ] Add filament-android:1.81.0, gltfio-android:1.81.0, and filament-utils-android:1.81.0 from Maven Central.
- [ ] Add tests for render-state clamping and lifecycle idempotence where testable without Android GPU.
- [ ] Implement Filament initialization, engine/renderer/scene/view/camera setup, transparent TextureView surface attachment, resize, pause, and deterministic resource destruction.
- [ ] Run gradle testDebugUnitTest; expected: all unit tests pass.
- [ ] Run gradle assembleDebug; expected: APK compiles with Filament Android artifacts.

### Task 2: Build the single Koa GLB asset

**Files:**
- Create: tools/blender/create_koa_model.py
- Create: app/src/main/assets/models/koa.glb (generated build asset)
- Modify: .github/workflows/build-apk.yml

**Interfaces:**
- Blender script runs headlessly and exports app/src/main/assets/models/koa.glb.
- Asset contains one spherical blue-purple jelly body, face nodes, PBR material, and named morph targets matching the renderer contract.

- [ ] Add a deterministic Blender Python script that creates the base sphere, face components, eye/pupil controls, and named morph targets.
- [ ] Export a GLB and validate that it is a non-empty glTF 2.0 binary with the required node and morph-target names.
- [ ] Add a CI asset-generation step using a pinned Blender version before Gradle packaging.
- [ ] Add a lightweight asset validation script/test that fails if the GLB is missing or required morph targets are absent.
- [ ] Run CI asset generation and gradle assembleDebug; expected: the GLB is packaged in the APK.

### Task 3: GLB loading and model animation bridge

**Files:**
- Create: app/src/main/java/com/koa/floating/render/KoaModelController.kt
- Modify: app/src/main/java/com/koa/floating/render/KoaFilamentRenderer.kt
- Test: app/src/test/java/com/koa/floating/render/KoaAnimationMappingTest.kt

**Interfaces:**
- KoaModelController loads the packaged GLB using Filament gltfio and exposes setMorph(name: String, weight: Float), setGaze(x: Float, y: Float), playClip(name: String), and destroy().
- KoaAnimationMapping maps semantic Koa states to stable model morph/clip names; unknown optional clips safely no-op.

- [ ] Write tests for state-to-morph mapping, clamped weights, and missing optional animation behavior.
- [ ] Load the GLB from Android assets, create renderable entities, upload resources, and render the model.
- [ ] Implement idle breathing/bobbing, blink, gaze, press squash, drag wobble, menu wide-stretch, and spring-back mappings.
- [ ] Verify missing model or animation data produces a controlled fallback and a diagnostic log rather than crashing the overlay.
- [ ] Run gradle testDebugUnitTest assembleDebug; expected: all tests pass and APK builds.

### Task 4: Replace Canvas body while preserving overlay/menu interaction

**Files:**
- Modify: app/src/main/java/com/koa/floating/MascotOverlayService.kt
- Create: app/src/main/java/com/koa/floating/KoaMenuOverlayView.kt
- Modify: existing renderer tests as needed.

**Interfaces:**
- Service owns overlay window sizing, position, lifecycle, and menu actions.
- Filament renderer owns only 3D rendering and model animation.
- Menu overlay owns date/time labels, controls, hit testing, and menu accessibility.
- Existing gesture classifier and interaction state remain the source of truth.

- [ ] Replace the Canvas body with the transparent Filament surface and keep a separate menu overlay above it.
- [ ] Drive model morph progress and overlay width from the same transition progress.
- [ ] Keep the camera opening transparent and preserve the current screen-bound clamping.
- [ ] Ensure tap, drag, press, menu actions, and service stop remain functional.
- [ ] Run the complete unit test suite and debug APK build; expected: all pass.

### Task 5: Performance and device verification

**Files:**
- Modify only if verification exposes a defect.
- Update: README.md with actual renderer status and device limitations.

- [ ] Verify APK size and ABI packaging; keep only required native libraries where safe.
- [ ] Verify frame loop pauses when detached and releases all Filament resources on stop.
- [ ] Run GitHub Actions and confirm test, build, and artifact upload steps pass.
- [ ] Install on OPPO A60 / Android 10 and verify transparency, sphere size, face legibility, touch deformation, menu morph, cutout visibility, and thermal/battery behavior.
- [ ] Mark device-only acceptance criteria complete only after actual phone testing.

## Remaining verification milestone

The 100-clip procedural animation catalog is implemented in Kotlin and drives the shared GLB morph targets and face transforms. Remaining work is device-side visual/performance verification and tuning on OPPO A60. Keep one GLB model with reusable morph targets and clips, not multiple character models.
