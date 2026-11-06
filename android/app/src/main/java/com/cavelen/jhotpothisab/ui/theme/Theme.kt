package com.cavelen.jhotpothisab.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.cavelen.jhotpothisab.domain.model.ThemeMode

@Immutable
data class JhotpotColors(
    val isDark: Boolean,
    val appBackground: Color,
    val cardSurface: Color,
    val secondarySurface: Color,
    val primaryAccent: Color,
    val primaryButton: Color,
    val onPrimaryButton: Color,
    val brightMint: Color,
    val highlightText: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val cardBorder: Color,
    val dividerColor: Color,
    val errorColor: Color,
    val onErrorColor: Color,
    val successColor: Color,
    val onSuccessColor: Color,
    val selectedSurface: Color,
    val iconBadgeBg: Color,
    val headerGradientStart: Color,
    val headerGradientEnd: Color
)

private val DarkJhotpotColors = JhotpotColors(
    isDark = true,
    appBackground = DarkAppBackground,
    cardSurface = DarkCardSurface,
    secondarySurface = DarkSecondarySurface,
    primaryAccent = DarkPrimaryAccent,
    primaryButton = DarkPrimaryButton,
    onPrimaryButton = PureWhite,
    brightMint = DarkBrightMint,
    highlightText = DarkBrightMint,
    primaryText = DarkPrimaryText,
    secondaryText = DarkSecondaryText,
    cardBorder = DarkCardBorder,
    dividerColor = DarkDivider,
    errorColor = DarkError,
    onErrorColor = DarkOnError,
    successColor = DarkSuccess,
    onSuccessColor = DarkOnSuccess,
    selectedSurface = DarkPrimaryAccent.copy(alpha = 0.16f),
    iconBadgeBg = DarkPrimaryAccent.copy(alpha = 0.16f),
    headerGradientStart = DarkAppBackground,
    headerGradientEnd = DarkCardSurface
)

private val LightJhotpotColors = JhotpotColors(
    isDark = false,
    appBackground = LightAppBackground,
    cardSurface = LightCardSurface,
    secondarySurface = LightSecondarySurface,
    primaryAccent = LightPrimaryAccent,
    primaryButton = LightPrimaryButton,
    onPrimaryButton = PureWhite,
    brightMint = LightPrimaryAccent,
    highlightText = LightPrimaryAccent,
    primaryText = LightPrimaryText,
    secondaryText = LightSecondaryText,
    cardBorder = LightCardBorder,
    dividerColor = LightDivider,
    errorColor = LightError,
    onErrorColor = LightOnError,
    successColor = LightSuccess,
    onSuccessColor = LightOnSuccess,
    selectedSurface = LightPrimaryAccent.copy(alpha = 0.12f),
    iconBadgeBg = LightPrimaryAccent.copy(alpha = 0.12f),
    headerGradientStart = LightAppBackground,
    headerGradientEnd = LightSecondarySurface
)

val LocalUseDarkTheme = staticCompositionLocalOf { true }
val LocalJhotpotColors = staticCompositionLocalOf { DarkJhotpotColors }

fun jhotpotColors(useDarkTheme: Boolean): JhotpotColors =
    if (useDarkTheme) DarkJhotpotColors else LightJhotpotColors

object JhotpotTheme {
    val colors: JhotpotColors
        @Composable
        @ReadOnlyComposable
        get() = LocalJhotpotColors.current
}

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimaryButton,
    onPrimary = PureWhite,
    primaryContainer = DarkCardSurface,
    onPrimaryContainer = DarkBrightMint,
    secondary = DarkPrimaryAccent,
    onSecondary = DarkOnSuccess,
    secondaryContainer = DarkSecondarySurface,
    onSecondaryContainer = DarkPrimaryText,
    background = DarkAppBackground,
    onBackground = DarkPrimaryText,
    surface = DarkCardSurface,
    onSurface = DarkPrimaryText,
    surfaceVariant = DarkSecondarySurface,
    onSurfaceVariant = DarkSecondaryText,
    outline = DarkCardBorder,
    outlineVariant = DarkDivider,
    error = DarkError,
    onError = DarkOnError
)

private val LightColorScheme = lightColorScheme(
    primary = LightPrimaryButton,
    onPrimary = PureWhite,
    primaryContainer = LightSecondarySurface,
    onPrimaryContainer = LightPrimaryAccent,
    secondary = LightPrimaryAccent,
    onSecondary = PureWhite,
    secondaryContainer = LightSecondarySurface,
    onSecondaryContainer = LightPrimaryText,
    background = LightAppBackground,
    onBackground = LightPrimaryText,
    surface = LightCardSurface,
    onSurface = LightPrimaryText,
    surfaceVariant = LightSecondarySurface,
    onSurfaceVariant = LightSecondaryText,
    outline = LightCardBorder,
    outlineVariant = LightDivider,
    error = LightError,
    onError = LightOnError
)

@Composable
fun JhotpotHisabTheme(
    themeMode: ThemeMode,
    content: @Composable () -> Unit
) {
    val useDarkTheme = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val jhotpotColors = if (useDarkTheme) DarkJhotpotColors else LightJhotpotColors

    CompositionLocalProvider(
        LocalUseDarkTheme provides useDarkTheme,
        LocalJhotpotColors provides jhotpotColors
    ) {
        MaterialTheme(
            colorScheme = if (useDarkTheme) DarkColorScheme else LightColorScheme,
            typography = JhotpotHisabTypography,
            shapes = JhotpotHisabShapes,
            content = content
        )
    }
}
