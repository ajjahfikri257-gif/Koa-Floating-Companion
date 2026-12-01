# Koa Interaction Foundation Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Implement a compact, touch-reactive circular Koa mascot that elastically expands into a camera-aware pill menu and returns to a sphere.

**Architecture:** Keep the existing native Kotlin Android app and foreground overlay service. Separate interaction state/geometry from the custom Canvas View so gesture behavior can be unit-tested and a future Filament renderer can reuse the state contract. Canvas is explicitly an interim visual renderer, not true 3D.

**Tech Stack:** Kotlin, Android View/WindowManager, Android animation APIs, JUnit 4, existing Gradle 8.9/JDK 17 GitHub Actions workflow.

**Spec:** `docs/superpowers/specs/2026-12-01-koa-jelly-companion.md`

## Global Constraints

- `compileSdk = 35`, `minSdk = 26`, Java/JVM target 17.
- Keep native Kotlin Views; do not migrate to Jetpack Compose.
- Resting Koa diameter is 64 dp.
- Use semi-transparent blue-purple body with legible large eyes.
- No camera capture, microphone, AI API, or screen-reading.
- Keep the centered camera cutout unobstructed.
- Never present restricted Android toggles as if they succeeded; open official system UI where required.
- True 3D/GLB/Filament is a separate follow-up plan.

## Review Focus

- Tap-versus-drag ambiguity: dragging must not open the menu.
- Overlay bounds and display cutout: mascot/menu must remain on-screen and not cover the camera opening.
- Repeated/rapid taps: transitions must not leave the view in an invalid state.
- Service destruction during animation: animators and overlay view must be released.
- Android API restrictions: unavailable controls must route to system panels/settings rather than fake state changes.

---

### Task 1: Testable interaction state and geometry

**Files:**
- Create: `app/src/main/java/com/koa/floating/KoaInteractionState.kt`
- Create: `app/src/test/java/com/koa/floating/KoaInteractionStateTest.kt`
- Modify: `app/build.gradle.kts`

**Interfaces:**
- Produces `enum class KoaMode { SPHERE_IDLE, SPHERE_PRESSED, TRANSFORMING_TO_MENU, MENU_OPEN, TRANSFORMING_TO_SPHERE }`.
- Produces `data class KoaGeometry(val widthFactor: Float, val heightFactor: Float, val verticalOffsetDp: Float)`.
- Produces `class KoaInteractionState` with `val mode: KoaMode`, `fun onTap(): KoaMode`, `fun onTransitionFinished(): KoaMode`, `fun onPress(isPressed: Boolean): KoaMode`, and `fun geometry(progress: Float): KoaGeometry`.

- [ ] Add JUnit 4 test dependency and tests for initial sphere state, tap-to-menu transition, menu-close transition, press/release, clamped progress, and repeated taps during transition.
- [ ] Run `./gradlew testDebugUnitTest`; confirm new tests fail before implementation.
- [ ] Implement the state machine and deterministic geometry mapping; keep transitions explicit and make repeated taps resolve safely.
- [ ] Run `./gradlew testDebugUnitTest`; all state tests pass.

### Task 2: Circular jelly mascot view and gesture recognition

**Files:**
- Create: `app/src/main/java/com/koa/floating/KoaSlimeView.kt`
- Create: `app/src/test/java/com/koa/floating/KoaGestureClassifierTest.kt`
- Modify: `app/src/main/java/com/koa/floating/KoaInteractionState.kt`

**Interfaces:**
- Produces `class KoaGestureClassifier(touchSlopPx: Float)` with `fun onDown(x: Float, y: Float)`, `fun onMove(x: Float, y: Float): Gesture`, and `fun onUp(x: Float, y: Float): Gesture`.
- `Gesture` is a sealed result for `Tap`, `Drag(deltaX: Float, deltaY: Float)`, and `None`.
- `KoaSlimeView(context, callbacks)` renders the 64 dp sphere and exposes callbacks for tap, drag, and press state.

- [ ] Write classifier tests proving movement below touch slop is a tap, movement beyond touch slop is a drag, and drag release never emits tap.
- [ ] Run `./gradlew testDebugUnitTest`; confirm classifier tests fail.
- [ ] Implement classifier and custom Canvas view with translucent gradient, glossy highlight, large eyes, pupils, small mouth, idle bob, press squash, drag wobble, and elastic recovery.
- [ ] Run `./gradlew testDebugUnitTest`; classifier and state tests pass.

### Task 3: Overlay positioning and pill transformation

**Files:**
- Modify: `app/src/main/java/com/koa/floating/MascotOverlayService.kt`
- Modify: `app/src/main/java/com/koa/floating/KoaSlimeView.kt`

**Interfaces:**
- Service owns the `WindowManager.LayoutParams`, display bounds, overlay attachment, and ChatGPT launch callback.
- View owns visual rendering and reports user intent; it does not directly start activities or mutate window parameters.
- Menu mode is represented by the shared `KoaInteractionState`.

- [ ] Add tests for geometry interpolation endpoints: sphere width/height factors at progress 0 and expanded pill width at progress 1.
- [ ] Implement WindowManager resizing/position updates driven by transition progress, with screen-bound clamping and a clear camera-cutout opening.
- [ ] Add pill menu layout for date/time, timer/alarm entry point, media controls entry point, brightness/volume panels, flashlight/connectivity shortcuts, animation picker entry point, and ChatGPT shortcut.
- [ ] Use supported Android intents/system panels for restricted actions; omit unsupported direct toggles rather than showing false success.
- [ ] Verify service start/stop and overlay removal still work; ensure animation callbacks stop on destroy.

### Task 4: Build and device verification

**Files:**
- Modify only if required: `.github/workflows/build-apk.yml`
- No additional source changes unless verification exposes a defect.

- [ ] Run `./gradlew testDebugUnitTest assembleDebug` using the repository's existing JDK 17/Gradle workflow.
- [ ] Run the GitHub Actions debug APK workflow and confirm both build and artifact upload succeed.
- [ ] Install on the OPPO A60 / Android 10 and verify 64 dp idle sphere, touch deformation, eye gaze, tap expansion, drag behavior, camera visibility, menu actions, and close-to-sphere recovery.
- [ ] Record device-only limitations explicitly; do not mark visual/cutout verification complete without testing on device.

## Follow-up scope (not part of this plan)

Create a separate plan for the Blender GLB asset, morph targets/rig/actions, Google Filament integration, transparent rendering surface, performance tuning, and the long-term animation library.
