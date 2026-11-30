package com.edureminder.skytube.core.navigation

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Asks the Home screen to show one of its tabs (e.g. the built-in YouTube from the Sites list). */
object HomeTabs {
    /** YouTube is the landing tab on Home. */
    const val YOUTUBE = 0

    private val _request = MutableStateFlow<Int?>(null)
    /** The tab to show next; Home clears it once shown. */
    val request: StateFlow<Int?> = _request

    fun show(tab: Int) { _request.value = tab }
    fun consumed() { _request.value = null }

    private val _search = MutableStateFlow<Pair<String, com.edureminder.skytube.core.model.SearchFilter?>?>(null)
    /** A search to run in the YouTube tab, with an optional filter (it shows that tab and clears this once started). */
    val search: StateFlow<Pair<String, com.edureminder.skytube.core.model.SearchFilter?>?> = _search

    fun searchYouTube(query: String, filter: com.edureminder.skytube.core.model.SearchFilter? = null) {
        _search.value = query to filter
        show(YOUTUBE)
    }
    fun searchConsumed() { _search.value = null }

    private val _shorts = MutableStateFlow(false)
    /** Asks the YouTube tab to switch to its vertically snapping Shorts mode. */
    val shorts: StateFlow<Boolean> = _shorts

    fun openShorts() {
        _shorts.value = true
        show(YOUTUBE)
    }

    fun shortsConsumed() { _shorts.value = false }
}
