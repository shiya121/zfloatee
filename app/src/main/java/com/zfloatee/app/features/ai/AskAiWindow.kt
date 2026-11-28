package com.zfloatee.app.features.ai

import android.annotation.SuppressLint
import android.content.Context
import android.view.View
import android.view.WindowManager
import android.webkit.CookieManager
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.LinearLayout
import com.zfloatee.app.floating.BaseFloatingFeature

/**
 * Floating Multi-Model AI WebView (ChatGPT, Gemini, Perplexity, Claude).
 * Uses WebView with Chrome-like User-Agent and focus-on-touch so it does not
 * disturb underlying browser tabs until the user taps inside the AI window.
 */
class AskAiWindow(context: Context, wm: WindowManager) : BaseFloatingFeature(context, wm) {

    override val title: String = "zfloatee Ask AI"
    override val defaultWidth: Int = 920
    override val defaultHeight: Int = 1100

    private lateinit var webView: WebView

    private val providers = listOf(
        "ChatGPT" to "https://chatgpt.com",
        "Gemini" to "https://gemini.google.com",
        "Perplexity" to "https://www.perplexity.ai",
        "Claude" to "https://claude.ai"
    )

    @SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility")
    override fun buildContentView(): View {
        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
        }

        val tabs = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        webView = WebView(context).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                920
            )
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.userAgentString =
                "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Mobile Safari/537.36"
            CookieManager.getInstance().setAcceptCookie(true)
            CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
            webViewClient = WebViewClient()
            setOnTouchListener { _, _ ->
                requestInputFocus(true)
                false
            }
            loadUrl(providers.first().second)
        }

        for ((name, url) in providers) {
            tabs.addView(Button(context).apply {
                text = name
                textSize = 11f
                isAllCaps = false
                setOnClickListener { webView.loadUrl(url) }
            })
        }

        container.addView(tabs)
        container.addView(webView)
        return container
    }

    override fun onDismissed() {
        if (::webView.isInitialized) webView.destroy()
    }
}
