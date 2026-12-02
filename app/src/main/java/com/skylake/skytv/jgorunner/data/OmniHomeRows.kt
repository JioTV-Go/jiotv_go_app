package com.skylake.skytv.jgorunner.data

import com.skylake.skytv.jgorunner.ui.tvhome.OmniChannel

/**
 * A horizontal row of channels on the Omni home screen (e.g. "Favorites", "News", "Sports").
 */
data class OmniHomeRow(
    val key: String,
    val title: String,
    val channels: List<OmniChannel>
)

object OmniHomeRows {
    const val FAVORITES_KEY = "__fav__"
    const val FAVORITES_TITLE = "Favorites"
    private const val UNCATEGORIZED = "Other"

    /**
     * Builds the home rows.
     *
     * - The Favorites row comes first unless the user moved it (via [rowOrder]).
     * - Then one row per distinct channel group, in [rowOrder] order; groups not yet in
     *   [rowOrder] are appended alphabetically.
     * - Rows in [hidden] and empty rows are dropped.
     */
    fun build(
        channels: List<OmniChannel>,
        favorites: List<OmniChannel>,
        rowOrder: List<String>,
        hidden: Set<String>
    ): List<OmniHomeRow> {
        val byGroup = LinkedHashMap<String, MutableList<OmniChannel>>()
        for (channel in channels) {
            val group = channel.group?.trim().takeUnless { it.isNullOrEmpty() } ?: UNCATEGORIZED
            byGroup.getOrPut(group) { mutableListOf() }.add(channel)
        }

        val rows = LinkedHashMap<String, OmniHomeRow>()
        rows[FAVORITES_KEY] = OmniHomeRow(FAVORITES_KEY, FAVORITES_TITLE, favorites)
        byGroup.keys.sortedWith(String.CASE_INSENSITIVE_ORDER).forEach { group ->
            rows[group] = OmniHomeRow(group, group, byGroup.getValue(group))
        }

        return resolveOrder(rowOrder, rows.keys.toList())
            .mapNotNull { rows[it] }
            .filter { it.key !in hidden && it.channels.isNotEmpty() }
    }

    /**
     * Returns every key in [available], ordered by [savedOrder] first, then the rest in their
     * existing order. Keys in [savedOrder] that are no longer available are ignored.
     */
    fun resolveOrder(savedOrder: List<String>, available: List<String>): List<String> {
        val availableSet = available.toSet()
        val known = savedOrder.distinct().filter { it in availableSet }
        return known + available.filterNot { it in known.toSet() }
    }

    /**
     * Moves [key] by [delta] positions within [order], clamped to the list bounds.
     * Returns [order] unchanged if [key] is not present.
     */
    fun <T> move(order: List<T>, key: T, delta: Int): List<T> {
        val from = order.indexOf(key)
        if (from < 0) return order
        val to = (from + delta).coerceIn(0, order.lastIndex)
        if (to == from) return order
        return order.toMutableList().apply { add(to, removeAt(from)) }
    }
}
