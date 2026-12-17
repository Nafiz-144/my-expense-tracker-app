package com.nafiz.expensetracker.core.database

import com.nafiz.expensetracker.core.common.DateUtils

object DatabaseSeeder {

    data class DefaultCategorySeed(
        val id: String,
        val name: String,
        val type: String,
        val icon: String,
        val colorHex: String
    )

    val DEFAULT_CATEGORIES: List<DefaultCategorySeed> = listOf(
        // Income
        DefaultCategorySeed("cat-inc-salary", "Salary", "income", "wallet", "#16A085"),
        DefaultCategorySeed("cat-inc-freelancing", "Freelancing", "income", "laptop", "#229ED9"),
        DefaultCategorySeed("cat-inc-business", "Business", "income", "store", "#8B6FC0"),
        DefaultCategorySeed("cat-inc-gift", "Gift", "income", "gift", "#E9A23B"),
        DefaultCategorySeed("cat-inc-other", "Other Income", "income", "coins", "#64748B"),

        // Expense
        DefaultCategorySeed("cat-exp-food", "Food", "expense", "utensils", "#E76F51"),
        DefaultCategorySeed("cat-exp-shopping", "Shopping", "expense", "shopping-bag", "#8B6FC0"),
        DefaultCategorySeed("cat-exp-transport", "Transport", "expense", "car", "#229ED9"),
        DefaultCategorySeed("cat-exp-education", "Education", "expense", "graduation-cap", "#16A085"),
        DefaultCategorySeed("cat-exp-medical", "Medical", "expense", "heart-pulse", "#E11D48"),
        DefaultCategorySeed("cat-exp-internet", "Internet", "expense", "wifi", "#0EA5E9"),
        DefaultCategorySeed("cat-exp-entertainment", "Entertainment", "expense", "film", "#A78BFA"),
        DefaultCategorySeed("cat-exp-mobile", "Mobile Recharge", "expense", "smartphone", "#2AA198"),
        DefaultCategorySeed("cat-exp-electricity", "Electricity", "expense", "zap", "#E9A23B"),
        DefaultCategorySeed("cat-exp-rent", "Rent", "expense", "home", "#F4A261"),
        DefaultCategorySeed("cat-exp-personal", "Personal Care", "expense", "user", "#38BDF8"),
        DefaultCategorySeed("cat-exp-travel", "Travel", "expense", "plane", "#F59E0B"),
        DefaultCategorySeed("cat-exp-other", "Other", "expense", "tag", "#64748B")
    )

    suspend fun seedDefaultCategories(categoryDao: CategoryDao) {
        val now = DateUtils.getNowIsoTimestamp()
        for (item in DEFAULT_CATEGORIES) {
            categoryDao.insertIgnore(
                CategoryEntity(
                    id = item.id,
                    name = item.name,
                    type = item.type,
                    icon = item.icon,
                    colorHex = item.colorHex,
                    isDefault = 1,
                    isArchived = 0,
                    createdAt = now
                )
            )
        }
    }
}
