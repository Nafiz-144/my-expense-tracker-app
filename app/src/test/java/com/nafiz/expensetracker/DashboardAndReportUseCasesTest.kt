package com.nafiz.expensetracker

import com.nafiz.expensetracker.domain.model.PaymentMethod
import com.nafiz.expensetracker.domain.model.TransactionType
import com.nafiz.expensetracker.domain.model.TransactionWithCategory
import com.nafiz.expensetracker.domain.usecase.BuildDashboardSummaryUseCase
import com.nafiz.expensetracker.domain.usecase.BuildReportsUseCase
import org.junit.Assert.assertEquals
import org.junit.Test

class DashboardAndReportUseCasesTest {

    private val buildDashboard = BuildDashboardSummaryUseCase()
    private val buildReports = BuildReportsUseCase()

    private fun tx(
        id: String,
        type: TransactionType,
        amountPaisa: Long,
        date: String,
        catId: String = "cat-exp-food",
        catName: String = "Food"
    ) = TransactionWithCategory(
        id = id,
        type = type,
        amountPaisa = amountPaisa,
        categoryId = catId,
        title = "Item $id",
        note = null,
        paymentMethod = PaymentMethod.BKASH,
        transactionDate = date,
        shoppingQuantity = null,
        shoppingStore = null,
        createdAt = date,
        updatedAt = date,
        categoryName = catName,
        categoryIcon = "utensils",
        categoryColorHex = null,
        categoryArchived = false
    )

    @Test
    fun dashboardAndReports_computeIntegerMonetaryTotalsAccurately() {
        val txs = listOf(
            tx("1", TransactionType.INCOME, 5000000L, "2026-12-01", "cat-inc-salary", "Salary"),
            tx("2", TransactionType.EXPENSE, 125050L, "2026-12-03", "cat-exp-food", "Food"),
            tx("3", TransactionType.EXPENSE, 300000L, "2026-12-05", "cat-exp-shopping", "Shopping")
        )

        val summary = buildDashboard("2026-12", txs, emptyList(), totalMonthlyLimitPaisa = 1000000L)
        assertEquals(5000000L, summary.totalIncomePaisa)
        assertEquals(425050L, summary.totalExpensePaisa)
        assertEquals(4574950L, summary.remainingBalancePaisa)
        assertEquals(574950L, summary.remainingBudgetPaisa)

        val yearly = buildReports.buildYearlyReport(2026, txs)
        assertEquals(5000000L, yearly.totalIncomePaisa)
        assertEquals(425050L, yearly.totalExpensePaisa)
        assertEquals("Dec", yearly.highestSpendingMonth?.label)
    }
}
