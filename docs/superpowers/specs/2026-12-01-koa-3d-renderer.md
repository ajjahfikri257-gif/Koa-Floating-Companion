# Koa 3D Jelly Renderer — Design Specification

**Status:** Proposed implementation design
**Date:** 2026-12-01

## Goal

Replace the interim Canvas illustration with one real-time 3D Koa character rendered in the existing Android floating overlay. Preserve the small circular resting form, touch behavior, and elastic horizontal transformation into the camera-aware pill menu.

## Approved visual requirements

- Resting body is a small sphere, approximately 64 dp in diameter.
- Blue-to-purple gradient, glossy surface, semi-transparent jelly appearance that remains clearly legible.
- Large cute eyes with independently moving pupils, expressive mouth and brows.
- Body deformation is elastic: press, squash, stretch, wobble, and spring-back to a sphere.
- Eyes follow touch position. No camera capture, screen-reading, microphone, or AI API.
- The menu expands horizontally; the camera cutout stays unobstructed.
- The menu and mascot remain small enough not to obscure normal screen content.

## Architecture decisions

- Keep the existing native Kotlin Android app, WindowManager foreground overlay, Java 17, minSdk 26, targetSdk 35, and compileSdk 37.
- Build with Android Gradle Plugin 9.1.1, Gradle 9.3.1, and Kotlin Gradle Plugin 2.4.21; built-in Kotlin is disabled to retain the explicit Kotlin plugin.
- Use Google Filament directly, not SceneView/Compose. Filament is a real-time PBR renderer with Android Java APIs and glTF 2.0 loading. The current app does not use Compose, so a direct integration avoids an unnecessary UI migration.
- Use a transparent-capable TextureView hosted inside the overlay. Filament officially supports rendering to TextureView; its Android samples also demonstrate transparent rendering with SurfaceView. The overlay implementation must be tested on the target OPPO device because compositor behavior varies by Android/OEM.
- Pin all Filament Android artifacts to version 1.81.0 for reproducible builds. Keep the engine, glTF loader, and utility artifacts on the exact same version.
- Use a single GLB character asset. The body uses morph targets for squash/stretch/wobble; facial parts use separate nodes and/or animation channels so eyes, pupils, mouth, and brows can be animated independently.
- Keep the existing KoaInteractionState and gesture classifier as the renderer-independent interaction contract. Rendering code consumes state/progress; it must not own Android actions or window positioning.
- Keep menu UI and hit targets in a separate Android overlay view/layer so text, controls, and touch handling remain crisp and accessible while the 3D model morphs underneath.

## Character asset pipeline

- Author the single reusable character in Blender and export glTF 2.0 binary (.glb).
- The base mesh must be spherical at rest, with sufficient topology for smooth deformation.
- Required initial morph targets: PressSquash, JumpStretch, WideStretch, WobbleLeft, WobbleRight, and Recover.
- Required face controls: blink, gaze left/right/up/down, pupil tracking, happy, surprised, sad, and annoyed.
- The initial model includes a 100-clip procedural animation catalog across idle, emotion, body motion, touch, gaze, and effect groups. Clips reuse the seven body morph targets and independent face transforms; they do not require separate character models.
- The model must stay lightweight: low polygon count, compressed textures where practical, and no unnecessary high-resolution maps.

## Renderer lifecycle

- Initialize Filament once per renderer instance before creating engine resources.
- Create and destroy engine, renderer, scene, camera, view, swap chain, glTF asset, and loader in a deterministic lifecycle.
- Pause rendering when the overlay is detached or the device screen is off; release GPU resources when the service is destroyed.
- Render on a dedicated, controlled frame loop and avoid work when the model is static.
- Keep OpenGL ES 3.0 as the compatibility baseline for Android.

## Material and transparency

- Use glTF PBR material with a restrained translucent look. The face must remain readable against both light and dark wallpapers.
- Avoid fully transparent glass-like settings that make the body disappear or cause severe sorting artifacts.
- Prefer a softly translucent surface, strong but controlled specular highlights, subtle inner color variation, and a brighter rim.
- Verify that transparent pixels in the render surface truly reveal the underlying app wallpaper/content.

## Acceptance criteria

1. Koa renders as an actual 3D model, not a Canvas-drawn sphere.
2. Resting visual diameter is approximately 64 dp.
3. Body is blue-purple, glossy, semi-transparent, and clearly visible.
4. Large eyes and facial features remain crisp and animate independently.
5. Touch causes visible 3D deformation and elastic recovery.
6. Pupils track touch coordinates without camera permission.
7. Tap/close reuses the existing state machine and expands/contracts horizontally.
8. Menu text and hit targets remain separate from the 3D render and continue to work.
9. Camera cutout remains unobstructed on OPPO A60 / Android 10.
10. Filament resources are released on service stop and rendering pauses when not visible.
11. Unit tests and GitHub Actions build pass. Device-only visual criteria are not marked complete until tested on the actual phone.

## Explicit non-goals

- No AI/API connection, camera access, microphone, screen-reading, or accessibility scraping.
- No Compose migration.
- No 100 separate character models; one model with reusable animation clips only.
- No claim of device visual verification based only on a successful CI build.
