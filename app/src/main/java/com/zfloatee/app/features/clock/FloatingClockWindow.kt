package com.zfloatee.app.features.clock

import android.content.Context
import android.graphics.Color
import android.os.BatteryManager
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.WindowManager
import android.widget.TextView
import com.zfloatee.app.floating.BaseFloatingFeature
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class FloatingClockWindow(context: Context, wm: WindowManager) : BaseFloatingFeature(context, wm) {

    override val title: String = "zfloatee Clock"
    override val defaultWidth: Int = 540

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var infoView: TextView
    private val fmt = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

    private val ticker = object : Runnable {
        override fun run() {
            if (::infoView.isInitialized) {
                val bm = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
                val pct = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
                val hz = wm.defaultDisplay?.refreshRate?.toInt() ?: 60
                infoView.text = "${fmt.format(Date())}  •  ${pct}%  •  ${hz}Hz"
                handler.postDelayed(this, 1000L)
            }
        }
    }

    override fun buildContentView(): View {
        infoView = TextView(context).apply {
            textSize = 18f
            setTextColor(Color.parseColor("#A5F3FC"))
            setPadding(8, 8, 8, 8)
        }
        return infoView
    }

    override fun onShown() {
        handler.post(ticker)
    }

    override fun onDismissed() {
        handler.removeCallbacks(ticker)
    }
}
