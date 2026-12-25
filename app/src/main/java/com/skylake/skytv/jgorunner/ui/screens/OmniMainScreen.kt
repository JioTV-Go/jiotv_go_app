package com.skylake.skytv.jgorunner.ui.screens

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.net.Uri
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.itemsIndexed as lazyGridItemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.itemsIndexed as lazyItemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import androidx.compose.foundation.Image
import coil.compose.AsyncImage
import coil.compose.AsyncImagePainter
import coil.compose.rememberAsyncImagePainter
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.google.gson.Gson
import com.skylake.skytv.jgorunner.activities.OmniPlayerActivity
import com.skylake.skytv.jgorunner.activities.WebPlayerActivity
import com.skylake.skytv.jgorunner.data.OmniRepository
import com.skylake.skytv.jgorunner.data.SkySharedPref
import com.skylake.skytv.jgorunner.data.OmniFavoritesStore
import com.skylake.skytv.jgorunner.data.OmniHomeRows
import com.skylake.skytv.jgorunner.ui.tvhome.OmniChannel
import com.skylake.skytv.jgorunner.ui.tvhome.EpgProgram
import com.skylake.skytv.jgorunner.ui.tvhome.EpgResponse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import android.os.Build
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.lazy.grid.items
import com.skylake.skytv.jgorunner.services.BinaryService
import java.io.File
import com.skylake.skytv.jgorunner.utils.LogCollector
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.automirrored.filled.MenuOpen
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import com.google.gson.reflect.TypeToken
import com.skylake.skytv.jgorunner.activities.MainActivity
import com.skylake.skytv.jgorunner.data.OmniDataManager
import com.skylake.skytv.jgorunner.services.player.PlayerCommandBus
import com.skylake.skytv.jgorunner.ui.components.OmniPlayerSettingsDialog
import com.skylake.skytv.jgorunner.utils.DeviceUtils
import com.skylake.skytv.jgorunner.utils.applyTrustAllSslIfHttps
import com.skylake.skytv.jgorunner.utils.ensureCorrectScheme
import com.skylake.skytv.jgorunner.utils.rememberOmniLogoPainter
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlin.time.Duration.Companion.milliseconds

private const val FAVORITES_SERVER_URL = "favorite://omni"
private const val TAG2 = "OmniMainScreen"

data class OmniServer(
    val name: String,
    val url: String,
    val isFavoriteServer: Boolean = false
)


@OptIn(kotlinx.coroutines.FlowPreview::class)
class OmniMainViewModel(
    private val prefManager: SkySharedPref
) : ViewModel() {

    private val _rawChannels = MutableStateFlow<List<OmniChannel>>(emptyList())
    val searchQuery = MutableStateFlow("")
    val selectedCategories = MutableStateFlow<Set<String>>(emptySet())
    val selectedLanguages = MutableStateFlow<Set<String>>(emptySet())
    val sidebarSelectedCategory = MutableStateFlow<String?>(null)
    val freeOnly = MutableStateFlow(prefManager.myPrefs.freeOnly)
    val favoritesOnly = MutableStateFlow(false)
    val favoriteNames = MutableStateFlow<Set<String>>(emptySet())
    val gson = Gson()

    init {
        val catJson = prefManager.myPrefs.omniSelectedCategories ?: "[]"
        val langJson = prefManager.myPrefs.omniSelectedLanguages ?: "[]"
        val type = object : TypeToken<Set<String>>() {}.type
        selectedCategories.value = gson.fromJson(catJson, type) ?: emptySet()
        selectedLanguages.value = gson.fromJson(langJson, type) ?: emptySet()
    }

    private val debouncedSearchQuery = searchQuery
        .debounce(150)
        .stateIn(viewModelScope, SharingStarted.Eagerly, "")

    val filteredChannels = combine(
        _rawChannels, debouncedSearchQuery, selectedCategories, selectedLanguages, freeOnly, favoritesOnly, favoriteNames, sidebarSelectedCategory
    ) { flows ->
        @Suppress("UNCHECKED_CAST")
        val channels = flows[0] as List<OmniChannel>
        val query = flows[1] as String
        @Suppress("UNCHECKED_CAST")
        val categories = flows[2] as Set<String>
        @Suppress("UNCHECKED_CAST")
        val languages = flows[3] as Set<String>
        val isFreeOnly = flows[4] as Boolean
        val isFavOnly = flows[5] as Boolean
        @Suppress("UNCHECKED_CAST")
        val favSet = flows[6] as Set<String>
        val sidebarCat = flows[7] as String?

        if (channels.isEmpty()) return@combine emptyList()
        channels.filter { channel ->
            val matchesSearch = query.isEmpty() ||
                    channel.name?.contains(query, ignoreCase = true) == true ||
                    channel.group?.contains(query, ignoreCase = true) == true

            val matchesCategory = if (sidebarCat != null) {
                channel.group?.equals(sidebarCat, ignoreCase = true) == true
            } else {
                categories.isEmpty() || categories.any { filter ->
                    channel.group?.contains(filter, ignoreCase = true) == true ||
                            filter.contains(channel.group.orEmpty(), ignoreCase = true)
                }
            }

            val matchesLanguage = languages.isEmpty() || languages.any { filter ->
                channel.language?.contains(filter, ignoreCase = true) == true ||
                        filter.contains(channel.language.orEmpty(), ignoreCase = true)
            }

            val matchesFreeOnly = !isFreeOnly || !channel.requiresSubscription
            val matchesFavoritesOnly = !isFavOnly || (channel.name != null && favSet.contains(channel.name))

            matchesSearch && matchesCategory && matchesLanguage && matchesFreeOnly && matchesFavoritesOnly
        }
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setChannels(channels: List<OmniChannel>) {
        _rawChannels.value = channels
    }

    class Factory(private val pref: SkySharedPref) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(OmniMainViewModel::class.java)) {
                return OmniMainViewModel(pref) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun OmniMainScreen(context: Context, onNavigate: (String) -> Unit) {
    val prefManager = remember { SkySharedPref.getInstance(context) }
    val repository = remember { OmniRepository(context) }
    val port = prefManager.myPrefs.jtvGoServerPort
    val scope = rememberCoroutineScope()

    val viewModel: OmniMainViewModel = viewModel(factory = OmniMainViewModel.Factory(prefManager))

    val filteredChannels by viewModel.filteredChannels.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val selectedCategories by viewModel.selectedCategories.collectAsState()
    val selectedLanguages by viewModel.selectedLanguages.collectAsState()
    val freeOnly by viewModel.freeOnly.collectAsState()
    val favoritesOnly by viewModel.favoritesOnly.collectAsState()
    val favoriteNames by viewModel.favoriteNames.collectAsState()

    val gson = viewModel.gson

    val favoriteServer = remember { OmniServer("Favorites", FAVORITES_SERVER_URL, true) }
    val isHttps = prefManager.myPrefs.isHTTPS
    val localBaseURL = "${if (isHttps) "https" else "http"}://127.0.0.1:$port"
    val freeJioServer = remember(port, isHttps) { OmniServer("JioTV Go", localBaseURL, false) }
    val availableServers = remember(favoriteServer, freeJioServer) { listOf(favoriteServer, freeJioServer) }

    val autoOpenPref = prefManager.myPrefs.omniAutoOpenServer
    val initialServer = remember(autoOpenPref, favoriteServer, freeJioServer) {
        if (autoOpenPref == FAVORITES_SERVER_URL || autoOpenPref?.equals("Favorites", ignoreCase = true) == true) {
            favoriteServer
        } else {
            freeJioServer
        }
    }
    var currentServer by remember { mutableStateOf(initialServer) }
    var fullChannelList by remember { mutableStateOf<List<OmniChannel>>(emptyList()) }
    var channels by remember { mutableStateOf<List<OmniChannel>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    var isSidebarVisible by remember { mutableStateOf(false) }
    var isSearchVisible by remember { mutableStateOf(false) }
    var isSearchFocused by remember { mutableStateOf(false) }

    var showCategoryDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showAutoOpenServerDialog by remember { mutableStateOf(false) }
    var autoOpenServerName by remember {
        mutableStateOf(if (prefManager.myPrefs.omniAutoOpenServer == FAVORITES_SERVER_URL || prefManager.myPrefs.omniAutoOpenServer?.equals("Favorites", ignoreCase = true) == true) "Favorites" else "JioTV Go")
    }
    var showDefaultUiDialog by remember { mutableStateOf(false) }
    var defaultUiLabel by remember {
        mutableStateOf(omniDefaultUiLabel(prefManager.myPrefs.iptvAppPackageName, prefManager.myPrefs.iptvAppName))
    }
    var hasAutoplayed by remember { mutableStateOf(false) }

    var showImportDialog by remember { mutableStateOf(false) }
    var settingsUpdateTrigger by remember { mutableIntStateOf(0) }
    var freeJioCatchup by remember(settingsUpdateTrigger) { mutableStateOf(prefManager.myPrefs.freeJioCatchup) }
    var catchupChannelTarget by remember { mutableStateOf<OmniChannel?>(null) }
    var isDarkMode = true

    var showPlayerSettingsDialog by remember { mutableStateOf(false) }
    var showLogDialog by remember { mutableStateOf(false) }
    var favoriteRefreshTick by remember { mutableIntStateOf(0) }
    // UI-only refresh for favorite badges/rows; does not trigger a channel re-fetch
    var favoritesVersion by remember { mutableIntStateOf(0) }
    val favoritesStore = remember { OmniFavoritesStore(prefManager) }
    var gridColumnCount by remember(settingsUpdateTrigger) { mutableIntStateOf(prefManager.myPrefs.omniGridColumnCount ?: 0) }
    var useHorizontalGrid by remember(settingsUpdateTrigger) { mutableStateOf(prefManager.myPrefs.omniUseHorizontalGrid) }
    var horizontalGridRowCount by remember(settingsUpdateTrigger) { mutableIntStateOf(prefManager.myPrefs.omniHorizontalGridRowCount) }
    val horizontalCategoryOrder = remember(settingsUpdateTrigger) {
        val json = prefManager.myPrefs.omniHorizontalCategoryOrder
        if (json.isNullOrBlank()) {
            emptyList()
        } else {
            runCatching {
                val type = object : TypeToken<List<String>>() {}.type
                gson.fromJson<List<String>>(json, type) ?: emptyList()
            }.getOrDefault(emptyList())
        }
    }
    val allAvailableCategories = remember(channels, filteredChannels) {
        (channels + filteredChannels)
            .map { it.group?.takeIf { g -> g.isNotBlank() } ?: "Other" }
            .distinct()
            .sortedWith(
                compareBy<String> { if (it.equals("Favorites", ignoreCase = true)) 0 else 1 }
                    .thenBy { it }
            )
    }
    var showGridColumnDialog by remember { mutableStateOf(false) }

    val sidebarCategoryFocusRequester = remember { FocusRequester() }
    var lastFocusedChannelIndex by remember { mutableIntStateOf(0) }
    val restoreChannelFocusRequester = remember { FocusRequester() }

    val channelGridState = rememberLazyGridState()
    val sidebarSelectedCategory by viewModel.sidebarSelectedCategory.collectAsState()

    LaunchedEffect(isSidebarVisible) {
        if (isSidebarVisible) {
            delay(60)
            runCatching { sidebarCategoryFocusRequester.requestFocus() }
        } else {
            delay(60)
            runCatching { restoreChannelFocusRequester.requestFocus() }
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    var lastBackPressTime by remember { mutableLongStateOf(0L) }


    LaunchedEffect(currentServer) {
        hasAutoplayed = false
        if (currentServer.url == FAVORITES_SERVER_URL || currentServer.name.equals("Favorites", ignoreCase = true)) {
            viewModel.favoritesOnly.value = true
        }
    }

    LaunchedEffect(settingsUpdateTrigger) {
        val autoOpen = prefManager.myPrefs.omniAutoOpenServer
        if (autoOpen == FAVORITES_SERVER_URL || autoOpen?.equals("Favorites", ignoreCase = true) == true) {
            currentServer = favoriteServer
            viewModel.favoritesOnly.value = true
        }
    }

    LaunchedEffect(favoriteRefreshTick) {
        viewModel.favoriteNames.value = favoritesStore.load().map { it.name }.toSet()
    }

    LaunchedEffect(filteredChannels) {
        if (sidebarSelectedCategory != null && filteredChannels.none { it.group.equals(sidebarSelectedCategory, ignoreCase = true) }) {
            viewModel.sidebarSelectedCategory.value = null
        }
    }

    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                viewModel.favoriteNames.value = favoritesStore.load().map { it.name }.toSet()
                favoriteRefreshTick++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val searchFocusRequester = remember { FocusRequester() }

    val langFilteredChannels = remember(channels, selectedLanguages, freeOnly, favoritesOnly, favoriteNames) {
        if (selectedLanguages.isEmpty() && !freeOnly && !favoritesOnly) {
            channels
        } else {
            channels.filter { channel ->
                val matchesLanguage = selectedLanguages.isEmpty() || selectedLanguages.any { filter ->
                    channel.language?.contains(filter, ignoreCase = true) == true ||
                            filter.contains(channel.language.orEmpty(), ignoreCase = true)
                }
                val matchesFreeOnly = !freeOnly || !channel.requiresSubscription
                val matchesFavoritesOnly = !favoritesOnly || (channel.name != null && favoriteNames.contains(channel.name))

                matchesLanguage && matchesFreeOnly && matchesFavoritesOnly
            }
        }
    }

    val hasCategories = remember(langFilteredChannels) { langFilteredChannels.any { !it.group.isNullOrBlank() } }
    val hasLanguages = remember(channels) { channels.any { !it.language.isNullOrBlank() } }

    fun triggerAutoplay(channelList: List<OmniChannel>) {
        val autoFirst = prefManager.myPrefs.omniAutoplayFirstChannel
        val autoLast = prefManager.myPrefs.omniAutoplayLastChannel
        val lastPlayedUrl = prefManager.myPrefs.currChannelUrl?.trim().orEmpty()
        val lastPlayedName = prefManager.myPrefs.currChannelName?.trim().orEmpty()

        if (hasAutoplayed || channelList.isEmpty()) return
        if (!autoFirst && !autoLast) return

        val targetChannel = if (autoLast && (lastPlayedUrl.isNotBlank() || lastPlayedName.isNotBlank())) {
            channelList.find { ch ->
                (lastPlayedName.isNotBlank() && ch.name?.trim().equals(lastPlayedName, ignoreCase = true)) ||
                        (lastPlayedUrl.isNotBlank() && (
                                ch.url?.equals(lastPlayedUrl, ignoreCase = true) == true ||
                                        ch.m3u8Url?.equals(lastPlayedUrl, ignoreCase = true) == true ||
                                        ch.mpdUrl?.equals(lastPlayedUrl, ignoreCase = true) == true ||
                                        (ch.id != null && lastPlayedUrl.contains(ch.id!!))
                                ))
            } ?: if (autoFirst) channelList.firstOrNull() else null
        } else if (autoFirst) {
            channelList.firstOrNull()
        } else null

        if (targetChannel != null) {
            hasAutoplayed = true
            val targetIndex = channelList.indexOf(targetChannel).coerceAtLeast(0)
            OmniDataManager.currentChannelList = channelList
            try {
                PlayerCommandBus.requestClosePip()
            } catch (_: Exception) {}
            val intent = Intent(context, OmniPlayerActivity::class.java).apply {
                putExtra("channel_index", targetIndex)
            }
            context.startActivity(intent)
        }
    }

    LaunchedEffect(currentServer, favoriteRefreshTick) {
        if (currentServer.url == FAVORITES_SERVER_URL) {
            if (fullChannelList.isEmpty()) {
                try {
                    fullChannelList = withContext(Dispatchers.IO) { repository.fetchChannels(port) }
                } catch (_: Exception) {}
            }
            val favs = favoritesStore.load()
            val displayList = if (fullChannelList.isNotEmpty()) {
                fullChannelList
            } else {
                favs.map { fav ->
                    OmniChannel(
                        id = fav.id, name = fav.name, group = "Favorites", language = "Hindi",
                        logo = null, url = fav.url, m3u8Url = fav.url, mpdUrl = null,
                        licenseUrl = null, requiresSubscription = false
                    )
                }
            }
            channels = displayList
            viewModel.setChannels(displayList)
            viewModel.favoritesOnly.value = true
            delay(100)
            isLoading = false
            errorMessage = null
            val favMap = favs.associateBy { it.name }
            val favChannels = displayList.filter { favMap.containsKey(it.name) }
            triggerAutoplay(favChannels)
        } else {
            if (fullChannelList.isEmpty()) {
                isLoading = true
                errorMessage = null
                try {
                    val fetched = withContext(Dispatchers.IO) { repository.fetchChannels(port) }
                    fullChannelList = fetched
                    channels = fetched
                    viewModel.setChannels(fetched)
                    if (fetched.isEmpty()) {
                        errorMessage = "No channels found."
                    } else {
                        triggerAutoplay(fetched)
                    }
                } catch (e: Exception) {
                    errorMessage = e.localizedMessage ?: "Failed to load channels."
                }
                delay(100)
                isLoading = false
            } else {
                channels = fullChannelList
                viewModel.setChannels(fullChannelList)
                isLoading = false
                errorMessage = null
            }
        }
    }

    LaunchedEffect(isSearchVisible) {
        if (isSearchVisible) {
            try { searchFocusRequester.requestFocus() } catch (_: Exception) {}
        }
    }

    LaunchedEffect(filteredChannels, isSidebarVisible, isSearchVisible) {
        if (filteredChannels.isNotEmpty() && !isSidebarVisible && !isSearchVisible) {
            delay(300)
            runCatching { restoreChannelFocusRequester.requestFocus() }
        }
    }

    BackHandler {
        when {
            isSearchVisible -> {
                isSearchVisible = false
                viewModel.searchQuery.value = ""
            }
            isSidebarVisible -> isSidebarVisible = false
            prefManager.myPrefs.omniEnableSidebarDpad && sidebarSelectedCategory != null -> {
                viewModel.sidebarSelectedCategory.value = null
                lastFocusedChannelIndex = 0
                scope.launch {
                    channelGridState.scrollToItem(0)
                    delay(50)
                    try {
                        restoreChannelFocusRequester.requestFocus()
                    } catch (_: Exception) {}
                }
            }
            else -> {
                val currentTime = System.currentTimeMillis()
                if (currentTime - lastBackPressTime < 2000) {
                    if (prefManager.myPrefs.omniDirectExit) {
                        onNavigate("HomeWithExitDialog")
                    } else {
                        onNavigate("Home")
                    }
                } else {
                    lastBackPressTime = currentTime
                    val msg = if (prefManager.myPrefs.omniDirectExit) "Press back again to exit app" else "Press back again to exit"
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val isTv = DeviceUtils.isTvDevice(context)
    val drawerWidth = if (isTv) 300.dp else 244.dp

    val bgColor = if (isDarkMode) Color(0xFF121212) else Color(0xFFF5F5F5)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
    ) {
        val animDuration = if (prefManager.myPrefs.omniAnimationEnabled) 180 else 0
        AnimatedVisibility(
            visible = isSidebarVisible,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .zIndex(2f),
            enter = expandHorizontally(tween(animDuration)) + fadeIn(tween(animDuration)),
            exit = shrinkHorizontally(tween(animDuration)) + fadeOut(tween(animDuration))
        ) {
            Column(
                modifier = Modifier
                    .width(drawerWidth)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(topEnd = 20.dp, bottomEnd = 20.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                                MaterialTheme.colorScheme.background.copy(alpha = 0.95f)
                            )
                        )
                    )
                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.12f), RoundedCornerShape(topEnd = 20.dp, bottomEnd = 20.dp))
                    .onPreviewKeyEvent { event ->
                        if (event.key == Key.Back || event.key == Key.Escape) {
                            if (event.type == KeyEventType.KeyDown) {
                                isSidebarVisible = false
                            }
                            true
                        } else {
                            false
                        }
                    }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 4.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Categories", color = MaterialTheme.colorScheme.onBackground, fontSize = 16.sp, fontWeight = FontWeight.Bold)
//                        Text("Filter channel group", color = MaterialTheme.colorScheme.primary.copy(alpha = 0.75f), fontSize = 11.sp)
                    }
                    val hasActiveFilters = selectedCategories.isNotEmpty() || selectedLanguages.isNotEmpty() || favoritesOnly
                    if (hasActiveFilters) {
                        var isClearFiltersFocused by remember { mutableStateOf(false) }
                        IconButton(
                            onClick = {
                                viewModel.selectedCategories.value = emptySet()
                                viewModel.selectedLanguages.value = emptySet()
                                viewModel.favoritesOnly.value = false
                                if (currentServer.url == FAVORITES_SERVER_URL) {
                                    currentServer = freeJioServer
                                }
                                prefManager.myPrefs.omniSelectedCategories = "[]"
                                prefManager.myPrefs.omniSelectedLanguages = "[]"
                                prefManager.savePreferences()
                                Toast.makeText(context, "Filters cleared", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier
                                .size(34.dp)
                                .onFocusChanged { isClearFiltersFocused = it.isFocused }
                                .background(if (isClearFiltersFocused) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f) else Color.Transparent, RoundedCornerShape(8.dp))
                                .border(1.dp, if (isClearFiltersFocused) MaterialTheme.colorScheme.primary else Color.Transparent, RoundedCornerShape(8.dp))
                        ) {
                            Icon(Icons.Default.FilterAltOff, "Clear Filters", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    var isRefreshFocused by remember { mutableStateOf(false) }
                    IconButton(
                        onClick = {
                            if (!isLoading) {
                                scope.launch {
                                    isLoading = true
                                    try {
                                        repository.clearCache()
                                        val fetched = withContext(Dispatchers.IO) { repository.fetchChannels(port, forceRefresh = true) }
                                        fullChannelList = fetched
                                        channels = fetched
                                        viewModel.setChannels(fetched)
                                        errorMessage = null
                                    } catch (e: Exception) {
                                        errorMessage = e.localizedMessage
                                    }
                                    delay(100)
                                    isLoading = false
                                }
                            }
                        },
                        modifier = Modifier
                            .size(34.dp)
                            .onFocusChanged { isRefreshFocused = it.isFocused }
                            .background(if (isRefreshFocused) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f) else Color.Transparent, RoundedCornerShape(8.dp))
                            .border(1.dp, if (isRefreshFocused) MaterialTheme.colorScheme.primary else Color.Transparent, RoundedCornerShape(8.dp))
                    ) {
                        Icon(Icons.Default.Refresh, "Refresh", tint = if (isLoading) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f) else MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    var isCloseFocused by remember { mutableStateOf(false) }
                    IconButton(
                        onClick = { isSidebarVisible = false },
                        modifier = Modifier
                            .size(34.dp)
                            .onFocusChanged { isCloseFocused = it.isFocused }
                            .background(if (isCloseFocused) MaterialTheme.colorScheme.error.copy(alpha = 0.18f) else Color.Transparent, RoundedCornerShape(10.dp))
                            .border(1.dp, if (isCloseFocused) MaterialTheme.colorScheme.error else Color.Transparent, RoundedCornerShape(10.dp))
                    ) {
                        Icon(Icons.Default.Close, "Close", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                    }
                }

                val categoryCountsMap = remember(langFilteredChannels) {
                    val map = mutableMapOf<String, Int>()
                    langFilteredChannels.forEach { ch ->
                        ch.group?.let { grp ->
                            map[grp] = (map[grp] ?: 0) + 1
                        }
                    }
                    map
                }

                val sidebarCategories = remember(langFilteredChannels, selectedCategories, categoryCountsMap, useHorizontalGrid, horizontalCategoryOrder) {
                    val allCats = langFilteredChannels.mapNotNull { it.group }.distinct().sorted()
                    val nonZeroCats = allCats.filter { cat -> (categoryCountsMap[cat] ?: 0) > 0 }
                    val filteredCats = if (selectedCategories.isEmpty()) {
                        nonZeroCats
                    } else {
                        nonZeroCats.filter { cat ->
                            selectedCategories.any { sel -> sel.equals(cat, ignoreCase = true) }
                        }
                    }
                    if (useHorizontalGrid && horizontalCategoryOrder.isNotEmpty()) {
                        val orderIndexMap = horizontalCategoryOrder
                            .withIndex()
                            .associate { (idx, name) -> name.trim().lowercase() to idx }
                        filteredCats.sortedWith(
                            compareBy<String> { cat ->
                                orderIndexMap[cat.trim().lowercase()] ?: Int.MAX_VALUE
                            }.thenBy { cat ->
                                if (cat.equals("Favorites", ignoreCase = true)) 0 else 1
                            }.thenBy { it }
                        )
                    } else {
                        filteredCats
                    }
                }

                val hasActiveFilters = selectedCategories.isNotEmpty() || sidebarSelectedCategory != null

                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (hasActiveFilters) {
                        item {
                            OmniSidebarCategoryItem(
                                label = "Clear",
                                icon = Icons.Default.Clear,
                                count = 0,
                                isSelected = false,
                                onRightKey = { isSidebarVisible = false },
                                onSelected = {
                                    viewModel.selectedCategories.value = emptySet()
                                    prefManager.myPrefs.omniSelectedCategories = "[]"
                                    prefManager.savePreferences()
                                    viewModel.sidebarSelectedCategory.value = null
                                    scope.launch {
                                        channelGridState.scrollToItem(0)
                                    }
                                    lastFocusedChannelIndex = 0
                                    try { restoreChannelFocusRequester.requestFocus() } catch (_: Exception) {}
                                    isSidebarVisible = false
                                }
                            )
                        }
                    }

                    item {
                        OmniSidebarCategoryItem(
                            label = "ALL",
                            icon = Icons.Default.GridView,
                            count = langFilteredChannels.size,
                            isSelected = (sidebarSelectedCategory == null && selectedCategories.isEmpty()),
                            modifier = Modifier.focusRequester(sidebarCategoryFocusRequester),
                            onRightKey = { isSidebarVisible = false },
                            onSelected = {
                                viewModel.sidebarSelectedCategory.value = null
                                scope.launch {
                                    channelGridState.scrollToItem(0)
                                }
                                lastFocusedChannelIndex = 0
                                try { restoreChannelFocusRequester.requestFocus() } catch (_: Exception) {}
                                isSidebarVisible = false
                            }
                        )
                    }

                    items(sidebarCategories) { cat ->
                        val catCount = categoryCountsMap[cat] ?: 0
                        val isCatSelected = cat.equals(sidebarSelectedCategory, ignoreCase = true)
                        OmniSidebarCategoryItem(
                            label = cat,
                            icon = getCategoryIcon(cat),
                            count = catCount,
                            isSelected = isCatSelected,
                            onRightKey = { isSidebarVisible = false },
                            onSelected = {
                                viewModel.sidebarSelectedCategory.value = cat
                                scope.launch {
                                    channelGridState.scrollToItem(0)
                                }
                                lastFocusedChannelIndex = 0
                                try { restoreChannelFocusRequester.requestFocus() } catch (_: Exception) {}
                                isSidebarVisible = false
                            }
                        )
                    }
                }
            }
        }

        if (!isTv && isSidebarVisible) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(1f)
                    .background(Color.Black.copy(alpha = 0.55f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { isSidebarVisible = false }
            )
        }


        Column(
            modifier = Modifier.fillMaxSize().padding(start = if (isTv && isSidebarVisible) drawerWidth else 0.dp)
        ) {
            val topBarHeight = if (isTv) 36.dp else 42.dp
            val iconButtonSize = if (isTv) 32.dp else 40.dp
            val iconSize = if (isTv) 20.dp else 24.dp
            val titleFontSize = if (isTv) 15.sp else 18.sp
            val searchBarHeight = if (isTv) 36.dp else 42.dp

            Box(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = if (isTv) 1.dp else 2.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                AnimatedContent(
                    targetState = isSearchVisible,
                    transitionSpec = { (fadeIn(tween(220)) + scaleIn(tween(220), initialScale = 0.9f)).togetherWith(fadeOut(tween(120))) },
                    label = "search-bar",
                    modifier = Modifier.fillMaxWidth()
                ) { searchActive ->
                    if (searchActive) {
                        Row(modifier = Modifier.fillMaxWidth().height(searchBarHeight), verticalAlignment = Alignment.CenterVertically) {
                            var isBackFocused by remember { mutableStateOf(false) }
                            IconButton(
                                onClick = {
                                    isSearchVisible = false
                                    viewModel.searchQuery.value = ""
                                },
                                modifier = Modifier
                                    .size(iconButtonSize)
                                    .onFocusChanged { isBackFocused = it.isFocused }
                                    .background(if (isBackFocused) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else Color.Transparent, CircleShape)
                                    .border(1.dp, if (isBackFocused) MaterialTheme.colorScheme.primary else Color.Transparent, CircleShape)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Close search", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(iconSize))
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.weight(1f).height(searchBarHeight).border(1.dp, if (isSearchFocused) MaterialTheme.colorScheme.primary else Color.Transparent, CircleShape)
                            ) {
                                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f), modifier = Modifier.size(if (isTv) 18.dp else 22.dp))
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Box(modifier = Modifier.weight(1f)) {
                                        if (searchQuery.isEmpty()) {
                                            Text("Search channels...", fontSize = if (isTv) 12.sp else 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                                        }
                                        BasicTextField(
                                            value = searchQuery,
                                            onValueChange = { viewModel.searchQuery.value = it },
                                            singleLine = true,
                                            textStyle = TextStyle(fontSize = if (isTv) 12.sp else 14.sp, color = MaterialTheme.colorScheme.onBackground),
                                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                            modifier = Modifier.fillMaxWidth().onFocusChanged { isSearchFocused = it.isFocused }.focusRequester(searchFocusRequester)
                                        )
                                    }
                                    if (searchQuery.isNotEmpty()) {
                                        var isClearFocused by remember { mutableStateOf(false) }
                                        IconButton(
                                            onClick = { viewModel.searchQuery.value = "" },
                                            modifier = Modifier
                                                .size(if (isTv) 24.dp else 32.dp)
                                                .onFocusChanged { isClearFocused = it.isFocused }
                                                .background(if (isClearFocused) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else Color.Transparent, CircleShape)
                                                .border(1.dp, if (isClearFocused) MaterialTheme.colorScheme.primary else Color.Transparent, CircleShape)
                                        ) {
                                            Icon(Icons.Filled.Clear, contentDescription = "Clear", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(if (isTv) 16.dp else 20.dp))
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        Row(modifier = Modifier.fillMaxWidth().height(topBarHeight), verticalAlignment = Alignment.CenterVertically) {
                            if (!isSidebarVisible) {
                                val isSidebarDpadEnabled = remember(settingsUpdateTrigger) { prefManager.myPrefs.omniEnableSidebarDpad }
                                if (isSidebarDpadEnabled) {
                                    var isMenuFocused by remember { mutableStateOf(false) }
                                    IconButton(
                                        onClick = { isSidebarVisible = true },
                                        modifier = Modifier
                                            .size(iconButtonSize)
                                            .onFocusChanged { isMenuFocused = it.isFocused }
                                            .background(if (isMenuFocused) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else Color.Transparent, RoundedCornerShape(8.dp))
                                            .border(1.dp, if (isMenuFocused) MaterialTheme.colorScheme.primary else Color.Transparent, RoundedCornerShape(8.dp))
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.MenuOpen, "Expand Sidebar", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(iconSize))
                                    }
                                }
                                var isPlayerSettingsFocused by remember { mutableStateOf(false) }
                                IconButton(
                                    onClick = { showPlayerSettingsDialog = true },
                                    modifier = Modifier
                                        .size(iconButtonSize)
                                        .onFocusChanged { isPlayerSettingsFocused = it.isFocused }
                                        .background(if (isPlayerSettingsFocused) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else Color.Transparent, RoundedCornerShape(8.dp))
                                        .border(1.dp, if (isPlayerSettingsFocused) MaterialTheme.colorScheme.primary else Color.Transparent, RoundedCornerShape(8.dp))
                                ) {
                                    Icon(Icons.Default.SettingsSuggest, "Player Settings", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(iconSize))
                                }
                            }
                            Text(
                                text = "JioTV Go",
                                fontSize = titleFontSize,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.padding(start = 2.dp, end = 4.dp)
                            )
                            Spacer(modifier = Modifier.weight(1f))
                            var isSearchIconFocused by remember { mutableStateOf(false) }
                            IconButton(
                                onClick = { isSearchVisible = true },
                                modifier = Modifier
                                    .size(iconButtonSize)
                                    .onFocusChanged { isSearchIconFocused = it.isFocused }
                                    .background(if (isSearchIconFocused) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else Color.Transparent, CircleShape)
                                    .border(1.dp, if (isSearchIconFocused) MaterialTheme.colorScheme.primary else Color.Transparent, CircleShape)
                            ) {
                                Icon(Icons.Default.Search, contentDescription = "Search", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(iconSize))
                            }
                        }
                    }
                }
            }

            if (channels.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OmniFilterPill(
                        label = if (selectedCategories.isEmpty()) "Category" else "Category (${selectedCategories.size})",
                        active = selectedCategories.isNotEmpty(),
                        onClick = { showCategoryDialog = true },
                        enabled = hasCategories
                    )
                    OmniFilterPill(
                        label = if (selectedLanguages.isEmpty()) "Language" else "Language (${selectedLanguages.size})",
                        active = selectedLanguages.isNotEmpty(),
                        onClick = { showLanguageDialog = true },
                        enabled = hasLanguages
                    )

                    Spacer(modifier = Modifier.width(4.dp))

                    var favoritesFocused by remember { mutableStateOf(false) }
                    Row(
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .onFocusChanged { favoritesFocused = it.isFocused }
                            .border(2.dp, if (favoritesFocused) MaterialTheme.colorScheme.primary else Color.Transparent, RoundedCornerShape(8.dp))
                            .clickable {
                                val nextChecked = !favoritesOnly
                                viewModel.favoritesOnly.value = nextChecked
                                if (!nextChecked && currentServer.url == FAVORITES_SERVER_URL) {
                                    currentServer = freeJioServer
                                } else if (nextChecked && currentServer.url != FAVORITES_SERVER_URL) {
                                    currentServer = favoriteServer
                                }
                            }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        CompositionLocalProvider(LocalOverscrollFactory provides null) {
                            Checkbox(
                                checked = favoritesOnly,
                                onCheckedChange = { checked ->
                                    viewModel.favoritesOnly.value = checked
                                    if (!checked && currentServer.url == FAVORITES_SERVER_URL) {
                                        currentServer = freeJioServer
                                    } else if (checked && currentServer.url != FAVORITES_SERVER_URL) {
                                        currentServer = favoriteServer
                                    }
                                },
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text("Favorites", style = TextStyle(fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface))
                    }

                    var freeFocused by remember { mutableStateOf(false) }
                    Row(
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .onFocusChanged { freeFocused = it.isFocused }
                            .border(2.dp, if (freeFocused) MaterialTheme.colorScheme.primary else Color.Transparent, RoundedCornerShape(8.dp))
                            .clickable {
                                val newVal = !freeOnly
                                viewModel.freeOnly.value = newVal
                                prefManager.myPrefs.freeOnly = newVal
                                prefManager.savePreferences()
                            }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        CompositionLocalProvider(LocalOverscrollFactory provides null) {
                            Checkbox(
                                checked = freeOnly,
                                onCheckedChange = { checked ->
                                    viewModel.freeOnly.value = checked
                                    prefManager.myPrefs.freeOnly = checked
                                    prefManager.savePreferences()
                                },
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text("Free", style = TextStyle(fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface))
                    }
//////
                    var catchupFocused by remember { mutableStateOf(false) }
                    Row(
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .onFocusChanged { catchupFocused = it.isFocused }
                            .border(2.dp, if (catchupFocused) MaterialTheme.colorScheme.primary else Color.Transparent, RoundedCornerShape(8.dp))
                            .clickable {
                                val newVal = !freeJioCatchup
                                freeJioCatchup = newVal
                                prefManager.myPrefs.freeJioCatchup = newVal
                                prefManager.savePreferences()
                                settingsUpdateTrigger++
                            }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        CompositionLocalProvider(LocalOverscrollFactory provides null) {
                            Checkbox(
                                checked = freeJioCatchup,
                                onCheckedChange = { checked ->
                                    freeJioCatchup = checked
                                    prefManager.myPrefs.freeJioCatchup = checked
                                    prefManager.savePreferences()
                                    settingsUpdateTrigger++
                                },
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text("Catchup", style = TextStyle(fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface))
                    }
                }
            }

            if (channels.isNotEmpty() && !isLoading) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${filteredChannels.size} channels", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                }
            }

            when {
                isLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
//                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
//                            if (errorMessage != null) {
//                                Spacer(modifier = Modifier.height(16.dp))
//                                Text(errorMessage!!, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f), fontSize = 12.sp)
//                            }
//                        }
                    }
                }
                currentServer.url == FAVORITES_SERVER_URL && channels.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                            Box(
                                modifier = Modifier.size(56.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Star, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            Text("No favorites yet", color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("Long-press any channel on Jio to add it to your favorites.", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f), fontSize = 12.sp, textAlign = TextAlign.Center)
                        }
                    }
                }
                errorMessage != null && channels.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(errorMessage!!, color = MaterialTheme.colorScheme.onBackground)
                            Spacer(modifier = Modifier.height(16.dp))
                            var isRetryFocused by remember { mutableStateOf(false) }
                            Button(
                                onClick = {
                                    scope.launch {
                                        isLoading = true
                                        try {
                                            val fetched = withContext(Dispatchers.IO) { repository.fetchChannels(port, forceRefresh = true) }
                                            channels = fetched
                                            viewModel.setChannels(fetched)
                                            errorMessage = null
                                        } catch (e: Exception) {
                                            errorMessage = e.localizedMessage
                                        }
                                        delay(100.milliseconds)
                                        isLoading = false
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = if (isRetryFocused) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.primary),
                                modifier = Modifier.onFocusChanged { isRetryFocused = it.isFocused }.border(1.dp, if (isRetryFocused) MaterialTheme.colorScheme.primary else Color.Transparent, ButtonDefaults.shape)
                            ) {
                                Text("Retry", color = if (isRetryFocused) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onPrimary)
                            }
                        }
                    }
                }
                filteredChannels.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("No channels match the current filter or search.", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f), fontSize = 14.sp)
                    }
                }
                useHorizontalGrid -> {
                    key(settingsUpdateTrigger, horizontalCategoryOrder) {
                        val categoryGroupedChannels = remember(filteredChannels, horizontalCategoryOrder, settingsUpdateTrigger) {
                            val map = LinkedHashMap<String, MutableList<OmniChannel>>()
                            for (channel in filteredChannels) {
                                val cat = channel.group?.takeIf { it.isNotBlank() } ?: "Other"
                                map.getOrPut(cat) { mutableListOf() }.add(channel)
                            }
                            val orderIndexMap = horizontalCategoryOrder
                                .withIndex()
                                .associate { (idx, name) -> name.trim().lowercase() to idx }

                            map.entries.sortedWith(
                                compareBy<Map.Entry<String, MutableList<OmniChannel>>> { entry ->
                                    orderIndexMap[entry.key.trim().lowercase()] ?: Int.MAX_VALUE
                                }.thenBy { entry ->
                                    if (entry.key.equals("Favorites", ignoreCase = true)) 0 else 1
                                }.thenBy { it.key }
                            ).associate { it.key to it.value }
                        }

                        val orderedHorizontalChannels = remember(categoryGroupedChannels) {
                            categoryGroupedChannels.values.flatten()
                        }

                        val horizontalCategoryListState = rememberLazyListState()

                        LazyColumn(
                            state = horizontalCategoryListState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = 16.dp, top = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(categoryGroupedChannels.keys.toList(), key = { it }) { categoryName ->
                                val catChannels = categoryGroupedChannels[categoryName] ?: emptyList()
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 4.dp)
                                    ) {
                                        Icon(
                                            imageVector = getCategoryIcon(categoryName),
                                            contentDescription = categoryName,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = categoryName,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Surface(
                                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Text(
                                                text = "${catChannels.size}",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                            )
                                        }
                                    }

                                    val itemHeight = if (isTv) 128.dp else 138.dp
                                    val rowsCount = if (horizontalGridRowCount > 0) horizontalGridRowCount else 1
                                    LazyHorizontalGrid(
                                        rows = GridCells.Fixed(rowsCount),
                                        contentPadding = PaddingValues(horizontal = 8.dp),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.fillMaxWidth().height(itemHeight * rowsCount)
                                    ) {
                                        lazyGridItemsIndexed(
                                            items = catChannels,
                                            key = { idx, channel -> channel.id ?: "${categoryName}_${channel.name}_$idx" }
                                        ) { indexInCat, channel ->
                                            val globalIndex = orderedHorizontalChannels.indexOf(channel)
                                            val isFav = channel.name != null && favoriteNames.contains(channel.name)
                                            val isLeftmost = (indexInCat / rowsCount == 0)
                                            val targetIndex = lastFocusedChannelIndex.coerceAtMost(orderedHorizontalChannels.lastIndex.coerceAtLeast(0))
                                            val isTargetFocusIndex = (globalIndex == targetIndex)

                                            OmniChannelGridItem(
                                                channel = channel, isFavorite = isFav,
                                                isLeftmost = isLeftmost,
                                                onLeftKey = { isSidebarVisible = true },
                                                onFocusGained = {
                                                    if (globalIndex >= 0) lastFocusedChannelIndex = globalIndex
                                                },
                                                modifier = (if (isTargetFocusIndex) Modifier.focusRequester(restoreChannelFocusRequester) else Modifier)
                                                    .width(if (isTv) 124.dp else 136.dp),
                                                onSelected = {
                                                    prefManager.myPrefs.currChannelName = channel.name
                                                    prefManager.myPrefs.currChannelUrl = channel.url ?: channel.m3u8Url ?: channel.mpdUrl
                                                    prefManager.savePreferences()
                                                    if (freeJioCatchup) {
                                                        catchupChannelTarget = channel
                                                    } else {
                                                        OmniDataManager.currentChannelList = orderedHorizontalChannels
                                                        if (PlayerCommandBus.isInPipMode) {
                                                            try { PlayerCommandBus.requestClosePip() } catch (_: Exception) {}
                                                        }
                                                        val intent = Intent(context, OmniPlayerActivity::class.java).apply { putExtra("channel_index", if (globalIndex >= 0) globalIndex else 0) }
                                                        context.startActivity(intent)
                                                    }
                                                },
                                                onLongClick = {
                                                    val favStatus = favoritesStore.load().any { it.name == channel.name }
                                                    if (favStatus) {
                                                        favoritesStore.remove(channel.name ?: "")
                                                        Toast.makeText(context, "${channel.name} - removed from Favorites", Toast.LENGTH_SHORT).show()
                                                    } else {
                                                        favoritesStore.add(channel)
                                                        Toast.makeText(context, "${channel.name} - added to Favorites", Toast.LENGTH_SHORT).show()
                                                    }
                                                    val updatedFavs = favoritesStore.load().map { it.name }.toSet()
                                                    viewModel.favoriteNames.value = updatedFavs
                                                    favoriteRefreshTick++
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                else -> {
                    val configuration = LocalConfiguration.current
                    val screenWidth = configuration.screenWidthDp
                    val itemMinSize = if (isTv) 112 else 118
                    val actualCols = if (gridColumnCount > 0) gridColumnCount else maxOf(1, (screenWidth - 16 + 6) / (itemMinSize + 6))

                    Column(modifier = Modifier.fillMaxSize()) {
                        sidebarSelectedCategory?.let { categoryName ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = getCategoryIcon(categoryName),
                                    contentDescription = categoryName,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = categoryName,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Surface(
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(
                                        text = "${filteredChannels.size}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }

                        LazyVerticalGrid(
                            state = channelGridState,
                            columns = if (gridColumnCount > 0) GridCells.Fixed(gridColumnCount) else GridCells.Adaptive(minSize = if (isTv) 112.dp else 118.dp),
                            contentPadding = PaddingValues(8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            itemsIndexed(
                                items = filteredChannels,
                                key = { index, channel -> channel.id ?: channel.name ?: index },
                                contentType = { _, _ -> "channel_item" }
                            ) { index, channel ->
                                val isFav = channel.name != null && favoriteNames.contains(channel.name)
                                val isLeftmost = (index % actualCols == 0)
                                val targetIndex = lastFocusedChannelIndex.coerceAtMost(filteredChannels.lastIndex.coerceAtLeast(0))
                                val isTargetFocusIndex = (index == targetIndex)

                                OmniChannelGridItem(
                                    channel = channel, isFavorite = isFav,
                                    isLeftmost = isLeftmost,
                                    onLeftKey = { isSidebarVisible = true },
                                    onFocusGained = { lastFocusedChannelIndex = index },
                                    modifier = if (isTargetFocusIndex) Modifier.focusRequester(restoreChannelFocusRequester) else Modifier,
                                    onSelected = {
                                        prefManager.myPrefs.currChannelName = channel.name
                                        prefManager.myPrefs.currChannelUrl = channel.url ?: channel.m3u8Url ?: channel.mpdUrl
                                        prefManager.savePreferences()
                                        if (freeJioCatchup) {
                                            catchupChannelTarget = channel
                                        } else {
                                            OmniDataManager.currentChannelList = filteredChannels
                                            val intent = Intent(context, OmniPlayerActivity::class.java).apply {
                                                putExtra("channel_index", index)
                                                addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                                                if (context !is android.app.Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            }
                                            context.startActivity(intent)
                                        }
                                    },
                                    onLongClick = {
                                        val favStatus = favoritesStore.load().any { it.name == channel.name }
                                        if (favStatus) {
                                            favoritesStore.remove(channel.name ?: "")
                                            Toast.makeText(context, "${channel.name} - removed from Favorites", Toast.LENGTH_SHORT).show()
                                        } else {
                                            favoritesStore.add(channel)
                                            Toast.makeText(context, "${channel.name} - added to Favorites", Toast.LENGTH_SHORT).show()
                                        }
                                        val updatedFavs = favoritesStore.load().map { it.name }.toSet()
                                        viewModel.favoriteNames.value = updatedFavs
                                        favoriteRefreshTick++
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        catchupChannelTarget?.let { target ->
            OmniCatchupOverlay(
                channel = target, localPORT = port, onClose = { catchupChannelTarget = null }, context = context, preferenceManager = prefManager,
                onPlayChannel = { resolvedChannel ->
                    OmniDataManager.currentChannelList = listOf(resolvedChannel)
                    if (PlayerCommandBus.isInPipMode) {
                        try { PlayerCommandBus.requestClosePip() } catch (_: Exception) {}
                    }
                    val intent = Intent(context, OmniPlayerActivity::class.java).apply { putExtra("channel_index", 0) }
                    context.startActivity(intent)
                },
                filteredChannels = filteredChannels
            )
        }
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp)
        )
    }

    if (showCategoryDialog) {
        val categoriesList = remember(langFilteredChannels) { langFilteredChannels.mapNotNull { it.group }.distinct().sorted() }
        MultiSelectFilterDialog(
            title = "Categories", options = categoriesList, selectedOptions = selectedCategories,
            onDismiss = { showCategoryDialog = false },
            onConfirm = {
                viewModel.selectedCategories.value = it
                viewModel.sidebarSelectedCategory.value = null
                prefManager.myPrefs.omniSelectedCategories = gson.toJson(it)
                prefManager.savePreferences()
                showCategoryDialog = false
            },
            onReset = {
                viewModel.selectedCategories.value = emptySet()
                viewModel.sidebarSelectedCategory.value = null
                prefManager.myPrefs.omniSelectedCategories = "[]"
                prefManager.savePreferences()
                showCategoryDialog = false
            }
        )
    }

    if (showLanguageDialog) {
        val defaultLangs = listOf("Hindi", "English", "Tamil", "Telugu", "Malayalam", "Kannada", "Bengali", "Marathi", "Gujarati", "Punjabi", "Urdu", "Odia", "Assamese")
        val availableLangs = remember(channels) {
            val detected = channels.flatMap { it.language?.split(",")?.map { l -> l.trim() } ?: emptyList() }
            (detected + defaultLangs).filter { it.isNotEmpty() }.distinct().sorted()
        }
        MultiSelectFilterDialog(
            title = "Languages", options = availableLangs, selectedOptions = selectedLanguages,
            onDismiss = { showLanguageDialog = false },
            onConfirm = {
                viewModel.selectedLanguages.value = it
                prefManager.myPrefs.omniSelectedLanguages = gson.toJson(it)
                prefManager.savePreferences()
                showLanguageDialog = false
            },
            onReset = {
                viewModel.selectedLanguages.value = emptySet()
                prefManager.myPrefs.omniSelectedLanguages = "[]"
                prefManager.savePreferences()
                showLanguageDialog = false
            }
        )
    }

    if (showGridColumnDialog) {
        val maxCols = 12
        val options = listOf("Auto") + (2..maxCols).map { it.toString() }
        val currentSelection = if (gridColumnCount <= 0) "Auto" else gridColumnCount.toString()
        MultiSelectFilterDialog(
            title = "Grid Columns", options = options, selectedOptions = setOf(currentSelection), singleSelect = true,
            onDismiss = { showGridColumnDialog = false },
            onConfirm = { selected ->
                val selectedStr = selected.firstOrNull() ?: "Auto"
                val newCount = if (selectedStr == "Auto") 0 else selectedStr.toIntOrNull() ?: 0
                gridColumnCount = newCount
                prefManager.myPrefs.omniGridColumnCount = newCount
                prefManager.savePreferences()
                settingsUpdateTrigger++
                showGridColumnDialog = false
            }
        )
    }

    if (showAutoOpenServerDialog) {
        AutoOpenServerDialog(
            currentAutoOpen = autoOpenServerName,
            onDismiss = { showAutoOpenServerDialog = false },
            onSelect = { selectedServer ->
                autoOpenServerName = selectedServer
                prefManager.myPrefs.omniAutoOpenServer = selectedServer
                prefManager.savePreferences()
                if (selectedServer == FAVORITES_SERVER_URL || selectedServer.equals("Favorites", ignoreCase = true)) {
                    currentServer = favoriteServer
                    viewModel.favoritesOnly.value = true
                }
                settingsUpdateTrigger++
                showAutoOpenServerDialog = false
            }
        )
    }

    if (showDefaultUiDialog) {
        OmniDefaultUiDialog(
            currentPackage = prefManager.myPrefs.iptvAppPackageName,
            onDismiss = { showDefaultUiDialog = false },
            onSelect = { pkg, label ->
                prefManager.myPrefs.iptvAppPackageName = pkg
                prefManager.myPrefs.iptvAppName = label
                prefManager.myPrefs.iptvAppLaunchActivity = ""
                prefManager.savePreferences()
                defaultUiLabel = omniDefaultUiLabel(pkg, label)
                settingsUpdateTrigger++
                Toast.makeText(context, "Default UI: $label - applies on next app start", Toast.LENGTH_SHORT).show()
                showDefaultUiDialog = false
            }
        )
    }

    if (showLogDialog) {
        LogViewerDialog(
            onDismiss = { showLogDialog = false },
            onCopy = {
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                val clip = ClipData.newPlainText("App Logs", LogCollector.getLogs())
                clipboard.setPrimaryClip(clip)
                Toast.makeText(context, "Logs copied to clipboard", Toast.LENGTH_SHORT).show()
            },
            onClear = {
                LogCollector.clear()
                Toast.makeText(context, "Logs cleared", Toast.LENGTH_SHORT).show()
            }
        )
    }

    if (showImportDialog) {
        OmniImportCredentialsDialog(context = context, onDismiss = { showImportDialog = false })
    }

    if (showPlayerSettingsDialog) {
        OmniPlayerSettingsDialog(
            prefManager = prefManager,
            availableServers = availableServers,
            currentServer = currentServer,
            availableCategories = allAvailableCategories,
            onServerSelected = { server ->
                if (currentServer.url != server.url) currentServer = server
            },
            onDismiss = { showPlayerSettingsDialog = false },
            onSettingsChanged = {
                val autoOpen = prefManager.myPrefs.omniAutoOpenServer
                if (autoOpen == FAVORITES_SERVER_URL || autoOpen?.equals("Favorites", ignoreCase = true) == true) {
                    currentServer = favoriteServer
                    viewModel.favoritesOnly.value = true
                }
                settingsUpdateTrigger++
                favoriteRefreshTick++
            },
            onShowAppLogs = {
                showLogDialog = true
            }
        )
    }
}




@SuppressLint("ConfigurationScreenWidthHeight")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OmniCatchupOverlay(
    channel: OmniChannel,
    localPORT: Int,
    onClose: () -> Unit,
    context: Context,
    preferenceManager: SkySharedPref,
    onPlayChannel: (OmniChannel) -> Unit,
    filteredChannels: List<OmniChannel>
) {
    var selectedOffset by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(true) }
    var epgList by remember { mutableStateOf<List<EpgProgram>>(emptyList()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var resolvingProgramSrno by remember { mutableStateOf<Long?>(null) }

    val coroutineScope = rememberCoroutineScope()
    val initialFocusRequester = remember { FocusRequester() }

    BackHandler { onClose() }

    LaunchedEffect(selectedOffset, channel.id) {
        loading = true
        errorMsg = null
        try {
            withContext(Dispatchers.IO) {
                val channelId = channel.id ?: ""
                val isHttps = preferenceManager.myPrefs.isHTTPS
                val localBaseURL = "${if (isHttps) "https" else "http"}://127.0.0.1:$localPORT"

                val urlString = "$localBaseURL/epg/$channelId/$selectedOffset"
                val connection = URL(urlString).openConnection() as HttpURLConnection

                if (connection is javax.net.ssl.HttpsURLConnection) {
                    val trustAllCerts = arrayOf<javax.net.ssl.TrustManager>(object : javax.net.ssl.X509TrustManager {
                        @SuppressLint("TrustAllX509TrustManager")
                        override fun checkClientTrusted(chain: Array<out java.security.cert.X509Certificate>?, authType: String?) {}
                        @SuppressLint("TrustAllX509TrustManager")
                        override fun checkServerTrusted(chain: Array<out java.security.cert.X509Certificate>?, authType: String?) {}
                        override fun getAcceptedIssuers(): Array<java.security.cert.X509Certificate> = arrayOf()
                    })
                    val sslContext = javax.net.ssl.SSLContext.getInstance("TLS")
                    sslContext.init(null, trustAllCerts, java.security.SecureRandom())
                    connection.sslSocketFactory = sslContext.socketFactory
                    connection.hostnameVerifier = javax.net.ssl.HostnameVerifier { _, _ -> true }
                }
                connection.connectTimeout = 5000
                connection.readTimeout = 5000


                val response = connection.inputStream.reader().use { reader ->
                    Gson().fromJson(reader, EpgResponse::class.java)
                }

                val currentTime = System.currentTimeMillis()
                val parsedEpg = response.epg.map { program ->
                    val start = if (program.startEpoch < 100000000000L) program.startEpoch * 1000 else program.startEpoch
                    val end = if (program.endEpoch < 100000000000L) program.endEpoch * 1000 else program.endEpoch
                    program.copy(startEpoch = start, endEpoch = end)
                }
                val pastAndLive = parsedEpg.filter { it.startEpoch <= currentTime }
                var finalEpg = if (selectedOffset == 0) {
                    val liveShow = pastAndLive.find { currentTime >= it.startEpoch && currentTime <= it.endEpoch }
                    if (liveShow != null) {
                        val otherShows = pastAndLive.filter { it.srno != liveShow.srno }.reversed()
                        listOf(liveShow) + otherShows
                    } else {
                        val liveTvProgram = EpgProgram(
                            srno = -1L, showId = "live_fallback", showtime = "LIVE", showname = "LIVE TV",
                            description = "Watch Live Stream", duration = 0, endtime = "", channel_name = channel.name ?: "",
                            episodeThumbnail = "", episodePoster = "", startEpoch = System.currentTimeMillis() - 1000, endEpoch = System.currentTimeMillis() + 3600 * 1000
                        )
                        listOf(liveTvProgram) + pastAndLive.reversed()
                    }
                } else {
                    pastAndLive.reversed()
                }

                if (finalEpg.isEmpty()) {
                    finalEpg = listOf(
                        EpgProgram(
                            srno = -1L, showId = "live_fallback", showtime = "LIVE", showname = "LIVE TV",
                            description = "Watch Live Stream", duration = 0, endtime = "", channel_name = channel.name ?: "",
                            episodeThumbnail = "", episodePoster = "", startEpoch = System.currentTimeMillis() - 1000, endEpoch = System.currentTimeMillis() + 3600 * 1000
                        )
                    )
                }

                withContext(Dispatchers.Main) {
                    epgList = finalEpg
                    loading = false
                }
            }
        } catch (e: Exception) {
            Log.e("OmniCatchup", "Error fetching EPG", e)
            val fallbackLive = EpgProgram(
                srno = -1L, showId = "live_fallback", showtime = "LIVE", showname = "LIVE TV",
                description = "Watch Live Stream (EPG unavailable)", duration = 0, endtime = "", channel_name = channel.name ?: "",
                episodeThumbnail = "", episodePoster = "", startEpoch = System.currentTimeMillis() - 1000, endEpoch = System.currentTimeMillis() + 3600 * 1000
            )
            withContext(Dispatchers.Main) {
                epgList = listOf(fallbackLive)
                errorMsg = null
                loading = false
            }
        }
    }

    LaunchedEffect(Unit) {
        delay(100)
        try { initialFocusRequester.requestFocus() } catch (_: Exception) {}
    }

    val dayOffsets = (0 downTo -7).toList()
    val dateFormat = SimpleDateFormat("EEE, MMM d", Locale.getDefault())
    val todayCal = Calendar.getInstance()
    val isTv = LocalConfiguration.current.screenWidthDp >= 600

    val isHttps = preferenceManager.myPrefs.isHTTPS
    val localBaseURL = "${if (isHttps) "https" else "http"}://127.0.0.1:$localPORT"

    Box(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).zIndex(100f).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}.focusGroup()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                var isBackFocused by remember { mutableStateOf(false) }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.size(36.dp).focusRequester(initialFocusRequester).onFocusChanged { isBackFocused = it.isFocused }.background(if (isBackFocused) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else Color.Transparent, CircleShape).border(1.dp, if (isBackFocused) MaterialTheme.colorScheme.primary else Color.Transparent, CircleShape)
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onSurface)
                }
                Spacer(modifier = Modifier.width(8.dp))
                val catchupLogoPainter = rememberOmniLogoPainter(
                    rawLogo = channel.logo,
                    localBaseUrl = localBaseURL,
                    useOfficialLogos = preferenceManager.myPrefs.omniUseOfficialLogos
                )
                Image(painter = catchupLogoPainter, contentDescription = channel.name, modifier = Modifier.size(32.dp).clip(RoundedCornerShape(6.dp)), contentScale = ContentScale.Fit)
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = channel.name ?: "", color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(text = "Catchup Guide", color = MaterialTheme.colorScheme.primary.copy(alpha = 0.75f), fontSize = 11.sp)
                }
            }

            LazyRow(
                modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(dayOffsets) { offset ->
                    val cal = todayCal.clone() as Calendar
                    cal.add(Calendar.DAY_OF_YEAR, offset)
                    val label = when (offset) {
                        0 -> "Today"
                        -1 -> "Yesterday"
                        else -> dateFormat.format(cal.time)
                    }
                    val isSelected = offset == selectedOffset
                    var isFocused by remember { mutableStateOf(false) }
                    FilterChip(
                        selected = isSelected, onClick = { selectedOffset = offset }, label = { Text(label, fontSize = 12.sp) }, shape = RoundedCornerShape(8.dp), modifier = Modifier.onFocusChanged { isFocused = it.isFocused },
                        border = FilterChipDefaults.filterChipBorder(enabled = true, selected = isSelected, borderColor = if (isFocused) MaterialTheme.colorScheme.primary else Color.Transparent, selectedBorderColor = if (isFocused) MaterialTheme.colorScheme.primary else Color.Transparent, borderWidth = 2.dp, selectedBorderWidth = 2.dp),
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MaterialTheme.colorScheme.primary, selectedLabelColor = MaterialTheme.colorScheme.onPrimary, containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))

            when {
                loading -> Box(Modifier.fillMaxSize().weight(1f), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = MaterialTheme.colorScheme.primary) }
                errorMsg != null -> Box(Modifier.fillMaxSize().weight(1f), contentAlignment = Alignment.Center) { Text(errorMsg!!, color = MaterialTheme.colorScheme.error, fontSize = 14.sp) }
                epgList.isEmpty() -> Box(Modifier.fillMaxSize().weight(1f), contentAlignment = Alignment.Center) { Text("No shows available for this day", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f), fontSize = 14.sp) }
                else -> {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = if (isTv) 320.dp else 280.dp), modifier = Modifier.fillMaxSize().weight(1f), contentPadding = PaddingValues(8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        itemsIndexed(
                            items = epgList,
                            key = { _, program -> program.srno },
                            contentType = { _, _ -> "catchup_item" }
                        ) { _, program ->
                            val currentTime = System.currentTimeMillis()
                            val isLive = currentTime >= program.startEpoch && currentTime <= program.endEpoch
                            OmniCatchupTile(
                                program = program, isLive = isLive, isTv = isTv, localPORT = localPORT, isResolving = (resolvingProgramSrno == program.srno),
                                isHTTPS =preferenceManager.myPrefs.isHTTPS,
                                onClick = {
                                    if (isLive) {
                                        onPlayChannel(channel)
                                    } else {
                                        if (resolvingProgramSrno != null) return@OmniCatchupTile
                                        resolvingProgramSrno = program.srno
                                        coroutineScope.launch {
                                            val videoUrl = "$localBaseURL/catchup/render/${channel.id}?start=${program.startEpoch}&end=${program.endEpoch}&srno=${program.srno}"
//                                            val videoUrl = "http://127.0.0.1:$localPORT/catchup/render/${channel.id}?start=${program.startEpoch}&end=${program.endEpoch}&srno=${program.srno}"
                                            val resolved = resolveCatchupStream(context, videoUrl)
                                            resolvingProgramSrno = null
                                            if (resolved != null) {
                                                val catchupChannel = OmniChannel(
                                                    id = channel.id, name = "[Catchup] ${program.showname}", group = channel.group, logo = channel.logo,
                                                    url = resolved.playUrl, m3u8Url = if (!resolved.playUrl.contains(".mpd")) resolved.playUrl else null, mpdUrl = if (resolved.playUrl.contains(".mpd")) resolved.playUrl else null,
                                                    licenseUrl = resolved.licenseUrl, headers = (channel.headers ?: emptyMap()) + mapOf("catchup_web_url" to videoUrl)
                                                )
                                                onPlayChannel(catchupChannel)
                                            } else {
                                                val intent = Intent(context, WebPlayerActivity::class.java).apply {
                                                    putExtra("startup_url", videoUrl)
                                                    putExtra("target_channel_id", channel.id ?: "")
                                                }
                                                context.startActivity(intent)
                                            }
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}




@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun OmniChannelGridItem(
    channel: OmniChannel,
    isFavorite: Boolean,
    modifier: Modifier = Modifier,
    isLeftmost: Boolean = false,
    onLeftKey: (() -> Unit)? = null,
    onFocusGained: (() -> Unit)? = null,
    onSelected: () -> Unit,
    onLongClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (isFocused) 1.1f else 1.0f)
    var itemXPosition by remember { mutableFloatStateOf(-1f) }

    val scope = rememberCoroutineScope()
    var keyPressJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    var isLongPressHandled by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val isTv = remember { DeviceUtils.isTvDevice(context) }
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


    Box(
        modifier = modifier
            .fillMaxWidth()
            .scale(scale)
            .onGloballyPositioned { coordinates ->
                itemXPosition = coordinates.positionInParent().x
            }
            .onFocusChanged {
                isFocused = it.isFocused
                if (it.isFocused) {
                    onFocusGained?.invoke()
                }
            }
            .clip(RoundedCornerShape(8.dp))
            .background(if (isFocused) MaterialTheme.colorScheme.primary.copy(alpha = 0.1f) else Color.Transparent)
            .border(2.dp, if (isFocused) MaterialTheme.colorScheme.primary else Color.Transparent, RoundedCornerShape(8.dp))

            .onPreviewKeyEvent { event ->
                if (event.key == Key.DirectionLeft && event.type == KeyEventType.KeyDown) {
                    val isSidebarDpadEnabled = prefManager.myPrefs.omniEnableSidebarDpad
                    val isAtLeftBoundary = isLeftmost && (itemXPosition < 0f || itemXPosition in 0f..35f)
                    if (isSidebarDpadEnabled && isAtLeftBoundary && onLeftKey != null) {
                        onLeftKey()
                        return@onPreviewKeyEvent true
                    }
                }
                val isActionKey = event.key == Key.Enter || event.key == Key.NumPadEnter || event.key == Key.DirectionCenter
                if (isActionKey) {
                    when (event.type) {
                        KeyEventType.KeyDown -> {


                            if (keyPressJob == null) {
                                isLongPressHandled = false
                                keyPressJob = scope.launch {
                                    kotlinx.coroutines.delay(500)
                                    isLongPressHandled = true
                                    onLongClick()
                                }
                            }
                            return@onPreviewKeyEvent true
                        }
                        KeyEventType.KeyUp -> {
                            keyPressJob?.cancel()
                            keyPressJob = null
                            if (!isLongPressHandled) {
                                onSelected()
                            }
                            isLongPressHandled = false
                            return@onPreviewKeyEvent true
                        }
                    }
                }
                false
            }

            .combinedClickable(
                onClick = onSelected,
                onLongClick = onLongClick
            )
            .padding(4.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Image(
                    painter = logoPainter,
                    contentDescription = channel.name,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1.6f)
                        .clip(RoundedCornerShape(6.dp))
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)),
                    contentScale = ContentScale.Fit
                )
                if (channel.name?.contains("HD", ignoreCase = true) == true) {

                    val badgeBg = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f)
                    val redAccent = Color(0xFFD32F2F)

                    Surface(
                        color = badgeBg,
                        shape = RoundedCornerShape(4.dp),
                        border = BorderStroke(1.dp, redAccent),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                    ) {
                        Text(
                            text = "HD",
                            color = redAccent,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.5.sp,

                            style = androidx.compose.ui.text.TextStyle(
                                platformStyle = androidx.compose.ui.text.PlatformTextStyle(
                                    includeFontPadding = false
                                ),
                                lineHeight = 8.sp
                            ),

                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                }
                if (isFavorite) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f),
                        shape = CircleShape,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = "Favorite",
                            tint = Color(0xFFFFB300),
                            modifier = Modifier
                                .padding(3.dp)
                                .size(14.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = channel.name ?: "Unknown Channel",
                color = MaterialTheme.colorScheme.onBackground,
                fontSize = if (isTv) 12.sp else 13.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                textAlign = TextAlign.Center,
                lineHeight = if (isTv) 15.sp else 17.sp,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}




@Composable
fun OmniFilterPill(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val context = LocalContext.current
    val isTv = remember { DeviceUtils.isTvDevice(context) }
    var focused by remember { mutableStateOf(false) }
    val primary = MaterialTheme.colorScheme.primary
    val contentColor = MaterialTheme.colorScheme.onSurface
    Surface(
        modifier = modifier
            .height(if (isTv) 28.dp else 34.dp)
            .then(if (enabled) Modifier.onFocusChanged { focused = it.isFocused } else Modifier)
            .alpha(if (enabled) 1f else 0.35f)
            .clickable(enabled = enabled) { onClick() },
        shape = RoundedCornerShape(if (isTv) 14.dp else 17.dp),
        color = if (active || focused) primary.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(
            if (active || focused) 2.dp else 1.dp,
            if (active || focused) primary else MaterialTheme.colorScheme.outline
        )
    ) {
        Row(
            modifier = Modifier.fillMaxHeight().padding(start = if (isTv) 10.dp else 12.dp, end = if (isTv) 6.dp else 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                fontSize = if (isTv) 11.sp else 12.sp,
                color = contentColor
            )
            Spacer(modifier = Modifier.width(2.dp))
            Icon(
                Icons.Default.ArrowDropDown,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(if (isTv) 14.dp else 18.dp)
            )
        }
    }
}




@Composable
fun OmniDrawerSectionLabel(text: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), thickness = 1.dp, modifier = Modifier.weight(1f))
        Text(
            text = text,
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
            modifier = Modifier.padding(horizontal = 8.dp)
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), thickness = 1.dp, modifier = Modifier.weight(1f))
    }
}




@Composable
fun OmniSettingsToggle(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 0.dp)
            .onFocusChanged { isFocused = it.isFocused }
            .clip(RoundedCornerShape(6.dp))
            .background(if (isFocused) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else Color.Transparent)
            .border(1.dp, if (isFocused) MaterialTheme.colorScheme.primary else Color.Transparent, RoundedCornerShape(6.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 8.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            color = if (isFocused) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
            fontSize = 11.sp,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = null,
            modifier = Modifier.scale(0.7f),
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = MaterialTheme.colorScheme.primary
            )
        )
    }
}




@Composable
fun OmniSettingsActionItem(
    label: String,
    icon: ImageVector,
    enabled: Boolean,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 0.dp)
            .then(if (enabled) Modifier.onFocusChanged { isFocused = it.isFocused } else Modifier)
            .clip(RoundedCornerShape(6.dp))
            .background(if (enabled && isFocused) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else Color.Transparent)
            .border(1.dp, if (enabled && isFocused) MaterialTheme.colorScheme.primary else Color.Transparent, RoundedCornerShape(6.dp))
            .alpha(if (enabled) 1f else 0.35f)
            .clickable(enabled = enabled) { onClick() }
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            icon, null,
            tint = if (isFocused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            label,
            color = if (isFocused) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
            fontSize = 11.sp
        )
    }
}




@Composable
fun MultiSelectFilterDialog(
    title: String,
    options: List<String>,
    selectedOptions: Set<String>,
    singleSelect: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: (Set<String>) -> Unit,
    onReset: (() -> Unit)? = null
) {
    var currentSelection by remember { mutableStateOf(selectedOptions) }
    val configuration = LocalConfiguration.current
    val screenWidth = configuration.screenWidthDp
    val screenHeight = configuration.screenHeightDp


    val columnCount = when {
        screenWidth >= 900 -> if (options.size > 12) 4 else 3
        screenWidth >= 600 -> if (options.size > 8) 3 else 2
        else -> if (options.size > 6) 2 else 1
    }

    val dialogWidthFraction = when {
        screenWidth >= 900 -> 0.78f
        screenWidth >= 600 -> 0.85f
        else -> 0.94f
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color.Transparent,
            modifier = Modifier
                .fillMaxWidth(dialogWidthFraction)
                .wrapContentHeight()
                .padding(horizontal = 8.dp, vertical = 12.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF1B1D22).copy(alpha = 0.98f),
                                Color(0xFF101216).copy(alpha = 0.98f)
                            )
                        )
                    )
                    .border(1.dp, Color.Cyan.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = title,
                                fontSize = 16.sp,
                                color = Color.Cyan,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.4.sp
                            )
                            if (!singleSelect && currentSelection.isNotEmpty()) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Surface(
                                    color = Color.Cyan.copy(alpha = 0.2f),
                                    shape = CircleShape
                                ) {
                                    Text(
                                        text = "${currentSelection.size}",
                                        color = Color.Cyan,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }


                        if (!singleSelect && options.isNotEmpty()) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                TextButton(
                                    onClick = {
                                        currentSelection = if (currentSelection.size == options.size) emptySet() else options.toSet()
                                    },
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                    modifier = Modifier.height(26.dp)
                                ) {
                                    Text(
                                        text = if (currentSelection.size == options.size) "Clear All" else "Select All",
                                        fontSize = 11.sp,
                                        color = Color.Cyan.copy(alpha = 0.85f),
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(top = 6.dp, bottom = 8.dp),
                        color = Color.Cyan.copy(alpha = 0.2f),
                        thickness = 1.dp
                    )


                    LazyVerticalGrid(
                        columns = GridCells.Fixed(columnCount),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = (screenHeight * 0.65f).dp),
                        contentPadding = PaddingValues(vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        items(
                            items = options,
                            key = { it },
                            contentType = { "filter_item" }
                        ) { option ->
                            FilterItemRow(
                                label = option,
                                isSelected = currentSelection.contains(option),
                                singleSelect = singleSelect,
                                onToggle = { selected ->
                                    if (singleSelect) {
                                        if (selected) {
                                            onConfirm(setOf(option))
                                        } else {
                                            onConfirm(emptySet())
                                        }
                                    } else {
                                        currentSelection = if (selected) {
                                            currentSelection + option
                                        } else {
                                            currentSelection - option
                                        }
                                    }
                                }
                            )
                        }
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(top = 8.dp, bottom = 8.dp),
                        color = Color.Cyan.copy(alpha = 0.2f),
                        thickness = 1.dp
                    )


                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (onReset != null) {
                            DialogActionButton(
                                text = "Reset",
                                baseColor = Color(0xFFFF5252),
                                onClick = onReset
                            )
                            Spacer(modifier = Modifier.weight(1f))
                        }

                        DialogActionButton(
                            text = "Cancel",
                            baseColor = Color.Cyan,
                            isFilled = false,
                            onClick = onDismiss
                        )

                        if (!singleSelect) {
                            Spacer(modifier = Modifier.width(8.dp))
                            DialogActionButton(
                                text = "Apply",
                                baseColor = Color.Cyan,
                                isFilled = true,
                                onClick = { onConfirm(currentSelection) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FilterItemRow(
    label: String,
    isSelected: Boolean,
    singleSelect: Boolean = false,
    onToggle: (Boolean) -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }

    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.04f else 1.0f,
        animationSpec = tween(150),
        label = "row_scale"
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
            .onFocusChanged { isFocused = it.isFocused }
            .clickable { onToggle(!isSelected) },
        shape = RoundedCornerShape(8.dp),
        color = when {
            isFocused -> Color.Cyan.copy(alpha = 0.28f)
            isSelected -> Color.Cyan.copy(alpha = 0.15f)
            else -> Color.White.copy(alpha = 0.04f)
        },
        border = BorderStroke(
            width = if (isFocused) 2.dp else if (isSelected) 1.dp else 0.5.dp,
            color = when {
                isFocused -> Color.Cyan
                isSelected -> Color.Cyan.copy(alpha = 0.7f)
                else -> Color.White.copy(alpha = 0.12f)
            }
        )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
        ) {

            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(if (singleSelect) CircleShape else RoundedCornerShape(4.dp))
                    .background(
                        if (isSelected) Color.Cyan else Color.Transparent
                    )
                    .border(
                        1.dp,
                        if (isSelected) Color.Cyan else if (isFocused) Color.White else Color.Gray.copy(alpha = 0.5f),
                        if (singleSelect) CircleShape else RoundedCornerShape(4.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = Color.Black,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            Text(
                text = label,
                color = if (isFocused || isSelected) Color.Cyan else Color.White,
                fontSize = 12.sp,
                fontWeight = if (isSelected || isFocused) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun DialogActionButton(
    text: String,
    baseColor: Color,
    onClick: () -> Unit,
    isFilled: Boolean = false
) {
    var isFocused by remember { mutableStateOf(false) }

    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.05f else 1.0f,
        animationSpec = tween(120),
        label = "btn_scale"
    )

    val textColor = when {
        isFilled && isFocused -> Color.White
        isFilled -> Color.Black
        isFocused -> baseColor
        else -> Color.White.copy(alpha = 0.8f)
    }

    val bgColor = when {
        isFilled && isFocused -> baseColor.copy(alpha = 0.85f)
        isFilled -> baseColor
        isFocused -> baseColor.copy(alpha = 0.18f)
        else -> Color.Transparent
    }

    Box(
        modifier = Modifier
            .scale(scale)
            .clip(RoundedCornerShape(6.dp))
            .onFocusChanged { isFocused = it.isFocused }
            .background(bgColor)
            .border(
                width = if (isFocused) 1.5.dp else 1.dp,
                color = if (isFocused || !isFilled) baseColor else Color.Transparent,
                shape = RoundedCornerShape(6.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = textColor,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp
        )
    }
}

@Composable
fun OmniCatchupTile(
    program: EpgProgram,
    isLive: Boolean,
    isTv: Boolean,
    localPORT: Int,
    isResolving: Boolean,
    isHTTPS:Boolean,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(10.dp)

    val localBaseURL = "${if (isHTTPS) "https" else "http"}://127.0.0.1:$localPORT"

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .onFocusChanged { focused = it.isFocused }
            .border(2.dp, if (focused) MaterialTheme.colorScheme.primary else Color.Transparent, shape)
            .clickable(enabled = !isResolving, onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = if (focused) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
            else MaterialTheme.colorScheme.surface
        ),
        shape = shape,
        elevation = CardDefaults.cardElevation(defaultElevation = if (focused) 6.dp else 1.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(if (isTv) 100.dp else 80.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
            ) {
                if (program.episodePoster.isNotBlank()) {
                    val context = LocalContext.current
                    val posterUrl = "$localBaseURL/jtvposter/${program.episodePoster}"
                    val posterReq = remember(posterUrl) {
                        ImageRequest.Builder(context)
                            .data(posterUrl)
                            .crossfade(true)
                            .memoryCachePolicy(CachePolicy.ENABLED)
                            .diskCachePolicy(CachePolicy.ENABLED)
                            .build()
                    }
                    AsyncImage(
                        model = posterReq,
                        contentDescription = program.showname,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f),
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
                if (isLive) {
                    Surface(
                        color = Color.Red,
                        shape = RoundedCornerShape(3.dp),
                        modifier = Modifier.align(Alignment.TopStart).padding(3.dp)
                    ) {
                        Text("LIVE", color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp))
                    }
                }
                if (isResolving) {
                    Box(
                        modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.5f)),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = program.showname,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (program.description.isNotBlank()) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = program.description,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        fontSize = 11.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "${program.showtime} – ${program.endtime}",
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

suspend fun resolveCatchupStream(context: Context, renderUrl: String): ResolvedCatchupStream? {
    return withContext(Dispatchers.IO) {
        try {
            val connection = URL(renderUrl).openConnection() as HttpURLConnection

            // --> ADD THIS SSL BYPASS here as well:
            if (connection is javax.net.ssl.HttpsURLConnection) {
                val trustAllCerts = arrayOf<javax.net.ssl.TrustManager>(object : javax.net.ssl.X509TrustManager {
                    override fun checkClientTrusted(chain: Array<out java.security.cert.X509Certificate>?, authType: String?) {}
                    override fun checkServerTrusted(chain: Array<out java.security.cert.X509Certificate>?, authType: String?) {}
                    override fun getAcceptedIssuers(): Array<java.security.cert.X509Certificate> = arrayOf()
                })
                val sslContext = javax.net.ssl.SSLContext.getInstance("TLS")
                sslContext.init(null, trustAllCerts, java.security.SecureRandom())
                connection.sslSocketFactory = sslContext.socketFactory
                connection.hostnameVerifier = javax.net.ssl.HostnameVerifier { _, _ -> true }
            }

            connection.connectTimeout = 5000
            connection.readTimeout = 5000
            val html = connection.inputStream.bufferedReader().use { it.readText() }
            val cleanHtml = html.replace("\\u0026", "&").replace("\\/", "/")

            val playUrlRegex = """player\.load\(\s*["']([^"']+)["']\s*\)""".toRegex()
            val licenseUrlRegex = """const licenseUrl\s*=\s*["']([^"']+)["']""".toRegex()

            var playUrlMatch = playUrlRegex.find(cleanHtml)?.groupValues?.get(1)
            var licenseUrlMatch = licenseUrlRegex.find(cleanHtml)?.groupValues?.get(1)

            if (playUrlMatch == null) {
                val hlsRegex = """src:\s*["']([^"']+)["']""".toRegex()
                playUrlMatch = hlsRegex.find(cleanHtml)?.groupValues?.get(1)
            }

            if (playUrlMatch != null) {
                // --> UPDATE localBase GENERATION
                val prefs = SkySharedPref.getInstance(context).myPrefs
                val isHttps = prefs.isHTTPS // or .isHTTPS
                val localBase = "${if (isHttps) "https" else "http"}://127.0.0.1:${prefs.jtvGoServerPort}"

                val absolutePlayUrl = if (playUrlMatch.startsWith("/")) "$localBase$playUrlMatch" else playUrlMatch
                val absoluteLicenseUrl = licenseUrlMatch?.let {
                    if (it.isBlank()) null
                    else if (it.startsWith("/")) "$localBase$it"
                    else it
                }
                ResolvedCatchupStream(absolutePlayUrl, absoluteLicenseUrl)
            } else {
                null
            }
        } catch (e: Exception) {
            Log.e("OmniCatchup", "Error resolving catchup stream", e)
            null
        }
    }
}
suspend fun resolveCatchupStream2(context: Context, renderUrl: String): ResolvedCatchupStream? {
    return withContext(Dispatchers.IO) {
        try {
            val connection = URL(renderUrl).openConnection() as HttpURLConnection
            connection.applyTrustAllSslIfHttps()
            connection.connectTimeout = 5000
            connection.readTimeout = 5000
            val html = connection.inputStream.bufferedReader().use { it.readText() }
            val cleanHtml = html.replace("\\u0026", "&").replace("\\/", "/")

            val playUrlRegex = """player\.load\(\s*["']([^"']+)["']\s*\)""".toRegex()
            val licenseUrlRegex = """const licenseUrl\s*=\s*["']([^"']+)["']""".toRegex()

            var playUrlMatch = playUrlRegex.find(cleanHtml)?.groupValues?.get(1)
            var licenseUrlMatch = licenseUrlRegex.find(cleanHtml)?.groupValues?.get(1)

            if (playUrlMatch == null) {
                val hlsRegex = """src:\s*["']([^"']+)["']""".toRegex()
                playUrlMatch = hlsRegex.find(cleanHtml)?.groupValues?.get(1)
            }

            if (playUrlMatch != null) {
                val prefs = SkySharedPref.getInstance(context).myPrefs
                val isHttps = prefs.isHTTPS
                val localBase = "${if (isHttps) "https" else "http"}://127.0.0.1:${prefs.jtvGoServerPort}"
                val absolutePlayUrl = if (playUrlMatch.startsWith("/")) "$localBase$playUrlMatch" else playUrlMatch
                val absoluteLicenseUrl = licenseUrlMatch?.let {
                    if (it.isBlank()) null
                    else if (it.startsWith("/")) "$localBase$it"
                    else it
                }
                ResolvedCatchupStream(
                    ensureCorrectScheme(absolutePlayUrl, isHttps),
                    ensureCorrectScheme(absoluteLicenseUrl, isHttps)
                )
            } else {
                null
            }
        } catch (e: Exception) {
            Log.e("OmniCatchup", "Error resolving catchup stream", e)
            null
        }
    }
}

data class ResolvedCatchupStream(
    val playUrl: String,
    val licenseUrl: String?
)




@Composable
fun OmniImportCredentialsDialog(
    context: Context,
    onDismiss: () -> Unit
) {
    var importContent by remember { mutableStateOf("") }
    var isImportFocused by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val prefManager = remember { SkySharedPref.getInstance(context) }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let {
            scope.launch {
                try {
                    val inputStream = context.contentResolver.openInputStream(uri)
                    if (inputStream != null) {
                        val content = inputStream.bufferedReader().use { it.readText() }
                        inputStream.close()
                        importContent = content
                        statusMessage = "Credentials loaded! Click Save & Login."
                    }
                } catch (e: Exception) {
                    statusMessage = "Error reading file: ${e.message}"
                }
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true)
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Import Jio Credentials",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "Paste TOML/JSON credentials or pick file",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = { importLauncher.launch(arrayOf("*/*")) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Select Credentials File")
                }

                Spacer(modifier = Modifier.height(12.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                        .padding(8.dp)
                ) {
                    BasicTextField(
                        value = importContent,
                        onValueChange = { importContent = it },
                        textStyle = TextStyle(
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier
                            .fillMaxSize()
                            .onFocusChanged { isImportFocused = it.isFocused },
                        singleLine = false,
                        maxLines = 15
                    )
                    if (importContent.isEmpty()) {
                        Text(
                            text = "Paste TOML [data] block or JSON credentials here...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel")
                    }

                    Button(
                        onClick = {
                            if (importContent.isBlank()) {
                                statusMessage = "Please paste credentials TOML/JSON"
                            } else {
                                val success = saveJioCredentials(context, importContent)
                                if (success) {
                                    statusMessage = "Credentials saved! Restarting server..."
                                    Toast.makeText(context, "Credentials imported! Restarting server...", Toast.LENGTH_LONG).show()


                                    val stopIntent = Intent(context, BinaryService::class.java).apply {
                                        action = BinaryService.ACTION_STOP_BINARY
                                    }
                                    context.startService(stopIntent)


                                    scope.launch(Dispatchers.IO) {
                                        var waited = 0
                                        while (BinaryService.isRunning && waited < 4000) {
                                            delay(100)
                                            waited += 100
                                        }
                                        val startIntent = Intent(context, BinaryService::class.java).apply {
                                            putExtra(
                                                "binaryFileLocation",
                                                prefManager.myPrefs.jtvGoBinaryName?.let {
                                                    File(context.filesDir, it).absolutePath
                                                }
                                            )
                                        }
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                            context.startForegroundService(startIntent)
                                        } else {
                                            context.startService(startIntent)
                                        }
                                    }
                                    onDismiss()
                                } else {
                                    statusMessage = "Failed to parse credentials"
                                }
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Save & Login")
                    }
                }

                if (statusMessage != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = statusMessage!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (statusMessage!!.contains("saved")) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

fun saveJioCredentials(context: Context, input: String): Boolean {
    return try {
        val trimmed = input.trim()
        val keyMap = mutableMapOf<String, String>()

        if (trimmed.startsWith("{")) {
            val gson = Gson()
            val parsedMap = gson.fromJson(trimmed, Map::class.java)
            parsedMap.forEach { (k, v) ->
                if (k != null && v != null) {
                    keyMap[k.toString()] = v.toString()
                }
            }
        } else {
            trimmed.lines().forEach { line ->
                val lineTrimmed = line.trim()
                if (lineTrimmed.isNotEmpty() && !lineTrimmed.startsWith("#") && !lineTrimmed.startsWith("[") && lineTrimmed.contains("=")) {
                    val parts = lineTrimmed.split("=", limit = 2)
                    if (parts.size == 2) {
                        val key = parts[0].trim()
                        var value = parts[1].trim()
                        if ((value.startsWith("\"") && value.endsWith("\"")) || (value.startsWith("'") && value.endsWith("'"))) {
                            value = value.substring(1, value.length - 1)
                        }
                        keyMap[key] = value
                    }
                }
            }
        }

        if (keyMap.isEmpty()) return false

        val accessToken = keyMap["accessToken"] ?: keyMap["access_token"] ?: ""
        val ssoToken = keyMap["ssoToken"] ?: keyMap["sso_token"] ?: ""
        val crm = keyMap["crm"] ?: keyMap["crm_id"] ?: keyMap["subscriber_id"] ?: ""
        val deviceId = keyMap["deviceId"] ?: keyMap["device_id"] ?: ""
        val refreshToken = keyMap["refreshToken"] ?: keyMap["refresh_token"] ?: ""
        val uniqueId = keyMap["uniqueId"] ?: keyMap["unique_id"] ?: ""
        val lastSSOTokenRefreshTime = keyMap["lastSSOTokenRefreshTime"] ?: keyMap["last_sso_token_refresh_time"] ?: "${System.currentTimeMillis() / 1000}"
        val lastTokenRefreshTime = keyMap["lastTokenRefreshTime"] ?: keyMap["last_token_refresh_time"] ?: "${System.currentTimeMillis() / 1000}"

        if (accessToken.isNotEmpty()) { keyMap["accessToken"] = accessToken; keyMap["access_token"] = accessToken }
        if (ssoToken.isNotEmpty()) { keyMap["ssoToken"] = ssoToken; keyMap["sso_token"] = ssoToken }
        if (crm.isNotEmpty()) { keyMap["crm"] = crm; keyMap["crm_id"] = crm }
        if (deviceId.isNotEmpty()) { keyMap["deviceId"] = deviceId; keyMap["device_id"] = deviceId }
        if (refreshToken.isNotEmpty()) { keyMap["refreshToken"] = refreshToken; keyMap["refresh_token"] = refreshToken }
        if (uniqueId.isNotEmpty()) { keyMap["uniqueId"] = uniqueId; keyMap["unique_id"] = uniqueId }
        keyMap["lastSSOTokenRefreshTime"] = lastSSOTokenRefreshTime
        keyMap["lastTokenRefreshTime"] = lastTokenRefreshTime

        val gson = Gson()
        val jsonContent = gson.toJson(keyMap)

        val dir1 = File(context.filesDir, ".jiotv_go")
        if (!dir1.exists()) dir1.mkdirs()
        File(dir1, "jiotv_credentials_v2.json").writeText(jsonContent)
        File(dir1, "credentials.json").writeText(jsonContent)

        File(context.filesDir, "jiotv_credentials_v2.json").writeText(jsonContent)
        File(context.filesDir, "credentials.json").writeText(jsonContent)

        val tomlContent = buildString {
            append("[data]\n")
            keyMap.forEach { (k, v) ->
                append("  $k = \"$v\"\n")
            }
        }
        val loginDir = File(context.filesDir.parent, "files")
        loginDir.mkdirs()
        File(loginDir, "store_v4.toml").writeText(tomlContent)
        File(context.filesDir, "store_v4.toml").writeText(tomlContent)

        SkySharedPref.getInstance(context).reloadPreferences()

        true
    } catch (e: Exception) {
        Log.e("OmniImport", "Error saving imported credentials", e)
        false
    }
}

@Composable
fun LogViewerDialog(onDismiss: () -> Unit, onCopy: () -> Unit, onClear: () -> Unit) {
    var refreshTick by remember { mutableIntStateOf(0) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("App Logs", fontSize = 16.sp, color = MaterialTheme.colorScheme.primary) },
        text = {
            val logs = remember(refreshTick) { LogCollector.getLogs() }
            Box(modifier = Modifier.height(300.dp).fillMaxWidth().background(Color.Black).padding(8.dp)) {
                val scrollState = rememberScrollState()
                Text(
                    text = if (logs.isBlank()) "No logs yet." else logs,
                    color = Color.Green,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.verticalScroll(scrollState)
                )
            }
        },
        confirmButton = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.End) {
                var isClearLogsFocused by remember { mutableStateOf(false) }
                IconButton(
                    onClick = {
                        onClear()
                        refreshTick++
                    },
                    modifier = Modifier
                        .size(32.dp)
                        .onFocusChanged { isClearLogsFocused = it.isFocused }
                        .background(if (isClearLogsFocused) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else Color.Transparent, RoundedCornerShape(4.dp))
                        .border(1.dp, if (isClearLogsFocused) MaterialTheme.colorScheme.primary else Color.Transparent, RoundedCornerShape(4.dp))
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Clear logs",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                var isCopyFocused by remember { mutableStateOf(false) }
                Button(
                    onClick = onCopy,
                    colors = ButtonDefaults.buttonColors(containerColor = if (isCopyFocused) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .onFocusChanged { isCopyFocused = it.isFocused }
                        .border(1.dp, if (isCopyFocused) MaterialTheme.colorScheme.primary else Color.Transparent, ButtonDefaults.shape)
                ) {
                    Text("Copy", color = if (isCopyFocused) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onPrimary)
                }
                Spacer(modifier = Modifier.width(8.dp))
                var isCloseFocused by remember { mutableStateOf(false) }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .onFocusChanged { isCloseFocused = it.isFocused }
                        .background(if (isCloseFocused) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else Color.Transparent, RoundedCornerShape(4.dp))
                        .border(1.dp, if (isCloseFocused) MaterialTheme.colorScheme.primary else Color.Transparent, RoundedCornerShape(4.dp))
                ) {
                    Text("Close", color = MaterialTheme.colorScheme.primary)
                }
            }
        },
        dismissButton = null,
        containerColor = MaterialTheme.colorScheme.surfaceVariant,
        textContentColor = MaterialTheme.colorScheme.onBackground,
        titleContentColor = MaterialTheme.colorScheme.onBackground
    )
}

@Composable
fun OmniServerListItem(
    server: OmniServer,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    onSelected: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (isFocused) 1.05f else 1.0f, label = "serverScale")

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp, horizontal = 2.dp)
            .scale(scale)
            .onFocusChanged { isFocused = it.isFocused }
            .clip(RoundedCornerShape(8.dp))
            .background(if (isFocused) MaterialTheme.colorScheme.primary.copy(alpha = 0.25f) else if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else Color.Transparent)
            .border(
                width = if (isFocused) 2.dp else if (isSelected) 1.dp else 0.dp,
                color = if (isFocused) MaterialTheme.colorScheme.primary else if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f) else Color.Transparent,
                shape = RoundedCornerShape(8.dp)
            )
            .clickable { onSelected() }
            .padding(8.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (server.isFavoriteServer) Icons.Default.Star else Icons.Default.Tv,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = server.name,
                color = if (isFocused || isSelected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                fontSize = 13.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}


fun omniDefaultUiLabel(pkg: String?, name: String?): String = when (pkg) {
    "omni" -> "Omni UI"
    "tvzone" -> "New TV UI"
    "webtv" -> "WEB TV"
    null, "" -> "None"
    else -> name ?: "External app"
}

@Composable
fun OmniDefaultUiDialog(
    currentPackage: String?,
    onDismiss: () -> Unit,
    onSelect: (pkg: String, label: String) -> Unit
) {
    val options = listOf(
        Triple("Omni UI", "omni", Icons.Default.GridView),
        Triple("New TV UI", "tvzone", Icons.Default.Tv),
        Triple("None (App Home)", "", Icons.Default.Home)
    )
    var selectedPkg by remember { mutableStateOf(currentPackage ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Default UI", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Text(
                    "Choose which screen the app opens on launch:",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                options.forEach { (label, pkg, icon) ->
                    val isSelected = selectedPkg == pkg
                    var isItemFocused by remember { mutableStateOf(false) }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .onFocusChanged { isItemFocused = it.isFocused }
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (isItemFocused) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                                else if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
                                else Color.Transparent
                            )
                            .border(
                                1.dp,
                                if (isItemFocused) MaterialTheme.colorScheme.primary
                                else if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                                else Color.Transparent,
                                RoundedCornerShape(8.dp)
                            )
                            .clickable {
                                selectedPkg = pkg
                                onSelect(pkg, label)
                            }
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = label,
                            fontSize = 14.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        RadioButton(
                            selected = isSelected,
                            onClick = {
                                selectedPkg = pkg
                                onSelect(pkg, label)
                            },
                            colors = RadioButtonDefaults.colors(selectedColor = MaterialTheme.colorScheme.primary)
                        )
                    }
                }

                if (options.none { it.second == selectedPkg }) {
                    Text(
                        text = "Currently: ${omniDefaultUiLabel(currentPackage, null)} (an installed app). Picking an option above replaces it.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = MaterialTheme.colorScheme.primary)
            }
        },
        containerColor = MaterialTheme.colorScheme.surfaceVariant,
        textContentColor = MaterialTheme.colorScheme.onBackground,
        titleContentColor = MaterialTheme.colorScheme.onBackground
    )
}

@Composable
fun AutoOpenServerDialog(
    currentAutoOpen: String,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit
) {
    val servers = listOf("JioTV Go", "Favorites")
    var selected by remember { mutableStateOf(if (currentAutoOpen.equals("Favorites", ignoreCase = true) || currentAutoOpen == "favorite://omni") "Favorites" else "JioTV Go") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Auto Open Server", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Text(
                    "Choose which server opens automatically when launching the Omni UI:",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                servers.forEach { serverName ->
                    val isSelected = selected == serverName
                    var isItemFocused by remember { mutableStateOf(false) }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .onFocusChanged { isItemFocused = it.isFocused }
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (isItemFocused) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                                else if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
                                else Color.Transparent
                            )
                            .border(
                                1.dp,
                                if (isItemFocused) MaterialTheme.colorScheme.primary
                                else if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                                else Color.Transparent,
                                RoundedCornerShape(8.dp)
                            )
                            .clickable {
                                selected = serverName
                                onSelect(serverName)
                            }
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (serverName == "Favorites") Icons.Default.Star else Icons.Default.Tv,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = serverName,
                            fontSize = 14.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        RadioButton(
                            selected = isSelected,
                            onClick = {
                                selected = serverName
                                onSelect(serverName)
                            },
                            colors = RadioButtonDefaults.colors(selectedColor = MaterialTheme.colorScheme.primary)
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = MaterialTheme.colorScheme.primary)
            }
        },
        containerColor = MaterialTheme.colorScheme.surfaceVariant,
        textContentColor = MaterialTheme.colorScheme.onBackground,
        titleContentColor = MaterialTheme.colorScheme.onBackground
    )
}

@Composable
fun OmniSidebarCategoryItem(
    label: String,
    icon: ImageVector,
    count: Int,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    onRightKey: (() -> Unit)? = null,
    onSelected: () -> Unit
) {
    val context = LocalContext.current
    val isTv = remember { DeviceUtils.isTvDevice(context) }
    var isFocused by remember { mutableStateOf(false) }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .onFocusChanged { isFocused = it.isFocused }
            .clip(RoundedCornerShape(6.dp))
            .background(
                when {
                    isSelected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                    isFocused -> MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                    else -> Color.Transparent
                }
            )
            .border(
                1.dp,
                when {
                    isSelected -> MaterialTheme.colorScheme.primary
                    isFocused -> MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                    else -> Color.Transparent
                },
                RoundedCornerShape(6.dp)
            )
            .onPreviewKeyEvent { event ->
                if (event.key == Key.DirectionRight && event.type == KeyEventType.KeyDown) {
                    onRightKey?.invoke()
                    return@onPreviewKeyEvent true
                }
                false
            }
            .clickable { onSelected() }
            .padding(horizontal = if (isTv) 12.dp else 14.dp, vertical = if (isTv) 10.dp else 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (isSelected || isFocused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
            modifier = Modifier.size(if (isTv) 20.dp else 22.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            color = if (isSelected || isFocused) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
            fontSize = if (isTv) 13.sp else 14.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (count > 0) {
            Surface(
                shape = CircleShape,
                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.padding(start = 6.dp)
            ) {
                Text(
                    text = "$count",
                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = if (isTv) 11.sp else 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = if (isTv) 8.dp else 10.dp, vertical = if (isTv) 2.dp else 4.dp)
                )
            }
        }
    }
}

private fun getCategoryIcon(categoryName: String): ImageVector {
    val name = categoryName.lowercase()
    return when {
        name.contains("movie") || name.contains("cinema") -> Icons.Default.Movie
        name.contains("sport") || name.contains("cricket") || name.contains("football") -> Icons.Default.SportsSoccer
        name.contains("news") -> Icons.Default.Newspaper
        name.contains("music") || name.contains("song") -> Icons.Default.MusicNote
        name.contains("kid") || name.contains("cartoon") || name.contains("animation") -> Icons.Default.ChildCare
        name.contains("devotional") || name.contains("spiritual") || name.contains("bhakti") -> Icons.Default.SelfImprovement
        name.contains("info") || name.contains("docu") || name.contains("knowledge") -> Icons.AutoMirrored.Filled.MenuBook
        name.contains("entertainment") || name.contains("general") -> Icons.Default.Tv
        else -> Icons.Default.Category
    }
}