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
    private var cachedEntries: List<OmniFavoriteEntry>? = null
    private var lastJson: String? = null

    fun load(): List<OmniFavoriteEntry> {
        val json = pref.myPrefs.omniFavoritesJson ?: "[]"
        if (cachedEntries != null && lastJson == json) {
            return cachedEntries!!
        }
        val entries = try { gson.fromJson<List<OmniFavoriteEntry>>(json, type) ?: emptyList() } catch (_: Exception) { emptyList() }
        cachedEntries = entries
        lastJson = json
        return entries
    }

    fun save(entries: List<OmniFavoriteEntry>) {
        val distinct = entries.distinctBy { it.id }
        val json = gson.toJson(distinct)
        pref.myPrefs.omniFavoritesJson = json
        pref.savePreferences()
        cachedEntries = distinct
        lastJson = json
    }

    fun add(channel: OmniChannel): Boolean {
        val current = load()
        if (current.any { it.name == channel.name }) return false
        save(current + OmniFavoriteEntry(name = channel.name ?: "", url = channel.url))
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
