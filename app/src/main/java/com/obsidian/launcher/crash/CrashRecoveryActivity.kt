package com.obsidian.launcher.crash

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.obsidian.launcher.MainActivity
import com.obsidian.launcher.ui.components.SmokedGlassSurface
import com.obsidian.launcher.ui.theme.ObsidianColors
import com.obsidian.launcher.ui.theme.ObsidianTheme

class CrashRecoveryActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val errorSummary = intent.getStringExtra(EXTRA_ERROR) ?: "Unexpected launcher error."

        setContent {
            ObsidianTheme {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ObsidianColors.PitchBlack)
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Obsidian Safe Recovery",
                            color = ObsidianColors.LuminousWhite,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Light
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = errorSummary,
                            color = ObsidianColors.HairlineSilver,
                            fontSize = 12.sp
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SmokedGlassSurface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            shape = CircleShape,
                            onClick = {
                                getSharedPreferences("obsidian_crash", MODE_PRIVATE)
                                    .edit()
                                    .putBoolean("safe_mode", true)
                                    .apply()
                                startActivity(
                                    Intent(this@CrashRecoveryActivity, MainActivity::class.java).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                                    }
                                )
                                finish()
                            }
                        ) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text("Restart in Safe Mode", color = ObsidianColors.LuminousWhite)
                            }
                        }

                        SmokedGlassSurface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            shape = CircleShape,
                            onClick = {
                                val cm = getSystemService(ClipboardManager::class.java)
                                cm?.setPrimaryClip(ClipData.newPlainText("ObsidianCrash", errorSummary))
                            }
                        ) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text("Copy Crash Log", color = ObsidianColors.LuminousWhite)
                            }
                        }

                        SmokedGlassSurface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            shape = CircleShape,
                            onClick = {
                                runCatching { startActivity(Intent(Settings.ACTION_HOME_SETTINGS)) }
                        .onFailure { runCatching { startActivity(Intent(Settings.ACTION_SETTINGS)) } }
                            }
                        ) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text("Open Stock Home Settings", color = ObsidianColors.HairlineSilver)
                            }
                        }
                    }
                }
            }
        }
    }

    companion object {
        const val EXTRA_ERROR = "extra_error"
    }
}
