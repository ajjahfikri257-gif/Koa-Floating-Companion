# Koa Floating Companion 🌸

A lightweight Android floating mascot companion for quick access to the official ChatGPT app.

## Features
- Draggable flower mascot overlay.
- Tap the mascot to open the installed ChatGPT app.
- Falls back to https://chatgpt.com when the app is not installed.
- Start and stop controls from the companion app.
- No API key and no separate AI backend.

## Build
Push to `main` or run the **Build Koa APK** workflow manually in GitHub Actions. The debug APK is uploaded as the artifact `koa-floating-companion-debug`.

## Android permissions
Allow **Display over other apps** for Koa. Android 13+ may also ask for notification permission. Some device manufacturers restrict background/overlay behavior; enable autostart/background activity for Koa if needed.

## Limitations
The mascot is a shortcut only. It does not read or send messages to ChatGPT and does not share ChatGPT conversation history or memory.

Package: `com.koa.floating`


## 3D jelly renderer milestone

Build toolchain: AGP 9.1.1, Gradle 9.3.1, Kotlin 2.4.21, compileSdk 37, targetSdk 35, minSdk 26.

The floating overlay now has a Filament-backed GLB renderer path. GitHub Actions installs Blender and generates the single Koa GLB asset from tools/blender/create_koa_model.py before packaging the APK.

- One round blue-violet jelly model with large eyes and facial details.
- Semi-transparent PBR body material with a glossy coat and transmission.
- GLB morph targets: PressSquash, JumpStretch, WideStretch, WobbleLeft, WobbleRight, Recover, and IdlePulse.
- The renderer uses Filament 1.81.0 and a transparent TextureView. Canvas remains as a fallback if native rendering or the model asset cannot load.
- Touch, drag, menu actions, and screen-bound clamping remain owned by the existing overlay service.

**Verification note:** CI can verify GLB generation, Kotlin compilation, unit tests, and APK packaging. Transparent composition, actual mascot scale, front-camera clearance, thermal behavior, and OEM TextureView behavior still require installation and testing on the OPPO A60.
