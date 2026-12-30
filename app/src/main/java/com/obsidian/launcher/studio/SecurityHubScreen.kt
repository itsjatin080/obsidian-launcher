package com.obsidian.launcher.studio

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.ContentPasteOff
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.obsidian.launcher.services.PrivacySettingsRepository
import com.obsidian.launcher.LauncherLockActivity
import com.obsidian.launcher.ui.components.ObsidianScreenScaffold
import com.obsidian.launcher.ui.components.ObsidianSwitch
import com.obsidian.launcher.ui.components.SettingsGroupCard
import com.obsidian.launcher.ui.components.SettingsHairlineDivider
import com.obsidian.launcher.ui.components.SettingsNavRow
import com.obsidian.launcher.ui.components.SettingsSectionHeader

@Composable
fun SecurityHubScreen(
    onOpenNotifications: () -> Unit,
    onOpenSystemDiag: () -> Unit,
    onOpenPrivateVault: (() -> Unit)? = null,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val privacy by PrivacySettingsRepository.state.collectAsState()

    BackHandler(onBack = onBack)

    ObsidianScreenScaffold(
        title = "Security",
        onBack = onBack,
        onClose = onBack
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF050505))
                .verticalScroll(rememberScrollState())
                .padding(bottom = 28.dp)
        ) {
            SettingsSectionHeader("Lock & Access")
            SettingsGroupCard {
                SettingsNavRow(
                    icon = Icons.Rounded.Lock,
                    title = "App Lock & PIN",
                    subtitle = "PIN and launcher lock",
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(context, LauncherLockActivity::class.java))
                        }
                    }
                )
                SettingsHairlineDivider()
                SettingsNavRow(
                    icon = Icons.Rounded.Face,
                    title = "Owner Face Lock",
                    subtitle = "Coming soon — ML Kit anti-peek active",
                    onClick = {
                        android.widget.Toast.makeText(
                            context,
                            "Owner Face Lock is coming soon",
                            android.widget.Toast.LENGTH_SHORT
                        ).show()
                    }
                )
            }

            SettingsSectionHeader("Privacy & Vault")
            SettingsGroupCard {
                SettingsNavRow(
                    icon = Icons.Rounded.NotificationsActive,
                    title = "Encrypted Vault",
                    subtitle = "Zero-knowledge .obsvault",
                    onClick = { onOpenPrivateVault?.invoke() ?: onOpenNotifications() }
                )
                SettingsHairlineDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentPasteOff,
                            contentDescription = null,
                            tint = Color(0xFFF5F5F7)
                        )
                        Column {
                            Text(
                                text = "Clipboard Guard",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFFF5F5F7)
                            )
                            Text(
                                text = "Auto-clear copied text",
                                fontSize = 12.sp,
                                color = Color(0xFF8E8E93)
                            )
                        }
                    }
                    ObsidianSwitch(
                        checked = privacy.clipboardAutoClear,
                        onCheckedChange = { PrivacySettingsRepository.setClipboardAutoClear(it) }
                    )
                }
                SettingsHairlineDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VisibilityOff,
                            contentDescription = null,
                            tint = Color(0xFFF5F5F7)
                        )
                        Column {
                            Text(
                                text = "Stealth Anti-Peek",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFFF5F5F7)
                            )
                            Text(
                                text = "Dim and mask previews",
                                fontSize = 12.sp,
                                color = Color(0xFF8E8E93)
                            )
                        }
                    }
                    ObsidianSwitch(
                        checked = privacy.notificationMasking,
                        onCheckedChange = { PrivacySettingsRepository.setNotificationMasking(it) }
                    )
                }
            }

            SettingsSectionHeader("Data")
            SettingsGroupCard {
                SettingsNavRow(
                    icon = Icons.Rounded.Backup,
                    title = "Backup & Reset",
                    subtitle = "Local exports and wipe",
                    onClick = onOpenSystemDiag
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
