package com.koa.floating

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.Manifest
import android.content.pm.PackageManager
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private val requestNotifications = 701

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(32, 40, 32, 40)
        }
        val title = TextView(this).apply {
            text = "💜 Koa Floating Companion"
            textSize = 24f
            gravity = Gravity.CENTER
        }
        val info = TextView(this).apply {
            text = "Maskot slime Koa kecil yang bisa kamu sentuh dan geser. Ketuk Koa untuk membuka menu pintasan: ChatGPT, volume, Wi-Fi, Bluetooth, jam, musik, kecerahan, dan pintasan senter.\n\nAktifkan izin tampil di atas aplikasi lain, lalu mulai Koa."
            textSize = 16f
            gravity = Gravity.CENTER
            setPadding(0, 24, 0, 24)
        }
        fun button(label: String, action: () -> Unit) {
            val b = Button(this).apply { text = label; setOnClickListener { action() } }
            layout.addView(b, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = 8 })
        }
        layout.addView(title)
        layout.addView(info)
        button("1. Izinkan tampil di atas aplikasi") { requestOverlayPermission() }
        button("2. Mulai Koa 💜") { startKoa() }
        button("Hentikan Koa") { stopService(Intent(this, MascotOverlayService::class.java)); toast("Koa dihentikan") }
        button("Buka ChatGPT") { openChatGPT() }
        setContentView(layout)
        requestNotificationPermissionIfNeeded()
    }

    private fun requestOverlayPermission() {
        if (Settings.canDrawOverlays(this)) toast("Izin overlay sudah aktif")
        else startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
    }

    private fun startKoa() {
        if (!Settings.canDrawOverlays(this)) {
            toast("Aktifkan izin overlay dulu")
            requestOverlayPermission()
            return
        }
        val intent = Intent(this, MascotOverlayService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(intent) else startService(intent)
        toast("Koa muncul di layar")
    }

    private fun openChatGPT() {
        val launch = packageManager.getLaunchIntentForPackage("com.openai.chatgpt")
        if (launch != null) startActivity(launch)
        else startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://chatgpt.com")))
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), requestNotifications)
        }
    }

    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
}
