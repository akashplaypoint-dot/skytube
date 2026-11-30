package com.edureminder.skytube.core.navigation

import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class HomeTabsTest {
    @BeforeTest
    fun resetRequests() {
        HomeTabs.consumed()
        HomeTabs.searchConsumed()
        HomeTabs.shortsConsumed()
    }

    @AfterTest
    fun clearRequests() {
        HomeTabs.consumed()
        HomeTabs.searchConsumed()
        HomeTabs.shortsConsumed()
    }

    @Test
    fun openShorts_selectsYouTubeAndEmitsDedicatedShortsRequest() {
        HomeTabs.openShorts()

        assertEquals(HomeTabs.YOUTUBE, HomeTabs.request.value)
        assertTrue(HomeTabs.shorts.value)
    }

    @Test
    fun consumingShortsRequest_doesNotClearTheSelectedTabRequest() {
        HomeTabs.openShorts()

        HomeTabs.shortsConsumed()

        assertFalse(HomeTabs.shorts.value)
        assertEquals(HomeTabs.YOUTUBE, HomeTabs.request.value)
    }

    @Test
    fun consumingTabRequest_clearsOnlyTabNavigationRequest() {
        HomeTabs.openShorts()

        HomeTabs.consumed()

        assertNull(HomeTabs.request.value)
        assertTrue(HomeTabs.shorts.value)
    }
}
