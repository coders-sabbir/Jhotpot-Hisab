package com.cavelen.jhotpothisab.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes

object JhotpotShapes {
    val StandardCard = RoundedCornerShape(JhotpotDimens.RadiusStandardCard)
    val LargeCard = RoundedCornerShape(JhotpotDimens.RadiusLargeCard)
    val Button = RoundedCornerShape(JhotpotDimens.RadiusButton)
    val Input = RoundedCornerShape(JhotpotDimens.RadiusInput)
    val Pill = RoundedCornerShape(JhotpotDimens.RadiusPill)
    val HeaderBottom = RoundedCornerShape(
        bottomStart = JhotpotDimens.RadiusLargeCard,
        bottomEnd = JhotpotDimens.RadiusLargeCard
    )
}

val JhotpotHisabShapes = Shapes(
    extraSmall = RoundedCornerShape(JhotpotDimens.SpaceSm),
    small = JhotpotShapes.Input,
    medium = JhotpotShapes.StandardCard,
    large = JhotpotShapes.LargeCard,
    extraLarge = JhotpotShapes.LargeCard
)
