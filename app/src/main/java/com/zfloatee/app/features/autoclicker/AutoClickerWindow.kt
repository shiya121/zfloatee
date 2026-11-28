package com.zfloatee.app.features.autoclicker

import android.content.Context
import android.graphics.Color
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.zfloatee.app.accessibility.ZFloateeAccessibilityService
import com.zfloatee.app.floating.BaseFloatingFeature

class AutoClickerWindow(context: Context, wm: WindowManager) : BaseFloatingFeature(context, wm) {

    override val title: String = "zfloatee Auto Clicker"
    override val defaultWidth: Int = 620

    private val handler = Handler(Looper.getMainLooper())
    private var running = false
    private var intervalMs = 1000L

    private val clickTask = object : Runnable {
        override fun run() {
            if (!running) return
            val svc = ZFloateeAccessibilityService.instance
            if (svc == null) {
                running = false
                Toast.makeText(context, "Accessibility Service belum aktif", Toast.LENGTH_SHORT).show()
                return
            }
            val metrics = context.resources.displayMetrics
            svc.performTap(metrics.widthPixels / 2f, metrics.heightPixels / 2f)
            handler.postDelayed(this, intervalMs)
        }
    }

    override fun buildContentView(): View {
        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
        }

        val status = TextView(context).apply {
            text = "Target: Tengah layar • Interval: ${intervalMs}ms"
            setTextColor(Color.WHITE)
            setPadding(4, 4, 4, 12)
        }

        val toggleBtn = Button(context).apply {
            text = "Mulai Auto Click"
            isAllCaps = false
            setOnClickListener {
                running = !running
                if (running) {
                    text = "Stop Auto Click"
                    handler.post(clickTask)
                } else {
                    text = "Mulai Auto Click"
                    handler.removeCallbacks(clickTask)
                }
            }
        }

        container.addView(status)
        container.addView(toggleBtn)
        return container
    }

    override fun onDismissed() {
        running = false
        handler.removeCallbacks(clickTask)
    }
}
