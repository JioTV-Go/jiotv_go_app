package com.skylake.skytv.jgorunner.ui.screens

import android.content.Context
import android.content.Intent
import android.util.Log
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.twotone.CheckCircle
import androidx.compose.material.icons.twotone.Close
import androidx.compose.material.icons.twotone.ErrorOutline
import androidx.compose.material.icons.twotone.Phone
import androidx.compose.material.icons.twotone.Pin
import androidx.compose.material.icons.twotone.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.skylake.skytv.jgorunner.R
import com.skylake.skytv.jgorunner.activities.MainActivity
import com.skylake.skytv.jgorunner.core.NetworkClientHolder
import com.skylake.skytv.jgorunner.core.ServerHealthRepository
import com.skylake.skytv.jgorunner.core.ServerHealthState
import com.skylake.skytv.jgorunner.data.SkySharedPref
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

private const val TAGs = "LoginScreenPop"
private const val LOCAL_HOST = "127.0.0.1"
private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
private val customFontFamily = FontFamily(Font(R.font.chakrapetch_bold))

private val FocusGold = Color(0xFFFFD700)
private val StatusOnline = Color(0xFF22C55E)
private val StatusWarning = Color(0xFFF59E0B)
private val StatusDanger = Color(0xFFEF4444)
private val StatusOffline = Color(0xFF64748B)

private data class FeedbackBanner(
    val message: String,
    val isError: Boolean = false
)

private sealed class ApiResult {
    data class Success(val body: String) : ApiResult()
    data class Error(val message: String) : ApiResult()
}

@Composable
fun LoginScreenPop(
    showDialog: Boolean,
    onDismissRequest: () -> Unit,
    context: Context,
    onLoginSuccess: (() -> Unit)? = null
) {
    if (!showDialog) return

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
            tonalElevation = 6.dp,
            modifier = Modifier
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .widthIn(min = 320.dp, max = 480.dp)
                .fillMaxWidth()
                .wrapContentHeight()
        ) {
            LoginDialogContent(
                context = context,
                onDismissRequest = onDismissRequest,
                onLoginSuccess = onLoginSuccess
            )
        }
    }
}

@Composable
private fun LoginDialogContent(
    context: Context,
    onDismissRequest: () -> Unit,
    onLoginSuccess: (() -> Unit)?
) {
    val preferenceManager = remember(context) { SkySharedPref.getInstance(context) }
    val port = remember(preferenceManager) { preferenceManager.myPrefs.jtvGoServerPort }
    val isHttps = remember(preferenceManager) { preferenceManager.myPrefs.isHTTPS }
    val baseUrl = remember(port, isHttps) {
        "${if (isHttps) "https" else "http"}://$LOCAL_HOST:$port"
    }

    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    val healthState by ServerHealthRepository.healthState.collectAsState()
    val isServerReachable = healthState is ServerHealthState.RunningAndAuthenticated ||
            healthState is ServerHealthState.RunningLoginRequired
    val isCheckingHealth = healthState is ServerHealthState.Checking ||
            healthState is ServerHealthState.Idle

    var phoneNumber by remember { mutableStateOf("") }
    var otpCode by remember { mutableStateOf("") }

    var isSendingOtp by remember { mutableStateOf(false) }
    var isVerifyingOtp by remember { mutableStateOf(false) }
    var resendCooldown by remember { mutableIntStateOf(0) }
    var feedback by remember { mutableStateOf<FeedbackBanner?>(null) }

    val canSendOtp = !isSendingOtp && !isVerifyingOtp && resendCooldown == 0
    val canVerifyOtp = !isVerifyingOtp && !isSendingOtp

    val badgeFocus = remember { FocusRequester() }
    val closeFocus = remember { FocusRequester() }
    val phoneFocus = remember { FocusRequester() }
    val sendOtpFocus = remember { FocusRequester() }
    val otpFocus = remember { FocusRequester() }
    val verifyOtpFocus = remember { FocusRequester() }
    val cancelFocus = remember { FocusRequester() }

    val refreshServerHealth: () -> Unit = {
        if (ServerHealthRepository.healthState.value !is ServerHealthState.Checking) {
            scope.launch {
                ServerHealthRepository.checkServerHealth(
                    port = port,
                    isHTTPS = isHttps,
                    maxAttempts = 2
                )
            }
        }
    }

    LaunchedEffect(Unit) {
        refreshServerHealth()
        delay(120)
        runCatching { phoneFocus.requestFocus() }
    }

    LaunchedEffect(resendCooldown > 0) {
        while (resendCooldown > 0) {
            delay(1000L)
            resendCooldown--
        }
    }

    val submitSendOtp: () -> Unit = submitSendOtp@{
        if (phoneNumber.length != 10) {
            feedback = FeedbackBanner("Enter a valid 10-digit jio number", isError = true)
            return@submitSendOtp
        }
        if (isSendingOtp) return@submitSendOtp

        isSendingOtp = true
        feedback = null
        keyboardController?.hide()

        scope.launch {
            when (val result = postSendOtp(baseUrl, phoneNumber)) {
                is ApiResult.Success -> {
                    val sentOk = result.body.contains("true", ignoreCase = true) ||
                            result.body.contains("success", ignoreCase = true) ||
                            result.body.isBlank()
                    if (sentOk) {
                        resendCooldown = 30
                        feedback = FeedbackBanner("OTP sent to +91 $phoneNumber. Enter it below.")
                        Toast.makeText(context, "OTP sent successfully", Toast.LENGTH_SHORT).show()
                        runCatching { otpFocus.requestFocus() }
                    } else {
                        feedback = FeedbackBanner(
                            extractErrorMessage(result.body, "Could not send OTP"),
                            isError = true
                        )
                    }
                }
                is ApiResult.Error -> {
                    feedback = FeedbackBanner(result.message, isError = true)
                }
            }
            isSendingOtp = false
        }
    }

    val submitVerifyOtp: () -> Unit = submitVerifyOtp@{
        if (phoneNumber.length != 10) {
            feedback = FeedbackBanner("Enter your 10-digit jio number first", isError = true)
            return@submitVerifyOtp
        }
        if (otpCode.length < 4) {
            feedback = FeedbackBanner("Enter the OTP to verify", isError = true)
            return@submitVerifyOtp
        }
        if (isVerifyingOtp) return@submitVerifyOtp

        isVerifyingOtp = true
        feedback = null
        keyboardController?.hide()
        focusManager.clearFocus()

        scope.launch {
            when (val result = postVerifyOtp(baseUrl, phoneNumber, otpCode)) {
                is ApiResult.Success -> {
                    val isVerified = runCatching {
                        val json = JSONObject(result.body)
                        json.optString("status").equals("success", ignoreCase = true)
                    }.getOrDefault(false)

                    if (isVerified) {
                        Toast.makeText(context, "OTP verified successfully", Toast.LENGTH_SHORT).show()
                        ServerHealthRepository.checkServerHealth(
                            port = port,
                            isHTTPS = isHttps,
                            maxAttempts = 2
                        )
                        if (onLoginSuccess != null) {
                            onLoginSuccess()
                        } else {
                            val intent = Intent(context, MainActivity::class.java).apply {
                                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                            }
                            context.startActivity(intent)
                        }
                        onDismissRequest()
                    } else {
                        feedback = FeedbackBanner(
                            extractErrorMessage(result.body, "Invalid or expired OTP."),
                            isError = true
                        )
                    }
                }
                is ApiResult.Error -> {
                    feedback = FeedbackBanner(result.message, isError = true)
                }
            }
            isVerifyingOtp = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Sign In",
                    fontSize = 22.sp,
                    fontFamily = customFontFamily,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(6.dp))
                ServerStatusBadge(
                    healthState = healthState,
                    onClick = refreshServerHealth,
                    modifier = Modifier
                        .focusRequester(badgeFocus)
                        .focusProperties {
                            down = phoneFocus
                            right = closeFocus
                        }
                )
            }

            FocusableCloseIconButton(
                onClick = onDismissRequest,
                modifier = Modifier
                    .focusRequester(closeFocus)
                    .focusProperties {
                        down = phoneFocus
                        left = badgeFocus
                    }
            )
        }


        AnimatedVisibility(visible = feedback != null) {
            feedback?.let { banner ->
                val accent = if (banner.isError) StatusDanger else StatusOnline
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = accent.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (banner.isError) Icons.TwoTone.ErrorOutline else Icons.TwoTone.CheckCircle,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = banner.message,
                            color = MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }


        AnimatedVisibility(visible = !isServerReachable && !isCheckingHealth) {
            val retryInteraction = remember { MutableInteractionSource() }
            val isRetryFocused by retryInteraction.collectIsFocusedAsState()

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = StatusDanger.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, StatusDanger.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Server check offline · requests may fail",
                        color = StatusDanger,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = refreshServerHealth,
                        interactionSource = retryInteraction,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        border = if (isRetryFocused) BorderStroke(1.5.dp, FocusGold) else null
                    ) {
                        Icon(Icons.TwoTone.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Retry", fontSize = 12.sp)
                    }
                }
            }
        }


        OutlinedTextField(
            value = phoneNumber,
            onValueChange = { input ->
                val digits = input.filter { it.isDigit() }.take(10)
                if (digits != phoneNumber) {
                    phoneNumber = digits
                    feedback = null
                }
            },
            label = { Text("Mobile Number") },
            placeholder = { Text("10-digit number") },
            prefix = { Text("+91 ", fontWeight = FontWeight.SemiBold) },
            leadingIcon = { Icon(Icons.TwoTone.Phone, contentDescription = null) },
            supportingText = { Text("${phoneNumber.length}/10 digits") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = FocusGold,
                focusedLabelColor = FocusGold
            ),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Next
            ),
            keyboardActions = KeyboardActions(
                onNext = {
                    keyboardController?.hide()
                    runCatching {
                        if (canSendOtp) sendOtpFocus.requestFocus() else otpFocus.requestFocus()
                    }
                }
            ),
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(phoneFocus)
                .focusProperties {
                    up = badgeFocus
                    down = if (canSendOtp) sendOtpFocus else otpFocus
                }
        )

        FocusablePrimaryButton(
            text = when {
                isSendingOtp -> "Sending..."
                resendCooldown > 0 -> "Send OTP (${resendCooldown}s)"
                else -> "Send OTP"
            },
            isLoading = isSendingOtp,
            enabled = canSendOtp,
            onClick = submitSendOtp,
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(sendOtpFocus)
                .focusProperties {
                    up = phoneFocus
                    down = otpFocus
                }
        )


        OutlinedTextField(
            value = otpCode,
            onValueChange = { input ->
                val digits = input.filter { it.isDigit() }.take(6)
                if (digits != otpCode) {
                    otpCode = digits
                    feedback = null
                }
            },
            label = { Text("OTP Code") },
            placeholder = { Text("Enter OTP") },
            leadingIcon = { Icon(Icons.TwoTone.Pin, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = FocusGold,
                focusedLabelColor = FocusGold
            ),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.NumberPassword,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(
                onDone = {
                    keyboardController?.hide()
                    runCatching {
                        if (canVerifyOtp) verifyOtpFocus.requestFocus() else cancelFocus.requestFocus()
                    }
                }
            ),
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(otpFocus)
                .focusProperties {
                    up = if (canSendOtp) sendOtpFocus else phoneFocus
                    down = if (canVerifyOtp) verifyOtpFocus else cancelFocus
                }
        )

        FocusablePrimaryButton(
            text = "Verify OTP",
            isLoading = isVerifyingOtp,
            enabled = canVerifyOtp,
            containerColor = StatusOnline,
            contentColor = Color.Black,
            onClick = submitVerifyOtp,
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(verifyOtpFocus)
                .focusProperties {
                    up = otpFocus
                    down = cancelFocus
                }
        )

        FocusableOutlinedButton(
            text = "Close",
            enabled = !isVerifyingOtp,
            onClick = onDismissRequest,
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(cancelFocus)
                .focusProperties {
                    up = if (canVerifyOtp) verifyOtpFocus else otpFocus
                }
        )
    }
}

@Composable
private fun FocusableCloseIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val isFocused by interaction.collectIsFocusedAsState()

    IconButton(
        onClick = onClick,
        interactionSource = interaction,
        modifier = modifier
            .clip(CircleShape)
            .border(
                width = if (isFocused) 1.5.dp else 0.dp,
                color = if (isFocused) FocusGold else Color.Transparent,
                shape = CircleShape
            )
    ) {
        Icon(
            imageVector = Icons.TwoTone.Close,
            contentDescription = "Close",
            tint = if (isFocused) FocusGold else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ServerStatusBadge(
    healthState: ServerHealthState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (label, color, pulse) = when (healthState) {
        is ServerHealthState.RunningAndAuthenticated -> Triple("SERVER ONLINE · LOGGED IN", StatusOnline, true)
        is ServerHealthState.RunningLoginRequired -> Triple("SERVER ONLINE · LOGIN NEEDED", StatusWarning, true)
        is ServerHealthState.Checking, ServerHealthState.Idle -> Triple("CHECKING SERVER...", StatusOffline, true)
        is ServerHealthState.Down -> Triple("SERVER OFFLINE", StatusDanger, false)
    }

    val interaction = remember { MutableInteractionSource() }
    val isFocused by interaction.collectIsFocusedAsState()

    val dotAlpha = if (pulse) {
        val transition = rememberInfiniteTransition(label = "badgePulse")
        val anim by transition.animateFloat(
            initialValue = 0.4f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(850, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "alpha"
        )
        anim
    } else 1f

    Surface(
        onClick = onClick,
        interactionSource = interaction,
        shape = RoundedCornerShape(999.dp),
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(
            width = if (isFocused) 1.5.dp else 1.dp,
            color = if (isFocused) FocusGold else color.copy(alpha = 0.45f)
        ),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = dotAlpha))
            )
            Text(
                text = label,
                color = color,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun FocusablePrimaryButton(
    text: String,
    isLoading: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = MaterialTheme.colorScheme.onPrimary
) {
    val interaction = remember { MutableInteractionSource() }
    val isFocused by interaction.collectIsFocusedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isFocused && enabled) 1.02f else 1f,
        animationSpec = spring(dampingRatio = 0.72f),
        label = "btnScale"
    )

    Button(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interaction,
        shape = RoundedCornerShape(12.dp),
        border = if (isFocused) BorderStroke(2.dp, FocusGold) else null,
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor
        ),
        modifier = modifier
            .height(48.dp)
            .scale(scale)
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = contentColor
            )
        } else {
            Text(
                text = text,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )
        }
    }
}

@Composable
private fun FocusableOutlinedButton(
    text: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val isFocused by interaction.collectIsFocusedAsState()

    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interaction,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(
            width = if (isFocused) 2.dp else 1.dp,
            color = if (isFocused) FocusGold else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier.height(42.dp)
    ) {
        Text(
            text = text,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

private suspend fun postSendOtp(baseUrl: String, phoneNumber: String): ApiResult =
    withContext(Dispatchers.IO) {
        try {
            val payload = JSONObject().put("number", "+91$phoneNumber").toString()
            val request = Request.Builder()
                .url("$baseUrl/login/sendOTP")
                .post(payload.toRequestBody(JSON_MEDIA_TYPE))
                .build()

            NetworkClientHolder.unsafeOkHttpClient.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (response.isSuccessful) {
                    ApiResult.Success(body)
                } else {
                    ApiResult.Error(extractErrorMessage(body, "Failed to send OTP (HTTP ${response.code})"))
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error sending OTP", e)
            ApiResult.Error(e.message ?: "Network error while sending OTP")
        }
    }

private suspend fun postVerifyOtp(baseUrl: String, phoneNumber: String, otpCode: String): ApiResult =
    withContext(Dispatchers.IO) {
        try {
            val payload = JSONObject()
                .put("number", "+91$phoneNumber")
                .put("otp", otpCode)
                .toString()

            val request = Request.Builder()
                .url("$baseUrl/login/verifyOTP")
                .post(payload.toRequestBody(JSON_MEDIA_TYPE))
                .build()

            NetworkClientHolder.unsafeOkHttpClient.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (response.isSuccessful) {
                    ApiResult.Success(body)
                } else {
                    ApiResult.Error(extractErrorMessage(body, "Failed to verify OTP (HTTP ${response.code})"))
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error verifying OTP", e)
            ApiResult.Error(e.message ?: "Network error while verifying OTP")
        }
    }

private fun extractErrorMessage(body: String, fallback: String): String {
    if (body.isBlank()) return fallback
    return runCatching {
        val json = JSONObject(body)
        json.optString("message")
            .ifBlank { json.optString("error") }
            .ifBlank { fallback }
    }.getOrDefault(fallback)
}
