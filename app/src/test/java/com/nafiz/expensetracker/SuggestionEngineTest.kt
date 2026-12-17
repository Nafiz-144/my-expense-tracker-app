package com.nafiz.expensetracker

import com.nafiz.expensetracker.domain.model.PaymentMethod
import com.nafiz.expensetracker.domain.model.SuggestionSource
import com.nafiz.expensetracker.domain.model.TransactionType
import com.nafiz.expensetracker.domain.model.TransactionWithCategory
import com.nafiz.expensetracker.domain.usecase.SuggestionEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class SuggestionEngineTest {

    private val engine = SuggestionEngine()

    private fun sampleTx(
        id: String,
        title: String,
        date: String,
        categoryId: String = "cat-exp-food",
        amountPaisa: Long = 15000L
    ) = TransactionWithCategory(
        id = id,
        type = TransactionType.EXPENSE,
        amountPaisa = amountPaisa,
        categoryId = categoryId,
        title = title,
        note = null,
        paymentMethod = PaymentMethod.CASH,
        transactionDate = date,
        shoppingQuantity = null,
        shoppingStore = null,
        createdAt = date,
        updatedAt = date,
        categoryName = "Food",
        categoryIcon = "utensils",
        categoryColorHex = "#E76F51",
        categoryArchived = false
    )

    @Test
    fun ranking_prioritizesFrequentThenRecentThenDefaults_andDeduplicates() {
        val history = listOf(
            sampleTx("1", "Biryani", "2026-12-01"),
            sampleTx("2", "biryani", "2026-12-03"),
            sampleTx("3", "Coffee", "2026-12-05")
        )

        val ranked = engine.getRankedCategorySuggestions(
            categoryId = "cat-exp-food",
            categoryName = "Food",
            type = TransactionType.EXPENSE,
            query = "",
            history = history
        )

        assertEquals("biryani", ranked[0].title)
        assertEquals(SuggestionSource.FREQUENT, ranked[0].source)
        assertEquals(2, ranked[0].count)

        assertEquals("Coffee", ranked[1].title)
        assertEquals(SuggestionSource.RECENT, ranked[1].source)

        // Default "Coffee" should not appear twice
        val coffeeCount = ranked.count { it.title.equals("Coffee", ignoreCase = true) }
        assertEquals(1, coffeeCount)
    }

    @Test
    fun ignoredSuggestions_areExcluded() {
        val ranked = engine.getRankedCategorySuggestions(
            categoryId = "cat-exp-shopping",
            categoryName = "Shopping",
            type = TransactionType.EXPENSE,
            query = "",
            history = emptyList(),
            ignoredSuggestions = setOf("watch")
        )
        assertFalse(ranked.any { it.title.equals("Watch", ignoreCase = true) })
    }
}
