package com.tke.lifttracker.ui.components

import java.util.Locale
import kotlin.math.abs

/**
 * Human-friendly hour formatting. One decimal place is enough for lift work —
 * the original spreadsheet rounds the same way — and trailing ".0" is stripped
 * for whole-number values to reduce visual noise.
 */
fun formatHours(value: Double): String {
    val rounded = Math.round(value * 10.0) / 10.0
    return if (rounded == rounded.toLong().toDouble()) {
        rounded.toLong().toString()
    } else {
        String.format(Locale.US, "%.1f", rounded)
    }
}

fun formatSignedHours(value: Double): String {
    val sign = if (value < 0.0) "-" else ""
    return sign + formatHours(abs(value))
}
