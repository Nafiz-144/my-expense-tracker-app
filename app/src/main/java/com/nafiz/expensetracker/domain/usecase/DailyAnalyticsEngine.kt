package com.nafiz.expensetracker.domain.usecase

import com.nafiz.expensetracker.core.database.CategorySpendAggregateRow
import com.nafiz.expensetracker.core.database.DailyTotalRow
import com.nafiz.expensetracker.domain.model.CategoryAnalyticsItem
import com.nafiz.expensetracker.domain.model.CategoryComparisonItem
import com.nafiz.expensetracker.domain.model.ComparisonDirection
import com.nafiz.expensetracker.domain.model.DailyFinancialTotal
import com.nafiz.expensetracker.domain.model.DailyRangeAnalytics
import com.nafiz.expensetracker.domain.model.TransactionType
import com.nafiz.expensetracker.domain.model.TransactionWithCategory
import com.nafiz.expensetracker.domain.model.YesterdayVsTodayComparison
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.abs

/**
 * Pure offline analytics calculator for daily aggregations, period comparisons,
 * yesterday-vs-today analysis, and category-level metrics.
 * All monetary math uses integer poisha (Long).
 */
object DailyAnalyticsEngine {

    fun buildDailyRangeAnalytics(
        startDate: String,
        endDate: String,
        rows: List<DailyTotalRow>
    ): DailyRangeAnalytics {
        val start = LocalDate.parse(startDate)
        val end = LocalDate.parse(endDate)
        val totalDaysInRange = (ChronoUnit.DAYS.between(start, end) + 1L).coerceAtLeast(1L)

        val groupedByDate = rows.groupBy { it.transactionDate }
        val days = mutableListOf<DailyFinancialTotal>()
        var cursor = start
        while (!cursor.isAfter(end)) {
            val key = cursor.toString()
            val dayRows = groupedByDate[key].orEmpty()
            var expense = 0L
            var income = 0L
            var expenseCount = 0
            var incomeCount = 0
            dayRows.forEach { row ->
                if (row.type == TransactionType.EXPENSE.value) {
                    expense += row.totalPaisa
                    expenseCount += row.txCount
                } else if (row.type == TransactionType.INCOME.value) {
                    income += row.totalPaisa
                    incomeCount += row.txCount
                }
            }
            days += DailyFinancialTotal(
                date = key,
                expensePaisa = expense,
                incomePaisa = income,
                netBalancePaisa = income - expense,
                expenseCount = expenseCount,
                incomeCount = incomeCount
            )
            cursor = cursor.plusDays(1)
        }

        val totalExpense = days.sumOf { it.expensePaisa }
        val totalIncome = days.sumOf { it.incomePaisa }
        val totalTransactions = days.sumOf { it.totalTransactionCount }
        val activeExpenseDays = days.filter { it.expensePaisa > 0L }

        val highestDay = activeExpenseDays.maxByOrNull { it.expensePaisa }
        val lowestDay = activeExpenseDays.minByOrNull { it.expensePaisa }
        val avgDailyExpense = totalExpense / totalDaysInRange

        return DailyRangeAnalytics(
            startDate = startDate,
            endDate = endDate,
            days = days,
            totalExpensePaisa = totalExpense,
            totalIncomePaisa = totalIncome,
            netBalancePaisa = totalIncome - totalExpense,
            totalTransactions = totalTransactions,
            averageDailyExpensePaisa = avgDailyExpense,
            highestSpendingDay = highestDay,
            lowestSpendingDay = lowestDay
        )
    }

    fun buildYesterdayVsTodayComparison(
        todayDate: String,
        yesterdayDate: String,
        twoDayTransactions: List<TransactionWithCategory>
    ): YesterdayVsTodayComparison {
        val todayExpenses = twoDayTransactions.filter {
            it.type == TransactionType.EXPENSE && it.transactionDate == todayDate
        }
        val yesterdayExpenses = twoDayTransactions.filter {
            it.type == TransactionType.EXPENSE && it.transactionDate == yesterdayDate
        }

        val todayTotal = todayExpenses.sumOf { it.amountPaisa }
        val yesterdayTotal = yesterdayExpenses.sumOf { it.amountPaisa }
        val diff = todayTotal - yesterdayTotal

        val pctChange = calculatePercentageChange(current = todayTotal, previous = yesterdayTotal)
        val direction = when {
            diff > 0L -> ComparisonDirection.INCREASED
            diff < 0L -> ComparisonDirection.DECREASED
            else -> ComparisonDirection.UNCHANGED
        }

        val todayByCat = todayExpenses.groupBy { it.categoryId }
        val yesterdayByCat = yesterdayExpenses.groupBy { it.categoryId }
        val allCategoryIds = (todayByCat.keys + yesterdayByCat.keys).distinct()

        val categoryChanges = allCategoryIds.map { catId ->
            val tList = todayByCat[catId].orEmpty()
            val yList = yesterdayByCat[catId].orEmpty()
            val sample = tList.firstOrNull() ?: yList.first()
            val tSum = tList.sumOf { it.amountPaisa }
            val ySum = yList.sumOf { it.amountPaisa }
            CategoryComparisonItem(
                categoryId = catId,
                categoryName = sample.categoryName,
                categoryIcon = sample.categoryIcon,
                colorHex = sample.categoryColorHex ?: "#0F9D76",
                todayPaisa = tSum,
                yesterdayPaisa = ySum,
                differencePaisa = tSum - ySum,
                percentageChange = calculatePercentageChange(tSum, ySum)
            )
        }.sortedByDescending { abs(it.differencePaisa) }

        val topDrivers = if (diff > 0L) {
            todayExpenses.sortedByDescending { it.amountPaisa }.take(3)
        } else {
            emptyList()
        }

        return YesterdayVsTodayComparison(
            todayDate = todayDate,
            yesterdayDate = yesterdayDate,
            todayExpensePaisa = todayTotal,
            yesterdayExpensePaisa = yesterdayTotal,
            differencePaisa = diff,
            percentageChange = pctChange,
            direction = direction,
            categoryChanges = categoryChanges,
            topDriverTransactions = topDrivers
        )
    }

    fun buildCategoryAnalytics(
        currentRows: List<CategorySpendAggregateRow>,
        previousRows: List<CategorySpendAggregateRow>,
        periodDaysCount: Long
    ): List<CategoryAnalyticsItem> {
        val totalCurrent = currentRows.sumOf { it.totalPaisa }.coerceAtLeast(1L)
        val previousMap = previousRows.associateBy { it.categoryId }
        val safeDays = periodDaysCount.coerceAtLeast(1L)

        return currentRows.map { row ->
            val prevTotal = previousMap[row.categoryId]?.totalPaisa ?: 0L
            val txCount = row.txCount.coerceAtLeast(1)
            val pctOfTotal = ((row.totalPaisa * 100L) / totalCurrent).toInt()
            val avgTx = row.totalPaisa / txCount
            val avgDaily = row.totalPaisa / safeDays
            val changePaisa = row.totalPaisa - prevTotal
            val changePct = calculatePercentageChange(current = row.totalPaisa, previous = prevTotal)

            CategoryAnalyticsItem(
                categoryId = row.categoryId,
                categoryName = row.categoryName,
                categoryIcon = row.categoryIcon,
                colorHex = row.categoryColorHex ?: "#1E98E6",
                totalPaisa = row.totalPaisa,
                previousPeriodPaisa = prevTotal,
                percentageOfTotal = pctOfTotal,
                transactionCount = row.txCount,
                averageTransactionPaisa = avgTx,
                averageDailyPaisa = avgDaily,
                highestTransactionPaisa = row.maxPaisa,
                lowestTransactionPaisa = row.minPaisa,
                changeVsPreviousPaisa = changePaisa,
                changePercentage = changePct
            )
        }
    }

    /**
     * Integer percentage change rounded to nearest whole percent.
     * Returns null when previous is 0 and current > 0 (undefined % increase),
     * avoiding division-by-zero errors.
     */
    fun calculatePercentageChange(current: Long, previous: Long): Int? {
        if (previous == 0L) {
            return if (current == 0L) 0 else null
        }
        val diff = current - previous
        // Round half away from zero using integer arithmetic
        val scaled = diff * 100L
        return if (scaled >= 0L) {
            ((scaled + previous / 2L) / previous).toInt()
        } else {
            ((scaled - previous / 2L) / previous).toInt()
        }
    }
}
