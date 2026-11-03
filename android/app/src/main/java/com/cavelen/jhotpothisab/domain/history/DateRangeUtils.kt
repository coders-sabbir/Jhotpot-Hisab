package com.cavelen.jhotpothisab.domain.history

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale

data class MonthOption(
    val monthNumber: Int,
    val label: String
)

data class WeekOption(
    val weekStartDate: LocalDate,
    val label: String,
    val isCurrentWeek: Boolean
)

object DateRangeUtils {

    fun normalizeAnchor(period: SalesReportPeriod, date: LocalDate): LocalDate {
        return when (period) {
            SalesReportPeriod.DAILY -> date
            SalesReportPeriod.WEEKLY -> weekStartFor(date)
            SalesReportPeriod.MONTHLY -> date.withDayOfMonth(1)
        }
    }

    fun weekStartFor(date: LocalDate): LocalDate {
        return date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    }

    fun weekEndInclusiveFor(date: LocalDate): LocalDate {
        return weekStartFor(date).plusDays(6)
    }

    fun computeDateRange(
        period: SalesReportPeriod,
        anchorDate: LocalDate,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): DateRange {
        val startDate = normalizeAnchor(period, anchorDate)
        val endDateExclusive = when (period) {
            SalesReportPeriod.DAILY -> startDate.plusDays(1)
            SalesReportPeriod.WEEKLY -> startDate.plusWeeks(1)
            SalesReportPeriod.MONTHLY -> startDate.plusMonths(1)
        }
        val startMillis = startDate.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val endMillis = endDateExclusive.atStartOfDay(zoneId).toInstant().toEpochMilli()
        return DateRange(startEpochMillis = startMillis, endEpochMillis = endMillis)
    }

    fun shiftAnchor(
        period: SalesReportPeriod,
        anchorDate: LocalDate,
        delta: Int
    ): LocalDate {
        val normalized = normalizeAnchor(period, anchorDate)
        val offset = delta.toLong()
        return when (period) {
            SalesReportPeriod.DAILY -> normalized.plusDays(offset)
            SalesReportPeriod.WEEKLY -> normalized.plusWeeks(offset)
            SalesReportPeriod.MONTHLY -> normalized.plusMonths(offset)
        }
    }

    fun weeksInMonth(
        yearMonth: YearMonth,
        today: LocalDate,
        locale: Locale
    ): List<WeekOption> {
        val currentWeekStart = weekStartFor(today)
        val firstOfMonth = yearMonth.atDay(1)
        val lastOfMonth = yearMonth.atEndOfMonth()
        var cursor = weekStartFor(firstOfMonth)
        val options = mutableListOf<WeekOption>()
        while (!cursor.isAfter(lastOfMonth)) {
            options.add(
                WeekOption(
                    weekStartDate = cursor,
                    label = formatWeekRange(cursor, locale),
                    isCurrentWeek = cursor == currentWeekStart
                )
            )
            cursor = cursor.plusWeeks(1)
        }
        return options
    }

    fun monthsForYear(locale: Locale): List<MonthOption> {
        val isBangla = locale.language.equals("bn", ignoreCase = true)
        return (1..12).map { month ->
            val label = if (isBangla) {
                BANGLA_MONTHS_FULL[month - 1]
            } else {
                YearMonth.of(2026, month)
                    .format(DateTimeFormatter.ofPattern("MMM", Locale.ENGLISH))
            }
            MonthOption(monthNumber = month, label = label)
        }
    }

    fun formatPeriodLabel(
        period: SalesReportPeriod,
        anchorDate: LocalDate,
        today: LocalDate,
        todaySuffix: String,
        locale: Locale
    ): String {
        return when (period) {
            SalesReportPeriod.DAILY -> {
                val base = formatSingleDate(anchorDate, locale, shortMonth = false)
                if (anchorDate == today) "$base ($todaySuffix)" else base
            }
            SalesReportPeriod.WEEKLY -> formatWeekRange(anchorDate, locale)
            SalesReportPeriod.MONTHLY -> formatMonthYear(anchorDate, locale)
        }
    }

    fun formatSingleDate(
        date: LocalDate,
        locale: Locale,
        shortMonth: Boolean = true
    ): String {
        val isBangla = locale.language.equals("bn", ignoreCase = true)
        return if (isBangla) {
            val day = toBanglaDigits(date.dayOfMonth.toString())
            val month = if (shortMonth) BANGLA_MONTHS_SHORT[date.monthValue - 1] else BANGLA_MONTHS_FULL[date.monthValue - 1]
            val year = toBanglaDigits(date.year.toString())
            "$day $month, $year"
        } else {
            val pattern = if (shortMonth) "d MMM, yyyy" else "d MMMM, yyyy"
            date.format(DateTimeFormatter.ofPattern(pattern, Locale.ENGLISH))
        }
    }

    fun formatWeekRange(anchorDate: LocalDate, locale: Locale): String {
        val start = weekStartFor(anchorDate)
        val end = start.plusDays(6)
        val isBangla = locale.language.equals("bn", ignoreCase = true)

        return if (start.year == end.year && start.month == end.month) {
            if (isBangla) {
                val sDay = toBanglaDigits(start.dayOfMonth.toString())
                val eDay = toBanglaDigits(end.dayOfMonth.toString())
                val month = BANGLA_MONTHS_FULL[start.monthValue - 1]
                val year = toBanglaDigits(start.year.toString())
                "$sDay–$eDay $month, $year"
            } else {
                val month = start.format(DateTimeFormatter.ofPattern("MMM", Locale.ENGLISH))
                "${start.dayOfMonth}–${end.dayOfMonth} $month, ${start.year}"
            }
        } else if (start.year == end.year) {
            if (isBangla) {
                val s = "${toBanglaDigits(start.dayOfMonth.toString())} ${BANGLA_MONTHS_SHORT[start.monthValue - 1]}"
                val e = "${toBanglaDigits(end.dayOfMonth.toString())} ${BANGLA_MONTHS_SHORT[end.monthValue - 1]}"
                "$s – $e, ${toBanglaDigits(end.year.toString())}"
            } else {
                val s = start.format(DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH))
                val e = end.format(DateTimeFormatter.ofPattern("d MMM, yyyy", Locale.ENGLISH))
                "$s – $e"
            }
        } else {
            "${formatSingleDate(start, locale, shortMonth = true)} – ${formatSingleDate(end, locale, shortMonth = true)}"
        }
    }

    fun formatMonthYear(anchorDate: LocalDate, locale: Locale): String {
        val isBangla = locale.language.equals("bn", ignoreCase = true)
        return if (isBangla) {
            val month = BANGLA_MONTHS_FULL[anchorDate.monthValue - 1]
            val year = toBanglaDigits(anchorDate.year.toString())
            "$month $year"
        } else {
            anchorDate.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH))
        }
    }

    fun formatYear(year: Int, locale: Locale): String {
        return if (locale.language.equals("bn", ignoreCase = true)) {
            toBanglaDigits(year.toString())
        } else {
            year.toString()
        }
    }

    fun formatCount(value: Int, locale: Locale): String = formatCount(value.toLong(), locale)

    fun formatCount(value: Long, locale: Locale): String {
        val raw = value.toString()
        return if (locale.language.equals("bn", ignoreCase = true)) toBanglaDigits(raw) else raw
    }

    fun formatCurrencyForLocale(formattedUsdStyle: String, locale: Locale): String {
        return if (locale.language.equals("bn", ignoreCase = true)) {
            toBanglaDigits(formattedUsdStyle)
        } else {
            formattedUsdStyle
        }
    }

    fun toBanglaDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            sb.append(
                when (ch) {
                    '0' -> '০'
                    '1' -> '১'
                    '2' -> '২'
                    '3' -> '৩'
                    '4' -> '৪'
                    '5' -> '৫'
                    '6' -> '৬'
                    '7' -> '৭'
                    '8' -> '৮'
                    '9' -> '৯'
                    else -> ch
                }
            )
        }
        return sb.toString()
    }

    private val BANGLA_MONTHS_FULL = listOf(
        "জানুয়ারি",
        "ফেব্রুয়ারি",
        "মার্চ",
        "এপ্রিল",
        "মে",
        "জুন",
        "জুলাই",
        "আগস্ট",
        "সেপ্টেম্বর",
        "অক্টোবর",
        "নভেম্বর",
        "ডিসেম্বর"
    )

    private val BANGLA_MONTHS_SHORT = listOf(
        "জানু",
        "ফেব্রু",
        "মার্চ",
        "এপ্রি",
        "মে",
        "জুন",
        "জুলা",
        "আগ",
        "সেপ্টে",
        "অক্টো",
        "নভে",
        "ডিসে"
    )
}
