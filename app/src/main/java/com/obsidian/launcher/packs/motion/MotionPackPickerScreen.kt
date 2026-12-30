package com.obsidian.launcher.packs.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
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
import androidx.compose.runtime.mutableIntStateOf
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
    var previewPreset by remember { mutableStateOf(MotionPresetCatalog108.ALL.first()) }
    var demoTrigger by remember { mutableIntStateOf(0) }
    var confirmBanner by remember { mutableStateOf<String?>(null) }
    val demoAnim = remember { Animatable(0f) }

    LaunchedEffect(demoTrigger, previewPreset.id) {
        demoAnim.snapTo(0f)
        if (previewPreset.speedMultiplier <= 0.01f) {
            demoAnim.snapTo(1f)
        } else {
            demoAnim.animateTo(
                1f,
                spring(
                    dampingRatio = previewPreset.springDamping.coerceIn(0.45f, 1.0f),
                    stiffness = previewPreset.springStiffness.coerceIn(180f, 900f)
                )
            )
        }
    }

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
        // Sticky Live Motion Demo Card
        val p = demoAnim.value
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(132.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF0A0A0D))
                .border(0.6.dp, Color(0xFF26262C), RoundedCornerShape(16.dp))
                .padding(12.dp)
        ) {
            Column(modifier = Modifier.align(Alignment.TopStart)) {
                Text(previewPreset.name, color = Color(0xFFF5F5F7), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    "Damp ${previewPreset.springDamping} • Stiff ${previewPreset.springStiffness.toInt()} • ${previewPreset.speedMultiplier}x",
                    color = Color(0xFF8E8E93),
                    fontSize = 11.sp
                )
            }
            Text(
                text = "Replay Demo",
                color = Color(0xFF050505),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .clip(CircleShape)
                    .background(Color(0xFFF5F5F7))
                    .clickable { demoTrigger++ }
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            )
            Column(
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    "Applied to: Home • Drawer • Cards • Settings",
                    color = Color(0xFF64D2FF),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF141418))
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                    ) {
                        Text(
                            "1. Home Swipe",
                            color = Color(0xFFF5F5F7),
                            fontSize = 10.sp,
                            modifier = Modifier.graphicsLayer { translationX = (1f - p) * 18f }
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF141418))
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                    ) {
                        Text(
                            "2. App Drawer",
                            color = Color(0xFFF5F5F7),
                            fontSize = 10.sp,
                            modifier = Modifier.graphicsLayer { translationY = (1f - p) * 12f }
                        )
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF141418))
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                    ) {
                        Text(
                            "3. Card Tap",
                            color = Color(0xFFF5F5F7),
                            fontSize = 10.sp,
                            modifier = Modifier.graphicsLayer {
                                val sVal = 0.88f + 0.12f * p
                                scaleX = sVal
                                scaleY = sVal
                            }
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF141418))
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                    ) {
                        Text(
                            "4. Settings",
                            color = Color(0xFFF5F5F7),
                            fontSize = 10.sp,
                            modifier = Modifier.graphicsLayer {
                                alpha = 0.35f + 0.65f * p
                                translationX = (1f - p) * 10f
                            }
                        )
                    }
                }
            }
        }
        confirmBanner?.let { banner ->
            Spacer(Modifier.height(6.dp))
            Text(banner, color = Color(0xFF30D158), fontSize = 12.sp, fontWeight = FontWeight.Medium)
        }
        Spacer(Modifier.height(8.dp))
        // 1-Tap Delete Dust Demo
        var dustDemoDissolving by remember { mutableStateOf(false) }
        var dustDemoVisible by remember { mutableStateOf(true) }
        LaunchedEffect(dustDemoVisible) {
            if (!dustDemoVisible) {
                delay(600L)
                dustDemoVisible = true
            }
        }
        if (dustDemoVisible) {
            com.obsidian.launcher.ui.components.ParticleDissolveBox(
                dissolving = dustDemoDissolving,
                onFinished = {
                    dustDemoDissolving = false
                    dustDemoVisible = false
                }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF121215))
                        .border(0.5.dp, Color(0xFF26262C), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Delete Dust Demo", color = Color(0xFFF5F5F7), fontSize = 12.sp)
                    Text(
                        text = "Delete",
                        color = Color(0xFFFF453A),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color(0xFF1E1E24))
                            .clickable { dustDemoDissolving = true }
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    )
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
                Text("Search animation preset...", color = Color(0xFF8E8E93), fontSize = 13.sp)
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
                Box(modifier = Modifier.clickable { previewPreset = preset; demoTrigger++ }) {
                    MotionPresetCard(
                        preset = preset,
                        isApplied = appliedId == preset.id,
                        onApply = {
                            previewPreset = preset
                            demoTrigger++
                            MotionTemplateApplier.apply(preset)
                            confirmBanner = "Applied: ${preset.name}"
                        }
                    )
                }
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
