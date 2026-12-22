package com.obsidian.launcher.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.obsidian.launcher.services.AppEntry
import com.obsidian.launcher.services.FocusRepository
import com.obsidian.launcher.ui.components.SmokedGlassSurface
import com.obsidian.launcher.ui.theme.ObsidianColors
import kotlinx.coroutines.delay

@Composable
fun FocusModeScreen(
    apps: List<AppEntry>,
    onDismiss: () -> Unit
) {
    val focusState by FocusRepository.state.collectAsState()
    var selectedMinutes by remember { mutableIntStateOf(25) }
    var remainingMs by remember { mutableLongStateOf(0L) }

    LaunchedEffect(focusState.isActive, focusState.endTimeMs) {
        while (focusState.isActive) {
            val left = (focusState.endTimeMs - System.currentTimeMillis()).coerceAtLeast(0L)
            remainingMs = left
            if (left == 0L) {
                FocusRepository.stopFocus()
                break
            }
            delay(1000L)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianColors.PitchBlack.copy(alpha = 0.96f))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Focus / Detox",
                color = ObsidianColors.LuminousWhite,
                fontSize = 22.sp,
                fontWeight = FontWeight.Light
            )
            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close Focus",
                    tint = ObsidianColors.HairlineSilver
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp),
            contentAlignment = Alignment.Center
        ) {
            val totalMs = selectedMinutes * 60_000f
            val sweep = if (focusState.isActive && totalMs > 0f) {
                360f * (remainingMs.toFloat() / totalMs).coerceIn(0f, 1f)
            } else {
                360f
            }

            Canvas(modifier = Modifier.size(136.dp)) {
                val stroke = 2.5.dp.toPx()
                drawCircle(
                    color = ObsidianColors.SmokedGlass,
                    radius = size.minDimension / 2f - stroke,
                    style = Stroke(width = stroke)
                )
                drawArc(
                    color = ObsidianColors.LuminousWhite,
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = Offset(stroke, stroke),
                    size = Size(size.width - stroke * 2, size.height - stroke * 2),
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }

            val mins = if (focusState.isActive) (remainingMs / 60_000L).toInt() else selectedMinutes
            val secs = if (focusState.isActive) ((remainingMs % 60_000L) / 1000L).toInt() else 0
            Text(
                text = if (focusState.isActive) "%02d:%02d".format(mins, secs) else "${selectedMinutes}m",
                color = ObsidianColors.LuminousWhite,
                fontSize = 28.sp,
                fontWeight = FontWeight.Light
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(15, 25, 45, 60).forEach { m ->
                SmokedGlassSurface(
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp),
                    shape = CircleShape,
                    alpha = if (selectedMinutes == m) 0.95f else 0.65f,
                    onClick = { if (!focusState.isActive) selectedMinutes = m }
                ) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "${m}m",
                            color = if (selectedMinutes == m) ObsidianColors.LuminousWhite else ObsidianColors.HairlineSilver,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        SmokedGlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = CircleShape,
            alpha = 0.92f,
            onClick = {
                if (focusState.isActive) FocusRepository.stopFocus()
                else FocusRepository.startFocus(selectedMinutes)
            }
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = if (focusState.isActive) "End Focus Session" else "Start Focus",
                    color = ObsidianColors.LuminousWhite,
                    fontSize = 14.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Apps paused during Focus",
            color = ObsidianColors.HairlineSilver,
            fontSize = 12.sp
        )

        Spacer(modifier = Modifier.height(8.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(apps, key = { it.packageName }) { app ->
                val blocked = app.packageName in focusState.blockedPackages
                SmokedGlassSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    onClick = { FocusRepository.toggleBlockedApp(app.packageName) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = app.label,
                            color = ObsidianColors.LuminousWhite,
                            fontSize = 14.sp
                        )
                        if (blocked) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Selected",
                                tint = ObsidianColors.LuminousWhite,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FocusPauseCurtain(
    remainingMs: Long,
    onExitFocus: () -> Unit,
    onDismiss: () -> Unit
) {
    var holding by remember { mutableStateOf(false) }

    LaunchedEffect(holding) {
        if (holding) {
            delay(3000L)
            onExitFocus()
        }
    }

    val mins = (remainingMs / 60_000L).toInt().coerceAtLeast(0)
    val secs = ((remainingMs % 60_000L) / 1000L).toInt().coerceAtLeast(0)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianColors.PitchBlack)
            .pointerInput(Unit) { detectTapGestures(onTap = { onDismiss() }) },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Focus Mode Active",
                color = ObsidianColors.LuminousWhite,
                fontSize = 22.sp,
                fontWeight = FontWeight.Light
            )
            Text(
                text = "%02d:%02d remaining".format(mins, secs),
                color = ObsidianColors.HairlineSilver,
                fontSize = 14.sp
            )
            SmokedGlassSurface(
                modifier = Modifier
                    .height(48.dp)
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onPress = {
                                holding = true
                                tryAwaitRelease()
                                holding = false
                            }
                        )
                    },
                shape = CircleShape
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (holding) "Holding..." else "Hold 3s to Exit Focus",
                        color = ObsidianColors.LuminousWhite,
                        fontSize = 13.sp
                    )
                }
            }
        }
    }
}
