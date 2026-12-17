package com.nafiz.expensetracker.data.repository

import com.nafiz.expensetracker.core.common.DateUtils
import com.nafiz.expensetracker.core.database.CategoryDao
import com.nafiz.expensetracker.core.database.CategorySpendAggregateRow
import com.nafiz.expensetracker.core.database.DailyTotalRow
import com.nafiz.expensetracker.core.database.ItemFrequencyRow
import com.nafiz.expensetracker.core.database.TransactionDao
import com.nafiz.expensetracker.core.database.TransactionEntity
import com.nafiz.expensetracker.core.database.TransactionWithCategoryRow
import com.nafiz.expensetracker.domain.model.PaymentMethod
import com.nafiz.expensetracker.domain.model.Transaction
import com.nafiz.expensetracker.domain.model.TransactionType
import com.nafiz.expensetracker.domain.model.TransactionWithCategory
import com.nafiz.expensetracker.domain.repository.TransactionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TransactionRepositoryImpl @Inject constructor(
    private val transactionDao: TransactionDao,
    private val categoryDao: CategoryDao
) : TransactionRepository {

    override fun observeAll(): Flow<List<TransactionWithCategory>> =
        transactionDao.observeAllWithCategory().map { rows -> rows.map { it.toDomain() } }

    override fun observeForMonth(month: String): Flow<List<TransactionWithCategory>> =
        transactionDao.observeMonthWithCategory("$month-%").map { rows -> rows.map { it.toDomain() } }

    override fun observeForDateRange(startDate: String, endDate: String): Flow<List<TransactionWithCategory>> =
        transactionDao.observeByDateRangeWithCategory(startDate, endDate).map { rows -> rows.map { it.toDomain() } }

    override fun observeForDate(date: String): Flow<List<TransactionWithCategory>> =
        transactionDao.observeByDateWithCategory(date).map { rows -> rows.map { it.toDomain() } }

    override fun observeDailyTotalsInRange(startDate: String, endDate: String): Flow<List<DailyTotalRow>> =
        transactionDao.observeDailyTotalsInRange(startDate, endDate)

    override fun observeCategorySpendInRange(startDate: String, endDate: String): Flow<List<CategorySpendAggregateRow>> =
        transactionDao.observeCategorySpendInRange(startDate, endDate)

    override fun observeItemSpendingInRange(startDate: String, endDate: String, limit: Int): Flow<List<ItemFrequencyRow>> =
        transactionDao.observeItemSpendingInRange(startDate, endDate, limit)

    override suspend fun getById(id: String): TransactionWithCategory? =
        transactionDao.getByIdWithCategory(id)?.toDomain()

    override suspend fun create(
        type: TransactionType,
        amountPaisa: Long,
        categoryId: String,
        title: String,
        note: String?,
        paymentMethod: PaymentMethod,
        transactionDate: String,
        shoppingQuantity: String?,
        shoppingStore: String?
    ): Transaction {
        validateInput(type, amountPaisa, categoryId, title, transactionDate)
        val now = DateUtils.getNowIsoTimestamp()
        val entity = TransactionEntity(
            id = UUID.randomUUID().toString(),
            type = type.value,
            amountPaisa = amountPaisa,
            categoryId = categoryId,
            title = title.trim(),
            note = note?.trim()?.takeIf { it.isNotEmpty() },
            paymentMethod = paymentMethod.label,
            transactionDate = transactionDate,
            shoppingQuantity = shoppingQuantity?.trim()?.takeIf { it.isNotEmpty() },
            shoppingStore = shoppingStore?.trim()?.takeIf { it.isNotEmpty() },
            createdAt = now,
            updatedAt = now
        )
        transactionDao.insertReplace(entity)
        return entity.toDomain()
    }

    override suspend fun update(
        id: String,
        type: TransactionType,
        amountPaisa: Long,
        categoryId: String,
        title: String,
        note: String?,
        paymentMethod: PaymentMethod,
        transactionDate: String,
        shoppingQuantity: String?,
        shoppingStore: String?
    ): Transaction {
        val existing = transactionDao.getByIdWithCategory(id)?.transaction
            ?: throw IllegalArgumentException("Transaction not found.")
        validateInput(type, amountPaisa, categoryId, title, transactionDate)

        val updated = existing.copy(
            type = type.value,
            amountPaisa = amountPaisa,
            categoryId = categoryId,
            title = title.trim(),
            note = note?.trim()?.takeIf { it.isNotEmpty() },
            paymentMethod = paymentMethod.label,
            transactionDate = transactionDate,
            shoppingQuantity = shoppingQuantity?.trim()?.takeIf { it.isNotEmpty() },
            shoppingStore = shoppingStore?.trim()?.takeIf { it.isNotEmpty() },
            updatedAt = DateUtils.getNowIsoTimestamp()
        )
        transactionDao.update(updated)
        return updated.toDomain()
    }

    override suspend fun delete(id: String) {
        transactionDao.deleteById(id)
    }

    private suspend fun validateInput(
        type: TransactionType,
        amountPaisa: Long,
        categoryId: String,
        title: String,
        transactionDate: String
    ) {
        require(amountPaisa > 0L) { "Transaction amount must be greater than zero." }
        require(DateUtils.isValidIsoDate(transactionDate)) { "Invalid date format (expected YYYY-MM-DD)." }
        require(title.trim().isNotEmpty()) { "Title / item name is required." }

        val category = categoryDao.getById(categoryId)
            ?: throw IllegalArgumentException("Selected category does not exist.")
        require(category.type == type.value) {
            "Cannot assign a ${category.type} category to a ${type.value} transaction."
        }
    }
}

internal fun TransactionEntity.toDomain(): Transaction = Transaction(
    id = id,
    type = TransactionType.fromValue(type),
    amountPaisa = amountPaisa,
    categoryId = categoryId,
    title = title,
    note = note,
    paymentMethod = PaymentMethod.fromLabel(paymentMethod),
    transactionDate = transactionDate,
    shoppingQuantity = shoppingQuantity,
    shoppingStore = shoppingStore,
    createdAt = createdAt,
    updatedAt = updatedAt
)

internal fun TransactionWithCategoryRow.toDomain(): TransactionWithCategory = TransactionWithCategory(
    id = transaction.id,
    type = TransactionType.fromValue(transaction.type),
    amountPaisa = transaction.amountPaisa,
    categoryId = transaction.categoryId,
    title = transaction.title,
    note = transaction.note,
    paymentMethod = PaymentMethod.fromLabel(transaction.paymentMethod),
    transactionDate = transaction.transactionDate,
    shoppingQuantity = transaction.shoppingQuantity,
    shoppingStore = transaction.shoppingStore,
    createdAt = transaction.createdAt,
    updatedAt = transaction.updatedAt,
    categoryName = categoryName,
    categoryIcon = categoryIcon,
    categoryColorHex = categoryColorHex,
    categoryArchived = categoryArchived == 1
)
