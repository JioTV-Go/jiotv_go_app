package com.skylake.skytv.jgorunner.core

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.security.SecureRandom
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager
import java.security.cert.X509Certificate
import javax.net.ssl.HostnameVerifier
import kotlin.math.min
import kotlin.math.pow
import kotlin.time.Duration.Companion.milliseconds

suspend fun checkServerStatus(
    port: Int = 5350,
    onLoginSuccess: () -> Unit,
    onLoginFailure: () -> Unit,
    onServerDown: () -> Unit,
    baseDelay: Long = 150L,
    maxDelay: Long = 2000L,
    maxAttempts: Int = 12,
    isHTTPS: Boolean = false
) {
    val basefinURL = "${if (isHTTPS) "https" else "http"}://localhost:$port/live/mpd/143"
    val url = URL(basefinURL)
    var lastResponseCode: Int? = null
    var retry500Count = 0

    fun calculateDelay(attempt: Int): Long {
        val delay = baseDelay * (1.5.pow(attempt.toDouble())).toLong()
        return min(delay, maxDelay)
    }

    for (attempt in 0 until maxAttempts) {
        try {
            Log.d("ServerLoginCheck", "Attempt #${attempt + 1}: Checking server status at $url")
            val connection = (withContext(Dispatchers.IO) {
                url.openConnection()
            } as HttpURLConnection).apply {

                if (this is HttpsURLConnection) {
                    val trustAllCerts = arrayOf<TrustManager>(object : X509TrustManager {
                        override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) {}
                        override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) {}
                        override fun getAcceptedIssuers(): Array<X509Certificate> = arrayOf()
                    })

                    val sslContext = SSLContext.getInstance("TLS")
                    sslContext.init(null, trustAllCerts, SecureRandom())
                    this.sslSocketFactory = sslContext.socketFactory
                    this.hostnameVerifier = HostnameVerifier { _, _ -> true }
                }


                requestMethod = "HEAD"
                connectTimeout = 5000 // 5 seconds timeout
                readTimeout = 5000 // 5 seconds timeout
            }

            lastResponseCode = connection.responseCode
            connection.disconnect()

            when (lastResponseCode) {
                HttpURLConnection.HTTP_OK -> {
                    Log.d("ServerLoginCheck", "Server is up (Response Code: $lastResponseCode).")
                    onLoginSuccess()
                    return
                }
                HttpURLConnection.HTTP_INTERNAL_ERROR -> {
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
                    Log.w("ServerLoginCheck", "Unexpected Response Code: $lastResponseCode")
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