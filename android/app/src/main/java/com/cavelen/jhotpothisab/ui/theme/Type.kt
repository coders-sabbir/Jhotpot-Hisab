package com.cavelen.jhotpothisab.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object JhotpotTextStyles {
    val ScreenTitle = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp
    )
    val SectionTitle = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    )
    val CardTitle = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp
    )
    val PrimaryAmount = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        fontFeatureSettings = "tnum"
    )
    val SecondaryAmount = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontFeatureSettings = "tnum"
    )
    val InputLabel = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    )
    val BodyText = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    )
    val SupportingText = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp
    )
}

val JhotpotHisabTypography = Typography(
    displaySmall = JhotpotTextStyles.PrimaryAmount.copy(fontSize = 32.sp, lineHeight = 38.sp),
    headlineSmall = JhotpotTextStyles.ScreenTitle,
    titleLarge = JhotpotTextStyles.ScreenTitle.copy(fontSize = 20.sp, lineHeight = 26.sp),
    titleMedium = JhotpotTextStyles.SectionTitle,
    titleSmall = JhotpotTextStyles.CardTitle,
    bodyLarge = JhotpotTextStyles.CardTitle.copy(fontWeight = FontWeight.Medium, fontSize = 15.sp),
    bodyMedium = JhotpotTextStyles.BodyText,
    bodySmall = JhotpotTextStyles.SupportingText,
    labelLarge = JhotpotTextStyles.SecondaryAmount.copy(fontSize = 14.sp, lineHeight = 20.sp),
    labelMedium = JhotpotTextStyles.InputLabel,
    labelSmall = JhotpotTextStyles.SupportingText.copy(fontSize = 11.sp, fontWeight = FontWeight.Medium)
)
