package com.example.yomu.extensions.utils

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * WebView-based scraper for handling JavaScript interactions like expand buttons
 */
class WebViewScraper(private val context: Context) {
    
    /**
     * Load a page, optionally click an expand button, and return the final HTML
     */
    suspend fun scrapeWithExpandButton(
        url: String,
        expandButtonSelector: String? = null,
        customHeaders: Map<String, String> = emptyMap()
    ): String = suspendCancellableCoroutine { continuation ->
        
        android.util.Log.d("WebViewScraper", "Starting WebView scraping for: $url")
        
        val mainHandler = Handler(Looper.getMainLooper())
        
        mainHandler.post {
            val webView = WebView(context).apply {
                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    loadWithOverviewMode = true
                    useWideViewPort = true
                    userAgentString = customHeaders["User-Agent"] ?: userAgentString
                    allowFileAccess = true
                    allowContentAccess = true
                    allowFileAccessFromFileURLs = true
                    allowUniversalAccessFromFileURLs = true
                }
            }
            
            // JavaScript interface to get HTML content
            webView.addJavascriptInterface(object {
                @JavascriptInterface
                fun getHtml(html: String) {
                    mainHandler.post {
                        if (continuation.isActive) {
                            continuation.resume(html)
                        }
                        webView.destroy()
                    }
                }
            }, "HtmlExtractor")
            
            webView.webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    
                    if (expandButtonSelector.isNullOrEmpty()) {
                        // No expand button, just get the HTML
                        webView.evaluateJavascript(
                            "HtmlExtractor.getHtml(document.documentElement.outerHTML);",
                            null
                        )
                    } else {
                        // Click the expand button first, then wait and get HTML
                        val clickScript = """
                            console.log('WebViewScraper: Looking for expand button');
                            
                            var expandButton = document.querySelector('$expandButtonSelector');
                            
                            // Try alternative selectors for expand buttons
                            var altButton1 = document.querySelector('#show-more-chapters');
                            var altButton2 = document.querySelector('#show-more-chapters span');
                            var altButton3 = document.querySelector('[id*="show-more"]');
                            var altButton4 = document.querySelector('.readmore');
                            var altButton5 = document.querySelector('.show-more');
                            var altButton6 = document.querySelector('button[onclick*="more"]');
                            var altButton7 = document.querySelector('a[href*="more"]');
                            var altButton8 = document.querySelector('[data-load-more]');
                            var altButton9 = document.querySelector('.load-more');
                            var altButton10 = document.querySelector('button[data-action="load-more"]');
                            
                            var buttonToClick = expandButton || altButton1 || altButton2 || altButton3 || altButton4 || altButton5 || altButton6 || altButton7 || altButton8 || altButton9 || altButton10;
                            
                            if (buttonToClick) {
                                var chaptersBefore = document.querySelectorAll('.chapter-list li').length;
                                console.log('Found expand button, initial chapters:', chaptersBefore);
                                
                                // Function to try different click approaches
                                function tryAdvancedClick(button) {
                                    // Standard click
                                    button.click();
                                    
                                    // Mouse events for better compatibility
                                    ['mousedown', 'mouseup', 'click'].forEach(function(eventType) {
                                        var event = new MouseEvent(eventType, {
                                            view: window,
                                            bubbles: true,
                                            cancelable: true,
                                            clientX: button.getBoundingClientRect().left + button.offsetWidth / 2,
                                            clientY: button.getBoundingClientRect().top + button.offsetHeight / 2
                                        });
                                        button.dispatchEvent(event);
                                    });
                                    
                                    // Try onclick handler directly if available
                                    if (button.onclick) {
                                        button.onclick.call(button);
                                    }
                                    
                                    // Try parent onclick handler if available
                                    var parent = button.parentElement;
                                    if (parent && parent.onclick) {
                                        parent.onclick.call(parent);
                                    }
                                }
                                
                                // Initial click attempt
                                tryAdvancedClick(buttonToClick);
                                
                                // Function to check if more chapters loaded and try again
                                function checkAndLoadMore(attempt) {
                                    setTimeout(function() {
                                        var chaptersAfter = document.querySelectorAll('.chapter-list li').length;
                                        
                                        // Try scrolling to trigger lazy loading
                                        window.scrollTo(0, document.body.scrollHeight);
                                        
                                        var chapterContainer = document.querySelector('.chapter-list') || 
                                                             document.querySelector('#chapter-list') ||
                                                             document.querySelector('[class*="chapter"]');
                                        
                                        if (chapterContainer) {
                                            chapterContainer.scrollTop = chapterContainer.scrollHeight;
                                        }
                                        
                                        // Trigger scroll events
                                        window.dispatchEvent(new Event('scroll'));
                                        if (chapterContainer) {
                                            chapterContainer.dispatchEvent(new Event('scroll'));
                                        }
                                        
                                        setTimeout(function() {
                                            var chaptersAfterScroll = document.querySelectorAll('.chapter-list li').length;
                                            
                                            // Look for any new expand buttons
                                            var newButton = document.querySelector('$expandButtonSelector') || 
                                                          document.querySelector('#show-more-chapters') ||
                                                          document.querySelector('.readmore') ||
                                                          document.querySelector('.show-more') ||
                                                          document.querySelector('[data-load-more]') ||
                                                          document.querySelector('.load-more');
                                            
                                            var isButtonStillActive = newButton && 
                                                                    newButton.offsetParent !== null && 
                                                                    window.getComputedStyle(newButton).display !== 'none' &&
                                                                    window.getComputedStyle(newButton).visibility !== 'hidden' &&
                                                                    !newButton.disabled;
                                            
                                            var hasProgressed = chaptersAfterScroll > chaptersBefore;
                                            
                                            if (isButtonStillActive && attempt < 10 && (hasProgressed || attempt < 3)) {
                                                console.log('Continuing expansion, attempt:', attempt + 1);
                                                tryAdvancedClick(newButton);
                                                checkAndLoadMore(attempt + 1);
                                            } else {
                                                var finalChapters = document.querySelectorAll('.chapter-list li').length;
                                                console.log('Expansion complete. Final chapters:', finalChapters);
                                                
                                                // Final scroll and get HTML
                                                window.scrollTo(0, document.body.scrollHeight);
                                                setTimeout(function() {
                                                    HtmlExtractor.getHtml(document.documentElement.outerHTML);
                                                }, 1500);
                                            }
                                        }, 1500);
                                    }, 3000);
                                }
                                
                                // Start the checking process
                                checkAndLoadMore(1);
                            } else {
                                console.log('No expand button found, trying scroll-based loading');
                                var chaptersBefore = document.querySelectorAll('.chapter-list li').length;
                                
                                // Try scrolling for infinite scroll
                                window.scrollTo(0, document.body.scrollHeight);
                                
                                setTimeout(function() {
                                    var chaptersAfterScroll = document.querySelectorAll('.chapter-list li').length;
                                    
                                    if (chaptersAfterScroll > chaptersBefore) {
                                        // Infinite scroll detected, try a few more times
                                        var scrollAttempts = 0;
                                        function continueScrolling() {
                                            if (scrollAttempts < 5) {
                                                scrollAttempts++;
                                                window.scrollTo(0, document.body.scrollHeight);
                                                setTimeout(continueScrolling, 2000);
                                            } else {
                                                HtmlExtractor.getHtml(document.documentElement.outerHTML);
                                            }
                                        }
                                        setTimeout(continueScrolling, 2000);
                                    } else {
                                        HtmlExtractor.getHtml(document.documentElement.outerHTML);
                                    }
                                }, 2000);
                            }
                        """.trimIndent()
                        
                        webView.evaluateJavascript(clickScript, null)
                    }
                }
                
                override fun onReceivedError(view: WebView?, errorCode: Int, description: String?, failingUrl: String?) {
                    super.onReceivedError(view, errorCode, description, failingUrl)
                    android.util.Log.e("WebViewScraper", "WebView error: $errorCode - $description for URL: $failingUrl")
                    if (continuation.isActive) {
                        continuation.resume("")
                    }
                    mainHandler.post {
                        webView.destroy()
                    }
                }
            }
            
            // Add custom headers if provided
            val headers = customHeaders.toMutableMap()
            if (!headers.containsKey("User-Agent")) {
                headers["User-Agent"] = "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/112.0.0.0 Mobile Safari/537.36"
            }
            
            webView.loadUrl(url, headers)
            
            // Cleanup when cancelled
            continuation.invokeOnCancellation {
                mainHandler.post {
                    webView.destroy()
                }
            }
        }
    }
}
