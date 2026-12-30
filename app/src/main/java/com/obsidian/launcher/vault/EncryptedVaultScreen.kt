package com.obsidian.launcher.vault

import android.app.Activity
import android.net.Uri
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.obsidian.launcher.ui.components.ObsidianPillChip
import com.obsidian.launcher.ui.components.ObsidianScreenScaffold
import com.obsidian.launcher.ui.components.SettingsGroupCard
import com.obsidian.launcher.ui.components.SettingsHairlineDivider
import com.obsidian.launcher.ui.components.SettingsNavRow
import com.obsidian.launcher.ui.components.SettingsSectionHeader
import com.obsidian.launcher.ui.theme.ObsidianColors

@Composable
fun EncryptedVaultScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val isUnlocked by ZeroKnowledgeVaultManager.isUnlocked.collectAsState()
    val vaultId by ZeroKnowledgeVaultManager.vaultId.collectAsState()
    val items by ZeroKnowledgeVaultManager.items.collectAsState()
    var hasLocal by remember { mutableStateOf(ZeroKnowledgeVaultManager.hasLocalVault(context)) }

    var createId by remember { mutableStateOf("") }
    var createPass by remember { mutableStateOf("") }
    var createConfirm by remember { mutableStateOf("") }
    var unlockPass by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    var pendingRestoreUri by remember { mutableStateOf<Uri?>(null) }
    var restorePass by remember { mutableStateOf("") }
    var pendingExportItem by remember { mutableStateOf<VaultFileItem?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val window = (context as? Activity)?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    BackHandler(onBack = onBack)

    val addFileLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            ZeroKnowledgeVaultManager.addFileFromUri(context, uri)
                .onSuccess { Toast.makeText(context, "Encrypted & added", Toast.LENGTH_SHORT).show() }
                .onFailure { Toast.makeText(context, it.message ?: "Failed to add file", Toast.LENGTH_SHORT).show() }
        }
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        if (uri != null) {
            val ok = ZeroKnowledgeVaultManager.exportEncryptedBackup(context, uri)
            Toast.makeText(context, if (ok) "Backup exported" else "Export failed", Toast.LENGTH_SHORT).show()
        }
    }

    val restoreBackupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            pendingRestoreUri = uri
            restorePass = ""
        }
    }

    val exportItemLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        val item = pendingExportItem
        pendingExportItem = null
        if (uri != null && item != null) {
            val ok = ZeroKnowledgeVaultManager.restoreItemToUri(context, item, uri)
            Toast.makeText(context, if (ok) "Restored ${item.name}" else "Restore failed", Toast.LENGTH_SHORT).show()
        }
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = ObsidianColors.LuminousWhite,
        unfocusedTextColor = ObsidianColors.LuminousWhite,
        focusedBorderColor = ObsidianColors.LuminousWhite,
        unfocusedBorderColor = Color(0xFF3A3A42),
        focusedLabelColor = ObsidianColors.HairlineSilver,
        unfocusedLabelColor = ObsidianColors.HairlineSilver
    )

    ObsidianScreenScaffold(
        title = "Private Vault",
        onBack = onBack,
        onClose = onBack
    ) {
        if (!isUnlocked && !hasLocal) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF050505))
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "Zero-knowledge: forgotten passwords cannot be recovered",
                    color = ObsidianColors.HairlineSilver,
                    fontSize = 12.sp
                )
                OutlinedTextField(
                    value = createId,
                    onValueChange = { createId = it; errorMsg = null },
                    label = { Text("Vault ID") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = createPass,
                    onValueChange = { createPass = it; errorMsg = null },
                    label = { Text("Master Password (min 6 chars)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = createConfirm,
                    onValueChange = { createConfirm = it; errorMsg = null },
                    label = { Text("Confirm Password") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorMsg != null) {
                    Text(errorMsg!!, color = Color(0xFFFF453A), fontSize = 12.sp)
                }
                ObsidianPillChip(
                    label = "Create Encrypted Vault",
                    selected = true,
                    onClick = {
                        when {
                            createId.isBlank() -> errorMsg = "Enter a Vault ID"
                            createPass.length < 6 -> errorMsg = "Password must be at least 6 characters"
                            createPass != createConfirm -> errorMsg = "Passwords do not match"
                            ZeroKnowledgeVaultManager.createVault(context, createId, createPass) -> {
                                hasLocal = true
                                createPass = ""
                                createConfirm = ""
                            }
                            else -> errorMsg = "Could not create vault"
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                ObsidianPillChip(
                    label = "Restore from .obsvault",
                    selected = false,
                    onClick = { restoreBackupLauncher.launch(arrayOf("*/*")) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        } else if (!isUnlocked) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF050505))
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "Vault is locked. Enter your Master Password to decrypt in memory.",
                    color = ObsidianColors.HairlineSilver,
                    fontSize = 12.sp
                )
                OutlinedTextField(
                    value = unlockPass,
                    onValueChange = { unlockPass = it; errorMsg = null },
                    label = { Text("Master Password") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorMsg != null) {
                    Text(errorMsg!!, color = Color(0xFFFF453A), fontSize = 12.sp)
                }
                ObsidianPillChip(
                    label = "Unlock",
                    selected = true,
                    onClick = {
                        if (ZeroKnowledgeVaultManager.unlockVault(context, unlockPass)) {
                            unlockPass = ""
                            errorMsg = null
                        } else {
                            errorMsg = "Wrong password or corrupted vault"
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                ObsidianPillChip(
                    label = "Restore from .obsvault",
                    selected = false,
                    onClick = { restoreBackupLauncher.launch(arrayOf("*/*")) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF050505))
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Vault: $vaultId", color = ObsidianColors.LuminousWhite, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            Text("${items.size} encrypted items", color = ObsidianColors.HairlineSilver, fontSize = 12.sp)
                        }
                        ObsidianPillChip(
                            label = "Lock",
                            selected = false,
                            onClick = { ZeroKnowledgeVaultManager.lockVault() }
                        )
                    }
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ObsidianPillChip(
                            label = "Add File / Photo",
                            selected = true,
                            onClick = { addFileLauncher.launch(arrayOf("*/*")) },
                            modifier = Modifier.weight(1f)
                        )
                        ObsidianPillChip(
                            label = "Export .obsvault",
                            selected = false,
                            onClick = { exportBackupLauncher.launch("obsidian-backup.obsvault") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                items(items, key = { it.id }) { item ->
                    val itemDissolve = com.obsidian.launcher.ui.components.rememberDissolveController()
                    com.obsidian.launcher.ui.components.ParticleDissolveBox(
                        dissolving = itemDissolve.isDissolving,
                        onFinished = { itemDissolve.complete() }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF121215))
                                .border(0.5.dp, Color(0xFF26262C), RoundedCornerShape(14.dp))
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.name, color = ObsidianColors.LuminousWhite, fontSize = 14.sp, maxLines = 1)
                                val kb = (item.sizeBytes / 1024).coerceAtLeast(1)
                                Text("${item.mimeType} • $kb KB", color = ObsidianColors.HairlineSilver, fontSize = 11.sp, maxLines = 1)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                ObsidianPillChip(
                                    label = "Export",
                                    selected = false,
                                    onClick = {
                                        pendingExportItem = item
                                        exportItemLauncher.launch(item.name)
                                    }
                                )
                                ObsidianPillChip(
                                    label = "Delete",
                                    selected = false,
                                    onClick = {
                                        itemDissolve.trigger {
                                            ZeroKnowledgeVaultManager.removeItem(context, item.id)
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                item {
                    SettingsSectionHeader("Danger Zone")
                    SettingsGroupCard {
                        SettingsNavRow(
                            icon = Icons.Rounded.Delete,
                            title = "Delete Local Vault",
                            subtitle = "Keep your .obsvault backup",
                            isDestructive = true,
                            onClick = { showDeleteConfirm = true }
                        )
                    }
                }
            }
        }
    }

    if (pendingRestoreUri != null) {
        AlertDialog(
            onDismissRequest = { pendingRestoreUri = null },
            title = { Text("Restore .obsvault") },
            text = {
                OutlinedTextField(
                    value = restorePass,
                    onValueChange = { restorePass = it },
                    label = { Text("Master Password") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val uri = pendingRestoreUri
                        pendingRestoreUri = null
                        if (uri != null) {
                            val ok = ZeroKnowledgeVaultManager.restoreFromUri(context, uri, restorePass)
                            if (ok) hasLocal = true
                            Toast.makeText(
                                context,
                                if (ok) "Vault restored & unlocked" else "Wrong password or invalid file",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                ) { Text("Restore") }
            },
            dismissButton = {
                TextButton(onClick = { pendingRestoreUri = null }) { Text("Cancel") }
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Local Vault?") },
            text = { Text("This removes the local encrypted vault. Make sure you keep your .obsvault backup.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        ZeroKnowledgeVaultManager.deleteLocalVault(context)
                        hasLocal = false
                    }
                ) { Text("Delete", color = Color(0xFFFF453A)) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }
}
