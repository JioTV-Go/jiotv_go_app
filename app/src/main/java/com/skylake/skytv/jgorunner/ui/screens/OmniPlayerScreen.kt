package com.skylake.skytv.jgorunner.ui.screens

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.annotation.RequiresApi
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.compose.animation.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput as canvasPointerInput
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeMute
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.net.toUri
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.skylake.skytv.jgorunner.data.SkySharedPref
import com.skylake.skytv.jgorunner.data.OmniFavoritesStore
import com.skylake.skytv.jgorunner.ui.tvhome.OmniChannel
import com.skylake.skytv.jgorunner.ui.components.OmniFilterDialog
import com.skylake.skytv.jgorunner.utils.LogCollector
import com.skylake.skytv.jgorunner.utils.DeviceUtils
import com.skylake.skytv.jgorunner.utils.SafeDns
import com.skylake.skytv.jgorunner.utils.OmniMediaDrmCallback
import com.skylake.skytv.jgorunner.utils.rememberOmniLogoPainter
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.dash.DashMediaSource
import androidx.media3.exoplayer.drm.DefaultDrmSessionManager
import androidx.media3.exoplayer.drm.ExoMediaDrm
import androidx.media3.exoplayer.drm.FrameworkMediaDrm
import androidx.media3.exoplayer.drm.MediaDrmCallback
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.trackselection.AdaptiveTrackSelection
import androidx.media3.exoplayer.upstream.DefaultBandwidthMeter
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.skylake.skytv.jgorunner.utils.normalizePlaybackUrl
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import okhttp3.Call
import okhttp3.ConnectionPool
import okhttp3.Dispatcher
import okhttp3.Dns
import okhttp3.OkHttpClient
import okhttp3.Request
import androidx.media3.exoplayer.analytics.AnalyticsListener
import androidx.media3.exoplayer.source.LoadEventInfo
import androidx.media3.exoplayer.source.MediaLoadData
import java.io.IOException
import java.net.InetAddress
import java.util.Calendar
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds

private const val OMNI_TAG = "OmniPlayerScreen"
private const val OMNI_DEBUG_LOGS = false
private const val OMNI_PERF_TAG = "OmniPerf"

private object OmniPerf {
    @Volatile var zapId: Int = 0
    @Volatile var zapStartMs: Long = 0L

    fun startZap(index: Int, name: String?, reason: String) {
        if (!OMNI_DEBUG_LOGS) return
        zapId++
        zapStartMs = SystemClock.elapsedRealtime()
        Log.d(OMNI_PERF_TAG, "==================================================")
        Log.d(OMNI_PERF_TAG, "[Zap#$zapId][+0ms] START ($reason) -> idx=$index name='$name'")
    }

    fun d(msg: String) {
        if (!OMNI_DEBUG_LOGS) return
        val elapsed = if (zapStartMs == 0L) 0L else SystemClock.elapsedRealtime() - zapStartMs
        Log.d(OMNI_PERF_TAG, "[Zap#$zapId][+${elapsed}ms] $msg")
    }
}

private const val CONTROLS_IDLE_TIMEOUT_MS = 5000L


private const val PLAYER_CALL_TAG = "omni_player_stream"
private val IPV4_REGEX = Regex("""^\d{1,3}(\.\d{1,3}){3}$""")

private enum class OmniStreamType { DASH_WIDEVINE, HLS_PLAIN }

private class TaggedCallFactory(
    private val client: OkHttpClient
) : Call.Factory {
    override fun newCall(request: Request): Call {
        val tagged = request.newBuilder()
            .tag(String::class.java, PLAYER_CALL_TAG)
            .build()
        return client.newCall(tagged)
    }

    fun cancelActiveStreamCalls() {
        var cancelled = 0
        for (call in client.dispatcher.queuedCalls()) {
            if (call.request().tag(String::class.java) == PLAYER_CALL_TAG) {
                call.cancel()
                cancelled++
            }
        }
        for (call in client.dispatcher.runningCalls()) {
            if (call.request().tag(String::class.java) == PLAYER_CALL_TAG) {
                call.cancel()
                cancelled++
            }
        }
        if (cancelled > 0) OmniPerf.d("HTTP cancelActiveStreamCalls -> cancelled=$cancelled")
    }
}

@OptIn(UnstableApi::class)
private class DynamicMediaDrmCallback : MediaDrmCallback {
    @Volatile
    var delegate: MediaDrmCallback? = null

    override fun executeProvisionRequest(
        uuid: UUID,
        request: ExoMediaDrm.ProvisionRequest
    ): ByteArray {
        val active = delegate ?: throw IllegalStateException("No active DRM callback")
        val t0 = SystemClock.elapsedRealtime()
        OmniPerf.d("DRM provision START -> ${request.defaultUrl}")
        val res = active.executeProvisionRequest(uuid, request)
        OmniPerf.d("DRM provision DONE in ${SystemClock.elapsedRealtime() - t0}ms (${res.size} bytes)")
        return res
    }

    override fun executeKeyRequest(
        uuid: UUID,
        request: ExoMediaDrm.KeyRequest
    ): ByteArray {
        val active = delegate ?: throw IllegalStateException("No active DRM callback")
        val t0 = SystemClock.elapsedRealtime()
        OmniPerf.d("DRM keyRequest START (${request.data.size} bytes)")
        val res = active.executeKeyRequest(uuid, request)
        OmniPerf.d("DRM keyRequest DONE in ${SystemClock.elapsedRealtime() - t0}ms (${res.size} bytes)")
        return res
    }
}

private fun isPrivateOrLoopbackHost(url: String): Boolean {
    return url.contains("127.0.0.1") ||
        url.contains("localhost", ignoreCase = true) ||
        url.contains("192.168.") ||
        url.contains("10.")
}

@SuppressLint("StaticFieldLeak")
private var sharedOkHttpClient: OkHttpClient? = null

fun getSharedOkHttpClient(context: Context): OkHttpClient {
    return sharedOkHttpClient ?: synchronized(Any()) {
        sharedOkHttpClient ?: buildOkHttpClient(context.applicationContext).also { sharedOkHttpClient = it }
    }
}

private fun buildOkHttpClient(context: Context): OkHttpClient {
    val androidId = android.provider.Settings.Secure.getString(
        context.contentResolver,
        android.provider.Settings.Secure.ANDROID_ID
    ) ?: ""

    val dispatcher = Dispatcher().apply {
        maxRequests = 64
        maxRequestsPerHost = 24
    }

    val fastDns = Dns { hostname ->
        if (hostname.equals("localhost", ignoreCase = true) || IPV4_REGEX.matches(hostname)) {
            listOf(InetAddress.getByName(hostname))
        } else {
            SafeDns.lookup(hostname)
        }
    }

    val builder = OkHttpClient.Builder()
        .dispatcher(dispatcher)
        .connectionPool(ConnectionPool(16, 2, TimeUnit.MINUTES))
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .dns(fastDns)
        .followRedirects(false)
        .followSslRedirects(false)

    try {
        val trustAllCerts = arrayOf<javax.net.ssl.TrustManager>(
            @SuppressLint("CustomX509TrustManager")
            object : javax.net.ssl.X509TrustManager {
                @SuppressLint("TrustAllX509TrustManager")
                override fun checkClientTrusted(chain: Array<out java.security.cert.X509Certificate>?, authType: String?) {}
                @SuppressLint("TrustAllX509TrustManager")
                override fun checkServerTrusted(chain: Array<out java.security.cert.X509Certificate>?, authType: String?) {}
                override fun getAcceptedIssuers(): Array<java.security.cert.X509Certificate> = arrayOf()
            }
        )
        val sslContext = javax.net.ssl.SSLContext.getInstance("TLS").apply {
            init(null, trustAllCerts, java.security.SecureRandom())
        }
        builder.sslSocketFactory(sslContext.socketFactory, trustAllCerts[0] as javax.net.ssl.X509TrustManager)
        builder.hostnameVerifier { _, _ -> true }
    } catch (e: Exception) {
        Log.e(OMNI_TAG, "Failed to configure trust-all SSL", e)
    }

    val jioUA = "JioTV/7.0.8 (Linux; Android 13; Pixel 7 Pro Build/TQ1A.221205.011; wv) AppleWebKit/537.36 (KHTML, like Gecko) Version/4.0 Chrome/110.0.5481.64 Mobile Safari/537.36"

    builder.addInterceptor { chain ->
        var request = chain.request()
        val url = request.url.toString()

        if (url.contains("jio.com", true) || url.contains("jio.dev", true) ||
            url.contains("webplay.fun", true) || url.contains("jiotv.jio.com", true)
        ) {
            val reqBuilder = request.newBuilder()
            if (request.header("User-Agent").isNullOrBlank()) reqBuilder.header("User-Agent", jioUA)
            if (request.header("os").isNullOrBlank()) reqBuilder.header("os", "android")
            if (request.header("devicetype").isNullOrBlank()) reqBuilder.header("devicetype", "phone")
            if (request.header("uniqueId").isNullOrBlank()) reqBuilder.header("uniqueId", androidId)
            if (request.header("deviceId").isNullOrBlank()) reqBuilder.header("deviceId", androidId)
            if (request.header("appname").isNullOrBlank()) reqBuilder.header("appname", "com.jio.jiotv")
            if (request.header("versionCode").isNullOrBlank()) reqBuilder.header("versionCode", "323")
            if (request.header("X-Jio-Network-Type").isNullOrBlank()) reqBuilder.header("X-Jio-Network-Type", "WIFI")
            if (request.header("X-Requested-With").isNullOrBlank()) reqBuilder.header("X-Requested-With", "com.jio.jiotv")
            if (request.header("Referer").isNullOrBlank()) reqBuilder.header("Referer", "https://jiotv.jio.com/")
            request = reqBuilder.build()
        }

        val reqStartMs = SystemClock.elapsedRealtime()
        val initialUrl = request.url.toString()

        var response = chain.proceed(request)
        if (!response.isRedirect) {
            OmniPerf.d("HTTP ${response.code} (${SystemClock.elapsedRealtime() - reqStartMs}ms) -> $initialUrl")
            return@addInterceptor response
        }

        val referer = request.header("Referer")
        val origin = request.header("Origin")
        val userAgent = request.header("User-Agent")
        val cookie = request.header("Cookie")
        val xRequestedWith = request.header("X-Requested-With")

        var tryCount = 0
        while (response.isRedirect && tryCount < 8) {
            var newUrl = response.header("Location") ?: break
            if (!newUrl.startsWith("http://", true) && !newUrl.startsWith("https://", true)) {
                request.url.resolve(newUrl)?.let { newUrl = it.toString() }
            }
            response.close()

            val nextReq = request.newBuilder().url(newUrl)
            if (!referer.isNullOrBlank()) nextReq.header("Referer", referer)
            if (!origin.isNullOrBlank()) nextReq.header("Origin", origin)
            if (!userAgent.isNullOrBlank()) nextReq.header("User-Agent", userAgent)
            if (!cookie.isNullOrBlank()) nextReq.header("Cookie", cookie)
            if (!xRequestedWith.isNullOrBlank()) nextReq.header("X-Requested-With", xRequestedWith)
            request = nextReq.build()
            response = chain.proceed(request)
            tryCount++
        }
        OmniPerf.d("HTTP ${response.code} after $tryCount redirects (${SystemClock.elapsedRealtime() - reqStartMs}ms) -> ${request.url}")
        response
    }
    return builder.build()
}


@RequiresApi(Build.VERSION_CODES.O)
@OptIn(UnstableApi::class)
@Composable
fun OmniPlayerScreen(
    preferenceManager: SkySharedPref,
    channelList: List<OmniChannel>,
    initialIndex: Int,
    serverUrl: String? = null,
    intentTrigger: Int = 0
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    DisposableEffect(Unit) {
        val window = (context as? Activity)?.window
        window?.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        onDispose {
            window?.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    val okHttpClient = remember { getSharedOkHttpClient(context) }
    val streamCallFactory = remember(okHttpClient) { TaggedCallFactory(okHttpClient) }

    val activeList = channelList
    var currentIndex by remember(initialIndex, intentTrigger) { mutableIntStateOf(initialIndex) }
    var activeChannel by remember(currentIndex, activeList) {
        mutableStateOf(activeList.getOrNull(currentIndex))
    }

    var hasLoadedInitialChannel by remember { mutableStateOf(false) }

    var qualityMaxHeight by remember { mutableIntStateOf(preferenceManager.myPrefs.omniQualityMaxHeight) }

    val rootFocusRequester = remember { FocusRequester() }
    val overlayFocusRequester = remember { FocusRequester() }
    val seekBarFocusRequester = remember { FocusRequester() }
    val sidePanelFocusRequester = remember { FocusRequester() }
    val settingsPanelFocusRequester = remember { FocusRequester() }

    var showChannelPanel by remember { mutableStateOf(false) }
    var showSettingsPanel by remember { mutableStateOf(false) }

    var selectedSubtitleLabel by remember(currentIndex) { mutableStateOf("Off") }
    var selectedAudioLabel by remember(currentIndex) { mutableStateOf<String?>(null) }
    var currentPlaybackSpeed by remember(currentIndex) { mutableFloatStateOf(1.0f) }

    var seekIndicatorForward by remember { mutableStateOf(true) }
    var seekIndicatorSeconds by remember { mutableIntStateOf(0) }
    var showSeekIndicator by remember { mutableStateOf(false) }
    var seekIndicatorJob by remember { mutableStateOf<Job?>(null) }

    var panelSelectedIndex by remember { mutableIntStateOf(currentIndex) }

    var showController by remember { mutableStateOf(false) }
    var showHud by remember { mutableStateOf(false) }

    var controllerActivityTick by remember { mutableLongStateOf(0L) }
    var hudActivityTick by remember { mutableLongStateOf(0L) }
    var playerError by remember { mutableStateOf<String?>(null) }

    var isBuffering by remember { mutableStateOf(true) }

    var numericBuffer by remember { mutableStateOf("") }
    var showNumericOverlay by remember { mutableStateOf(false) }
    var numericJob by remember { mutableStateOf<Job?>(null) }

    var useDrm by remember(currentIndex) {
        val ch = activeList.getOrNull(currentIndex)
        val hasLicense = !ch?.licenseUrl.isNullOrBlank()
        val isLocalMpd = ch?.mpdUrl?.contains("/live/mpd/") == true || ch?.url?.contains("/live/mpd/") == true
        val needsDrm = hasLicense || isLocalMpd
        mutableStateOf(needsDrm)
    }
    var playbackTrigger by remember(currentIndex) { mutableIntStateOf(0) }
    var drmRetryCount by remember(currentIndex) { mutableIntStateOf(0) }
    var catchupRetryCount by remember(currentIndex) { mutableIntStateOf(0) }

    var isInPipMode by remember { mutableStateOf(com.skylake.skytv.jgorunner.services.player.PlayerCommandBus.isInPipMode) }
    DisposableEffect(Unit) {
        com.skylake.skytv.jgorunner.services.player.PlayerCommandBus.setOnPipModeChanged { pip ->
            isInPipMode = pip
        }
        onDispose {
            com.skylake.skytv.jgorunner.services.player.PlayerCommandBus.setOnPipModeChanged(null)
        }
    }

    val isTv = remember { DeviceUtils.isTvDevice(context) }

    val isMovieOrVod = remember(activeChannel) {
        val ch = activeChannel ?: return@remember false
        ch.name?.contains("[Catchup]", ignoreCase = true) == true || ch.url?.contains("/catchup/") == true
    }

    fun openController() {
        showHud = false
        showController = true
        controllerActivityTick++
    }

    fun markControllerActivity() {
        if (showController) controllerActivityTick++
    }

    fun flashHud() {
        if (!isTv || showController) return
        showHud = true
        hudActivityTick++
    }

    LaunchedEffect(showController, controllerActivityTick) {
        if (showController) {
            delay(CONTROLS_IDLE_TIMEOUT_MS)
            showController = false
        }
    }

    LaunchedEffect(showHud, hudActivityTick) {
        if (showHud) {
            delay(CONTROLS_IDLE_TIMEOUT_MS)
            showHud = false
        }
    }

    LaunchedEffect(showController, showChannelPanel, showSettingsPanel) {
        if (isTv && !showController && !showChannelPanel && !showSettingsPanel) {
            delay(80)
            runCatching { rootFocusRequester.requestFocus() }
        }
    }

    LaunchedEffect(Unit) {
        if (isTv) flashHud() else openController()
    }

    val validResizeModes = remember {
        setOf(
            AspectRatioFrameLayout.RESIZE_MODE_FIT,
            AspectRatioFrameLayout.RESIZE_MODE_FILL,
            AspectRatioFrameLayout.RESIZE_MODE_ZOOM,
            AspectRatioFrameLayout.RESIZE_MODE_FIXED_WIDTH,
            AspectRatioFrameLayout.RESIZE_MODE_FIXED_HEIGHT
        )
    }

    var currentResizeMode by remember {
        val saved = preferenceManager.myPrefs.omniAspectRatioMode
        mutableIntStateOf(
            if (saved in validResizeModes) saved else AspectRatioFrameLayout.RESIZE_MODE_FIT
        )
    }

    val bandwidthMeter = remember {
        DefaultBandwidthMeter.Builder(context)
            .setInitialBitrateEstimate(500_000L)
            .build()
    }

    var isFastStartCapped by remember { mutableStateOf(false) }

    val trackSelector = remember {
        val adaptiveFactory = AdaptiveTrackSelection.Factory(
            2_000,
            5_000,
            5_000,
            0.85f
        )
        DefaultTrackSelector(context, adaptiveFactory).apply {
            val maxH = if (qualityMaxHeight <= 0) Int.MAX_VALUE else qualityMaxHeight
            setParameters(
                buildUponParameters()
                    .setMaxVideoSize(Int.MAX_VALUE, maxH)
                    .setForceHighestSupportedBitrate(false)
                    .setAllowVideoNonSeamlessAdaptiveness(true)
                    .setAllowVideoMixedMimeTypeAdaptiveness(true)
                    .setAllowVideoMixedDecoderSupportAdaptiveness(true)
            )
        }
    }

    fun restoreFullQuality() {
        val resolvedHeight = if (qualityMaxHeight <= 0) Int.MAX_VALUE else qualityMaxHeight
        trackSelector.setParameters(
            trackSelector.buildUponParameters()
                .setMaxVideoSize(Int.MAX_VALUE, resolvedHeight)
                .setMaxVideoBitrate(Int.MAX_VALUE)
                .setForceHighestSupportedBitrate(false)
        )
        isFastStartCapped = false
    }

    val exoPlayer = remember {
        val renderersFactory = DefaultRenderersFactory(context)
            .setEnableDecoderFallback(true)
            .forceEnableMediaCodecAsynchronousQueueing()

        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                5_000,
                15_000,
                800,
                2_000
            )
            .setBackBuffer(0, false)
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()

        ExoPlayer.Builder(context, renderersFactory)
            .setTrackSelector(trackSelector)
            .setLoadControl(loadControl)
            .setBandwidthMeter(bandwidthMeter)
            .setSeekParameters(androidx.media3.exoplayer.SeekParameters.CLOSEST_SYNC)
            .build()
            .apply {
                playWhenReady = true
                addListener(object : Player.Listener {
                    override fun onPlayerError(error: PlaybackException) {
                        isBuffering = false
                        Log.e(OMNI_TAG, "ExoPlayer error: ${error.errorCodeName} - ${error.message}")
                        LogCollector.logError(
                            "OmniPlayer: Playback error (${error.errorCodeName}) for ${activeChannel?.name}",
                            error
                        )

                        val catchupWebUrl = activeChannel?.headers?.get("catchup_web_url")
                        val isCatchupStream = activeChannel?.name?.contains("[Catchup]", ignoreCase = true) == true &&
                            !catchupWebUrl.isNullOrBlank()

                        if (isCatchupStream) {
                            catchupRetryCount++
                            if (catchupRetryCount >= 2) {
                                try {
                                    val intent = Intent(
                                        context,
                                        com.skylake.skytv.jgorunner.activities.WebPlayerActivity::class.java
                                    ).apply {
                                        putExtra("startup_url", catchupWebUrl)
                                        putExtra("target_channel_id", activeChannel?.id ?: "")
                                    }
                                    context.startActivity(intent)
                                    (context as? Activity)?.finish()
                                } catch (e: Exception) {
                                    LogCollector.logError("OmniPlayer: WebPlayer fallback failed", e)
                                }
                                return
                            }
                            prepare()
                            return
                        }

                        if (useDrm) {
                            drmRetryCount++
                            if (drmRetryCount >= 2) {
                                LogCollector.log("OmniPlayer: DRM failed twice for ${activeChannel?.name}, switching to HLS")
                                useDrm = false
                            } else {
                                prepare()
                            }
                        } else {
                            playerError = error.message ?: "Playback Error"
                        }
                    }

                    override fun onPlaybackStateChanged(state: Int) {
                        isBuffering = (state == Player.STATE_BUFFERING)
                        if (state == Player.STATE_READY) {
                            playerError = null
                            if (isFastStartCapped) {
                                restoreFullQuality()
                                OmniPerf.d("Fast-start cap lifted -> ramping to full HD")
                            }
                            LogCollector.log("OmniPlayer: Playback STATE_READY for channel: ${activeChannel?.name}")
                        }
                    }
                })

                if (OMNI_DEBUG_LOGS) {
                    addAnalyticsListener(object : AnalyticsListener {
                        override fun onPlaybackStateChanged(eventTime: AnalyticsListener.EventTime, state: Int) {
                            val stateName = when (state) {
                                Player.STATE_IDLE -> "IDLE"
                                Player.STATE_BUFFERING -> "BUFFERING"
                                Player.STATE_READY -> "READY"
                                Player.STATE_ENDED -> "ENDED"
                                else -> "UNKNOWN($state)"
                            }
                            OmniPerf.d("EXO state -> $stateName (playWhenReady=$playWhenReady)")
                        }

                        override fun onRenderedFirstFrame(
                            eventTime: AnalyticsListener.EventTime,
                            output: Any,
                            renderTimeMs: Long
                        ) {
                            OmniPerf.d("EXO *** FIRST FRAME RENDERED (TTFF) ***")
                        }

                        override fun onVideoDecoderInitialized(
                            eventTime: AnalyticsListener.EventTime,
                            decoderName: String,
                            initializedTimestampMs: Long,
                            initializationDurationMs: Long
                        ) {
                            OmniPerf.d("EXO videoDecoder='$decoderName' init=${initializationDurationMs}ms")
                        }

                        override fun onAudioDecoderInitialized(
                            eventTime: AnalyticsListener.EventTime,
                            decoderName: String,
                            initializedTimestampMs: Long,
                            initializationDurationMs: Long
                        ) {
                            OmniPerf.d("EXO audioDecoder='$decoderName' init=${initializationDurationMs}ms")
                        }

                        override fun onDrmSessionAcquired(eventTime: AnalyticsListener.EventTime, state: Int) {
                            OmniPerf.d("EXO DRM session acquired (state=$state)")
                        }

                        override fun onDrmKeysLoaded(eventTime: AnalyticsListener.EventTime) {
                            OmniPerf.d("EXO DRM keys loaded")
                        }

                        override fun onDrmSessionManagerError(eventTime: AnalyticsListener.EventTime, error: Exception) {
                            OmniPerf.d("EXO DRM error: ${error.message}")
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onLoadStarted(
                            eventTime: AnalyticsListener.EventTime,
                            loadEventInfo: LoadEventInfo,
                            mediaLoadData: MediaLoadData
                        ) {
                            OmniPerf.d("EXO loadStart type=${dataTypeName(mediaLoadData.dataType)} uri=${loadEventInfo.uri}")
                        }

                        override fun onLoadCompleted(
                            eventTime: AnalyticsListener.EventTime,
                            loadEventInfo: LoadEventInfo,
                            mediaLoadData: MediaLoadData
                        ) {
                            OmniPerf.d(
                                "EXO loadDone type=${dataTypeName(mediaLoadData.dataType)} " +
                                "dur=${loadEventInfo.loadDurationMs}ms bytes=${loadEventInfo.bytesLoaded}"
                            )
                        }

                        override fun onLoadError(
                            eventTime: AnalyticsListener.EventTime,
                            loadEventInfo: LoadEventInfo,
                            mediaLoadData: MediaLoadData,
                            error: IOException,
                            wasCanceled: Boolean
                        ) {
                            OmniPerf.d(
                                "EXO loadError type=${dataTypeName(mediaLoadData.dataType)} " +
                                "canceled=$wasCanceled err=${error.message}"
                            )
                        }

                        private fun dataTypeName(type: Int): String = when (type) {
                            C.DATA_TYPE_MANIFEST -> "MANIFEST"
                            C.DATA_TYPE_MEDIA -> "MEDIA"
                            C.DATA_TYPE_MEDIA_INITIALIZATION -> "INIT_SEG"
                            C.DATA_TYPE_DRM -> "DRM"
                            else -> "TYPE_$type"
                        }
                    })
                }

                val prefAudioLang = preferenceManager.myPrefs.omniPreferredAudioLanguage
                if (!prefAudioLang.isNullOrBlank() && !prefAudioLang.equals("Auto", ignoreCase = true)) {
                    val langCode = when (prefAudioLang.lowercase()) {
                        "english" -> "eng"
                        "hindi" -> "hin"
                        "tamil" -> "tam"
                        "telugu" -> "tel"
                        "bengali" -> "ben"
                        "malayalam" -> "mal"
                        "kannada" -> "kan"
                        "marathi" -> "mar"
                        "gujarati" -> "guj"
                        "punjabi" -> "pan"
                        "bhojpuri" -> "bho"
                        "urdu" -> "urd"
                        "odia" -> "ori"
                        "assamese" -> "asm"
                        else -> prefAudioLang
                    }
                    trackSelectionParameters = trackSelectionParameters.buildUpon()
                        .setPreferredAudioLanguage(langCode)
                        .build()
                }
            }
    }

    DisposableEffect(Unit) {
        onDispose {
            streamCallFactory.cancelActiveStreamCalls()
            exoPlayer.release()
        }
    }

    var isPlayerKilled by remember { mutableStateOf(false) }

    DisposableEffect(context, exoPlayer) {
        val act = context as? Activity
        val lifecycleOwner = context as? LifecycleOwner

        fun killPlayer() {
            if (isPlayerKilled) return
            isPlayerKilled = true
            LogCollector.log("OmniPlayerScreen: Background audio OFF -> killing player")
            streamCallFactory.cancelActiveStreamCalls()
            runCatching {
                exoPlayer.playWhenReady = false
                exoPlayer.stop()
                exoPlayer.clearMediaItems()
            }
            if (act != null && !act.isFinishing && !act.isDestroyed) {
                act.finish()
            } else {
                runCatching { exoPlayer.release() }
            }
        }

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    val savedMode = preferenceManager.myPrefs.omniAspectRatioMode
                    val resolvedMode = if (savedMode in validResizeModes) {
                        savedMode
                    } else {
                        AspectRatioFrameLayout.RESIZE_MODE_FIT
                    }
                    if (currentResizeMode != resolvedMode) {
                        currentResizeMode = resolvedMode
                    }
                }
                Lifecycle.Event.ON_PAUSE -> {
                    if (!preferenceManager.myPrefs.omniBackgroundAudioPlay &&
                        act?.isChangingConfigurations != true
                    ) {
                        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
                        val isScreenOff = pm != null && !pm.isInteractive
                        if (isScreenOff) {
                            killPlayer()
                        }
                    }
                }
                Lifecycle.Event.ON_STOP -> {
                    // Active PiP stays in ON_PAUSE and never triggers ON_STOP.
                    // ON_STOP triggers on Home (no PiP), app switch, screen off, or closing PiP.
                    if (!preferenceManager.myPrefs.omniBackgroundAudioPlay &&
                        act?.isChangingConfigurations != true
                    ) {
                        killPlayer()
                    }
                }
                else -> Unit
            }
        }

        lifecycleOwner?.lifecycle?.addObserver(observer)
        onDispose {
            lifecycleOwner?.lifecycle?.removeObserver(observer)
        }
    }

    LaunchedEffect(isBuffering, activeChannel) {
        if (isBuffering && playerError == null) {
            delay(18_000L)
            if (isBuffering && exoPlayer.playbackState == Player.STATE_BUFFERING) {
                LogCollector.log("OmniPlayer: Stall >18s on '${activeChannel?.name}', nudging live edge")
                runCatching {
                    if (isMovieOrVod) exoPlayer.seekTo(exoPlayer.currentPosition)
                    else exoPlayer.seekToDefaultPosition()
                    if (exoPlayer.playbackState == Player.STATE_IDLE) exoPlayer.prepare()
                    exoPlayer.playWhenReady = true
                }
            }
        }
    }

    LaunchedEffect(currentIndex, useDrm, playbackTrigger) {
        val ch = activeList.getOrNull(currentIndex) ?: return@LaunchedEffect
        OmniPerf.startZap(
            index = currentIndex,
            name = ch.name,
            reason = if (!hasLoadedInitialChannel) "INITIAL_PLAY" else "ZAP/RELOAD (useDrm=$useDrm, trig=$playbackTrigger)"
        )

        activeChannel = ch
        playerError = null
        isBuffering = true

        if (isTv) flashHud() else openController()

        if (hasLoadedInitialChannel) {
            OmniPerf.d("Debounce delay 80ms...")
            delay(80L)
        }
        hasLoadedInitialChannel = true

        try {
            val normalizedHeaders = LinkedHashMap<String, String>(4).apply {
                put("Accept", "*/*")
                put("Connection", "keep-alive")
                ch.headers?.forEach { (k, v) ->
                    val key = when {
                        k.equals("cookie", true) -> "Cookie"
                        k.equals("user-agent", true) -> "User-Agent"
                        else -> k
                    }
                    put(key, v)
                }
            }

            val isHttpsMode = preferenceManager.myPrefs.isHTTPS
            var resolvedLicenseUrl = ch.licenseUrl?.let {
                com.skylake.skytv.jgorunner.utils.ensureCorrectScheme(it, isHttpsMode)
            }
            val rawCandidate = if (useDrm && !ch.mpdUrl.isNullOrBlank()) {
                ch.mpdUrl!!
            } else {
                ch.m3u8Url ?: ch.url ?: ""
            }
            val rawPlaybackUrl = com.skylake.skytv.jgorunner.utils.ensureCorrectScheme(rawCandidate, isHttpsMode)

            scope.launch(kotlinx.coroutines.Dispatchers.IO) {
                preferenceManager.myPrefs.currChannelName = ch.name
                preferenceManager.myPrefs.currChannelUrl = rawPlaybackUrl
                preferenceManager.savePreferences()
            }

            var playbackUrl = normalizePlaybackUrl(
                context = context,
                inputUrl = rawPlaybackUrl,
                keepPlayEndpoint = false,
                applyQuality = true
            )

            if (useDrm && resolvedLicenseUrl.isNullOrBlank() && isPrivateOrLoopbackHost(playbackUrl)) {
                if (playbackUrl.contains("/live/mpd/")) {
                    val channelId = playbackUrl.substringAfterLast("/").substringBefore("?").substringBefore(".")
                    val base = playbackUrl.substringBefore("/live/mpd/")
                    resolvedLicenseUrl = "$base/live/key/$channelId"
                }
            }

            val streamType = if (
                useDrm && (!resolvedLicenseUrl.isNullOrBlank() ||
                    playbackUrl.contains("/live/mpd/") ||
                    playbackUrl.contains(".mpd", ignoreCase = true))
            ) {
                OmniStreamType.DASH_WIDEVINE
            } else {
                OmniStreamType.HLS_PLAIN
            }

            if (streamType == OmniStreamType.HLS_PLAIN && playbackUrl.contains("/live/mpd/")) {
                val base = playbackUrl.substringBefore("/live/mpd/")
                val tail = playbackUrl.substringAfter("/live/mpd/")
                val id = tail.substringBefore("?").substringBefore(".")
                val query = tail.substringAfter("?", "")
                playbackUrl = if (query.isNotEmpty()) "$base/live/$id.m3u8?$query" else "$base/live/$id.m3u8"
            }

            OmniPerf.d("Resolved type=$streamType url=$playbackUrl license=$resolvedLicenseUrl")

            val prefManager = com.skylake.skytv.jgorunner.data.SkySharedPref.getInstance(context)
            val localBaseURL = run {
                val scheme = if (prefManager.myPrefs.isHTTPS) "https" else "http"
                "$scheme://127.0.0.1:${prefManager.myPrefs.jtvGoServerPort}"
            }
            val logoUrls = com.skylake.skytv.jgorunner.utils.OmniLogoUtils.getOmniLogoUrls(
                rawLogo = ch.logo,
                localBaseUrl = localBaseURL,
                useOfficialLogos = prefManager.myPrefs.omniUseOfficialLogos
            )
            val resolvedLogoUrl = logoUrls?.first ?: logoUrls?.second ?: ch.logo

            val mediaMetadata = androidx.media3.common.MediaMetadata.Builder()
                .setTitle(ch.name ?: "Unknown Channel")
                .setSubtitle(
                    if (isMovieOrVod) "Catchup"
                    else ch.group?.takeIf { it.isNotBlank() } ?: "Live TV"
                )
                .apply {
                    resolvedLogoUrl?.takeIf { it.isNotBlank() }?.let { setArtworkUri(it.toUri()) }
                }
                .build()

            val mediaItemBuilder = MediaItem.Builder()
                .setUri(playbackUrl.toUri())
                .setMediaId(ch.id ?: playbackUrl)
                .setMediaMetadata(mediaMetadata)
                .setMimeType(
                    if (streamType == OmniStreamType.DASH_WIDEVINE) MimeTypes.APPLICATION_MPD
                    else MimeTypes.APPLICATION_M3U8
                )

            if (!isMovieOrVod) {
                mediaItemBuilder.setLiveConfiguration(
                    MediaItem.LiveConfiguration.Builder()
                        .setMinPlaybackSpeed(0.97f)
                        .setMaxPlaybackSpeed(1.03f)
                        .build()
                )
            }

            val mediaItem = mediaItemBuilder.build()

            val httpFactory = OkHttpDataSource.Factory(streamCallFactory)
                .setDefaultRequestProperties(normalizedHeaders)

            val fastErrorPolicy = DefaultLoadErrorHandlingPolicy(2)

            val mediaSource = when (streamType) {
                OmniStreamType.DASH_WIDEVINE -> {
                    val dashFactory = DashMediaSource.Factory(httpFactory)
                        .setLoadErrorHandlingPolicy(fastErrorPolicy)

                    if (!resolvedLicenseUrl.isNullOrBlank()) {
                        val drmCallback = DynamicMediaDrmCallback().apply {
                            delegate = OmniMediaDrmCallback(
                                resolvedLicenseUrl!!,
                                normalizedHeaders,
                                okHttpClient
                            )
                        }
                        val channelDrmManager = DefaultDrmSessionManager.Builder()
                            .setUuidAndExoMediaDrmProvider(C.WIDEVINE_UUID) { uuid ->
                                FrameworkMediaDrm.newInstance(uuid).apply {
                                    try {
                                        setPropertyString("securityLevel", "L3")
                                    } catch (_: Exception) {}
                                }
                            }
                            .setMultiSession(false)
                            .build(drmCallback)

                        dashFactory.setDrmSessionManagerProvider { channelDrmManager }
                    }

                    dashFactory.createMediaSource(mediaItem)
                }

                OmniStreamType.HLS_PLAIN -> {
                    HlsMediaSource.Factory(httpFactory)
                        .setAllowChunklessPreparation(true)
                        .setLoadErrorHandlingPolicy(fastErrorPolicy)
                        .createMediaSource(mediaItem)
                }
            }

            if (!isMovieOrVod && streamType == OmniStreamType.HLS_PLAIN) {
                val capHeight = if (qualityMaxHeight in 1..480) qualityMaxHeight else 480
                trackSelector.setParameters(
                    trackSelector.buildUponParameters()
                        .setMaxVideoSize(Int.MAX_VALUE, capHeight)
                        .setMaxVideoBitrate(800_000)
                        .setForceHighestSupportedBitrate(false)
                )
                isFastStartCapped = true
                OmniPerf.d("Fast-start cap applied (HLS, <=800Kbps / ${capHeight}p)")
            } else {
                restoreFullQuality()
            }

            streamCallFactory.cancelActiveStreamCalls()
            OmniPerf.d("Calling exoPlayer.setMediaSource() (currentState=${exoPlayer.playbackState})")
            exoPlayer.setMediaSource(mediaSource, true)
            if (exoPlayer.playbackState == Player.STATE_IDLE) {
                OmniPerf.d("Calling exoPlayer.prepare()")
                exoPlayer.prepare()
            }
            exoPlayer.playWhenReady = true
            OmniPerf.d("setMediaSource/prepare submitted")
        } catch (e: Exception) {
            OmniPerf.d("EXCEPTION in prepare: ${e.message}")
            isBuffering = false
            Log.e(OMNI_TAG, "Failed to prepare playback", e)
            LogCollector.logError("OmniPlayer: Failed to prepare playback for ${activeChannel?.name}", e)
            playerError = e.message ?: "Prepare Failed"
        }
    }

    LaunchedEffect(currentPlaybackSpeed) {
        try {
            exoPlayer.setPlaybackSpeed(currentPlaybackSpeed)
        } catch (_: Exception) {}
    }

    LaunchedEffect(qualityMaxHeight) {
        val resolvedHeight = if (qualityMaxHeight <= 0) Int.MAX_VALUE else qualityMaxHeight
        trackSelector.setParameters(
            trackSelector.buildUponParameters()
                .setMaxVideoSize(Int.MAX_VALUE, resolvedHeight)
                .setForceHighestSupportedBitrate(false)
        )
    }

    fun getAudioTrackOptions(player: ExoPlayer): List<Pair<String, String>> {
        val options = mutableListOf<Pair<String, String>>()
        try {
            val groups = player.currentTracks.groups
            for (i in 0 until groups.size) {
                val group = groups[i]
                if (group.type == C.TRACK_TYPE_AUDIO) {
                    for (j in 0 until group.length) {
                        val format = group.getTrackFormat(j)
                        val label = format.label ?: format.language ?: "Audio ${options.size + 1}"
                        options.add(label to (format.language ?: ""))
                    }
                }
            }
        } catch (_: Exception) {}
        return options.distinctBy { it.first }
    }

    fun getSubtitleTrackOptions(player: ExoPlayer): List<Pair<String, String>> {
        val options = mutableListOf<Pair<String, String>>()
        try {
            val groups = player.currentTracks.groups
            for (i in 0 until groups.size) {
                val group = groups[i]
                if (group.type == C.TRACK_TYPE_TEXT) {
                    for (j in 0 until group.length) {
                        val format = group.getTrackFormat(j)
                        val label = format.label ?: format.language ?: "Subtitle ${options.size + 1}"
                        options.add(label to (format.language ?: ""))
                    }
                }
            }
        } catch (_: Exception) {}
        return options.distinctBy { it.first }
    }

    val favoriteStore = remember { OmniFavoritesStore(preferenceManager) }
    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager }
    val maxVolume = remember { audioManager.getStreamMaxVolume(android.media.AudioManager.STREAM_MUSIC).toFloat() }
    var swipeVolumeValue by remember { mutableFloatStateOf(0f) }
    var swipeBrightnessValue by remember { mutableFloatStateOf(0.5f) }
    var showVolumeIndicator by remember { mutableStateOf(false) }
    var showBrightnessIndicator by remember { mutableStateOf(false) }
    var dragSideIsLeft by remember { mutableStateOf(false) }
    var gestureIndicatorJob by remember { mutableStateOf<Job?>(null) }
    val enableSwipeGestures = preferenceManager.myPrefs.omniEnableSwipeGestures
    val enableDoubleTapSeek = preferenceManager.myPrefs.omniEnableDoubleTapSeek


    var isActiveDrag by remember { mutableStateOf(false) }
    var lastAppliedVolume by remember { mutableIntStateOf(-1) }

    fun finishGestureDrag() {
        if (isActiveDrag) {
            isActiveDrag = false
            gestureIndicatorJob?.cancel()
            gestureIndicatorJob = scope.launch {
                delay(1500)
                showVolumeIndicator = false
                showBrightnessIndicator = false
            }
        }
    }

    val swipeModifier = if (!enableSwipeGestures) Modifier else Modifier.pointerInput(enableSwipeGestures, isTv) {
        detectVerticalDragGestures(
            onDragStart = { offset ->
                if (!showChannelPanel && !showSettingsPanel) {
                    dragSideIsLeft = offset.x < (size.width / 2f)
                    if (dragSideIsLeft && isTv) {
                        isActiveDrag = false
                    } else {
                        isActiveDrag = true
                        gestureIndicatorJob?.cancel()
                        if (dragSideIsLeft) {
                            val act = context as? Activity
                            val lp = act?.window?.attributes
                            val currentBrightness = if (lp != null && lp.screenBrightness >= 0f) lp.screenBrightness else 0.5f
                            swipeBrightnessValue = currentBrightness
                            showBrightnessIndicator = true
                            showVolumeIndicator = false
                        } else {
                            val currentVol = audioManager.getStreamVolume(android.media.AudioManager.STREAM_MUSIC)
                            lastAppliedVolume = currentVol
                            swipeVolumeValue = if (maxVolume > 0f) currentVol / maxVolume else 0f
                            showVolumeIndicator = true
                            showBrightnessIndicator = false
                        }
                    }
                } else {
                    isActiveDrag = false
                }
            },
            onDragEnd = { finishGestureDrag() },
            onDragCancel = { finishGestureDrag() },
            onVerticalDrag = { change, dragAmount ->
                if (isActiveDrag) {
                    change.consume()
                    gestureIndicatorJob?.cancel()
                    val screenHeightPx = size.height.toFloat().coerceAtLeast(1f)
                    val delta = -dragAmount / screenHeightPx
                    if (dragSideIsLeft) {
                        if (!isTv) {
                            swipeBrightnessValue = (swipeBrightnessValue + delta).coerceIn(0f, 1f)
                            val act = context as? Activity
                            val lp = act?.window?.attributes
                            if (lp != null) {
                                lp.screenBrightness = swipeBrightnessValue
                                act.runOnUiThread {
                                    act.window.attributes = lp
                                }
                            }
                            showBrightnessIndicator = true
                        }
                    } else {
                        swipeVolumeValue = (swipeVolumeValue + delta).coerceIn(0f, 1f)
                        val maxVolInt = maxVolume.toInt()
                        if (maxVolInt > 0) {
                            val targetVol = (swipeVolumeValue * maxVolume).roundToInt().coerceIn(0, maxVolInt)
                            if (targetVol != lastAppliedVolume) {
                                lastAppliedVolume = targetVol
                                audioManager.setStreamVolume(android.media.AudioManager.STREAM_MUSIC, targetVol, 0)
                            }
                        }
                        showVolumeIndicator = true
                    }
                }
            }
        )
    }



    DisposableEffect(activeList, currentIndex, exoPlayer) {
        com.skylake.skytv.jgorunner.services.player.PlayerCommandBus.setHandlers(
            playPause = {
                if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
            },
            next = {
                if (activeList.isNotEmpty()) {
                    currentIndex = (currentIndex + 1) % activeList.size
                }
            },
            prev = {
                if (activeList.isNotEmpty()) {
                    currentIndex = (currentIndex - 1 + activeList.size) % activeList.size
                }
            },
            isPlaying = { exoPlayer.isPlaying }
        )
        onDispose {
            com.skylake.skytv.jgorunner.services.player.PlayerCommandBus.clearHandlers()
        }
    }

    DisposableEffect(exoPlayer) {
        val mediaBridge = com.skylake.skytv.jgorunner.services.player.OmniMediaSessionBridge(
            context = context,
            exoPlayer = exoPlayer,
            hasMultipleChannels = { activeList.size > 1 },
            onNextChannel = {
                if (activeList.isNotEmpty()) {
                    currentIndex = (currentIndex + 1) % activeList.size
                }
            },
            onPrevChannel = {
                if (activeList.isNotEmpty()) {
                    currentIndex = (currentIndex - 1 + activeList.size) % activeList.size
                }
            }
        )
        onDispose {
            mediaBridge.release()
        }
    }

    BackHandler {
        when {
            showChannelPanel -> showChannelPanel = false
            showSettingsPanel -> showSettingsPanel = false
            showController -> showController = false
            else -> {
                val act = context as? Activity
                if (preferenceManager.myPrefs.enablePip && !DeviceUtils.isTvDevice(context) && act != null) {
                    LogCollector.log("OmniPlayerScreen: BackHandler -> entering PiP")
                    val pipController = com.skylake.skytv.jgorunner.services.player.PipController(act)
                    pipController.enterPipIfAllowed()
                } else {
                    act?.finish()
                }
            }
        }
    }

    if (isInPipMode) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        player = exoPlayer
                        useController = false
                        resizeMode = currentResizeMode
                        keepScreenOn = true
                    }
                },
                update = { view ->
                    if (view.resizeMode != currentResizeMode) {
                        view.resizeMode = currentResizeMode
                        view.requestLayout()
                        view.invalidate()
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }
    } else {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .then(swipeModifier)
                .pointerInput(isMovieOrVod, enableDoubleTapSeek) {
                    val canDoubleTapSeek = isMovieOrVod && enableDoubleTapSeek
                    val doubleTapHandler: ((androidx.compose.ui.geometry.Offset) -> Unit)? =
                        if (canDoubleTapSeek) {
                            { offset ->
                                val duration = exoPlayer.duration
                                if (!showChannelPanel && !showSettingsPanel && duration > 0L) {
                                    val doubleTapLeft = offset.x < (size.width / 2f)
                                    val seekDelta = if (doubleTapLeft) -10000L else 10000L

                                    seekIndicatorForward = !doubleTapLeft
                                    seekIndicatorSeconds = 10
                                    showSeekIndicator = true

                                    seekIndicatorJob?.cancel()
                                    seekIndicatorJob = scope.launch {
                                        delay(1200)
                                        showSeekIndicator = false
                                    }

                                    val targetPos = (exoPlayer.currentPosition + seekDelta).coerceIn(0L, duration)
                                    exoPlayer.seekTo(targetPos)
                                }
                            }
                        } else {
                            null
                        }

                    detectTapGestures(
                        onTap = {
                            if (showController) {
                                showController = false
                                showChannelPanel = false
                                showSettingsPanel = false
                            } else {
                                openController()
                            }
                        },
                        onDoubleTap = doubleTapHandler
                    )
                }
                .onPreviewKeyEvent { event ->
                    if (event.type == KeyEventType.KeyDown) {
                        val panelOpen = showChannelPanel || showSettingsPanel
                        val seekable = try { exoPlayer.isCurrentMediaItemSeekable } catch (_: Exception) { false }
                        val hasSeekBar = isMovieOrVod && seekable

                        when (event.key) {
                            Key.DirectionUp, Key.ChannelUp -> {
                                if (panelOpen) return@onPreviewKeyEvent false
                                if (showController && hasSeekBar) {
                                    markControllerActivity()
                                    return@onPreviewKeyEvent false
                                }
                                if (activeList.isNotEmpty()) {
                                    currentIndex = (currentIndex + 1) % activeList.size
                                    if (showController) markControllerActivity() else flashHud()
                                    return@onPreviewKeyEvent true
                                }
                            }
                            Key.DirectionDown, Key.ChannelDown -> {
                                if (panelOpen) return@onPreviewKeyEvent false
                                if (showController && hasSeekBar) {
                                    markControllerActivity()
                                    return@onPreviewKeyEvent false
                                }
                                if (activeList.isNotEmpty()) {
                                    currentIndex = (currentIndex - 1 + activeList.size) % activeList.size
                                    if (showController) markControllerActivity() else flashHud()
                                    return@onPreviewKeyEvent true
                                }
                            }
                            Key.DirectionLeft -> {
                                if (isMovieOrVod) {
                                    if (panelOpen) return@onPreviewKeyEvent false
                                    
                                    seekIndicatorForward = false
                                    seekIndicatorSeconds = 10
                                    showSeekIndicator = true

                                    seekIndicatorJob?.cancel()
                                    seekIndicatorJob = scope.launch {
                                        delay(1200)
                                        showSeekIndicator = false
                                    }

                                    val targetPos = (exoPlayer.currentPosition - 10000L).coerceIn(0L, exoPlayer.duration)
                                    exoPlayer.seekTo(targetPos)
                                    openController()
                                    return@onPreviewKeyEvent true
                                } else {
                                    
                                    if (showController) {
                                        markControllerActivity()
                                        return@onPreviewKeyEvent false
                                    }

                                    if (showSettingsPanel) {
                                        showSettingsPanel = false
                                    } else if (showChannelPanel) {
                                        showChannelPanel = false
                                    } else {
                                        
                                        showChannelPanel = true
                                        showController = false
                                        showHud = false
                                    }
                                    return@onPreviewKeyEvent true
                                }
                            }
                            Key.DirectionRight -> {
                                if (isMovieOrVod) {
                                    if (panelOpen) return@onPreviewKeyEvent false
                                    seekIndicatorForward = true
                                    seekIndicatorSeconds = 10
                                    showSeekIndicator = true

                                    seekIndicatorJob?.cancel()
                                    seekIndicatorJob = scope.launch {
                                        delay(1200)
                                        showSeekIndicator = false
                                    }

                                    val targetPos = (exoPlayer.currentPosition + 10000L).coerceIn(0L, exoPlayer.duration)
                                    exoPlayer.seekTo(targetPos)
                                    openController()
                                    return@onPreviewKeyEvent true
                                } else {
                                    if (showController) {
                                        markControllerActivity()
                                        return@onPreviewKeyEvent false
                                    }

                                    if (showChannelPanel) {
                                        showChannelPanel = false
                                    } else if (showSettingsPanel) {
                                        showSettingsPanel = false
                                    } else {
                                        showSettingsPanel = true
                                        showController = false
                                        showHud = false
                                    }
                                    return@onPreviewKeyEvent true
                                }
                            }
                            Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> {
                                if (panelOpen) return@onPreviewKeyEvent false
                                if (showController) {
                                    markControllerActivity()
                                    return@onPreviewKeyEvent false
                                } else {
                                    openController()
                                    return@onPreviewKeyEvent true
                                }
                            }
                        }

                        if (panelOpen) return@onPreviewKeyEvent false

                        val digit = when (event.key) {
                            Key.Zero -> 0; Key.One -> 1; Key.Two -> 2; Key.Three -> 3; Key.Four -> 4
                            Key.Five -> 5; Key.Six -> 6; Key.Seven -> 7; Key.Eight -> 8; Key.Nine -> 9
                            else -> null
                        }
                        if (digit != null) {
                            numericBuffer += digit.toString()
                            showNumericOverlay = true
                            numericJob?.cancel()
                            numericJob = scope.launch {
                                delay(1500.milliseconds)
                                val num = numericBuffer.toIntOrNull()
                                if (num != null && num in 1..activeList.size) {
                                    currentIndex = num - 1
                                    flashHud()
                                }
                                numericBuffer = ""
                                showNumericOverlay = false
                            }
                            return@onPreviewKeyEvent true
                        }
                    }
                    false
                }
                .focusRequester(rootFocusRequester)
                .focusable()
        ) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        player = exoPlayer
                        useController = false
                        resizeMode = currentResizeMode
                        keepScreenOn = true
                    }
                },
                update = { view ->
                    if (view.resizeMode != currentResizeMode) {
                        view.resizeMode = currentResizeMode
                        view.requestLayout()
                        view.invalidate()
                    }
                },
                modifier = Modifier.fillMaxSize()
            )

            if (isBuffering && playerError == null) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = Color.Cyan,
                        modifier = Modifier.size(64.dp),
                        strokeWidth = 5.dp
                    )
                }
            }

            if (showVolumeIndicator) {
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .background(Color.Black.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = if (swipeVolumeValue == 0f) Icons.AutoMirrored.Filled.VolumeMute else Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = null,
                            tint = Color.Cyan,
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(text = "Volume: ${(swipeVolumeValue * 100).toInt()}%", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (showBrightnessIndicator) {
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .background(Color.Black.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.Brightness5,
                            contentDescription = null,
                            tint = Color.Cyan,
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(text = "Brightness: ${(swipeBrightnessValue * 100).toInt()}%", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (showSeekIndicator) {
                Box(
                    modifier = Modifier
                        .align(if (seekIndicatorForward) Alignment.CenterEnd else Alignment.CenterStart)
                        .padding(horizontal = 48.dp)
                        .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(50))
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = if (seekIndicatorForward) Icons.Default.FastForward else Icons.Default.FastRewind,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(34.dp)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (seekIndicatorForward) "+${seekIndicatorSeconds}s" else "-${seekIndicatorSeconds}s",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if (showNumericOverlay) {
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .background(Color.Black.copy(alpha = 0.75f), RoundedCornerShape(16.dp))
                        .padding(horizontal = 32.dp, vertical = 24.dp)
                ) {
                    Text(
                        text = numericBuffer,
                        color = Color.Cyan,
                        fontSize = 44.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            playerError?.let { err ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.85f)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.Error, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(48.dp))
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Playback Failed", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(err, color = Color.Gray, fontSize = 14.sp, textAlign = TextAlign.Center)
                        Spacer(modifier = Modifier.height(24.dp))
                        Button(onClick = {
                            playerError = null
                            playbackTrigger++
                        }) {
                            Text("Retry")
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = showHud && !showController && !showChannelPanel && !showSettingsPanel,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                OmniPlayerHud(channel = activeChannel, currentIndex = currentIndex)
            }

            AnimatedVisibility(
                visible = showController && !showChannelPanel && !showSettingsPanel,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                OmniPlayerOverlay(
                    channel = activeChannel,
                    currentIndex = currentIndex,
                    isTv = isTv,
                    focusRequester = overlayFocusRequester,
                    seekBarFocusRequester = seekBarFocusRequester,
                    autoFocusSeekBar = isMovieOrVod && try { exoPlayer.isCurrentMediaItemSeekable } catch (_: Exception) { false },
                    exoPlayer = exoPlayer,
                    onUserInteraction = { markControllerActivity() },
                    onMenuClick = {
                        showController = false
                        showSettingsPanel = true
                    },
                    onChannelsClick = {
                        showController = false
                        showChannelPanel = true
                    },
                    onRefreshClick = {
                        playbackTrigger++
                    },
                    onPrevClick = {
                        if (activeList.isNotEmpty()) currentIndex = (currentIndex - 1 + activeList.size) % activeList.size
                    },
                    onNextClick = {
                        if (activeList.isNotEmpty()) currentIndex = (currentIndex + 1) % activeList.size
                    },
                    onDismiss = {
                        showController = false
                        showChannelPanel = false
                        showSettingsPanel = false
                    }
                )
            }

            AnimatedVisibility(
                visible = showChannelPanel,
                enter = slideInHorizontally { -it },
                exit = slideOutHorizontally { -it },
                modifier = Modifier.align(Alignment.CenterStart)
            ) {
                OmniSidePanel(
                    channels = activeList,
                    selectedIndex = currentIndex,
                    focusRequester = sidePanelFocusRequester,
                    onChannelSelected = { index ->
                        currentIndex = index
                        showChannelPanel = false
                        flashHud()
                    },
                    onClose = { showChannelPanel = false }
                )
            }

            AnimatedVisibility(
                visible = showSettingsPanel,
                enter = slideInHorizontally { it },
                exit = slideOutHorizontally { it },
                modifier = Modifier.align(Alignment.CenterEnd)
            ) {
                val audioTrackPairs = getAudioTrackOptions(exoPlayer)
                val audioLabels = audioTrackPairs.map { it.first }
                val resolvedAudioLabel = selectedAudioLabel ?: audioLabels.firstOrNull() ?: "Default"

                val subtitleTrackPairs = getSubtitleTrackOptions(exoPlayer)
                val subtitleLabels = subtitleTrackPairs.map { it.first }

                OmniSettingsPanel(
                    preferenceManager = preferenceManager,
                    focusRequester = settingsPanelFocusRequester,
                    currentResizeMode = currentResizeMode,
                    onResizeModeChange = { newMode ->
                        currentResizeMode = newMode
                        preferenceManager.myPrefs.omniAspectRatioMode = newMode
                        preferenceManager.savePreferences()
                    },
                    currentChannel = activeChannel,
                    serverUrl = serverUrl,
                    onClose = { showSettingsPanel = false },
                    currentSpeed = currentPlaybackSpeed,
                    onSpeedSelected = { currentPlaybackSpeed = it },
                    onQualitySelected = { qualityMaxHeight = it },
                    audioLabels = audioLabels,
                    currentAudio = resolvedAudioLabel,
                    onAudioSelected = { label ->
                        try {
                            val lang = audioTrackPairs.firstOrNull { it.first == label }?.second
                            val params = exoPlayer.trackSelectionParameters.buildUpon()
                            if (!lang.isNullOrBlank()) {
                                params.setPreferredAudioLanguage(lang)
                            }
                            exoPlayer.trackSelectionParameters = params.build()
                            selectedAudioLabel = label
                        } catch (e: Exception) {
                            LogCollector.log("Audio select failed: ${e.message}")
                        }
                    },
                    subtitleLabels = subtitleLabels,
                    currentSubtitle = selectedSubtitleLabel,
                    onSubtitleSelected = { label ->
                        try {
                            val params = exoPlayer.trackSelectionParameters.buildUpon()
                            if (label == "Off") {
                                params.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                            } else {
                                params.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                                val lang = subtitleTrackPairs.firstOrNull { it.first == label }?.second
                                if (!lang.isNullOrBlank()) params.setPreferredTextLanguage(lang)
                            }
                            exoPlayer.trackSelectionParameters = params.build()
                            selectedSubtitleLabel = label
                        } catch (e: Exception) {
                            LogCollector.log("Subtitle select failed: ${e.message}")
                        }
                    }
                )
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
fun OmniPlayerOverlay(
    channel: OmniChannel?,
    currentIndex: Int,
    isTv: Boolean,
    focusRequester: FocusRequester,
    seekBarFocusRequester: FocusRequester,
    autoFocusSeekBar: Boolean,
    exoPlayer: ExoPlayer,
    onUserInteraction: () -> Unit,
    onMenuClick: () -> Unit,
    onChannelsClick: () -> Unit,
    onRefreshClick: () -> Unit,
    onPrevClick: () -> Unit,
    onNextClick: () -> Unit,
    onDismiss: () -> Unit
) {
    var currentPosition by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    var isPlaying by remember { mutableStateOf(exoPlayer.isPlaying) }

    val isMovieOrVod = remember(channel) {
        val ch = channel ?: return@remember false
        ch.name?.contains("[Catchup]", ignoreCase = true) == true || ch.url?.contains("/catchup/") == true
    }

    LaunchedEffect(exoPlayer) {
        while (true) {
            currentPosition = exoPlayer.currentPosition
            duration = exoPlayer.duration
            isPlaying = exoPlayer.isPlaying
            delay(500)
        }
    }

    LaunchedEffect(autoFocusSeekBar, isTv, duration) {
        if (!isTv) return@LaunchedEffect
        delay(80)
        val landedOnSeekBar =
            autoFocusSeekBar && duration > 0 && runCatching { seekBarFocusRequester.requestFocus() }.isSuccess
        if (!landedOnSeekBar) runCatching { focusRequester.requestFocus() }
    }

    fun formatTime(ms: Long): String {
        if (ms <= 0) return "00:00"
        val totalSecs = ms / 1000
        val mins = totalSecs / 60
        val secs = totalSecs % 60
        return String.format("%02d:%02d", mins, secs)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(
                if (isTv) Modifier else Modifier.clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    onUserInteraction()
                    onDismiss()
                }
            )
            .padding(24.dp)
    ) {
        Card(
            modifier = Modifier.align(Alignment.TopEnd),
            colors = CardDefaults.cardColors(containerColor = Color.Black.copy(alpha = 0.4f)),
            shape = RoundedCornerShape(8.dp)
        ) {
            var time by remember { mutableStateOf("") }
            LaunchedEffect(Unit) {
                val sdf = java.text.SimpleDateFormat("hh:mm a", java.util.Locale.getDefault())
                while (true) {
                    time = sdf.format(java.util.Date())
                    delay(1000.milliseconds)
                }
            }
            Text(
                text = time,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val context = LocalContext.current
                val prefManager = remember { SkySharedPref.getInstance(context) }
                val localBaseURL = remember(prefManager.myPrefs.isHTTPS, prefManager.myPrefs.jtvGoServerPort) {
                    val scheme = if (prefManager.myPrefs.isHTTPS) "https" else "http"
                    "$scheme://127.0.0.1:${prefManager.myPrefs.jtvGoServerPort}"
                }
                val logoPainter = rememberOmniLogoPainter(
                    rawLogo = channel?.logo,
                    localBaseUrl = localBaseURL,
                    useOfficialLogos = prefManager.myPrefs.omniUseOfficialLogos
                )
                Image(
                    painter = logoPainter,
                    contentDescription = null,
                    modifier = Modifier
                        .size(66.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.White.copy(alpha = 0.9f))
                        .padding(4.dp),
                    contentScale = ContentScale.Fit
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column(
                    modifier = Modifier.heightIn(min = 52.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "${currentIndex + 1}. ${channel?.name ?: "Unknown"}",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!channel?.group.isNullOrBlank()) {
                        Text(
                            text = channel.group,
                            color = Color.Cyan.copy(alpha = 0.7f),
                            fontSize = 16.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))

            val seekable = try { exoPlayer.isCurrentMediaItemSeekable } catch (_: Exception) { false }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(32.dp),
                contentAlignment = Alignment.Center
            ) {
                if (seekable && duration > 0) {
                    var isDragging by remember { mutableStateOf(false) }
                    var isFocused by remember { mutableStateOf(false) }
                    var dragFraction by remember { mutableFloatStateOf(0f) }
                    val totalDuration = if (duration > 0) duration else 1L
                    val fraction = if (isDragging) dragFraction else (currentPosition.toFloat() / totalDuration.toFloat()).coerceIn(0f, 1f)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = formatTime(currentPosition), color = Color.White.copy(alpha = 0.75f), fontSize = 11.sp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(20.dp)
                                .focusRequester(seekBarFocusRequester)
                                .focusable()
                                .onFocusChanged {
                                    isFocused = it.isFocused && isTv
                                    if (it.isFocused) {
                                        onUserInteraction()
                                        isDragging = true
                                        dragFraction = (currentPosition.toFloat() / totalDuration.toFloat()).coerceIn(0f, 1f)
                                    } else {
                                        isDragging = false
                                    }
                                }
                                .onPreviewKeyEvent { keyEvent ->
                                    if (keyEvent.type == KeyEventType.KeyDown) {
                                        when (keyEvent.key) {
                                            Key.DirectionLeft -> {
                                                onUserInteraction()
                                                val newPos = maxOf(0L, exoPlayer.currentPosition - 10000L)
                                                exoPlayer.seekTo(newPos)
                                                currentPosition = newPos
                                                dragFraction = (newPos.toFloat() / totalDuration.toFloat()).coerceIn(0f, 1f)
                                                return@onPreviewKeyEvent true
                                            }
                                            Key.DirectionRight -> {
                                                onUserInteraction()
                                                val newPos = minOf(totalDuration, exoPlayer.currentPosition + 10000L)
                                                exoPlayer.seekTo(newPos)
                                                currentPosition = newPos
                                                dragFraction = (newPos.toFloat() / totalDuration.toFloat()).coerceIn(0f, 1f)
                                                return@onPreviewKeyEvent true
                                            }
                                        }
                                    }
                                    false
                                }
                                .canvasPointerInput(Unit) {
                                    detectHorizontalDragGestures(
                                        onDragStart = { offset ->
                                            isDragging = true
                                            dragFraction = (offset.x / size.width).coerceIn(0f, 1f)
                                        },
                                        onDragEnd = {
                                            isDragging = false
                                            exoPlayer.seekTo((dragFraction * totalDuration).toLong())
                                        },
                                        onDragCancel = { isDragging = false },
                                        onHorizontalDrag = { _, delta ->
                                            dragFraction = (dragFraction + delta / size.width).coerceIn(0f, 1f)
                                        }
                                    )
                                }
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val trackY = size.height / 2f
                                val trackStart = 0f
                                val trackEnd = size.width
                                val thumbX = fraction * trackEnd
                                val thumbRadius = if (isDragging) 7.dp.toPx() else 5.dp.toPx()

                                if (isFocused) {
                                    drawRoundRect(
                                        color = Color(0xFF00E5FF).copy(alpha = 0.08f),
                                        size = androidx.compose.ui.geometry.Size(size.width, size.height),
                                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(4.dp.toPx())
                                    )
                                }

                                drawLine(
                                    color = if (isFocused) Color(0xFF5A5A5A) else Color(0xFF3A3A3A),
                                    start = androidx.compose.ui.geometry.Offset(trackStart, trackY),
                                    end = androidx.compose.ui.geometry.Offset(trackEnd, trackY),
                                    strokeWidth = if (isFocused) 4.5.dp.toPx() else 2.5.dp.toPx(),
                                    cap = StrokeCap.Round
                                )

                                drawLine(
                                    color = Color(0xFF00E5FF),
                                    start = androidx.compose.ui.geometry.Offset(trackStart, trackY),
                                    end = androidx.compose.ui.geometry.Offset(thumbX, trackY),
                                    strokeWidth = if (isFocused) 4.5.dp.toPx() else 2.5.dp.toPx(),
                                    cap = StrokeCap.Round
                                )

                                drawCircle(
                                    color = Color(0xFF00E5FF),
                                    radius = thumbRadius,
                                    center = androidx.compose.ui.geometry.Offset(thumbX, trackY)
                                )

                                drawCircle(
                                    color = Color.White.copy(alpha = 0.5f),
                                    radius = thumbRadius * 0.5f,
                                    center = androidx.compose.ui.geometry.Offset(thumbX, trackY)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = formatTime(totalDuration), color = Color.White.copy(alpha = 0.75f), fontSize = 11.sp)
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (currentPosition > 0) formatTime(currentPosition) else "00:00",
                            color = Color.White.copy(alpha = 0.35f),
                            fontSize = 11.sp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(20.dp)
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val trackY = size.height / 2f
                                drawLine(
                                    color = Color(0xFF3A3A3A).copy(alpha = 0.5f),
                                    start = androidx.compose.ui.geometry.Offset(0f, trackY),
                                    end = androidx.compose.ui.geometry.Offset(size.width, trackY),
                                    strokeWidth = 2.5.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "00:00",
                            color = Color.White.copy(alpha = 0.35f),
                            fontSize = 11.sp
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                OverlayButton(
                    onClick = {
                        onUserInteraction()
                        onChannelsClick()
                    },
                    icon = Icons.Default.Menu,
                    focusEnabled = isTv,
                    onFocused = onUserInteraction
                )
                Spacer(modifier = Modifier.width(12.dp))
                OverlayButton(
                    onClick = {
                        onUserInteraction()
                        onMenuClick()
                    },
                    icon = Icons.Default.Settings,
                    focusEnabled = isTv,
                    onFocused = onUserInteraction
                )
                Spacer(modifier = Modifier.width(12.dp))
                OverlayButton(
                    onClick = {
                        onUserInteraction()
                        onPrevClick()
                    },
                    icon = Icons.Default.SkipPrevious,
                    focusEnabled = isTv,
                    onFocused = onUserInteraction
                )
                Spacer(modifier = Modifier.width(12.dp))
                OverlayButton(
                    onClick = {
                        onUserInteraction()
                        if (exoPlayer.isPlaying) {
                            exoPlayer.pause()
                        } else {
                            exoPlayer.play()
                        }
                        isPlaying = !isPlaying
                    },
                    icon = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    modifier = Modifier.focusRequester(focusRequester),
                    focusEnabled = isTv,
                    onFocused = onUserInteraction
                )
                Spacer(modifier = Modifier.width(12.dp))
                OverlayButton(
                    onClick = {
                        onUserInteraction()
                        onNextClick()
                    },
                    icon = Icons.Default.SkipNext,
                    focusEnabled = isTv,
                    onFocused = onUserInteraction
                )
                Spacer(modifier = Modifier.width(12.dp))
                OverlayButton(
                    onClick = {
                        onUserInteraction()
                        onRefreshClick()
                    },
                    icon = Icons.Default.Refresh,
                    focusEnabled = isTv,
                    onFocused = onUserInteraction
                )
            }
        }
    }
}

@Composable
fun OmniPlayerHud(channel: OmniChannel?, currentIndex: Int) {
    var time by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        val sdf = java.text.SimpleDateFormat("hh:mm a", java.util.Locale.getDefault())
        while (true) {
            time = sdf.format(java.util.Date())
            delay(1000.milliseconds)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
    ) {
        Card(
            modifier = Modifier.align(Alignment.TopEnd),
            colors = CardDefaults.cardColors(containerColor = Color.Black.copy(alpha = 0.4f)),
            shape = RoundedCornerShape(8.dp)
        ) {
            Text(
                text = time,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp
            )
        }

        Column(modifier = Modifier.align(Alignment.BottomStart)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val context = LocalContext.current
                val prefManager = remember { SkySharedPref.getInstance(context) }
                val localBaseURL = remember(prefManager.myPrefs.isHTTPS, prefManager.myPrefs.jtvGoServerPort) {
                    val scheme = if (prefManager.myPrefs.isHTTPS) "https" else "http"
                    "$scheme://127.0.0.1:${prefManager.myPrefs.jtvGoServerPort}"
                }
                val logoPainter = rememberOmniLogoPainter(
                    rawLogo = channel?.logo,
                    localBaseUrl = localBaseURL,
                    useOfficialLogos = prefManager.myPrefs.omniUseOfficialLogos
                )
                Image(
                    painter = logoPainter,
                    contentDescription = null,
                    modifier = Modifier
                        .size(66.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.White.copy(alpha = 0.9f))
                        .padding(4.dp),
                    contentScale = ContentScale.Fit
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column {
                    Text(
                        text = "${currentIndex + 1}. ${channel?.name ?: "Unknown"}",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!channel?.group.isNullOrBlank()) {
                        Text(
                            text = channel?.group ?: "",
                            color = Color.Cyan.copy(alpha = 0.7f),
                            fontSize = 16.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier
                    .background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(50))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "OK",
                    color = Color.Black,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .background(Color.Cyan, RoundedCornerShape(4.dp))
                        .padding(horizontal = 7.dp, vertical = 1.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "\u00B7 Controls",
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}
@Composable
fun OverlayButton(
    onClick: () -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    focusEnabled: Boolean = true,
    onFocused: () -> Unit = {}
) {
    var isFocused by remember { mutableStateOf(false) }

    
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.15f else 1.0f,
        animationSpec = tween(150),
        label = "button_scale"
    )

    val rotationAngle = remember { mutableFloatStateOf(0f) }
    val animatedRotation by animateFloatAsState(
        targetValue = rotationAngle.value,
        animationSpec = tween(durationMillis = 800, easing = androidx.compose.animation.core.LinearEasing),
        label = "refreshRotation"
    )

    IconButton(
        onClick = {
            if (icon == Icons.Default.Refresh) {
                rotationAngle.value += 360f
            }
            onClick()
        },
        modifier = modifier
            .scale(scale)
            .onFocusChanged { state ->
                val focused = state.isFocused && focusEnabled
                if (focused && !isFocused) onFocused()
                isFocused = focused
            }
            .background(
                color = if (isFocused) Color.Cyan.copy(alpha = 0.4f) else Color.Black.copy(alpha = 0.5f),
                shape = CircleShape
            )
            .border(
                width = 2.dp,
                color = if (isFocused) Color.Cyan else Color.Transparent,
                shape = CircleShape
            )
            .clip(CircleShape)
    ) {
        Icon(
            icon,
            null,
            tint = if (isFocused) Color.Cyan else Color.White,
            modifier = if (icon == Icons.Default.Refresh) {
                Modifier.graphicsLayer { rotationZ = animatedRotation }
            } else Modifier
        )
    }
}

@Composable
fun OmniSidePanel(
    channels: List<OmniChannel>,
    selectedIndex: Int,
    focusRequester: FocusRequester,
    onChannelSelected: (Int) -> Unit,
    onClose: () -> Unit
) {
    val listState = rememberLazyListState()

    LaunchedEffect(selectedIndex) {
        if (selectedIndex >= 0) listState.scrollToItem(selectedIndex)
    }

    LaunchedEffect(Unit) {
        delay(150.milliseconds)
        runCatching { focusRequester.requestFocus() }
    }

    Box(
        modifier = Modifier
            .fillMaxHeight()
            .width(300.dp)
            .focusRequester(focusRequester)
            .clip(RoundedCornerShape(topEnd = 20.dp, bottomEnd = 20.dp))
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        Color(0xFF0F0F0F).copy(alpha = 0.98f),
                        Color(0xFF1A1A1A).copy(alpha = 0.95f)
                    )
                )
            )
            .border(
                1.dp,
                Color.Cyan.copy(alpha = 0.15f),
                RoundedCornerShape(topEnd = 20.dp, bottomEnd = 20.dp)
            )
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 20.dp, top = 24.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Tv,
                    contentDescription = "Channels",
                    tint = Color.Cyan,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "Live Channels",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    letterSpacing = 0.5.sp
                )
            }

            HorizontalDivider(
                modifier = Modifier
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 4.dp),
                color = Color.Cyan.copy(alpha = 0.2f),
                thickness = 1.dp
            )

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                itemsIndexed(channels) { index, channel ->
                    val isSelected = index == selectedIndex
                    var isFocused by remember { mutableStateOf(false) }

                    val scale by animateFloatAsState(
                        targetValue = if (isFocused) 1.02f else 1.0f,
                        animationSpec = tween(200),
                        label = "channel_scale"
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .scale(scale)
                            .clip(RoundedCornerShape(10.dp))
                            .onFocusChanged { isFocused = it.isFocused }
                            .background(
                                when {
                                    isFocused -> Color.Cyan.copy(alpha = 0.25f)
                                    isSelected -> Color.Cyan.copy(alpha = 0.12f)
                                    else -> Color.Transparent
                                }
                            )
                            .border(
                                width = 2.dp,
                                color = if (isFocused) Color.Cyan else Color.Transparent,
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable { onChannelSelected(index) }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color.White.copy(alpha = 0.9f))
                                .padding(3.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            val context = LocalContext.current
                            val prefManager = remember { SkySharedPref.getInstance(context) }
                            val localBaseURL = remember(prefManager.myPrefs.isHTTPS, prefManager.myPrefs.jtvGoServerPort) {
                                val scheme = if (prefManager.myPrefs.isHTTPS) "https" else "http"
                                "$scheme://127.0.0.1:${prefManager.myPrefs.jtvGoServerPort}"
                            }
                            val logoPainter = rememberOmniLogoPainter(
                                rawLogo = channel.logo,
                                localBaseUrl = localBaseURL,
                                useOfficialLogos = prefManager.myPrefs.omniUseOfficialLogos
                            )
                            Image(
                                painter = logoPainter,
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Fit
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = channel.name ?: "Unknown Channel",
                                color = if (isFocused || isSelected) Color.Cyan else Color.White,
                                maxLines = 1,
                                fontSize = 13.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                overflow = TextOverflow.Ellipsis
                            )

                            if (!channel.group.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(1.dp))
                                Text(
                                    text = channel.group,
                                    color = if (isFocused || isSelected) Color.Cyan.copy(alpha = 0.75f) else Color.Gray,
                                    maxLines = 1,
                                    fontSize = 10.sp,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (isSelected) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(Color.Cyan)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
fun OmniSettingsPanel(
    preferenceManager: SkySharedPref,
    focusRequester: FocusRequester,
    currentResizeMode: Int,
    onResizeModeChange: (Int) -> Unit,
    currentChannel: OmniChannel?,
    serverUrl: String?,
    onClose: () -> Unit,
    currentSpeed: Float = 1.0f,
    onSpeedSelected: (Float) -> Unit = {},
    onQualitySelected: (Int) -> Unit = {},
    audioLabels: List<String> = emptyList(),
    currentAudio: String = "Default",
    onAudioSelected: (String) -> Unit = {},
    subtitleLabels: List<String> = emptyList(),
    currentSubtitle: String = "Off",
    onSubtitleSelected: (String) -> Unit = {}
) {
    val modes = listOf(
        "Fit" to AspectRatioFrameLayout.RESIZE_MODE_FIT,
        "Fill" to AspectRatioFrameLayout.RESIZE_MODE_FILL,
        "Zoom" to AspectRatioFrameLayout.RESIZE_MODE_ZOOM,
        "Fixed Width" to AspectRatioFrameLayout.RESIZE_MODE_FIXED_WIDTH,
        "Fixed Height" to AspectRatioFrameLayout.RESIZE_MODE_FIXED_HEIGHT
    )

    val qualityOptions = listOf(
        "Auto" to 0,
        "144p" to 144,
        "240p" to 240,
        "360p" to 360,
        "480p" to 480,
        "720p" to 720,
        "1080p" to 1080,
        "1440p" to 1440,
        "2160p (4K)" to 2160
    )
    val qualityLabels = qualityOptions.map { it.first }
    val currentMaxHeight = preferenceManager.myPrefs.omniQualityMaxHeight
    val initialQualityLabel =
        qualityOptions.firstOrNull { it.second == currentMaxHeight }?.first ?: "Auto"

    val speedOptions = listOf(
        0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f, 2.5f, 3.0f
    )
    fun speedLabel(s: Float): String = if (s == 1.0f) "Normal (1x)" else "${s}x"
    val speedLabels = speedOptions.map { speedLabel(it) }

    var showQualityDialog by remember { mutableStateOf(false) }
    var currentQ by remember { mutableStateOf(initialQualityLabel) }
    var showSubtitleDialog by remember { mutableStateOf(false) }
    var showSpeedDialog by remember { mutableStateOf(false) }
    var showAudioDialog by remember { mutableStateOf(false) }
    val subtitleOptions = remember(subtitleLabels) { listOf("Off") + subtitleLabels }

    LaunchedEffect(Unit) {
        delay(150)
        runCatching { focusRequester.requestFocus() }
    }

    Box(
        modifier = Modifier
            .fillMaxHeight()
            .width(300.dp)
            .focusRequester(focusRequester)
            .clip(RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp))
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        Color(0xFF1A1A1A).copy(alpha = 0.95f),
                        Color(0xFF0F0F0F).copy(alpha = 0.98f)
                    )
                )
            )
            .border(
                1.dp,
                Color.Cyan.copy(alpha = 0.15f),
                RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp)
            )
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 20.dp, top = 28.dp, bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = "Settings",
                    tint = Color.Cyan,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "Player Settings",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    letterSpacing = 0.5.sp
                )
            }

            HorizontalDivider(
                modifier = Modifier
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 8.dp),
                color = Color.Cyan.copy(alpha = 0.2f),
                thickness = 1.dp
            )

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    val currentLabel = modes.find { it.second == currentResizeMode }?.first ?: "Fit"
                    SettingsActionItemCompact("Aspect Ratio: $currentLabel", Icons.Default.AspectRatio) {
                        val currentIndex = modes.indexOfFirst { it.second == currentResizeMode }
                        val nextIndex = (currentIndex + 1) % modes.size
                        onResizeModeChange(modes[nextIndex].second)
                    }
                }
                item {
                    SettingsActionItemCompact("Quality: $currentQ", Icons.Default.HighQuality) {
                        showQualityDialog = true
                    }
                }
                item {
                    SettingsActionItemCompact("Speed: ${speedLabel(currentSpeed)}", Icons.Default.Speed) {
                        showSpeedDialog = true
                    }
                }
                if (audioLabels.size > 1) {
                    item {
                        SettingsActionItemCompact("Audio: $currentAudio", Icons.Default.Language) {
                            showAudioDialog = true
                        }
                    }
                }
                if (subtitleLabels.isNotEmpty()) {
                    item {
                        SettingsActionItemCompact("Subtitles: $currentSubtitle", Icons.Default.ClosedCaption) {
                            showSubtitleDialog = true
                        }
                    }
                }
                item {
                    val store = remember(preferenceManager) { OmniFavoritesStore(preferenceManager) }
                    var isFavorite by remember(currentChannel) {
                        mutableStateOf(currentChannel != null && store.isFavorite(currentChannel))
                    }

                    if (currentChannel != null) {
                        val label = if (isFavorite) "Remove from Favorites" else "Add to Favorites"
                        val icon = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder
                        val context = LocalContext.current

                        SettingsActionItemCompact(
                            label = label,
                            icon = icon,
                            activeIconColor = if (isFavorite) Color.Red else Color.Cyan,
                            inactiveIconColor = if (isFavorite) Color.Red.copy(alpha = 0.8f) else Color.White.copy(alpha = 0.8f)
                        ) {
                            val added = if (isFavorite) {
                                store.remove(currentChannel.name ?: "")
                                false
                            } else {
                                store.add(currentChannel)
                            }
                            isFavorite = added
                            val msg = if (added) "Added to Favorites" else "Removed from Favorites"
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                    }
                }
                item {
                    SettingsActionItemCompact("Close Menu", Icons.Default.Close) { onClose() }
                }
            }
        }
    }

    if (showQualityDialog) {
        val selected = setOf(currentQ)
        OmniFilterDialog(
            title = "Quality",
            options = qualityLabels,
            selectedOptions = selected,
            singleSelect = true,
            onDismiss = { showQualityDialog = false },
            onConfirm = { selectedLabels ->
                val label = selectedLabels.firstOrNull() ?: "Auto"
                val index = qualityLabels.indexOf(label).let { if (it < 0) 0 else it }
                currentQ = label
                val newHeight = qualityOptions[index].second
                preferenceManager.myPrefs.omniQualityMaxHeight = newHeight
                preferenceManager.savePreferences()
                onQualitySelected(newHeight)
                showQualityDialog = false
                onClose()
            }
        )
    }

    if (showSubtitleDialog) {
        OmniFilterDialog(
            title = "Subtitles",
            options = subtitleOptions,
            selectedOptions = setOf(currentSubtitle),
            singleSelect = true,
            onDismiss = { showSubtitleDialog = false },
            onConfirm = { selectedLabels ->
                onSubtitleSelected(selectedLabels.firstOrNull() ?: "Off")
                showSubtitleDialog = false
                onClose()
            }
        )
    }

    if (showSpeedDialog) {
        OmniFilterDialog(
            title = "Playback Speed",
            options = speedLabels,
            selectedOptions = setOf(speedLabel(currentSpeed)),
            singleSelect = true,
            onDismiss = { showSpeedDialog = false },
            onConfirm = { selectedLabels ->
                val label = selectedLabels.firstOrNull() ?: speedLabel(1.0f)
                val index = speedLabels.indexOf(label).let { if (it < 0) speedLabels.indexOf(speedLabel(1.0f)) else it }
                onSpeedSelected(speedOptions[index.coerceIn(0, speedOptions.lastIndex)])
                showSpeedDialog = false
                onClose()
            }
        )
    }

    if (showAudioDialog) {
        OmniFilterDialog(
            title = "Audio Language",
            options = audioLabels,
            selectedOptions = setOf(currentAudio),
            singleSelect = true,
            onDismiss = { showAudioDialog = false },
            onConfirm = { selectedLabels ->
                selectedLabels.firstOrNull()?.let { onAudioSelected(it) }
                showAudioDialog = false
                onClose()
            }
        )
    }
}

@Composable
fun SettingsActionItemCompact(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    activeIconColor: Color = Color.Cyan,
    inactiveIconColor: Color = Color.White.copy(alpha = 0.8f),
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }

    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.03f else 1.0f,
        animationSpec = tween(200),
        label = "settings_scale"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .scale(scale)
            .clip(RoundedCornerShape(12.dp))
            .onFocusChanged { isFocused = it.isFocused }
            .background(if (isFocused) Color.Cyan.copy(alpha = 0.25f) else Color.Transparent)
            .border(
                width = 2.dp,
                color = if (isFocused) Color.Cyan else Color.Transparent,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(
                    if (isFocused) Color.Cyan.copy(alpha = 0.2f)
                    else Color.White.copy(alpha = 0.05f)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (isFocused) activeIconColor else inactiveIconColor,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Text(
            text = label,
            color = if (isFocused) Color.Cyan else Color.White,
            fontSize = 14.sp,
            fontWeight = if (isFocused) FontWeight.Bold else FontWeight.Medium
        )
    }
}