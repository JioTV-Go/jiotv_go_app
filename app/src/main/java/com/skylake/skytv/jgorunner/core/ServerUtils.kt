package com.skylake.skytv.jgorunner.core

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.security.SecureRandom
import java.security.cert.X509Certificate
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager
import kotlin.math.min
import kotlin.math.pow
import kotlin.time.Duration.Companion.milliseconds

object NetworkClientHolder {
    private val trustAllCerts = arrayOf<TrustManager>(object : X509TrustManager {
        override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) {}
        override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) {}
        override fun getAcceptedIssuers(): Array<X509Certificate> = arrayOf()
    })

    private val sslContext = SSLContext.getInstance("TLS").apply {
        init(null, trustAllCerts, SecureRandom())
    }

    val unsafeOkHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .sslSocketFactory(sslContext.socketFactory, trustAllCerts[0] as X509TrustManager)
            .hostnameVerifier { _, _ -> true }
            .connectTimeout(1500, TimeUnit.MILLISECONDS)
            .readTimeout(1500, TimeUnit.MILLISECONDS)
            .callTimeout(3000, TimeUnit.MILLISECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }
}

suspend fun checkServerStatus(
    port: Int = 5350,
    onLoginSuccess: () -> Unit,
    onLoginFailure: () -> Unit,
    onServerDown: () -> Unit,
    baseDelay: Long = 100L,
    maxDelay: Long = 1500L,
    maxAttempts: Int = 10,
    isHTTPS: Boolean = false
) {
    val scheme = if (isHTTPS) "https" else "http"
    val primaryUrl = "$scheme://localhost:$port/channels"
    val fallbackUrl = "$scheme://localhost:$port/live/mpd/143"
    val client = NetworkClientHolder.unsafeOkHttpClient

    var lastResponseCode: Int? = null
    var retry500Count = 0

    fun calculateDelay(attempt: Int): Long {
        val delay = baseDelay * (1.5.pow(attempt.toDouble())).toLong()
        return min(delay, maxDelay)
    }

    fun executeCheck(url: String): Int? {
        return try {
            val request = Request.Builder()
                .url(url)
                .head()
                .build()
            client.newCall(request).execute().use { response ->
                response.code
            }
        } catch (_: Exception) {
            null
        }
    }

    for (attempt in 0 until maxAttempts) {
        try {
            Log.d("ServerLoginCheck", "Attempt #${attempt + 1}: Checking server status at $primaryUrl")

            var responseCode = withContext(Dispatchers.IO) {
                executeCheck(primaryUrl)
            }

            if (responseCode == null || responseCode != 200) {
                Log.d(
                    "ServerLoginCheck",
                    "Primary endpoint returned $responseCode. Trying fallback endpoint ($fallbackUrl)"
                )
                val fallbackCode = withContext(Dispatchers.IO) {
                    executeCheck(fallbackUrl)
                }
                if (fallbackCode == 200) {
                    responseCode = 200
                } else if (fallbackCode != null) {
                    responseCode = fallbackCode
                }
            }

            lastResponseCode = responseCode

            when (responseCode) {
                200 -> {
                    Log.d("ServerLoginCheck", "Server is up (Response Code: $responseCode).")
                    onLoginSuccess()
                    return
                }
                500 -> {
                    retry500Count++
                    Log.w(
                        "ServerLoginCheck",
                        "Server error (500) encountered. Retry count: $retry500Count"
                    )
                    if (retry500Count >= 4) {
                        Log.e(
                            "ServerLoginCheck",
                            "Max retries for 500 errors reached. Triggering login failure."
                        )
                        onLoginFailure()
                        return
                    }
                    val delayDuration = calculateDelay(retry500Count)
                    Log.d(
                        "ServerLoginCheck",
                        "Delaying for $delayDuration ms due to 500 error before the next retry."
                    )
                    delay(delayDuration)
                }
                else -> {
                    Log.w("ServerLoginCheck", "Unexpected or null Response Code: $responseCode")
                }
            }
        } catch (er: Exception) {
            Log.e(
                "ServerLoginCheck",
                "Attempt #${attempt + 1}: Error occurred while checking server status.",
                er
            )
        }

        if (attempt < maxAttempts - 1) {
            val delayDuration = calculateDelay(attempt)
            Log.d("ServerLoginCheck", "Delaying for $delayDuration ms before the next attempt.")
            delay(delayDuration.milliseconds)
        }
    }

    Log.e("ServerLoginCheck", "Max attempts reached. Last Response Code: $lastResponseCode")
    onServerDown()
}
