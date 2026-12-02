package com.courieriot.starfarers.game

import java.util.Locale
import kotlin.math.abs
import kotlin.math.floor

/** Global number style, set from Settings. */
object NumStyle {
    @Volatile var scientific: Boolean = false
}

private val SUFFIXES = listOf("K", "M", "B", "T", "Qa", "Qi", "Sx", "Sp", "Oc", "No", "Dc")

fun fmt(v: Double): String {
    if (v.isNaN()) return "0"
    if (v.isInfinite()) return if (v > 0) "∞" else "-∞"
    val sign = if (v < 0) "-" else ""
    val a = abs(v)
    if (a < 1000) {
        return if (a < 10 && a != floor(a)) sign + String.format(Locale.US, "%.1f", a)
        else sign + String.format(Locale.US, "%.0f", floor(a))
    }
    if (NumStyle.scientific && a >= 1e6) return sign + String.format(Locale.US, "%.2e", a)
    var x = a
    var idx = -1
    while (x >= 1000 && idx < SUFFIXES.lastIndex) {
        x /= 1000
        idx++
    }
    if (x >= 1000) return sign + String.format(Locale.US, "%.2e", a)
    val pattern = when {
        x < 10 -> "%.2f"
        x < 100 -> "%.1f"
        else -> "%.0f"
    }
    return sign + String.format(Locale.US, pattern, x) + SUFFIXES[idx]
}

fun fmtTime(seconds: Double): String {
    val s = seconds.toLong().coerceAtLeast(0)
    val h = s / 3600
    val m = (s % 3600) / 60
    val sec = s % 60
    return when {
        h > 0 -> "${h}h ${m}m"
        m > 0 -> "${m}m ${sec}s"
        else -> "${sec}s"
    }
}

fun fmtPct(v: Double): String = String.format(Locale.US, "%.0f%%", v)
