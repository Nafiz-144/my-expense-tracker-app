package com.nafiz.expensetracker.core.database

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "categories",
    indices = [
        Index(value = ["type", "is_archived"], name = "idx_categories_type_archived")
    ]
)
data class CategoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    val type: String,
    val icon: String,
    @ColumnInfo(name = "color_hex") val colorHex: String? = null,
    @ColumnInfo(name = "is_default") val isDefault: Int = 0,
    @ColumnInfo(name = "is_archived") val isArchived: Int = 0,
    @ColumnInfo(name = "created_at") val createdAt: String
)

@Entity(
    tableName = "transactions",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["category_id"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index(value = ["transaction_date"], name = "idx_transactions_date"),
        Index(value = ["type"], name = "idx_transactions_type"),
        Index(value = ["category_id"], name = "idx_transactions_category"),
        Index(value = ["type", "transaction_date"], name = "idx_transactions_type_date")
    ]
)
data class TransactionEntity(
    @PrimaryKey val id: String,
    val type: String,
    @ColumnInfo(name = "amount_paisa") val amountPaisa: Long,
    @ColumnInfo(name = "category_id") val categoryId: String,
    val title: String,
    val note: String? = null,
    @ColumnInfo(name = "payment_method") val paymentMethod: String,
    @ColumnInfo(name = "transaction_date") val transactionDate: String,
    @ColumnInfo(name = "shopping_quantity") val shoppingQuantity: String? = null,
    @ColumnInfo(name = "shopping_store") val shoppingStore: String? = null,
    @ColumnInfo(name = "created_at") val createdAt: String,
    @ColumnInfo(name = "updated_at") val updatedAt: String
)

@Entity(
    tableName = "monthly_budgets",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["category_id"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index(value = ["category_id", "month"], unique = true, name = "uq_budgets_category_month"),
        Index(value = ["month"], name = "idx_budgets_month")
    ]
)
data class MonthlyBudgetEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "category_id") val categoryId: String,
    val month: String,
    @ColumnInfo(name = "limit_paisa") val limitPaisa: Long
)

data class TransactionWithCategoryRow(
    @Embedded val transaction: TransactionEntity,
    @ColumnInfo(name = "category_name") val categoryName: String,
    @ColumnInfo(name = "category_icon") val categoryIcon: String,
    @ColumnInfo(name = "category_color_hex") val categoryColorHex: String?,
    @ColumnInfo(name = "category_archived") val categoryArchived: Int
)

data class BudgetWithCategoryRow(
    val id: String,
    @ColumnInfo(name = "category_id") val categoryId: String,
    val month: String,
    @ColumnInfo(name = "limit_paisa") val limitPaisa: Long,
    @ColumnInfo(name = "category_name") val categoryName: String,
    @ColumnInfo(name = "category_icon") val categoryIcon: String,
    @ColumnInfo(name = "category_color_hex") val categoryColorHex: String?
)

data class DailyTotalRow(
    @ColumnInfo(name = "transaction_date") val transactionDate: String,
    val type: String,
    @ColumnInfo(name = "total_paisa") val totalPaisa: Long,
    @ColumnInfo(name = "tx_count") val txCount: Int
)

data class CategorySpendAggregateRow(
    @ColumnInfo(name = "category_id") val categoryId: String,
    @ColumnInfo(name = "category_name") val categoryName: String,
    @ColumnInfo(name = "category_icon") val categoryIcon: String,
    @ColumnInfo(name = "category_color_hex") val categoryColorHex: String?,
    @ColumnInfo(name = "total_paisa") val totalPaisa: Long,
    @ColumnInfo(name = "tx_count") val txCount: Int,
    @ColumnInfo(name = "max_paisa") val maxPaisa: Long,
    @ColumnInfo(name = "min_paisa") val minPaisa: Long
)

data class ItemFrequencyRow(
    val title: String,
    @ColumnInfo(name = "category_id") val categoryId: String,
    @ColumnInfo(name = "total_paisa") val totalPaisa: Long,
    val count: Int,
    @ColumnInfo(name = "last_used_date") val lastUsedDate: String
)
