package com.zfloatee.app.capture

import android.app.Activity
import android.app.Notification
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.zfloatee.app.ZFloateeApp

/**
 * Dedicated MediaProjection foreground service (Android 14+ compliant).
 * Only started after user grants screen-capture consent in MediaProjectionActivity.
 */
class ScreenCaptureService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
        } else {
            0
        }
        ServiceCompat.startForeground(this, NOTIF_ID, buildNotification(), fgsType)

        val resultCode = intent?.getIntExtra(EXTRA_RESULT_CODE, Activity.RESULT_CANCELED)
            ?: Activity.RESULT_CANCELED
        @Suppress("DEPRECATION")
        val data: Intent? = intent?.getParcelableExtra(EXTRA_DATA)
        val mode = intent?.getStringExtra(MediaProjectionActivity.EXTRA_MODE)
            ?: MediaProjectionActivity.MODE_SCREENSHOT

        if (resultCode == Activity.RESULT_OK && data != null) {
            ScreenCaptureManager.initProjection(this, resultCode, data)
            when (mode) {
                MediaProjectionActivity.MODE_RECORD -> {
                    val recording = ScreenCaptureManager.toggleRecording(this)
                    if (!recording) stopSelf()
                }
                else -> ScreenCaptureManager.captureOnce(this) {
                    stopSelf()
                }
            }
        } else {
            stopSelf()
        }
        return START_NOT_STICKY
    }

    private fun buildNotification(): Notification =
        NotificationCompat.Builder(this, ZFloateeApp.CHANNEL_FLOATING)
            .setSmallIcon(android.R.drawable.ic_menu_camera)
            .setContentTitle("zfloatee Screen Capture")
            .setContentText("Menangkap / merekam layar...")
            .setOngoing(true)
            .build()

    companion object {
        const val NOTIF_ID = 1002
        const val EXTRA_RESULT_CODE = "result_code"
        const val EXTRA_DATA = "data"
    }
}
