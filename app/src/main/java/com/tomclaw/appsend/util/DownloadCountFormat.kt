package com.tomclaw.appsend.util

import java.util.Locale
import kotlin.math.roundToInt

/**
 * Formats a download count into a compact human-readable form ("5K", "1.2M")
 * matching the web storefront's thresholds, for tight rows like "5K (of 15K)".
 */
fun formatCompactDownloads(count: Int, locale: Locale = Locale.US): String {
    if (count >= 1_000_000) {
        return formatScaled(count / 1_000_000.0, "M", locale)
    }
    if (count >= 1_000) {
        return formatScaled(count / 1_000.0, "K", locale)
    }
    return count.coerceAtLeast(0).toString()
}

private fun formatScaled(value: Double, suffix: String, locale: Locale): String {
    val tenths = (value * 10.0).roundToInt()
    val whole = tenths / 10
    val frac = tenths % 10
    return if (frac == 0) {
        "$whole$suffix"
    } else {
        String.format(locale, "%.1f%s", tenths / 10.0, suffix)
    }
}

/** Share percentage clamped to 0..100 for progress indicators and labels. */
fun downloadSharePercent(part: Int, total: Int): Int {
    if (total <= 0 || part <= 0) return 0
    if (part >= total) return 100
    return ((part.toDouble() / total.toDouble()) * 100.0).roundToInt().coerceIn(0, 100)
}
