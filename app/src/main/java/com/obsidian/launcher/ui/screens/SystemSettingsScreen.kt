package com.obsidian.launcher.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.obsidian.launcher.services.DialSide
import com.obsidian.launcher.services.ObsidianSettingsRepository
import com.obsidian.launcher.ui.components.SmokedGlassSurface
import com.obsidian.launcher.ui.theme.ObsidianColors

@Composable
fun SystemSettingsScreen(
    onOpenFocusMode: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val settings by ObsidianSettingsRepository.settings.collectAsState()

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) ObsidianSettingsRepository.exportConfigToUri(context, uri)
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) ObsidianSettingsRepository.importConfigFromUri(context, uri)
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
            Text(
                text = "System",
                color = ObsidianColors.LuminousWhite,
                fontSize = 22.sp,
                fontWeight = FontWeight.Light
            )
            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close System Settings",
                    tint = ObsidianColors.HairlineSilver
                )
            }
        }

        // Dial Side
        SmokedGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            onClick = {
                ObsidianSettingsRepository.setDialSide(
                    if (settings.dialSide == DialSide.RIGHT) DialSide.LEFT else DialSide.RIGHT
                )
            }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Volume Dial Side", color = ObsidianColors.LuminousWhite, fontSize = 14.sp)
                Text(settings.dialSide.name, color = ObsidianColors.HairlineSilver, fontSize = 14.sp)
            }
        }

        // Dial Hold Duration
        SmokedGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            onClick = {
                val next = when (settings.dialHoldSeconds) {
                    3 -> 5
                    5 -> 8
                    else -> 3
                }
                ObsidianSettingsRepository.setDialHoldSeconds(next)
            }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Volume Dial Hold Duration", color = ObsidianColors.LuminousWhite, fontSize = 14.sp)
                Text("${settings.dialHoldSeconds}s", color = ObsidianColors.HairlineSilver, fontSize = 14.sp)
            }
        }

        // Edge Trigger Vertical Position
        SmokedGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Text("Edge Trigger Position", color = ObsidianColors.LuminousWhite, fontSize = 14.sp)
                Slider(
                    value = settings.edgeTriggerFraction,
                    onValueChange = { ObsidianSettingsRepository.setEdgeTriggerFraction(it) },
                    valueRange = 0.25f..0.85f,
                    colors = SliderDefaults.colors(
                        thumbColor = ObsidianColors.LuminousWhite,
                        activeTrackColor = ObsidianColors.LuminousWhite,
                        inactiveTrackColor = ObsidianColors.HairlineSilver.copy(alpha = 0.25f)
                    )
                )
            }
        }

        // OLED Charging Toggle
        SmokedGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("OLED Charging Screen", color = ObsidianColors.LuminousWhite, fontSize = 14.sp)
                Switch(
                    checked = settings.oledChargingEnabled,
                    onCheckedChange = { ObsidianSettingsRepository.setOledChargingEnabled(it) }
                )
            }
        }

        // Focus Mode
        SmokedGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            onClick = onOpenFocusMode
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Focus / Detox Mode", color = ObsidianColors.LuminousWhite, fontSize = 14.sp)
                Text("Configure", color = ObsidianColors.HairlineSilver, fontSize = 13.sp)
            }
        }

        // Export / Import Config
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SmokedGlassSurface(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                shape = CircleShape,
                onClick = { exportLauncher.launch("obsidian-backup.json") }
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Export JSON", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                }
            }
            SmokedGlassSurface(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                shape = CircleShape,
                onClick = { importLauncher.launch(arrayOf("application/json")) }
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Import JSON", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        // Check Update (zero INTERNET permission via ACTION_VIEW)
        SmokedGlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = CircleShape,
            onClick = {
                val intent = Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://github.com/itsjatin080/obsidian-launcher/releases/latest")
                )
                runCatching { context.startActivity(intent) }
            }
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Check Update", color = ObsidianColors.HairlineSilver, fontSize = 13.sp)
            }
        }
    }
}
