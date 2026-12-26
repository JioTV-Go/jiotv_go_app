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
            .hostnameVerifier { hostname, _ -> hostname == "127.0.0.1" || hostname == "localhost" }
            .followRedirects(false)
            .followSslRedirects(false)
            .connectTimeout(1500, TimeUnit.MILLISECONDS)
            .readTimeout(1500, TimeUnit.MILLISECONDS)
            .callTimeout(3000, TimeUnit.MILLISECONDS)
            .retryOnConnectionFailure(false)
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
        is ServerHealthState.Idle,
        is ServerHealthState.Checking -> onServerDown(null)
    }
}
