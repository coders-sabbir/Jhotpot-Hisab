package com.cavelen.jhotpothisab.ui.history

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cavelen.jhotpothisab.R
import com.cavelen.jhotpothisab.domain.history.DateRangeUtils
import com.cavelen.jhotpothisab.ui.theme.JhotpotDimens
import com.cavelen.jhotpothisab.ui.theme.JhotpotShapes
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailyDatePickerDialog(
    initialDate: LocalDate,
    palette: SalesHistoryPalette,
    onSelectDate: (LocalDate) -> Unit,
    onDismiss: () -> Unit
) {
    val initialUtcMillis = remember(initialDate) {
        initialDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    }
    val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialUtcMillis)

    DatePickerDialog(
        onDismissRequest = onDismiss,
        shape = JhotpotShapes.LargeCard,
        confirmButton = {
            TextButton(
                onClick = {
                    val millis = pickerState.selectedDateMillis
                    if (millis != null) {
                        val picked = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                        onSelectDate(picked)
                    }
                    onDismiss()
                }
            ) {
                Text(stringResource(R.string.confirm), color = palette.highlightGreen, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel), color = palette.secondaryText)
            }
        },
        colors = DatePickerDefaults.colors(containerColor = palette.cardBackground)
    ) {
        DatePicker(
            state = pickerState,
            colors = DatePickerDefaults.colors(
                containerColor = palette.cardBackground,
                titleContentColor = palette.primaryText,
                headlineContentColor = palette.primaryText,
                weekdayContentColor = palette.secondaryText,
                dayContentColor = palette.primaryText,
                selectedDayContainerColor = palette.primaryEmerald,
                selectedDayContentColor = palette.onPrimary,
                todayContentColor = palette.highlightGreen,
                todayDateBorderColor = palette.primaryEmerald
            )
        )
    }
}

@Composable
fun WeeklyPickerDialog(
    selectedAnchorDate: LocalDate,
    todayDate: LocalDate,
    locale: Locale,
    palette: SalesHistoryPalette,
    onSelectWeek: (LocalDate) -> Unit,
    onDismiss: () -> Unit
) {
    val selectedWeekStart = remember(selectedAnchorDate) {
        DateRangeUtils.weekStartFor(selectedAnchorDate)
    }
    var browsingMonth by remember(selectedAnchorDate) {
        mutableStateOf(YearMonth.from(selectedWeekStart))
    }
    val weeks = remember(browsingMonth, todayDate, locale) {
        DateRangeUtils.weeksInMonth(browsingMonth, todayDate, locale)
    }
    val monthHeader = remember(browsingMonth, locale) {
        DateRangeUtils.formatMonthYear(browsingMonth.atDay(1), locale)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = JhotpotShapes.LargeCard,
        containerColor = palette.cardBackground,
        title = {
            Text(
                text = stringResource(R.string.select_week_title),
                color = palette.primaryText,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(JhotpotDimens.SpaceSm)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .sizeIn(minWidth = JhotpotDimens.MinTouchTarget, minHeight = JhotpotDimens.MinTouchTarget)
                            .clip(JhotpotShapes.Input)
                            .clickable(role = Role.Button) {
                                browsingMonth = browsingMonth.minusMonths(1)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = stringResource(R.string.previous_month),
                            tint = palette.primaryText
                        )
                    }
                    Text(
                        text = monthHeader,
                        color = palette.primaryText,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Box(
                        modifier = Modifier
                            .sizeIn(minWidth = JhotpotDimens.MinTouchTarget, minHeight = JhotpotDimens.MinTouchTarget)
                            .clip(JhotpotShapes.Input)
                            .clickable(role = Role.Button) {
                                browsingMonth = browsingMonth.plusMonths(1)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = stringResource(R.string.next_month),
                            tint = palette.primaryText
                        )
                    }
                }

                weeks.forEach { option ->
                    val isSelected = option.weekStartDate == selectedWeekStart
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(JhotpotShapes.Input)
                            .clickable(role = Role.RadioButton) {
                                onSelectWeek(option.weekStartDate)
                                onDismiss()
                            },
                        shape = JhotpotShapes.Input,
                        color = if (isSelected) palette.selectedTabBg else palette.secondarySurface,
                        border = BorderStroke(
                            if (isSelected) JhotpotDimens.FocusBorderWidth else JhotpotDimens.BorderWidth,
                            if (isSelected) palette.primaryEmerald else palette.border
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = option.label,
                                color = palette.primaryText,
                                fontSize = 13.5.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = palette.highlightGreen,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else if (option.isCurrentWeek) {
                                Text(
                                    text = stringResource(R.string.this_week),
                                    color = palette.highlightGreen,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSelectWeek(todayDate)
                    onDismiss()
                }
            ) {
                Text(stringResource(R.string.this_week), color = palette.highlightGreen, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel), color = palette.secondaryText)
            }
        }
    )
}

@Composable
fun MonthlyPickerDialog(
    selectedAnchorDate: LocalDate,
    todayDate: LocalDate,
    locale: Locale,
    palette: SalesHistoryPalette,
    onSelectMonth: (YearMonth) -> Unit,
    onDismiss: () -> Unit
) {
    var pickedYear by remember(selectedAnchorDate) { mutableIntStateOf(selectedAnchorDate.year) }
    val selectedMonth = YearMonth.from(selectedAnchorDate)
    val months = remember(locale) { DateRangeUtils.monthsForYear(locale) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = JhotpotShapes.LargeCard,
        containerColor = palette.cardBackground,
        title = {
            Text(
                text = stringResource(R.string.select_month_title),
                color = palette.primaryText,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .sizeIn(minWidth = JhotpotDimens.MinTouchTarget, minHeight = JhotpotDimens.MinTouchTarget)
                            .clip(JhotpotShapes.Input)
                            .clickable(role = Role.Button) { pickedYear -= 1 },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = stringResource(R.string.previous_month),
                            tint = palette.primaryText
                        )
                    }
                    Text(
                        text = DateRangeUtils.formatYear(pickedYear, locale),
                        color = palette.primaryText,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Box(
                        modifier = Modifier
                            .sizeIn(minWidth = JhotpotDimens.MinTouchTarget, minHeight = JhotpotDimens.MinTouchTarget)
                            .clip(JhotpotShapes.Input)
                            .clickable(role = Role.Button) { pickedYear += 1 },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = stringResource(R.string.next_month),
                            tint = palette.primaryText
                        )
                    }
                }

                months.chunked(3).forEach { rowMonths ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(JhotpotDimens.SpaceSm)
                    ) {
                        rowMonths.forEach { monthOpt ->
                            val candidate = YearMonth.of(pickedYear, monthOpt.monthNumber)
                            val isSelected = candidate == selectedMonth
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = JhotpotDimens.MinTouchTarget)
                                    .clip(JhotpotShapes.Input)
                                    .clickable(role = Role.Button) {
                                        onSelectMonth(candidate)
                                        onDismiss()
                                    }
                                    .testTag("month_option_${pickedYear}_${monthOpt.monthNumber}"),
                                shape = JhotpotShapes.Input,
                                color = if (isSelected) palette.selectedTabBg else palette.secondarySurface,
                                border = BorderStroke(
                                    if (isSelected) JhotpotDimens.FocusBorderWidth else JhotpotDimens.BorderWidth,
                                    if (isSelected) palette.primaryEmerald else palette.border
                                )
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = monthOpt.label,
                                        color = if (isSelected) palette.highlightGreen else palette.primaryText,
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSelectMonth(YearMonth.from(todayDate))
                    onDismiss()
                }
            ) {
                Text(stringResource(R.string.this_month), color = palette.highlightGreen, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel), color = palette.secondaryText)
            }
        }
    )
}
