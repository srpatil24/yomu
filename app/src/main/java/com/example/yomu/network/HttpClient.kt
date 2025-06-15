package com.example.yomu.network

import kotlinx.coroutines.delay
import okhttp3.*
import okhttp3.logging.HttpLoggingInterceptor
import java.io.IOException
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.random.Random

@Singleton
class HttpClient @Inject constructor() {
    
    private val client: OkHttpClient
    
    init {
        val loggingInterceptor = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }
        
        client = OkHttpClient.Builder()
            .addInterceptor(loggingInterceptor)
            .addInterceptor(UserAgentInterceptor())
            .addInterceptor(ThrottleInterceptor())
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }
    
    suspend fun get(url: String, headers: Map<String, String> = emptyMap()): String {
        val requestBuilder = Request.Builder()
            .url(url)
            .get()
        
        // Add custom headers
        headers.forEach { (key, value) ->
            requestBuilder.addHeader(key, value)
        }
        
        val request = requestBuilder.build()
        
        return executeWithRetry(request)
    }
    
    suspend fun post(url: String, body: RequestBody, headers: Map<String, String> = emptyMap()): String {
        val requestBuilder = Request.Builder()
            .url(url)
            .post(body)
        
        // Add custom headers
        headers.forEach { (key, value) ->
            requestBuilder.addHeader(key, value)
        }
        
        val request = requestBuilder.build()
        
        return executeWithRetry(request)
    }
    
    private suspend fun executeWithRetry(request: Request, maxRetries: Int = 3): String {
        var lastException: IOException? = null
        
        repeat(maxRetries) { attempt ->
            try {
                val response = client.newCall(request).execute()
                
                if (response.isSuccessful) {
                    return response.body?.string() ?: ""
                } else {
                    when (response.code) {
                        429 -> {
                            // Rate limited - wait longer
                            val retryAfter = response.header("Retry-After")?.toLongOrNull() ?: 60
                            delay(retryAfter * 1000)
                        }
                        in 500..599 -> {
                            // Server error - retry with exponential backoff
                            delay(1000L * (attempt + 1) * (attempt + 1))
                        }
                        else -> {
                            throw IOException("HTTP ${response.code}: ${response.message}")
                        }
                    }
                }
            } catch (e: IOException) {
                lastException = e
                if (attempt < maxRetries - 1) {
                    // Exponential backoff
                    delay(1000L * (attempt + 1) * (attempt + 1))
                }
            }
        }
        
        throw lastException ?: IOException("Request failed after $maxRetries attempts")
    }
}

/**
 * Interceptor to add realistic User-Agent headers
 */
class UserAgentInterceptor : Interceptor {
    private val userAgents = listOf(
        "Mozilla/5.0 (Linux; Android 13; SM-G991B) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/112.0.0.0 Mobile Safari/537.36",
        "Mozilla/5.0 (Linux; Android 12; Pixel 6) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/111.0.0.0 Mobile Safari/537.36",
        "Mozilla/5.0 (Linux; Android 11; OnePlus 9) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/110.0.0.0 Mobile Safari/537.36"
    )
    
    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()
        
        val newRequest = originalRequest.newBuilder()
            .header("User-Agent", userAgents.random())
            .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,image/webp,image/apng,*/*;q=0.8")
            .header("Accept-Language", "en-US,en;q=0.9")
            .header("Accept-Encoding", "gzip, deflate")
            .header("DNT", "1")
            .header("Connection", "keep-alive")
            .header("Upgrade-Insecure-Requests", "1")
            .header("Sec-Fetch-Dest", "document")
            .header("Sec-Fetch-Mode", "navigate")
            .header("Sec-Fetch-Site", "none")
            .build()
        
        return chain.proceed(newRequest)
    }
}

/**
 * Interceptor to throttle requests with randomized delays
 */
class ThrottleInterceptor : Interceptor {
    private var lastRequestTime = 0L
    private val minDelay = 2000L // 2 seconds
    private val maxDelay = 5000L // 5 seconds
    
    override fun intercept(chain: Interceptor.Chain): Response {
        val currentTime = System.currentTimeMillis()
        val timeSinceLastRequest = currentTime - lastRequestTime
        
        if (timeSinceLastRequest < minDelay) {
            val delay = Random.nextLong(minDelay, maxDelay)
            Thread.sleep(delay)
        }
        
        lastRequestTime = System.currentTimeMillis()
        return chain.proceed(chain.request())
    }
} 