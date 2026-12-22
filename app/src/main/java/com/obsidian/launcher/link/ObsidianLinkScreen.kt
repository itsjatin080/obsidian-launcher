package com.obsidian.launcher.link

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.pm.PackageManager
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.obsidian.launcher.ui.components.SmokedGlassSurface
import com.obsidian.launcher.ui.theme.ObsidianColors

@Composable
fun ObsidianLinkScreen(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val linkManager = remember { ObsidianLinkManager(context) }
    val myId by ObsidianLinkStore.myId.collectAsState()
    val contacts by ObsidianLinkStore.contacts.collectAsState()
    val callState by linkManager.callState.collectAsState()
    val activePeer by linkManager.activePeerId.collectAsState()
    val isMuted by linkManager.isMuted.collectAsState()
    val isSpeaker by linkManager.isSpeaker.collectAsState()

    var newPeerId by remember { mutableStateOf("") }
    var newNickname by remember { mutableStateOf("") }
    var pendingCall by remember { mutableStateOf<Pair<String, Boolean>?>(null) }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        if (results.values.all { it }) {
            pendingCall?.let { (id, vid) -> linkManager.startCall(id, vid) }
        }
        pendingCall = null
    }

    DisposableEffect(Unit) {
        onDispose { linkManager.release() }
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
            Column {
                Text("Obsidian Link", color = ObsidianColors.LuminousWhite, fontSize = 22.sp, fontWeight = FontWeight.Light)
                Text(
                    "Relay: Ephemeral Only • Server Storage: 0 Bytes • Trackers: 0",
                    color = ObsidianColors.HairlineSilver,
                    fontSize = 10.sp
                )
            }
            IconButton(onClick = onDismiss) {
                Icon(Icons.Rounded.Close, contentDescription = "Close", tint = ObsidianColors.HairlineSilver)
            }
        }

        // My Obsidian ID Card
        SmokedGlassSurface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("YOUR OBSIDIAN ID", color = ObsidianColors.HairlineSilver, fontSize = 10.sp, letterSpacing = 1.2.sp)
                    Text(
                        text = myId,
                        color = ObsidianColors.LuminousWhite,
                        fontSize = 16.sp,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                }
                Row {
                    IconButton(onClick = {
                        context.getSystemService(ClipboardManager::class.java)
                            ?.setPrimaryClip(ClipData.newPlainText("ObsidianID", myId))
                    }) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy ID", tint = ObsidianColors.LuminousWhite, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { ObsidianLinkStore.regenerateId() }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Regenerate", tint = ObsidianColors.HairlineSilver, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        if (callState != CallState.IDLE) {
            SmokedGlassSurface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp)) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(activePeer ?: "", color = ObsidianColors.LuminousWhite, fontSize = 18.sp)
                    Text(callState.name, color = ObsidianColors.HairlineSilver, fontSize = 12.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                        IconButton(onClick = { linkManager.toggleMute() }) {
                            Icon(Icons.Rounded.MicOff, contentDescription = "Mute", tint = if (isMuted) ObsidianColors.LuminousWhite else ObsidianColors.HairlineSilver)
                        }
                        IconButton(onClick = { linkManager.toggleSpeaker() }) {
                            Icon(Icons.Rounded.VolumeUp, contentDescription = "Speaker", tint = if (isSpeaker) ObsidianColors.LuminousWhite else ObsidianColors.HairlineSilver)
                        }
                        IconButton(onClick = { linkManager.endCall() }) {
                            Icon(Icons.Rounded.CallEnd, contentDescription = "End Call", tint = ObsidianColors.LuminousWhite)
                        }
                    }
                }
            }
        }

        // Add Friend Row
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SmokedGlassSurface(modifier = Modifier.weight(1f).height(42.dp), shape = CircleShape) {
                Box(modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp), contentAlignment = Alignment.CenterStart) {
                    if (newPeerId.isEmpty()) Text("OBS-XXXX-XX", color = ObsidianColors.HairlineSilver, fontSize = 12.sp)
                    BasicTextField(
                        value = newPeerId,
                        onValueChange = { newPeerId = it },
                        singleLine = true,
                        textStyle = TextStyle(color = ObsidianColors.LuminousWhite, fontSize = 13.sp),
                        cursorBrush = SolidColor(ObsidianColors.LuminousWhite),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            SmokedGlassSurface(modifier = Modifier.weight(0.8f).height(42.dp), shape = CircleShape) {
                Box(modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp), contentAlignment = Alignment.CenterStart) {
                    if (newNickname.isEmpty()) Text("Nickname", color = ObsidianColors.HairlineSilver, fontSize = 12.sp)
                    BasicTextField(
                        value = newNickname,
                        onValueChange = { newNickname = it },
                        singleLine = true,
                        textStyle = TextStyle(color = ObsidianColors.LuminousWhite, fontSize = 13.sp),
                        cursorBrush = SolidColor(ObsidianColors.LuminousWhite),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            SmokedGlassSurface(
                modifier = Modifier.height(42.dp),
                shape = CircleShape,
                onClick = {
                    ObsidianLinkStore.addContact(newPeerId, newNickname)
                    newPeerId = ""
                    newNickname = ""
                }
            ) {
                Box(modifier = Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                    Text("Add", color = ObsidianColors.LuminousWhite, fontSize = 12.sp)
                }
            }
        }

        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(contacts, key = { it.obsidianId }) { contact ->
                SmokedGlassSurface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(contact.nickname, color = ObsidianColors.LuminousWhite, fontSize = 14.sp)
                            Text(contact.obsidianId, color = ObsidianColors.HairlineSilver, fontSize = 11.sp)
                        }
                        IconButton(onClick = {
                            val hasMic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                            if (hasMic) linkManager.startCall(contact.obsidianId, false)
                            else {
                                pendingCall = contact.obsidianId to false
                                permLauncher.launch(arrayOf(Manifest.permission.RECORD_AUDIO))
                            }
                        }) {
                            Icon(Icons.Rounded.Call, contentDescription = "Voice Call", tint = ObsidianColors.LuminousWhite, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = {
                            val hasCam = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                            val hasMic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                            if (hasCam && hasMic) linkManager.startCall(contact.obsidianId, true)
                            else {
                                pendingCall = contact.obsidianId to true
                                permLauncher.launch(arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO))
                            }
                        }) {
                            Icon(Icons.Rounded.Videocam, contentDescription = "Video Call", tint = ObsidianColors.LuminousWhite, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}
