package com.skylake.skytv.jgorunner.core

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.TimeUnit
import kotlin.math.min
import kotlin.math.pow

sealed class ServerHealthState {
    object Idle : ServerHealthState()
    data class Checking(val attempt: Int) : ServerHealthState()
    object RunningAndAuthenticated : ServerHealthState()
    object RunningLoginRequired : ServerHealthState()
    data class Down(val reason: String) : ServerHealthState()
}

object ServerHealthRepository {
    private const val TAG = "ServerLoginCheck"

    private val _healthState = MutableStateFlow<ServerHealthState>(ServerHealthState.Idle)
    val healthState: StateFlow<ServerHealthState> = _healthState.asStateFlow()

    private val httpClient: OkHttpClient by lazy {
        NetworkClientHolder.unsafeOkHttpClient.newBuilder()
            .connectTimeout(1500, TimeUnit.MILLISECONDS)
            .readTimeout(1500, TimeUnit.MILLISECONDS)
            .callTimeout(3000, TimeUnit.MILLISECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }

    private fun isPortListening(port: Int, timeoutMs: Int = 100): Boolean {
        return try {
            Socket().use { socket ->
                socket.connect(InetSocketAddress("127.0.0.1", port), timeoutMs)
                true
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun executeCheck(url: String): Int? {
        return try {
            val request = Request.Builder()
                .url(url)
                .get()
                .build()
            httpClient.newCall(request).execute().use { response ->
                response.code
            }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun checkServerHealth(
        port: Int = 5350,
        baseDelay: Long = 100L,
        maxDelay: Long = 1500L,
        maxAttempts: Int = 10,
        isHTTPS: Boolean = false
    ): ServerHealthState = withContext(Dispatchers.IO) {
        val scheme = if (isHTTPS) "https" else "http"
        val aliveUrl = "$scheme://localhost:$port/dashtime"
        val authUrlPrimary = "$scheme://localhost:$port/live/mpd/143"
        val authUrlFallback = "$scheme://localhost:$port/play/143"

        var lastResponseCode: Int? = null
        var retry500Count = 0

        fun calculateDelay(attempt: Int): Long {
            val delayDuration = baseDelay * (1.5.pow(attempt.toDouble())).toLong()
            return min(delayDuration, maxDelay)
        }

        for (attempt in 0 until maxAttempts) {
            _healthState.value = ServerHealthState.Checking(attempt + 1)

            if (!isPortListening(port)) {
                Log.d(TAG, "Attempt #${attempt + 1}: Port $port closed (TCP refuse).")
                if (attempt < maxAttempts - 1) {
                    val delayDuration = calculateDelay(attempt)
                    delay(delayDuration)
                }
                continue
            }

            Log.d(TAG, "Attempt #${attempt + 1}: Checking server status at $aliveUrl")


            val aliveCode = executeCheck(aliveUrl)
            if (aliveCode != 200) {
                Log.d(TAG, "Server alive check (/dashtime) returned: $aliveCode")
                if (attempt < maxAttempts - 1) {
                    val delayDuration = calculateDelay(attempt)
                    delay(delayDuration)
                }
                continue
            }

            Log.d(TAG, "Server is alive. Tier 2: Checking login status at $authUrlPrimary")

            var loginCode = executeCheck(authUrlPrimary)
            if (loginCode != 200) {
                Log.d(TAG, "Primary login endpoint returned $loginCode. Trying fallback ($authUrlFallback)")
                val fallbackCode = executeCheck(authUrlFallback)
                if (fallbackCode == 200) {
                    loginCode = 200
                } else if (fallbackCode != null) {
                    loginCode = fallbackCode
                }
            }

            lastResponseCode = loginCode

            when (loginCode) {
                200 -> {
                    Log.d(TAG, "Server is up and logged in (Response Code: 200).")
                    val state = ServerHealthState.RunningAndAuthenticated
                    _healthState.value = state
                    return@withContext state
                }
                500 -> {
                    retry500Count++
                    Log.w(TAG, "Server error (500) encountered during login check. Retry count: $retry500Count")
                    if (retry500Count >= 4) {
                        Log.e(TAG, "Max retries for 500 errors reached. User is NOT logged in.")
                        val state = ServerHealthState.RunningLoginRequired
                        _healthState.value = state
                        return@withContext state
                    }
                    val delayDuration = calculateDelay(retry500Count)
                    delay(delayDuration)
                }
                else -> {
                    Log.w(TAG, "Unexpected or null Response Code during login check: $loginCode")
                }
            }

            if (attempt < maxAttempts - 1) {
                val delayDuration = calculateDelay(attempt)
                delay(delayDuration)
            }
        }

        if (isPortListening(port)) {
            Log.d(TAG, "All /dashtime checks failed. Executing final safety check against $authUrlPrimary")
            var finalCode = executeCheck(authUrlPrimary)
            if (finalCode != 200) {
                val fallbackCode = executeCheck(authUrlFallback)
                if (fallbackCode == 200) {
                    finalCode = 200
                } else if (fallbackCode != null) {
                    finalCode = fallbackCode
                }
            }

            when (finalCode) {
                200 -> {
                    Log.d(TAG, "Final safety check succeeded: Server is up and logged in (200 OK).")
                    val state = ServerHealthState.RunningAndAuthenticated
                    _healthState.value = state
                    return@withContext state
                }
                500 -> {
                    Log.w(TAG, "Final safety check returned 500: Server is up, but user is NOT logged in.")
                    val state = ServerHealthState.RunningLoginRequired
                    _healthState.value = state
                    return@withContext state
                }
            }
        }

        Log.e(TAG, "Max attempts reached. Server is DOWN. Last Response Code: $lastResponseCode")
        val baseUrl = "$scheme://localhost:$port/"
        val firstTwoLines = fetchUrlFirstTwoLines(baseUrl)
        if (firstTwoLines.isNotEmpty()) {
            com.skylake.skytv.jgorunner.services.BinaryService.instance?.clearAndSetOutput(firstTwoLines)
        }
        val reasonText = if (firstTwoLines.isNotEmpty()) {
            firstTwoLines
        } else {
            "Max attempts ($maxAttempts) reached. Last code: $lastResponseCode"
        }
        val state = ServerHealthState.Down(reasonText)
        _healthState.value = state
        return@withContext state
    }

    fun extractFirstTwoLines(raw: String): String {
        if (raw.isBlank()) return ""
        val formatted = raw
            .replace(Regex("(?i)<br\\s*/?>"), "\n")
            .replace(Regex("(?i)</?(p|div|h[1-6]|title|header|section|li|tr)[^>]*>"), "\n")
            .replace(Regex("<[^>]*>"), "")
            .replace("&nbsp;", " ")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&amp;", "&")
            .replace("&quot;", "\"")

        val lines = formatted.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        if (lines.isNotEmpty()) {
            return lines.take(2).joinToString("\n")
        }

        return raw.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .take(2)
            .joinToString("\n")
    }

    private fun fetchUrlFirstTwoLines(url: String): String {
        return try {
            val request = Request.Builder()
                .url(url)
                .get()
                .build()
            httpClient.newCall(request).execute().use { response ->
                val bodyString = response.body?.string()?.trim() ?: ""
                val rawText = if (bodyString.isNotEmpty()) {
                    bodyString
                } else {
                    "HTTP ${response.code} ${response.message}"
                }
                extractFirstTwoLines(rawText)
            }
        } catch (e: Exception) {
            val errText = e.message ?: e.toString()
            extractFirstTwoLines(errText)
        }
    }
}
