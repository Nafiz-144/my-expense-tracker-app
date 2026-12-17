package com.nafiz.expensetracker.domain.repository

import com.nafiz.expensetracker.core.database.CategorySpendAggregateRow
import com.nafiz.expensetracker.core.database.DailyTotalRow
import com.nafiz.expensetracker.core.database.ItemFrequencyRow
import com.nafiz.expensetracker.domain.model.BackupPayload
import com.nafiz.expensetracker.domain.model.BudgetStatus
import com.nafiz.expensetracker.domain.model.Category
import com.nafiz.expensetracker.domain.model.MonthlyBudget
import com.nafiz.expensetracker.domain.model.PaymentMethod
import com.nafiz.expensetracker.domain.model.RestoreMode
import com.nafiz.expensetracker.domain.model.Transaction
import com.nafiz.expensetracker.domain.model.TransactionType
import com.nafiz.expensetracker.domain.model.TransactionWithCategory
import kotlinx.coroutines.flow.Flow

interface CategoryRepository {
    fun observeCategories(type: TransactionType? = null, includeArchived: Boolean = false): Flow<List<Category>>
    suspend fun getAll(includeArchived: Boolean = true): List<Category>
    suspend fun ensureDefaultCategoriesSeeded()
    suspend fun getById(id: String): Category?
    suspend fun create(name: String, type: TransactionType, icon: String, colorHex: String?): Category
    suspend fun update(id: String, name: String, icon: String, colorHex: String?): Category
    suspend fun setArchived(id: String, archived: Boolean)
    suspend fun deleteIfUnused(id: String)
}

interface TransactionRepository {
    fun observeAll(): Flow<List<TransactionWithCategory>>
    fun observeForMonth(month: String): Flow<List<TransactionWithCategory>>
    fun observeForDateRange(startDate: String, endDate: String): Flow<List<TransactionWithCategory>>
    fun observeForDate(date: String): Flow<List<TransactionWithCategory>>
    fun observeDailyTotalsInRange(startDate: String, endDate: String): Flow<List<DailyTotalRow>>
    fun observeCategorySpendInRange(startDate: String, endDate: String): Flow<List<CategorySpendAggregateRow>>
    fun observeItemSpendingInRange(startDate: String, endDate: String, limit: Int = 15): Flow<List<ItemFrequencyRow>>
    suspend fun getById(id: String): TransactionWithCategory?
    suspend fun create(
        type: TransactionType,
        amountPaisa: Long,
        categoryId: String,
        title: String,
        note: String?,
        paymentMethod: PaymentMethod,
        transactionDate: String,
        shoppingQuantity: String? = null,
        shoppingStore: String? = null
    ): Transaction

    suspend fun update(
        id: String,
        type: TransactionType,
        amountPaisa: Long,
        categoryId: String,
        title: String,
        note: String?,
        paymentMethod: PaymentMethod,
        transactionDate: String,
        shoppingQuantity: String? = null,
        shoppingStore: String? = null
    ): Transaction

    suspend fun delete(id: String)
}

interface BudgetRepository {
    fun observeBudgetsWithUsage(month: String, nearLimitThresholdPct: Int = 80): Flow<List<BudgetStatus>>
    fun observeBudgetMonths(): Flow<List<String>>
    suspend fun upsertBudget(categoryId: String, month: String, limitPaisa: Long): MonthlyBudget
    suspend fun deleteBudget(id: String)
}

data class RestoreSummary(
    val categoriesCount: Int,
    val transactionsCount: Int,
    val budgetsCount: Int
)

interface BackupRepository {
    suspend fun createBackupPayload(): BackupPayload
    fun parseAndValidateBackupJson(rawJson: String): BackupPayload
    suspend fun restoreBackup(payload: BackupPayload, mode: RestoreMode): RestoreSummary
    suspend fun generateTransactionsCsv(dateFormatPattern: String): String
}
