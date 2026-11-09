package com.cavelen.jhotpothisab.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShoppingBasket
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cavelen.jhotpothisab.R
import com.cavelen.jhotpothisab.domain.calculator.HisabCalculator
import com.cavelen.jhotpothisab.domain.model.PaymentEvaluation
import com.cavelen.jhotpothisab.ui.theme.JhotpotDimens
import com.cavelen.jhotpothisab.ui.theme.JhotpotShapes
import com.cavelen.jhotpothisab.ui.theme.JhotpotTheme
import java.math.BigDecimal

@Composable
fun JhotpotTopAppBar(
    isNarrowWidth: Boolean,
    compact: Boolean,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    onRequestNewBill: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = JhotpotTheme.colors

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = if (compact) 2.dp else JhotpotDimens.SpaceXs),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (isNarrowWidth) 6.dp else JhotpotDimens.SpaceSm),
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(if (isNarrowWidth) 28.dp else 32.dp)
                    .clip(JhotpotShapes.Input)
                    .background(colors.iconBadgeBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Storefront,
                    contentDescription = null,
                    tint = colors.highlightText,
                    modifier = Modifier.size(if (isNarrowWidth) JhotpotDimens.IconSmall else JhotpotDimens.IconMedium)
                )
            }
            Text(
                text = stringResource(R.string.app_name),
                color = colors.primaryText,
                fontWeight = FontWeight.Bold,
                fontSize = if (isNarrowWidth) 15.sp else 18.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("app_header_title")
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (isNarrowWidth) 0.dp else 2.dp)
        ) {
            IconButton(
                onClick = onOpenHistory,
                modifier = Modifier
                    .sizeIn(minWidth = 36.dp, minHeight = 36.dp)
                    .testTag("history_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.History,
                    contentDescription = stringResource(R.string.history_title),
                    tint = colors.secondaryText,
                    modifier = Modifier.size(JhotpotDimens.IconMedium)
                )
            }

            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier
                    .sizeIn(minWidth = 36.dp, minHeight = 36.dp)
                    .testTag("settings_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = stringResource(R.string.settings_title),
                    tint = colors.secondaryText,
                    modifier = Modifier.size(JhotpotDimens.IconMedium)
                )
            }

            Spacer(modifier = Modifier.width(if (isNarrowWidth) 2.dp else JhotpotDimens.SpaceXs))

            OutlinedButton(
                onClick = onRequestNewBill,
                modifier = Modifier
                    .heightIn(min = if (compact) 34.dp else 36.dp)
                    .testTag("new_bill_button"),
                shape = JhotpotShapes.Button,
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = colors.secondarySurface,
                    contentColor = colors.highlightText
                ),
                border = BorderStroke(JhotpotDimens.BorderWidth, colors.primaryAccent.copy(alpha = 0.75f)),
                contentPadding = PaddingValues(
                    horizontal = if (isNarrowWidth) JhotpotDimens.SpaceSm else JhotpotDimens.SpaceMd,
                    vertical = JhotpotDimens.SpaceXs
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    tint = colors.highlightText,
                    modifier = Modifier.size(JhotpotDimens.IconSmall)
                )
                Spacer(modifier = Modifier.width(JhotpotDimens.SpaceXs))
                Text(
                    text = stringResource(R.string.new_bill),
                    color = colors.highlightText,
                    fontSize = if (isNarrowWidth) 11.sp else 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BillingDisplayCard(
    totalBill: BigDecimal,
    paidInput: String,
    paymentEvaluation: PaymentEvaluation,
    hasItems: Boolean,
    isPaidActive: Boolean,
    compact: Boolean,
    ultraCompact: Boolean,
    isNarrowWidth: Boolean,
    totalBillFontSize: TextUnit,
    onSelectPaidInput: () -> Unit,
    onQuickCash: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = JhotpotTheme.colors
    val outerPadH = if (ultraCompact || isNarrowWidth) 10.dp else JhotpotDimens.SpaceMd + 2.dp
    val outerPadV = if (ultraCompact) JhotpotDimens.SpaceSm else if (compact) 10.dp else JhotpotDimens.SpaceMd
    val showDue = paidInput.isNotEmpty() && !paymentEvaluation.isSufficient && totalBill > BigDecimal.ZERO
    val paidDisplay = "৳${paidInput.ifEmpty { "0" }}"

    val cardBrush = Brush.linearGradient(
        colors = listOf(colors.cardSurface, colors.secondarySurface)
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = JhotpotShapes.LargeCard,
        color = colors.cardSurface,
        border = BorderStroke(JhotpotDimens.BorderWidth, colors.cardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(cardBrush)
                .padding(horizontal = outerPadH, vertical = outerPadV)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (isNarrowWidth) 6.dp else JhotpotDimens.SpaceSm)
            ) {
                // Left Side (~65%): Basket badge + Total Bill
                Row(
                    modifier = Modifier.weight(0.65f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (isNarrowWidth) JhotpotDimens.SpaceSm else 10.dp)
                ) {
                    if (!isNarrowWidth || !ultraCompact) {
                        Box(
                            modifier = Modifier
                                .size(if (ultraCompact || isNarrowWidth) 34.dp else 42.dp)
                                .clip(JhotpotShapes.Input)
                                .background(colors.iconBadgeBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ShoppingBasket,
                                contentDescription = null,
                                tint = colors.highlightText,
                                modifier = Modifier.size(if (ultraCompact || isNarrowWidth) JhotpotDimens.IconSmall else JhotpotDimens.IconMedium)
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.total_bill),
                            color = colors.secondaryText,
                            fontSize = if (isNarrowWidth) 11.sp else 12.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = HisabCalculator.formatCurrency(totalBill),
                            color = colors.primaryText,
                            fontWeight = FontWeight.Bold,
                            fontSize = if (isNarrowWidth) 20.sp else (totalBillFontSize.value * 0.85f).coerceAtLeast(22f).sp,
                            lineHeight = 28.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("total_bill_text")
                        )
                    }
                }

                // Vertical Divider shifted toward the right
                Box(
                    modifier = Modifier
                        .width(JhotpotDimens.DividerThickness)
                        .height(if (ultraCompact) 38.dp else 48.dp)
                        .background(colors.dividerColor)
                )

                // Right Side (~35%): Compact Tappable Paid + Change / Due Pill
                Column(
                    modifier = Modifier
                        .weight(0.35f)
                        .clip(JhotpotShapes.Input)
                        .then(
                            if (isPaidActive) {
                                Modifier
                                    .background(colors.selectedSurface)
                                    .border(JhotpotDimens.FocusBorderWidth, colors.primaryAccent, JhotpotShapes.Input)
                            } else {
                                Modifier.background(Color.Transparent)
                            }
                        )
                        .clickable(onClick = onSelectPaidInput)
                        .padding(horizontal = if (isNarrowWidth) 5.dp else 6.dp, vertical = JhotpotDimens.SpaceXs)
                        .testTag("summary_paid_box"),
                    verticalArrangement = Arrangement.spacedBy(if (ultraCompact) JhotpotDimens.SpaceXs else 5.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(JhotpotDimens.SpaceXs),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            Text(
                                text = stringResource(R.string.paid_short),
                                color = if (isPaidActive) colors.highlightText else colors.secondaryText,
                                fontSize = if (isNarrowWidth) 10.sp else 11.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = null,
                                tint = if (isPaidActive) colors.highlightText else colors.secondaryText.copy(alpha = 0.7f),
                                modifier = Modifier.size(10.dp)
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        Text(
                            text = paidDisplay,
                            color = if (paidInput.isEmpty()) colors.secondaryText else colors.primaryText,
                            fontSize = if (isNarrowWidth) 12.sp else 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.End,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("paid_amount_text")
                        )
                    }

                    HorizontalDivider(color = colors.dividerColor)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(JhotpotDimens.SpaceXs),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(if (showDue) R.string.due_short else R.string.change_short),
                            color = colors.secondaryText,
                            fontSize = if (isNarrowWidth) 10.sp else 11.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .clip(JhotpotShapes.Pill)
                                .background(if (showDue) colors.errorColor else colors.successColor)
                                .padding(horizontal = if (isNarrowWidth) 6.dp else 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = HisabCalculator.formatCurrency(
                                    if (showDue) paymentEvaluation.remainingDue else paymentEvaluation.changeAmount
                                ),
                                color = if (showDue) colors.onErrorColor else colors.onSuccessColor,
                                fontSize = if (isNarrowWidth) 11.sp else 12.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.End,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag(
                                    if (showDue) "remaining_due_text" else "change_amount_text"
                                )
                            )
                        }
                    }
                }
            }

            if (isPaidActive) {
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(JhotpotDimens.SpaceXs)
                ) {
                    listOf("50", "100", "500", "1000").forEach { note ->
                        Surface(
                            modifier = Modifier
                                .heightIn(min = 28.dp)
                                .clip(JhotpotShapes.Input)
                                .clickable { onQuickCash(note) }
                                .testTag("quick_cash_$note"),
                            shape = JhotpotShapes.Input,
                            color = colors.secondarySurface,
                            border = BorderStroke(JhotpotDimens.BorderWidth, colors.cardBorder)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = JhotpotDimens.SpaceSm, vertical = JhotpotDimens.SpaceXs)
                            ) {
                                Text(
                                    text = "৳$note",
                                    color = colors.primaryText,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    if (hasItems && totalBill > BigDecimal.ZERO) {
                        val exactRaw = HisabCalculator.normalizeDisplayNumber(totalBill.toPlainString())
                        Surface(
                            modifier = Modifier
                                .heightIn(min = 28.dp)
                                .clip(JhotpotShapes.Input)
                                .clickable { onQuickCash(exactRaw) }
                                .testTag("quick_cash_exact"),
                            shape = JhotpotShapes.Input,
                            color = colors.selectedSurface,
                            border = BorderStroke(JhotpotDimens.BorderWidth, colors.primaryAccent)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = JhotpotDimens.SpaceSm, vertical = JhotpotDimens.SpaceXs)
                            ) {
                                Text(
                                    text = stringResource(R.string.exact_amount),
                                    color = colors.highlightText,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
