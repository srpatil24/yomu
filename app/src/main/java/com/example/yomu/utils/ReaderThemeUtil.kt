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

    fun loadDefaultCss(context: Context): String {
        return context.assets.open(DEFAULT_CSS_PATH).use { inputStream ->
            BufferedReader(InputStreamReader(inputStream)).use { reader ->
                reader.readText()
            }
        }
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