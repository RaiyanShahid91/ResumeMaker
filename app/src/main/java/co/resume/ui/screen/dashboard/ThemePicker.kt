package co.resume.ui.screen.dashboard

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import co.resume.ui.theme.Amber
import co.resume.ui.theme.ThemePalette
import co.resume.ui.theme.isAppInDarkTheme

/**
 * Picker for the app's accent color theme: a miniature of the app painted in the selected palette
 * (so the choice can be judged at a glance), with the swatch row and palette names beneath it.
 * Picking a swatch applies it app-wide immediately.
 */
@Composable
fun ThemePickerCard(selected: ThemePalette, onSelected: (ThemePalette) -> Unit, modifier: Modifier = Modifier) {
    val dark = isAppInDarkTheme()
    Column(modifier = modifier.fillMaxWidth().padding(16.dp)) {
        ThemePreview(selected, dark)
        LazyRow(
            modifier = Modifier.padding(top = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(ThemePalette.entries.toList()) { palette ->
                Swatch(palette, isSelected = palette == selected, onClick = { onSelected(palette) })
            }
        }
    }
}

@Composable
private fun Swatch(palette: ThemePalette, isSelected: Boolean, onClick: () -> Unit) {
    val ring by animateColorAsState(
        if (isSelected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
        tween(200), label = "swatch_ring"
    )
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .border(2.5.dp, ring, CircleShape)
                .padding(4.dp)
                .clip(CircleShape)
                .background(palette.accent),
            contentAlignment = Alignment.Center
        ) {
            if (isSelected) Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
        }
        Text(
            palette.label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}

/** A tiny home screen drawn with the palette's own colors, independent of the live theme. */
@Composable
private fun ThemePreview(palette: ThemePalette, dark: Boolean) {
    val (top, bottom) = if (dark) palette.darkGradient else palette.lightGradient
    val surface = if (dark) Color(0xFF1A1C21) else Color.White
    val text = if (dark) Color(0xFFECEDF0) else Color(0xFF16171B)
    val muted = if (dark) Color(0xFF9EA3AD) else Color(0xFF888D96)
    val ink = if (dark) Color(0xFFECEDF0) else Color(0xFF17181C)
    val onInk = if (dark) Color(0xFF17181C) else Color.White
    val container = if (dark) palette.darkContainer else palette.lightContainer
    val onContainer = if (dark) palette.darkOnContainer else palette.lightOnContainer

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.verticalGradient(listOf(top, bottom)))
            .padding(14.dp)
    ) {
        Text("Hey there!", color = text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text("Your toolkit for resumes and more", color = muted, fontSize = 11.sp)

        // AI assistant bar
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .padding(top = 10.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(50))
                .background(surface)
                .padding(8.dp)
        ) {
            Box(
                Modifier.size(26.dp).clip(CircleShape).background(Brush.linearGradient(listOf(Amber, palette.accent))),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp)) }
            Column(Modifier.padding(start = 8.dp)) {
                Text("Ask AI Assistant", color = text, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                Text("Chat about your resume", color = muted, fontSize = 9.sp)
            }
        }

        // Two tiles
        Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf("Create Resume" to Amber, "My Resumes" to palette.accent).forEach { (label, tint) ->
                Column(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(surface)
                        .padding(10.dp)
                ) {
                    Box(Modifier.size(24.dp).clip(RoundedCornerShape(8.dp)).background(Brush.linearGradient(listOf(tint, palette.accent))))
                    Text(label, color = text, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 6.dp))
                    Box(Modifier.padding(top = 4.dp).width(48.dp).height(4.dp).clip(CircleShape).background(muted.copy(alpha = 0.35f)))
                }
            }
        }

        // Button + chip
        Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.clip(RoundedCornerShape(50)).background(ink).padding(horizontal = 16.dp, vertical = 7.dp)
            ) { Text("Create", color = onInk, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) }
            Spacer(Modifier.width(8.dp))
            Box(
                Modifier.clip(RoundedCornerShape(50)).background(container).padding(horizontal = 12.dp, vertical = 6.dp)
            ) { Text(palette.label, color = onContainer, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) }
        }
    }
}
