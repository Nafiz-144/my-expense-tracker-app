package com.nafiz.expensetracker.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryDao {

    @Query(
        """
        SELECT * FROM categories
        WHERE (:type IS NULL OR type = :type)
          AND (:includeArchived = 1 OR is_archived = 0)
        ORDER BY is_default ASC, name ASC
        """
    )
    fun observeCategories(type: String? = null, includeArchived: Boolean = false): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories ORDER BY is_default ASC, name ASC")
    suspend fun getAllSync(): List<CategoryEntity>

    @Query("SELECT * FROM categories WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): CategoryEntity?

    @Query("SELECT COUNT(*) FROM categories WHERE type = :type AND lower(name) = lower(:name) AND id != :excludeId")
    suspend fun countByName(type: String, name: String, excludeId: String = ""): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(entity: CategoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllReplace(entities: List<CategoryEntity>)

    @Update
    suspend fun update(entity: CategoryEntity)

    @Query("UPDATE categories SET is_archived = :archived WHERE id = :id")
    suspend fun setArchived(id: String, archived: Int)

    @Query("SELECT COUNT(*) FROM transactions WHERE category_id = :categoryId")
    suspend fun countTransactionRefs(categoryId: String): Int

    @Query("SELECT COUNT(*) FROM monthly_budgets WHERE category_id = :categoryId")
    suspend fun countBudgetRefs(categoryId: String): Int

    @Query("DELETE FROM categories WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM categories")
    suspend fun deleteAll()
}

@Dao
interface TransactionDao {

    @Query(
        """
        SELECT t.*,
               c.name AS category_name,
               c.icon AS category_icon,
               c.color_hex AS category_color_hex,
               c.is_archived AS category_archived
        FROM transactions t
        INNER JOIN categories c ON t.category_id = c.id
        ORDER BY t.transaction_date DESC, t.created_at DESC
        """
    )
    fun observeAllWithCategory(): Flow<List<TransactionWithCategoryRow>>

    @Query(
        """
        SELECT t.*,
               c.name AS category_name,
               c.icon AS category_icon,
               c.color_hex AS category_color_hex,
               c.is_archived AS category_archived
        FROM transactions t
        INNER JOIN categories c ON t.category_id = c.id
        WHERE t.transaction_date LIKE :monthPrefix
        ORDER BY t.transaction_date DESC, t.created_at DESC
        """
    )
    fun observeMonthWithCategory(monthPrefix: String): Flow<List<TransactionWithCategoryRow>>

    @Query(
        """
        SELECT t.*,
               c.name AS category_name,
               c.icon AS category_icon,
               c.color_hex AS category_color_hex,
               c.is_archived AS category_archived
        FROM transactions t
        INNER JOIN categories c ON t.category_id = c.id
        WHERE t.transaction_date BETWEEN :startDate AND :endDate
        ORDER BY t.transaction_date DESC, t.created_at DESC
        """
    )
    fun observeByDateRangeWithCategory(startDate: String, endDate: String): Flow<List<TransactionWithCategoryRow>>

    @Query(
        """
        SELECT t.*,
               c.name AS category_name,
               c.icon AS category_icon,
               c.color_hex AS category_color_hex,
               c.is_archived AS category_archived
        FROM transactions t
        INNER JOIN categories c ON t.category_id = c.id
        WHERE t.transaction_date = :date
        ORDER BY t.created_at DESC
        """
    )
    fun observeByDateWithCategory(date: String): Flow<List<TransactionWithCategoryRow>>

    @Query(
        """
        SELECT transaction_date,
               type,
               SUM(amount_paisa) AS total_paisa,
               COUNT(*) AS tx_count
        FROM transactions
        WHERE transaction_date BETWEEN :startDate AND :endDate
        GROUP BY transaction_date, type
        ORDER BY transaction_date ASC
        """
    )
    fun observeDailyTotalsInRange(startDate: String, endDate: String): Flow<List<DailyTotalRow>>

    @Query(
        """
        SELECT t.category_id,
               c.name AS category_name,
               c.icon AS category_icon,
               c.color_hex AS category_color_hex,
               SUM(t.amount_paisa) AS total_paisa,
               COUNT(*) AS tx_count,
               MAX(t.amount_paisa) AS max_paisa,
               MIN(t.amount_paisa) AS min_paisa
        FROM transactions t
        INNER JOIN categories c ON t.category_id = c.id
        WHERE t.type = 'expense'
          AND t.transaction_date BETWEEN :startDate AND :endDate
        GROUP BY t.category_id, c.name, c.icon, c.color_hex
        ORDER BY total_paisa DESC
        """
    )
    fun observeCategorySpendInRange(startDate: String, endDate: String): Flow<List<CategorySpendAggregateRow>>

    @Query(
        """
        SELECT t.title AS title,
               t.category_id AS category_id,
               SUM(t.amount_paisa) AS total_paisa,
               COUNT(*) AS count,
               MAX(t.transaction_date) AS last_used_date
        FROM transactions t
        WHERE t.type = 'expense'
          AND t.transaction_date BETWEEN :startDate AND :endDate
        GROUP BY lower(t.title), t.category_id
        ORDER BY count DESC, total_paisa DESC
        LIMIT :limit
        """
    )
    fun observeItemSpendingInRange(startDate: String, endDate: String, limit: Int = 15): Flow<List<ItemFrequencyRow>>

    @Query(
        """
        SELECT t.*,
               c.name AS category_name,
               c.icon AS category_icon,
               c.color_hex AS category_color_hex,
               c.is_archived AS category_archived
        FROM transactions t
        INNER JOIN categories c ON t.category_id = c.id
        WHERE t.id = :id
        LIMIT 1
        """
    )
    suspend fun getByIdWithCategory(id: String): TransactionWithCategoryRow?

    @Query("SELECT * FROM transactions ORDER BY transaction_date DESC, created_at DESC")
    suspend fun getAllSync(): List<TransactionEntity>

    @Query(
        """
        SELECT t.*,
               c.name AS category_name,
               c.icon AS category_icon,
               c.color_hex AS category_color_hex,
               c.is_archived AS category_archived
        FROM transactions t
        INNER JOIN categories c ON t.category_id = c.id
        WHERE t.type = :type
        ORDER BY t.transaction_date DESC, t.created_at DESC
        LIMIT :limit
        """
    )
    suspend fun getRecentByType(type: String, limit: Int): List<TransactionWithCategoryRow>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(entity: TransactionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReplace(entity: TransactionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllReplace(entities: List<TransactionEntity>)

    @Update
    suspend fun update(entity: TransactionEntity)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM transactions")
    suspend fun deleteAll()
}

@Dao
interface MonthlyBudgetDao {

    @Query(
        """
        SELECT b.id,
               b.category_id,
               b.month,
               b.limit_paisa,
               c.name AS category_name,
               c.icon AS category_icon,
               c.color_hex AS category_color_hex
        FROM monthly_budgets b
        INNER JOIN categories c ON b.category_id = c.id
        WHERE b.month = :month
        ORDER BY c.name ASC
        """
    )
    fun observeBudgetsForMonth(month: String): Flow<List<BudgetWithCategoryRow>>

    @Query(
        """
        SELECT DISTINCT month FROM monthly_budgets
        ORDER BY month DESC
        """
    )
    fun observeBudgetMonths(): Flow<List<String>>

    @Query("SELECT * FROM monthly_budgets ORDER BY month DESC")
    suspend fun getAllSync(): List<MonthlyBudgetEntity>

    @Query("SELECT * FROM monthly_budgets WHERE category_id = :categoryId AND month = :month LIMIT 1")
    suspend fun getByCategoryAndMonth(categoryId: String, month: String): MonthlyBudgetEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(entity: MonthlyBudgetEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReplace(entity: MonthlyBudgetEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllReplace(entities: List<MonthlyBudgetEntity>)

    @Query("UPDATE monthly_budgets SET limit_paisa = :limitPaisa WHERE id = :id")
    suspend fun updateLimit(id: String, limitPaisa: Long)

    @Query("DELETE FROM monthly_budgets WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM monthly_budgets")
    suspend fun deleteAll()
}
