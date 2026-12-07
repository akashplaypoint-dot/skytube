package com.edureminder.skytube.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.edureminder.skytube.core.designsystem.LocalQtExtras
import com.edureminder.skytube.core.designsystem.pressable

data class NavTab(val route: Any, val label: String, val icon: ImageVector, val selectedIcon: ImageVector)

/** Compact icon-only navigation: every destination stays the same size and selection does not animate. */
@Composable
fun FloatingNavBar(
    tabs: List<NavTab>,
    selected: Int,
    onSelect: (Int) -> Unit,
    badges: Map<Int, Int> = emptyMap(),
) {
    val ex = LocalQtExtras.current
    val haptic = LocalHapticFeedback.current
    val shape = RoundedCornerShape(50)
    val dock = if (ex.isDark) Color(0xFF24272F) else Color(0xFFFDFDFE)
    val rim = if (ex.isDark) Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.02f)))
    else Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.05f), Color.Black.copy(alpha = 0.09f)))

    Row(
        Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 22.dp, end = 22.dp, top = 4.dp, bottom = 8.dp),
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
    ) {
        Row(
            Modifier.widthIn(max = 400.dp).fillMaxWidth()
                .shadow(14.dp, shape, ambientColor = Color.Black.copy(alpha = if (ex.isDark) 0.35f else 0.12f), spotColor = Color.Black.copy(alpha = if (ex.isDark) 0.55f else 0.18f))
                .clip(shape).background(dock).border(1.dp, rim, shape).padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEachIndexed { index, tab ->
                val isSelected = index == selected
                val badge = badges[index] ?: 0
                val activeColor = if (ex.isDark) Color.White else Color(0xFF17191D)
                val inactiveColor = if (ex.isDark) Color.White.copy(alpha = 0.58f) else Color(0xFF777B83)
                val selectedSurface = if (ex.isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.07f)
                Box(
                    Modifier.weight(1f).size(44.dp).clip(CircleShape)
                        .pressable(scaleDown = 0.96f, role = Role.Tab, onClick = {
                            if (!isSelected) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelect(index)
                        })
                        .clearAndSetSemantics {
                            contentDescription = tab.label
                            role = Role.Tab
                            this.selected = isSelected
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(Modifier.size(36.dp).clip(CircleShape)
                        .background(if (isSelected) selectedSurface else Color.Transparent),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (isSelected) tab.selectedIcon else tab.icon,
                            contentDescription = null,
                            tint = if (isSelected) activeColor else inactiveColor,
                            modifier = Modifier.size(if (isSelected) 22.dp else 21.dp),
                        )
                    }
                    if (badge > 0) Box(
                        Modifier.align(Alignment.TopEnd).padding(top = 2.dp, end = 2.dp).size(16.dp)
                            .clip(CircleShape).background(MaterialTheme.colorScheme.error),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(if (badge > 9) "9+" else "$badge", color = Color.White, fontSize = 8.sp, lineHeight = 8.sp)
                    }
                }
            }
        }
    }
}
