package com.cavelen.jhotpothisab.ui.history

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cavelen.jhotpothisab.R
import com.cavelen.jhotpothisab.domain.history.SalesReportPeriod
import com.cavelen.jhotpothisab.ui.theme.JhotpotDimens
import com.cavelen.jhotpothisab.ui.theme.JhotpotShapes
import com.cavelen.jhotpothisab.ui.theme.jhotpotColors

@Immutable
data class SalesHistoryPalette(
    val background: Color,
    val cardBackground: Color,
    val secondarySurface: Color,
    val headerStart: Color,
    val headerEnd: Color,
    val primaryEmerald: Color,
    val highlightGreen: Color,
    val onPrimary: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val border: Color,
    val divider: Color,
    val selectedTabBg: Color,
    val salesAccent: Color,
    val salesCardBg: Color,
    val salesBorder: Color,
    val billsAccent: Color,
    val billsCardBg: Color,
    val billsBorder: Color,
    val itemsAccent: Color,
    val itemsCardBg: Color,
    val itemsBorder: Color,
    val iconBadgeBg: Color,
    val statusBadgeBg: Color,
    val statusBadgeText: Color,
    val danger: Color,
    val dangerBg: Color
)

fun salesHistoryPalette(useDarkTheme: Boolean): SalesHistoryPalette {
    val c = jhotpotColors(useDarkTheme)
    return SalesHistoryPalette(
        background = c.appBackground,
        cardBackground = c.cardSurface,
        secondarySurface = c.secondarySurface,
        headerStart = c.headerGradientStart,
        headerEnd = c.headerGradientEnd,
        primaryEmerald = c.primaryAccent,
        highlightGreen = c.highlightText,
        onPrimary = c.onPrimaryButton,
        primaryText = c.primaryText,
        secondaryText = c.secondaryText,
        border = c.cardBorder,
        divider = c.dividerColor,
        selectedTabBg = c.selectedSurface,
        salesAccent = c.highlightText,
        salesCardBg = c.selectedSurface,
        salesBorder = c.primaryAccent.copy(alpha = 0.65f),
        billsAccent = c.highlightText,
        billsCardBg = c.cardSurface,
        billsBorder = c.cardBorder,
        itemsAccent = c.highlightText,
        itemsCardBg = c.cardSurface,
        itemsBorder = c.cardBorder,
        iconBadgeBg = c.iconBadgeBg,
        statusBadgeBg = c.selectedSurface,
        statusBadgeText = c.highlightText,
        danger = c.errorColor,
        dangerBg = c.errorColor.copy(alpha = 0.14f)
    )
}

@Composable
fun SalesHistoryHeader(
    title: String,
    subtitle: String?,
    palette: SalesHistoryPalette,
    compact: Boolean,
    onBack: () -> Unit,
    onOpenCalendar: () -> Unit,
    exportAction: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = JhotpotShapes.HeaderBottom,
        color = Color.Transparent,
        border = BorderStroke(JhotpotDimens.BorderWidth, palette.border)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.horizontalGradient(listOf(palette.headerStart, palette.headerEnd)))
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                .padding(
                    horizontal = if (compact) JhotpotDimens.SpaceMd else JhotpotDimens.SpaceLg,
                    vertical = if (compact) 10.dp else 14.dp
                )
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(JhotpotDimens.SpaceMd)
            ) {
                Surface(
                    modifier = Modifier
                        .size(JhotpotDimens.MinTouchTarget)
                        .clip(JhotpotShapes.Button)
                        .clickable(role = Role.Button, onClick = onBack)
                        .testTag("history_back_button"),
                    shape = JhotpotShapes.Button,
                    color = palette.secondarySurface,
                    border = BorderStroke(JhotpotDimens.BorderWidth, palette.border)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.back),
                            tint = palette.primaryText,
                            modifier = Modifier.size(JhotpotDimens.IconMedium)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        color = palette.primaryText,
                        fontSize = if (compact) 19.sp else 22.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!subtitle.isNullOrBlank() && subtitle != title) {
                        Text(
                            text = subtitle,
                            color = palette.secondaryText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                exportAction()
                Surface(
                    modifier = Modifier
                        .size(JhotpotDimens.MinTouchTarget)
                        .clip(JhotpotShapes.Button)
                        .clickable(role = Role.Button, onClick = onOpenCalendar)
                        .testTag("history_calendar_button"),
                    shape = JhotpotShapes.Button,
                    color = palette.secondarySurface,
                    border = BorderStroke(JhotpotDimens.BorderWidth, palette.border)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarMonth,
                            contentDescription = stringResource(R.string.open_period_picker),
                            tint = palette.highlightGreen,
                            modifier = Modifier.size(JhotpotDimens.IconMedium)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PeriodSegmentedTabs(
    selectedPeriod: SalesReportPeriod,
    palette: SalesHistoryPalette,
    reducedMotion: Boolean,
    compact: Boolean,
    onSelectPeriod: (SalesReportPeriod) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = JhotpotShapes.StandardCard,
        color = palette.cardBackground,
        border = BorderStroke(JhotpotDimens.BorderWidth, palette.border)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(JhotpotDimens.SpaceXs),
            horizontalArrangement = Arrangement.spacedBy(JhotpotDimens.SpaceXs),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PeriodTabItem(
                period = SalesReportPeriod.DAILY,
                icon = Icons.Rounded.Today,
                title = stringResource(R.string.period_daily),
                subtitle = stringResource(R.string.period_daily_sub),
                selected = selectedPeriod == SalesReportPeriod.DAILY,
                palette = palette,
                reducedMotion = reducedMotion,
                compact = compact,
                onClick = { onSelectPeriod(SalesReportPeriod.DAILY) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("tab_daily")
            )
            PeriodTabItem(
                period = SalesReportPeriod.WEEKLY,
                icon = Icons.Rounded.DateRange,
                title = stringResource(R.string.period_weekly),
                subtitle = stringResource(R.string.period_weekly_sub),
                selected = selectedPeriod == SalesReportPeriod.WEEKLY,
                palette = palette,
                reducedMotion = reducedMotion,
                compact = compact,
                onClick = { onSelectPeriod(SalesReportPeriod.WEEKLY) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("tab_weekly")
            )
            PeriodTabItem(
                period = SalesReportPeriod.MONTHLY,
                icon = Icons.Rounded.CalendarMonth,
                title = stringResource(R.string.period_monthly),
                subtitle = stringResource(R.string.period_monthly_sub),
                selected = selectedPeriod == SalesReportPeriod.MONTHLY,
                palette = palette,
                reducedMotion = reducedMotion,
                compact = compact,
                onClick = { onSelectPeriod(SalesReportPeriod.MONTHLY) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("tab_monthly")
            )
        }
    }
}

@Composable
private fun PeriodTabItem(
    period: SalesReportPeriod,
    icon: ImageVector,
    title: String,
    subtitle: String,
    selected: Boolean,
    palette: SalesHistoryPalette,
    reducedMotion: Boolean,
    compact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) palette.selectedTabBg else Color.Transparent,
        animationSpec = if (reducedMotion) snap() else tween(180),
        label = "period_tab_bg_${period.name}"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) palette.primaryEmerald else Color.Transparent,
        animationSpec = if (reducedMotion) snap() else tween(180),
        label = "period_tab_border_${period.name}"
    )

    Surface(
        modifier = modifier
            .heightIn(min = if (compact) 46.dp else 52.dp)
            .semantics { this.selected = selected }
            .clip(JhotpotShapes.Input)
            .clickable(role = Role.Tab, onClick = onClick),
        shape = JhotpotShapes.Input,
        color = bgColor,
        border = if (selected) BorderStroke(JhotpotDimens.FocusBorderWidth, borderColor) else null
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (compact) 6.dp else 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (!compact) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) palette.highlightGreen else palette.secondaryText,
                    modifier = Modifier.size(JhotpotDimens.IconSmall)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = title,
                    color = if (selected) palette.primaryText else palette.secondaryText,
                    fontSize = if (compact) 11.5.sp else 12.5.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!compact && subtitle != title) {
                    Text(
                        text = subtitle,
                        color = if (selected) palette.highlightGreen else palette.secondaryText.copy(alpha = 0.85f),
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun DateNavigationBar(
    periodLabel: String,
    previousDescription: String,
    nextDescription: String,
    palette: SalesHistoryPalette,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onOpenPicker: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = JhotpotShapes.StandardCard,
        color = palette.cardBackground,
        border = BorderStroke(JhotpotDimens.BorderWidth, palette.border)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = JhotpotDimens.SpaceXs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .sizeIn(minWidth = JhotpotDimens.MinTouchTarget, minHeight = JhotpotDimens.MinTouchTarget)
                    .clip(JhotpotShapes.Input)
                    .clickable(role = Role.Button, onClick = onPrevious)
                    .testTag("period_prev_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    contentDescription = previousDescription,
                    tint = palette.secondaryText,
                    modifier = Modifier.size(22.dp)
                )
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = JhotpotDimens.MinTouchTarget)
                    .clip(JhotpotShapes.Input)
                    .clickable(role = Role.Button, onClick = onOpenPicker)
                    .padding(horizontal = JhotpotDimens.SpaceSm)
                    .testTag("period_label_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.CalendarMonth,
                    contentDescription = null,
                    tint = palette.highlightGreen,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(JhotpotDimens.SpaceSm))
                Text(
                    text = periodLabel,
                    color = palette.primaryText,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("period_label_text")
                )
            }

            Box(
                modifier = Modifier
                    .sizeIn(minWidth = JhotpotDimens.MinTouchTarget, minHeight = JhotpotDimens.MinTouchTarget)
                    .clip(JhotpotShapes.Input)
                    .clickable(role = Role.Button, onClick = onNext)
                    .testTag("period_next_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = nextDescription,
                    tint = palette.secondaryText,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
fun SalesSummaryCardsSection(
    creditOnly: Boolean,
    totalSalesFormatted: String,
    totalBillsFormatted: String,
    totalItemsFormatted: String,
    palette: SalesHistoryPalette,
    stackTwoPlusOne: Boolean,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val salesTitle = stringResource(if (creditOnly) R.string.remaining_due else R.string.total_sales_label)
    val billsTitle = stringResource(R.string.total_bills_label)
    val itemsTitle = stringResource(R.string.total_items_label)

    if (stackTwoPlusOne) {
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(JhotpotDimens.SpaceSm)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(JhotpotDimens.SpaceSm)
            ) {
                SalesSummaryCard(
                    title = salesTitle,
                    value = totalSalesFormatted,
                    icon = Icons.Rounded.ShoppingBag,
                    accentColor = palette.salesAccent,
                    containerColor = palette.salesCardBg,
                    borderColor = palette.salesBorder,
                    palette = palette,
                    compact = compact,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("summary_total_sales")
                )
                SalesSummaryCard(
                    title = billsTitle,
                    value = totalBillsFormatted,
                    icon = Icons.Rounded.ReceiptLong,
                    accentColor = palette.billsAccent,
                    containerColor = palette.billsCardBg,
                    borderColor = palette.billsBorder,
                    palette = palette,
                    compact = compact,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("summary_total_bills")
                )
            }
            SalesSummaryCard(
                title = itemsTitle,
                value = totalItemsFormatted,
                icon = Icons.Rounded.Layers,
                accentColor = palette.itemsAccent,
                containerColor = palette.itemsCardBg,
                borderColor = palette.itemsBorder,
                palette = palette,
                compact = compact,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("summary_total_items")
            )
        }
    } else {
        Row(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SalesSummaryCard(
                title = salesTitle,
                value = totalSalesFormatted,
                icon = Icons.Rounded.ShoppingBag,
                accentColor = palette.salesAccent,
                containerColor = palette.salesCardBg,
                borderColor = palette.salesBorder,
                palette = palette,
                compact = compact,
                modifier = Modifier
                    .weight(1.18f)
                    .testTag("summary_total_sales")
            )
            SalesSummaryCard(
                title = billsTitle,
                value = totalBillsFormatted,
                icon = Icons.Rounded.ReceiptLong,
                accentColor = palette.billsAccent,
                containerColor = palette.billsCardBg,
                borderColor = palette.billsBorder,
                palette = palette,
                compact = compact,
                modifier = Modifier
                    .weight(0.91f)
                    .testTag("summary_total_bills")
            )
            SalesSummaryCard(
                title = itemsTitle,
                value = totalItemsFormatted,
                icon = Icons.Rounded.Layers,
                accentColor = palette.itemsAccent,
                containerColor = palette.itemsCardBg,
                borderColor = palette.itemsBorder,
                palette = palette,
                compact = compact,
                modifier = Modifier
                    .weight(0.91f)
                    .testTag("summary_total_items")
            )
        }
    }
}

@Composable
fun SalesSummaryCard(
    title: String,
    value: String,
    icon: ImageVector,
    accentColor: Color,
    containerColor: Color,
    borderColor: Color,
    palette: SalesHistoryPalette,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.heightIn(min = if (compact) 86.dp else 98.dp),
        shape = JhotpotShapes.StandardCard,
        color = containerColor,
        border = BorderStroke(JhotpotDimens.BorderWidth, borderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (compact) 10.dp else JhotpotDimens.SpaceMd, vertical = if (compact) 10.dp else JhotpotDimens.SpaceMd),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(if (compact) 30.dp else 34.dp)
                    .clip(JhotpotShapes.Input)
                    .background(palette.iconBadgeBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(if (compact) 17.dp else 19.dp)
                )
            }

            Spacer(modifier = Modifier.height(JhotpotDimens.SpaceSm))

            Text(
                text = title,
                color = palette.secondaryText,
                fontSize = if (compact) 11.sp else 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = value,
                color = palette.primaryText,
                fontSize = if (compact) 17.sp else 19.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
