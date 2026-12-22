package com.obsidian.launcher.ui.screens

import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.obsidian.launcher.ui.components.SmokedGlassSurface
import com.obsidian.launcher.ui.theme.ObsidianColors
import kotlinx.coroutines.delay

@Composable
fun UtilityLightScreen(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val cameraManager = remember { context.getSystemService(CameraManager::class.java) }
    var fillAlpha by remember { mutableFloatStateOf(0.9f) }
    var sosActive by remember { mutableStateOf(false) }

    val backCameraId = remember {
        runCatching {
            cameraManager?.cameraIdList?.firstOrNull { id ->
                cameraManager.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        }.getOrNull()
    }

    LaunchedEffect(sosActive) {
        if (!sosActive || backCameraId == null) {
            if (backCameraId != null) runCatching { cameraManager?.setTorchMode(backCameraId, false) }
            return@LaunchedEffect
        }
        val pattern = listOf(200L, 200L, 200L, 200L, 200L, 400L, 500L, 200L, 500L, 200L, 500L, 600L)
        while (sosActive) {
            pattern.forEachIndexed { idx, ms ->
                if (!sosActive) return@LaunchedEffect
                runCatching { cameraManager?.setTorchMode(backCameraId, idx % 2 == 0) }
                delay(ms)
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            if (backCameraId != null) runCatching { cameraManager?.setTorchMode(backCameraId, false) }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White.copy(alpha = fillAlpha))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(20.dp)
    ) {
        IconButton(
            onClick = onDismiss,
            modifier = Modifier.align(Alignment.TopEnd)
        ) {
            Icon(Icons.Rounded.Close, contentDescription = "Close", tint = ObsidianColors.PitchBlack)
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SmokedGlassSurface(modifier = Modifier.fillMaxWidth(), shape = CircleShape) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Fill Light", color = ObsidianColors.LuminousWhite, fontSize = 12.sp)
                    Spacer(modifier = Modifier.padding(6.dp))
                    Slider(
                        value = fillAlpha,
                        onValueChange = { fillAlpha = it },
                        valueRange = 0.2f..1f,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            SmokedGlassSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = CircleShape,
                onClick = { sosActive = !sosActive }
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = if (sosActive) "Stop Torch SOS" else "Start Torch SOS",
                        color = ObsidianColors.LuminousWhite,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}
