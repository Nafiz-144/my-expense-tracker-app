package com.nafiz.expensetracker.domain.usecase

import com.nafiz.expensetracker.core.common.CurrencyUtils
import com.nafiz.expensetracker.core.common.DateUtils
import com.nafiz.expensetracker.domain.model.CategoryAnalyticsItem
import com.nafiz.expensetracker.domain.model.DailyRangeAnalytics
import com.nafiz.expensetracker.domain.model.DateFormatPreference
import com.nafiz.expensetracker.domain.model.InsightTone
import com.nafiz.expensetracker.domain.model.ItemSpendSummary
import com.nafiz.expensetracker.domain.model.SmartAnalyticsInsight

/**
 * Generates factual, data-backed spending insights from aggregated analytics.
 * Never fabricates observations when supporting data is absent.
 */
object SmartInsightsEngine {

    fun generateInsights(
        dailyAnalytics: DailyRangeAnalytics,
        categoryAnalytics: List<CategoryAnalyticsItem>,
        frequentItems: List<ItemSpendSummary>,
        dateFormat: DateFormatPreference = DateFormatPreference.DD_MMM_YYYY
    ): List<SmartAnalyticsInsight> {
        val insights = mutableListOf<SmartAnalyticsInsight>()

        // 1. Highest spending category
        val topCategory = categoryAnalytics.firstOrNull { it.totalPaisa > 0L }
        if (topCategory != null) {
            insights += SmartAnalyticsInsight(
                id = "top_category",
                title = "Highest Spending Category",
                message = "${topCategory.categoryName} is your top expense in this period, accounting for ${topCategory.percentageOfTotal}% of total spending.",
                supportingFigure = CurrencyUtils.formatBDT(topCategory.totalPaisa),
                tone = InsightTone.NEUTRAL
            )
        }

        // 2. Category with largest increase compared with previous period
        val fastestRising = categoryAnalytics
            .filter { it.previousPeriodPaisa > 0L && it.changeVsPreviousPaisa > 0L }
            .maxByOrNull { it.changeVsPreviousPaisa }
        if (fastestRising != null) {
            val pctText = fastestRising.changePercentage?.let { " (+$it%)" } ?: ""
            insights += SmartAnalyticsInsight(
                id = "rising_category",
                title = "Category Increase",
                message = "Your ${fastestRising.categoryName} expenses increased by ${CurrencyUtils.formatBDT(fastestRising.changeVsPreviousPaisa)}$pctText compared with the previous period.",
                supportingFigure = "+${CurrencyUtils.formatBDT(fastestRising.changeVsPreviousPaisa)}",
                tone = InsightTone.WARNING
            )
        }

        // 3. Most frequently purchased item (at least 2 occurrences)
        val topItem = frequentItems.firstOrNull { it.count >= 2 }
        if (topItem != null) {
            insights += SmartAnalyticsInsight(
                id = "frequent_item",
                title = "Most Frequent Purchase",
                message = "\"${topItem.title}\" was recorded ${topItem.count} times in this period.",
                supportingFigure = CurrencyUtils.formatBDT(topItem.totalPaisa),
                tone = InsightTone.NEUTRAL
            )
        }

        // 4. Unusually high spending day (> 1.75x average daily expense across active days)
        val activeDays = dailyAnalytics.days.filter { it.expensePaisa > 0L }
        if (activeDays.size >= 3) {
            val activeAvg = activeDays.sumOf { it.expensePaisa } / activeDays.size
            val peakDay = dailyAnalytics.highestSpendingDay
            if (peakDay != null && activeAvg > 0L && peakDay.expensePaisa > (activeAvg * 7L) / 4L) {
                val formattedDate = DateUtils.formatDisplayDate(peakDay.date, dateFormat)
                insights += SmartAnalyticsInsight(
                    id = "high_spend_day",
                    title = "Unusually High Spending Day",
                    message = "$formattedDate had ${CurrencyUtils.formatBDT(peakDay.expensePaisa)} in expenses vs your ${CurrencyUtils.formatBDT(activeAvg)} active daily average.",
                    supportingFigure = CurrencyUtils.formatBDT(peakDay.expensePaisa),
                    tone = InsightTone.WARNING
                )
            }
        }

        // 5. Potential reduction opportunity (when top category is > 30% of spend and has >= 3 transactions)
        if (topCategory != null && topCategory.percentageOfTotal >= 30 && topCategory.transactionCount >= 3) {
            val tenPercentSavings = topCategory.totalPaisa / 10L
            if (tenPercentSavings > 0L) {
                insights += SmartAnalyticsInsight(
                    id = "savings_opportunity",
                    title = "Savings Opportunity",
                    message = "Trimming 10% from ${topCategory.categoryName} (${topCategory.transactionCount} transactions) could save ${CurrencyUtils.formatBDT(tenPercentSavings)} this period.",
                    supportingFigure = "Save ${CurrencyUtils.formatBDT(tenPercentSavings)}",
                    tone = InsightTone.POSITIVE
                )
            }
        }

        return insights
    }
}
