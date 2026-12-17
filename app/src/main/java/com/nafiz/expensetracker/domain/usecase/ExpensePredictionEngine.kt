package com.nafiz.expensetracker.domain.usecase

import com.nafiz.expensetracker.core.database.DailyTotalRow
import com.nafiz.expensetracker.domain.model.ExpensePrediction
import com.nafiz.expensetracker.domain.model.PredictionConfidence
import com.nafiz.expensetracker.domain.model.TransactionType
import java.time.LocalDate
import kotlin.math.abs

/**
 * Lightweight, 100% offline statistical expense prediction engine.
 * Estimates tomorrow's spending using integer poisha arithmetic:
 * - Previous 7 days of spending
 * - Previous 30 days of spending
 * - Same-weekday historical spending
 * - Recent 7d vs prior 7d trend adjustment
 * - Outlier dampening for unusual one-time expenses
 * - Missing day awareness (missing records are not blindly treated as zero spending)
 */
object ExpensePredictionEngine {

    private const val MIN_ACTIVE_DAYS_REQUIRED = 3

    fun predictTomorrowExpense(
        referenceToday: LocalDate,
        historicalRows: List<DailyTotalRow>
    ): ExpensePrediction {
        val tomorrow = referenceToday.plusDays(1)
        val windowStart = referenceToday.minusDays(29) // 30-day window inclusive of referenceToday
        val recent7Start = referenceToday.minusDays(6)
        val prior7Start = referenceToday.minusDays(13)
        val prior7End = referenceToday.minusDays(7)

        // Aggregate daily expense totals within the 30-day window
        val dailyExpenseMap = mutableMapOf<LocalDate, Long>()
        historicalRows.forEach { row ->
            if (row.type == TransactionType.EXPENSE.value) {
                val date = runCatching { LocalDate.parse(row.transactionDate) }.getOrNull() ?: return@forEach
                if (!date.isBefore(windowStart) && !date.isAfter(referenceToday)) {
                    dailyExpenseMap[date] = (dailyExpenseMap[date] ?: 0L) + row.totalPaisa
                }
            }
        }

        val activeEntries = dailyExpenseMap.entries
            .filter { it.value > 0L }
            .sortedBy { it.key }

        val activeDaysCount = activeEntries.size
        if (activeDaysCount < MIN_ACTIVE_DAYS_REQUIRED) {
            return ExpensePrediction(
                targetDate = tomorrow.toString(),
                isSufficient = false,
                estimatedPaisa = 0L,
                minRangePaisa = 0L,
                maxRangePaisa = 0L,
                confidence = PredictionConfidence.INSUFFICIENT,
                activeDaysIn30d = activeDaysCount,
                recent7dAvgPaisa = 0L,
                baseline30dAvgPaisa = 0L,
                weekdayAvgPaisa = null,
                outlierDaysDampened = 0,
                explanation = "Need at least $MIN_ACTIVE_DAYS_REQUIRED days of recorded expenses in the last 30 days (currently $activeDaysCount)."
            )
        }

        // Outlier detection using median on active spending days
        val sortedAmounts = activeEntries.map { it.value }.sorted()
        val median = sortedAmounts[sortedAmounts.size / 2]
        val outlierThreshold = if (activeDaysCount >= 5 && median > 0L) {
            (median * 5L) / 2L // 2.5x median
        } else {
            Long.MAX_VALUE
        }

        var outlierCount = 0
        val dampenedByDate = activeEntries.associate { (date, amount) ->
            if (amount > outlierThreshold) {
                outlierCount++
                // Dampen spike down to threshold instead of discarding the day completely
                date to outlierThreshold
            } else {
                date to amount
            }
        }

        val baseline30dAvg = dampenedByDate.values.sum() / activeDaysCount

        // Recent 7 days (among active tracked days in last 7d; fallback to baseline if none)
        val recent7Values = dampenedByDate.filterKeys { !it.isBefore(recent7Start) }.values
        val recent7dAvg = if (recent7Values.isNotEmpty()) {
            recent7Values.sum() / recent7Values.size
        } else {
            baseline30dAvg
        }

        // Prior 7 days for gentle trend signal
        val prior7Values = dampenedByDate.filterKeys { !it.isBefore(prior7Start) && !it.isAfter(prior7End) }.values
        val prior7dAvg = if (prior7Values.isNotEmpty()) {
            prior7Values.sum() / prior7Values.size
        } else {
            baseline30dAvg
        }

        // Same-weekday historical average
        val targetWeekday = tomorrow.dayOfWeek
        val weekdayValues = dampenedByDate.filterKeys { it.dayOfWeek == targetWeekday }.values
        val weekdayAvg = if (weekdayValues.isNotEmpty()) {
            weekdayValues.sum() / weekdayValues.size
        } else {
            null
        }

        // Weighted blend (45% recent 7d, 30% 30d baseline, 25% same-weekday or baseline)
        val weekdayComponent = weekdayAvg ?: baseline30dAvg
        val baseEstimate = (recent7dAvg * 45L + baseline30dAvg * 30L + weekdayComponent * 25L) / 100L

        // Gentle trend adjustment (20% of delta between recent 7d and prior 7d, clamped to ±25% of baseEstimate)
        val rawTrendDelta = if (recent7Values.isNotEmpty() && prior7Values.isNotEmpty()) {
            (recent7dAvg - prior7dAvg) / 5L
        } else {
            0L
        }
        val maxTrendShift = baseEstimate / 4L
        val clampedTrend = rawTrendDelta.coerceIn(-maxTrendShift, maxTrendShift)
        val estimated = (baseEstimate + clampedTrend).coerceAtLeast(0L)

        // Prediction range using Mean Absolute Deviation (MAD) around active dampened days
        val meanAbsDev = dampenedByDate.values
            .map { abs(it - baseline30dAvg) }
            .sum() / activeDaysCount
        val spread = meanAbsDev.coerceAtLeast(estimated / 5L) // at least ±20% band
        val minRange = (estimated - spread).coerceAtLeast(0L)
        val maxRange = estimated + spread

        val confidence = when {
            activeDaysCount >= 15 && recent7Values.size >= 3 -> PredictionConfidence.HIGH
            activeDaysCount >= 7 -> PredictionConfidence.MEDIUM
            else -> PredictionConfidence.LOW
        }

        val explanation = buildString {
            append("Based on $activeDaysCount active spending day(s) in the last 30 days")
            if (recent7Values.isNotEmpty()) {
                append(", ${recent7Values.size} day(s) in the last 7 days")
            }
            if (weekdayValues.isNotEmpty()) {
                append(", and ${weekdayValues.size} ${targetWeekday.name.lowercase().replaceFirstChar { it.uppercase() }} record(s)")
            }
            if (outlierCount > 0) {
                append(" ($outlierCount unusual spike(s) dampened)")
            }
            append(". Unrecorded days are not assumed zero.")
        }

        return ExpensePrediction(
            targetDate = tomorrow.toString(),
            isSufficient = true,
            estimatedPaisa = estimated,
            minRangePaisa = minRange,
            maxRangePaisa = maxRange,
            confidence = confidence,
            activeDaysIn30d = activeDaysCount,
            recent7dAvgPaisa = recent7dAvg,
            baseline30dAvgPaisa = baseline30dAvg,
            weekdayAvgPaisa = weekdayAvg,
            outlierDaysDampened = outlierCount,
            explanation = explanation
        )
    }
}
