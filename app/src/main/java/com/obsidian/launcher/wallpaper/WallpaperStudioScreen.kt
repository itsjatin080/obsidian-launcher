package com.obsidian.launcher.wallpaper

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.obsidian.launcher.ui.components.SmokedGlassSurface
import com.obsidian.launcher.ui.theme.ObsidianColors

@Composable
fun WallpaperStudioScreen(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val customWallpapers by WallpaperPresetStore.customWallpapers.collectAsState()
    val activeId by WallpaperPresetStore.activeWallpaperId.collectAsState()

    var tabIndex by remember { mutableIntStateOf(0) }
    var prompt by remember { mutableStateOf("") }
    var previewSpec by remember { mutableStateOf(WallpaperTemplates.ALL.first()) }

    val previewBitmap = remember(previewSpec) {
        WallpaperGenerator.generateBitmap(previewSpec, 270, 600).asImageBitmap()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianColors.PitchBlack.copy(alpha = 0.96f))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Wallpaper Studio", color = ObsidianColors.LuminousWhite, fontSize = 20.sp, fontWeight = FontWeight.Light)
            IconButton(onClick = onDismiss) {
                Icon(Icons.Rounded.Close, contentDescription = "Close", tint = ObsidianColors.HairlineSilver)
            }
        }

        SmokedGlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp),
            shape = RoundedCornerShape(22.dp)
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Image(
                    bitmap = previewBitmap,
                    contentDescription = previewSpec.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(22.dp))
                )
                Text(
                    text = "09:41",
                    color = ObsidianColors.LuminousWhite,
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Light,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("16 Templates", "Prompt Builder", "My Wallpapers").forEachIndexed { idx, label ->
                SmokedGlassSurface(
                    modifier = Modifier.weight(1f),
                    shape = CircleShape,
                    alpha = if (tabIndex == idx) 0.95f else 0.55f,
                    onClick = { tabIndex = idx }
                ) {
                    Box(modifier = Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                        Text(
                            text = label,
                            color = if (tabIndex == idx) ObsidianColors.LuminousWhite else ObsidianColors.HairlineSilver,
                            fontSize = 11.sp,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        Box(modifier = Modifier.weight(1f)) {
            when (tabIndex) {
                0 -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(WallpaperTemplates.ALL, key = { it.id }) { tpl ->
                            SmokedGlassSurface(
                                shape = RoundedCornerShape(16.dp),
                                alpha = if (previewSpec.id == tpl.id) 0.95f else 0.65f,
                                onClick = { previewSpec = tpl }
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(tpl.name, color = ObsidianColors.LuminousWhite, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        if (tpl.id == activeId) "ACTIVE" else tpl.style.name.replace("_", " "),
                                        color = ObsidianColors.HairlineSilver,
                                        fontSize = 9.sp,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                1 -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SmokedGlassSurface(modifier = Modifier.weight(1f).height(44.dp), shape = CircleShape) {
                                Box(modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp), contentAlignment = Alignment.CenterStart) {
                                    if (prompt.isEmpty()) Text("Describe OLED wallpaper...", color = ObsidianColors.HairlineSilver, fontSize = 12.sp)
                                    BasicTextField(
                                        value = prompt,
                                        onValueChange = { prompt = it },
                                        singleLine = true,
                                        textStyle = TextStyle(color = ObsidianColors.LuminousWhite, fontSize = 13.sp),
                                        cursorBrush = SolidColor(ObsidianColors.LuminousWhite),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                            SmokedGlassSurface(
                                modifier = Modifier.height(44.dp),
                                shape = CircleShape,
                                onClick = { previewSpec = WallpaperPromptParser.parse(prompt) }
                            ) {
                                Box(modifier = Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                                    Text("Generate", color = ObsidianColors.LuminousWhite, fontSize = 12.sp)
                                }
                            }
                        }

                        Text("Intensity", color = ObsidianColors.HairlineSilver, fontSize = 11.sp)
                        Slider(
                            value = previewSpec.intensity,
                            onValueChange = { previewSpec = previewSpec.copy(intensity = it) },
                            colors = SliderDefaults.colors(thumbColor = ObsidianColors.LuminousWhite, activeTrackColor = ObsidianColors.LuminousWhite)
                        )
                        Text("Dim / Darkness", color = ObsidianColors.HairlineSilver, fontSize = 11.sp)
                        Slider(
                            value = previewSpec.dimAmount,
                            onValueChange = { previewSpec = previewSpec.copy(dimAmount = it) },
                            valueRange = 0f..0.95f,
                            colors = SliderDefaults.colors(thumbColor = ObsidianColors.LuminousWhite, activeTrackColor = ObsidianColors.LuminousWhite)
                        )
                    }
                }

                else -> {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(customWallpapers, key = { it.id }) { wp ->
                            SmokedGlassSurface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                onClick = { previewSpec = wp }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(wp.name, color = ObsidianColors.LuminousWhite, fontSize = 13.sp, modifier = Modifier.weight(1f))
                                    IconButton(onClick = { WallpaperPresetStore.deleteCustomWallpaper(wp.id) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = ObsidianColors.HairlineSilver)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SmokedGlassSurface(
                modifier = Modifier.weight(1f).height(46.dp),
                shape = CircleShape,
                onClick = { WallpaperPresetStore.applyToHome(context, previewSpec) }
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Apply to Home", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                }
            }
            SmokedGlassSurface(
                modifier = Modifier.weight(1f).height(46.dp),
                shape = CircleShape,
                onClick = { WallpaperPresetStore.applyToPhoneSystem(context, previewSpec) }
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Set System Wallpaper", color = ObsidianColors.LuminousWhite, fontSize = 12.sp)
                }
            }
        }
    }
}
