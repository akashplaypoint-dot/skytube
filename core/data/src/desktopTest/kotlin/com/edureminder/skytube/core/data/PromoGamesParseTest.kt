package com.edureminder.skytube.core.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PromoGamesParseTest {
    @Test
    fun parsesEnabledGamesAndDefaultsTheStoreUrl() {
        val raw = """
            {"games": [
              {"id": "puzzle", "name": "Puzzle game", "package": "com.example.puzzle", "icon": "https://x/icon", "genre": "Puzzle", "extra": 1},
              {"id": "arrow", "name": "Arrow Escape", "package": "com.edureminder.arrow", "icon": "https://x/icon"},
              {"id": "off", "name": "Hidden", "package": "com.example.off", "icon": "https://x/i", "enabled": false},
              {"id": "nameless", "name": "", "package": "com.example.n", "icon": "https://x/i"}
            ]}
        """.trimIndent()
        val games = PromoGamesConfig.parse(raw)!!
        assertEquals(listOf("puzzle"), games.map { it.id })
        assertEquals("https://play.google.com/store/apps/details?id=com.example.puzzle", games[0].storeUrl)
        assertEquals("Puzzle", games[0].genre)
    }

    @Test
    fun emptyOrBrokenValuesAreRejected() {
        assertNull(PromoGamesConfig.parse(""))
        assertNull(PromoGamesConfig.parse("not json"))
    }
}
