package com.nafiz.expensetracker

import com.nafiz.expensetracker.core.database.DailyTotalRow
import com.nafiz.expensetracker.domain.model.ItemSpendSummary
import com.nafiz.expensetracker.domain.model.PredictionConfidence
import com.nafiz.expensetracker.domain.usecase.DailyAnalyticsEngine
import com.nafiz.expensetracker.domain.usecase.ExpensePredictionEngine
import com.nafiz.expensetracker.domain.usecase.SmartInsightsEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ExpensePredictionEngineTest {

    @Test
    fun `insufficient history returns isSufficient false instead of misleading estimate`() {
        val today = LocalDate.of(2026, 12, 17)
        val rows = listOf(
            DailyTotalRow("2026-12-16", "expense", 50_000L, 1),
            DailyTotalRow("2026-12-17", "expense", 60_000L, 1)
        )

        val prediction = ExpensePredictionEngine.predictTomorrowExpense(today, rows)
        assertFalse(prediction.isSufficient)
        assertEquals(PredictionConfidence.INSUFFICIENT, prediction.confidence)
        assertEquals(0L, prediction.estimatedPaisa)
    }

    @Test
    fun `prediction with sufficient data and missing days does not treat missing days as zero`() {
        val today = LocalDate.of(2026, 12, 17)
        // 10 active days across 30 days, each spending 500 BDT (50,000 poisha)
        val rows = (0 until 10).map { i ->
            DailyTotalRow(today.minusDays((i * 2).toLong()).toString(), "expense", 50_000L, 1)
        }

        val prediction = ExpensePredictionEngine.predictTomorrowExpense(today, rows)
        assertTrue(prediction.isSufficient)
        assertEquals(PredictionConfidence.MEDIUM, prediction.confidence)
        assertEquals(10, prediction.activeDaysIn30d)
        // Because missing days are not treated as 0, estimate remains ~50,000 poisha
        assertEquals(50_000L, prediction.estimatedPaisa)
        assertTrue(prediction.minRangePaisa <= prediction.estimatedPaisa)
        assertTrue(prediction.maxRangePaisa >= prediction.estimatedPaisa)
    }

    @Test
    fun `unusual one-time high expense is dampened so it does not skew tomorrow prediction`() {
        val today = LocalDate.of(2026, 12, 17)
        val rows = mutableListOf<DailyTotalRow>()
        for (i in 1..15) {
            rows += DailyTotalRow(today.minusDays(i.toLong()).toString(), "expense", 40_000L, 1)
        }
        // Unusual 10,000 BDT (1,000,000 poisha) one-time spike today
        rows += DailyTotalRow(today.toString(), "expense", 1_000_000L, 1)

        val prediction = ExpensePredictionEngine.predictTomorrowExpense(today, rows)
        assertTrue(prediction.isSufficient)
        assertEquals(1, prediction.outlierDaysDampened)
        assertEquals(PredictionConfidence.HIGH, prediction.confidence)
        // Estimate should stay close to normal ~400-500 BDT, nowhere near 10,000 BDT
        assertTrue(prediction.estimatedPaisa < 100_000L)
    }

    @Test
    fun `smart insights only generate factual observations supported by data`() {
        val emptyRange = DailyAnalyticsEngine.buildDailyRangeAnalytics("2026-12-01", "2026-12-07", emptyList())
        val emptyInsights = SmartInsightsEngine.generateInsights(emptyRange, emptyList(), emptyList())
        assertTrue(emptyInsights.isEmpty())

        val rows = listOf(
            DailyTotalRow("2026-12-01", "expense", 20_000L, 1),
            DailyTotalRow("2026-12-02", "expense", 20_000L, 1),
            DailyTotalRow("2026-12-03", "expense", 200_000L, 2) // Spike day
        )
        val range = DailyAnalyticsEngine.buildDailyRangeAnalytics("2026-12-01", "2026-12-03", rows)
        val items = listOf(ItemSpendSummary("Lunch", "c1", 60_000L, 3, "2026-12-03"))
        val insights = SmartInsightsEngine.generateInsights(range, emptyList(), items)
        assertTrue(insights.any { it.id == "frequent_item" })
        assertTrue(insights.any { it.id == "high_spend_day" })
    }
}
