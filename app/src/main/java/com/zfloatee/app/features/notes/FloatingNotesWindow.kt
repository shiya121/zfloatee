package com.zfloatee.app.features.notes

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Toast
import com.zfloatee.app.floating.BaseFloatingFeature

class FloatingNotesWindow(context: Context, wm: WindowManager) : BaseFloatingFeature(context, wm) {

    override val title: String = "zfloatee Notes"
    override val defaultWidth: Int = 820

    private val prefs by lazy { context.getSharedPreferences("zfloatee_notes", Context.MODE_PRIVATE) }
    private lateinit var editor: EditText

    @SuppressLint("ClickableViewAccessibility")
    override fun buildContentView(): View {
        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
        }

        editor = EditText(context).apply {
            hint = "Tulis catatan mengambang..."
            setText(prefs.getString("draft", ""))
            setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY)
            minLines = 5
            setOnTouchListener { _, _ ->
                requestInputFocus(true)
                false
            }
        }

        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        row.addView(Button(context).apply {
            text = "Simpan"
            isAllCaps = false
            setOnClickListener {
                prefs.edit().putString("draft", editor.text.toString()).apply()
                requestInputFocus(false)
                Toast.makeText(context, "Catatan disimpan", Toast.LENGTH_SHORT).show()
            }
        })

        row.addView(Button(context).apply {
            text = "Bersihkan"
            isAllCaps = false
            setOnClickListener {
                editor.setText("")
                prefs.edit().remove("draft").apply()
            }
        })

        container.addView(editor)
        container.addView(row)
        return container
    }

    override fun onDismissed() {
        if (::editor.isInitialized) {
            prefs.edit().putString("draft", editor.text.toString()).apply()
        }
    }
}
