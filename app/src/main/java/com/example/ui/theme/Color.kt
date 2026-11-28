package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// ============ LIGHT PROFESSIONAL THEME (white / light grey / blue-purple) ============
// (the old names are kept so every screen keeps compiling; only the colours changed)
val BlackBackground = Color(0xFFF1F4FE)      // page background (soft white)
val DarkSurface = Color(0xFFFFFFFF)          // top bar, bottom bar, sheets
val DarkSurfaceElevated = Color(0xFFFFFFFF)  // rounded white cards
val DarkSurfaceBorder = Color(0xFFDCE6FC)    // thin card borders

val NeonRed = Color(0xFFE5484D)              // danger / end call
val NeonRedBright = Color(0xFFD93B45)
val DarkRed = Color(0xFFFDECEC)

val EmeraldGreen = Color(0xFF015FFC)         // main accent (blue-purple)
val GreenAccent = Color(0xFF10B981)          // real "success" green
val DarkGreen = Color(0xFFEEF4FF)

val TextPrimary = Color(0xFF032C94)
val TextSecondary = Color(0xFF4B587C)
val TextMuted = Color(0xFF7D89A8)

val WarningAmber = Color(0xFFF59E0B)

// new helpers
val AccentPurple = Color(0xFF8B22FC)
val AccentTint = Color(0xFFEEF4FF)           // light accent background (chips, selected items)
val RedTint = Color(0xFFFDECEC)              // light red background
val SoftGrey = Color(0xFFECEEF6)             // light grey surface (disabled / idle buttons)
val AccentGradient = Brush.horizontalGradient(listOf(Color(0xFF015FFC), Color(0xFF8B22FC)))

// In-call screens now use the same light look (names kept so the code did not need to change)
val DkBackground = Color(0xFFF1F4FE)
val DkSurface = Color(0xFFFFFFFF)
val DkElevated = Color(0xFFFFFFFF)
val DkBorder = Color(0xFFDDE2F0)
val DkRed = Color(0xFFE5484D)
val DkRedBright = Color(0xFFD93B45)
val DkGreen = Color(0xFF0FA968)
val DkTextSecondary = Color(0xFF4B587C)
val DkTextMuted = Color(0xFF7D89A8)

// colourful pastel cards (cyan / lavender / blue / mint / pink / amber), like the reference design
val PageBrush = Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))  // pages are transparent: the waves behind show through
val ToneCyan = Color(0xFFFFFFFF)
val ToneLavender = Color(0xFFFFFFFF)
val ToneBlue = Color(0xFFFFFFFF)
val ToneMint = Color(0xFFFFFFFF)
val TonePink = Color(0xFFFFFFFF)
val ToneAmber = Color(0xFFFFFFFF)
