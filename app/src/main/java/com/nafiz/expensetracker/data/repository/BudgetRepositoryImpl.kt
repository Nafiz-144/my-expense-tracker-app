package com.nafiz.expensetracker.data.repository

import com.nafiz.expensetracker.core.common.DateUtils
import com.nafiz.expensetracker.core.database.CategoryDao
import com.nafiz.expensetracker.core.database.MonthlyBudgetDao
import com.nafiz.expensetracker.core.database.MonthlyBudgetEntity
import com.nafiz.expensetracker.core.database.TransactionDao
import com.nafiz.expensetracker.domain.model.BudgetStatus
import com.nafiz.expensetracker.domain.model.MonthlyBudget
import com.nafiz.expensetracker.domain.model.TransactionType
import com.nafiz.expensetracker.domain.repository.BudgetRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

@Singleton
class BudgetRepositoryImpl @Inject constructor(
    private val budgetDao: MonthlyBudgetDao,
    private val transactionDao: TransactionDao,
    private val categoryDao: CategoryDao
) : BudgetRepository {

    override fun observeBudgetsWithUsage(
        month: String,
        nearLimitThresholdPct: Int
    ): Flow<List<BudgetStatus>> {
        return combine(
            budgetDao.observeBudgetsForMonth(month),
            transactionDao.observeMonthWithCategory("$month-%")
        ) { budgets, txs ->
            val spentByCategory = mutableMapOf<String, Long>()
            for (row in txs) {
                if (row.transaction.type == TransactionType.EXPENSE.value) {
                    val catId = row.transaction.categoryId
                    spentByCategory[catId] = (spentByCategory[catId] ?: 0L) + row.transaction.amountPaisa
                }
            }

            budgets.map { budget ->
                val spentPaisa = spentByCategory[budget.categoryId] ?: 0L
                val remainingPaisa = budget.limitPaisa - spentPaisa
                val percentageUsed = if (budget.limitPaisa > 0L) {
                    ((spentPaisa.toDouble() / budget.limitPaisa.toDouble()) * 100.0).roundToInt()
                } else {
                    0
                }
                BudgetStatus(
                    id = budget.id,
                    categoryId = budget.categoryId,
                    categoryName = budget.categoryName,
                    categoryIcon = budget.categoryIcon,
                    categoryColorHex = budget.categoryColorHex,
                    month = budget.month,
                    limitPaisa = budget.limitPaisa,
                    spentPaisa = spentPaisa,
                    remainingPaisa = remainingPaisa,
                    percentageUsed = percentageUsed,
                    isExceeded = spentPaisa > budget.limitPaisa,
                    isNearLimit = percentageUsed >= nearLimitThresholdPct && spentPaisa <= budget.limitPaisa
                )
            }
        }
    }

    override fun observeBudgetMonths(): Flow<List<String>> = budgetDao.observeBudgetMonths()

    override suspend fun upsertBudget(
        categoryId: String,
        month: String,
        limitPaisa: Long
    ): MonthlyBudget {
        require(DateUtils.isValidMonthKey(month)) { "Invalid month format (expected YYYY-MM)." }
        require(limitPaisa > 0L) { "Budget limit must be greater than zero." }

        val category = categoryDao.getById(categoryId)
            ?: throw IllegalArgumentException("Selected category not found.")
        require(category.type == TransactionType.EXPENSE.value) {
            "Budgets can only be set for expense categories."
        }

        val existing = budgetDao.getByCategoryAndMonth(categoryId, month)
        if (existing != null) {
            budgetDao.updateLimit(existing.id, limitPaisa)
            return MonthlyBudget(existing.id, existing.categoryId, existing.month, limitPaisa)
        }

        val entity = MonthlyBudgetEntity(
            id = UUID.randomUUID().toString(),
            categoryId = categoryId,
            month = month,
            limitPaisa = limitPaisa
        )
        budgetDao.insertIgnore(entity)
        return MonthlyBudget(entity.id, entity.categoryId, entity.month, entity.limitPaisa)
    }

    override suspend fun deleteBudget(id: String) {
        budgetDao.deleteById(id)
    }
}
