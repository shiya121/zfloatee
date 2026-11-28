package com.zfloatee.app.features.draw

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import com.zfloatee.app.floating.BaseFloatingFeature

class FloatingDrawWindow(context: Context, wm: WindowManager) : BaseFloatingFeature(context, wm) {

    override val title: String = "zfloatee Draw"
    override val defaultWidth: Int = 880

    override fun buildContentView(): View {
        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
        }

        val canvasView = DrawCanvasView(context).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                680
            )
            setBackgroundColor(Color.parseColor("#33000000"))
        }

        val clearBtn = Button(context).apply {
            text = "Hapus Kanvas"
            isAllCaps = false
            setOnClickListener { canvasView.clear() }
        }

        container.addView(canvasView)
        container.addView(clearBtn)
        return container
    }

    private class DrawCanvasView(context: Context) : View(context) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#38BDF8")
            style = Paint.Style.STROKE
            strokeWidth = 8f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        private val path = Path()

        fun clear() {
            path.reset()
            invalidate()
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            canvas.drawPath(path, paint)
        }

        @SuppressLint("ClickableViewAccessibility")
        override fun onTouchEvent(event: MotionEvent): Boolean {
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> path.moveTo(event.x, event.y)
                MotionEvent.ACTION_MOVE -> path.lineTo(event.x, event.y)
            }
            invalidate()
            return true
        }
    }
}
