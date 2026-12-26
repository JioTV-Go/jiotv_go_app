package com.skylake.skytv.jgorunner.core

import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.IOException
import java.net.InetSocketAddress
import java.net.Socket
import kotlin.coroutines.resume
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
    private const val LOCAL_HOST = "127.0.0.1"
    private const val MAX_PREVIEW_BYTES = 4096L
    private const val MAX_500_RETRIES = 4

    private val checkMutex = Mutex()

    private val _healthState = MutableStateFlow<ServerHealthState>(ServerHealthState.Idle)
    val healthState: StateFlow<ServerHealthState> = _healthState.asStateFlow()

    private val httpClient: OkHttpClient
        get() = NetworkClientHolder.unsafeOkHttpClient

    private fun isAuthSuccessCode(code: Int?): Boolean = code == 200 || code == 302

    private fun isPortListening(port: Int, timeoutMs: Int = 100): Boolean {
        return try {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(LOCAL_HOST, port), timeoutMs)
                true
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun calculateDelay(attempt: Int, baseDelay: Long, maxDelay: Long): Long {
        val delayDuration = (baseDelay * 1.5.pow(attempt.toDouble())).toLong()
        return min(delayDuration, maxDelay)
    }

    private suspend fun executeCheck(url: String): Int? = suspendCancellableCoroutine { cont ->
        val request = try {
            Request.Builder()
                .url(url)
                .get()
                .build()
        } catch (e: Exception) {
            Log.w(TAG, "Invalid request URL ($url): ${e.message}")
            if (cont.isActive) cont.resume(null)
            return@suspendCancellableCoroutine
        }

        val call = httpClient.newCall(request)
        cont.invokeOnCancellation { call.cancel() }

        call.enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                if (cont.isActive) {
                    Log.d(TAG, "Request to $url failed: ${e.javaClass.simpleName}: ${e.message}")
                    cont.resume(null)
                }
            }

            override fun onResponse(call: Call, response: Response) {
                val code = response.use { it.code }
                if (cont.isActive) {
                    cont.resume(code)
                }
            }
        })
    }

    private suspend fun checkAuthEndpoints(primaryUrl: String, fallbackUrl: String): Int? {
        val primaryCode = executeCheck(primaryUrl)
        if (isAuthSuccessCode(primaryCode)) return primaryCode

        Log.d(TAG, "Primary login endpoint returned $primaryCode. Trying fallback ($fallbackUrl)")
        val fallbackCode = executeCheck(fallbackUrl)
        if (isAuthSuccessCode(fallbackCode)) return fallbackCode

        // Preserve auth/server signals (401, 403, 500) instead of letting a fallback 404 overwrite them
        return when {
            primaryCode in setOf(401, 403, 500) -> primaryCode
            fallbackCode in setOf(401, 403, 500) -> fallbackCode
            else -> fallbackCode ?: primaryCode
        }
    }

    suspend fun checkServerHealth(
        port: Int = 5350,
        baseDelay: Long = 100L,
        maxDelay: Long = 1500L,
        maxAttempts: Int = 10,
        isHTTPS: Boolean = false
    ): ServerHealthState = checkMutex.withLock {
        withContext(Dispatchers.IO) {
            val scheme = if (isHTTPS) "https" else "http"
            val aliveUrl = "$scheme://$LOCAL_HOST:$port/dashtime"
            val authUrlPrimary = "$scheme://$LOCAL_HOST:$port/live/l/143"
            val authUrlFallback = "$scheme://$LOCAL_HOST:$port/live/mpd/143"

            var lastResponseCode: Int? = null
            var retry500Count = 0
            var sawAlive200 = false

            try {
                for (attempt in 0 until maxAttempts) {
                    _healthState.value = ServerHealthState.Checking(attempt + 1)

                    if (!isPortListening(port)) {
                        Log.d(TAG, "Attempt #${attempt + 1}: Port $port closed (TCP refuse).")
                        if (attempt < maxAttempts - 1) {
                            delay(calculateDelay(attempt, baseDelay, maxDelay))
                        }
                        continue
                    }

                    Log.d(TAG, "Attempt #${attempt + 1}: Checking server status at $aliveUrl")
                    val aliveCode = executeCheck(aliveUrl)
                    lastResponseCode = aliveCode

                    if (aliveCode != 200) {
                        Log.d(TAG, "Server alive check (/dashtime) returned: $aliveCode")
                        if (attempt < maxAttempts - 1) {
                            delay(calculateDelay(attempt, baseDelay, maxDelay))
                        }
                        continue
                    }

                    sawAlive200 = true
                    Log.d(TAG, "Server is alive. Tier 2: Checking login status at $authUrlPrimary")

                    val loginCode = checkAuthEndpoints(authUrlPrimary, authUrlFallback)
                    lastResponseCode = loginCode

                    when (loginCode) {
                        200, 302 -> {
                            Log.d(TAG, "Server is up and logged in (Response Code: $loginCode).")
                            return@withContext ServerHealthState.RunningAndAuthenticated
                                .also { _healthState.value = it }
                        }
                        401, 403 -> {
                            Log.w(TAG, "Auth rejected (Response Code: $loginCode). User is NOT logged in.")
                            return@withContext ServerHealthState.RunningLoginRequired
                                .also { _healthState.value = it }
                        }
                        500 -> {
                            retry500Count++
                            Log.w(TAG, "Server error (500) during login check. Retry count: $retry500Count")
                            if (retry500Count >= MAX_500_RETRIES) {
                                Log.e(TAG, "Max retries for 500 errors reached. User is NOT logged in.")
                                return@withContext ServerHealthState.RunningLoginRequired
                                    .also { _healthState.value = it }
                            }
                            if (attempt < maxAttempts - 1) {
                                delay(calculateDelay(retry500Count, baseDelay, maxDelay))
                            }
                            continue
                        }
                        else -> {
                            Log.w(TAG, "Unexpected or null response code during login check: $loginCode")
                        }
                    }

                    if (attempt < maxAttempts - 1) {
                        delay(calculateDelay(attempt, baseDelay, maxDelay))
                    }
                }

                // Server responded to /dashtime and kept returning 500 on auth until maxAttempts ran out
                if (sawAlive200 && retry500Count > 0 && lastResponseCode == 500) {
                    Log.w(TAG, "Server is alive but auth kept returning 500. User is NOT logged in.")
                    return@withContext ServerHealthState.RunningLoginRequired
                        .also { _healthState.value = it }
                }

                // Fallback check only when the port is open but /dashtime never returned 200
                val portOpen = isPortListening(port)
                if (!sawAlive200 && portOpen) {
                    Log.d(TAG, "All /dashtime checks failed. Executing final safety check against $authUrlPrimary")
                    val finalCode = checkAuthEndpoints(authUrlPrimary, authUrlFallback)
                    lastResponseCode = finalCode

                    when (finalCode) {
                        200, 302 -> {
                            Log.d(TAG, "Final safety check succeeded: Server is up and logged in ($finalCode).")
                            return@withContext ServerHealthState.RunningAndAuthenticated
                                .also { _healthState.value = it }
                        }
                        401, 403, 500 -> {
                            Log.w(TAG, "Final safety check returned $finalCode: Server is up, user is NOT logged in.")
                            return@withContext ServerHealthState.RunningLoginRequired
                                .also { _healthState.value = it }
                        }
                    }
                }

                Log.e(TAG, "Max attempts reached. Server is DOWN. Last Response Code: $lastResponseCode")
                val firstTwoLines = if (portOpen) {
                    fetchUrlFirstTwoLines("$scheme://$LOCAL_HOST:$port/")
                } else {
                    ""
                }
                val reasonText = firstTwoLines.ifEmpty {
                    "Max attempts ($maxAttempts) reached. Last code: $lastResponseCode"
                }

                ServerHealthState.Down(reasonText).also { _healthState.value = it }
            } catch (e: CancellationException) {
                _healthState.value = ServerHealthState.Idle
                throw e
            }
        }
    }

    fun extractFirstTwoLines(raw: String): String {
        if (raw.isBlank()) return ""
        val formatted = raw
            .replace(Regex("(?is)<(script|style)[^>]*>.*?</\\1>"), "")
            .replace(Regex("(?i)<br\\s*/?>"), "\n")
            .replace(Regex("(?i)</?(p|div|h[1-6]|title|header|section|li|tr)[^>]*>"), "\n")
            .replace(Regex("<[^>]*>"), "")
            .replace("&nbsp;", " ")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")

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

    private suspend fun fetchUrlFirstTwoLines(url: String): String = suspendCancellableCoroutine { cont ->
        val request = try {
            Request.Builder()
                .url(url)
                .get()
                .build()
        } catch (e: Exception) {
            if (cont.isActive) cont.resume(extractFirstTwoLines(e.message ?: e.toString()))
            return@suspendCancellableCoroutine
        }

        val call = httpClient.newCall(request)
        cont.invokeOnCancellation { call.cancel() }

        call.enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                if (cont.isActive) {
                    cont.resume(extractFirstTwoLines(e.message ?: e.toString()))
                }
            }

            override fun onResponse(call: Call, response: Response) {
                val result = try {
                    response.use { res ->
                        val preview = res.peekBody(MAX_PREVIEW_BYTES).string().trim()
                        val rawText = preview.ifEmpty { "HTTP ${res.code} ${res.message}" }
                        extractFirstTwoLines(rawText)
                    }
                } catch (e: Exception) {
                    extractFirstTwoLines(e.message ?: e.toString())
                }
                if (cont.isActive) {
                    cont.resume(result)
                }
            }
        })
    }
}
