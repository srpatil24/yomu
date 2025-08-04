package com.example.yomu.extensions.utils

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import android.webkit.WebChromeClient
import android.webkit.ConsoleMessage
import com.example.yomu.extensions.models.AjaxSearchConfig
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * WebView-based scraper for handling JavaScript interactions like expand buttons and AJAX search
 */
class WebViewScraper(private val context: Context) {
    
    /**
     * Load a page, optionally click an expand button, and return the final HTML
     */
    suspend fun scrapeWithExpandButton(
        url: String,
        expandButtonSelector: String? = null,
        chapterListSelector: String = ".chapter-list li", // Default fallback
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

                // Forward console.log from JS to Logcat for easier debugging
                webChromeClient = object : WebChromeClient() {
                    override fun onConsoleMessage(consoleMessage: ConsoleMessage): Boolean {
                        android.util.Log.d(
                            "WebViewScraperJS",
                            "${consoleMessage.message()} (line ${consoleMessage.lineNumber()})"
                        )
                        return true
                    }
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
                            setTimeout(function(){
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
                                var chaptersBefore = document.querySelectorAll('$chapterListSelector').length;
                                console.log('Found expand button, initial chapters:', chaptersBefore);
                                
                                // Function to try different click approaches
                                function tryAdvancedClick(button) {
                                    // Ensure button is visible
                                    try { button.scrollIntoView({behavior: 'instant', block: 'center'}); } catch(e) {}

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

                                    // Touch events (some mobile sites rely on these)
                                    try {
                                        ['touchstart','touchend'].forEach(function(t){
                                             var touchObj = new Touch({identifier: Date.now(), target: button, clientX:0, clientY:0});
                                             var touchEvent = new TouchEvent(t, {touches:[touchObj],targetTouches:[touchObj],changedTouches:[touchObj], bubbles:true, cancelable:true});
                                             button.dispatchEvent(touchEvent);
                                        });
                                    } catch(e) {
                                        // Touch API may not be supported; ignore
                                    }
                                    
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
                                
                                // Helper to count total chapter elements (even if hidden)
                                function chapterCount(){
                                    return document.querySelectorAll('$chapterListSelector').length;
                                }

                                // Kick-off: click once and start monitoring loop
                                tryAdvancedClick(buttonToClick);
                                var previousCount = chapterCount();
                                var stagnant = 0;

                                function monitor(consecutive){
                                    console.log('Monitor tick', consecutive, 'prev', previousCount);
                                    setTimeout(function(){
                                        var currentCount = chapterCount();
                                        console.log('Current chapter count', currentCount);

                                        // Detect growth in list
                                        if(currentCount > previousCount){
                                            previousCount = currentCount;
                                            stagnant = 0; // reset stagnation counter
                                        } else {
                                            stagnant++;
                                            console.log('Stagnant ticks', stagnant);
                                        }

                                        // Look for the button again (it is hidden while loading, then re-appears)
                                        var btn = document.querySelector('$expandButtonSelector') ||
                                                  document.querySelector('#show-more-chapters') ||
                                                  document.querySelector('.show-more') ||
                                                  document.querySelector('.readmore');

                                        if(btn){
                                            console.log('Clicking button again');
                                            tryAdvancedClick(btn);
                                            // Scroll to bottom each time we click to help site reveal items
                                            window.scrollTo(0, document.body.scrollHeight);
                                            consecutive = 0; // reset counter because button still exists
                                        }

                                        // Exit if list hasn't grown for 3 ticks
                                        if(stagnant >= 3){
                                            console.log('No growth for 3 ticks. Final chapters:', currentCount);
                                            HtmlExtractor.getHtml(document.documentElement.outerHTML);
                                        } else if(consecutive < 50){
                                            console.log('Continuing monitor loop, consecutive=', consecutive+1);
                                            monitor(consecutive + 1);
                                        } else {
                                            console.log('Expansion reached max attempts. Returning HTML');
                                            HtmlExtractor.getHtml(document.documentElement.outerHTML);
                                        }
                                    }, 1000);
                                }
                                monitor(0);
                            } else {
                                console.log('No expand button found, trying scroll-based loading');
                                var chaptersBefore = document.querySelectorAll('$chapterListSelector').length;
                                
                                // Try scrolling for infinite scroll
                                window.scrollTo(0, document.body.scrollHeight);
                                
                                setTimeout(function() {
                                    var chaptersAfterScroll = document.querySelectorAll('$chapterListSelector').length;
                                    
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

                            // Close the initial setTimeout wrapper – wait 1 s before first execution so site JS can finish
                            }, 1000);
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
    
    /**
     * Perform AJAX search by loading a page, entering a search query, and extracting results
     */
    suspend fun performAjaxSearch(
        searchQuery: String,
        ajaxConfig: AjaxSearchConfig,
        customHeaders: Map<String, String> = emptyMap()
    ): String = suspendCancellableCoroutine { continuation ->
        
        android.util.Log.d("WebViewScraper", "Starting AJAX search for query: $searchQuery")
        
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
                    
                    // Execute pre-search script if provided
                    val preScript = ajaxConfig.preSearchScript
                    if (!preScript.isNullOrEmpty()) {
                        webView.evaluateJavascript(preScript, null)
                    }
                    
                    // Perform the search
                    val searchScript = """
                        console.log('WebViewScraper: Starting AJAX search for query: ${searchQuery.replace("'", "\\'")}');
                        
                        try {
                            // Find search input and button
                            var searchInput = document.querySelector('${ajaxConfig.searchInputSelector}');
                            var searchButton = document.querySelector('${ajaxConfig.searchButtonSelector}');
                            
                            if (!searchInput) {
                                console.error('Search input not found with selector: ${ajaxConfig.searchInputSelector}');
                                HtmlExtractor.getHtml('ERROR: Search input not found');
                                return;
                            }
                            
                            if (!searchButton) {
                                console.error('Search button not found with selector: ${ajaxConfig.searchButtonSelector}');
                                HtmlExtractor.getHtml('ERROR: Search button not found');
                                return;
                            }
                            
                            // Clear input if configured
                            if (${ajaxConfig.clearInputBeforeSearch}) {
                                searchInput.value = '';
                                searchInput.dispatchEvent(new Event('input', { bubbles: true }));
                            }
                            
                            // Set search query
                            if (${ajaxConfig.simulateTyping}) {
                                // Simulate typing
                                let query = '${searchQuery.replace("'", "\\'")}';
                                let index = 0;
                                
                                function typeNext() {
                                    if (index < query.length) {
                                        searchInput.value += query[index];
                                        searchInput.dispatchEvent(new Event('input', { bubbles: true }));
                                        searchInput.dispatchEvent(new KeyboardEvent('keypress', { key: query[index] }));
                                        index++;
                                        setTimeout(typeNext, ${ajaxConfig.typingDelay});
                                    } else {
                                        // Finished typing, now search
                                        performSearch();
                                    }
                                }
                                
                                typeNext();
                            } else {
                                // Set value directly
                                searchInput.value = '${searchQuery.replace("'", "\\'")}';
                                searchInput.dispatchEvent(new Event('input', { bubbles: true }));
                                searchInput.dispatchEvent(new Event('change', { bubbles: true }));
                                
                                // Small delay before search
                                setTimeout(performSearch, 100);
                            }
                            
                            function performSearch() {
                                // Trigger search button
                                var triggerEvents = ${ajaxConfig.searchTriggerEvents.joinToString(",") { "'$it'" }};
                                
                                triggerEvents.forEach(function(eventType) {
                                    if (eventType === 'click') {
                                        searchButton.click();
                                    } else {
                                        searchButton.dispatchEvent(new Event(eventType, { bubbles: true }));
                                    }
                                });
                                
                                // Execute post-search script if provided
                                ${ajaxConfig.postSearchScript ?: ""}
                                
                                // Wait for results
                                var startTime = Date.now();
                                var maxWait = ${ajaxConfig.maxWaitTime};
                                
                                function checkForResults() {
                                    var elapsed = Date.now() - startTime;
                                    
                                    if (elapsed > maxWait) {
                                        console.log('Max wait time exceeded, returning current HTML');
                                        HtmlExtractor.getHtml(document.documentElement.outerHTML);
                                        return;
                                    }
                                    
                                    // Check if loading indicator is present
                                    var loadingElement = ${if (ajaxConfig.loadingSelector != null) "document.querySelector('${ajaxConfig.loadingSelector}')" else "null"};
                                    var isLoading = loadingElement && loadingElement.offsetParent !== null;
                                    
                                    // Check if results are present
                                    var resultsElement = document.querySelector('${ajaxConfig.waitForResultsSelector}');
                                    var hasResults = resultsElement && resultsElement.offsetParent !== null;
                                    
                                    // Check if no results indicator is present
                                    var noResultsElement = ${if (ajaxConfig.noResultsSelector != null) "document.querySelector('${ajaxConfig.noResultsSelector}')" else "null"};
                                    var hasNoResults = noResultsElement && noResultsElement.offsetParent !== null;
                                    
                                    // Check results container if specified
                                    var resultsContainer = ${if (ajaxConfig.resultsContainerSelector != null) "document.querySelector('${ajaxConfig.resultsContainerSelector}')" else "null"};
                                    var containerHasContent = !resultsContainer || (resultsContainer.children.length > 0 || resultsContainer.textContent.trim().length > 0);
                                    
                                    if ((!isLoading && hasResults && containerHasContent) || hasNoResults) {
                                        console.log('Results found or no results indicator present, waiting additional time...');
                                        setTimeout(function() {
                                            HtmlExtractor.getHtml(document.documentElement.outerHTML);
                                        }, ${ajaxConfig.additionalWaitTime});
                                    } else {
                                        console.log('Still waiting for results... (elapsed: ' + elapsed + 'ms)');
                                        setTimeout(checkForResults, 500);
                                    }
                                }
                                
                                // Start checking for results
                                setTimeout(checkForResults, 1000);
                            }
                            
                        } catch (error) {
                            console.error('Error during AJAX search:', error);
                            HtmlExtractor.getHtml('ERROR: ' + error.message);
                        }
                    """.trimIndent()
                    
                    webView.evaluateJavascript(searchScript, null)
                }
                
                override fun onReceivedError(view: WebView?, errorCode: Int, description: String?, failingUrl: String?) {
                    super.onReceivedError(view, errorCode, description, failingUrl)
                    android.util.Log.e("WebViewScraper", "WebView error during AJAX search: $errorCode - $description for URL: $failingUrl")
                    if (continuation.isActive) {
                        continuation.resume("ERROR: WebView error - $description")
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
            
            webView.loadUrl(ajaxConfig.searchPageUrl, headers)
            
            // Cleanup when cancelled
            continuation.invokeOnCancellation {
                mainHandler.post {
                    webView.destroy()
                }
            }
        }
    }
}
