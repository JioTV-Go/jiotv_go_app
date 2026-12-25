package com.skylake.skytv.jgorunner.utils

import androidx.compose.runtime.*
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImagePainter
import coil.compose.rememberAsyncImagePainter
import coil.request.CachePolicy
import coil.request.ImageRequest

object OmniLogoUtils {
    const val OFFICIAL_LOGO_BASE = "https://jiotv.catchup.cdn.jio.com/dare_images/images"
    fun getOmniLogoUrls(
        rawLogo: String?,
        localBaseUrl: String,
        useOfficialLogos: Boolean = true
    ): Pair<String, String>? {
        if (rawLogo.isNullOrBlank()) return null
        val clean = rawLogo.trim()


        if ((clean.startsWith("http://", ignoreCase = true) || clean.startsWith("https://", ignoreCase = true))
            && !clean.contains("localhost", ignoreCase = true)
            && !clean.contains("127.0.0.1", ignoreCase = true)
            && !clean.contains("jtvimage", ignoreCase = true)
            && !clean.contains("jiotv.catchup.cdn.jio.com", ignoreCase = true)
        ) {
            return Pair(clean, clean)
        }

        val fileName = clean.substringAfterLast('/')
        if (fileName.isBlank()) return null

        val officialUrl = "$OFFICIAL_LOGO_BASE/$fileName"
        val base = localBaseUrl.trimEnd('/')
        val localUrl = if (clean.startsWith("http://", ignoreCase = true) || clean.startsWith("https://", ignoreCase = true)) {
            clean
        } else {
            "$base/jtvimage/$fileName"
        }

        return if (useOfficialLogos) {
            Pair(officialUrl, localUrl)
        } else {
            Pair(localUrl, officialUrl)
        }
    }
}

@Composable
fun rememberOmniLogoPainter(
    rawLogo: String?,
    localBaseUrl: String,
    useOfficialLogos: Boolean = true
): Painter {
    val context = LocalContext.current
    val urls = remember(rawLogo, localBaseUrl, useOfficialLogos) {
        OmniLogoUtils.getOmniLogoUrls(rawLogo, localBaseUrl, useOfficialLogos)
    }

    var currentUrl by remember(urls) { mutableStateOf(urls?.first) }
    var hasFallenBack by remember(urls) { mutableStateOf(false) }

    val imageReq = remember(currentUrl) {
        if (currentUrl.isNullOrBlank()) null
        else ImageRequest.Builder(context)
            .data(currentUrl)
            .crossfade(true)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .build()
    }

    return rememberAsyncImagePainter(
        model = imageReq,
        onState = { state ->
            if (state is AsyncImagePainter.State.Error && !hasFallenBack && urls != null && currentUrl != urls.second) {
                currentUrl = urls.second
                hasFallenBack = true
            }
        }
    )
}
