package com.obsidian.launcher.packs.ui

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import android.widget.Toast
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun UiLayoutPickerScreen(onBack: () -> Unit = {}) {
    val context = LocalContext.current
    var family by remember { mutableStateOf("All") }
    var search by remember { mutableStateOf("") }
    val active by UiLayoutPackStore.activeLayout.collectAsState()
    var previewLayout by remember { mutableStateOf(active) }

    val filtered = remember(family, search) {
        UiLayoutCatalog105.ALL.filter { l ->
            val famOk = family == "All" || l.family == family
            val q = search.trim().lowercase()
            val qOk = q.isEmpty() || l.name.lowercase().contains(q) || l.family.lowercase().contains(q)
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
                text = "UI Layout Vault (${filtered.size}/105)",
                color = Color(0xFFF5F5F7),
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text("Back", color = Color(0xFF8E8E93), modifier = Modifier.clickable { onBack() })
        }
        Spacer(Modifier.height(10.dp))
        // Sticky Live Home Preview Mini Phone Frame
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF0A0A0D))
                .border(0.6.dp, Color(0xFF26262C), RoundedCornerShape(16.dp))
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(previewLayout.name, color = Color(0xFFF5F5F7), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                Text("${previewLayout.family} • ${previewLayout.clockPosition.name} • ${previewLayout.iconShape.label}", color = Color(0xFF8E8E93), fontSize = 11.sp, maxLines = 1)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (active.id == previewLayout.id) "Active Layout" else "Apply Layout",
                    color = if (active.id == previewLayout.id) Color(0xFF8E8E93) else Color(0xFF050505),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (active.id == previewLayout.id) Color(0xFF1A1A1F) else Color(0xFFF5F5F7))
                        .clickable {
                            UiLayoutPackStore.apply(previewLayout)
                            Toast.makeText(context, "Applied: ${previewLayout.name}", Toast.LENGTH_SHORT).show()
                        }
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Box(
                modifier = Modifier
                    .size(width = 68.dp, height = 112.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF050505))
                    .border(0.8.dp, Color(0xFF3A3A42), RoundedCornerShape(12.dp))
                    .padding(6.dp)
            ) {
                Text(
                    "16:57",
                    color = Color(0xFFF5F5F7),
                    fontSize = 10.sp,
                    modifier = Modifier.align(
                        if (previewLayout.clockPosition == ClockZone.TOP_LEFT || previewLayout.clockPosition == ClockZone.BOTTOM_LEFT)
                            Alignment.TopStart else Alignment.TopCenter
                    )
                )
                Row(
                    modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    val tileShape = when (previewLayout.iconShape) {
                        IconShape.CIRCLE -> CircleShape
                        IconShape.SQUIRCLE -> RoundedCornerShape(4.dp)
                        IconShape.ROUNDED -> RoundedCornerShape(2.dp)
                        else -> CircleShape
                    }
                    repeat(previewLayout.columns.coerceIn(3, 6)) {
                        Box(Modifier.size(7.dp).clip(tileShape).background(Color(0xFFF5F5F7).copy(alpha = 0.78f)))
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF121215))
                .border(0.5.dp, Color(0xFF26262C), RoundedCornerShape(12.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            if (search.isEmpty()) {
                Text("Search UI layout...", color = Color(0xFF8E8E93), fontSize = 13.sp)
            }
            BasicTextField(
                value = search,
                onValueChange = { search = it },
                singleLine = true,
                textStyle = TextStyle(color = Color(0xFFF5F5F7), fontSize = 13.sp),
                cursorBrush = SolidColor(Color(0xFFF5F5F7)),
                modifier = Modifier.fillMaxWidth()
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            UiLayoutCatalog105.FAMILIES.forEach { fam ->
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
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(filtered, key = { it.id }) { layout ->
                UiLayoutCard(
                    preset = layout,
                    isActive = active.id == layout.id,
                    onApply = { previewLayout = layout }
                )
            }
        }
    }
}

@Composable
private fun UiLayoutCard(
    preset: UiLayoutPreset,
    isActive: Boolean,
    onApply: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF121215))
            .border(
                width = if (isActive) 1.5.dp else 1.dp,
                color = if (isActive) Color(0xFFF5F5F7) else Color(0xFF2C2C32),
                shape = RoundedCornerShape(18.dp)
            )
            .clickable { onApply() }
            .padding(12.dp)
    ) {
        // Mini phone wireframe preview
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp)
                .clip(RoundedCornerShape(preset.cornerRadiusDp.coerceIn(6, 20).dp))
                .background(Color(0xFF08080A))
                .border(0.8.dp, Color(0xFF333339), RoundedCornerShape(preset.cornerRadiusDp.coerceIn(6, 20).dp))
                .padding(8.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = if (preset.clockPosition == ClockZone.TOP_LEFT || preset.clockPosition == ClockZone.BOTTOM_LEFT)
                Alignment.Start else Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .width((28 * preset.clockScale).dp)
                    .height(8.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFF5F5F7).copy(alpha = 0.85f))
            )
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                repeat(preset.rows.coerceAtMost(3)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        repeat(preset.columns.coerceAtMost(5)) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(if (preset.iconShape == IconShape.CIRCLE || preset.iconShape == IconShape.DOT_CIRCLE) CircleShape else RoundedCornerShape(2.dp))
                                    .background(Color(0xFF8E8E93).copy(alpha = preset.glassAlpha))
                            )
                        }
                    }
                }
            }
            if (preset.dockStyle != DockStyle.NONE) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.75f)
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFF5F5F7).copy(alpha = 0.3f))
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = preset.name,
            color = Color(0xFFF5F5F7),
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = "${preset.columns}x${preset.rows} • ${preset.dockStyle.label}",
            color = Color(0xFF8E8E93),
            fontSize = 10.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = if (isActive) "Active" else "Apply",
            color = if (isActive) Color(0xFF050505) else Color(0xFFF5F5F7),
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier
                .clip(CircleShape)
                .background(if (isActive) Color(0xFFF5F5F7) else Color(0xFF26262B))
                .padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}
