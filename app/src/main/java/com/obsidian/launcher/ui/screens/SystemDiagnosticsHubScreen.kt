package com.obsidian.launcher.ui.screens

import android.app.role.RoleManager
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.obsidian.launcher.core.BuildInstanceIdManager
import com.obsidian.launcher.link.ObsidianLinkStore
import com.obsidian.launcher.services.ObsidianVolumeAccessibilityService
import com.obsidian.launcher.studio.LiquidGlassCard
import com.obsidian.launcher.studio.ObsidianBackupManager
import com.obsidian.launcher.ui.components.ObsidianPillChip
import com.obsidian.launcher.ui.components.ObsidianScreenScaffold
import com.obsidian.launcher.ui.theme.ObsidianColors

@Composable
fun SystemDiagnosticsHubScreen(
    onOpenDiagnostics: () -> Unit = {},
    onOpenObsidianLink: () -> Unit = {},
    onBack: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val myLinkId by ObsidianLinkStore.myId.collectAsState()
    val accActive = ObsidianVolumeAccessibilityService.instance != null
    var buildId by remember { mutableStateOf("...") }
    LaunchedEffect(Unit) {
        buildId = BuildInstanceIdManager.getOrCreateBuildId(context)
    }

    val homeRoleLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(ObsidianBackupManager.exportBackupJson().toByteArray(Charsets.UTF_8))
                }
            }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                if (raw != null) ObsidianBackupManager.importBackupJson(context, raw)
            }
        }
    }

    ObsidianScreenScaffold(
        title = "System & Diagnostics",
        onBack = onBack,
        onClose = onDismiss,
        statusPill = buildId
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                onClick = {
                    runCatching {
                        context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                }
            ) {
                Row(Modifier.fillMaxWidth().padding(14.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    Column {
                        Text("Accessibility Service", color = ObsidianColors.LuminousWhite, fontSize = 14.sp)
                        Text(if (accActive) "ACTIVE" else "OFF — Tap to enable", color = ObsidianColors.HairlineSilver, fontSize = 12.sp)
                    }
                    Text("Settings", color = ObsidianColors.HairlineSilver, fontSize = 12.sp)
                }
            }

            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                onClick = onOpenObsidianLink
            ) {
                Row(Modifier.fillMaxWidth().padding(14.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    Column {
                        Text("Obsidian Link P2P", color = ObsidianColors.LuminousWhite, fontSize = 14.sp)
                        Text("ID: $myLinkId", color = ObsidianColors.HairlineSilver, fontSize = 12.sp)
                    }
                    Text("Open", color = ObsidianColors.HairlineSilver, fontSize = 12.sp)
                }
            }

            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                onClick = onOpenDiagnostics
            ) {
                Row(Modifier.fillMaxWidth().padding(14.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    Text("Diagnostics & Crash Vault", color = ObsidianColors.LuminousWhite, fontSize = 14.sp)
                    Text("Open", color = ObsidianColors.HairlineSilver, fontSize = 12.sp)
                }
            }

            ObsidianPillChip(
                label = "Set as Default Launcher",
                selected = false,
                onClick = {
                    runCatching {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            val rm = context.getSystemService(RoleManager::class.java)
                            if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_HOME) && !rm.isRoleHeld(RoleManager.ROLE_HOME)) {
                                homeRoleLauncher.launch(rm.createRequestRoleIntent(RoleManager.ROLE_HOME))
                                return@runCatching
                            }
                        }
                        context.startActivity(Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )

            ObsidianPillChip(
                label = "Export Backup (.json)",
                selected = false,
                onClick = { exportLauncher.launch("obsidian_backup.json") },
                modifier = Modifier.fillMaxWidth()
            )

            ObsidianPillChip(
                label = "Import Backup (.json)",
                selected = false,
                onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                modifier = Modifier.fillMaxWidth()
            )

            ObsidianPillChip(
                label = "Reset Studio to Defaults",
                selected = false,
                onClick = { ObsidianBackupManager.resetAllToDefaults() },
                modifier = Modifier.fillMaxWidth()
            )

            ObsidianPillChip(
                label = "Restore Phone Defaults",
                selected = false,
                onClick = {
                    runCatching {
                        context.startActivity(Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
