package com.obsidian.launcher

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.obsidian.launcher.services.LauncherLockStore
import com.obsidian.launcher.ui.components.SmokedGlassSurface
import com.obsidian.launcher.ui.theme.ObsidianColors
import com.obsidian.launcher.ui.theme.ObsidianTheme
import kotlinx.coroutines.delay

private enum class LockMode {
    VERIFY_PIN,
    SET_NEW_PIN,
    RECOVERY_CODE
}

class LauncherLockActivity : FragmentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        super.onCreate(savedInstanceState)

        val pinLen = LauncherLockStore.getPinLength(this)
        val bioEnabled = LauncherLockStore.isBiometricEnabled(this)

        setContent {
            var mode by remember { mutableStateOf(LockMode.VERIFY_PIN) }
            var pinInput by remember { mutableStateOf("") }
            var firstNewPin by remember { mutableStateOf("") }
            var recoveryInput by remember { mutableStateOf("") }
            var errorMsg by remember { mutableStateOf("") }
            var wrongAttempts by remember { mutableIntStateOf(0) }
            var cooldownSec by remember { mutableIntStateOf(0) }

            val haptics = LocalHapticFeedback.current

            LaunchedEffect(cooldownSec) {
                if (cooldownSec > 0) {
                    delay(1000L)
                    cooldownSec--
                }
            }

            LaunchedEffect(Unit) {
                if (bioEnabled) {
                    promptBiometric(
                        title = "Unlock Obsidian",
                        subtitle = "Use Face or Fingerprint"
                    ) {
                        LauncherLockStore.isSessionUnlocked = true
                        finish()
                    }
                }
            }

            ObsidianTheme {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ObsidianColors.PitchBlack)
                        .padding(horizontal = 28.dp, vertical = 48.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = when (mode) {
                                LockMode.VERIFY_PIN -> "OBSIDIAN LOCKED"
                                LockMode.SET_NEW_PIN -> if (firstNewPin.isEmpty()) "SET NEW PIN" else "CONFIRM NEW PIN"
                                LockMode.RECOVERY_CODE -> "RECOVERY CODE"
                            },
                            color = ObsidianColors.HairlineSilver,
                            fontSize = 12.sp,
                            letterSpacing = 3.sp
                        )
                        Spacer(modifier = Modifier.height(24.dp))

                        if (mode == LockMode.RECOVERY_CODE) {
                            SmokedGlassSurface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                shape = CircleShape
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 16.dp),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    BasicTextField(
                                        value = recoveryInput,
                                        onValueChange = { recoveryInput = it },
                                        singleLine = true,
                                        textStyle = TextStyle(
                                            color = ObsidianColors.LuminousWhite,
                                            fontSize = 16.sp,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        cursorBrush = SolidColor(ObsidianColors.LuminousWhite),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            SmokedGlassSurface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(46.dp),
                                shape = CircleShape,
                                onClick = {
                                    if (LauncherLockStore.verifyRecoveryCode(this@LauncherLockActivity, recoveryInput)) {
                                        mode = LockMode.SET_NEW_PIN
                                        pinInput = ""
                                        firstNewPin = ""
                                        errorMsg = ""
                                    } else {
                                        errorMsg = "Invalid recovery code"
                                    }
                                }
                            ) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Text("Verify Code", color = ObsidianColors.LuminousWhite, fontSize = 14.sp)
                                }
                            }
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                repeat(pinLen) { idx ->
                                    val filled = idx < pinInput.length
                                    Box(
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clip(CircleShape)
                                            .background(if (filled) ObsidianColors.LuminousWhite else ObsidianColors.SmokedGlass)
                                            .border(0.8.dp, ObsidianColors.HairlineSilver.copy(alpha = 0.5f), CircleShape)
                                    )
                                }
                            }
                        }

                        if (errorMsg.isNotEmpty() || cooldownSec > 0) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = if (cooldownSec > 0) "Wait ${cooldownSec}s" else errorMsg,
                                color = ObsidianColors.HairlineSilver,
                                fontSize = 12.sp,
                                style = TextStyle(fontFeatureSettings = "tnum")
                            )
                        }
                    }

                    if (mode != LockMode.RECOVERY_CODE) {
                        NumericKeypad(
                            onDigit = { digit ->
                                if (cooldownSec > 0 || pinInput.length >= pinLen) return@NumericKeypad
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                val next = pinInput + digit
                                pinInput = next
                                if (next.length == pinLen) {
                                    if (mode == LockMode.VERIFY_PIN) {
                                        if (LauncherLockStore.verifyPin(this@LauncherLockActivity, next)) {
                                            LauncherLockStore.isSessionUnlocked = true
                                            finish()
                                        } else {
                                            wrongAttempts++
                                            pinInput = ""
                                            errorMsg = "Wrong PIN"
                                            if (wrongAttempts >= 5) {
                                                cooldownSec = 30
                                                wrongAttempts = 0
                                            }
                                        }
                                    } else {
                                        if (firstNewPin.isEmpty()) {
                                            firstNewPin = next
                                            pinInput = ""
                                            errorMsg = ""
                                        } else if (firstNewPin == next) {
                                            LauncherLockStore.setPin(this@LauncherLockActivity, next, bioEnabled)
                                            LauncherLockStore.isSessionUnlocked = true
                                            finish()
                                        } else {
                                            firstNewPin = ""
                                            pinInput = ""
                                            errorMsg = "PINs did not match"
                                        }
                                    }
                                }
                            },
                            onBackspace = {
                                if (pinInput.isNotEmpty()) pinInput = pinInput.dropLast(1)
                            }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        if (mode == LockMode.VERIFY_PIN) {
                            SmokedGlassSurface(
                                shape = CircleShape,
                                onClick = {
                                    promptBiometric(
                                        title = "Reset Obsidian PIN",
                                        subtitle = "Verify Face or Fingerprint to set a new PIN"
                                    ) {
                                        mode = LockMode.SET_NEW_PIN
                                        pinInput = ""
                                        firstNewPin = ""
                                        errorMsg = ""
                                    }
                                }
                            ) {
                                Text(
                                    text = "Forgot PIN?",
                                    color = ObsidianColors.HairlineSilver,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                            SmokedGlassSurface(
                                shape = CircleShape,
                                onClick = {
                                    mode = LockMode.RECOVERY_CODE
                                    errorMsg = ""
                                }
                            ) {
                                Text(
                                    text = "Use Recovery Code",
                                    color = ObsidianColors.HairlineSilver,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    private fun promptBiometric(title: String, subtitle: String, onSuccess: () -> Unit) {
        val executor = ContextCompat.getMainExecutor(this)
        val prompt = BiometricPrompt(
            this,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    onSuccess()
                }
            }
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_STRONG or
                    BiometricManager.Authenticators.BIOMETRIC_WEAK
            )
            .setNegativeButtonText("Use PIN")
            .build()
        prompt.authenticate(info)
    }
}

@Composable
private fun NumericKeypad(
    onDigit: (String) -> Unit,
    onBackspace: () -> Unit
) {
    val rows = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9"),
        listOf("", "0", "⌫")
    )
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                row.forEach { key ->
                    if (key.isEmpty()) {
                        Spacer(modifier = Modifier.size(68.dp))
                    } else {
                        SmokedGlassSurface(
                            modifier = Modifier.size(68.dp),
                            shape = CircleShape,
                            onClick = {
                                if (key == "⌫") onBackspace() else onDigit(key)
                            }
                        ) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text(
                                    text = key,
                                    color = ObsidianColors.LuminousWhite,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Light,
                                    style = TextStyle(fontFeatureSettings = "tnum")
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
