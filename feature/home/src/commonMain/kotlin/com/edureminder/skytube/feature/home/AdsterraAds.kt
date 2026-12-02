package com.edureminder.skytube.feature.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier

/** Web banner units supplied by the app owner. These are rendered only in isolated Android WebViews. */
internal enum class AdsterraFormat(
    val width: Int,
    val height: Int,
    val key: String,
) {
    TALL_160X300(160, 300, "ce38e63807d8f5921bc151a023db0e41"),
    SKYSCRAPER_160X600(160, 600, "7f5602a2a2c0bb62422bab56c67a0072"),
    MOBILE_BANNER_320X50(320, 50, "739830531103bebd55e64c2eaec82f63"),
    INLINE_300X250(300, 250, "9a0a1098a7a698d96e4d6b1d8b5161ca"),
    LEADERBOARD_728X90(728, 90, "d43b48340b099bc3d79076de4985bc01"),
}

/** One place to enable/disable networks and formats. Unsupported or intrusive tags default off. */
internal data class AdManagerConfig(
    val adsterraEnabled: Boolean = true,
    val banner160x300Enabled: Boolean = false,
    val banner160x600Enabled: Boolean = false,
    val banner320x50Enabled: Boolean = true,
    val banner300x250Enabled: Boolean = true,
    val banner728x90Enabled: Boolean = true,
    val smartlinkEnabled: Boolean = true,
    val nativeAdsEnabled: Boolean = false,
    val nativeAdvancedAdsEnabled: Boolean = false,
    val interstitialEnabled: Boolean = false,
    val rewardedVideoEnabled: Boolean = false,
    val appOpenEnabled: Boolean = false,
    val videoAdsEnabled: Boolean = false,
    val popunderEnabled: Boolean = false,
    val socialBarEnabled: Boolean = false,
    val inPagePushEnabled: Boolean = false,
    val pushNotificationEnabled: Boolean = false,
)

internal object AdManager {
    var config by mutableStateOf(AdManagerConfig())
        private set

    fun applyConfig(value: AdManagerConfig) { config = value }

    fun isEnabled(format: AdsterraFormat): Boolean = config.adsterraEnabled && when (format) {
        AdsterraFormat.TALL_160X300 -> config.banner160x300Enabled
        AdsterraFormat.SKYSCRAPER_160X600 -> config.banner160x600Enabled
        AdsterraFormat.MOBILE_BANNER_320X50 -> config.banner320x50Enabled
        AdsterraFormat.INLINE_300X250 -> config.banner300x250Enabled
        AdsterraFormat.LEADERBOARD_728X90 -> config.banner728x90Enabled
    }

    fun isSmartlinkEnabled(): Boolean = config.adsterraEnabled && config.smartlinkEnabled

    // Position-based caps: at most five inline slots and three Smartlink cards in each list.
    fun shouldShowFeedAd(afterItemCount: Int): Boolean =
        isEnabled(AdsterraFormat.INLINE_300X250) && afterItemCount > 0 && afterItemCount % 8 == 0 && afterItemCount / 8 <= 5

    fun shouldShowSearchSmartlink(beforeItemIndex: Int): Boolean =
        isSmartlinkEnabled() && beforeItemIndex > 0 && beforeItemIndex % 10 == 0 && beforeItemIndex / 10 <= 3

    fun shouldShowShortsSmartlink(beforeItemIndex: Int): Boolean =
        isSmartlinkEnabled() && beforeItemIndex > 0 && beforeItemIndex % 10 == 0 && beforeItemIndex / 10 <= 3
}

@Composable
internal fun AdsterraAd(format: AdsterraFormat, modifier: Modifier = Modifier) {
    if (AdManager.isEnabled(format)) AdsterraAdPlatform(format, modifier)
}

@Composable
internal expect fun AdsterraAdPlatform(format: AdsterraFormat, modifier: Modifier = Modifier)
