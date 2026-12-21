package com.obsidian.launcher.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.obsidian.launcher.services.ActiveNotificationItem
import com.obsidian.launcher.services.NotificationRepository
import com.obsidian.launcher.services.NotificationVaultRepository
import com.obsidian.launcher.ui.theme.ObsidianColors
import kotlinx.coroutines.delay

@Composable
fun DynamicIslandPill(
    notifications: List<ActiveNotificationItem>,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val top = notifications.firstOrNull()
    val detectedOtp = remember(top?.key) {
        top?.let { NotificationVaultRepository.extractOtp("${it.title} ${it.text}") }
    }
    var showReplyInput by remember(top?.key) { mutableStateOf(false) }
    var replyText by remember(top?.key) { mutableStateOf("") }
    var interactionTrigger by remember(top?.key) { mutableLongStateOf(0L) }

    // Hold for 4.5s (reset on interaction), then collapse back into punch-hole
    LaunchedEffect(top?.key, interactionTrigger) {
        if (top != null && !showReplyInput) {
            delay(4500L)
            NotificationRepository.dismiss(top.key)
        }
    }

    AnimatedVisibility(
        visible = top != null,
        modifier = modifier.animateContentSize(
            animationSpec = spring(
                dampingRatio = 0.76f,
                stiffness = Spring.StiffnessMediumLow
            )
        ),
        enter = scaleIn(
            initialScale = 0.35f,
            transformOrigin = TransformOrigin(0.5f, 0f),
            animationSpec = spring(
                dampingRatio = 0.76f,
                stiffness = Spring.StiffnessMediumLow
            )
        ) + fadeIn(tween(180, easing = FastOutSlowInEasing)) +
            slideInVertically(
                initialOffsetY = { -it / 3 },
                animationSpec = tween(200, easing = FastOutSlowInEasing)
            ),
        exit = scaleOut(
            targetScale = 0.35f,
            transformOrigin = TransformOrigin(0.5f, 0f),
            animationSpec = tween(160, easing = FastOutSlowInEasing)
        ) + fadeOut(tween(150)) +
            slideOutVertically(
                targetOffsetY = { -it / 3 },
                animationSpec = tween(160, easing = FastOutSlowInEasing)
            )
    ) {
        if (top != null) {
            SmokedGlassSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(top.key) {
                        var dragY = 0f
                        detectVerticalDragGestures(
                            onDragStart = {
                                dragY = 0f
                                interactionTrigger = System.currentTimeMillis()
                            }
                        ) { _, dragAmount ->
                            dragY += dragAmount
                            if (dragY < -40f) {
                                NotificationRepository.dismiss(top.key)
                            }
                        }
                    },
                shape = RoundedCornerShape(24.dp),
                onClick = {
                    interactionTrigger = System.currentTimeMillis()
                    runCatching { top.contentIntent?.send() }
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

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = top.title,
                                color = ObsidianColors.LuminousWhite,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (top.text.isNotEmpty()) {
                                Text(
                                    text = top.text,
                                    color = ObsidianColors.HairlineSilver,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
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

                        IconButton(
                            onClick = { NotificationRepository.dismiss(top.key) },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Dismiss",
                                tint = ObsidianColors.HairlineSilver,
                                modifier = Modifier.size(16.dp)
                            )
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
