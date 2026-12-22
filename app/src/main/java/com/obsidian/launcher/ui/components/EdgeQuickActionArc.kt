package com.obsidian.launcher.ui.components

import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.provider.MediaStore
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.obsidian.launcher.services.ObsidianVolumeAccessibilityService
import com.obsidian.launcher.services.PrivacySettingsRepository
import com.obsidian.launcher.services.SensorGuardManager
import com.obsidian.launcher.ui.theme.ObsidianColors
import kotlinx.coroutines.delay

@Composable
fun EdgeQuickActionArc(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val cameraManager = remember { context.getSystemService(CameraManager::class.java) }

    var expanded by remember { mutableStateOf(false) }
    var torchOn by remember { mutableStateOf(false) }
    var interactionTrigger by remember { mutableLongStateOf(0L) }

    LaunchedEffect(expanded, interactionTrigger) {
        if (expanded) {
            delay(4000L)
            expanded = false
        }
    }

    val slideProgress by animateFloatAsState(
        targetValue = if (expanded) 0f else 1f,
        animationSpec = spring(
            dampingRatio = 0.78f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "arcSlide"
    )

    Box(
        modifier = modifier,
        contentAlignment = Alignment.CenterEnd
    ) {
        // Slim edge trigger handle (32.dp touch target, tap or inward swipe)
        if (!expanded) {
            Box(
                modifier = Modifier
                    .width(32.dp)
                    .height(72.dp)
                    .pointerInput(Unit) {
                        detectTapGestures {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            expanded = true
                            interactionTrigger = System.currentTimeMillis()
                        }
                    }
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures { change, dragAmount ->
                            change.consume()
                            if (dragAmount < -10f) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                expanded = true
                                interactionTrigger = System.currentTimeMillis()
                            }
                        }
                    },
                contentAlignment = Alignment.CenterEnd
            ) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(44.dp)
                        .clip(CircleShape)
                        .background(ObsidianColors.HairlineSilver.copy(alpha = 0.35f))
                )
            }
        }

        if (expanded || slideProgress < 0.98f) {
            SmokedGlassSurface(
                modifier = Modifier
                    .graphicsLayer {
                        translationX = slideProgress * size.width
                        alpha = (1f - slideProgress).coerceIn(0f, 1f)
                    }
                    .padding(end = 10.dp),
                shape = RoundedCornerShape(28.dp)
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    IconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            PrivacySettingsRepository.setNotificationMasking(true)
                            SensorGuardManager.setUltraDim(0.45f)
                            expanded = false
                        },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VisibilityOff,
                            contentDescription = "Stealth Mode",
                            tint = ObsidianColors.LuminousWhite,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    IconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            ObsidianVolumeAccessibilityService.takeScreenshot()
                            expanded = false
                        },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Screenshot,
                            contentDescription = "Screenshot",
                            tint = ObsidianColors.LuminousWhite,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    IconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            ObsidianVolumeAccessibilityService.lockScreen()
                            expanded = false
                        },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "Lock Now",
                            tint = ObsidianColors.LuminousWhite,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    IconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            interactionTrigger = System.currentTimeMillis()
                            val next = !torchOn
                            val ok = runCatching {
                                val id = cameraManager?.cameraIdList?.firstOrNull { cid ->
                                    cameraManager.getCameraCharacteristics(cid)
                                        .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                                }
                                if (id != null) {
                                    cameraManager.setTorchMode(id, next)
                                    true
                                } else false
                            }.getOrDefault(false)
                            if (ok) torchOn = next
                        },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FlashlightOn,
                            contentDescription = "Torch",
                            tint = if (torchOn) ObsidianColors.LuminousWhite else ObsidianColors.HairlineSilver,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    IconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            runCatching {
                                context.startActivity(
                                    Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                )
                            }
                            expanded = false
                        },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CameraAlt,
                            contentDescription = "Camera",
                            tint = ObsidianColors.LuminousWhite,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}
