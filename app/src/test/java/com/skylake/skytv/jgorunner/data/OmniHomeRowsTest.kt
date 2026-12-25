package com.skylake.skytv.jgorunner.data

import com.skylake.skytv.jgorunner.ui.tvhome.OmniChannel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OmniHomeRowsTest {

    private fun ch(name: String, group: String? = null) = OmniChannel(name = name, group = group)

    private val channels = listOf(
        ch("Aaj Tak", "News"),
        ch("Star Sports 1", "Sports"),
        ch("NDTV", "News"),
        ch("Pogo", "Kids"),
        ch("Mystery", null)
    )

    @Test
    fun build_defaultOrder_favoritesFirstThenGroupsAlphabetical() {
        val rows = OmniHomeRows.build(channels, listOf(ch("NDTV", "News")), emptyList(), emptySet())
        assertEquals(
            listOf(OmniHomeRows.FAVORITES_KEY, "Kids", "News", "Other", "Sports"),
            rows.map { it.key }
        )
        assertEquals(listOf("Aaj Tak", "NDTV"), rows.first { it.key == "News" }.channels.map { it.name })
    }

    @Test
    fun build_respectsSavedOrder_andAppendsNewGroups() {
        val rows = OmniHomeRows.build(
            channels,
            listOf(ch("Pogo", "Kids")),
            rowOrder = listOf("Sports", OmniHomeRows.FAVORITES_KEY, "Gone"),
            hidden = emptySet()
        )
        assertEquals(
            listOf("Sports", OmniHomeRows.FAVORITES_KEY, "Kids", "News", "Other"),
            rows.map { it.key }
        )
    }

    @Test
    fun build_dropsHiddenAndEmptyRows() {
        val rows = OmniHomeRows.build(channels, emptyList(), emptyList(), hidden = setOf("Kids"))
        assertTrue(rows.none { it.key == OmniHomeRows.FAVORITES_KEY }) // no favorites -> empty row dropped
        assertTrue(rows.none { it.key == "Kids" })
    }

    @Test
    fun resolveOrder_ignoresUnknownAndDuplicates() {
        assertEquals(
            listOf("b", "a", "c"),
            OmniHomeRows.resolveOrder(listOf("b", "x", "b"), listOf("a", "b", "c"))
        )
    }

    @Test
    fun move_shiftsAndClamps() {
        val list = listOf("a", "b", "c")
        assertEquals(listOf("b", "a", "c"), OmniHomeRows.move(list, "a", 1))
        assertEquals(listOf("a", "c", "b"), OmniHomeRows.move(list, "c", -1))
        assertEquals(list, OmniHomeRows.move(list, "a", -1))   // already first
        assertEquals(list, OmniHomeRows.move(list, "c", 1))    // already last
        assertEquals(list, OmniHomeRows.move(list, "zzz", 1))  // unknown key
        assertEquals(listOf("b", "c", "a"), OmniHomeRows.move(list, "a", 5)) // clamped
    }

    @Test
    fun orderFavorites_keepsFavoriteOrder_andSkipsMissing() {
        val favs = listOf(
            OmniFavoriteEntry(name = "Pogo"),
            OmniFavoriteEntry(name = "Removed Channel"),
            OmniFavoriteEntry(name = "Aaj Tak")
        )
        assertEquals(
            listOf("Pogo", "Aaj Tak"),
            OmniFavoritesStore.orderFavorites(favs, channels).map { it.name }
        )
    }
}
