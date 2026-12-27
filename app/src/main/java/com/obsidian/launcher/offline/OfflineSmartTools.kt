package com.obsidian.launcher.offline

import java.util.Calendar
import java.util.Locale
import kotlin.math.abs

object OfflineSmartTools {

    private val DAILY_QUOTES = listOf(
        "Small daily progress compounds faster than bursts of motivation.",
        "Build quiet habits. Let the output speak.",
        "Remove noise first; clarity follows.",
        "One focused hour beats four distracted ones.",
        "Consistency is the rarest competitive edge.",
        "Start simple, ship clean, iterate fast.",
        "Protect your attention like your time.",
        "Depth beats speed when solving hard problems.",
        "Every clean system began with cutting one unnecessary feature.",
        "Discipline turns goals into routines."
    )

    private val INDIA_FIXED_HOLIDAYS = mapOf(
        "01-01" to "New Year's Day",
        "01-14" to "Makar Sankranti",
        "01-26" to "Republic Day",
        "05-01" to "Labour Day",
        "08-15" to "Independence Day",
        "10-02" to "Gandhi Jayanti",
        "11-14" to "Children's Day",
        "12-25" to "Christmas Day"
    )

    /** Returns today's deterministic offline quote (never crashes, zero IO). */
    fun todayQuote(): String {
        val day = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
        return DAILY_QUOTES[abs(day) % DAILY_QUOTES.size]
    }

    /** Returns today's holiday name if matched, otherwise null. */
    fun todayHolidayOrNull(): String? {
        val cal = Calendar.getInstance()
        val key = String.format(
            Locale.US,
            "%02d-%02d",
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
        return INDIA_FIXED_HOLIDAYS[key]
    }

    /**
     * Evaluates either a unit conversion ("5 km to m", "37 c to f")
     * or an arithmetic expression ("(245*12)+18"). Returns null if input isn't a math/unit query.
     */
    fun evaluateSmartQuery(raw: String): String? {
        val input = raw.trim().lowercase(Locale.US)
        if (input.isEmpty()) return null

        // 1. Unit conversion check
        convertUnit(input)?.let { return it }

        // 2. Arithmetic check (only allow digits, spaces, operators, parens, dot)
        if (!input.matches(Regex("[0-9+\\-*/().\\s]+"))) return null
        if (!input.any { it == '+' || it == '-' || it == '*' || it == '/' }) return null

        val result = SafeMathParser(input).parseOrNull() ?: return null
        if (!result.isFinite()) return null
        return formatNumber(result)
    }

    private fun convertUnit(input: String): String? {
        val match = Regex("""^(-?\d+(?:\.\d+)?)\s*([a-z]+)\s+(?:to|in)\s+([a-z]+)$""").find(input)
            ?: return null
        val value = match.groupValues[1].toDoubleOrNull() ?: return null
        val from = match.groupValues[2]
        val to = match.groupValues[3]

        val out = when ("$from->$to") {
            "km->m" -> value * 1000.0
            "m->km" -> value / 1000.0
            "m->cm" -> value * 100.0
            "cm->m" -> value / 100.0
            "cm->in" -> value / 2.54
            "in->cm" -> value * 2.54
            "kg->g" -> value * 1000.0
            "g->kg" -> value / 1000.0
            "kg->lb" -> value * 2.20462
            "lb->kg" -> value / 2.20462
            "c->f" -> (value * 9.0 / 5.0) + 32.0
            "f->c" -> (value - 32.0) * 5.0 / 9.0
            "gb->mb" -> value * 1024.0
            "mb->gb" -> value / 1024.0
            "hr->min", "h->min" -> value * 60.0
            "min->hr", "min->h" -> value / 60.0
            else -> return null
        }
        return "${formatNumber(out)}$to"
    }

    private fun formatNumber(value: Double): String {
        val rounded = value.toLong()
        return if (abs(value - rounded) < 1e-9) {
            rounded.toString()
        } else {
            String.format(Locale.US, "%.4f", value).trimEnd('0').trimEnd('.')
        }
    }

    /** Safe recursive-descent arithmetic parser with division-by-zero protection. */
    private class SafeMathParser(private val expr: String) {
        private var pos = -1
        private var ch = 0

        fun parseOrNull(): Double? = try {
            nextChar()
            val v = parseExpression()
            if (pos < expr.length) null else v
        } catch (_: Exception) {
            null
        }

        private fun nextChar() {
            ch = if (++pos < expr.length) expr[pos].code else -1
        }

        private fun eat(charToEat: Int): Boolean {
            while (ch == ' '.code) nextChar()
            if (ch == charToEat) {
                nextChar()
                return true
            }
            return false
        }

        private fun parseExpression(): Double {
            var x = parseTerm()
            while (true) {
                x = when {
                    eat('+'.code) -> x + parseTerm()
                    eat('-'.code) -> x - parseTerm()
                    else -> return x
                }
            }
        }

        private fun parseTerm(): Double {
            var x = parseFactor()
            while (true) {
                x = when {
                    eat('*'.code) -> x * parseFactor()
                    eat('/'.code) -> {
                        val divisor = parseFactor()
                        if (abs(divisor) < 1e-12) throw ArithmeticException("Divide by zero")
                        x / divisor
                    }
                    else -> return x
                }
            }
        }

        private fun parseFactor(): Double {
            if (eat('+'.code)) return parseFactor()
            if (eat('-'.code)) return -parseFactor()
            val startPos = pos
            val x: Double = when {
                eat('('.code) -> {
                    val inner = parseExpression()
                    if (!eat(')'.code)) throw IllegalArgumentException("Missing ')'")
                    inner
                }
                (ch in '0'.code..'9'.code) || ch == '.'.code -> {
                    while ((ch in '0'.code..'9'.code) || ch == '.'.code) nextChar()
                    expr.substring(startPos, pos).toDouble()
                }
                else -> throw IllegalArgumentException("Unexpected token")
            }
            return x
        }
    }
}
