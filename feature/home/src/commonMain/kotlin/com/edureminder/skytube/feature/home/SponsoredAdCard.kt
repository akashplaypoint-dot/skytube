package com.edureminder.skytube.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.edureminder.skytube.core.designsystem.pressable

const val ADSTERRA_SHORTS_LINK = "https://ardance.org/4/d5c883ee8a827c8bf1fc099b732d2a29"

@Composable
fun SponsoredAdCard(onClick: () -> Unit, modifier: Modifier = Modifier) {
    if (!AdManager.isSmartlinkEnabled()) return
    Column(
        modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp)
            .clip(RoundedCornerShape(18.dp)).background(MaterialTheme.colorScheme.surfaceVariant)
            .pressable(scaleDown = 0.98f, onClick = onClick).padding(18.dp),
    ) {
        Text("Sponsored", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
        Text("Discover more", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 4.dp))
        Text("Tap to learn more", color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp))
    }
}
