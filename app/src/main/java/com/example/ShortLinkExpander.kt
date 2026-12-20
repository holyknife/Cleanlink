package com.example

import android.os.Handler
import android.os.Looper
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

sealed class CleanResult {
    data object NoLinks : CleanResult()
    data class Success(val cleanedText: String) : CleanResult()
    data object ExpandError : CleanResult()
}

class CleanTaskHandle {
    private val cancelled = AtomicBoolean(false)

    fun cancel() {
        cancelled.set(true)
    }

    fun isCancelled(): Boolean = cancelled.get()
}

object ShortLinkExpander {

    private const val TIMEOUT_MS = 5_000L
    private const val MAX_REDIRECTS = 10
    private const val USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"

    private val executor = Executors.newCachedThreadPool()
    private val mainHandler = Handler(Looper.getMainLooper())

    fun cleanTextAsync(
        input: String,
        onResult: (CleanResult) -> Unit
    ): CleanTaskHandle {
        val handle = CleanTaskHandle()
        val spans = LinkRules.extractUrlSpans(input)
        if (spans.isEmpty()) {
            onResult(CleanResult.NoLinks)
            return handle
        }

        val shortUrls = spans.map { it.url }.filter { LinkRules.isShortLink(it) }.distinct()
        if (shortUrls.isEmpty()) {
            val cleaned = LinkRules.replaceSpans(input, spans) { span ->
                LinkRules.cleanUrl(span.url)
            }
            onResult(CleanResult.Success(cleaned))
            return handle
        }

        executor.execute {
            if (handle.isCancelled()) return@execute
            val expandedMap = HashMap<String, String>(shortUrls.size)
            val deadlineNanos = System.nanoTime() + TIMEOUT_MS * 1_000_000L

            try {
                for (shortUrl in shortUrls) {
                    if (handle.isCancelled()) return@execute
                    expandedMap[shortUrl] = expandSingle(shortUrl, deadlineNanos)
                }
                val cleaned = LinkRules.replaceSpans(input, spans) { span ->
                    val target = expandedMap[span.url] ?: span.url
                    LinkRules.cleanUrl(target)
                }
                mainHandler.post {
                    if (!handle.isCancelled()) {
                        onResult(CleanResult.Success(cleaned))
                    }
                }
            } catch (_: Exception) {
                mainHandler.post {
                    if (!handle.isCancelled()) {
                        onResult(CleanResult.ExpandError)
                    }
                }
            }
        }
        return handle
    }

    @Throws(IOException::class)
    private fun expandSingle(rawUrl: String, deadlineNanos: Long): String {
        var currentUrl = if (
            rawUrl.startsWith("http://", ignoreCase = true) ||
            rawUrl.startsWith("https://", ignoreCase = true)
        ) {
            rawUrl
        } else {
            "https://$rawUrl"
        }

        var hops = 0
        while (hops < MAX_REDIRECTS) {
            val remainingMs = ((deadlineNanos - System.nanoTime()) / 1_000_000L).toInt()
            if (remainingMs <= 0) {
                throw IOException("Short link expansion timed out")
            }

            var response = requestHeaderOnly(currentUrl, "HEAD", remainingMs)
            if (response.code == 405 || response.code == 501 ||
                (response.code == 200 && response.location == null && hops == 0)
            ) {
                val retryRemainingMs = ((deadlineNanos - System.nanoTime()) / 1_000_000L).toInt()
                if (retryRemainingMs <= 0) {
                    throw IOException("Short link expansion timed out")
                }
                response = requestHeaderOnly(currentUrl, "GET", retryRemainingMs)
            }

            val location = response.location
            if (response.code in 300..399 && !location.isNullOrBlank()) {
                val resolved = URI(currentUrl).resolve(location.trim()).toString()
                if (!resolved.startsWith("http://", ignoreCase = true) &&
                    !resolved.startsWith("https://", ignoreCase = true)
                ) {
                    if (hops > 0) return currentUrl
                    throw IOException("Unsupported redirect scheme")
                }
                currentUrl = resolved
                hops++
                continue
            }

            if (hops > 0) {
                return currentUrl
            }

            throw IOException("No redirect returned (HTTP ${response.code})")
        }

        return currentUrl
    }

    private data class HeaderResponse(val code: Int, val location: String?)

    @Throws(IOException::class)
    private fun requestHeaderOnly(
        urlString: String,
        method: String,
        timeoutMs: Int
    ): HeaderResponse {
        val url = URL(urlString)
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = method
            instanceFollowRedirects = false
            connectTimeout = timeoutMs
            readTimeout = timeoutMs
            useCaches = false
            setRequestProperty("User-Agent", USER_AGENT)
            setRequestProperty("Accept", "*/*")
        }
        return try {
            val code = conn.responseCode
            val location = conn.getHeaderField("Location")
            HeaderResponse(code, location)
        } finally {
            conn.disconnect()
        }
    }
}
