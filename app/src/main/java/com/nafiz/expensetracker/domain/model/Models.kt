package com.nafiz.expensetracker.domain.model

import kotlinx.serialization.Serializable

enum class TransactionType(val value: String) {
    INCOME("income"),
    EXPENSE("expense");

    companion object {
        fun fromValue(raw: String): TransactionType =
            entries.firstOrNull { it.value.equals(raw, ignoreCase = true) } ?: EXPENSE
    }
}

enum class PaymentMethod(val label: String) {
    CASH("Cash"),
    BANK("Bank"),
    BKASH("bKash"),
    NAGAD("Nagad"),
    ROCKET("Rocket"),
    CARD("Card"),
    OTHER("Other");

    companion object {
        fun fromLabel(raw: String): PaymentMethod =
            entries.firstOrNull { it.label.equals(raw, ignoreCase = true) } ?: OTHER
    }
}

enum class ThemePreference(val value: String, val label: String) {
    LIGHT("light", "Light"),
    DARK("dark", "Dark"),
    SYSTEM("system", "System Default");

    companion object {
        fun fromValue(raw: String): ThemePreference =
            entries.firstOrNull { it.value.equals(raw, ignoreCase = true) } ?: SYSTEM
    }
}

enum class DateFormatPreference(val pattern: String, val example: String) {
    DD_MMM_YYYY("dd MMM yyyy", "09 Dec 2026"),
    DD_MM_YYYY("dd/MM/yyyy", "09/12/2026"),
    YYYY_MM_DD("yyyy-MM-dd", "2026-12-09");

    companion object {
        fun fromPattern(raw: String): DateFormatPreference =
            entries.firstOrNull { it.pattern == raw } ?: DD_MMM_YYYY
    }
}

data class Category(
    val id: String,
    val name: String,
    val type: TransactionType,
    val icon: String,
    val colorHex: String? = null,
    val isDefault: Boolean = false,
    val isArchived: Boolean = false,
    val createdAt: String
)

data class Transaction(
    val id: String,
    val type: TransactionType,
    val amountPaisa: Long,
    val categoryId: String,
    val title: String,
    val note: String?,
    val paymentMethod: PaymentMethod,
    val transactionDate: String,
    val shoppingQuantity: String? = null,
    val shoppingStore: String? = null,
    val createdAt: String,
    val updatedAt: String
)

data class TransactionWithCategory(
    val id: String,
    val type: TransactionType,
    val amountPaisa: Long,
    val categoryId: String,
    val title: String,
    val note: String?,
    val paymentMethod: PaymentMethod,
    val transactionDate: String,
    val shoppingQuantity: String?,
    val shoppingStore: String?,
    val createdAt: String,
    val updatedAt: String,
    val categoryName: String,
    val categoryIcon: String,
    val categoryColorHex: String?,
    val categoryArchived: Boolean
)

data class MonthlyBudget(
    val id: String,
    val categoryId: String,
    val month: String,
    val limitPaisa: Long
)

data class BudgetStatus(
    val id: String,
    val categoryId: String,
    val categoryName: String,
    val categoryIcon: String,
    val categoryColorHex: String?,
    val month: String,
    val limitPaisa: Long,
    val spentPaisa: Long,
    val remainingPaisa: Long,
    val percentageUsed: Int,
    val isExceeded: Boolean,
    val isNearLimit: Boolean
)

data class CategoryBreakdownItem(
    val categoryId: String,
    val categoryName: String,
    val categoryIcon: String,
    val totalPaisa: Long,
    val percentage: Int,
    val colorHex: String
)

data class PaymentMethodBreakdownItem(
    val paymentMethod: PaymentMethod,
    val totalPaisa: Long,
    val count: Int,
    val percentage: Int
)

data class DailySpendingPoint(
    val date: String,
    val dayLabel: String,
    val totalPaisa: Long
)

data class MonthlyTrendPoint(
    val month: String,
    val label: String,
    val incomePaisa: Long,
    val expensePaisa: Long,
    val netPaisa: Long
)

data class DashboardSummary(
    val month: String,
    val totalIncomePaisa: Long,
    val totalExpensePaisa: Long,
    val remainingBalancePaisa: Long,
    val totalBudgetLimitPaisa: Long?,
    val remainingBudgetPaisa: Long?,
    val categoryBreakdown: List<CategoryBreakdownItem>,
    val recentTransactions: List<TransactionWithCategory>,
    val monthlyTrend: List<MonthlyTrendPoint>,
    val budgetAlerts: List<BudgetStatus>
)

data class MonthlyReportData(
    val month: String,
    val totalIncomePaisa: Long,
    val totalExpensePaisa: Long,
    val netCashFlowPaisa: Long,
    val categoryExpenses: List<CategoryBreakdownItem>,
    val paymentMethodBreakdown: List<PaymentMethodBreakdownItem>,
    val dailySpending: List<DailySpendingPoint>
)

data class YearlyReportData(
    val year: Int,
    val totalIncomePaisa: Long,
    val totalExpensePaisa: Long,
    val netCashFlowPaisa: Long,
    val monthlyComparison: List<MonthlyTrendPoint>,
    val highestSpendingMonth: MonthlyTrendPoint?,
    val lowestSpendingMonth: MonthlyTrendPoint?
)

enum class SuggestionSource { FREQUENT, RECENT, DEFAULT }

data class CategorySuggestionItem(
    val title: String,
    val source: SuggestionSource,
    val count: Int,
    val lastUsedDate: String? = null,
    val amountPaisa: Long? = null,
    val paymentMethod: PaymentMethod? = null
)

data class SmartTransactionSuggestion(
    val categoryId: String,
    val categoryName: String,
    val paymentMethod: PaymentMethod? = null,
    val suggestedAmountPaisa: Long? = null,
    val reason: String
)

data class FrequentTemplate(
    val title: String,
    val categoryId: String,
    val categoryName: String,
    val categoryIcon: String,
    val paymentMethod: PaymentMethod,
    val amountPaisa: Long,
    val count: Int
)

enum class InsightTone { POSITIVE, WARNING, NEUTRAL }

data class OfflineInsight(
    val title: String,
    val message: String,
    val tone: InsightTone
)

// --- Smart Spending Analytics, Daily Comparison & Expense Prediction Models ---

enum class AnalyticsPeriod(val label: String) {
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    YEARLY("Yearly")
}

data class DailyFinancialTotal(
    val date: String,
    val expensePaisa: Long,
    val incomePaisa: Long,
    val netBalancePaisa: Long,
    val expenseCount: Int,
    val incomeCount: Int
) {
    val totalTransactionCount: Int get() = expenseCount + incomeCount
}

data class DailyRangeAnalytics(
    val startDate: String,
    val endDate: String,
    val days: List<DailyFinancialTotal>,
    val totalExpensePaisa: Long,
    val totalIncomePaisa: Long,
    val netBalancePaisa: Long,
    val totalTransactions: Int,
    val averageDailyExpensePaisa: Long,
    val highestSpendingDay: DailyFinancialTotal?,
    val lowestSpendingDay: DailyFinancialTotal?
)

enum class ComparisonDirection { INCREASED, DECREASED, UNCHANGED }

data class CategoryComparisonItem(
    val categoryId: String,
    val categoryName: String,
    val categoryIcon: String,
    val colorHex: String,
    val todayPaisa: Long,
    val yesterdayPaisa: Long,
    val differencePaisa: Long,
    val percentageChange: Int?
)

data class YesterdayVsTodayComparison(
    val todayDate: String,
    val yesterdayDate: String,
    val todayExpensePaisa: Long,
    val yesterdayExpensePaisa: Long,
    val differencePaisa: Long,
    val percentageChange: Int?,
    val direction: ComparisonDirection,
    val categoryChanges: List<CategoryComparisonItem>,
    val topDriverTransactions: List<TransactionWithCategory>
)

enum class PredictionConfidence(val label: String) {
    INSUFFICIENT("Insufficient Data"),
    LOW("Low Confidence"),
    MEDIUM("Medium Confidence"),
    HIGH("High Confidence")
}

data class ExpensePrediction(
    val targetDate: String,
    val isSufficient: Boolean,
    val estimatedPaisa: Long,
    val minRangePaisa: Long,
    val maxRangePaisa: Long,
    val confidence: PredictionConfidence,
    val activeDaysIn30d: Int,
    val recent7dAvgPaisa: Long,
    val baseline30dAvgPaisa: Long,
    val weekdayAvgPaisa: Long?,
    val outlierDaysDampened: Int,
    val explanation: String
)

data class CategoryAnalyticsItem(
    val categoryId: String,
    val categoryName: String,
    val categoryIcon: String,
    val colorHex: String,
    val totalPaisa: Long,
    val previousPeriodPaisa: Long,
    val percentageOfTotal: Int,
    val transactionCount: Int,
    val averageTransactionPaisa: Long,
    val averageDailyPaisa: Long,
    val highestTransactionPaisa: Long,
    val lowestTransactionPaisa: Long,
    val changeVsPreviousPaisa: Long,
    val changePercentage: Int?
)

data class ItemSpendSummary(
    val title: String,
    val categoryId: String,
    val totalPaisa: Long,
    val count: Int,
    val lastUsedDate: String
)

data class SmartAnalyticsInsight(
    val id: String,
    val title: String,
    val message: String,
    val supportingFigure: String,
    val tone: InsightTone
)

data class UserProfileAndPreferences(
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val dateFormat: DateFormatPreference = DateFormatPreference.DD_MMM_YYYY,
    val budgetAlertThreshold: Int = 80,
    val totalMonthlyBudgetLimitPaisa: Long? = null,
    val profileName: String = "Personal Account",
    val profileSubtitle: String = "Offline Finance Tracker",
    val profileAvatarPath: String? = null,
    val savingsGoalPaisa: Long = 0L,
    val wallpaperPath: String? = null,
    val wallpaperOpacity: Float = 0.72f,
    val lastBackupAt: String? = null,
    val ignoredSuggestions: Set<String> = emptySet()
)

enum class RestoreMode { REPLACE, MERGE }

@Serializable
data class BackupPayload(
    val backupVersion: Int,
    val exportedAt: String,
    val app: String,
    val currency: String,
    val data: BackupData
)

@Serializable
data class BackupData(
    val categories: List<BackupCategory>,
    val transactions: List<BackupTransaction>,
    val monthlyBudgets: List<BackupBudget>,
    val appSettings: List<BackupSetting> = emptyList()
)

@Serializable
data class BackupCategory(
    val id: String,
    val name: String,
    val type: String,
    val icon: String,
    val colorHex: String? = null,
    val isDefault: Int = 0,
    val isArchived: Int = 0,
    val createdAt: String
)

@Serializable
data class BackupTransaction(
    val id: String,
    val type: String,
    val amountPaisa: Long,
    val categoryId: String,
    val title: String,
    val note: String? = null,
    val paymentMethod: String,
    val transactionDate: String,
    val shoppingQuantity: String? = null,
    val shoppingStore: String? = null,
    val createdAt: String,
    val updatedAt: String
)

@Serializable
data class BackupBudget(
    val id: String,
    val categoryId: String,
    val month: String,
    val limitPaisa: Long
)

@Serializable
data class BackupSetting(
    val key: String,
    val value: String
)
