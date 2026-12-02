package com.edureminder.skytube.feature.home

import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AdManagerTest {
    @AfterTest
    fun resetConfig() {
        AdManager.applyConfig(AdManagerConfig())
    }

    @Test
    fun onlyApprovedBannerFormatsAndSmartlinkAreEnabledByDefault() {
        assertTrue(AdManager.isEnabled(AdsterraFormat.MOBILE_BANNER_320X50))
        assertTrue(AdManager.isEnabled(AdsterraFormat.INLINE_300X250))
        assertTrue(AdManager.isEnabled(AdsterraFormat.LEADERBOARD_728X90))
        assertFalse(AdManager.isEnabled(AdsterraFormat.TALL_160X300))
        assertFalse(AdManager.isEnabled(AdsterraFormat.SKYSCRAPER_160X600))
        assertTrue(AdManager.isSmartlinkEnabled())

        assertFalse(AdManager.config.nativeAdsEnabled)
        assertFalse(AdManager.config.nativeAdvancedAdsEnabled)
        assertFalse(AdManager.config.interstitialEnabled)
        assertFalse(AdManager.config.rewardedVideoEnabled)
        assertFalse(AdManager.config.appOpenEnabled)
        assertFalse(AdManager.config.videoAdsEnabled)
        assertFalse(AdManager.config.popunderEnabled)
        assertFalse(AdManager.config.socialBarEnabled)
        assertFalse(AdManager.config.inPagePushEnabled)
        assertFalse(AdManager.config.pushNotificationEnabled)
    }

    @Test
    fun eachFormatCanBeDisabledIndependently() {
        AdManager.applyConfig(AdManagerConfig(banner320x50Enabled = false, smartlinkEnabled = false))

        assertFalse(AdManager.isEnabled(AdsterraFormat.MOBILE_BANNER_320X50))
        assertTrue(AdManager.isEnabled(AdsterraFormat.INLINE_300X250))
        assertTrue(AdManager.isEnabled(AdsterraFormat.LEADERBOARD_728X90))
        assertFalse(AdManager.isSmartlinkEnabled())
        assertFalse(AdManager.shouldShowSearchSmartlink(10))
    }

    @Test
    fun feedPlacementUsesEightItemIntervalAndStopsAfterFiveSlots() {
        assertFalse(AdManager.shouldShowFeedAd(7))
        assertTrue(AdManager.shouldShowFeedAd(8))
        assertTrue(AdManager.shouldShowFeedAd(16))
        assertTrue(AdManager.shouldShowFeedAd(40))
        assertFalse(AdManager.shouldShowFeedAd(48))
    }

    @Test
    fun smartlinkListsUseTenItemIntervalAndStopAfterThreeCards() {
        assertFalse(AdManager.shouldShowSearchSmartlink(9))
        assertTrue(AdManager.shouldShowSearchSmartlink(10))
        assertTrue(AdManager.shouldShowSearchSmartlink(30))
        assertFalse(AdManager.shouldShowSearchSmartlink(40))

        assertFalse(AdManager.shouldShowShortsSmartlink(9))
        assertTrue(AdManager.shouldShowShortsSmartlink(10))
        assertTrue(AdManager.shouldShowShortsSmartlink(30))
        assertFalse(AdManager.shouldShowShortsSmartlink(40))
    }

    @Test
    fun networkMasterSwitchDisablesEveryAdsterraUnit() {
        AdManager.applyConfig(AdManagerConfig(adsterraEnabled = false))

        assertFalse(AdManager.isEnabled(AdsterraFormat.MOBILE_BANNER_320X50))
        assertFalse(AdManager.isEnabled(AdsterraFormat.INLINE_300X250))
        assertFalse(AdManager.isEnabled(AdsterraFormat.LEADERBOARD_728X90))
        assertFalse(AdManager.isSmartlinkEnabled())
        assertFalse(AdManager.shouldShowFeedAd(8))
    }
}
