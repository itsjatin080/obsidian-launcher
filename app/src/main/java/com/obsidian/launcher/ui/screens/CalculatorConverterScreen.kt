package com.obsidian.launcher.ui.screens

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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.obsidian.launcher.ui.components.SmokedGlassSurface
import com.obsidian.launcher.ui.theme.ObsidianColors

private enum class UnitCategory(val label: String) {
    LENGTH("Length"),
    WEIGHT("Weight"),
    TEMP("Temp"),
    DATA("Data")
}

@Composable
fun CalculatorConverterScreen(
    onDismiss: () -> Unit
) {
    var expr by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(UnitCategory.LENGTH) }
    var unitInput by remember { mutableStateOf("1") }

    val calcResult = remember(expr) { evalCalc(expr) }
    val convertedText = remember(category, unitInput) { convertUnits(category, unitInput) }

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
                text = "Calculator & Units",
                color = ObsidianColors.LuminousWhite,
                fontSize = 22.sp,
                fontWeight = FontWeight.Light
            )
            IconButton(onClick = onDismiss) {
                Icon(Icons.Rounded.Close, contentDescription = "Close", tint = ObsidianColors.HairlineSilver)
            }
        }

        // Expression Calculator
        SmokedGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    if (expr.isEmpty()) {
                        Text("Enter expression (e.g. (240*12)/4)", color = ObsidianColors.HairlineSilver, fontSize = 14.sp)
                    }
                    BasicTextField(
                        value = expr,
                        onValueChange = { expr = it },
                        singleLine = true,
                        textStyle = TextStyle(color = ObsidianColors.LuminousWhite, fontSize = 18.sp),
                        cursorBrush = SolidColor(ObsidianColors.LuminousWhite),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (calcResult != null) "= $calcResult" else " ",
                    color = ObsidianColors.LuminousWhite,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Light
                )
            }
        }

        // Unit Converter Category Pills
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            UnitCategory.entries.forEach { cat ->
                SmokedGlassSurface(
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp),
                    shape = CircleShape,
                    alpha = if (category == cat) 0.95f else 0.65f,
                    onClick = { category = cat }
                ) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = cat.label,
                            color = if (category == cat) ObsidianColors.LuminousWhite else ObsidianColors.HairlineSilver,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }

        SmokedGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                BasicTextField(
                    value = unitInput,
                    onValueChange = { unitInput = it },
                    singleLine = true,
                    textStyle = TextStyle(color = ObsidianColors.LuminousWhite, fontSize = 18.sp),
                    cursorBrush = SolidColor(ObsidianColors.LuminousWhite),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = convertedText,
                    color = ObsidianColors.HairlineSilver,
                    fontSize = 14.sp,
                    lineHeight = 22.sp
                )
            }
        }
    }
}

private fun convertUnits(cat: UnitCategory, raw: String): String {
    val v = raw.toDoubleOrNull() ?: return "Enter a valid number"
    return when (cat) {
        UnitCategory.LENGTH -> "${"%.3f".format(v)} km = ${"%.1f".format(v * 1000)} m = ${"%.3f".format(v * 0.621371)} mi"
        UnitCategory.WEIGHT -> "${"%.2f".format(v)} kg = ${"%.1f".format(v * 1000)} g = ${"%.2f".format(v * 2.20462)} lb"
        UnitCategory.TEMP -> "${"%.1f".format(v)} °C = ${"%.1f".format(v * 9.0 / 5.0 + 32.0)} °F = ${"%.1f".format(v + 273.15)} K"
        UnitCategory.DATA -> "${"%.2f".format(v)} GB = ${"%.0f".format(v * 1024)} MB = ${"%.4f".format(v / 1024.0)} TB"
    }
}

private fun evalCalc(raw: String): String? {
    val clean = raw.replace(" ", "").replace("×", "*").replace("÷", "/")
    if (clean.isEmpty()) return null
    return runCatching {
        val res = ExprParser(clean).parse()
        if (res.isNaN() || res.isInfinite()) null
        else if (res % 1.0 == 0.0) res.toLong().toString()
        else "%.4f".format(res).trimEnd('0').trimEnd('.')
    }.getOrNull()
}

private class ExprParser(private val s: String) {
    private var pos = 0
    fun parse(): Double {
        var x = term()
        while (pos < s.length) {
            when (s[pos]) {
                '+' -> { pos++; x += term() }
                '-' -> { pos++; x -= term() }
                else -> break
            }
        }
        return x
    }

    private fun term(): Double {
        var x = factor()
        while (pos < s.length) {
            when (s[pos]) {
                '*' -> { pos++; x *= factor() }
                '/' -> { pos++; x /= factor() }
                '%' -> { pos++; x %= factor() }
                else -> break
            }
        }
        return x
    }

    private fun factor(): Double {
        if (pos < s.length && s[pos] == '(') {
            pos++
            val v = parse()
            if (pos < s.length && s[pos] == ')') pos++
            return v
        }
        val start = pos
        while (pos < s.length && (s[pos].isDigit() || s[pos] == '.')) pos++
        return s.substring(start, pos).toDouble()
    }
}
