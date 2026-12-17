package com.nafiz.expensetracker.data.repository

import androidx.room.withTransaction
import com.nafiz.expensetracker.core.common.Constants
import com.nafiz.expensetracker.core.common.CurrencyUtils
import com.nafiz.expensetracker.core.common.DateUtils
import com.nafiz.expensetracker.core.database.AppDatabase
import com.nafiz.expensetracker.core.database.CategoryDao
import com.nafiz.expensetracker.core.database.CategoryEntity
import com.nafiz.expensetracker.core.database.DatabaseSeeder
import com.nafiz.expensetracker.core.database.MonthlyBudgetDao
import com.nafiz.expensetracker.core.database.MonthlyBudgetEntity
import com.nafiz.expensetracker.core.database.TransactionDao
import com.nafiz.expensetracker.core.database.TransactionEntity
import com.nafiz.expensetracker.core.datastore.UserPreferencesDataStore
import com.nafiz.expensetracker.domain.model.BackupBudget
import com.nafiz.expensetracker.domain.model.BackupCategory
import com.nafiz.expensetracker.domain.model.BackupData
import com.nafiz.expensetracker.domain.model.BackupPayload
import com.nafiz.expensetracker.domain.model.BackupSetting
import com.nafiz.expensetracker.domain.model.BackupTransaction
import com.nafiz.expensetracker.domain.model.DateFormatPreference
import com.nafiz.expensetracker.domain.model.PaymentMethod
import com.nafiz.expensetracker.domain.model.RestoreMode
import com.nafiz.expensetracker.domain.model.ThemePreference
import com.nafiz.expensetracker.domain.model.TransactionType
import com.nafiz.expensetracker.domain.repository.BackupRepository
import com.nafiz.expensetracker.domain.repository.RestoreSummary
import kotlinx.coroutines.flow.first
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BackupRepositoryImpl @Inject constructor(
    private val database: AppDatabase,
    private val categoryDao: CategoryDao,
    private val transactionDao: TransactionDao,
    private val budgetDao: MonthlyBudgetDao,
    private val preferencesDataStore: UserPreferencesDataStore
) : BackupRepository {

    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        encodeDefaults = true
    }

    override suspend fun createBackupPayload(): BackupPayload {
        val categories = categoryDao.getAllSync().map {
            BackupCategory(
                id = it.id,
                name = it.name,
                type = it.type,
                icon = it.icon,
                colorHex = it.colorHex,
                isDefault = it.isDefault,
                isArchived = it.isArchived,
                createdAt = it.createdAt
            )
        }
        val transactions = transactionDao.getAllSync().map {
            BackupTransaction(
                id = it.id,
                type = it.type,
                amountPaisa = it.amountPaisa,
                categoryId = it.categoryId,
                title = it.title,
                note = it.note,
                paymentMethod = it.paymentMethod,
                transactionDate = it.transactionDate,
                shoppingQuantity = it.shoppingQuantity,
                shoppingStore = it.shoppingStore,
                createdAt = it.createdAt,
                updatedAt = it.updatedAt
            )
        }
        val budgets = budgetDao.getAllSync().map {
            BackupBudget(
                id = it.id,
                categoryId = it.categoryId,
                month = it.month,
                limitPaisa = it.limitPaisa
            )
        }
        val prefs = preferencesDataStore.preferencesFlow.first()
        val settings = listOf(
            BackupSetting("theme_preference", prefs.themePreference.value),
            BackupSetting("date_format", prefs.dateFormat.pattern),
            BackupSetting("budget_alert_threshold", prefs.budgetAlertThreshold.toString()),
            BackupSetting("profile_name", prefs.profileName),
            BackupSetting("profile_subtitle", prefs.profileSubtitle),
            BackupSetting("profile_savings_goal_paisa", prefs.savingsGoalPaisa.toString())
        )

        val now = DateUtils.getNowIsoTimestamp()
        preferencesDataStore.setLastBackupAt(now)

        return BackupPayload(
            backupVersion = Constants.BACKUP_SCHEMA_VERSION,
            exportedAt = now,
            app = Constants.APP_NAME,
            currency = Constants.CURRENCY_CODE,
            data = BackupData(
                categories = categories,
                transactions = transactions,
                monthlyBudgets = budgets,
                appSettings = settings
            )
        )
    }

    override fun parseAndValidateBackupJson(rawJson: String): BackupPayload {
        require(rawJson.length <= Constants.MAX_BACKUP_BYTES) {
            "Backup file exceeds the 10 MB safety limit."
        }
        val payload = try {
            json.decodeFromString<BackupPayload>(rawJson)
        } catch (e: Exception) {
            throw IllegalArgumentException("Invalid backup JSON format: ${e.localizedMessage}")
        }

        require(payload.backupVersion == Constants.BACKUP_SCHEMA_VERSION) {
            "Unsupported backup version: ${payload.backupVersion}."
        }
        require(payload.currency == Constants.CURRENCY_CODE) {
            "Unsupported backup currency: ${payload.currency} (expected BDT)."
        }

        val categoryMap = payload.data.categories.associateBy { it.id }

        for (cat in payload.data.categories) {
            require(cat.id.isNotBlank() && cat.name.isNotBlank()) { "Invalid category entry in backup." }
            require(cat.type == "income" || cat.type == "expense") {
                "Invalid category type '${cat.type}' for '${cat.name}'."
            }
        }

        for (tx in payload.data.transactions) {
            require(tx.amountPaisa > 0L) { "Transaction '${tx.title}' has invalid amount." }
            require(DateUtils.isValidIsoDate(tx.transactionDate)) {
                "Transaction '${tx.title}' has invalid date '${tx.transactionDate}'."
            }
            val cat = categoryMap[tx.categoryId]
                ?: throw IllegalArgumentException("Transaction '${tx.title}' references missing category '${tx.categoryId}'.")
            require(cat.type == tx.type) {
                "Transaction '${tx.title}' type (${tx.type}) does not match category '${cat.name}' (${cat.type})."
            }
        }

        for (budget in payload.data.monthlyBudgets) {
            require(budget.limitPaisa > 0L) { "Budget for ${budget.month} has invalid limit." }
            require(DateUtils.isValidMonthKey(budget.month)) { "Invalid budget month '${budget.month}'." }
            val cat = categoryMap[budget.categoryId]
                ?: throw IllegalArgumentException("Budget for ${budget.month} references missing category '${budget.categoryId}'.")
            require(cat.type == "expense") {
                "Budget for ${budget.month} references non-expense category '${cat.name}'."
            }
        }

        return payload
    }

    override suspend fun restoreBackup(payload: BackupPayload, mode: RestoreMode): RestoreSummary {
        val categoryEntities = payload.data.categories.map {
            CategoryEntity(
                id = it.id,
                name = it.name,
                type = it.type,
                icon = it.icon,
                colorHex = it.colorHex,
                isDefault = it.isDefault,
                isArchived = it.isArchived,
                createdAt = it.createdAt
            )
        }
        val txEntities = payload.data.transactions.map {
            TransactionEntity(
                id = it.id,
                type = it.type,
                amountPaisa = it.amountPaisa,
                categoryId = it.categoryId,
                title = it.title,
                note = it.note,
                paymentMethod = PaymentMethod.fromLabel(it.paymentMethod).label,
                transactionDate = it.transactionDate,
                shoppingQuantity = it.shoppingQuantity,
                shoppingStore = it.shoppingStore,
                createdAt = it.createdAt,
                updatedAt = it.updatedAt
            )
        }
        val budgetEntities = payload.data.monthlyBudgets.map {
            MonthlyBudgetEntity(
                id = it.id,
                categoryId = it.categoryId,
                month = it.month,
                limitPaisa = it.limitPaisa
            )
        }

        database.withTransaction {
            if (mode == RestoreMode.REPLACE) {
                budgetDao.deleteAll()
                transactionDao.deleteAll()
                categoryDao.deleteAll()

                categoryDao.insertAllReplace(categoryEntities)
                transactionDao.insertAllReplace(txEntities)
                budgetDao.insertAllReplace(budgetEntities)
            } else {
                categoryEntities.forEach { categoryDao.insertIgnore(it) }
                txEntities.forEach { transactionDao.insertIgnore(it) }
                budgetEntities.forEach { budgetDao.insertIgnore(it) }
            }
            DatabaseSeeder.seedDefaultCategories(categoryDao)
        }

        // Apply portable settings
        for (setting in payload.data.appSettings) {
            when (setting.key) {
                "theme_preference" -> preferencesDataStore.setThemePreference(ThemePreference.fromValue(setting.value))
                "date_format" -> preferencesDataStore.setDateFormat(DateFormatPreference.fromPattern(setting.value))
                "budget_alert_threshold" -> setting.value.toIntOrNull()?.let {
                    preferencesDataStore.setBudgetAlertThreshold(it)
                }
            }
        }

        return RestoreSummary(
            categoriesCount = categoryEntities.size,
            transactionsCount = txEntities.size,
            budgetsCount = budgetEntities.size
        )
    }

    fun encodeBackupToJson(payload: BackupPayload): String = json.encodeToString(payload)

    override suspend fun generateTransactionsCsv(dateFormatPattern: String): String {
        val datePref = DateFormatPreference.fromPattern(dateFormatPattern)
        val categoriesById = categoryDao.getAllSync().associateBy { it.id }
        val txs = transactionDao.getAllSync()

        val header = "Date,Type,Title,Category,Amount,Payment Method,Quantity,Store,Note"
        val lines = txs.map { tx ->
            val catName = categoriesById[tx.categoryId]?.name ?: "Unknown"
            val typeLabel = if (tx.type == TransactionType.INCOME.value) "Income" else "Expense"
            listOf(
                DateUtils.formatDisplayDate(tx.transactionDate, datePref),
                typeLabel,
                tx.title,
                catName,
                CurrencyUtils.paisaToTakaInput(tx.amountPaisa),
                tx.paymentMethod,
                tx.shoppingQuantity.orEmpty(),
                tx.shoppingStore.orEmpty(),
                tx.note.orEmpty()
            ).joinToString(",") { escapeCsvCell(it) }
        }
        return "\uFEFF" + (listOf(header) + lines).joinToString("\r\n")
    }

    private fun escapeCsvCell(value: String): String {
        val needsQuotes = value.any { it == ',' || it == '"' || it == '\r' || it == '\n' }
        val escaped = value.replace("\"", "\"\"")
        return if (needsQuotes) "\"$escaped\"" else escaped
    }
}
