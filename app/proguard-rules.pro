# Keep ML Kit & WebView JS bridge classes if minifyEnabled is turned on later
-keepclassmembers class com.zfloatee.app.** {
    @android.webkit.JavascriptInterface <methods>;
}
