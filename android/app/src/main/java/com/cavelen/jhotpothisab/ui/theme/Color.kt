package com.cavelen.jhotpothisab.ui.theme

import androidx.compose.ui.graphics.Color

// ============================================================================
// JHOTPOT HISAB — GLOBAL COLOR TOKENS
// Centralized Dark & Light Theme Palette (Cavelen Software Ltd.)
// ============================================================================

val PureWhite = Color(0xFFFFFFFF)

// -------------------- DARK THEME TOKENS --------------------
val DarkAppBackground = Color(0xFF071113)
val DarkCardSurface = Color(0xFF102428)
val DarkSecondarySurface = Color(0xFF172D31)
val DarkPrimaryAccent = Color(0xFF10B981)
val DarkPrimaryButton = Color(0xFF168F73)
val DarkBrightMint = Color(0xFF54F0BF)
val DarkPrimaryText = Color(0xFFF8FAFC)
val DarkSecondaryText = Color(0xFFA6B8C2)
val DarkCardBorder = Color(0xFF30474B)
val DarkDivider = Color(0xFF294C4B)
val DarkError = Color(0xFFF87171)
val DarkSuccess = Color(0xFF54F0BF)
val DarkOnError = Color(0xFF2A0A0A)
val DarkOnSuccess = Color(0xFF071113)

// -------------------- LIGHT THEME TOKENS --------------------
val LightAppBackground = Color(0xFFF6FAF9)
val LightCardSurface = Color(0xFFFFFFFF)
val LightSecondarySurface = Color(0xFFEDF5F2)
val LightPrimaryAccent = Color(0xFF087F63)
val LightPrimaryButton = Color(0xFF087F63)
val LightPrimaryText = Color(0xFF142624)
val LightSecondaryText = Color(0xFF5D716D)
val LightCardBorder = Color(0xFFD5E4DE)
val LightDivider = Color(0xFFDDE9E4)
val LightError = Color(0xFFDC2626)
val LightSuccess = Color(0xFF087F63)
val LightOnError = Color(0xFFFFFFFF)
val LightOnSuccess = Color(0xFFFFFFFF)

// Backwards-compatible aliases mapped to centralized tokens
val EmeraldGreen = DarkPrimaryButton
val LightMint = DarkBrightMint
val DarkNavy = DarkSecondarySurface
val DarkNavyInner = DarkCardSurface
val DarkCanvas = DarkAppBackground
val DarkSurface = DarkCardSurface
val DarkSurfaceVariant = DarkSecondarySurface
val LightCanvas = LightAppBackground
val LightSurface = LightCardSurface
val LightSurfaceVariant = LightSecondarySurface
val ErrorRed = LightError
val ErrorRedDark = DarkError
