package com.nafiz.expensetracker.feature.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nafiz.expensetracker.core.common.DateUtils
import com.nafiz.expensetracker.core.datastore.UserPreferencesDataStore
import com.nafiz.expensetracker.domain.model.DailyFinancialTotal
import com.nafiz.expensetracker.domain.model.DashboardSummary
import com.nafiz.expensetracker.domain.model.OfflineInsight
import com.nafiz.expensetracker.domain.model.TransactionType
import com.nafiz.expensetracker.domain.model.UserProfileAndPreferences
import com.nafiz.expensetracker.domain.repository.BudgetRepository
import com.nafiz.expensetracker.domain.repository.TransactionRepository
import com.nafiz.expensetracker.domain.usecase.BuildDashboardSummaryUseCase
import com.nafiz.expensetracker.domain.usecase.DailyAnalyticsEngine
import com.nafiz.expensetracker.domain.usecase.SuggestionEngine
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject

enum class SpendFrequencyPeriod(val label: String) {
    TODAY("Today"),
    WEEK("Week"),
    MONTH("Month"),
    YEAR("Year")
}

data class DashboardUiState(
    val selectedMonth: String = DateUtils.getCurrentBangladeshMonth(),
    val summary: DashboardSummary? = null,
    val dailyTrend: List<DailyFinancialTotal> = emptyList(),
    val spendFrequencyPeriod: SpendFrequencyPeriod = SpendFrequencyPeriod.TODAY,
    val spendFrequencyPoints: List<Long> = emptyList(),
    val insight: OfflineInsight? = null,
    val prefs: UserProfileAndPreferences = UserProfileAndPreferences(),
    val isLoading: Boolean = true
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val transactionRepository: TransactionRepository,
    private val budgetRepository: BudgetRepository,
    private val preferencesDataStore: UserPreferencesDataStore,
    private val buildDashboardSummary: BuildDashboardSummaryUseCase,
    private val suggestionEngine: SuggestionEngine
) : ViewModel() {

    private val selectedMonthFlow = MutableStateFlow(DateUtils.getCurrentBangladeshMonth())
    private val spendFrequencyPeriodFlow = MutableStateFlow(SpendFrequencyPeriod.TODAY)

    val uiState: StateFlow<DashboardUiState> = combine(
        selectedMonthFlow,
        spendFrequencyPeriodFlow,
        preferencesDataStore.preferencesFlow
    ) { month, freqPeriod, prefs -> Triple(month, freqPeriod, prefs) }
        .flatMapLatest { (month, freqPeriod, prefs) ->
            val ym = runCatching { YearMonth.parse(month) }.getOrElse { YearMonth.now() }
            val monthStart = ym.atDay(1).toString()
            val monthEnd = ym.atEndOfMonth().toString()
            combine(
                transactionRepository.observeAll(),
                transactionRepository.observeDailyTotalsInRange(monthStart, monthEnd),
                budgetRepository.observeBudgetsWithUsage(month, prefs.budgetAlertThreshold)
            ) { allTxs, dailyRows, budgets ->
                val summary = buildDashboardSummary(
                    month = month,
                    allTransactions = allTxs,
                    budgets = budgets,
                    totalMonthlyLimitPaisa = prefs.totalMonthlyBudgetLimitPaisa
                )
                val dailyAnalytics = DailyAnalyticsEngine.buildDailyRangeAnalytics(
                    startDate = monthStart,
                    endDate = monthEnd,
                    rows = dailyRows
                )
                val freqPoints = computeSpendFrequencyPoints(freqPeriod, allTxs, dailyAnalytics.days)
                val insight = suggestionEngine.getOfflineInsight(month, allTxs)
                DashboardUiState(
                    selectedMonth = month,
                    summary = summary,
                    dailyTrend = dailyAnalytics.days,
                    spendFrequencyPeriod = freqPeriod,
                    spendFrequencyPoints = freqPoints,
                    insight = insight,
                    prefs = prefs,
                    isLoading = false
                )
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = DashboardUiState()
        )

    fun setSpendFrequencyPeriod(period: SpendFrequencyPeriod) {
        spendFrequencyPeriodFlow.value = period
    }

    private fun computeSpendFrequencyPoints(
        period: SpendFrequencyPeriod,
        allTxs: List<com.nafiz.expensetracker.domain.model.TransactionWithCategory>,
        monthDays: List<DailyFinancialTotal>
    ): List<Long> {
        val today = LocalDate.now()
        return when (period) {
            SpendFrequencyPeriod.TODAY -> {
                val todayStr = today.toString()
                val todayExpenses = allTxs
                    .filter { it.type == TransactionType.EXPENSE && it.transactionDate == todayStr }
                    .reversed()
                    .map { it.amountPaisa }
                if (todayExpenses.size == 1) listOf(0L, todayExpenses.first()) else todayExpenses
            }
            SpendFrequencyPeriod.WEEK -> {
                val start = today.minusDays(6)
                (0..6).map { offset ->
                    val d = start.plusDays(offset.toLong()).toString()
                    allTxs.filter { it.type == TransactionType.EXPENSE && it.transactionDate == d }
                        .sumOf { it.amountPaisa }
                }
            }
            SpendFrequencyPeriod.MONTH -> {
                monthDays.map { it.expensePaisa }
            }
            SpendFrequencyPeriod.YEAR -> {
                val yearPrefix = today.year.toString()
                (1..12).map { m ->
                    val mPrefix = "$yearPrefix-${m.toString().padStart(2, '0')}"
                    allTxs.filter { it.type == TransactionType.EXPENSE && it.transactionDate.startsWith(mPrefix) }
                        .sumOf { it.amountPaisa }
                }
            }
        }
    }

    fun previousMonth() {
        selectedMonthFlow.value = DateUtils.shiftMonth(selectedMonthFlow.value, -1)
    }

    fun nextMonth() {
        selectedMonthFlow.value = DateUtils.shiftMonth(selectedMonthFlow.value, 1)
    }
}
