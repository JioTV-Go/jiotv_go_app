package com.skylake.skytv.jgorunner.ui.components

import android.content.Context
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun RedirectPopup(
    appIPTV: String?,
    appIPTVpkg: String?,
    isVisible: Boolean,
    countdownTime: Int,
    onUserCancel: () -> Unit,
    onTimeOut: () -> Unit,
    context: Context
) {
    if (appIPTV == null || appIPTVpkg == null) return

    val appIconBitmap = remember(appIPTVpkg) {
        runCatching {
            context.packageManager.getApplicationIcon(appIPTVpkg).toBitmap().asImageBitmap()
        }.getOrNull()
    }

    if (!isVisible) return

    val progress = remember { Animatable(1f) }
    var remainingSeconds by remember(countdownTime) { mutableIntStateOf(countdownTime) }
    val currentOnTimeOut by rememberUpdatedState(onTimeOut)
    val cancelFocus = remember { FocusRequester() }

    LaunchedEffect(countdownTime, appIPTVpkg) {
        remainingSeconds = countdownTime
        if (countdownTime <= 0) {
            currentOnTimeOut()
            return@LaunchedEffect
        }
        progress.snapTo(1f)
        launch {
            progress.animateTo(
                targetValue = 0f,
                animationSpec = tween(countdownTime * 1000, easing = LinearEasing)
            )
        }
        for (sec in countdownTime downTo 1) {
            remainingSeconds = sec
            delay(1000L)
        }
        remainingSeconds = 0
        currentOnTimeOut()
    }

    Dialog(
        onDismissRequest = onUserCancel,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = false
        )
    ) {
        LaunchedEffect(Unit) { runCatching { cancelFocus.requestFocus() } }

        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 4.dp,
            modifier = Modifier.widthIn(min = 290.dp, max = 360.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                // Top bento tile
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.size(56.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                appIconBitmap?.let { bmp ->
                                    Image(
                                        bitmap = bmp,
                                        contentDescription = appIPTV,
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                    )
                                }
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (appIPTV == "No IPTV") "No IPTV selected" else "Redirecting to",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (appIPTV == "No IPTV") "Pick an app in settings" else appIPTV,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "${remainingSeconds}s",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                LinearProgressIndicator(
                    progress = { progress.value },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(50)),
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    strokeCap = StrokeCap.Round
                )

                Spacer(Modifier.height(16.dp))

                Button(
                    onClick = onUserCancel,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .focusRequester(cancelFocus)
                ) {
                    Text("Dismiss", fontWeight = FontWeight.SemiBold)
                }

            }
        }
    }
}
