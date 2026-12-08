package com.skylake.skytv.jgorunner.data

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.skylake.skytv.jgorunner.ui.tvhome.OmniChannel
import java.util.UUID

data class OmniFavoriteEntry(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val url: String? = null
)

class OmniFavoritesStore(private val pref: SkySharedPref) {
    private val gson = Gson()
    private val type = object : TypeToken<List<OmniFavoriteEntry>>() {}.type

    fun load(): List<OmniFavoriteEntry> {
        val json = pref.myPrefs.omniFavoritesJson ?: "[]"
        return try { gson.fromJson<List<OmniFavoriteEntry>>(json, type) ?: emptyList() } catch (_: Exception) { emptyList() }
    }

    fun save(entries: List<OmniFavoriteEntry>) {
        pref.myPrefs.omniFavoritesJson = gson.toJson(entries.distinctBy { it.id })
        pref.savePreferences()
    }

    fun add(channel: OmniChannel): Boolean {
        if (load().any { it.name == channel.name }) return false
        save(load() + OmniFavoriteEntry(name = channel.name ?: "", url = channel.url))
        return true
    }

    fun remove(id: String) { save(load().filterNot { it.id == id || it.name == id }) }
    fun isFavorite(channel: OmniChannel): Boolean = load().any { it.name == channel.name }

    /** Moves the favorite named [name] by [delta] positions (negative = left/earlier). */
    fun move(name: String, delta: Int) {
        val entries = load()
        val entry = entries.firstOrNull { it.name == name } ?: return
        save(OmniHomeRows.move(entries, entry, delta))
    }

    /** Favorites resolved against [allChannels], in the user's saved order. */
    fun orderedChannels(allChannels: List<OmniChannel>): List<OmniChannel> =
        orderFavorites(load(), allChannels)

    companion object {
        /**
         * Maps [favorites] to channels in [allChannels] by name, keeping the favorites' order.
         * Favorites with no matching channel are skipped.
         */
        fun orderFavorites(
            favorites: List<OmniFavoriteEntry>,
            allChannels: List<OmniChannel>
        ): List<OmniChannel> {
            val byName = HashMap<String, OmniChannel>()
            allChannels.forEach { ch -> ch.name?.let { byName.putIfAbsent(it, ch) } }
            return favorites.mapNotNull { byName[it.name] }
        }
    }
}
