package com.skylake.skytv.jgorunner.ui.components

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.annotation.OptIn
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.launch
import com.skylake.skytv.jgorunner.activities.MainActivity
import com.skylake.skytv.jgorunner.data.SkySharedPref
import com.skylake.skytv.jgorunner.ui.screens.OmniServer

enum class SettingsCategoryTab(val label: String, val icon: ImageVector) {
    PLAYBACK("Playback", Icons.Default.PlayCircle),
    UI_CONTROLS("UI & Controls", Icons.Default.Tune),
    OTHER_SYSTEM("System", Icons.Default.Settings)
}

@OptIn(UnstableApi::class)
@Composable
fun OmniPlayerSettingsDialog(
    prefManager: SkySharedPref,
    availableServers: List<OmniServer>,
    currentServer: OmniServer,
    availableCategories: List<String> = emptyList(),
    onServerSelected: (OmniServer) -> Unit,
    onDismiss: () -> Unit,
    onSettingsChanged: () -> Unit,
    onShowAppLogs: () -> Unit
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val isPortrait = configuration.orientation == Configuration.ORIENTATION_PORTRAIT

    var selectedTab by remember { mutableStateOf(SettingsCategoryTab.PLAYBACK) }

    // State holders for preference values so UI updates in real-time
    var currentQualityMaxHeight by remember { mutableIntStateOf(prefManager.myPrefs.omniQualityMaxHeight) }
    var currentAudioLanguage by remember { mutableStateOf(prefManager.myPrefs.omniPreferredAudioLanguage ?: "Auto") }
    var currentAspectRatioMode by remember(prefManager.myPrefs.omniAspectRatioMode) {
        mutableIntStateOf(prefManager.myPrefs.omniAspectRatioMode)
    }
    var currentAutoOpenServer by remember {
        val saved = prefManager.myPrefs.omniAutoOpenServer
        mutableStateOf(if (saved?.equals("Favorites", ignoreCase = true) == true || saved == "favorite://omni") "Favorites" else "JioTV Go")
    }
    var currentGridColumnCount by remember { mutableIntStateOf(prefManager.myPrefs.omniGridColumnCount) }
    var currentGridRowCount by remember { mutableIntStateOf(prefManager.myPrefs.omniHorizontalGridRowCount) }
    var currentCategoryOrderJson by remember { mutableStateOf(prefManager.myPrefs.omniHorizontalCategoryOrder) }
    var horizontalGridEnabled by remember { mutableStateOf(prefManager.myPrefs.omniUseHorizontalGrid) }
    var autoFirstChecked by remember { mutableStateOf(prefManager.myPrefs.omniAutoplayFirstChannel) }
    var autoLastChecked by remember { mutableStateOf(prefManager.myPrefs.omniAutoplayLastChannel) }

    // Dialog state controllers for sub-pickers
    var showQualityPicker by remember { mutableStateOf(false) }
    var showAudioLangPicker by remember { mutableStateOf(false) }
    var showAspectRatioPicker by remember { mutableStateOf(false) }
    var showGridColumnPicker by remember { mutableStateOf(false) }
    var showGridRowPicker by remember { mutableStateOf(false) }
    var showRearrangeCategoriesDialog by remember { mutableStateOf(false) }
    var showAutoOpenServerPicker by remember { mutableStateOf(false) }

    val aspectRatioOptions = remember {
        listOf(
            "Fit" to AspectRatioFrameLayout.RESIZE_MODE_FIT,
            "Fill" to AspectRatioFrameLayout.RESIZE_MODE_FILL,
            "Zoom" to AspectRatioFrameLayout.RESIZE_MODE_ZOOM,
            "Fixed Width" to AspectRatioFrameLayout.RESIZE_MODE_FIXED_WIDTH,
            "Fixed Height" to AspectRatioFrameLayout.RESIZE_MODE_FIXED_HEIGHT
        )
    }

    val qualityOptions = remember {
        listOf(
            "Auto" to 0,
            "1080p" to 1080,
            "720p" to 720,
            "480p" to 480,
            "360p" to 360,
            "240p" to 240,
            "144p" to 144
        )
    }

    val audioLanguageOptions = remember {
        listOf(
            "Auto",
            "English",
            "Hindi",
            "Tamil",
            "Telugu",
            "Bengali",
            "Malayalam",
            "Kannada",
            "Marathi",
            "Gujarati",
            "Punjabi",
            "Bhojpuri",
            "Urdu",
            "Odia",
            "Assamese"
        )
    }

    val columnOptions = remember {
        buildList {
            add("Auto" to 0)
            (2..12).forEach { add("$it Columns" to it) }
        }
    }

    val rowOptions = remember {
        listOf(
            "1 Row" to 1,
            "2 Rows" to 2,
            "3 Rows" to 3,
            "4 Rows" to 4
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color.Transparent,
            modifier = Modifier
                .fillMaxWidth(if (isPortrait) 0.95f else 0.92f)
                .fillMaxHeight(if (isPortrait) 0.88f else 0.85f)
                .padding(vertical = if (isPortrait) 8.dp else 12.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF1B1D22).copy(alpha = 0.98f),
                                Color(0xFF101216).copy(alpha = 0.98f)
                            )
                        )
                    )
                    .border(1.dp, Color.Cyan.copy(alpha = 0.30f), RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    if (isPortrait) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp, bottom = 0.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(36.dp)
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(Color.Cyan.copy(alpha = 0.4f))
                            )
                        }
                    }

                    // Header Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                start = if (isPortrait) 16.dp else 20.dp,
                                end = 12.dp,
                                top = if (isPortrait) 8.dp else 16.dp,
                                bottom = 10.dp
                            ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = "Player Settings",
                            tint = Color.Cyan,
                            modifier = Modifier.size(26.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Player Settings",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = if (isPortrait) 16.sp else 18.sp,
                                letterSpacing = 0.5.sp
                            )
                            Text(
                                text = "Changes apply immediately",
                                color = Color.Cyan.copy(alpha = 0.75f),
                                fontSize = 11.sp
                            )
                        }

                        var isCloseFocused by remember { mutableStateOf(false) }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(36.dp)
                                .onFocusChanged { isCloseFocused = it.isFocused }
                                .background(
                                    if (isCloseFocused) Color.Red.copy(alpha = 0.25f) else Color.Transparent,
                                    CircleShape
                                )
                                .border(
                                    1.dp,
                                    if (isCloseFocused) Color.Red else Color.Transparent,
                                    CircleShape
                                )
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = Color.Cyan.copy(alpha = 0.2f),
                        thickness = 1.dp
                    )

                    // Category Tabs Navigation Bar
                    if (isPortrait) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SettingsCategoryTab.entries.forEach { tab ->
                                val isSelected = selectedTab == tab
                                var isTabFocused by remember { mutableStateOf(false) }

                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = when {
                                        isSelected -> Color.Cyan.copy(alpha = 0.25f)
                                        isTabFocused -> Color.Cyan.copy(alpha = 0.12f)
                                        else -> Color.White.copy(alpha = 0.05f)
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        when {
                                            isSelected -> Color.Cyan
                                            isTabFocused -> Color.Cyan.copy(alpha = 0.6f)
                                            else -> Color.Transparent
                                        }
                                    ),
                                    modifier = Modifier
                                        .onFocusChanged { isTabFocused = it.isFocused }
                                        .clickable { selectedTab = tab }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = tab.icon,
                                            contentDescription = tab.label,
                                            tint = if (isSelected || isTabFocused) Color.Cyan else Color.White.copy(alpha = 0.7f),
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = tab.label,
                                            color = if (isSelected || isTabFocused) Color.White else Color.White.copy(alpha = 0.7f),
                                            fontSize = 13.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SettingsCategoryTab.entries.forEach { tab ->
                                val isSelected = selectedTab == tab
                                var isTabFocused by remember { mutableStateOf(false) }

                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = when {
                                        isSelected -> Color.Cyan.copy(alpha = 0.25f)
                                        isTabFocused -> Color.Cyan.copy(alpha = 0.12f)
                                        else -> Color.White.copy(alpha = 0.05f)
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        when {
                                            isSelected -> Color.Cyan
                                            isTabFocused -> Color.Cyan.copy(alpha = 0.6f)
                                            else -> Color.Transparent
                                        }
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .onFocusChanged { isTabFocused = it.isFocused }
                                        .clickable { selectedTab = tab }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 10.dp, horizontal = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = tab.icon,
                                            contentDescription = tab.label,
                                            tint = if (isSelected || isTabFocused) Color.Cyan else Color.White.copy(alpha = 0.7f),
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = tab.label,
                                            color = if (isSelected || isTabFocused) Color.White else Color.White.copy(alpha = 0.7f),
                                            fontSize = 13.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = Color.White.copy(alpha = 0.08f),
                        thickness = 1.dp
                    )

                    // Tab Content List
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        when (selectedTab) {
                            SettingsCategoryTab.PLAYBACK -> {
                                item {
                                    var checked by remember(prefManager.myPrefs.freeJioCatchup) {
                                        mutableStateOf(prefManager.myPrefs.freeJioCatchup)
                                    }
                                    PlayerSettingsToggleItem(
                                        title = "Catchup Mode",
                                        subtitle = "Open catchup guide when selecting a channel",
                                        icon = Icons.Default.History,
                                        checked = checked,
                                        onCheckedChange = {
                                            checked = it
                                            prefManager.myPrefs.freeJioCatchup = it
                                            prefManager.savePreferences()
                                            onSettingsChanged()
                                        }
                                    )
                                }
                                item {
                                    val qualityLabel = qualityOptions.firstOrNull { it.second == currentQualityMaxHeight }?.first ?: "Auto"

                                    PlayerSettingsRowItem(
                                        title = "Max Video Quality",
                                        subtitle = "Current: $qualityLabel",
                                        icon = Icons.Default.HighQuality,
                                        onClick = { showQualityPicker = true }
                                    )
                                }
                                item {
                                    PlayerSettingsRowItem(
                                        title = "Audio Language",
                                        subtitle = "Preferred: $currentAudioLanguage",
                                        icon = Icons.Default.Language,
                                        onClick = { showAudioLangPicker = true }
                                    )
                                }
                                item {
                                    val aspectRatioLabel = aspectRatioOptions
                                        .firstOrNull { it.second == currentAspectRatioMode }?.first ?: "Fit"

                                    PlayerSettingsRowItem(
                                        title = "Aspect Ratio",
                                        subtitle = "Current: $aspectRatioLabel",
                                        icon = Icons.Default.AspectRatio,
                                        onClick = { showAspectRatioPicker = true }
                                    )
                                }
                                item {
                                    PlayerSettingsRowItem(
                                        title = "Default Server",
                                        subtitle = "Opens on launch: $currentAutoOpenServer",
                                        icon = Icons.Default.Dns,
                                        onClick = { showAutoOpenServerPicker = true }
                                    )
                                }
                                item {
                                    PlayerSettingsToggleItem(
                                        title = "Autoplay First Channel",
                                        subtitle = "Play the first channel on launch",
                                        icon = Icons.Default.PlayArrow,
                                        checked = autoFirstChecked,
                                        onCheckedChange = { isChecked ->
                                            autoFirstChecked = isChecked
                                            prefManager.myPrefs.omniAutoplayFirstChannel = isChecked
                                            if (isChecked) {
                                                autoLastChecked = false
                                                prefManager.myPrefs.omniAutoplayLastChannel = false
                                            }
                                            prefManager.savePreferences()
                                            onSettingsChanged()
                                        }
                                    )
                                }
                                item {
                                    PlayerSettingsToggleItem(
                                        title = "Resume Last Channel",
                                        subtitle = "Play the last watched channel on launch",
                                        icon = Icons.Default.History,
                                        checked = autoLastChecked,
                                        onCheckedChange = { isChecked ->
                                            autoLastChecked = isChecked
                                            prefManager.myPrefs.omniAutoplayLastChannel = isChecked
                                            if (isChecked) {
                                                autoFirstChecked = false
                                                prefManager.myPrefs.omniAutoplayFirstChannel = false
                                            }
                                            prefManager.savePreferences()
                                            onSettingsChanged()
                                        }
                                    )
                                }
                                item {
                                    var checked by remember(prefManager.myPrefs.enablePip) {
                                        mutableStateOf(prefManager.myPrefs.enablePip)
                                    }
                                    PlayerSettingsToggleItem(
                                        title = "Picture-in-Picture",
                                        subtitle = "Minimize to PiP when leaving the player",
                                        icon = Icons.Default.PictureInPictureAlt,
                                        checked = checked,
                                        onCheckedChange = {
                                            checked = it
                                            prefManager.myPrefs.enablePip = it
                                            prefManager.savePreferences()
                                            onSettingsChanged()
                                        }
                                    )
                                }
                                item {
                                    var checked by remember(prefManager.myPrefs.omniBackgroundAudioPlay) {
                                        mutableStateOf(prefManager.myPrefs.omniBackgroundAudioPlay)
                                    }
                                    PlayerSettingsToggleItem(
                                        title = "Background Audio Play",
                                        subtitle = "Keep audio playing when minimized or screen is off (PiP unaffected)",
                                        icon = Icons.Default.Headphones,
                                        checked = checked,
                                        onCheckedChange = {
                                            checked = it
                                            prefManager.myPrefs.omniBackgroundAudioPlay = it
                                            prefManager.savePreferences()
                                            onSettingsChanged()
                                        }
                                    )
                                }
                            }

                            SettingsCategoryTab.UI_CONTROLS -> {
                                item {
                                    PlayerSettingsToggleItem(
                                        title = "Horizontal Category Rows",
                                        subtitle = "Group channels into horizontal rows",
                                        icon = Icons.Default.ViewStream,
                                        checked = horizontalGridEnabled,
                                        onCheckedChange = {
                                            horizontalGridEnabled = it
                                            prefManager.myPrefs.omniUseHorizontalGrid = it
                                            prefManager.savePreferences()
                                            onSettingsChanged()
                                        }
                                    )
                                }
                                if (horizontalGridEnabled) {
                                    item {
                                        val rowLabel = "$currentGridRowCount Row${if (currentGridRowCount > 1) "s" else ""}"
                                        PlayerSettingsRowItem(
                                            title = "Rows per Category",
                                            subtitle = "Current: $rowLabel",
                                            icon = Icons.Default.TableRows,
                                            onClick = { showGridRowPicker = true }
                                        )
                                    }
                                    item {
                                        val hasCustomOrder = !currentCategoryOrderJson.isNullOrBlank() && currentCategoryOrderJson != "[]"
                                        PlayerSettingsRowItem(
                                            title = "Category Order",
                                            subtitle = if (hasCustomOrder) "Custom order active" else "Default order",
                                            icon = Icons.Default.SwapVert,
                                            onClick = { showRearrangeCategoriesDialog = true }
                                        )
                                    }
                                } else {
                                    item {
                                        val colLabel = if (currentGridColumnCount <= 0) "Auto" else "$currentGridColumnCount Columns"

                                        PlayerSettingsRowItem(
                                            title = "Grid Columns",
                                            subtitle = "Current: $colLabel",
                                            icon = Icons.Default.ViewModule,
                                            onClick = { showGridColumnPicker = true }
                                        )
                                    }
                                }
                                item {
                                    var checked by remember(prefManager.myPrefs.omniEnableSwipeGestures) {
                                        mutableStateOf(prefManager.myPrefs.omniEnableSwipeGestures)
                                    }
                                    PlayerSettingsToggleItem(
                                        title = "Swipe Gestures",
                                        subtitle = "Swipe vertically for volume and brightness",
                                        icon = Icons.Default.Swipe,
                                        checked = checked,
                                        onCheckedChange = {
                                            checked = it
                                            prefManager.myPrefs.omniEnableSwipeGestures = it
                                            prefManager.savePreferences()
                                            onSettingsChanged()
                                        }
                                    )
                                }
                                item {
                                    var checked by remember(prefManager.myPrefs.omniEnableDoubleTapSeek) {
                                        mutableStateOf(prefManager.myPrefs.omniEnableDoubleTapSeek)
                                    }
                                    PlayerSettingsToggleItem(
                                        title = "Double-Tap Seek",
                                        subtitle = "Double-tap left or right to seek catch-up video",
                                        icon = Icons.Default.FastForward,
                                        checked = checked,
                                        onCheckedChange = {
                                            checked = it
                                            prefManager.myPrefs.omniEnableDoubleTapSeek = it
                                            prefManager.savePreferences()
                                            onSettingsChanged()
                                        }
                                    )
                                }
                                item {
                                    var checked by remember(prefManager.myPrefs.omniAnimationEnabled) {
                                        mutableStateOf(prefManager.myPrefs.omniAnimationEnabled)
                                    }
                                    PlayerSettingsToggleItem(
                                        title = "UI Animations",
                                        subtitle = "Enable transition and layout animations",
                                        icon = Icons.Default.Animation,
                                        checked = checked,
                                        onCheckedChange = {
                                            checked = it
                                            prefManager.myPrefs.omniAnimationEnabled = it
                                            prefManager.savePreferences()
                                            onSettingsChanged()
                                        }
                                    )
                                }
                                item {
                                    var checked by remember(prefManager.myPrefs.omniEnableSidebarDpad) {
                                        mutableStateOf(prefManager.myPrefs.omniEnableSidebarDpad)
                                    }
                                    PlayerSettingsToggleItem(
                                        title = "D-Pad Sidebar",
                                        subtitle = "Press Left on edge channels to open categories",
                                        icon = Icons.Default.VerticalSplit,
                                        checked = checked,
                                        onCheckedChange = {
                                            checked = it
                                            prefManager.myPrefs.omniEnableSidebarDpad = it
                                            prefManager.savePreferences()
                                            onSettingsChanged()
                                        }
                                    )
                                }
                                item {
                                    var checked by remember(prefManager.myPrefs.omniDirectExit) {
                                        mutableStateOf(prefManager.myPrefs.omniDirectExit)
                                    }
                                    PlayerSettingsToggleItem(
                                        title = "Direct Exit",
                                        subtitle = "Prompt to exit app when pressing Back",
                                        icon = Icons.AutoMirrored.Filled.ExitToApp,
                                        checked = checked,
                                        onCheckedChange = {
                                            checked = it
                                            prefManager.myPrefs.omniDirectExit = it
                                            prefManager.savePreferences()
                                            onSettingsChanged()
                                        }
                                    )
                                }
                                item {
                                    var checked by remember(prefManager.myPrefs.omniUseOfficialLogos) {
                                        mutableStateOf(prefManager.myPrefs.omniUseOfficialLogos)
                                    }
                                    PlayerSettingsToggleItem(
                                        title = "Official Server Logos",
                                        subtitle = "Use official Jio CDN logos with local fallback",
                                        icon = Icons.Default.Image,
                                        checked = checked,
                                        onCheckedChange = {
                                            checked = it
                                            prefManager.myPrefs.omniUseOfficialLogos = it
                                            prefManager.savePreferences()
                                            onSettingsChanged()
                                        }
                                    )
                                }
                            }

                            SettingsCategoryTab.OTHER_SYSTEM -> {
                                item {
                                    var checked by remember(prefManager.myPrefs.omniAutoStartAppOnBoot) {
                                        mutableStateOf(prefManager.myPrefs.omniAutoStartAppOnBoot)
                                    }
                                    PlayerSettingsToggleItem(
                                        title = "Launch on Boot",
                                        subtitle = "Start app automatically when device boots",
                                        icon = Icons.Default.PowerSettingsNew,
                                        checked = checked,
                                        onCheckedChange = {
                                            checked = it
                                            prefManager.myPrefs.omniAutoStartAppOnBoot = it
                                            prefManager.savePreferences()
                                            onSettingsChanged()
                                        }
                                    )
                                }
                                item {
                                    PlayerSettingsRowItem(
                                        title = "App Logs",
                                        subtitle = "View or copy diagnostic logs",
                                        icon = Icons.Default.BugReport,
                                        onClick = {
                                            onDismiss()
                                            onShowAppLogs()
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Sub-dialog: Video Quality Picker
    if (showQualityPicker) {
        val currentH = currentQualityMaxHeight
        val currentLabel = qualityOptions.firstOrNull { it.second == currentH }?.first ?: "Auto"

        OmniFilterDialog(
            title = "Max Video Quality",
            options = qualityOptions.map { it.first },
            selectedOptions = setOf(currentLabel),
            singleSelect = true,
            onDismiss = { showQualityPicker = false },
            onConfirm = { selection ->
                val chosenLabel = selection.firstOrNull() ?: "Auto"
                val chosenHeight = qualityOptions.firstOrNull { it.first == chosenLabel }?.second ?: 0
                prefManager.myPrefs.omniQualityMaxHeight = chosenHeight
                currentQualityMaxHeight = chosenHeight
                prefManager.savePreferences()
                onSettingsChanged()
                showQualityPicker = false
            }
        )
    }

    // Sub-dialog: Aspect Ratio Picker
    if (showAspectRatioPicker) {
        val currentLabel = aspectRatioOptions
            .firstOrNull { it.second == currentAspectRatioMode }?.first ?: "Fit"

        OmniFilterDialog(
            title = "Aspect Ratio",
            options = aspectRatioOptions.map { it.first },
            selectedOptions = setOf(currentLabel),
            singleSelect = true,
            onDismiss = { showAspectRatioPicker = false },
            onConfirm = { selection ->
                val chosenLabel = selection.firstOrNull() ?: "Fit"
                val chosenMode = aspectRatioOptions
                    .firstOrNull { it.first == chosenLabel }?.second
                    ?: AspectRatioFrameLayout.RESIZE_MODE_FIT
                prefManager.myPrefs.omniAspectRatioMode = chosenMode
                currentAspectRatioMode = chosenMode
                prefManager.savePreferences()
                onSettingsChanged()
                showAspectRatioPicker = false
            }
        )
    }

    // Sub-dialog: Preferred Audio Language Picker
    if (showAudioLangPicker) {
        val currentAudio = currentAudioLanguage

        Dialog(
            onDismissRequest = { showAudioLangPicker = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.Transparent,
                modifier = Modifier
                    .fillMaxWidth(if (isPortrait) 0.92f else 0.85f)
                    .wrapContentHeight()
                    .padding(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF1B1D22), Color(0xFF101216))
                            )
                        )
                        .border(1.dp, Color.Cyan.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
                        .padding(16.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Language, contentDescription = null, tint = Color.Cyan)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Audio Language",
                                color = Color.Cyan,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        // Required Disclaimer
                        Text(
                            text = "Falls back to the stream's default track if unavailable.",
                            color = Color.Yellow.copy(alpha = 0.85f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color.Yellow.copy(alpha = 0.1f), RoundedCornerShape(6.dp))
                                .padding(8.dp)
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        LazyColumn(
                            modifier = Modifier.heightIn(max = if (isPortrait) 340.dp else 260.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            items(audioLanguageOptions.size) { idx ->
                                val lang = audioLanguageOptions[idx]
                                val isSelected = currentAudio.equals(lang, ignoreCase = true)
                                var isFocused by remember { mutableStateOf(false) }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .onFocusChanged { isFocused = it.isFocused }
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            when {
                                                isSelected -> Color.Cyan.copy(alpha = 0.25f)
                                                isFocused -> Color.Cyan.copy(alpha = 0.12f)
                                                else -> Color.White.copy(alpha = 0.04f)
                                            }
                                        )
                                        .border(
                                            1.dp,
                                            if (isSelected || isFocused) Color.Cyan else Color.Transparent,
                                            RoundedCornerShape(8.dp)
                                        )
                                        .clickable {
                                            prefManager.myPrefs.omniPreferredAudioLanguage = lang
                                            currentAudioLanguage = lang
                                            prefManager.savePreferences()
                                            onSettingsChanged()
                                            showAudioLangPicker = false
                                        }
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = lang,
                                        color = if (isSelected || isFocused) Color.White else Color.White.copy(alpha = 0.8f),
                                        fontSize = 13.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Selected",
                                            tint = Color.Cyan,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Button(
                            onClick = { showAudioLangPicker = false },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Cyan.copy(alpha = 0.2f)),
                            border = BorderStroke(1.dp, Color.Cyan),
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Text("Close", color = Color.Cyan, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }

    // Sub-dialog: Grid Column Picker
    if (showGridColumnPicker) {
        val currentCols = currentGridColumnCount
        val currentLabel = columnOptions.firstOrNull { it.second == currentCols }?.first ?: "Auto"

        OmniFilterDialog(
            title = "Grid Columns",
            options = columnOptions.map { it.first },
            selectedOptions = setOf(currentLabel),
            singleSelect = true,
            onDismiss = { showGridColumnPicker = false },
            onConfirm = { selection ->
                val chosenLabel = selection.firstOrNull() ?: "Auto"
                val chosenCols = columnOptions.firstOrNull { it.first == chosenLabel }?.second ?: 0
                prefManager.myPrefs.omniGridColumnCount = chosenCols
                currentGridColumnCount = chosenCols
                prefManager.savePreferences()
                onSettingsChanged()
                showGridColumnPicker = false
            }
        )
    }

    // Sub-dialog: Grid Rows Picker
    if (showGridRowPicker) {
        val currentRows = currentGridRowCount
        val currentLabel = rowOptions.firstOrNull { it.second == currentRows }?.first ?: "1 Row"

        OmniFilterDialog(
            title = "Rows per Category",
            options = rowOptions.map { it.first },
            selectedOptions = setOf(currentLabel),
            singleSelect = true,
            onDismiss = { showGridRowPicker = false },
            onConfirm = { selection ->
                val chosenLabel = selection.firstOrNull() ?: "1 Row"
                val chosenRows = rowOptions.firstOrNull { it.first == chosenLabel }?.second ?: 1
                prefManager.myPrefs.omniHorizontalGridRowCount = chosenRows
                currentGridRowCount = chosenRows
                prefManager.savePreferences()
                onSettingsChanged()
                showGridRowPicker = false
            }
        )
    }

    // Sub-dialog: Rearrange Categories (Horizontal Grid Only)
    if (showRearrangeCategoriesDialog) {
        val gson = remember { Gson() }
        val savedOrder = remember(currentCategoryOrderJson) {
            if (currentCategoryOrderJson.isNullOrBlank()) {
                emptyList()
            } else {
                runCatching {
                    val type = object : TypeToken<List<String>>() {}.type
                    gson.fromJson<List<String>>(currentCategoryOrderJson, type) ?: emptyList()
                }.getOrDefault(emptyList())
            }
        }

        RearrangeCategoriesDialog(
            availableCategories = availableCategories,
            savedOrder = savedOrder,
            isPortrait = isPortrait,
            onDismiss = { showRearrangeCategoriesDialog = false },
            onReset = {
                prefManager.myPrefs.omniHorizontalCategoryOrder = null
                currentCategoryOrderJson = null
                prefManager.savePreferences()
                onSettingsChanged()
                showRearrangeCategoriesDialog = false
            },
            onSave = { newOrder ->
                val json = gson.toJson(newOrder)
                prefManager.myPrefs.omniHorizontalCategoryOrder = json
                currentCategoryOrderJson = json
                prefManager.savePreferences()
                onSettingsChanged()
                showRearrangeCategoriesDialog = false
            }
        )
    }

    // Sub-dialog: Auto-Open Server Picker
    if (showAutoOpenServerPicker) {
        val serverNames = listOf("JioTV Go", "Favorites")
        val currentAutoServer = if (currentAutoOpenServer.equals("Favorites", ignoreCase = true) || currentAutoOpenServer == "favorite://omni") "Favorites" else "JioTV Go"

        OmniFilterDialog(
            title = "Default Server",
            options = serverNames,
            selectedOptions = setOf(currentAutoServer),
            singleSelect = true,
            onDismiss = { showAutoOpenServerPicker = false },
            onConfirm = { selection ->
                val chosen = selection.firstOrNull() ?: "JioTV Go"
                val chosenVal = if (chosen.equals("Favorites", ignoreCase = true)) "Favorites" else "JioTV Go"
                prefManager.myPrefs.omniAutoOpenServer = chosenVal
                currentAutoOpenServer = chosenVal
                prefManager.savePreferences()
                onSettingsChanged()
                showAutoOpenServerPicker = false
            }
        )
    }
}

@Composable
private fun PlayerSettingsRowItem(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .onFocusChanged { isFocused = it.isFocused }
            .clip(RoundedCornerShape(10.dp))
            .background(if (isFocused) Color.Cyan.copy(alpha = 0.15f) else Color.White.copy(alpha = 0.04f))
            .border(
                1.dp,
                if (isFocused) Color.Cyan else Color.White.copy(alpha = 0.06f),
                RoundedCornerShape(10.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = if (isFocused) Color.Cyan else Color.White.copy(alpha = 0.8f),
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = if (isFocused) Color.White else Color.White.copy(alpha = 0.9f),
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                color = Color.White.copy(alpha = 0.55f),
                fontSize = 11.sp,
                lineHeight = 14.sp
            )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            tint = if (isFocused) Color.Cyan else Color.White.copy(alpha = 0.4f),
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun PlayerSettingsToggleItem(
    title: String,
    subtitle: String,
    icon: ImageVector,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .onFocusChanged { isFocused = it.isFocused }
            .clip(RoundedCornerShape(10.dp))
            .background(if (isFocused) Color.Cyan.copy(alpha = 0.15f) else Color.White.copy(alpha = 0.04f))
            .border(
                1.dp,
                if (isFocused) Color.Cyan else Color.White.copy(alpha = 0.06f),
                RoundedCornerShape(10.dp)
            )
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = if (isFocused) Color.Cyan else Color.White.copy(alpha = 0.8f),
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = if (isFocused) Color.White else Color.White.copy(alpha = 0.9f),
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                color = Color.White.copy(alpha = 0.55f),
                fontSize = 11.sp,
                lineHeight = 14.sp
            )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Switch(
            checked = checked,
            onCheckedChange = null,
            modifier = Modifier.scale(0.8f),
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.Black,
                checkedTrackColor = Color.Cyan,
                uncheckedThumbColor = Color.LightGray,
                uncheckedTrackColor = Color.Gray.copy(alpha = 0.5f)
            )
        )
    }
}

@Composable
private fun RearrangeCategoriesDialog(
    availableCategories: List<String>,
    savedOrder: List<String>,
    isPortrait: Boolean,
    onDismiss: () -> Unit,
    onReset: () -> Unit,
    onSave: (List<String>) -> Unit
) {
    val initialOrderedList = remember(availableCategories, savedOrder) {
        val availableByLower = availableCategories.associateBy { it.lowercase() }
        val result = mutableListOf<String>()
        val seen = mutableSetOf<String>()

        for (saved in savedOrder) {
            val canonical = availableByLower[saved.lowercase()]
            if (canonical != null && seen.add(canonical.lowercase())) {
                result.add(canonical)
            }
        }
        for (cat in availableCategories) {
            if (seen.add(cat.lowercase())) {
                result.add(cat)
            }
        }
        result
    }

    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    var orderedList by remember(initialOrderedList) { mutableStateOf(initialOrderedList) }

    fun moveItem(fromIndex: Int, toIndex: Int) {
        if (toIndex !in orderedList.indices) return
        val updated = orderedList.toMutableList()
        val item = updated.removeAt(fromIndex)
        updated.add(toIndex, item)
        orderedList = updated
        coroutineScope.launch {
            listState.animateScrollToItem(toIndex)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color.Transparent,
            modifier = Modifier
                .fillMaxWidth(if (isPortrait) 0.92f else 0.72f)
                .wrapContentHeight()
                .padding(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF1B1D22), Color(0xFF101216))
                        )
                    )
                    .border(1.dp, Color.Cyan.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
                    .padding(16.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.SwapVert,
                            contentDescription = null,
                            tint = Color.Cyan,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Category Order",
                                color = Color.Cyan,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                            Text(
                                text = "Applies to horizontal row layout only",
                                color = Color.White.copy(alpha = 0.6f),
                                fontSize = 11.sp
                            )
                        }
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 10.dp),
                        color = Color.Cyan.copy(alpha = 0.2f),
                        thickness = 1.dp
                    )

                    if (orderedList.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No categories available.",
                                color = Color.White.copy(alpha = 0.6f),
                                fontSize = 13.sp
                            )
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = if (isPortrait) 380.dp else 280.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            itemsIndexed(
                                items = orderedList,
                                key = { _, cat -> cat }
                            ) { index, category ->
                                val canMoveUp = index > 0
                                val canMoveDown = index < orderedList.lastIndex

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color.White.copy(alpha = 0.05f))
                                        .border(
                                            1.dp,
                                            Color.White.copy(alpha = 0.08f),
                                            RoundedCornerShape(10.dp)
                                        )
                                        .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        color = Color.Cyan.copy(alpha = 0.16f),
                                        shape = CircleShape
                                    ) {
                                        Text(
                                            text = "${index + 1}",
                                            color = Color.Cyan,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier
                                                .widthIn(min = 24.dp)
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(10.dp))

                                    Text(
                                        text = category,
                                        color = Color.White,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )

                                    var upFocused by remember { mutableStateOf(false) }
                                    IconButton(
                                        onClick = { moveItem(index, index - 1) },
                                        enabled = canMoveUp,
                                        modifier = Modifier
                                            .size(34.dp)
                                            .alpha(if (canMoveUp) 1f else 0.3f)
                                            .onFocusChanged { state ->
                                                upFocused = state.isFocused
                                                if (state.isFocused) {
                                                    coroutineScope.launch {
                                                        listState.animateScrollToItem(index)
                                                    }
                                                }
                                            }
                                            .background(
                                                if (upFocused && canMoveUp) Color.Cyan.copy(alpha = 0.25f) else Color.Transparent,
                                                CircleShape
                                            )
                                            .border(
                                                1.dp,
                                                if (upFocused && canMoveUp) Color.Cyan else Color.Transparent,
                                                CircleShape
                                            )
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.KeyboardArrowUp,
                                            contentDescription = "Move Up",
                                            tint = if (upFocused && canMoveUp) Color.Cyan else Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }

                                    var downFocused by remember { mutableStateOf(false) }
                                    IconButton(
                                        onClick = { moveItem(index, index + 1) },
                                        enabled = canMoveDown,
                                        modifier = Modifier
                                            .size(34.dp)
                                            .alpha(if (canMoveDown) 1f else 0.3f)
                                            .onFocusChanged { state ->
                                                downFocused = state.isFocused
                                                if (state.isFocused) {
                                                    coroutineScope.launch {
                                                        listState.animateScrollToItem(index)
                                                    }
                                                }
                                            }
                                            .background(
                                                if (downFocused && canMoveDown) Color.Cyan.copy(alpha = 0.25f) else Color.Transparent,
                                                CircleShape
                                            )
                                            .border(
                                                1.dp,
                                                if (downFocused && canMoveDown) Color.Cyan else Color.Transparent,
                                                CircleShape
                                            )
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.KeyboardArrowDown,
                                            contentDescription = "Move Down",
                                            tint = if (downFocused && canMoveDown) Color.Cyan else Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 10.dp),
                        color = Color.Cyan.copy(alpha = 0.2f),
                        thickness = 1.dp
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PlayerDialogActionBtn(
                            text = "Reset",
                            baseColor = Color(0xFFFF5252),
                            onClick = onReset
                        )

                        Spacer(modifier = Modifier.weight(1f))

                        PlayerDialogActionBtn(
                            text = "Cancel",
                            baseColor = Color.Cyan,
                            isFilled = false,
                            onClick = onDismiss
                        )

                        Spacer(modifier = Modifier.width(10.dp))

                        PlayerDialogActionBtn(
                            text = "Apply",
                            baseColor = Color.Cyan,
                            isFilled = true,
                            onClick = { if (orderedList.isNotEmpty()) onSave(orderedList) }
                        )
                    }
                }
            }
        }
    }
}
