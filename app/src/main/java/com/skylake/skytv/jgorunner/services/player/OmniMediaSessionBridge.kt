package com.skylake.skytv.jgorunner.services.player

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.drawable.BitmapDrawable
import android.os.Build
import androidx.annotation.OptIn
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.ui.PlayerNotificationManager
import coil.ImageLoader
import coil.request.ImageRequest
import com.skylake.skytv.jgorunner.R
import com.skylake.skytv.jgorunner.activities.OmniPlayerActivity
import com.skylake.skytv.jgorunner.data.SkySharedPref
import com.skylake.skytv.jgorunner.utils.OmniLogoUtils

@OptIn(UnstableApi::class)
class OmniMediaSessionBridge(
    private val context: Context,
    exoPlayer: ExoPlayer,
    private val hasMultipleChannels: () -> Boolean,
    private val onNextChannel: () -> Unit,
    private val onPrevChannel: () -> Unit
) {
    companion object {
        private const val CHANNEL_ID = "omni_media_playback"
        private const val NOTIFICATION_ID = 4041
    }

    private val imageLoader = ImageLoader(context)

    // Exposes channel zapping as Next/Previous media items to SystemUI
    private val forwardingPlayer = object : ForwardingPlayer(exoPlayer) {
        override fun getAvailableCommands(): Player.Commands {
            val builder = super.getAvailableCommands().buildUpon()
            if (hasMultipleChannels()) {
                builder.addAll(
                    COMMAND_SEEK_TO_NEXT,
                    COMMAND_SEEK_TO_NEXT_MEDIA_ITEM,
                    COMMAND_SEEK_TO_PREVIOUS,
                    COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM
                )
            }
            return builder.build()
        }

        override fun isCommandAvailable(command: Int): Boolean {
            return when (command) {
                COMMAND_SEEK_TO_NEXT,
                COMMAND_SEEK_TO_NEXT_MEDIA_ITEM,
                COMMAND_SEEK_TO_PREVIOUS,
                COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM -> hasMultipleChannels()
                else -> super.isCommandAvailable(command)
            }
        }

        override fun hasNextMediaItem(): Boolean = hasMultipleChannels()
        override fun hasPreviousMediaItem(): Boolean = hasMultipleChannels()

        override fun seekToNext() = onNextChannel()
        override fun seekToNextMediaItem() = onNextChannel()
        override fun seekToPrevious() = onPrevChannel()
        override fun seekToPreviousMediaItem() = onPrevChannel()
    }

    private val contentPendingIntent: PendingIntent by lazy {
        val intent = Intent(context, OmniPlayerActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
        }
        PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private val mediaSession: MediaSession = MediaSession.Builder(context, forwardingPlayer)
        .setId("omni_player_session")
        .setSessionActivity(contentPendingIntent)
        .build()

    private val notificationManager: PlayerNotificationManager

    init {
        ensureNotificationChannel()

        notificationManager = PlayerNotificationManager.Builder(
            context,
            NOTIFICATION_ID,
            CHANNEL_ID
        )
            .setMediaDescriptionAdapter(object : PlayerNotificationManager.MediaDescriptionAdapter {
                override fun getCurrentContentTitle(player: Player): CharSequence {
                    return player.mediaMetadata.title ?: "Omni Player"
                }

                override fun createCurrentContentIntent(player: Player): PendingIntent {
                    return contentPendingIntent
                }

                override fun getCurrentContentText(player: Player): CharSequence? {
                    return player.mediaMetadata.subtitle
                }

                override fun getCurrentLargeIcon(
                    player: Player,
                    callback: PlayerNotificationManager.BitmapCallback
                ): Bitmap? {
                    val artworkUri = player.mediaMetadata.artworkUri ?: return null
                    val primaryUrl = artworkUri.toString()
                    val prefManager = SkySharedPref.getInstance(context)
                    val localBaseURL = run {
                        val scheme = if (prefManager.myPrefs.isHTTPS) "https" else "http"
                        "$scheme://127.0.0.1:${prefManager.myPrefs.jtvGoServerPort}"
                    }
                    val urls = OmniLogoUtils.getOmniLogoUrls(
                        rawLogo = primaryUrl,
                        localBaseUrl = localBaseURL,
                        useOfficialLogos = prefManager.myPrefs.omniUseOfficialLogos
                    )
                    val firstUrl = urls?.first ?: primaryUrl
                    val secondUrl = urls?.second

                    loadBitmap(firstUrl, secondUrl, callback)
                    return null
                }
            })
            .setSmallIconResourceId(R.drawable.ic_play_arrow_24)
            .build()
            .apply {
                setMediaSessionToken(mediaSession.platformToken)
                setUsePlayPauseActions(true)
                setUseNextAction(true)
                setUsePreviousAction(true)
                setUseFastForwardAction(false)
                setUseRewindAction(false)
                setPlayer(forwardingPlayer)
            }
    }

    private fun loadBitmap(
        primaryUrl: String,
        fallbackUrl: String?,
        callback: PlayerNotificationManager.BitmapCallback
    ) {
        val request = ImageRequest.Builder(context)
            .data(primaryUrl)
            .allowHardware(false)
            .target(
                onSuccess = { drawable ->
                    val srcBitmap = (drawable as? BitmapDrawable)?.bitmap
                    if (srcBitmap != null) {
                        val composite = createBlurredArtwork(srcBitmap)
                        callback.onBitmap(composite)
                    }
                },
                onError = {
                    if (!fallbackUrl.isNullOrBlank() && fallbackUrl != primaryUrl) {
                        loadBitmap(fallbackUrl, null, callback)
                    }
                }
            )
            .build()
        imageLoader.enqueue(request)
    }

    private fun createBlurredArtwork(source: Bitmap): Bitmap {
        return try {
            val outputSize = 512

            val solidSource = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
            val solidCanvas = Canvas(solidSource)
            solidCanvas.drawColor(Color.parseColor("#22252A"))
            solidCanvas.drawBitmap(source, 0f, 0f, null)

            val scaledWidth = (source.width / 4).coerceAtLeast(64)
            val scaledHeight = (source.height / 4).coerceAtLeast(64)
            val scaled = Bitmap.createScaledBitmap(solidSource, scaledWidth, scaledHeight, true)
            val blurred = fastBlur(scaled, 25)

            val result = Bitmap.createBitmap(outputSize, outputSize, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(result)

            val bgRect = Rect(0, 0, outputSize, outputSize)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

            canvas.drawBitmap(blurred, null, bgRect, paint)
            paint.color = Color.argb(70, 0, 0, 0)
            canvas.drawRect(bgRect, paint)
            val margin = (outputSize * 0.15).toInt()
            val logoRect = Rect(margin, margin, outputSize - margin, outputSize - margin)
            paint.color = Color.TRANSPARENT
            canvas.drawBitmap(source, null, logoRect, paint)

            result
        } catch (_: Exception) {
            source
        }
    }

    private fun fastBlur(sentBitmap: Bitmap, radius: Int): Bitmap {
        val bitmap = sentBitmap.copy(sentBitmap.config ?: Bitmap.Config.ARGB_8888, true)
        if (radius < 1) return bitmap

        val w = bitmap.width
        val h = bitmap.height
        val pix = IntArray(w * h)
        bitmap.getPixels(pix, 0, w, 0, 0, w, h)

        val wm = w - 1
        val hm = h - 1
        val wh = w * h
        val div = radius + radius + 1

        val r = IntArray(wh)
        val g = IntArray(wh)
        val b = IntArray(wh)
        var rsum: Int
        var gsum: Int
        var bsum: Int
        var p: Int
        var yp: Int
        var yi: Int
        var yw: Int
        val vmin = IntArray(maxOf(w, h))

        var divsum = (div + 1) shr 1
        divsum *= divsum
        val dv = IntArray(256 * divsum)
        for (i in 0 until 256 * divsum) {
            dv[i] = i / divsum
        }

        yw = 0
        yi = 0

        val stack = Array(div) { IntArray(3) }
        var stackpointer: Int
        var stackstart: Int
        var rbs: Int
        val r1 = radius + 1
        var rsumin: Int
        var gsumin: Int
        var bsumin: Int
        var rsumout: Int
        var gsumout: Int
        var bsumout: Int

        for (y in 0 until h) {
            bsum = 0
            gsum = 0
            rsum = 0
            bsumin = 0
            gsumin = 0
            rsumin = 0
            bsumout = 0
            gsumout = 0
            rsumout = 0
            for (i in -radius..radius) {
                p = pix[yi + minOf(wm, maxOf(i, 0))]
                val sir = stack[i + radius]
                sir[0] = (p shr 16) and 0xff
                sir[1] = (p shr 8) and 0xff
                sir[2] = p and 0xff
                rbs = r1 - Math.abs(i)
                rsum += sir[0] * rbs
                gsum += sir[1] * rbs
                bsum += sir[2] * rbs
                if (i > 0) {
                    rsumin += sir[0]
                    gsumin += sir[1]
                    bsumin += sir[2]
                } else {
                    rsumout += sir[0]
                    gsumout += sir[1]
                    bsumout += sir[2]
                }
            }
            stackpointer = radius

            for (x in 0 until w) {
                r[yi] = dv[rsum]
                g[yi] = dv[gsum]
                b[yi] = dv[bsum]

                rsum -= rsumout
                gsum -= gsumout
                bsum -= bsumout

                stackstart = stackpointer - radius + div
                val sir = stack[stackstart % div]

                rsumout -= sir[0]
                gsumout -= sir[1]
                bsumout -= sir[2]

                if (y == 0) {
                    vmin[x] = minOf(x + radius + 1, wm)
                }
                p = pix[yw + vmin[x]]

                sir[0] = (p shr 16) and 0xff
                sir[1] = (p shr 8) and 0xff
                sir[2] = p and 0xff

                rsumin += sir[0]
                gsumin += sir[1]
                bsumin += sir[2]

                rsum += rsumin
                gsum += gsumin
                bsum += bsumin

                stackpointer = (stackpointer + 1) % div
                val sirNext = stack[stackpointer % div]

                rsumout += sirNext[0]
                gsumout += sirNext[1]
                bsumout += sirNext[2]

                rsumin -= sirNext[0]
                gsumin -= sirNext[1]
                bsumin -= sirNext[2]

                yi++
            }
            yw += w
        }

        for (x in 0 until w) {
            bsum = 0
            gsum = 0
            rsum = 0
            bsumin = 0
            gsumin = 0
            rsumin = 0
            bsumout = 0
            gsumout = 0
            rsumout = 0
            yp = -radius * w
            for (i in -radius..radius) {
                yi = maxOf(0, yp) + x
                val sir = stack[i + radius]
                sir[0] = r[yi]
                sir[1] = g[yi]
                sir[2] = b[yi]
                rbs = r1 - Math.abs(i)
                rsum += r[yi] * rbs
                gsum += g[yi] * rbs
                bsum += b[yi] * rbs
                if (i > 0) {
                    rsumin += sir[0]
                    gsumin += sir[1]
                    bsumin += sir[2]
                } else {
                    rsumout += sir[0]
                    gsumout += sir[1]
                    bsumout += sir[2]
                }
                if (i < hm) {
                    yp += w
                }
            }
            yi = x
            stackpointer = radius
            for (y in 0 until h) {
                pix[yi] = (0xff000000.toInt() and pix[yi]) or (dv[rsum] shl 16) or (dv[gsum] shl 8) or dv[bsum]

                rsum -= rsumout
                gsum -= gsumout
                bsum -= bsumout

                stackstart = stackpointer - radius + div
                val sir = stack[stackstart % div]

                rsumout -= sir[0]
                gsumout -= sir[1]
                bsumout -= sir[2]

                if (x == 0) {
                    vmin[y] = minOf(y + r1, hm) * w
                }
                p = x + vmin[y]

                sir[0] = r[p]
                sir[1] = g[p]
                sir[2] = b[p]

                rsumin += sir[0]
                gsumin += sir[1]
                bsumin += sir[2]

                rsum += rsumin
                gsum += gsumin
                bsum += bsumin

                stackpointer = (stackpointer + 1) % div
                val sirNext = stack[stackpointer % div]

                rsumout += sirNext[0]
                gsumout += sirNext[1]
                bsumout += sirNext[2]

                rsumin -= sirNext[0]
                gsumin -= sirNext[1]
                bsumin -= sirNext[2]

                yi += w
            }
        }

        bitmap.setPixels(pix, 0, w, 0, 0, w, h)
        return bitmap
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Media Playback",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "System media controls for Live TV and Catchup"
                    setShowBadge(false)
                }
                nm.createNotificationChannel(channel)
            }
        }
    }

    fun release() {
        notificationManager.setPlayer(null)
        mediaSession.release()
    }
}
