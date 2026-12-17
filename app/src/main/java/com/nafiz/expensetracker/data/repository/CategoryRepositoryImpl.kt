package com.nafiz.expensetracker.data.repository

import com.nafiz.expensetracker.core.common.DateUtils
import com.nafiz.expensetracker.core.database.CategoryDao
import com.nafiz.expensetracker.core.database.CategoryEntity
import com.nafiz.expensetracker.core.database.DatabaseSeeder
import com.nafiz.expensetracker.domain.model.Category
import com.nafiz.expensetracker.domain.model.TransactionType
import com.nafiz.expensetracker.domain.repository.CategoryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CategoryRepositoryImpl @Inject constructor(
    private val categoryDao: CategoryDao
) : CategoryRepository {

    override fun observeCategories(type: TransactionType?, includeArchived: Boolean): Flow<List<Category>> =
        categoryDao.observeCategories(type?.value, includeArchived).map { rows ->
            rows.map { it.toDomain() }
        }

    override suspend fun getAll(includeArchived: Boolean): List<Category> =
        categoryDao.getAllSync()
            .filter { includeArchived || it.isArchived == 0 }
            .map { it.toDomain() }

    override suspend fun ensureDefaultCategoriesSeeded() {
        val all = categoryDao.getAllSync()
        val hasActiveExpense = all.any { it.isArchived == 0 && it.type.equals("expense", ignoreCase = true) }
        val hasActiveIncome = all.any { it.isArchived == 0 && it.type.equals("income", ignoreCase = true) }
        if (!hasActiveExpense || !hasActiveIncome) {
            DatabaseSeeder.seedDefaultCategories(categoryDao)
            // If default categories already existed but were archived, unarchive them so the user isn't blocked
            if (!hasActiveExpense) {
                all.filter { it.type.equals("expense", ignoreCase = true) && it.isArchived != 0 }
                    .forEach { categoryDao.setArchived(it.id, 0) }
            }
            if (!hasActiveIncome) {
                all.filter { it.type.equals("income", ignoreCase = true) && it.isArchived != 0 }
                    .forEach { categoryDao.setArchived(it.id, 0) }
            }
        }
    }

    override suspend fun getById(id: String): Category? =
        categoryDao.getById(id)?.toDomain()

    override suspend fun create(
        name: String,
        type: TransactionType,
        icon: String,
        colorHex: String?
    ): Category {
        val trimmed = name.trim()
        require(trimmed.isNotEmpty()) { "Category name cannot be empty." }
        require(categoryDao.countByName(type.value, trimmed) == 0) {
            "A ${type.value} category named \"$trimmed\" already exists."
        }
        val entity = CategoryEntity(
            id = UUID.randomUUID().toString(),
            name = trimmed,
            type = type.value,
            icon = icon.trim().ifEmpty { "tag" },
            colorHex = colorHex,
            isDefault = 0,
            isArchived = 0,
            createdAt = DateUtils.getNowIsoTimestamp()
        )
        categoryDao.insertIgnore(entity)
        return entity.toDomain()
    }

    override suspend fun update(id: String, name: String, icon: String, colorHex: String?): Category {
        val current = categoryDao.getById(id) ?: throw IllegalArgumentException("Category not found.")
        val trimmed = name.trim()
        require(trimmed.isNotEmpty()) { "Category name cannot be empty." }
        require(categoryDao.countByName(current.type, trimmed, excludeId = id) == 0) {
            "Another ${current.type} category named \"$trimmed\" already exists."
        }
        val updated = current.copy(
            name = trimmed,
            icon = icon.trim().ifEmpty { current.icon },
            colorHex = colorHex
        )
        categoryDao.update(updated)
        return updated.toDomain()
    }

    override suspend fun setArchived(id: String, archived: Boolean) {
        categoryDao.getById(id) ?: throw IllegalArgumentException("Category not found.")
        categoryDao.setArchived(id, if (archived) 1 else 0)
    }

    override suspend fun deleteIfUnused(id: String) {
        val current = categoryDao.getById(id) ?: throw IllegalArgumentException("Category not found.")
        require(current.isDefault == 0) { "Default categories cannot be deleted. Archive instead." }
        require(categoryDao.countTransactionRefs(id) == 0) {
            "Cannot delete a category that has transactions. Archive it instead."
        }
        require(categoryDao.countBudgetRefs(id) == 0) {
            "Cannot delete a category with monthly budgets. Archive it instead."
        }
        categoryDao.deleteById(id)
    }
}

internal fun CategoryEntity.toDomain(): Category = Category(
    id = id,
    name = name,
    type = TransactionType.fromValue(type),
    icon = icon,
    colorHex = colorHex,
    isDefault = isDefault == 1,
    isArchived = isArchived == 1,
    createdAt = createdAt
)
