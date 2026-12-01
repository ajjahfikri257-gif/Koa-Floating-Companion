# Koa Floating Companion — Interaction and Visual Design

**Status:** Proposed, awaiting user approval  
**Date:** 2026-12-01

## Goal

Turn the existing Android floating mascot into a small, round, touch-reactive jelly companion that can elastically transform into a camera-aware pill menu, while preserving the current native Kotlin Android application and its overlay-service architecture.

## Product decisions

- Default mascot size: 64 dp diameter; keep it compact and allow later configuration.
- Shape: spherical/circular slime at rest, never a square or capsule by default.
- Appearance: blue-to-purple gradient, semi-transparent but clearly readable, glossy highlights, soft internal light.
- Face: large cute eyes, movable pupils, small expressive mouth and subtle brows.
- Motion: idle bob, squash/stretch, elastic wobble, touch deformation, and a spring-like return to a sphere.
- Gaze: pupils follow touch position within the available overlay coordinate space; no camera capture or screen-reading is included.
- Menu: tapping the mascot stretches it horizontally into a pill near the centered front-camera cutout; the camera opening remains unobstructed. Closing the menu contracts the pill back into the spherical mascot.
- Input: tap, drag, and press/hold are supported. Dragging repositions the mascot while respecting screen bounds and the top camera region.
- App compatibility: retain native Kotlin Views and the existing foreground overlay service; do not migrate to Jetpack Compose solely for this feature.

## Architecture

### Phase 1 — Interaction foundation

- Replace the fixed 190×82 dp Canvas pill with a compact custom View whose visual bounds are driven by animation state.
- Implement touch handling for tap, drag, and long press with gesture disambiguation.
- Implement a small state machine: SPHERE_IDLE, SPHERE_PRESSED, TRANSFORMING_TO_MENU, MENU_OPEN, TRANSFORMING_TO_SPHERE.
- Draw the sphere and menu transition with Android Canvas as a functional interim renderer.
- Use spring/eased interpolation for horizontal expansion, vertical settling, squash/stretch, and return wobble.
- Keep the camera cutout visually clear using a transparent hole in the overlay drawing; validate placement on the target OPPO device.
- Make menu actions explicit and safe. Unsupported system toggles must open the relevant Android settings/system panel rather than pretending to change a setting.

### Phase 2 — 3D character renderer

- Author one reusable slime character in Blender and export GLB.
- Use morph targets/shape keys for squash, stretch, wobble, blink, and facial deformation; use bones/actions where appropriate for face controls.
- Integrate Google Filament directly into the existing Android View/service architecture, rendering through a transparent-capable surface.
- Preserve the same interaction state machine and animation controller API so the renderer can replace Canvas without rewriting gestures.
- Tune translucent jelly material for legibility and performance on the target Android device.

## Initial menu contents

- Date/time and alarm/timer entry points.
- Music playback controls where Android media sessions expose them.
- Brightness and volume controls using supported system APIs/panels.
- Flashlight and connectivity shortcuts; where direct control is restricted, open the official system panel/settings.
- Koa expression/animation picker.
- ChatGPT launch shortcut.

## Animation target

The long-term target is approximately 100 reusable clips/states, not 100 separate models. Initial implementation should prioritize the core states: idle, blink, gaze, tap reaction, press deformation, drag wobble, menu expand, menu close, and return-to-sphere.

## Constraints and non-goals

- No AI API, microphone, camera capture, or screen-reading in this phase.
- Do not claim a Canvas drawing is true 3D.
- Do not block the camera cutout with opaque pixels.
- Do not add broad permissions unless a concrete menu action requires them.
- Keep the existing compile SDK 35, min SDK 26, Java 17 baseline unless a verified dependency requirement forces a deliberate upgrade.
- Build and verify with the existing GitHub Actions debug APK workflow.

## Acceptance criteria

1. In idle state, Koa is visibly circular and approximately 64 dp across.
2. Koa remains legible with semi-transparency and large eyes.
3. Touching Koa produces visible squash and elastic recovery.
4. Pupils respond to touch position without camera access.
5. Dragging moves Koa without accidental menu activation.
6. A tap expands Koa horizontally into the menu pill; closing it restores the sphere with a spring-like wobble.
7. The centered camera cutout remains unobstructed on the target device.
8. Menu items either perform their supported action or open the appropriate Android system UI; no fake toggles.
9. Existing start/stop service and permission flow continue to work.
10. GitHub Actions builds the debug APK successfully.
