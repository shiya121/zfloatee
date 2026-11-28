package com.zfloatee.app.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.zfloatee.app.accessibility.ZFloateeAccessibilityService
import com.zfloatee.app.floating.FloatingWindowService

class MainActivity : ComponentActivity() {

    private lateinit var statusView: TextView

    private val notifPerm = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { updateStatus() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 64, 48, 48)
        }

        val heading = TextView(this).apply {
            text = "zfloatee"
            textSize = 26f
            setPadding(0, 0, 0, 12)
        }

        val subtitle = TextView(this).apply {
            text = "Floating All-in-One • Focus-Safe & Stealth Mode untuk Browser"
            textSize = 14f
            setPadding(0, 0, 0, 32)
        }

        statusView = TextView(this).apply {
            textSize = 13f
            setPadding(0, 0, 0, 24)
        }

        val overlayBtn = Button(this).apply {
            text = "1. Izin Tampil di Atas Aplikasi"
            isAllCaps = false
            setOnClickListener {
                startActivity(
                    Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:$packageName")
                    )
                )
            }
        }

        val startBtn = Button(this).apply {
            text = "2. Aktifkan / Matikan zfloatee"
            isAllCaps = false
            setOnClickListener { toggleFloatingService() }
        }

        val stealthBtn = Button(this).apply {
            text = "3. Toggle Stealth Hide"
            isAllCaps = false
            setOnClickListener {
                if (FloatingWindowService.isRunning) {
                    startService(Intent(this@MainActivity, FloatingWindowService::class.java).apply {
                        action = FloatingWindowService.ACTION_TOGGLE_STEALTH
                    })
                } else {
                    Toast.makeText(this@MainActivity, "Nyalakan zfloatee dulu", Toast.LENGTH_SHORT).show()
                }
            }
        }

        val a11yBtn = Button(this).apply {
            text = "Opsional: Izin Accessibility (Auto Clicker)"
            isAllCaps = false
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        }

        root.addView(heading)
        root.addView(subtitle)
        root.addView(statusView)
        root.addView(overlayBtn)
        root.addView(startBtn)
        root.addView(stealthBtn)
        root.addView(a11yBtn)
        setContentView(root)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notifPerm.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    override fun onResume() {
        super.onResume()
        updateStatus()
    }

    private fun updateStatus() {
        val overlayOk = Settings.canDrawOverlays(this)
        val a11yOk = ZFloateeAccessibilityService.instance != null
        val running = FloatingWindowService.isRunning
        statusView.text = "Overlay: ${if (overlayOk) "Aktif" else "Belum"} • " +
            "Service: ${if (running) "Berjalan" else "Mati"} • " +
            "Accessibility (opsional): ${if (a11yOk) "Aktif" else "Mati"}"
    }

    private fun toggleFloatingService() {
        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "Aktifkan izin Overlay terlebih dahulu", Toast.LENGTH_SHORT).show()
            return
        }
        val intent = Intent(this, FloatingWindowService::class.java).apply {
            action = if (FloatingWindowService.isRunning) {
                FloatingWindowService.ACTION_STOP
            } else {
                FloatingWindowService.ACTION_START
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !FloatingWindowService.isRunning) {
            startForegroundService(intent)
        } else {
            startService(intent)
        }
        statusView.postDelayed({ updateStatus() }, 300)
    }
}
