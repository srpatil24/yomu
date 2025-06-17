package com.example.yomu.utils

import android.content.Context
import android.webkit.WebView
import java.io.BufferedReader
import java.io.InputStreamReader

object ReaderThemeUtil {
    private const val DEFAULT_CSS_PATH = "reader_style.css"
    private const val HTML_TEMPLATE = """
        <!DOCTYPE html>
        <html>
        <head>
            <meta name="viewport" content="width=device-width, initial-scale=1.0">
            <style>
                %s
            </style>
        </head>
        <body>
            %s
        </body>
        </html>
    """

    // SharedPreferences keys
    private const val PREF_NAME = "yomu_settings"
    private const val KEY_CUSTOM_CSS = "custom_css"

    fun loadDefaultCss(context: Context): String {
        return context.assets.open(DEFAULT_CSS_PATH).use { inputStream ->
            BufferedReader(InputStreamReader(inputStream)).use { reader ->
                reader.readText()
            }
        }
    }

    /**
     * Retrieve the user-defined custom CSS (if any). Returns an empty string if not set.
     */
    fun getCustomCss(context: Context): String {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_CUSTOM_CSS, "") ?: ""
    }

    /**
     * Save (or clear) the custom CSS.
     */
    fun saveCustomCss(context: Context, css: String) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_CUSTOM_CSS, css.trim()).apply()
    }

    /**
     * Returns the CSS that should be applied: custom if available, fallback to default.
     */
    fun getEffectiveCss(context: Context): String {
        val custom = getCustomCss(context)
        return if (custom.isNotBlank()) custom else loadDefaultCss(context)
    }

    fun applyStyledHtml(webView: WebView, html: String, css: String? = null) {
        val finalCss = css ?: loadDefaultCss(webView.context)
        val styledHtml = HTML_TEMPLATE.format(finalCss, html)
        
        webView.loadDataWithBaseURL(
            null,
            styledHtml,
            "text/html",
            "UTF-8",
            null
        )
    }
} 