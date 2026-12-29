package com.obsidian.launcher.packs.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.obsidian.launcher.colors.ColorSettingsStore

@Composable
fun ColorFontThemePickerScreen(onBack: () -> Unit = {}) {
    var family by remember { mutableStateOf("All") }
    var search by remember { mutableStateOf("") }
    val activeId by ColorFontThemeApplier.activeThemeId.collectAsState()

    val filtered = remember(family, search) {
        ColorFontThemeCatalog60.ALL.filter { t ->
            val famOk = family == "All" || t.theoryFamily == family
            val q = search.trim().lowercase()
            val qOk = q.isEmpty() ||
                t.name.lowercase().contains(q) ||
                t.theoryFamily.lowercase().contains(q) ||
                t.fontId.lowercase().contains(q)
            famOk && qOk
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF050505))
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Color & Font Studio (${filtered.size}/60)",
                color = Color(0xFFF5F5F7),
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text("Back", color = Color(0xFF8E8E93), modifier = Modifier.clickable { onBack() })
        }
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            singleLine = true,
            placeholder = { Text("Search theme or font...") },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ColorFontThemeCatalog60.FAMILIES.forEach { fam ->
                val sel = fam == family
                Text(
                    text = fam,
                    color = if (sel) Color(0xFF050505) else Color(0xFFF5F5F7),
                    fontSize = 12.sp,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (sel) Color(0xFFF5F5F7) else Color(0xFF1A1A1D))
                        .clickable { family = fam }
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(filtered, key = { it.id }) { theme ->
                val bg = remember(theme.backgroundHex) { ColorSettingsStore.parseColor(theme.backgroundHex) }
                val surf = remember(theme.surfaceCardHex) { ColorSettingsStore.parseColor(theme.surfaceCardHex) }
                val txt = remember(theme.primaryTextHex) { ColorSettingsStore.parseColor(theme.primaryTextHex) }
                val sub = remember(theme.secondaryTextHex) { ColorSettingsStore.parseColor(theme.secondaryTextHex) }
                val acc = remember(theme.accentHex) { ColorSettingsStore.parseColor(theme.accentHex) }
                val isApplied = activeId == theme.id

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(theme.cornerRadiusDp.coerceIn(10, 24).dp))
                        .background(bg)
                        .border(
                            width = if (isApplied) 1.5.dp else 1.dp,
                            color = if (isApplied) acc else surf,
                            shape = RoundedCornerShape(theme.cornerRadiusDp.coerceIn(10, 24).dp)
                        )
                        .clickable { ColorFontThemeApplier.apply(theme) }
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(theme.name, color = txt, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Text("${theme.theoryFamily} • ${theme.fontId}", color = sub, fontSize = 11.sp)
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            listOf(bg, surf, sub, txt, acc).forEach { swatch ->
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(swatch)
                                        .border(0.6.dp, sub.copy(alpha = 0.5f), CircleShape)
                                )
                            }
                            Text(
                                text = "WCAG ${theme.wcagContrast}:1",
                                color = sub,
                                fontSize = 10.sp
                            )
                        }
                    }
                    Text(
                        text = if (isApplied) "Applied" else "Apply",
                        color = bg,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(acc)
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }
            }
        }
    }
}
