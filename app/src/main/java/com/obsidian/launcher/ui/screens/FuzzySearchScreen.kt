package com.obsidian.launcher.ui.screens

import android.app.SearchManager
import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.obsidian.launcher.services.AiAgentRepository
import com.obsidian.launcher.services.AppEntry
import com.obsidian.launcher.services.AppRepository
import com.obsidian.launcher.ui.components.SmokedGlassSurface
import com.obsidian.launcher.ui.theme.ObsidianColors
import kotlinx.coroutines.launch

@Composable
fun FuzzySearchScreen(
    apps: List<AppEntry>,
    onOpenVault: () -> Unit = {},
    onOpenStandby: () -> Unit = {},
    onOpenNotes: () -> Unit = {},
    onOpenCalculator: () -> Unit = {},
    onOpenScreenTime: () -> Unit = {},
    onOpenTimers: () -> Unit = {},
    onOpenMemos: () -> Unit = {},
    onOpenLight: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val aiState by AiAgentRepository.state.collectAsState()
    var query by remember { mutableStateOf("") }

    val mathResult = remember(query) { evaluateMathExpression(query) }
    val matchedApps = remember(apps, query) {
        if (query.isBlank()) emptyList()
        else apps.filter { fuzzyMatch(it.label, query) }.take(8)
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
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SmokedGlassSurface(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                shape = CircleShape
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Search",
                        tint = ObsidianColors.HairlineSilver,
                        modifier = Modifier.size(18.dp)
                    )
                    Box(modifier = Modifier.weight(1f)) {
                        if (query.isEmpty()) {
                            Text(
                                text = "Apps, math (240*12), or web...",
                                color = ObsidianColors.HairlineSilver,
                                fontSize = 14.sp
                            )
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = { query = it },
                            singleLine = true,
                            textStyle = TextStyle(
                                color = ObsidianColors.LuminousWhite,
                                fontSize = 15.sp
                            ),
                            cursorBrush = SolidColor(ObsidianColors.LuminousWhite),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close Search",
                    tint = ObsidianColors.HairlineSilver
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (mathResult != null) {
            SmokedGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Calculate,
                        contentDescription = "Math Result",
                        tint = ObsidianColors.LuminousWhite,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "= $mathResult",
                        color = ObsidianColors.LuminousWhite,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (query.isBlank()) {
                item {
                    SmokedGlassSurface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        onClick = onOpenVault
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Notification Vault & OTPs",
                                color = ObsidianColors.LuminousWhite,
                                fontSize = 14.sp
                            )
                            Text(
                                text = "Open",
                                color = ObsidianColors.HairlineSilver,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "Standby" to onOpenStandby,
                            "Notes" to onOpenNotes,
                            "Calc" to onOpenCalculator,
                            "Usage" to onOpenScreenTime
                        ).forEach { (label, action) ->
                            SmokedGlassSurface(
                                modifier = Modifier.weight(1f),
                                shape = CircleShape,
                                onClick = action
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        color = ObsidianColors.LuminousWhite,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "Timers" to onOpenTimers,
                            "Memos" to onOpenMemos,
                            "Fill Light" to onOpenLight
                        ).forEach { (label, action) ->
                            SmokedGlassSurface(
                                modifier = Modifier.weight(1f),
                                shape = CircleShape,
                                onClick = action
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        color = ObsidianColors.LuminousWhite,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
            }

            items(matchedApps, key = { it.packageName }) { app ->
                SmokedGlassSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    onClick = {
                        AppRepository.launchApp(context, app.packageName)
                        onDismiss()
                    }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (app.icon != null) {
                            Image(
                                bitmap = app.icon.asImageBitmap(),
                                contentDescription = app.label,
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                            )
                        }
                        Text(
                            text = app.label,
                            color = ObsidianColors.LuminousWhite,
                            fontSize = 15.sp
                        )
                    }
                }
            }

            if (query.isNotBlank()) {
                if (aiState.enabled) {
                    item {
                        SmokedGlassSurface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            alpha = 0.9f,
                            onClick = {
                                val goal = query
                                onDismiss()
                                scope.launch { AiAgentRepository.runTask(context, goal) }
                            }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Ask AI Agent: \"$query\"",
                                    color = ObsidianColors.LuminousWhite,
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = "Run",
                                    color = ObsidianColors.HairlineSilver,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
                item {
                    SmokedGlassSurface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val intent = Intent(Intent.ACTION_WEB_SEARCH).apply {
                                    putExtra(SearchManager.QUERY, query)
                                }
                                runCatching { context.startActivity(intent) }
                            },
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Public,
                                contentDescription = "Web Search",
                                tint = ObsidianColors.HairlineSilver,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Search web for \"$query\"",
                                color = ObsidianColors.HairlineSilver,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun fuzzyMatch(text: String, query: String): Boolean {
    if (text.contains(query, ignoreCase = true)) return true
    var qi = 0
    val q = query.lowercase()
    for (ch in text.lowercase()) {
        if (qi < q.length && ch == q[qi]) qi++
    }
    return qi == q.length
}

private fun evaluateMathExpression(raw: String): String? {
    val expr = raw.replace(" ", "")
    if (expr.length < 3 || !expr.any { it in "+-*/" }) return null
    if (!expr.all { it.isDigit() || it in "+-*/." }) return null

    return runCatching {
        val result = SimpleMathParser(expr).parseExpression()
        if (result.isNaN() || result.isInfinite()) return null
        if (result % 1.0 == 0.0) result.toLong().toString() else "%.4f".format(result).trimEnd('0').trimEnd('.')
    }.getOrNull()
}

private class SimpleMathParser(private val s: String) {
    private var pos = 0

    fun parseExpression(): Double {
        var x = parseTerm()
        while (pos < s.length) {
            when (s[pos]) {
                '+' -> { pos++; x += parseTerm() }
                '-' -> { pos++; x -= parseTerm() }
                else -> break
            }
        }
        return x
    }

    private fun parseTerm(): Double {
        var x = parseFactor()
        while (pos < s.length) {
            when (s[pos]) {
                '*' -> { pos++; x *= parseFactor() }
                '/' -> { pos++; x /= parseFactor() }
                else -> break
            }
        }
        return x
    }

    private fun parseFactor(): Double {
        val start = pos
        while (pos < s.length && (s[pos].isDigit() || s[pos] == '.')) pos++
        return s.substring(start, pos).toDouble()
    }
}
