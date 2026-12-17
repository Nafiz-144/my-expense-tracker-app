package com.nafiz.expensetracker.domain.usecase

import com.nafiz.expensetracker.core.common.DateUtils
import com.nafiz.expensetracker.domain.model.CategoryBreakdownItem
import com.nafiz.expensetracker.domain.model.DailySpendingPoint
import com.nafiz.expensetracker.domain.model.MonthlyReportData
import com.nafiz.expensetracker.domain.model.MonthlyTrendPoint
import com.nafiz.expensetracker.domain.model.PaymentMethod
import com.nafiz.expensetracker.domain.model.PaymentMethodBreakdownItem
import com.nafiz.expensetracker.domain.model.TransactionType
import com.nafiz.expensetracker.domain.model.TransactionWithCategory
import com.nafiz.expensetracker.domain.model.YearlyReportData
import javax.inject.Inject
import kotlin.math.roundToInt

class BuildReportsUseCase @Inject constructor() {

    fun buildMonthlyReport(
        month: String,
        allTransactions: List<TransactionWithCategory>
    ): MonthlyReportData {
        val monthTxs = allTransactions.filter { it.transactionDate.startsWith("$month-") }
        val daysInMonth = DateUtils.daysInMonth(month)

        var totalIncome = 0L
        var totalExpense = 0L
        val categoryMap = mutableMapOf<String, MutableCatAgg>()
        val paymentMap = mutableMapOf<PaymentMethod, MutablePayAgg>()
        val dailyMap = linkedMapOf<String, Long>().apply {
            for (day in 1..daysInMonth) {
                put("$month-${day.toString().padStart(2, '0')}", 0L)
            }
        }

        for (tx in monthTxs) {
            if (tx.type == TransactionType.INCOME) {
                totalIncome += tx.amountPaisa
            } else {
                totalExpense += tx.amountPaisa

                val cat = categoryMap.getOrPut(tx.categoryId) {
                    MutableCatAgg(tx.categoryId, tx.categoryName, tx.categoryIcon, tx.categoryColorHex)
                }
                cat.totalPaisa += tx.amountPaisa

                val pay = paymentMap.getOrPut(tx.paymentMethod) { MutablePayAgg() }
                pay.totalPaisa += tx.amountPaisa
                pay.count += 1

                if (dailyMap.containsKey(tx.transactionDate)) {
                    dailyMap[tx.transactionDate] = (dailyMap[tx.transactionDate] ?: 0L) + tx.amountPaisa
                }
            }
        }

        val categoryExpenses = categoryMap.values
            .sortedByDescending { it.totalPaisa }
            .mapIndexed { idx, agg ->
                CategoryBreakdownItem(
                    categoryId = agg.id,
                    categoryName = agg.name,
                    categoryIcon = agg.icon,
                    totalPaisa = agg.totalPaisa,
                    percentage = if (totalExpense > 0L) ((agg.totalPaisa.toDouble() / totalExpense) * 100.0).roundToInt() else 0,
                    colorHex = agg.colorHex ?: CHART_COLORS[idx % CHART_COLORS.size]
                )
            }

        val paymentBreakdown = paymentMap.entries
            .map { (method, agg) ->
                PaymentMethodBreakdownItem(
                    paymentMethod = method,
                    totalPaisa = agg.totalPaisa,
                    count = agg.count,
                    percentage = if (totalExpense > 0L) ((agg.totalPaisa.toDouble() / totalExpense) * 100.0).roundToInt() else 0
                )
            }
            .sortedByDescending { it.totalPaisa }

        val dailySpending = dailyMap.entries.map { (date, total) ->
            DailySpendingPoint(
                date = date,
                dayLabel = date.substring(8, 10).toInt().toString(),
                totalPaisa = total
            )
        }

        return MonthlyReportData(
            month = month,
            totalIncomePaisa = totalIncome,
            totalExpensePaisa = totalExpense,
            netCashFlowPaisa = totalIncome - totalExpense,
            categoryExpenses = categoryExpenses,
            paymentMethodBreakdown = paymentBreakdown,
            dailySpending = dailySpending
        )
    }

    fun buildYearlyReport(
        year: Int,
        allTransactions: List<TransactionWithCategory>
    ): YearlyReportData {
        val monthAgg = linkedMapOf<String, Pair<Long, Long>>().apply {
            for (m in 1..12) {
                put("$year-${m.toString().padStart(2, '0')}", 0L to 0L)
            }
        }

        var totalIncome = 0L
        var totalExpense = 0L

        for (tx in allTransactions) {
            if (!tx.transactionDate.startsWith("$year-")) continue
            val mKey = tx.transactionDate.substring(0, 7)
            val current = monthAgg[mKey] ?: continue
            if (tx.type == TransactionType.INCOME) {
                monthAgg[mKey] = (current.first + tx.amountPaisa) to current.second
                totalIncome += tx.amountPaisa
            } else {
                monthAgg[mKey] = current.first to (current.second + tx.amountPaisa)
                totalExpense += tx.amountPaisa
            }
        }

        val monthlyComparison = monthAgg.entries.map { (mKey, pair) ->
            MonthlyTrendPoint(
                month = mKey,
                label = DateUtils.formatShortMonthLabel(mKey),
                incomePaisa = pair.first,
                expensePaisa = pair.second,
                netPaisa = pair.first - pair.second
            )
        }

        val withSpending = monthlyComparison.filter { it.expensePaisa > 0L }

        return YearlyReportData(
            year = year,
            totalIncomePaisa = totalIncome,
            totalExpensePaisa = totalExpense,
            netCashFlowPaisa = totalIncome - totalExpense,
            monthlyComparison = monthlyComparison,
            highestSpendingMonth = withSpending.maxByOrNull { it.expensePaisa },
            lowestSpendingMonth = withSpending.minByOrNull { it.expensePaisa }
        )
    }

    private class MutableCatAgg(
        val id: String,
        val name: String,
        val icon: String,
        val colorHex: String?,
        var totalPaisa: Long = 0L
    )

    private class MutablePayAgg(
        var totalPaisa: Long = 0L,
        var count: Int = 0
    )
}
