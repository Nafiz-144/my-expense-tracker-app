package com.nafiz.expensetracker.domain.usecase

import com.nafiz.expensetracker.core.common.DateUtils
import com.nafiz.expensetracker.domain.model.BudgetStatus
import com.nafiz.expensetracker.domain.model.CategoryBreakdownItem
import com.nafiz.expensetracker.domain.model.DashboardSummary
import com.nafiz.expensetracker.domain.model.MonthlyTrendPoint
import com.nafiz.expensetracker.domain.model.TransactionType
import com.nafiz.expensetracker.domain.model.TransactionWithCategory
import javax.inject.Inject
import kotlin.math.roundToInt

val CHART_COLORS = listOf(
    "#229ED9", "#16A085", "#E76F51", "#8B6FC0", "#E9A23B",
    "#64748B", "#38BDF8", "#2AA198", "#F4A261", "#A78BFA",
    "#F59E0B", "#94A3B8", "#0EA5E9"
)

class BuildDashboardSummaryUseCase @Inject constructor() {

    operator fun invoke(
        month: String,
        allTransactions: List<TransactionWithCategory>,
        budgets: List<BudgetStatus>,
        totalMonthlyLimitPaisa: Long?
    ): DashboardSummary {
        val monthTxs = allTransactions.filter { it.transactionDate.startsWith("$month-") }

        var totalIncomePaisa = 0L
        var totalExpensePaisa = 0L
        val categoryTotals = mutableMapOf<String, MutableCategoryAgg>()

        for (tx in monthTxs) {
            if (tx.type == TransactionType.INCOME) {
                totalIncomePaisa += tx.amountPaisa
            } else {
                totalExpensePaisa += tx.amountPaisa
                val existing = categoryTotals[tx.categoryId]
                if (existing != null) {
                    existing.totalPaisa += tx.amountPaisa
                } else {
                    categoryTotals[tx.categoryId] = MutableCategoryAgg(
                        categoryId = tx.categoryId,
                        categoryName = tx.categoryName,
                        categoryIcon = tx.categoryIcon,
                        categoryColorHex = tx.categoryColorHex,
                        totalPaisa = tx.amountPaisa
                    )
                }
            }
        }

        val categoryBreakdown = categoryTotals.values
            .sortedByDescending { it.totalPaisa }
            .mapIndexed { idx, agg ->
                val pct = if (totalExpensePaisa > 0L) {
                    ((agg.totalPaisa.toDouble() / totalExpensePaisa.toDouble()) * 100.0).roundToInt()
                } else 0
                CategoryBreakdownItem(
                    categoryId = agg.categoryId,
                    categoryName = agg.categoryName,
                    categoryIcon = agg.categoryIcon,
                    totalPaisa = agg.totalPaisa,
                    percentage = pct,
                    colorHex = agg.categoryColorHex ?: CHART_COLORS[idx % CHART_COLORS.size]
                )
            }

        val recentMonthKeys = DateUtils.getRecentMonthKeys(month, 6)
        val monthlyTrend = recentMonthKeys.map { mKey ->
            var mInc = 0L
            var mExp = 0L
            for (tx in allTransactions) {
                if (tx.transactionDate.startsWith("$mKey-")) {
                    if (tx.type == TransactionType.INCOME) mInc += tx.amountPaisa
                    else mExp += tx.amountPaisa
                }
            }
            MonthlyTrendPoint(
                month = mKey,
                label = DateUtils.formatShortMonthLabel(mKey),
                incomePaisa = mInc,
                expensePaisa = mExp,
                netPaisa = mInc - mExp
            )
        }

        val effectiveBudgetLimit = when {
            totalMonthlyLimitPaisa != null && totalMonthlyLimitPaisa > 0L -> totalMonthlyLimitPaisa
            budgets.isNotEmpty() -> budgets.sumOf { it.limitPaisa }
            else -> null
        }

        val remainingBudget = when {
            totalMonthlyLimitPaisa != null && totalMonthlyLimitPaisa > 0L -> totalMonthlyLimitPaisa - totalExpensePaisa
            budgets.isNotEmpty() -> budgets.sumOf { it.remainingPaisa }
            else -> null
        }

        return DashboardSummary(
            month = month,
            totalIncomePaisa = totalIncomePaisa,
            totalExpensePaisa = totalExpensePaisa,
            remainingBalancePaisa = totalIncomePaisa - totalExpensePaisa,
            totalBudgetLimitPaisa = effectiveBudgetLimit,
            remainingBudgetPaisa = remainingBudget,
            categoryBreakdown = categoryBreakdown,
            recentTransactions = monthTxs.take(5),
            monthlyTrend = monthlyTrend,
            budgetAlerts = budgets.filter { it.isExceeded || it.isNearLimit }
        )
    }

    private class MutableCategoryAgg(
        val categoryId: String,
        val categoryName: String,
        val categoryIcon: String,
        val categoryColorHex: String?,
        var totalPaisa: Long
    )
}
