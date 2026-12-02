package com.edureminder.skytube.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

const val SUPPORT_AD_URL = "https://asiafilm.org/4/bcce14c4a6b8fcfdc4b906a566e19b5a"

@Composable
fun MandatoryAdGate(
    visible: Boolean,
    started: Boolean,
    timerStarted: Boolean,
    onWatch: () -> Unit,
    onComplete: () -> Unit,
    onLoadTimeout: () -> Unit,
) {
    if (!visible) return

    var seconds by remember(timerStarted) { mutableIntStateOf(10) }
    LaunchedEffect(started, timerStarted) {
        if (!started) return@LaunchedEffect
        if (!timerStarted) {
            delay(20_000)
            onLoadTimeout()
            return@LaunchedEffect
        }
        for (value in 10 downTo 1) {
            seconds = value
            delay(1_000)
        }
        onComplete()
    }

    if (!started) {
        Box(
            Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(24.dp),
                shape = RoundedCornerShape(28.dp),
                tonalElevation = 8.dp,
                shadowElevation = 12.dp,
            ) {
                Column(
                    modifier = Modifier.padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text("Please support us", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "Watch a short 10-second advertisement to continue using SkyTube.",
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(
                        onClick = onWatch,
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        contentPadding = PaddingValues(vertical = 14.dp),
                    ) { Text("Watch advertisement") }
                }
            }
        }
    } else {
        // Keep this status chip non-interactive so taps reach the Smart Link page beneath it.
        Box(
            Modifier.fillMaxSize().background(Color.Transparent),
            contentAlignment = Alignment.TopCenter,
        ) {
            Surface(
                modifier = Modifier.padding(top = 18.dp),
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                tonalElevation = 6.dp,
            ) {
                Text(
                    if (timerStarted) "Please watch the advertisement · ${seconds}s" else "Opening advertisement…",
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}
