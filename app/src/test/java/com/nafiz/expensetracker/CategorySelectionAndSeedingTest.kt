package com.nafiz.expensetracker

import com.nafiz.expensetracker.core.database.DatabaseSeeder
import com.nafiz.expensetracker.domain.model.Category
import com.nafiz.expensetracker.domain.model.TransactionType
import com.nafiz.expensetracker.domain.repository.CategoryRepository
import com.nafiz.expensetracker.domain.repository.TransactionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CategorySelectionAndSeedingTest {

    private class FakeCategoryRepository(initialEmpty: Boolean = false) : CategoryRepository {
        private val items = MutableStateFlow(
            if (initialEmpty) emptyList()
            else DatabaseSeeder.DEFAULT_CATEGORIES.map {
                Category(
                    id = it.id,
                    name = it.name,
                    type = TransactionType.fromValue(it.type),
                    icon = it.icon,
                    colorHex = it.colorHex,
                    isDefault = true,
                    isArchived = false,
                    createdAt = "2026-12-01T00:00:00Z"
                )
            }
        )

        override fun observeCategories(type: TransactionType?, includeArchived: Boolean): Flow<List<Category>> =
            items.map { list ->
                list.filter { (type == null || it.type == type) && (includeArchived || !it.isArchived) }
            }

        override suspend fun getAll(includeArchived: Boolean): List<Category> =
            items.value.filter { includeArchived || !it.isArchived }

        override suspend fun ensureDefaultCategoriesSeeded() {
            if (items.value.isEmpty()) {
                items.value = DatabaseSeeder.DEFAULT_CATEGORIES.map {
                    Category(
                        id = it.id,
                        name = it.name,
                        type = TransactionType.fromValue(it.type),
                        icon = it.icon,
                        colorHex = it.colorHex,
                        isDefault = true,
                        isArchived = false,
                        createdAt = "2026-12-01T00:00:00Z"
                    )
                }
            }
        }

        override suspend fun getById(id: String): Category? = items.value.firstOrNull { it.id == id }
        override suspend fun create(name: String, type: TransactionType, icon: String, colorHex: String?): Category = error("unused")
        override suspend fun update(id: String, name: String, icon: String, colorHex: String?): Category = error("unused")
        override suspend fun setArchived(id: String, archived: Boolean) = error("unused")
        override suspend fun deleteIfUnused(id: String) = error("unused")
    }

    @Test
    fun `empty category database seeds defaults and provides both income and expense categories`() = runTest {
        val repo = FakeCategoryRepository(initialEmpty = true)
        assertTrue(repo.getAll().isEmpty())

        repo.ensureDefaultCategoriesSeeded()
        val all = repo.observeCategories(type = null, includeArchived = false).first()
        val expenses = all.filter { it.type == TransactionType.EXPENSE }
        val incomes = all.filter { it.type == TransactionType.INCOME }

        assertTrue(expenses.isNotEmpty())
        assertTrue(incomes.isNotEmpty())
        assertEquals("Food", expenses.first().name)
        assertEquals("Salary", incomes.first().name)
    }

    @Test
    fun `filtering by transaction type returns matching categories only`() = runTest {
        val repo = FakeCategoryRepository(initialEmpty = false)
        val incomeCategories = repo.observeCategories(type = TransactionType.INCOME).first()
        val expenseCategories = repo.observeCategories(type = TransactionType.EXPENSE).first()

        assertTrue(incomeCategories.all { it.type == TransactionType.INCOME })
        assertTrue(expenseCategories.all { it.type == TransactionType.EXPENSE })
        assertTrue(incomeCategories.any { it.id == "cat-inc-freelancing" })
        assertTrue(expenseCategories.any { it.id == "cat-exp-shopping" })
    }
}
