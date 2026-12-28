package com.obsidian.launcher.ui.components

import android.app.ActivityOptions
import android.content.Intent
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import com.obsidian.launcher.apps.MotionMode
import com.obsidian.launcher.motion.IslandNotifAnim
import com.obsidian.launcher.motion.MotionPresetStore
import com.obsidian.launcher.motion.ObsidianMotionEngine
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.obsidian.launcher.notifications.NotificationSettingsStore
import com.obsidian.launcher.services.ActiveNotificationItem
import com.obsidian.launcher.services.NotificationRepository
import com.obsidian.launcher.services.NotificationVaultRepository
import com.obsidian.launcher.services.PrivacySettingsRepository
import com.obsidian.launcher.ui.theme.ObsidianColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

@Composable
fun DynamicIslandPill(
    notifications: List<ActiveNotificationItem>,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val privacyState by PrivacySettingsRepository.state.collectAsState()
    val notifSettings by NotificationSettingsStore.settings.collectAsState()
    val top = notifications.firstOrNull()
    val detectedOtp = remember(top?.key) {
        top?.let { NotificationVaultRepository.extractOtp("${it.title} ${it.text}") }
    }
    var showReplyInput by remember(top?.key) { mutableStateOf(false) }
    var replyText by remember(top?.key) { mutableStateOf("") }
    var interactionTrigger by remember(top?.key) { mutableLongStateOf(0L) }
    var isDragging by remember(top?.key) { mutableStateOf(false) }
    var isExpanded by remember(top?.key) { mutableStateOf(false) }

    val offsetX = remember(top?.key) { Animatable(0f) }
    val offsetY = remember(top?.key) { Animatable(0f) }

    // Two-step flow: compact bubble for 250ms -> expand into full top banner
    LaunchedEffect(top?.key) {
        if (top != null) {
            isExpanded = false
            delay(250L)
            isExpanded = true
        }
    }

    // Hold for configured duration (reset on interaction/drag), then collapse
    LaunchedEffect(top?.key, interactionTrigger, isDragging, notifSettings.islandDurationMs) {
        if (top != null && !showReplyInput && !isDragging) {
            delay(notifSettings.islandDurationMs.toLong().coerceIn(1500L, 15000L))
            NotificationRepository.dismiss(top.key)
        }
    }

    val motion by MotionPresetStore.settings.collectAsState()
    val isInstantIsland = motion.masterMode == MotionMode.OFF_INSTANT || motion.islandNotif == IslandNotifAnim.INSTANT_BADGE
    val enterDur = ObsidianMotionEngine.scaledDuration(180, motion.speedMultiplier, isInstantIsland)
    val exitDur = ObsidianMotionEngine.scaledDuration(160, motion.speedMultiplier, isInstantIsland)

    AnimatedVisibility(
        visible = top != null,
        modifier = modifier
            .padding(top = notifSettings.islandTopOffsetDp.dp)
            .animateContentSize(
                animationSpec = if (isInstantIsland) snap() else ObsidianMotionEngine.dynamicSpring(motion.springDamping, motion.springStiffness)
            ),
        enter = if (isInstantIsland) {
            fadeIn(snap())
        } else {
            scaleIn(
                initialScale = 0.2f,
                transformOrigin = TransformOrigin(0.5f, 0f),
                animationSpec = ObsidianMotionEngine.dynamicSpring(motion.springDamping, motion.springStiffness)
            ) + fadeIn(tween(enterDur, easing = FastOutSlowInEasing))
        },
        exit = if (isInstantIsland) {
            fadeOut(snap())
        } else {
            scaleOut(
                targetScale = 0.2f,
                transformOrigin = TransformOrigin(0.5f, 0f),
                animationSpec = tween(exitDur, easing = FastOutSlowInEasing)
            ) + fadeOut(tween(exitDur.coerceAtLeast(16)))
        }
    ) {
        if (top != null) {
            val colorSettings by com.obsidian.launcher.color.ColorSettingsStore.settings.collectAsState()
            val borderTint = remember(colorSettings.glassBorderHex, colorSettings.notifAccentHex) {
                if (colorSettings.notifAccentHex != "#F5F5F7") {
                    com.obsidian.launcher.color.ColorSettingsStore.parseColor(colorSettings.notifAccentHex, ObsidianColors.HairlineSilver)
                } else {
                    com.obsidian.launcher.color.ColorSettingsStore.parseColor(colorSettings.glassBorderHex, ObsidianColors.HairlineSilver)
                }
            }
            SmokedGlassSurface(
                borderColor = borderTint.copy(alpha = 0.45f),
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        translationX = offsetX.value
                        translationY = offsetY.value
                    }
                    .pointerInput(top.key) {
                        detectDragGestures(
                            onDragStart = {
                                isDragging = true
                                interactionTrigger = System.currentTimeMillis()
                            },
                            onDragEnd = {
                                isDragging = false
                                interactionTrigger = System.currentTimeMillis()
                                if (abs(offsetX.value) > 120f || offsetY.value < -60f) {
                                    NotificationRepository.dismiss(top.key)
                                } else {
                                    scope.launch {
                                        offsetX.animateTo(0f, spring(dampingRatio = 0.75f))
                                    }
                                    scope.launch {
                                        offsetY.animateTo(0f, spring(dampingRatio = 0.75f))
                                    }
                                }
                            },
                            onDragCancel = {
                                isDragging = false
                                scope.launch { offsetX.animateTo(0f) }
                                scope.launch { offsetY.animateTo(0f) }
                            }
                        ) { change, dragAmount ->
                            change.consume()
                            scope.launch {
                                offsetX.snapTo(offsetX.value + dragAmount.x)
                                offsetY.snapTo((offsetY.value + dragAmount.y).coerceAtMost(20f))
                            }
                        }
                    },
                shape = RoundedCornerShape(24.dp),
                onClick = {
                    val launched = runCatching {
                        val pi = top.contentIntent
                        if (pi != null) {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                                val opts = ActivityOptions.makeBasic().apply {
                                    pendingIntentBackgroundActivityStartMode =
                                        ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                                }.toBundle()
                                pi.send(context, 0, null, null, null, null, opts)
                            } else {
                                pi.send()
                            }
                            true
                        } else {
                            false
                        }
                    }.getOrDefault(false)

                    if (!launched) {
                        runCatching {
                            val launch = context.packageManager.getLaunchIntentForPackage(top.packageName)
                            if (launch != null) {
                                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                context.startActivity(launch)
                            }
                        }
                    }
                    NotificationRepository.dismiss(top.key)
                }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val iconBitmap = remember(top.key) {
                            runCatching { top.icon?.toBitmap(48, 48)?.asImageBitmap() }.getOrNull()
                        }
                        if (iconBitmap != null) {
                            Image(
                                bitmap = iconBitmap,
                                contentDescription = top.title,
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                            )
                        }

                        if (isExpanded) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (privacyState.notificationMasking) "New Notification" else top.title,
                                color = ObsidianColors.LuminousWhite,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (top.text.isNotEmpty() && !privacyState.notificationMasking) {
                                Text(
                                    text = top.text,
                                    color = ObsidianColors.HairlineSilver,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        }

                        if (detectedOtp != null) {
                            SmokedGlassSurface(
                                shape = CircleShape,
                                alpha = 0.9f,
                                onClick = {
                                    NotificationVaultRepository.copyOtpToClipboard(context, detectedOtp)
                                    NotificationRepository.dismiss(top.key)
                                }
                            ) {
                                Text(
                                    text = "Copy OTP",
                                    color = ObsidianColors.LuminousWhite,
                                    fontSize = 11.sp,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }

                        if (top.remoteInput != null) {
                            IconButton(
                                onClick = {
                                    interactionTrigger = System.currentTimeMillis()
                                    showReplyInput = !showReplyInput
                                },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Reply,
                                    contentDescription = "Reply",
                                    tint = ObsidianColors.LuminousWhite,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    if (showReplyInput && top.remoteInput != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SmokedGlassSurface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(36.dp),
                                shape = CircleShape,
                                alpha = 0.6f
                            ) {
                                BasicTextField(
                                    value = replyText,
                                    onValueChange = {
                                        interactionTrigger = System.currentTimeMillis()
                                        replyText = it
                                    },
                                    singleLine = true,
                                    textStyle = TextStyle(
                                        color = ObsidianColors.LuminousWhite,
                                        fontSize = 13.sp
                                    ),
                                    cursorBrush = SolidColor(ObsidianColors.LuminousWhite),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    if (replyText.isNotBlank()) {
                                        NotificationRepository.sendInlineReply(top, replyText)
                                        replyText = ""
                                        showReplyInput = false
                                    }
                                },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Send,
                                    contentDescription = "Send Reply",
                                    tint = ObsidianColors.LuminousWhite,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
