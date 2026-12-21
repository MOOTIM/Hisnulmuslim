package com.hisnulmuslim.app.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hisnulmuslim.app.ui.theme.Fx

enum class Tab(val route: String) { HOME("home"), PRAYER("prayer"), TASBIH("tasbih"), QIBLA("qibla") }

/** Floating liquid-glass tab bar shared by the four main screens. The active tab expands into a labelled pill. */
@Composable
fun GlassTabBar(current: Tab?, labels: Labels, modifier: Modifier = Modifier, onSelect: (Tab) -> Unit) {
    Row(
        modifier = modifier
            .height(64.dp)
            .liquidGlass(RoundedCornerShape(32.dp))
            .padding(horizontal = 8.dp)
            .animateContentSize(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        TabItem(Icons.Rounded.Home, labels.tabHome, current == Tab.HOME) { onSelect(Tab.HOME) }
        TabItem(Icons.Rounded.AccessTime, labels.tabPrayer, current == Tab.PRAYER) { onSelect(Tab.PRAYER) }
        TabItem(Icons.Rounded.TouchApp, labels.tabTasbih, current == Tab.TASBIH) { onSelect(Tab.TASBIH) }
        TabItem(Icons.Rounded.Explore, labels.tabQibla, current == Tab.QIBLA) { onSelect(Tab.QIBLA) }
    }
}

@Composable
private fun TabItem(icon: ImageVector, label: String, selected: Boolean, onClick: () -> Unit) {
    val fx = Fx.colors
    val shape = RoundedCornerShape(24.dp)
    Row(
        modifier = Modifier
            .height(48.dp)
            .clip(shape)
            .then(
                if (selected) Modifier.background(if (fx.isDark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.92f), shape)
                else Modifier,
            )
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = if (selected) 16.dp else 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(icon, contentDescription = if (selected) null else label, tint = if (selected) fx.accent else fx.ink, modifier = Modifier.size(22.dp))
        if (selected) Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = fx.accent, maxLines = 1)
    }
}
