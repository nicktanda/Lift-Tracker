package com.tke.lifttracker.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Palette derived from the TKE gradient logo brief.
 *
 * Rules:
 *  • [TkeRed] is reserved for DESTRUCTIVE / OVERRUN highlights only. Do not use
 *    it as a generic accent — it has semantic meaning (remaining < 0, etc.).
 *  • Backgrounds are dark neutrals; data surfaces are clean light greys so
 *    readings stay high-contrast under site lighting.
 */
object Palette {
    val TkeRed = Color(0xFFE4002B)
    val TkeRedDim = Color(0xFFB20022)

    val Steel900 = Color(0xFF0E141B)
    val Steel800 = Color(0xFF141C25)
    val Steel700 = Color(0xFF1C2733)
    val Steel600 = Color(0xFF273340)
    val Steel500 = Color(0xFF3A4856)
    val Steel400 = Color(0xFF5A6B7C)

    val SurfaceLight = Color(0xFFF6F7F9)
    val SurfaceMid = Color(0xFFE3E6EA)
    val Ink = Color(0xFF111418)
    val InkMuted = Color(0xFF4A5260)

    val DividerLight = Color(0xFFD6DAE0)
    val DividerDark = Color(0xFF2A3540)

    val OkGreen = Color(0xFF1F8A5A)
}
