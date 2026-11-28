package com.zfloatee.app.features.translate

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.TranslatorOptions
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.zfloatee.app.capture.ScreenCaptureManager
import com.zfloatee.app.floating.BaseFloatingFeature

class ScreenTranslateWindow(context: Context, wm: WindowManager) : BaseFloatingFeature(context, wm) {

    override val title: String = "zfloatee Translate (OCR + ML Kit)"
    override val defaultWidth: Int = 860

    @SuppressLint("ClickableViewAccessibility")
    override fun buildContentView(): View {
        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
        }

        val input = EditText(context).apply {
            hint = "Ketik teks atau klik Scan Last Screenshot..."
            setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY)
            setOnTouchListener { _, _ ->
                requestInputFocus(true)
                false
            }
        }

        val output = TextView(context).apply {
            text = "Hasil terjemahan (EN → ID) tampil di sini."
            setTextColor(Color.parseColor("#A5F3FC"))
            setPadding(8, 12, 8, 12)
        }

        val btnRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        val translateBtn = Button(context).apply {
            text = "Terjemahkan"
            isAllCaps = false
            setOnClickListener {
                val text = input.text.toString().trim()
                if (text.isNotEmpty()) translateText(text, output)
            }
        }

        val ocrBtn = Button(context).apply {
            text = "OCR Screenshot"
            isAllCaps = false
            setOnClickListener {
                val bmp = ScreenCaptureManager.lastCapturedBitmap
                if (bmp == null) {
                    output.text = "Belum ada screenshot. Jalankan Screenshot dulu."
                } else {
                    val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                    recognizer.process(InputImage.fromBitmap(bmp, 0))
                        .addOnSuccessListener { result ->
                            input.setText(result.text)
                            if (result.text.isNotBlank()) translateText(result.text, output)
                        }
                        .addOnFailureListener { e ->
                            output.text = "OCR gagal: ${e.message}"
                        }
                }
            }
        }

        btnRow.addView(translateBtn)
        btnRow.addView(ocrBtn)
        container.addView(input)
        container.addView(btnRow)
        container.addView(output)
        return container
    }

    private fun translateText(text: String, output: TextView) {
        output.text = "Menyiapkan model offline..."
        val options = TranslatorOptions.Builder()
            .setSourceLanguage(TranslateLanguage.ENGLISH)
            .setTargetLanguage(TranslateLanguage.INDONESIAN)
            .build()
        val translator = Translation.getClient(options)
        translator.downloadModelIfNeeded()
            .addOnSuccessListener {
                translator.translate(text)
                    .addOnSuccessListener { translated -> output.text = translated }
                    .addOnFailureListener { e -> output.text = "Gagal: ${e.message}" }
            }
            .addOnFailureListener { e ->
                output.text = "Gagal unduh model: ${e.message}"
            }
    }
}
