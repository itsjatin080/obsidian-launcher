package com.obsidian.launcher.packs.motion

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

@Composable
fun MotionPackPickerScreen(onBack: () -> Unit = {}) {
    var selectedCategory by remember { mutableStateOf("All") }
    var search by remember { mutableStateOf("") }
    val appliedId by MotionTemplateApplier.lastAppliedId.collectAsState()

    val filtered = remember(selectedCategory, search) {
        MotionPresetCatalog108.ALL.filter { preset ->
            val catMatch = selectedCategory == "All" || preset.category == selectedCategory
            val q = search.trim().lowercase()
            val qMatch = q.isEmpty() ||
                preset.name.lowercase().contains(q) ||
                preset.moodTag.lowercase().contains(q) ||
                preset.description.lowercase().contains(q)
            catMatch && qMatch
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
                text = "Motion Vault (${filtered.size}/108)",
                color = Color(0xFFF5F5F7),
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "Back",
                color = Color(0xFF8E8E93),
                modifier = Modifier.clickable { onBack() }
            )
        }
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            singleLine = true,
            placeholder = { Text("Search animation preset...") },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MotionPresetCatalog108.CATEGORIES.forEach { cat ->
                val active = cat == selectedCategory
                Text(
                    text = cat,
                    color = if (active) Color(0xFF050505) else Color(0xFFF5F5F7),
                    fontSize = 12.sp,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (active) Color(0xFFF5F5F7) else Color(0xFF1A1A1D))
                        .clickable { selectedCategory = cat }
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(filtered, key = { it.id }) { preset ->
                MotionPresetCard(
                    preset = preset,
                    isApplied = appliedId == preset.id,
                    onApply = { MotionTemplateApplier.apply(preset) }
                )
            }
        }
    }
}

@Composable
private fun MotionPresetCard(
    preset: MotionTemplatePreset,
    isApplied: Boolean,
    onApply: () -> Unit
) {
    var pulse by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pulse) 1.25f else 1f,
        animationSpec = spring(
            dampingRatio = preset.springDamping.coerceIn(0.45f, 1.0f),
            stiffness = preset.springStiffness.coerceIn(180f, 900f)
        ),
        label = "motionPreviewDot"
    )
    LaunchedEffect(pulse) {
        if (pulse) {
            delay(260)
            pulse = false
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF121215))
            .border(
                width = 1.dp,
                color = if (isApplied) Color(0xFFF5F5F7) else Color(0xFF2C2C32),
                shape = RoundedCornerShape(18.dp)
            )
            .clickable { pulse = true }
            .padding(14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                    .clip(CircleShape)
                    .background(if (isApplied) Color(0xFFF5F5F7) else Color(0xFF3A3A40))
            )
            Column {
                Text(preset.name, color = Color(0xFFF5F5F7), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text("${preset.category} • ${preset.moodTag}", color = Color(0xFF8E8E93), fontSize = 11.sp)
                Text(
                    "d:${preset.springDamping} s:${preset.springStiffness.toInt()} • ${preset.speedMultiplier}x",
                    color = Color(0xFF636368),
                    fontSize = 10.sp
                )
            }
        }
        Text(
            text = if (isApplied) "Applied" else "Apply",
            color = if (isApplied) Color(0xFF050505) else Color(0xFFF5F5F7),
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier
                .clip(CircleShape)
                .background(if (isApplied) Color(0xFFF5F5F7) else Color(0xFF26262B))
                .clickable {
                    pulse = true
                    onApply()
                }
                .padding(horizontal = 14.dp, vertical = 7.dp)
        )
    }
}
