package com.skylake.skytv.jgorunner.data

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import kotlin.reflect.KMutableProperty
import kotlin.reflect.full.findAnnotation
import kotlin.reflect.full.memberProperties
import kotlin.reflect.jvm.isAccessible

class SkySharedPref(context: Context) {
    companion object {
        private const val PREF_NAME = "SkySharedPref"

        @Volatile
        private var instance: SkySharedPref? = null

        @JvmStatic
        // Singleton instance
        fun getInstance(context: Context): SkySharedPref {
            return instance ?: synchronized(this) {
                instance ?: SkySharedPref(context.applicationContext).also { instance = it }
            }
        }
    }

    private val sharedPreferences: SharedPreferences =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
    private val editor: SharedPreferences.Editor = sharedPreferences.edit()

    var myPrefs = readFromSharedPreferences() // This will be updated with saved preferences

    // Save all preferences
    fun savePreferences() {
        SharedPrefStructure::class.memberProperties.forEach { property ->
            val annotation = property.findAnnotation<SharedPrefKey>()
            if (annotation != null) {
                // Make the property accessible (in case it's private)
                property.isAccessible = true

                // Get the value of the property
                val value = myPrefs.let {
                    property.get(it)
                }

                // If the value is null, skip saving
                if (value != null) {
                    when (value) {
                        is String -> editor.putString(annotation.key, value)
                        is Boolean -> editor.putBoolean(annotation.key, value)
                        is Int -> editor.putInt(annotation.key, value)
                        is Float -> editor.putFloat(annotation.key, value)
                        is Long -> editor.putLong(annotation.key, value)
                        else -> {
                            Log.e("SkySharedPref", "Unsupported type: ${value::class.java}")
                            // Log the unsupported type and skip it
                        }
                    }
                }
            }
        }
        editor.apply() // Apply changes asynchronously
    }

    // Save all preferences
    fun savePreferencesQuick() {
        SharedPrefStructure::class.memberProperties.forEach { property ->
            val annotation = property.findAnnotation<SharedPrefKey>()
            if (annotation != null) {
                // Make the property accessible (in case it's private)
                property.isAccessible = true

                // Get the value of the property
                val value = myPrefs.let {
                    property.get(it)
                }

                // If the value is null, skip saving
                if (value != null) {
                    when (value) {
                        is String -> editor.putString(annotation.key, value)
                        is Boolean -> editor.putBoolean(annotation.key, value)
                        is Int -> editor.putInt(annotation.key, value)
                        is Float -> editor.putFloat(annotation.key, value)
                        is Long -> editor.putLong(annotation.key, value)
                        else -> {
                            Log.e("SkySharedPref", "Unsupported type: ${value::class.java}")
                            // Log the unsupported type and skip it
                        }
                    }
                }
            }
        }
        editor.commit()  // Apply changes synchronously
    }


    // Read data from SharedPreferences using annotated keys
    private fun readFromSharedPreferences(): SharedPrefStructure {
        val instance = SharedPrefStructure()

        SharedPrefStructure::class.memberProperties.forEach { property ->
            val annotation = property.findAnnotation<SharedPrefKey>()
            annotation?.let { ann ->
                property.isAccessible = true

                // Retrieve value from SharedPreferences
                val value = when (property.returnType.classifier) {
                    String::class -> sharedPreferences.getString(ann.key, null)
                    Boolean::class -> sharedPreferences.getBoolean(ann.key, false)
                    Int::class -> sharedPreferences.getInt(ann.key, 0)
                    Float::class -> sharedPreferences.getFloat(ann.key, 0f)
                    Long::class -> sharedPreferences.getLong(ann.key, 0L)
                    else -> {
                        Log.w("SkySharedPref", "Unsupported type for key: ${ann.key}")
                        return@let // Skip unsupported types
                    }
                }

                // Set the value to the property
                if (property is KMutableProperty<*>) {
                    try {
                        property.setter.call(instance, value)
                    } catch (e: Exception) {
                        Log.e(
                            "SkySharedPref",
                            "Error setting value for ${property.name}: ${e.message}"
                        )
                    }
                }
            }
        }
        return instance
    }

    // Clear all preferences
    fun clearPreferences() {
        editor.clear().apply()
        myPrefs = SharedPrefStructure() // Reset preferences after clearing
    }

    // Reload all preferences from shared storage
    fun reloadPreferences() {
        myPrefs = readFromSharedPreferences()
    }

    // Data class to store shared preferences keys and values
    data class SharedPrefStructure(
        @SharedPrefKey("serve_local") var serveLocal: Boolean = false,
        @SharedPrefKey("auto_start_server") var autoStartServer: Boolean = true,
        @SharedPrefKey("auto_start_on_boot") var autoStartOnBoot: Boolean = false,
        @SharedPrefKey("auto_start_on_boot_foreground") var autoStartOnBootForeground: Boolean = false,
        @SharedPrefKey("auto_start_iptv") var autoStartIPTV: Boolean = false,
        @SharedPrefKey("enable_auto_update") var enableAutoUpdate: Boolean = true,
        @SharedPrefKey("jtv_go_port") var jtvGoServerPort: Int = 5350,
        @SharedPrefKey("jtv_go_binary_name") var jtvGoBinaryName: String? = null,
        @SharedPrefKey("jtv_binary_version") var jtvGoBinaryVersion: String? = "v0.0.0",
        @SharedPrefKey("jtv_config_location") var jtvConfigLocation: String? = null,
        @SharedPrefKey("iptv_app_name") var iptvAppName: String? = null,
        @SharedPrefKey("iptv_app_package_name") var iptvAppPackageName: String? = null,
        @SharedPrefKey("iptv_app_launch_activity") var iptvAppLaunchActivity: String? = null,
        @SharedPrefKey("iptv_launch_countdown") var iptvLaunchCountdown: Int = 4,
        @SharedPrefKey("recent_channels_json") var recentChannelsJson: String? = null,
        @SharedPrefKey("overlayPermissionAttempts") var overlayPermissionAttempts: Int = 0,
        @SharedPrefKey("filterQ") var filterQ: String? = null,
        @SharedPrefKey("filterL") var filterL: String? = null,
        @SharedPrefKey("filterC") var filterC: String? = null,
        @SharedPrefKey("filterQX") var filterQX: String? = null,
        @SharedPrefKey("filterLX") var filterLX: String? = null,
        @SharedPrefKey("filterCX") var filterCX: String? = null,
        @SharedPrefKey("filterLI") var filterLI: String? = "",
        @SharedPrefKey("filterCI") var filterCI: String? = "",
        @SharedPrefKey("login_chk") var loginChk: Boolean = true,
        @SharedPrefKey("cast_channel_name") var castChannelName: String? = "",
        @SharedPrefKey("cast_channel_logo") var castChannelLogo: String? = "",
        @SharedPrefKey("lastFetchTime") var lastFetchTime: Int? = 0,
        @SharedPrefKey("currentPort") var currentPort: Int = 0,
        @SharedPrefKey("recentChannels") var recentChannels: String? = "",
        @SharedPrefKey("operationMODE") var operationMODE: Int = 999,
        @SharedPrefKey("darkMODE") var darkMODE: Boolean = true,
        @SharedPrefKey("selectedScreenTV") var selectedScreenTV: String? = "0",
        @SharedPrefKey("selectedRemoteNavTV") var selectedRemoteNavTV: String? = "0",
        @SharedPrefKey("custURL") var custURL: String? = "",
        @SharedPrefKey("channelListJson") var channelListJson: String? = "",
        @SharedPrefKey("expDebug") var expDebug: Boolean = false,
        @SharedPrefKey("last_selected_category_exp") var lastSelectedCategoryExp: String? = "All",
        @SharedPrefKey("showPLAYLIST") var showPLAYLIST: Boolean = false,
        @SharedPrefKey("showAllTabs") var showAllTabs: Boolean = true,
        @SharedPrefKey("startTvAutomatically") var startTvAutomatically: Boolean = false,
        @SharedPrefKey("startTvAutoDelay") var startTvAutoDelay: Boolean = false,
        @SharedPrefKey("startTvAutoDelayTime") var startTvAutoDelayTime: Int = 2,
        @SharedPrefKey("freeOnly") var freeOnly: Boolean = true,
        @SharedPrefKey("currChannelName") var currChannelName: String? = "",
        @SharedPrefKey("currChannelLogo") var currChannelLogo: String? = "",
        @SharedPrefKey("currChannelUrl") var currChannelUrl: String? = "",
        @SharedPrefKey("unitHolder") var unitHolder: Int = 0,
        @SharedPrefKey("customPlaylistSupport") var customPlaylistSupport: Boolean = false,
        @SharedPrefKey("genericTvIcon") var genericTvIcon: Boolean = false,
        @SharedPrefKey("preRelease") var preRelease: Boolean = false,
        @SharedPrefKey("epgDebug") var epgDebug: Boolean = false,
        @SharedPrefKey("lastSelectedCategoriesExp") var lastSelectedCategoriesExp: String? = "",
        @SharedPrefKey("setupPending") var setupPending: Boolean = true,
        @SharedPrefKey("enable_pip") var enablePip: Boolean = false,
        @SharedPrefKey("showEPG") var showEPG: Boolean = true,

        // Omni TV layout prefs
        @SharedPrefKey("freeJioCatchup") var freeJioCatchup: Boolean = false,
        @SharedPrefKey("filterLI2") var filterLI2: String? = "",
        @SharedPrefKey("filterCI2") var filterCI2: String? = "",
        @SharedPrefKey("homeIptvEnabled") var homeIptvEnabled: Boolean = true,
        @SharedPrefKey("showRecentTab") var showRecentTab: Boolean = true,
        @SharedPrefKey("selectedZoneTabTV") var selectedZoneTabTV: Int = 0,

        // Widget-specific preferences
        @SharedPrefKey("widget_show_logs") var widgetShowLogs: Boolean = false,
        @SharedPrefKey("widget_logs") var widgetLogs: String? = "",

        // Binary fetch cache
        @SharedPrefKey("lastFetchTimeRelease") var lastFetchTimeRelease: Long = 0L,
        @SharedPrefKey("cachedReleaseName") var cachedReleaseName: String? = null,
        @SharedPrefKey("cachedReleaseVersion") var cachedReleaseVersion: String? = null,
        @SharedPrefKey("cachedReleaseUrl") var cachedReleaseUrl: String? = null,
        @SharedPrefKey("cachedReleaseSize") var cachedReleaseSize: Long = 0L,

        // Omni UI preferences
        @SharedPrefKey("omni_favorites_json") var omniFavoritesJson: String? = "[]",
        @SharedPrefKey("omniAutoplayFirstChannel") var omniAutoplayFirstChannel: Boolean = false,
        @SharedPrefKey("omniAutoplayLastChannel") var omniAutoplayLastChannel: Boolean = false,
        @SharedPrefKey("omniEnableSwipeGestures") var omniEnableSwipeGestures: Boolean = true,
        @SharedPrefKey("omniEnableDoubleTapSeek") var omniEnableDoubleTapSeek: Boolean = true,
        @SharedPrefKey("omniAnimationEnabled") var omniAnimationEnabled: Boolean = true,
        @SharedPrefKey("omni_quality_max_height") var omniQualityMaxHeight: Int = 0,
        @SharedPrefKey("omni_selected_categories") var omniSelectedCategories: String? = "[]",
        @SharedPrefKey("omni_selected_languages") var omniSelectedLanguages: String? = "[]",
        @SharedPrefKey("omni_autostart_app_boot") var omniAutoStartAppOnBoot: Boolean = false,
        @SharedPrefKey("omni_auto_open_server") var omniAutoOpenServer: String? = "Jio",
        @SharedPrefKey("omniGridColumnCount") var omniGridColumnCount: Int = 0,
        @SharedPrefKey("omni_layout_mode") var omniLayoutMode: String? = "grid",
        @SharedPrefKey("omni_home_row_order_json") var omniHomeRowOrderJson: String? = "[]",
        @SharedPrefKey("omni_hidden_rows_json") var omniHiddenRowsJson: String? = "[]",
    )


    // Annotation class to define the key for SharedPreferences
    @Target(AnnotationTarget.PROPERTY)
    @Retention(AnnotationRetention.RUNTIME)
    annotation class SharedPrefKey(val key: String)
}
