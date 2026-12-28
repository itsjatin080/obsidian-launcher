package com.obsidian.launcher.wallpaper

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.obsidian.launcher.studio.LiquidGlassCard
import com.obsidian.launcher.theme.SafeWallpaperApplier
import com.obsidian.launcher.theme.WallpaperTarget
import com.obsidian.launcher.ui.components.ObsidianPillChip
import com.obsidian.launcher.ui.components.ObsidianScreenScaffold
import com.obsidian.launcher.ui.components.ObsidianSlider
import com.obsidian.launcher.ui.theme.ObsidianColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun WallpaperStudioScreen(
    onBack: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val activeId by WallpaperPresetStore.activeWallpaperId.collectAsState()
    val activeUserBmp by WallpaperPresetStore.activeWallpaperBitmap.collectAsState()
    val customWallpapers by WallpaperPresetStore.customWallpapers.collectAsState()
    var previewSpec by remember { mutableStateOf(WallpaperTemplates.ALL.first()) }
    var previewBmp by remember { mutableStateOf<Bitmap?>(null) }
    var tabIndex by remember { mutableIntStateOf(0) }
    var filterIndex by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    var bundledWallpapers by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }

    LaunchedEffect(Unit) {
        bundledWallpapers = withContext(Dispatchers.IO) {
            val out = mutableListOf<Pair<String, String>>()
            runCatching {
                val cats = context.assets.list("wallpapers") ?: emptyArray()
                cats.sorted().forEach { cat ->
                    val files = context.assets.list("wallpapers/$cat") ?: emptyArray()
                    files.filter { it.endsWith("_thumb.webp") }.sorted().forEach { thumb ->
                        val full = thumb.replace("_thumb.webp", ".webp")
                        out.add("wallpapers/$cat/$thumb" to "wallpapers/$cat/$full")
                    }
                }
            }
            out
        }
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            WallpaperPresetStore.applyGalleryPhoto(context, uri)
            previewSpec = previewSpec.copy(
                id = "wp_user_photo",
                name = "Gallery OLED",
                isBuiltIn = false,
                dimAmount = 0.45f
            )
        }
    }

    LaunchedEffect(previewSpec) {
        val next = withContext<Bitmap>(Dispatchers.Default) {
            WallpaperGenerator.generateBitmap(previewSpec, 160, 356)
        }
        val old = previewBmp
        previewBmp = next
        if (old != null && old !== next && !old.isRecycled) {
            old.recycle()
        }
    }

    ObsidianScreenScaffold(
        title = "Wallpaper Studio",
        onBack = onBack,
        onClose = onDismiss
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Live Thumbnail Preview
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(145.dp)
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFF050505))
                    .border(0.8.dp, ObsidianColors.HairlineSilver.copy(alpha = 0.25f), RoundedCornerShape(18.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (previewSpec.id == "wp_user_photo" && activeUserBmp != null) {
                    activeUserBmp?.let { ub ->
                        Image(
                            bitmap = ub,
                            contentDescription = previewSpec.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = previewSpec.dimAmount))
                    )
                } else {
                    previewBmp?.let { bmp ->
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = previewSpec.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
                Text(previewSpec.name, color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
            }

            Spacer(modifier = Modifier.height(8.dp))

            // 4 Sub-tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("100 OLED", "Templates", "Layers", "My Photo", "Saved").forEachIndexed { idx, label ->
                    ObsidianPillChip(
                        label = label,
                        selected = tabIndex == idx,
                        onClick = { tabIndex = idx }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Box(modifier = Modifier.weight(1f)) {
                when (tabIndex) {
                    0 -> {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(bundledWallpapers, key = { it.first }) { (thumbPath, fullPath) ->
                                var thumbBmp by remember(thumbPath) { mutableStateOf<Bitmap?>(null) }
                                LaunchedEffect(thumbPath) {
                                    thumbBmp = withContext(Dispatchers.IO) {
                                        runCatching {
                                            val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                                            context.assets.open(thumbPath).use { BitmapFactory.decodeStream(it, null, opts) }
                                        }.getOrNull()
                                    }
                                }
                                LiquidGlassCard(
                                    shape = RoundedCornerShape(14.dp),
                                    onClick = {
                                        scope.launch {
                                            SafeWallpaperApplier.applyFromAsset(context, fullPath, WallpaperTarget.BOTH)
                                            onDismiss()
                                        }
                                    }
                                ) {
                                    Box(modifier = Modifier.fillMaxWidth().height(160.dp), contentAlignment = Alignment.Center) {
                                        thumbBmp?.let { bmp ->
                                            Image(bitmap = bmp.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                        }
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf("All (32)", "Minimal", "HUD", "Cosmic", "Liquid").forEachIndexed { idx, lbl ->
                                    ObsidianPillChip(label = lbl, selected = filterIndex == idx, onClick = { filterIndex = idx })
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            val list = when (filterIndex) {
                                1 -> WallpaperTemplates.ALL.subList(0, 8)
                                2 -> WallpaperTemplates.ALL.subList(8, 16)
                                3 -> WallpaperTemplates.ALL.subList(16, 24)
                                4 -> WallpaperTemplates.ALL.subList(24, 32)
                                else -> WallpaperTemplates.ALL
                            }
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(2),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(list, key = { it.id }) { tpl ->
                                    LiquidGlassCard(
                                        shape = RoundedCornerShape(14.dp),
                                        isSelected = previewSpec.id == tpl.id,
                                        onClick = { previewSpec = tpl }
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Text(tpl.name, color = ObsidianColors.LuminousWhite, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(
                                                text = if (tpl.id == activeId) "ACTIVE" else tpl.style.name.replace("_", " "),
                                                color = ObsidianColors.HairlineSilver,
                                                fontSize = 10.sp,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    2 -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            LiquidGlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("Pattern Intensity (${(previewSpec.intensity * 100).toInt()}%)", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                                    ObsidianSlider(previewSpec.intensity, { previewSpec = previewSpec.copy(intensity = it) }, 0f..1f)

                                    Text("Glow Alpha (${(previewSpec.glowAlpha * 100).toInt()}%)", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                                    ObsidianSlider(previewSpec.glowAlpha, { previewSpec = previewSpec.copy(glowAlpha = it) }, 0f..0.6f)

                                    Text("Film Grain (${(previewSpec.grainAmount * 100).toInt()}%)", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                                    ObsidianSlider(previewSpec.grainAmount, { previewSpec = previewSpec.copy(grainAmount = it) }, 0f..0.5f)

                                    Text("OLED Dim Veil (${(previewSpec.dimAmount * 100).toInt()}%)", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                                    ObsidianSlider(previewSpec.dimAmount, { previewSpec = previewSpec.copy(dimAmount = it) }, 0f..0.95f)

                                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                        Text("Accent Swatch", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            listOf("#F5F5F7", "#8E8E93", "#00F0FF", "#00E676", "#FFD700", "#E0115F").forEach { hx ->
                                                Box(
                                                    modifier = Modifier
                                                        .size(22.dp)
                                                        .clip(CircleShape)
                                                        .background(Color(android.graphics.Color.parseColor(hx)))
                                                        .border(
                                                            width = if (previewSpec.accentColorHex == hx) 2.dp else 0.6.dp,
                                                            color = ObsidianColors.LuminousWhite,
                                                            shape = CircleShape
                                                        )
                                                        .clickable { previewSpec = previewSpec.copy(accentColorHex = hx) }
                                                )
                                            }
                                        }
                                    }

                                    ObsidianPillChip(
                                        label = "Shuffle Seed",
                                        selected = false,
                                        onClick = { previewSpec = previewSpec.copy(seed = System.currentTimeMillis()) },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }

                    3 -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ObsidianPillChip(
                                label = "Pick Photo from Gallery",
                                selected = true,
                                onClick = {
                                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                            LiquidGlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("OLED Dim Veil (${(previewSpec.dimAmount * 100).toInt()}%)", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                                    ObsidianSlider(previewSpec.dimAmount, { previewSpec = previewSpec.copy(dimAmount = it) }, 0f..0.95f)
                                }
                            }
                        }
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(customWallpapers, key = { it.id }) { wp ->
                                LiquidGlassCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    isSelected = wp.id == activeId,
                                    onClick = { previewSpec = wp }
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(wp.name, color = ObsidianColors.LuminousWhite, fontSize = 14.sp)
                                        ObsidianPillChip("Delete", false, { WallpaperPresetStore.deleteCustomWallpaper(wp.id) })
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Fixed Bottom Apply Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ObsidianPillChip(
                    label = "Apply to Home",
                    selected = true,
                    onClick = {
                        WallpaperPresetStore.applyToHome(context, previewSpec)
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f)
                )
                ObsidianPillChip(
                    label = "Set System Wallpaper",
                    selected = false,
                    onClick = {
                        WallpaperPresetStore.applyToPhoneSystem(context, previewSpec)
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
