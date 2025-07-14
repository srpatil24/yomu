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
        
        android.util.Log.d("WebViewScraper", "=== Starting WebView scraping ===")
        android.util.Log.d("WebViewScraper", "URL: $url")
        android.util.Log.d("WebViewScraper", "Expand button selector: $expandButtonSelector")
        android.util.Log.d("WebViewScraper", "Custom headers: $customHeaders")
        
        val mainHandler = Handler(Looper.getMainLooper())
        
        mainHandler.post {
            android.util.Log.d("WebViewScraper", "Creating WebView on main thread")
            val webView = WebView(context).apply {
                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    loadWithOverviewMode = true
                    useWideViewPort = true
                    userAgentString = customHeaders["User-Agent"] ?: userAgentString
                    // Enable additional settings for better compatibility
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
                    // All WebView operations must happen on main thread
                    mainHandler.post {
                        if (continuation.isActive) {
                            continuation.resume(html)
                        }
                        // Destroy WebView on main thread
                        webView.destroy()
                    }
                }
            }, "HtmlExtractor")
            
            webView.webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    android.util.Log.d("WebViewScraper", "Page finished loading: $url")
                    
                    if (expandButtonSelector.isNullOrEmpty()) {
                        // No expand button, just get the HTML
                        android.util.Log.d("WebViewScraper", "No expand button selector, getting HTML directly")
                        webView.evaluateJavascript(
                            "HtmlExtractor.getHtml(document.documentElement.outerHTML);",
                            null
                        )
                    } else {
                        // Click the expand button first, then wait and get HTML
                        android.util.Log.d("WebViewScraper", "Executing JavaScript to find and click expand button")
                        val clickScript = """
                            console.log('=== WebViewScraper Enhanced Debug ===');
                            console.log('Looking for expand button with selector: $expandButtonSelector');
                            
                            // First, let's examine the page structure
                            console.log('Page URL:', window.location.href);
                            console.log('Document ready state:', document.readyState);
                            
                            var expandButton = document.querySelector('$expandButtonSelector');
                            console.log('Found expand button:', expandButton);
                            
                            // Also try alternative selectors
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
                            
                            console.log('Alt button 1 (#show-more-chapters):', altButton1);
                            console.log('Alt button 2 (#show-more-chapters span):', altButton2);
                            console.log('Alt button 3 ([id*="show-more"]):', altButton3);
                            console.log('Alt button 4 (.readmore):', altButton4);
                            console.log('Alt button 5 (.show-more):', altButton5);
                            console.log('Alt button 6 (button[onclick*="more"]):', altButton6);
                            console.log('Alt button 7 (a[href*="more"]):', altButton7);
                            console.log('Alt button 8 ([data-load-more]):', altButton8);
                            console.log('Alt button 9 (.load-more):', altButton9);
                            console.log('Alt button 10 (button[data-action="load-more"]):', altButton10);
                            
                            var buttonToClick = expandButton || altButton1 || altButton2 || altButton3 || altButton4 || altButton5 || altButton6 || altButton7 || altButton8 || altButton9 || altButton10;
                            
                            if (buttonToClick) {
                                var chaptersBefore = document.querySelectorAll('.chapter-list li').length;
                                console.log('Initial chapters before click:', chaptersBefore);
                                console.log('Button element:', buttonToClick.tagName, buttonToClick.className, buttonToClick.id);
                                console.log('Button text:', buttonToClick.textContent.trim());
                                console.log('Button onclick:', buttonToClick.onclick);
                                console.log('Button data attributes:', buttonToClick.dataset);
                                
                                // Check if button has any event listeners or data attributes (safely)
                                var buttonEvents;
                                try {
                                    buttonEvents = (typeof getEventListeners !== 'undefined') ? getEventListeners(buttonToClick) : 'getEventListeners not available';
                                } catch(e) {
                                    buttonEvents = 'getEventListeners error: ' + e.message;
                                }
                                console.log('Button event listeners:', buttonEvents);
                                
                                // Look for any CSRF tokens or other hidden form data
                                var csrfToken = document.querySelector('meta[name="csrf-token"]');
                                var ajaxToken = document.querySelector('meta[name="_token"]');
                                console.log('CSRF token:', csrfToken ? csrfToken.content : 'none');
                                console.log('Ajax token:', ajaxToken ? ajaxToken.content : 'none');
                                
                                // Function to try different click approaches
                                function tryAdvancedClick(button) {
                                    console.log('Trying advanced click methods...');
                                    
                                    // Method 1: Standard click
                                    button.click();
                                    
                                    // Method 2: Mouse events with all phases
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
                                    
                                    // Method 3: Try triggering any onclick handlers directly
                                    if (button.onclick) {
                                        console.log('Executing onclick handler directly');
                                        button.onclick.call(button);
                                    }
                                    
                                    // Method 4: Check for data attributes and try to simulate their actions
                                    if (button.dataset.action) {
                                        console.log('Found data-action:', button.dataset.action);
                                    }
                                    
                                    // Method 5: Look for any parent elements that might handle the click
                                    var parent = button.parentElement;
                                    if (parent && parent.onclick) {
                                        console.log('Trying parent onclick handler');
                                        parent.onclick.call(parent);
                                    }
                                    
                                    // Method 6: Focus and trigger key events
                                    button.focus();
                                    var enterEvent = new KeyboardEvent('keydown', {
                                        key: 'Enter',
                                        code: 'Enter',
                                        bubbles: true,
                                        cancelable: true
                                    });
                                    button.dispatchEvent(enterEvent);
                                    
                                    var spaceEvent = new KeyboardEvent('keydown', {
                                        key: ' ',
                                        code: 'Space',
                                        bubbles: true,
                                        cancelable: true
                                    });
                                    button.dispatchEvent(spaceEvent);
                                }
                                
                                // Initial click attempt
                                tryAdvancedClick(buttonToClick);
                                
                                // Function to check if more chapters loaded and try again
                                function checkAndLoadMore(attempt) {
                                    setTimeout(function() {
                                        var chaptersAfter = document.querySelectorAll('.chapter-list li').length;
                                        console.log('Attempt ' + attempt + ': Chapters after click:', chaptersAfter);
                                        
                                        // Try multiple scroll approaches
                                        console.log('Trying multiple scroll approaches...');
                                        
                                        // Scroll to bottom
                                        window.scrollTo(0, document.body.scrollHeight);
                                        
                                        // Also try scrolling the chapter list container specifically
                                        var chapterContainer = document.querySelector('.chapter-list') || 
                                                             document.querySelector('#chapter-list') ||
                                                             document.querySelector('[class*="chapter"]');
                                        
                                        if (chapterContainer) {
                                            console.log('Found chapter container, scrolling it');
                                            chapterContainer.scrollTop = chapterContainer.scrollHeight;
                                        }
                                        
                                        // Trigger scroll events
                                        window.dispatchEvent(new Event('scroll'));
                                        if (chapterContainer) {
                                            chapterContainer.dispatchEvent(new Event('scroll'));
                                        }
                                        
                                        // Wait after scrolling and check again
                                        setTimeout(function() {
                                            var chaptersAfterScroll = document.querySelectorAll('.chapter-list li').length;
                                            console.log('Chapters after scroll:', chaptersAfterScroll);
                                            
                                            // Look for any new buttons that might have appeared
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
                                                                    !newButton.disabled &&
                                                                    (newButton.textContent.toLowerCase().includes('more') || 
                                                                     newButton.textContent.toLowerCase().includes('load') ||
                                                                     newButton.dataset.loadMore);
                                            
                                            console.log('Button still active:', isButtonStillActive);
                                            if (newButton) {
                                                console.log('Button text content:', newButton.textContent.trim());
                                                console.log('Button display style:', window.getComputedStyle(newButton).display);
                                                console.log('Button visibility:', window.getComputedStyle(newButton).visibility);
                                                console.log('Button disabled:', newButton.disabled);
                                            }
                                            
                                            // Check if we're making progress or if we should stop
                                            var hasProgressed = chaptersAfterScroll > chaptersBefore;
                                            console.log('Has progressed:', hasProgressed, 'from', chaptersBefore, 'to', chaptersAfterScroll);
                                            
                                            if (isButtonStillActive && attempt < 15 && (hasProgressed || attempt < 3)) {
                                                console.log('Continuing expansion. Attempt:', attempt + 1);
                                                tryAdvancedClick(newButton);
                                                checkAndLoadMore(attempt + 1);
                                            } else {
                                                var finalChapters = document.querySelectorAll('.chapter-list li').length;
                                                console.log('=== Expansion Complete ===');
                                                console.log('Final chapter count:', finalChapters);
                                                console.log('Started with:', chaptersBefore, 'Ended with:', finalChapters);
                                                console.log('Total attempts:', attempt);
                                                
                                                // One final scroll to ensure we have everything
                                                window.scrollTo(0, document.body.scrollHeight);
                                                setTimeout(function() {
                                                    console.log('Getting final HTML');
                                                    HtmlExtractor.getHtml(document.documentElement.outerHTML);
                                                }, 2000);
                                            }
                                        }, 2000); // Wait 2 seconds after scrolling
                                    }, 4000); // Wait 4 seconds between attempts for more time
                                }
                                
                                // Start the checking process
                                checkAndLoadMore(1);
                            } else {
                                console.log('=== No Expand Button Found ===');
                                var chaptersBefore = document.querySelectorAll('.chapter-list li').length;
                                console.log('Chapters visible without expand:', chaptersBefore);
                                
                                // Try scrolling anyway in case of infinite scroll
                                console.log('Trying scroll-based loading...');
                                window.scrollTo(0, document.body.scrollHeight);
                                
                                setTimeout(function() {
                                    var chaptersAfterScroll = document.querySelectorAll('.chapter-list li').length;
                                    console.log('Chapters after scroll:', chaptersAfterScroll);
                                    
                                    if (chaptersAfterScroll > chaptersBefore) {
                                        console.log('Infinite scroll detected, continuing...');
                                        // If infinite scroll works, try a few more times
                                        var scrollAttempts = 0;
                                        function continueScrolling() {
                                            if (scrollAttempts < 5) {
                                                scrollAttempts++;
                                                window.scrollTo(0, document.body.scrollHeight);
                                                setTimeout(continueScrolling, 3000);
                                            } else {
                                                console.log('Getting HTML after scroll loading');
                                                HtmlExtractor.getHtml(document.documentElement.outerHTML);
                                            }
                                        }
                                        setTimeout(continueScrolling, 3000);
                                    } else {
                                        console.log('Getting HTML without expand functionality');
                                        HtmlExtractor.getHtml(document.documentElement.outerHTML);
                                    }
                                }, 3000);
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
            
            android.util.Log.d("WebViewScraper", "Loading URL with headers: $headers")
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
