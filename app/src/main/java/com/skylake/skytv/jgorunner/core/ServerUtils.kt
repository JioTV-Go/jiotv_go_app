package com.skylake.skytv.jgorunner.core

import okhttp3.OkHttpClient
import java.security.SecureRandom
import java.security.cert.X509Certificate
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager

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
    onServerDown: (reason: String?) -> Unit,
    baseDelay: Long = 100L,
    maxDelay: Long = 1500L,
    maxAttempts: Int = 10,
    isHTTPS: Boolean = false
) {
    val state = ServerHealthRepository.checkServerHealth(
        port = port,
        baseDelay = baseDelay,
        maxDelay = maxDelay,
        maxAttempts = maxAttempts,
        isHTTPS = isHTTPS
    )
    when (state) {
        is ServerHealthState.RunningAndAuthenticated -> onLoginSuccess()
        is ServerHealthState.RunningLoginRequired -> onLoginFailure()
        is ServerHealthState.Down -> onServerDown(state.reason)
        else -> onServerDown(null)
    }
}

suspend fun checkServerStatus(
    port: Int,
    onLoginSuccess: () -> Unit,
    onLoginFailure: () -> Unit,
    onServerDown: () -> Unit,
    baseDelay: Long = 100L,
    maxDelay: Long = 1500L,
    maxAttempts: Int = 10,
    isHTTPS: Boolean = false
) {
    checkServerStatus(
        port = port,
        onLoginSuccess = onLoginSuccess,
        onLoginFailure = onLoginFailure,
        onServerDown = { _ -> onServerDown() },
        baseDelay = baseDelay,
        maxDelay = maxDelay,
        maxAttempts = maxAttempts,
        isHTTPS = isHTTPS
    )
}
