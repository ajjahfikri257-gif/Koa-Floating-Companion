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
