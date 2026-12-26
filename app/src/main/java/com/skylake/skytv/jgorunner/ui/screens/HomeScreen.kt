package com.skylake.skytv.jgorunner.ui.screens

import android.content.ClipData
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.twotone.ExitToApp
import androidx.compose.material.icons.twotone.AccountCircle
import androidx.compose.material.icons.twotone.AutoAwesome
import androidx.compose.material.icons.twotone.Check
import androidx.compose.material.icons.twotone.Code
import androidx.compose.material.icons.twotone.ContentCopy
import androidx.compose.material.icons.twotone.KeyboardArrowDown
import androidx.compose.material.icons.twotone.KeyboardArrowUp
import androidx.compose.material.icons.twotone.LiveTv
import androidx.compose.material.icons.twotone.Lock
import androidx.compose.material.icons.twotone.PlayArrow
import androidx.compose.material.icons.twotone.ResetTv
import androidx.compose.material.icons.twotone.Stop
import androidx.compose.material.icons.twotone.Terminal
import androidx.compose.material.icons.twotone.Warning
import androidx.compose.material.icons.twotone.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.skylake.skytv.jgorunner.R
import com.skylake.skytv.jgorunner.data.SkySharedPref
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val customFontFamily = FontFamily(
    Font(R.font.chakrapetch_bold)
)


private val FocusGold = Color(0xFFFFD700)
private val StatusOnline = Color(0xFF22C55E)
private val StatusWarning = Color(0xFFF59E0B)
private val StatusDanger = Color(0xFFEF4444)
private val StatusOffline = Color(0xFF64748B)
private val TerminalBg = Color(0xFF0E1116)
private val TerminalHeaderBg = Color(0xFF161B22)
private val SubtleBorder = Color(0xFF2A313C)

private enum class ServerVisualState {
    ONLINE,
    LOGIN_REQUIRED,
    STOPPED
}

@Suppress("UNUSED_PARAMETER")
@Composable
fun HomeScreen(
    title: String,
    titleShouldGlow: Boolean,
    isServerRunning: Boolean,
    publicJTVServerURL: String,
    outputText: String,
    onRunServerButtonClick: () -> Unit,
    onStopServerButtonClick: () -> Unit,
    onRunIPTVButtonClick: () -> Unit,
    onWebTVButtonClick: () -> Unit,
    onDebugButtonClick: () -> Unit,
    onOmniTvButtonClick: () -> Unit,
    onExitButtonClick: () -> Unit,
    onLoginButtonClick: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val preferenceManager = remember(context) { SkySharedPref.getInstance(context) }

    val isHttpsEnabled = preferenceManager.myPrefs.isHTTPS
    val isPreRelease = preferenceManager.myPrefs.preRelease
    val binaryVersion = preferenceManager.myPrefs.jtvGoBinaryVersion ?: ""
    val isLocalOnly = preferenceManager.myPrefs.serveLocal

    val isOfflineUrl = remember(publicJTVServerURL) {
        publicJTVServerURL.isBlank() ||
                publicJTVServerURL.equals("Connect to internet", ignoreCase = true)
    }

    val localBaseUrl = remember(publicJTVServerURL, isHttpsEnabled) {
        val scheme = if (isHttpsEnabled) "https" else "http"
        val regex = Regex("$scheme://(?:\\d+\\.\\d+\\.\\d+\\.\\d+|localhost)(:\\d+)?")
        publicJTVServerURL
            .replace(regex) { match ->
                val port = match.groups[1]?.value ?: ""
                "$scheme://localhost$port"
            }
            .replace("/playlist.m3u", "")
    }

    val publicBaseUrl = remember(publicJTVServerURL) {
        publicJTVServerURL.removeSuffix("/playlist.m3u")
    }

    val handleLoginClick: () -> Unit = remember(context, onLoginButtonClick) {
        {
            if (onLoginButtonClick != null) {
                onLoginButtonClick()
            } else {
                Toast.makeText(
                    context,
                    "Login clicked (wire onLoginButtonClick in MainActivity)",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    val serverState = when {
        isServerRunning && titleShouldGlow -> ServerVisualState.ONLINE
        isServerRunning && !titleShouldGlow -> ServerVisualState.LOGIN_REQUIRED
        else -> ServerVisualState.STOPPED
    }

    val openBrowser: () -> Unit = remember(context, localBaseUrl, isOfflineUrl) {
        {
            if (isOfflineUrl) {
                Toast.makeText(context, "Connect to a network first", Toast.LENGTH_SHORT).show()
            } else {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(localBaseUrl))
                val chromePkg = "com.android.chrome"
                try {
                    context.packageManager.getPackageInfo(chromePkg, PackageManager.GET_ACTIVITIES)
                    intent.setPackage(chromePkg)
                } catch (_: PackageManager.NameNotFoundException) {
                    Toast.makeText(
                        context,
                        "Chrome not found. Opening in default browser.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
                runCatching { context.startActivity(intent) }
            }
        }
    }


    val powerFocusRequester = remember { FocusRequester() }
    val watchTvFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        delay(80)
        runCatching {
            if (serverState == ServerVisualState.ONLINE) {
                watchTvFocusRequester.requestFocus()
            } else {
                powerFocusRequester.requestFocus()
            }
        }
    }

    val hasMeaningfulLogs = isServerRunning ||
            (outputText.isNotBlank() && outputText != "ℹ️ Output logs" && outputText != "Server stopped")

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val isWideLayout = maxWidth >= 680.dp
        val horizontalPadding = if (isWideLayout) 32.dp else 16.dp
        val verticalPadding = if (isWideLayout) 24.dp else 14.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = horizontalPadding, vertical = verticalPadding),
            verticalArrangement = Arrangement.spacedBy(if (isWideLayout) 18.dp else 14.dp)
        ) {
            HeaderBar(
                title = title,
                isHttps = isHttpsEnabled,
                isLocalOnly = isLocalOnly,
                isPreRelease = isPreRelease,
                binaryVersion = binaryVersion,
                isWideLayout = isWideLayout,
                onLogoClick = openBrowser
            )

            ServerControlCard(
                serverState = serverState,
                isServerRunning = isServerRunning,
                publicJTVServerURL = publicJTVServerURL,
                publicBaseUrl = publicBaseUrl,
                isOfflineUrl = isOfflineUrl,
                powerFocusRequester = powerFocusRequester,
                onRunClick = onRunServerButtonClick,
                onStopClick = onStopServerButtonClick,
                onLoginClick = handleLoginClick
            )

            QuickLaunchSection(
                serverState = serverState,
                isServerRunning = isServerRunning,
                isWideLayout = isWideLayout,
                watchTvFocusRequester = watchTvFocusRequester,
                onOmniTvClick = onOmniTvButtonClick,
                onRunIPTVClick = onRunIPTVButtonClick,
                onWebTVClick = onWebTVButtonClick,
                onExitClick = onExitButtonClick
            )

            AnimatedVisibility(
                visible = hasMeaningfulLogs,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                CollapsibleConsole(
                    outputText = outputText,
                    isServerRunning = isServerRunning,
                    defaultExpanded = !isWideLayout,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun HeaderBar(
    title: String,
    isHttps: Boolean,
    isLocalOnly: Boolean,
    isPreRelease: Boolean,
    binaryVersion: String,
    isWideLayout: Boolean,
    onLogoClick: () -> Unit
) {
    val logoInteraction = remember { MutableInteractionSource() }
    val isLogoFocused by logoInteraction.collectIsFocusedAsState()

    val metaText = buildList {
        add(if (isHttps) "HTTPS" else "HTTP")
        add(if (isLocalOnly) "Local" else "LAN")
        if (isPreRelease) {
            add("DEV")
            if (binaryVersion.isNotBlank() && binaryVersion != "v0.0.0") {
                add(binaryVersion.take(12))
            }
        }
    }.joinToString(" · ")

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            onClick = onLogoClick,
            interactionSource = logoInteraction,
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(
                width = if (isLogoFocused) 2.dp else 1.dp,
                color = if (isLogoFocused) FocusGold else SubtleBorder
            ),
            modifier = Modifier.size(if (isWideLayout) 44.dp else 48.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(6.dp),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.logo),
                    contentDescription = "Open Server in Browser",
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = if (isWideLayout) 22.sp else 20.sp,
                fontFamily = customFontFamily,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (isHttps) {
                    Icon(
                        imageVector = Icons.TwoTone.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(12.dp)
                    )
                }
                Text(
                    text = metaText,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ServerControlCard(
    serverState: ServerVisualState,
    isServerRunning: Boolean,
    publicJTVServerURL: String,
    publicBaseUrl: String,
    isOfflineUrl: Boolean,
    powerFocusRequester: FocusRequester,
    onRunClick: () -> Unit,
    onStopClick: () -> Unit,
    onLoginClick: () -> Unit
) {
    val baseSurface = MaterialTheme.colorScheme.surfaceContainer

    val (statusColor, statusText, cardContainerColor, cardBorderColor) = when (serverState) {
        ServerVisualState.ONLINE -> Quad(
            StatusOnline,
            "Server online",
            StatusOnline.copy(alpha = 0.08f).compositeOver(baseSurface),
            StatusOnline.copy(alpha = 0.40f)
        )
        ServerVisualState.LOGIN_REQUIRED -> Quad(
            StatusWarning,
            "Login required",
            StatusWarning.copy(alpha = 0.08f).compositeOver(baseSurface),
            StatusWarning.copy(alpha = 0.45f)
        )
        ServerVisualState.STOPPED -> Quad(
            StatusOffline,
            "Server stopped",
            baseSurface,
            SubtleBorder
        )
    }

    val coroutineScope = rememberCoroutineScope()
    val clipboard = LocalClipboard.current
    val haptic = LocalHapticFeedback.current
    var copiedLabel by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(copiedLabel) {
        if (copiedLabel != null) {
            delay(1600)
            copiedLabel = null
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = cardContainerColor,
        border = BorderStroke(1.dp, cardBorderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(statusColor)
                    )
                    Text(
                        text = statusText,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                PowerToggleButton(
                    isServerRunning = isServerRunning,
                    focusRequester = powerFocusRequester,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        if (isServerRunning) onStopClick() else onRunClick()
                    }
                )
            }

            AnimatedVisibility(
                visible = serverState == ServerVisualState.LOGIN_REQUIRED,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                LoginAlertBanner(
                    onLoginClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onLoginClick()
                    }
                )
            }

            EndpointBar(
                url = publicJTVServerURL,
                copiedLabel = copiedLabel,
                isOfflineUrl = isOfflineUrl,
                showAccountButton = isServerRunning && serverState == ServerVisualState.ONLINE,
                onCopyM3uClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    coroutineScope.launch {
                        val clipData = ClipData.newPlainText("JTV Playlist URL", publicJTVServerURL)
                        clipboard.setClipEntry(ClipEntry(clipData))
                        copiedLabel = "Copied"
                    }
                },
                onCopyBaseUrlClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    coroutineScope.launch {
                        val clipData = ClipData.newPlainText("JTV Base URL", publicBaseUrl)
                        clipboard.setClipEntry(ClipEntry(clipData))
                        copiedLabel = "Base copied"
                    }
                },
                onLoginClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onLoginClick()
                }
            )
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
private fun LoginAlertBanner(
    onLoginClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = StatusWarning.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, StatusWarning.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.TwoTone.Warning,
                contentDescription = "Session Expired",
                tint = StatusWarning,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Session expired or not logged in",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Sign in to load live channels & playlists",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Button(
                onClick = onLoginClick,
                interactionSource = interactionSource,
                shape = RoundedCornerShape(10.dp),
                border = if (isFocused) BorderStroke(2.dp, FocusGold) else null,
                colors = ButtonDefaults.buttonColors(
                    containerColor = StatusWarning,
                    contentColor = Color.Black
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "Login",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }
        }
    }
}

@Composable
private fun PowerToggleButton(
    isServerRunning: Boolean,
    focusRequester: FocusRequester,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val containerColor = if (isServerRunning) StatusDanger else MaterialTheme.colorScheme.primary

    Button(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(10.dp),
        border = if (isFocused) BorderStroke(2.dp, FocusGold) else null,
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = Color.White
        ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        modifier = Modifier.focusRequester(focusRequester)
    ) {
        Icon(
            imageVector = if (isServerRunning) Icons.TwoTone.Stop else Icons.TwoTone.PlayArrow,
            contentDescription = null,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = if (isServerRunning) "Stop" else "Start Server",
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun EndpointBar(
    url: String,
    copiedLabel: String?,
    isOfflineUrl: Boolean,
    showAccountButton: Boolean,
    onCopyM3uClick: () -> Unit,
    onCopyBaseUrlClick: () -> Unit,
    onLoginClick: () -> Unit
) {
    val copyInteraction = remember { MutableInteractionSource() }
    val isCopyFocused by copyInteraction.collectIsFocusedAsState()

    val loginInteraction = remember { MutableInteractionSource() }
    val isLoginFocused by loginInteraction.collectIsFocusedAsState()

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(10.dp),
            color = if (isOfflineUrl) {
                StatusDanger.copy(alpha = 0.1f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerHighest
            },
            border = BorderStroke(
                width = if (isCopyFocused) 2.dp else 1.dp,
                color = when {
                    isCopyFocused -> FocusGold
                    isOfflineUrl -> StatusDanger.copy(alpha = 0.45f)
                    else -> SubtleBorder
                }
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .combinedClickable(
                        enabled = !isOfflineUrl,
                        interactionSource = copyInteraction,
                        indication = LocalIndication.current,
                        onClick = onCopyM3uClick,
                        onLongClick = onCopyBaseUrlClick
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (isOfflineUrl) {
                    Icon(
                        imageVector = Icons.TwoTone.WifiOff,
                        contentDescription = "Offline",
                        tint = StatusDanger,
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .size(16.dp)
                    )
                }
                Text(
                    text = if (isOfflineUrl) "No active network · Connect to Wi-Fi/LAN" else url,
                    fontSize = 12.5.sp,
                    fontFamily = if (isOfflineUrl) FontFamily.Default else FontFamily.Monospace,
                    color = if (isOfflineUrl) StatusDanger else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (!isOfflineUrl) {
                    Spacer(modifier = Modifier.width(8.dp))
                    AnimatedContent(targetState = copiedLabel, label = "copyStatus") { label ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (label != null) Icons.TwoTone.Check else Icons.TwoTone.ContentCopy,
                                contentDescription = "Copy URL (Hold for Base URL)",
                                tint = if (label != null) StatusOnline else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            if (label != null) {
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = label,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = StatusOnline,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        if (showAccountButton) {
            Surface(
                onClick = onLoginClick,
                interactionSource = loginInteraction,
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                border = BorderStroke(
                    width = if (isLoginFocused) 2.dp else 1.dp,
                    color = if (isLoginFocused) FocusGold else SubtleBorder
                )
            ) {
                Box(
                    modifier = Modifier.padding(10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.TwoTone.AccountCircle,
                        contentDescription = "Account",
                        tint = StatusOnline,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickLaunchSection(
    serverState: ServerVisualState,
    isServerRunning: Boolean,
    isWideLayout: Boolean,
    watchTvFocusRequester: FocusRequester,
    onOmniTvClick: () -> Unit,
    onRunIPTVClick: () -> Unit,
    onWebTVClick: () -> Unit,
    onExitClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var confirmExitPending by remember { mutableStateOf(false) }

    LaunchedEffect(confirmExitPending) {
        if (confirmExitPending) {
            delay(3000L)
            confirmExitPending = false
        }
    }

    val watchTvSubtitle = when (serverState) {
        ServerVisualState.ONLINE -> "Channels, categories & TV guide"
        ServerVisualState.LOGIN_REQUIRED -> "Sign in required to stream"
        ServerVisualState.STOPPED -> "Start server to unlock"
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ActionTile(
            title = "Watch TV",
            subtitle = watchTvSubtitle,
            icon = Icons.TwoTone.AutoAwesome,
            enabled = isServerRunning,
            isPrimary = true,
            accentColor = if (serverState == ServerVisualState.LOGIN_REQUIRED) {
                StatusWarning
            } else {
                MaterialTheme.colorScheme.primary
            },
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onOmniTvClick()
            },
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(watchTvFocusRequester)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(if (isWideLayout) 12.dp else 10.dp)
        ) {
            ActionTile(
                title = "IPTV App",
                subtitle = null,
                icon = Icons.TwoTone.ResetTv,
                enabled = true,
                accentColor = MaterialTheme.colorScheme.onSurface,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onRunIPTVClick()
                },
                modifier = Modifier.weight(1f)
            )
            ActionTile(
                title = "Web TV",
                subtitle = null,
                icon = Icons.TwoTone.LiveTv,
                enabled = isServerRunning,
                accentColor = MaterialTheme.colorScheme.onSurface,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onWebTVClick()
                },
                modifier = Modifier.weight(1f)
            )
            ActionTile(
                title = if (confirmExitPending) "Confirm?" else "Exit",
                subtitle = null,
                icon = Icons.AutoMirrored.TwoTone.ExitToApp,
                enabled = true,
                accentColor = StatusDanger,
                isAlertArmed = confirmExitPending,
                onClick = {
                    if (confirmExitPending) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        confirmExitPending = false
                        onExitClick()
                    } else {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        confirmExitPending = true
                    }
                },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun ActionTile(
    title: String,
    subtitle: String?,
    icon: ImageVector,
    enabled: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isPrimary: Boolean = false,
    isAlertArmed: Boolean = false
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    val containerColor = when {
        isAlertArmed -> StatusDanger
        isFocused && enabled -> MaterialTheme.colorScheme.surfaceContainerHighest
        isPrimary && enabled -> accentColor.copy(alpha = 0.14f)
        else -> MaterialTheme.colorScheme.surfaceContainer
    }

    val borderStroke = when {
        isFocused && enabled -> BorderStroke(2.dp, FocusGold)
        isAlertArmed -> BorderStroke(1.5.dp, Color.White.copy(alpha = 0.7f))
        isPrimary && enabled -> BorderStroke(1.dp, accentColor.copy(alpha = 0.45f))
        else -> BorderStroke(1.dp, SubtleBorder)
    }

    val titleColor = if (isAlertArmed) Color.White else MaterialTheme.colorScheme.onSurface
    val subtitleColor = if (isAlertArmed) {
        Color.White.copy(alpha = 0.9f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        modifier = modifier.alpha(if (enabled) 1f else 0.42f),
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = borderStroke
    ) {
        if (isPrimary) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(26.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = titleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (subtitle != null) {
                        Text(
                            text = subtitle,
                            fontSize = 13.sp,
                            color = subtitleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isAlertArmed) Color.White else accentColor,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun CollapsibleConsole(
    outputText: String,
    isServerRunning: Boolean,
    defaultExpanded: Boolean,
    modifier: Modifier = Modifier
) {
    var expanded by remember(defaultExpanded) { mutableStateOf(defaultExpanded) }
    var copiedLogs by remember { mutableStateOf(false) }
    val scrollState = rememberScrollState()
    val coroutineScope = rememberCoroutineScope()
    val clipboard = LocalClipboard.current

    val toggleInteraction = remember { MutableInteractionSource() }
    val isToggleFocused by toggleInteraction.collectIsFocusedAsState()

    LaunchedEffect(outputText, expanded) {
        if (expanded) {
            scrollState.animateScrollTo(scrollState.maxValue)
        }
    }

    LaunchedEffect(copiedLogs) {
        if (copiedLogs) {
            delay(1500)
            copiedLogs = false
        }
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = TerminalBg,
        border = BorderStroke(
            width = if (isToggleFocused) 2.dp else 1.dp,
            color = if (isToggleFocused) FocusGold else SubtleBorder
        )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(TerminalHeaderBg)
                    .clickable(
                        interactionSource = toggleInteraction,
                        indication = LocalIndication.current
                    ) { expanded = !expanded }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.TwoTone.Code,
                        contentDescription = null,
                        tint = if (isServerRunning) StatusOnline else StatusOffline,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Console logs",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF94A3B8)
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (expanded) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable {
                                    coroutineScope.launch {
                                        clipboard.setClipEntry(
                                            ClipEntry(ClipData.newPlainText("Server Logs", outputText))
                                        )
                                        copiedLogs = true
                                    }
                                }
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = if (copiedLogs) Icons.TwoTone.Check else Icons.TwoTone.ContentCopy,
                                contentDescription = "Copy Logs",
                                tint = if (copiedLogs) StatusOnline else Color(0xFF94A3B8),
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }

                    Icon(
                        imageVector = if (expanded) Icons.TwoTone.KeyboardArrowUp else Icons.TwoTone.KeyboardArrowDown,
                        contentDescription = if (expanded) "Collapse Console" else "Expand Console",
                        tint = Color(0xFF94A3B8),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Text(
                    text = outputText,
                    color = Color(0xFFE2E8F0),
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .verticalScroll(scrollState)
                        .padding(12.dp)
                )
            }
        }
    }
}
