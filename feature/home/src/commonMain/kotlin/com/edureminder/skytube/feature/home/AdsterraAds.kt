package com.edureminder.skytube.feature.home

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** Adsterra display units supplied by the app owner. Intrusive popunder/social-bar tags are intentionally excluded. */
internal enum class AdsterraFormat(
    val width: Int,
    val height: Int,
    val key: String,
) {
    MOBILE_BANNER_320X50(320, 50, "739830531103bebd55e64c2eaec82f63"),
    INLINE_300X250(300, 250, "9a0a1098a7a698d96e4d6b1d8b5161ca"),
    LEADERBOARD_728X90(728, 90, "d43b48340b099bc3d79076de4985bc01"),
}

@Composable
internal expect fun AdsterraAd(format: AdsterraFormat, modifier: Modifier = Modifier)
