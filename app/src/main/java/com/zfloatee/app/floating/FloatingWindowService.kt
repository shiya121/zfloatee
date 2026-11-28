package com.zfloatee.app.floating

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.zfloatee.app.R
import com.zfloatee.app.ZFloateeApp
import com.zfloatee.app.accessibility.ZFloateeAccessibilityService
import com.zfloatee.app.capture.MediaProjectionActivity
import com.zfloatee.app.capture.ScreenCaptureManager
import com.zfloatee.app.capture.ScreenCaptureService
import com.zfloatee.app.features.ai.AskAiWindow
import com.zfloatee.app.features.autoclicker.AutoClickerWindow
import com.zfloatee.app.features.clock.FloatingClockWindow
import com.zfloatee.app.features.draw.FloatingDrawWindow
import com.zfloatee.app.features.notes.FloatingNotesWindow
import com.zfloatee.app.features.scan.QrScanActivity
import com.zfloatee.app.features.translate.ScreenTranslateWindow
import com.zfloatee.app.ui.MainActivity

/**
 * Core overlay service for zfloatee.
 * Manages the floating bubble, launcher panel, stealth hide toggle,
 * and active feature windows.
 */
class FloatingWindowService : Service() {

    private lateinit var wm: WindowManager
    private var bubbleView: View? = null
    private var bubbleParams: WindowManager.LayoutParams? = null
    private var panelView: View? = null
    private var panelParams: WindowManager.LayoutParams? = null

    private var isStealthHidden = false
    private val openFeatures = mutableListOf<BaseFloatingFeature>()

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        startAsSpecialUseForeground()
        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "Izin overlay belum aktif", Toast.LENGTH_SHORT).show()
            stopSelf()
            return
        }
        instance = this
        isRunning = true
        showBubble()
    }

    private fun startAsSpecialUseForeground() {
        val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        ServiceCompat.startForeground(this, NOTIF_ID, buildNotification(), fgsType)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_TOGGLE_STEALTH -> toggleStealth()
            ACTION_STOP -> stopSelf()
            ACTION_OPEN_PANEL -> showPanel()
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        closeAllFeatures()
        removePanel()
        removeBubble()
        ScreenCaptureManager.release()
        isRunning = false
        if (instance === this) instance = null
        super.onDestroy()
    }

    private fun buildNotification(): Notification {
        val openIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )
        val stealthIntent = PendingIntent.getService(
            this, 1,
            Intent(this, FloatingWindowService::class.java).apply { action = ACTION_TOGGLE_STEALTH },
            PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = PendingIntent.getService(
            this, 2,
            Intent(this, FloatingWindowService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE
        )

        val stealthLabel = if (isStealthHidden) "Tampilkan" else "Stealth Hide"

        return NotificationCompat.Builder(this, ZFloateeApp.CHANNEL_FLOATING)
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .setContentTitle(getString(R.string.notif_title))
            .setContentText(getString(R.string.notif_text))
            .setContentIntent(openIntent)
            .addAction(0, stealthLabel, stealthIntent)
            .addAction(0, "Tutup", stopIntent)
            .setOngoing(true)
            .build()
    }

    private fun toggleStealth() {
        isStealthHidden = !isStealthHidden
        val visibility = if (isStealthHidden) View.GONE else View.VISIBLE
        bubbleView?.visibility = visibility
        if (isStealthHidden) removePanel()
        openFeatures.forEach { it.setVisible(!isStealthHidden) }
        startAsSpecialUseForeground()
    }

    private fun showBubble() {
        if (bubbleView != null) return
        val tv = TextView(this).apply {
            text = "zF"
            textSize = 16f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(28, 24, 28, 24)
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#6366F1"))
                setStroke(3, Color.WHITE)
            }
        }
        val params = FloatingWindowHelper.createParams(x = 30, y = 320)
        FloatingWindowHelper.attachDragListener(tv, tv, params, wm) {
            if (panelView == null) showPanel() else removePanel()
        }
        bubbleView = tv
        bubbleParams = params
        wm.addView(tv, params)
    }

    private fun removeBubble() {
        bubbleView?.let { if (it.isAttachedToWindow) wm.removeView(it) }
        bubbleView = null
    }

    private fun showPanel() {
        if (panelView != null) return
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 24, 28, 24)
            background = GradientDrawable().apply {
                cornerRadius = 32f
                setColor(Color.parseColor("#EE1E1B2E"))
                setStroke(2, Color.parseColor("#6366F1"))
            }
        }

        val header = TextView(this).apply {
            text = "zfloatee Panel"
            textSize = 15f
            setTextColor(Color.WHITE)
            setPadding(0, 0, 0, 16)
        }
        root.addView(header)

        val grid = GridLayout(this).apply { columnCount = 2 }
        val items = listOf(
            "Ask AI" to { launchFeature(AskAiWindow(this, wm)) },
            "Translate" to { launchFeature(ScreenTranslateWindow(this, wm)) },
            "Screenshot" to { triggerCapture(MediaProjectionActivity.MODE_SCREENSHOT) },
            "Recorder" to { triggerCapture(MediaProjectionActivity.MODE_RECORD) },
            "Notes" to { launchFeature(FloatingNotesWindow(this, wm)) },
            "Draw" to { launchFeature(FloatingDrawWindow(this, wm)) },
            "Clock" to { launchFeature(FloatingClockWindow(this, wm)) },
            "Auto Clicker" to { launchAutoClicker() },
            "Scan QR" to { openQrScanner() },
            "Stealth Hide" to { toggleStealth() },
            "Tutup Panel" to { removePanel() }
        )

        for ((label, action) in items) {
            val btn = Button(this).apply {
                text = label
                textSize = 12f
                isAllCaps = false
                setOnClickListener {
                    removePanel()
                    action()
                }
            }
            grid.addView(btn)
        }
        root.addView(grid)

        val params = FloatingWindowHelper.createParams(x = 120, y = 260)
        FloatingWindowHelper.attachDragListener(header, root, params, wm)
        panelView = root
        panelParams = params
        wm.addView(root, params)
    }

    private fun removePanel() {
        panelView?.let { if (it.isAttachedToWindow) wm.removeView(it) }
        panelView = null
    }

    private fun launchFeature(feature: BaseFloatingFeature) {
        feature.onClose = { openFeatures.remove(feature) }
        openFeatures.add(feature)
        feature.show()
    }

    private fun closeAllFeatures() {
        openFeatures.toList().forEach { it.dismiss() }
        openFeatures.clear()
    }

    private fun launchAutoClicker() {
        if (ZFloateeAccessibilityService.instance == null) {
            Toast.makeText(this, "Aktifkan Accessibility opsional untuk Auto Clicker", Toast.LENGTH_LONG).show()
        }
        launchFeature(AutoClickerWindow(this, wm))
    }

    private fun triggerCapture(mode: String) {
        if (mode == MediaProjectionActivity.MODE_RECORD && ScreenCaptureManager.isCurrentlyRecording()) {
            ScreenCaptureManager.toggleRecording(this)
            stopService(Intent(this, ScreenCaptureService::class.java))
            return
        }
        val intent = Intent(this, MediaProjectionActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            putExtra(MediaProjectionActivity.EXTRA_MODE, mode)
        }
        startActivity(intent)
    }

    private fun openQrScanner() {
        val intent = Intent(this, QrScanActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startActivity(intent)
    }

    companion object {
        const val NOTIF_ID = 1001
        const val ACTION_START = "com.zfloatee.app.START"
        const val ACTION_STOP = "com.zfloatee.app.STOP"
        const val ACTION_TOGGLE_STEALTH = "com.zfloatee.app.TOGGLE_STEALTH"
        const val ACTION_OPEN_PANEL = "com.zfloatee.app.OPEN_PANEL"

        @Volatile
        var isRunning = false
            private set

        @Volatile
        var instance: FloatingWindowService? = null
            private set
    }
}
