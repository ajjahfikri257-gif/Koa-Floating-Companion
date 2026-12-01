# Koa Floating Companion 💜

A small floating jelly mascot and quick-control menu for Android.

## Current features

- Small round blue-violet Koa, designed around 64 dp.
- Filament 3D model loaded from one generated GLB asset.
- Glossy, semi-transparent jelly PBR material.
- Large eyes, touch-following pupils, and seven reusable body morph targets.
- Elastic press, idle pulse, horizontal menu stretch, wobble, and recovery.
- Draggable floating overlay with a separate menu layer.
- Menu shortcuts: ChatGPT, volume panel, Wi-Fi, Bluetooth, alarms, music, display settings, and flashlight.
- Canvas fallback if Filament or the GLB asset cannot be loaded.
- No AI API key, camera capture, microphone, or screen-reading.

## Build

Push to `feat/koa-jelly-interaction` or `main`, or run the **Build Koa APK** workflow manually in GitHub Actions. The debug APK is uploaded as `koa-floating-companion-debug`.

The workflow generates `app/src/main/assets/models/koa.glb` from `tools/blender/create_koa_model.py` before packaging. The current APK targets ARM64 devices, including OPPO A60.

Build toolchain: AGP 9.1.1, Gradle 9.3.1, Kotlin 2.4.21, compileSdk 37, targetSdk 35, minSdk 26, Java 17.

## Android permissions

Allow **Display over other apps** for Koa. Android 13+ may also ask for notification permission. Some device manufacturers restrict background/overlay behavior; enable autostart/background activity for Koa if needed.

## Verification and limitations

GitHub Actions verifies GLB generation, Kotlin unit tests, debug APK compilation, and artifact upload. The 3D model contains the initial morph controls for press, jump, horizontal stretch, wobble, recovery, and idle pulse.

The animation catalog contains 100 reusable procedural clips across idle, emotion, body motion, touch, gaze, and effect groups. One GLB model reuses seven body morph targets and independent facial transforms; it does not use 100 separate models. Actual transparency, visual scale, camera-cutout clearance, GPU performance, and OEM TextureView behavior still require installation and testing on the OPPO A60.

The mascot is a shortcut/control companion only. It does not read or send messages to ChatGPT or share ChatGPT conversation history.

Package: `com.koa.floating`
