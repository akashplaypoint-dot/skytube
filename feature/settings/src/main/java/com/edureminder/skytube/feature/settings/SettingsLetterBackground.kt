package com.edureminder.skytube.feature.settings

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun SettingsLetterBackground() {
    val transition = rememberInfiniteTransition(label = "settings-letter-drift")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18_000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "settings-letter-position",
    )

    Box(Modifier.fillMaxSize()) {
        Text(
            text = "SKYTUBE",
            modifier = Modifier.align(Alignment.Center).graphicsLayer {
                translationX = (progress - 0.5f) * 48.dp.toPx()
                alpha = 0.045f
            },
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.displayMedium.copy(letterSpacing = 8.sp),
            maxLines = 1,
            textAlign = TextAlign.Center,
        )
        Text(
            text = "SETTINGS  ·  MONOCHROME",
            modifier = Modifier.align(Alignment.Center).offset(y = 42.dp).graphicsLayer {
                translationX = (0.5f - progress) * 32.dp.toPx()
                alpha = 0.035f
            },
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 3.sp),
            maxLines = 1,
            textAlign = TextAlign.Center,
        )
    }
}
