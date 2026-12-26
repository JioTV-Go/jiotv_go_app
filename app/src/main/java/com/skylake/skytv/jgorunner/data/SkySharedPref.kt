package com.skylake.skytv.jgorunner.data

import android.content.Context
import android.content.SharedPreferences

class SkySharedPref(context: Context) {
    companion object {
        private const val PREF_NAME = "SkySharedPref"

        @Volatile
        private var instance: SkySharedPref? = null

        @JvmStatic
        fun getInstance(context: Context): SkySharedPref {
            return instance ?: synchronized(this) {
                instance ?: SkySharedPref(context.applicationContext).also { instance = it }
            }
        }
    }

    private val sharedPreferences: SharedPreferences =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    var myPrefs = readFromSharedPreferences()

    // Save all preferences asynchronously
    fun savePreferences() {
        writeToSharedPreferences(sharedPreferences.edit(), myPrefs).apply()
    }

    // Save all preferences synchronously
    fun savePreferencesQuick() {
        writeToSharedPreferences(sharedPreferences.edit(), myPrefs).commit()
    }

    private fun writeToSharedPreferences(
        editor: SharedPreferences.Editor,
        prefs: SharedPrefStructure,
    ): SharedPreferences.Editor {
        return editor.apply {
            putBoolean("serve_local", prefs.serveLocal)
            putBoolean("auto_start_server", prefs.autoStartServer)
            putBoolean("auto_start_on_boot", prefs.autoStartOnBoot)
            putBoolean("auto_start_on_boot_foreground", prefs.autoStartOnBootForeground)
            putBoolean("auto_start_iptv", prefs.autoStartIPTV)
            putBoolean("enable_auto_update", prefs.enableAutoUpdate)
            putInt("jtv_go_port", prefs.jtvGoServerPort)
            putString("jtv_go_binary_name", prefs.jtvGoBinaryName)
            putString("jtv_binary_version", prefs.jtvGoBinaryVersion)
            putString("jtv_config_location", prefs.jtvConfigLocation)
            putString("iptv_app_name", prefs.iptvAppName)
            putString("iptv_app_package_name", prefs.iptvAppPackageName)
            putString("iptv_app_launch_activity", prefs.iptvAppLaunchActivity)
            putInt("iptv_launch_countdown", prefs.iptvLaunchCountdown)
            putString("recent_channels_json", prefs.recentChannelsJson)
            putInt("overlayPermissionAttempts", prefs.overlayPermissionAttempts)
            putString("filterQ", prefs.filterQ)
            putString("filterL", prefs.filterL)
            putString("filterC", prefs.filterC)
            putString("filterQX", prefs.filterQX)
            putString("filterLX", prefs.filterLX)
            putString("filterCX", prefs.filterCX)
            putString("filterLI", prefs.filterLI)
            putString("filterCI", prefs.filterCI)
            putBoolean("login_chk", prefs.loginChk)
            putString("cast_channel_name", prefs.castChannelName)
            putString("cast_channel_logo", prefs.castChannelLogo)
            if (prefs.lastFetchTime != null) {
                putInt("lastFetchTime", prefs.lastFetchTime!!)
            } else {
                remove("lastFetchTime")
            }
            putInt("currentPort", prefs.currentPort)
            putString("recentChannels", prefs.recentChannels)
            putInt("operationMODE", prefs.operationMODE)
            putInt("theme_mode", prefs.themeMode)
            putBoolean("darkMODE", prefs.darkMODE)
            putString("selectedScreenTV", prefs.selectedScreenTV)
            putString("selectedRemoteNavTV", prefs.selectedRemoteNavTV)
            putString("custURL", prefs.custURL)
            putString("channelListJson", prefs.channelListJson)
            putBoolean("expDebug", prefs.expDebug)
            putString("last_selected_category_exp", prefs.lastSelectedCategoryExp)
            putBoolean("showPLAYLIST", prefs.showPLAYLIST)
            putBoolean("showAllTabs", prefs.showAllTabs)
            putBoolean("startTvAutomatically", prefs.startTvAutomatically)
            putBoolean("startTvAutoDelay", prefs.startTvAutoDelay)
            putInt("startTvAutoDelayTime", prefs.startTvAutoDelayTime)
            putBoolean("freeOnly", prefs.freeOnly)
            putString("currChannelName", prefs.currChannelName)
            putString("currChannelLogo", prefs.currChannelLogo)
            putString("currChannelUrl", prefs.currChannelUrl)
            putInt("unitHolder", prefs.unitHolder)
            putBoolean("customPlaylistSupport", prefs.customPlaylistSupport)
            putBoolean("genericTvIcon", prefs.genericTvIcon)
            putBoolean("preRelease", prefs.preRelease)
            putBoolean("epgDebug", prefs.epgDebug)
            putString("lastSelectedCategoriesExp", prefs.lastSelectedCategoriesExp)
            putBoolean("setupPending", prefs.setupPending)
            putBoolean("enable_pip", prefs.enablePip)
            putBoolean("showEPG", prefs.showEPG)
            putInt("operationUI", prefs.operationUI)
            putBoolean("freeJioCatchup", prefs.freeJioCatchup)
            putString("filterLI2", prefs.filterLI2)
            putString("filterCI2", prefs.filterCI2)
            putBoolean("homeIptvEnabled", prefs.homeIptvEnabled)
            putBoolean("showRecentTab", prefs.showRecentTab)
            putInt("selectedZoneTabTV", prefs.selectedZoneTabTV)
            putBoolean("widget_show_logs", prefs.widgetShowLogs)
            putString("widget_logs", prefs.widgetLogs)
            putLong("lastFetchTimeRelease", prefs.lastFetchTimeRelease)
            putString("cachedReleaseName", prefs.cachedReleaseName)
            putString("cachedReleaseVersion", prefs.cachedReleaseVersion)
            putString("cachedReleaseUrl", prefs.cachedReleaseUrl)
            putLong("cachedReleaseSize", prefs.cachedReleaseSize)
            putString("omni_favorites_json", prefs.omniFavoritesJson)
            putBoolean("omniAutoplayFirstChannel", prefs.omniAutoplayFirstChannel)
            putBoolean("omniAutoplayLastChannel", prefs.omniAutoplayLastChannel)
            putBoolean("omniEnableSwipeGestures", prefs.omniEnableSwipeGestures)
            putBoolean("omniEnableDoubleTapSeek", prefs.omniEnableDoubleTapSeek)
            putBoolean("omniAnimationEnabled", prefs.omniAnimationEnabled)
            putInt("omni_quality_max_height", prefs.omniQualityMaxHeight)
            putString("omni_selected_categories", prefs.omniSelectedCategories)
            putString("omni_selected_languages", prefs.omniSelectedLanguages)
            putBoolean("omni_autostart_app_boot", prefs.omniAutoStartAppOnBoot)
            putString("omni_auto_open_server", prefs.omniAutoOpenServer)
            putInt("omniGridColumnCount", prefs.omniGridColumnCount)
            putString("omni_preferred_audio_language", prefs.omniPreferredAudioLanguage)
            putBoolean("omniDirectExit", prefs.omniDirectExit)
            putBoolean("omni_enable_sidebar_dpad", prefs.omniEnableSidebarDpad)
            putBoolean("omni_use_horizontal_grid", prefs.omniUseHorizontalGrid)
            putInt("omni_horizontal_grid_row_count", prefs.omniHorizontalGridRowCount)
            putString("omni_horizontal_category_order", prefs.omniHorizontalCategoryOrder)
            putBoolean("omni_use_official_logos", prefs.omniUseOfficialLogos)
            putBoolean("isHTTPS", prefs.isHTTPS)
            putBoolean("omni_background_audio_play", prefs.omniBackgroundAudioPlay)
            putInt("omni_aspect_ratio_mode", prefs.omniAspectRatioMode)
        }
    }

    private fun readFromSharedPreferences(): SharedPrefStructure {
        return SharedPrefStructure(
            serveLocal = sharedPreferences.getBoolean("serve_local", false),
            autoStartServer = sharedPreferences.getBoolean("auto_start_server", true),
            autoStartOnBoot = sharedPreferences.getBoolean("auto_start_on_boot", false),
            autoStartOnBootForeground = sharedPreferences.getBoolean("auto_start_on_boot_foreground", false),
            autoStartIPTV = sharedPreferences.getBoolean("auto_start_iptv", false),
            enableAutoUpdate = sharedPreferences.getBoolean("enable_auto_update", true),
            jtvGoServerPort = sharedPreferences.getInt("jtv_go_port", 5350),
            jtvGoBinaryName = sharedPreferences.getString("jtv_go_binary_name", null),
            jtvGoBinaryVersion = sharedPreferences.getString("jtv_binary_version", "v0.0.0"),
            jtvConfigLocation = sharedPreferences.getString("jtv_config_location", null),
            iptvAppName = sharedPreferences.getString("iptv_app_name", null),
            iptvAppPackageName = sharedPreferences.getString("iptv_app_package_name", null),
            iptvAppLaunchActivity = sharedPreferences.getString("iptv_app_launch_activity", null),
            iptvLaunchCountdown = sharedPreferences.getInt("iptv_launch_countdown", 4),
            recentChannelsJson = sharedPreferences.getString("recent_channels_json", null),
            overlayPermissionAttempts = sharedPreferences.getInt("overlayPermissionAttempts", 0),
            filterQ = sharedPreferences.getString("filterQ", null),
            filterL = sharedPreferences.getString("filterL", null),
            filterC = sharedPreferences.getString("filterC", null),
            filterQX = sharedPreferences.getString("filterQX", null),
            filterLX = sharedPreferences.getString("filterLX", null),
            filterCX = sharedPreferences.getString("filterCX", null),
            filterLI = sharedPreferences.getString("filterLI", ""),
            filterCI = sharedPreferences.getString("filterCI", ""),
            loginChk = sharedPreferences.getBoolean("login_chk", true),
            castChannelName = sharedPreferences.getString("cast_channel_name", ""),
            castChannelLogo = sharedPreferences.getString("cast_channel_logo", ""),
            lastFetchTime = if (sharedPreferences.contains("lastFetchTime")) sharedPreferences.getInt("lastFetchTime", 0) else 0,
            currentPort = sharedPreferences.getInt("currentPort", 0),
            recentChannels = sharedPreferences.getString("recentChannels", ""),
            operationMODE = sharedPreferences.getInt("operationMODE", 999),
            themeMode = 1,
            darkMODE = true,
            selectedScreenTV = sharedPreferences.getString("selectedScreenTV", "0"),
            selectedRemoteNavTV = sharedPreferences.getString("selectedRemoteNavTV", "0"),
            custURL = sharedPreferences.getString("custURL", ""),
            channelListJson = sharedPreferences.getString("channelListJson", ""),
            expDebug = sharedPreferences.getBoolean("expDebug", false),
            lastSelectedCategoryExp = sharedPreferences.getString("last_selected_category_exp", "All"),
            showPLAYLIST = sharedPreferences.getBoolean("showPLAYLIST", false),
            showAllTabs = sharedPreferences.getBoolean("showAllTabs", true),
            startTvAutomatically = sharedPreferences.getBoolean("startTvAutomatically", false),
            startTvAutoDelay = sharedPreferences.getBoolean("startTvAutoDelay", false),
            startTvAutoDelayTime = sharedPreferences.getInt("startTvAutoDelayTime", 2),
            freeOnly = sharedPreferences.getBoolean("freeOnly", true),
            currChannelName = sharedPreferences.getString("currChannelName", ""),
            currChannelLogo = sharedPreferences.getString("currChannelLogo", ""),
            currChannelUrl = sharedPreferences.getString("currChannelUrl", ""),
            unitHolder = sharedPreferences.getInt("unitHolder", 0),
            customPlaylistSupport = sharedPreferences.getBoolean("customPlaylistSupport", false),
            genericTvIcon = sharedPreferences.getBoolean("genericTvIcon", false),
            preRelease = sharedPreferences.getBoolean("preRelease", false),
            epgDebug = sharedPreferences.getBoolean("epgDebug", false),
            lastSelectedCategoriesExp = sharedPreferences.getString("lastSelectedCategoriesExp", ""),
            setupPending = sharedPreferences.getBoolean("setupPending", true),
            enablePip = sharedPreferences.getBoolean("enable_pip", false),
            showEPG = sharedPreferences.getBoolean("showEPG", true),
            operationUI = sharedPreferences.getInt("operationUI", 999),
            freeJioCatchup = sharedPreferences.getBoolean("freeJioCatchup", false),
            filterLI2 = sharedPreferences.getString("filterLI2", ""),
            filterCI2 = sharedPreferences.getString("filterCI2", ""),
            homeIptvEnabled = sharedPreferences.getBoolean("homeIptvEnabled", true),
            showRecentTab = sharedPreferences.getBoolean("showRecentTab", true),
            selectedZoneTabTV = sharedPreferences.getInt("selectedZoneTabTV", 0),
            widgetShowLogs = sharedPreferences.getBoolean("widget_show_logs", false),
            widgetLogs = sharedPreferences.getString("widget_logs", ""),
            lastFetchTimeRelease = sharedPreferences.getLong("lastFetchTimeRelease", 0L),
            cachedReleaseName = sharedPreferences.getString("cachedReleaseName", null),
            cachedReleaseVersion = sharedPreferences.getString("cachedReleaseVersion", null),
            cachedReleaseUrl = sharedPreferences.getString("cachedReleaseUrl", null),
            cachedReleaseSize = sharedPreferences.getLong("cachedReleaseSize", 0L),
            omniFavoritesJson = sharedPreferences.getString("omni_favorites_json", "[]"),
            omniAutoplayFirstChannel = sharedPreferences.getBoolean("omniAutoplayFirstChannel", false),
            omniAutoplayLastChannel = sharedPreferences.getBoolean("omniAutoplayLastChannel", false),
            omniEnableSwipeGestures = sharedPreferences.getBoolean("omniEnableSwipeGestures", false),
            omniEnableDoubleTapSeek = sharedPreferences.getBoolean("omniEnableDoubleTapSeek", true),
            omniAnimationEnabled = sharedPreferences.getBoolean("omniAnimationEnabled", false),
            omniQualityMaxHeight = sharedPreferences.getInt("omni_quality_max_height", 0),
            omniSelectedCategories = sharedPreferences.getString("omni_selected_categories", "[]"),
            omniSelectedLanguages = sharedPreferences.getString("omni_selected_languages", "[]"),
            omniAutoStartAppOnBoot = sharedPreferences.getBoolean("omni_autostart_app_boot", false),
            omniAutoOpenServer = sharedPreferences.getString("omni_auto_open_server", "JioTV Go"),
            omniGridColumnCount = sharedPreferences.getInt("omniGridColumnCount", 0),
            omniPreferredAudioLanguage = sharedPreferences.getString("omni_preferred_audio_language", "Auto"),
            omniDirectExit = sharedPreferences.getBoolean("omniDirectExit", false),
            omniEnableSidebarDpad = sharedPreferences.getBoolean("omni_enable_sidebar_dpad", true),
            omniUseHorizontalGrid = sharedPreferences.getBoolean("omni_use_horizontal_grid", false),
            omniHorizontalGridRowCount = sharedPreferences.getInt("omni_horizontal_grid_row_count", 1),
            omniHorizontalCategoryOrder = sharedPreferences.getString("omni_horizontal_category_order", null),
            omniUseOfficialLogos = sharedPreferences.getBoolean("omni_use_official_logos", true),
            isHTTPS = sharedPreferences.getBoolean("isHTTPS", false),
            omniBackgroundAudioPlay = sharedPreferences.getBoolean("omni_background_audio_play", false),
            omniAspectRatioMode = sharedPreferences.getInt("omni_aspect_ratio_mode", 0)
        )
    }

    // Clear all preferences
    fun clearPreferences() {
        sharedPreferences.edit().clear().apply()
        myPrefs = SharedPrefStructure()
    }

    // Reload all preferences from shared storage
    fun reloadPreferences() {
        myPrefs = readFromSharedPreferences()
    }

    data class SharedPrefStructure(
        var serveLocal: Boolean = false,
        var autoStartServer: Boolean = true,
        var autoStartOnBoot: Boolean = false,
        var autoStartOnBootForeground: Boolean = false,
        var autoStartIPTV: Boolean = false,
        var enableAutoUpdate: Boolean = true,
        var jtvGoServerPort: Int = 5350,
        var jtvGoBinaryName: String? = null,
        var jtvGoBinaryVersion: String? = "v0.0.0",
        var jtvConfigLocation: String? = null,
        var iptvAppName: String? = null,
        var iptvAppPackageName: String? = null,
        var iptvAppLaunchActivity: String? = null,
        var iptvLaunchCountdown: Int = 4,
        var recentChannelsJson: String? = null,
        var overlayPermissionAttempts: Int = 0,
        var filterQ: String? = null,
        var filterL: String? = null,
        var filterC: String? = null,
        var filterQX: String? = null,
        var filterLX: String? = null,
        var filterCX: String? = null,
        var filterLI: String? = "",
        var filterCI: String? = "",
        var loginChk: Boolean = true,
        var castChannelName: String? = "",
        var castChannelLogo: String? = "",
        var lastFetchTime: Int? = 0,
        var currentPort: Int = 0,
        var recentChannels: String? = "",
        var operationMODE: Int = 999,
        var themeMode: Int = 1,
        var darkMODE: Boolean = true,
        var selectedScreenTV: String? = "0",
        var selectedRemoteNavTV: String? = "0",
        var custURL: String? = "",
        var channelListJson: String? = "",
        var expDebug: Boolean = false,
        var lastSelectedCategoryExp: String? = "All",
        var showPLAYLIST: Boolean = false,
        var showAllTabs: Boolean = true,
        var startTvAutomatically: Boolean = false,
        var startTvAutoDelay: Boolean = false,
        var startTvAutoDelayTime: Int = 2,
        var freeOnly: Boolean = true,
        var currChannelName: String? = "",
        var currChannelLogo: String? = "",
        var currChannelUrl: String? = "",
        var unitHolder: Int = 0,
        var customPlaylistSupport: Boolean = false,
        var genericTvIcon: Boolean = false,
        var preRelease: Boolean = false,
        var epgDebug: Boolean = false,
        var lastSelectedCategoriesExp: String? = "",
        var setupPending: Boolean = true,
        var enablePip: Boolean = false,
        var showEPG: Boolean = true,
        var operationUI: Int = 999,
        var freeJioCatchup: Boolean = false,
        var filterLI2: String? = "",
        var filterCI2: String? = "",
        var homeIptvEnabled: Boolean = true,
        var showRecentTab: Boolean = true,
        var selectedZoneTabTV: Int = 0,
        var widgetShowLogs: Boolean = false,
        var widgetLogs: String? = "",
        var lastFetchTimeRelease: Long = 0L,
        var cachedReleaseName: String? = null,
        var cachedReleaseVersion: String? = null,
        var cachedReleaseUrl: String? = null,
        var cachedReleaseSize: Long = 0L,
        var omniFavoritesJson: String? = "[]",
        var omniAutoplayFirstChannel: Boolean = false,
        var omniAutoplayLastChannel: Boolean = false,
        var omniEnableSwipeGestures: Boolean = false,
        var omniEnableDoubleTapSeek: Boolean = true,
        var omniAnimationEnabled: Boolean = false,
        var omniQualityMaxHeight: Int = 0,
        var omniSelectedCategories: String? = "[]",
        var omniSelectedLanguages: String? = "[]",
        var omniAutoStartAppOnBoot: Boolean = false,
        var omniAutoOpenServer: String? = "JioTV Go",
        var omniGridColumnCount: Int = 0,
        var omniPreferredAudioLanguage: String? = "Auto",
        var omniDirectExit: Boolean = false,
        var omniEnableSidebarDpad: Boolean = true,
        var omniUseHorizontalGrid: Boolean = false,
        var omniHorizontalGridRowCount: Int = 1,
        var omniHorizontalCategoryOrder: String? = null,
        var omniUseOfficialLogos: Boolean = true,
        var isHTTPS: Boolean = false,
        var omniBackgroundAudioPlay: Boolean = false,
        var omniAspectRatioMode: Int = 0,
    )
}
