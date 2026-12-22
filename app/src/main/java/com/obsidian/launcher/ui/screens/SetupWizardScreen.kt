package com.obsidian.launcher.ui.screens

import android.Manifest
import android.app.WallpaperManager
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.obsidian.launcher.services.ObsidianVolumeAccessibilityService
import com.obsidian.launcher.services.ScreenTimeRepository
import com.obsidian.launcher.ui.components.SmokedGlassSurface
import com.obsidian.launcher.ui.theme.ObsidianColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun SetupWizardScreen(
    onEnterObsidian: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    var isDefaultHome by remember { mutableStateOf(checkDefaultHome(context)) }
    var isWallpaperApplied by remember { mutableStateOf(false) }
    var isNotificationAccess by remember { mutableStateOf(checkNotificationAccess(context)) }
    var isBatteryUnrestricted by remember { mutableStateOf(checkBatteryUnrestricted(context)) }
    var isAccessibilityEnabled by remember { mutableStateOf(ObsidianVolumeAccessibilityService.isEnabled()) }
    var isHeadsUpSilenced by remember { mutableStateOf(checkHeadsUpSilenced(context)) }
    var isUsageAccess by remember { mutableStateOf(ScreenTimeRepository.hasUsageAccess(context)) }
    var runtimeGrantedCount by remember { mutableStateOf(countGrantedRuntime(context)) }

    val runtimePerms = remember {
        buildList {
            add(Manifest.permission.CAMERA)
            add(Manifest.permission.RECORD_AUDIO)
            add(Manifest.permission.ACCESS_COARSE_LOCATION)
            add(Manifest.permission.CALL_PHONE)
            add(Manifest.permission.READ_CONTACTS)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }.toTypedArray()
    }

    val runtimeLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        runtimeGrantedCount = countGrantedRuntime(context)
    }

    val roleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        isDefaultHome = checkDefaultHome(context)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isDefaultHome = checkDefaultHome(context)
                isNotificationAccess = checkNotificationAccess(context)
                isBatteryUnrestricted = checkBatteryUnrestricted(context)
                isAccessibilityEnabled = ObsidianVolumeAccessibilityService.isEnabled()
                isHeadsUpSilenced = checkHeadsUpSilenced(context)
                isUsageAccess = ScreenTimeRepository.hasUsageAccess(context)
                runtimeGrantedCount = countGrantedRuntime(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianColors.PitchBlack)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            val readyCount = listOf(
                isDefaultHome,
                isWallpaperApplied,
                isNotificationAccess,
                isBatteryUnrestricted,
                isAccessibilityEnabled
            ).count { it }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Setup Obsidian",
                    color = ObsidianColors.LuminousWhite,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Light,
                    letterSpacing = 0.5.sp
                )
                SmokedGlassSurface(shape = CircleShape) {
                    Text(
                        text = "$readyCount / 5 Ready",
                        color = ObsidianColors.LuminousWhite,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Grant essential permissions for a seamless home experience.",
                color = ObsidianColors.HairlineSilver,
                fontSize = 14.sp
            )

            Spacer(modifier = Modifier.height(14.dp))

            SetupRow(
                title = "Grant Runtime Permissions",
                subtitle = "$runtimeGrantedCount / ${runtimePerms.size} granted (Camera, Mic, Contacts, Call, Location)",
                isDone = runtimeGrantedCount == runtimePerms.size,
                onClick = { runtimeLauncher.launch(runtimePerms) }
            )

            Spacer(modifier = Modifier.height(14.dp))

            SetupRow(
                title = "Default Home App",
                subtitle = "Set Obsidian as your system launcher",
                isDone = isDefaultHome,
                onClick = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        val roleManager = context.getSystemService(RoleManager::class.java)
                        if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME)) {
                            roleLauncher.launch(roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME))
                            return@SetupRow
                        }
                    }
                    context.startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
                }
            )

            Spacer(modifier = Modifier.height(14.dp))

            SetupRow(
                title = "Home & Lock Wallpaper",
                subtitle = "Apply #050505 OLED mountain silhouette",
                isDone = isWallpaperApplied,
                onClick = {
                    scope.launch {
                        val ok = applyOledMountainWallpaper(context)
                        if (ok) isWallpaperApplied = true
                    }
                }
            )

            Spacer(modifier = Modifier.height(14.dp))

            SetupRow(
                title = "Notification Access",
                subtitle = "Enable media & notification awareness",
                isDone = isNotificationAccess,
                onClick = {
                    context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                }
            )

            Spacer(modifier = Modifier.height(14.dp))

            SetupRow(
                title = "Battery Unrestricted",
                subtitle = "Prevent background throttling",
                isDone = isBatteryUnrestricted,
                onClick = {
                    val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                        data = Uri.parse("package:${context.packageName}")
                    }
                    context.startActivity(intent)
                }
            )

            Spacer(modifier = Modifier.height(14.dp))

            SetupRow(
                title = "Global Volume Dial (All Apps)",
                subtitle = "Show Obsidian dial over all apps + Anti-Peek lock",
                isDone = isAccessibilityEnabled,
                onClick = {
                    context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                }
            )

            Spacer(modifier = Modifier.height(14.dp))

            SetupRow(
                title = "Silence Duplicate Popups",
                subtitle = if (isHeadsUpSilenced) "System heads-up banners disabled" else "Disable system banners in Settings to avoid duplicates",
                isDone = isHeadsUpSilenced,
                onClick = {
                    context.startActivity(Intent(Settings.ACTION_SETTINGS))
                }
            )
        }

        SmokedGlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = CircleShape,
            alpha = 0.9f,
            onClick = onEnterObsidian
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Enter Obsidian",
                    color = ObsidianColors.LuminousWhite,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Normal,
                    letterSpacing = 0.5.sp
                )
            }
        }
    }
}

@Composable
private fun SetupRow(
    title: String,
    subtitle: String,
    isDone: Boolean,
    onClick: () -> Unit
) {
    SmokedGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = ObsidianColors.LuminousWhite,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Normal
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = ObsidianColors.HairlineSilver,
                    fontSize = 12.sp
                )
            }

            Icon(
                imageVector = if (isDone) Icons.Rounded.Check else Icons.Rounded.ChevronRight,
                contentDescription = if (isDone) "Completed" else "Configure",
                tint = if (isDone) ObsidianColors.LuminousWhite else ObsidianColors.HairlineSilver,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

private fun checkDefaultHome(context: Context): Boolean {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val roleManager = context.getSystemService(RoleManager::class.java)
        if (roleManager != null) {
            return roleManager.isRoleHeld(RoleManager.ROLE_HOME)
        }
    }
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
    val resolveInfo = context.packageManager.resolveActivity(intent, 0)
    return resolveInfo?.activityInfo?.packageName == context.packageName
}

private fun checkNotificationAccess(context: Context): Boolean {
    val enabled = Settings.Secure.getString(
        context.contentResolver,
        "enabled_notification_listeners"
    ) ?: return false
    return enabled.contains(context.packageName)
}

private fun checkBatteryUnrestricted(context: Context): Boolean {
    val pm = context.getSystemService(PowerManager::class.java) ?: return false
    return pm.isIgnoringBatteryOptimizations(context.packageName)
}

private fun checkHeadsUpSilenced(context: Context): Boolean {
    return runCatching {
        Settings.Global.getInt(context.contentResolver, "heads_up_notifications_enabled", 1) == 0
    }.getOrDefault(false)
}

private fun countGrantedRuntime(context: Context): Int {
    val list = mutableListOf(
        Manifest.permission.CAMERA,
        Manifest.permission.RECORD_AUDIO,
        Manifest.permission.ACCESS_COARSE_LOCATION,
        Manifest.permission.CALL_PHONE,
        Manifest.permission.READ_CONTACTS
    )
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        list.add(Manifest.permission.POST_NOTIFICATIONS)
    }
    return list.count {
        ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
    }
}

private suspend fun applyOledMountainWallpaper(context: Context): Boolean =
    withContext(Dispatchers.IO) {
        runCatching {
            val metrics = context.resources.displayMetrics
            val w = metrics.widthPixels.coerceAtLeast(1080)
            val h = metrics.heightPixels.coerceAtLeast(2400)

            val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)

            // OLED pitch black sky
            canvas.drawColor(0xFF050505.toInt())

            val backRidgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFF0E0E10.toInt()
                style = Paint.Style.FILL
            }
            val frontRidgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFF161619.toInt()
                style = Paint.Style.FILL
            }

            val backPath = Path().apply {
                moveTo(0f, h * 0.72f)
                lineTo(w * 0.25f, h * 0.61f)
                lineTo(w * 0.48f, h * 0.68f)
                lineTo(w * 0.76f, h * 0.56f)
                lineTo(w.toFloat(), h * 0.65f)
                lineTo(w.toFloat(), h.toFloat())
                lineTo(0f, h.toFloat())
                close()
            }
            canvas.drawPath(backPath, backRidgePaint)

            val frontPath = Path().apply {
                moveTo(0f, h * 0.80f)
                lineTo(w * 0.32f, h * 0.70f)
                lineTo(w * 0.60f, h * 0.77f)
                lineTo(w * 0.86f, h * 0.67f)
                lineTo(w.toFloat(), h * 0.74f)
                lineTo(w.toFloat(), h.toFloat())
                lineTo(0f, h.toFloat())
                close()
            }
            canvas.drawPath(frontPath, frontRidgePaint)

            val wm = WallpaperManager.getInstance(context)
            wm.setBitmap(
                bitmap,
                null,
                true,
                WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK
            )
            bitmap.recycle()
            true
        }.getOrDefault(false)
    }
