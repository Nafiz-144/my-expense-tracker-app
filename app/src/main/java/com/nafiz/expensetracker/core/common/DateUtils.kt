package com.nafiz.expensetracker.core.common

import com.nafiz.expensetracker.domain.model.DateFormatPreference
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale

object DateUtils {
    val bangladeshZone: ZoneId = ZoneId.of(Constants.BANGLADESH_TIMEZONE_ID)
    private val isoDateFormatter: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE
    private val monthFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM", Locale.US)
    private val monthLabelFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.US)
    private val shortMonthFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM", Locale.US)

    fun getTodayBangladeshDate(clock: Clock = Clock.system(bangladeshZone)): String {
        return LocalDate.now(clock).format(isoDateFormatter)
    }

    fun getCurrentBangladeshMonth(clock: Clock = Clock.system(bangladeshZone)): String {
        return YearMonth.now(clock).format(monthFormatter)
    }

    fun getNowIsoTimestamp(clock: Clock = Clock.systemUTC()): String {
        return Instant.now(clock).toString()
    }

    fun isValidIsoDate(value: String): Boolean {
        if (!Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(value)) return false
        return try {
            LocalDate.parse(value, isoDateFormatter).format(isoDateFormatter) == value
        } catch (_: DateTimeParseException) {
            false
        }
    }

    fun isValidMonthKey(value: String): Boolean {
        if (!Regex("^\\d{4}-\\d{2}$").matches(value)) return false
        return try {
            YearMonth.parse(value, monthFormatter).format(monthFormatter) == value
        } catch (_: DateTimeParseException) {
            false
        }
    }

    fun formatDisplayDate(
        isoDate: String,
        preference: DateFormatPreference = DateFormatPreference.DD_MMM_YYYY
    ): String {
        if (!isValidIsoDate(isoDate)) return isoDate
        val date = LocalDate.parse(isoDate, isoDateFormatter)
        return date.format(DateTimeFormatter.ofPattern(preference.pattern, Locale.US))
    }

    fun formatMonthLabel(monthKey: String): String {
        if (!isValidMonthKey(monthKey)) return monthKey
        return YearMonth.parse(monthKey, monthFormatter).format(monthLabelFormatter)
    }

    fun formatShortMonthLabel(monthKey: String): String {
        if (!isValidMonthKey(monthKey)) return monthKey
        return YearMonth.parse(monthKey, monthFormatter).format(shortMonthFormatter)
    }

    fun shiftMonth(monthKey: String, deltaMonths: Long): String {
        val ym = YearMonth.parse(monthKey, monthFormatter)
        return ym.plusMonths(deltaMonths).format(monthFormatter)
    }

    fun daysInMonth(monthKey: String): Int {
        return YearMonth.parse(monthKey, monthFormatter).lengthOfMonth()
    }

    fun getRecentMonthKeys(endMonthKey: String, count: Int): List<String> {
        return (count - 1 downTo 0).map { offset ->
            shiftMonth(endMonthKey, -offset.toLong())
        }
    }
}
