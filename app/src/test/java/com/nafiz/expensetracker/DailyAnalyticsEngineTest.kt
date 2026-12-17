package com.nafiz.expensetracker

import com.nafiz.expensetracker.core.database.CategorySpendAggregateRow
import com.nafiz.expensetracker.core.database.DailyTotalRow
import com.nafiz.expensetracker.domain.model.ComparisonDirection
import com.nafiz.expensetracker.domain.model.PaymentMethod
import com.nafiz.expensetracker.domain.model.TransactionType
import com.nafiz.expensetracker.domain.model.TransactionWithCategory
import com.nafiz.expensetracker.domain.usecase.DailyAnalyticsEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DailyAnalyticsEngineTest {

    @Test
    fun `daily range analytics aggregates expense income net and highest lowest days`() {
        val rows = listOf(
            DailyTotalRow("2026-12-01", "expense", 50_000L, 2),
            DailyTotalRow("2026-12-01", "income", 200_000L, 1),
            DailyTotalRow("2026-12-03", "expense", 150_000L, 3),
            DailyTotalRow("2026-12-04", "expense", 20_000L, 1)
        )

        val result = DailyAnalyticsEngine.buildDailyRangeAnalytics(
            startDate = "2026-12-01",
            endDate = "2026-12-04",
            rows = rows
        )

        assertEquals(4, result.days.size)
        assertEquals(220_000L, result.totalExpensePaisa)
        assertEquals(200_000L, result.totalIncomePaisa)
        assertEquals(-20_000L, result.netBalancePaisa)
        assertEquals(7, result.totalTransactions)
        assertEquals(55_000L, result.averageDailyExpensePaisa) // 220000 / 4
        assertEquals("2026-12-03", result.highestSpendingDay?.date)
        assertEquals("2026-12-04", result.lowestSpendingDay?.date)
        // Missing day 2026-12-02 has zero totals
        assertEquals(0L, result.days[1].expensePaisa)
    }

    @Test
    fun `yesterday vs today comparison handles increase decrease unchanged and zero division`() {
        val txsIncrease = listOf(
            sampleTx("1", "2026-12-17", 150_000L, "cat-food", "Food"),
            sampleTx("2", "2026-12-16", 100_000L, "cat-food", "Food")
        )
        val inc = DailyAnalyticsEngine.buildYesterdayVsTodayComparison("2026-12-17", "2026-12-16", txsIncrease)
        assertEquals(ComparisonDirection.INCREASED, inc.direction)
        assertEquals(50_000L, inc.differencePaisa)
        assertEquals(50, inc.percentageChange)
        assertEquals(1, inc.topDriverTransactions.size)

        val txsZeroYesterday = listOf(
            sampleTx("3", "2026-12-17", 80_000L, "cat-food", "Food")
        )
        val zeroDiv = DailyAnalyticsEngine.buildYesterdayVsTodayComparison("2026-12-17", "2026-12-16", txsZeroYesterday)
        assertEquals(ComparisonDirection.INCREASED, zeroDiv.direction)
        assertNull(zeroDiv.percentageChange) // Safe against division by zero

        val bothZero = DailyAnalyticsEngine.buildYesterdayVsTodayComparison("2026-12-17", "2026-12-16", emptyList())
        assertEquals(ComparisonDirection.UNCHANGED, bothZero.direction)
        assertEquals(0, bothZero.percentageChange)
    }

    @Test
    fun `category analytics calculates distribution averages and period comparison`() {
        val current = listOf(
            CategorySpendAggregateRow("c1", "Food", "utensils", "#16A085", 600_000L, 6, 200_000L, 50_000L),
            CategorySpendAggregateRow("c2", "Transport", "bus", "#229ED9", 400_000L, 4, 150_000L, 50_000L)
        )
        val previous = listOf(
            CategorySpendAggregateRow("c1", "Food", "utensils", "#16A085", 500_000L, 5, 150_000L, 50_000L)
        )

        val items = DailyAnalyticsEngine.buildCategoryAnalytics(current, previous, periodDaysCount = 10L)
        assertEquals(2, items.size)
        assertEquals(60, items[0].percentageOfTotal)
        assertEquals(100_000L, items[0].averageTransactionPaisa)
        assertEquals(60_000L, items[0].averageDailyPaisa)
        assertEquals(100_000L, items[0].changeVsPreviousPaisa)
        assertEquals(20, items[0].changePercentage)
        assertEquals(40, items[1].percentageOfTotal)
        assertNull(items[1].changePercentage)
    }

    @Test
    fun `large transaction history aggregates quickly and accurately`() {
        val rows = (1..365).map { dayOffset ->
            val date = java.time.LocalDate.of(2026, 1, 1).plusDays((dayOffset - 1).toLong()).toString()
            DailyTotalRow(date, "expense", 10_000L, 7) // 365 * 7 = 2,555 transactions
        }
        val result = DailyAnalyticsEngine.buildDailyRangeAnalytics("2026-01-01", "2026-12-31", rows)
        assertEquals(3_650_000L, result.totalExpensePaisa)
        assertEquals(2_555, result.totalTransactions)
        assertTrue(result.days.size == 365)
    }

    private fun sampleTx(
        id: String,
        date: String,
        amountPaisa: Long,
        catId: String,
        catName: String
    ) = TransactionWithCategory(
        id = id,
        type = TransactionType.EXPENSE,
        amountPaisa = amountPaisa,
        categoryId = catId,
        title = "Sample $id",
        note = null,
        paymentMethod = PaymentMethod.CASH,
        transactionDate = date,
        shoppingQuantity = null,
        shoppingStore = null,
        createdAt = "${date}T10:00:00Z",
        updatedAt = "${date}T10:00:00Z",
        categoryName = catName,
        categoryIcon = "tag",
        categoryColorHex = "#0F9D76",
        categoryArchived = false
    )
}
