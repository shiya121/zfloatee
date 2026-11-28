package com.zfloatee.app.floating

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView

abstract class BaseFloatingFeature(
    protected val context: Context,
    protected val wm: WindowManager
) {
    protected lateinit var rootView: LinearLayout
    protected lateinit var params: WindowManager.LayoutParams
    private var focusBadge: TextView? = null
    var onClose: (() -> Unit)? = null

    abstract val title: String
    open val defaultWidth: Int = 860
    open val defaultHeight: Int = WindowManager.LayoutParams.WRAP_CONTENT

    fun show() {
        rootView = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16, 12, 16, 16)
            background = GradientDrawable().apply {
                cornerRadius = 24f
                setColor(Color.parseColor("#F0181825"))
                setStroke(2, Color.parseColor("#6366F1"))
            }
        }

        val header = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(8, 4, 8, 12)
        }

        val titleView = TextView(context).apply {
            text = title
            textSize = 14f
            setTextColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        focusBadge = TextView(context).apply {
            text = "Focus-Safe"
            textSize = 11f
            setTextColor(Color.parseColor("#34D399"))
            setPadding(12, 4, 12, 4)
            setOnClickListener { requestInputFocus(false) }
        }

        val closeBtn = TextView(context).apply {
            text = "✕"
            textSize = 15f
            setTextColor(Color.parseColor("#F87171"))
            setPadding(16, 4, 8, 4)
            setOnClickListener { dismiss() }
        }

        header.addView(titleView)
        header.addView(focusBadge)
        header.addView(closeBtn)
        rootView.addView(header)

        val content = buildContentView()
        rootView.addView(content)

        params = FloatingWindowHelper.createParams(
            width = defaultWidth,
            height = defaultHeight,
            focusable = false
        )
        FloatingWindowHelper.attachDragListener(header, rootView, params, wm)
        wm.addView(rootView, params)
        onShown()
    }

    protected fun requestInputFocus(focusable: Boolean) {
        if (::rootView.isInitialized && ::params.isInitialized) {
            FloatingWindowHelper.setFocusable(wm, rootView, params, focusable)
            focusBadge?.apply {
                text = if (focusable) "Input (Tap to release)" else "Focus-Safe"
                setTextColor(
                    if (focusable) Color.parseColor("#FBBF24") else Color.parseColor("#34D399")
                )
            }
        }
    }

    fun setVisible(visible: Boolean) {
        if (::rootView.isInitialized) {
            rootView.visibility = if (visible) View.VISIBLE else View.GONE
        }
    }

    open fun dismiss() {
        onDismissed()
        if (::rootView.isInitialized && rootView.isAttachedToWindow) {
            wm.removeView(rootView)
        }
        onClose?.invoke()
    }

    protected abstract fun buildContentView(): View
    protected open fun onShown() = Unit
    protected open fun onDismissed() = Unit
}
