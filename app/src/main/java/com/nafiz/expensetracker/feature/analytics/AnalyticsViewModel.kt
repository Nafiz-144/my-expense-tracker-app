package com.nafiz.expensetracker.feature.analytics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nafiz.expensetracker.core.common.DateUtils
import com.nafiz.expensetracker.core.datastore.UserPreferencesDataStore
import com.nafiz.expensetracker.domain.model.AnalyticsPeriod
import com.nafiz.expensetracker.domain.model.CategoryAnalyticsItem
import com.nafiz.expensetracker.domain.model.DailyRangeAnalytics
import com.nafiz.expensetracker.domain.model.DateFormatPreference
import com.nafiz.expensetracker.domain.model.ExpensePrediction
import com.nafiz.expensetracker.domain.model.ItemSpendSummary
import com.nafiz.expensetracker.domain.model.SmartAnalyticsInsight
import com.nafiz.expensetracker.domain.model.TransactionType
import com.nafiz.expensetracker.domain.model.TransactionWithCategory
import com.nafiz.expensetracker.domain.model.YesterdayVsTodayComparison
import com.nafiz.expensetracker.domain.repository.TransactionRepository
import com.nafiz.expensetracker.domain.usecase.DailyAnalyticsEngine
import com.nafiz.expensetracker.domain.usecase.ExpensePredictionEngine
import com.nafiz.expensetracker.domain.usecase.SmartInsightsEngine
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import javax.inject.Inject

data class AnalyticsUiState(
    val isLoading: Boolean = true,
    val period: AnalyticsPeriod = AnalyticsPeriod.MONTHLY,
    val anchorDate: String = LocalDate.now().toString(),
    val selectedDate: String = LocalDate.now().toString(),
    val periodLabel: String = "",
    val dateFormat: DateFormatPreference = DateFormatPreference.DD_MMM_YYYY,
    val dailyRangeAnalytics: DailyRangeAnalytics? = null,
    val selectedDateTransactions: List<TransactionWithCategory> = emptyList(),
    val yesterdayVsToday: YesterdayVsTodayComparison? = null,
    val tomorrowPrediction: ExpensePrediction? = null,
    val categoryAnalytics: List<CategoryAnalyticsItem> = emptyList(),
    val frequentItems: List<ItemSpendSummary> = emptyList(),
    val insights: List<SmartAnalyticsInsight> = emptyList(),
    val selectedCategoryId: String? = null,
    val selectedCategoryTransactions: List<TransactionWithCategory> = emptyList()
)

private data class PeriodWindow(
    val startDate: String,
    val endDate: String,
    val prevStartDate: String,
    val prevEndDate: String,
    val label: String,
    val daysCount: Long
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class AnalyticsViewModel @Inject constructor(
    private val transactionRepository: TransactionRepository,
    preferencesDataStore: UserPreferencesDataStore
) : ViewModel() {

    private val _period = MutableStateFlow(AnalyticsPeriod.MONTHLY)
    private val _anchorDate = MutableStateFlow(LocalDate.now())
    private val _selectedDate = MutableStateFlow(LocalDate.now())
    private val _selectedCategoryId = MutableStateFlow<String?>(null)

    private val today = LocalDate.now()
    private val yesterday = today.minusDays(1)
    private val predictionStart = today.minusDays(29)

    private val periodWindowFlow = combine(_period, _anchorDate) { period, anchor ->
        computePeriodWindow(period, anchor)
    }

    private val dailyRangeFlow = periodWindowFlow.flatMapLatest { win ->
        transactionRepository.observeDailyTotalsInRange(win.startDate, win.endDate)
            .combine(kotlinx.coroutines.flow.flowOf(win)) { rows, w ->
                DailyAnalyticsEngine.buildDailyRangeAnalytics(w.startDate, w.endDate, rows)
            }
    }

    private val selectedDateTxFlow = _selectedDate.flatMapLatest { date ->
        transactionRepository.observeForDate(date.toString())
    }

    private val yesterdayVsTodayFlow = transactionRepository
        .observeForDateRange(yesterday.toString(), today.toString())
        .combine(kotlinx.coroutines.flow.flowOf(today)) { txs, refToday ->
            DailyAnalyticsEngine.buildYesterdayVsTodayComparison(
                todayDate = refToday.toString(),
                yesterdayDate = refToday.minusDays(1).toString(),
                twoDayTransactions = txs
            )
        }

    private val predictionFlow = transactionRepository
        .observeDailyTotalsInRange(predictionStart.toString(), today.toString())
        .combine(kotlinx.coroutines.flow.flowOf(today)) { rows, refToday ->
            ExpensePredictionEngine.predictTomorrowExpense(refToday, rows)
        }

    private val categoryAnalyticsFlow = periodWindowFlow.flatMapLatest { win ->
        combine(
            transactionRepository.observeCategorySpendInRange(win.startDate, win.endDate),
            transactionRepository.observeCategorySpendInRange(win.prevStartDate, win.prevEndDate)
        ) { current, previous ->
            DailyAnalyticsEngine.buildCategoryAnalytics(current, previous, win.daysCount)
        }
    }

    private val frequentItemsFlow = periodWindowFlow.flatMapLatest { win ->
        transactionRepository.observeItemSpendingInRange(win.startDate, win.endDate, limit = 20)
            .combine(kotlinx.coroutines.flow.flowOf(Unit)) { rows, _ ->
                rows.map {
                    ItemSpendSummary(
                        title = it.title,
                        categoryId = it.categoryId,
                        totalPaisa = it.totalPaisa,
                        count = it.count,
                        lastUsedDate = it.lastUsedDate
                    )
                }
            }
    }

    private val selectedCategoryTxFlow = combine(periodWindowFlow, _selectedCategoryId) { win, catId ->
        win to catId
    }.flatMapLatest { (win, catId) ->
        if (catId == null) {
            kotlinx.coroutines.flow.flowOf(emptyList())
        } else {
            transactionRepository.observeForDateRange(win.startDate, win.endDate)
                .combine(kotlinx.coroutines.flow.flowOf(catId)) { txs, id ->
                    txs.filter { it.categoryId == id && it.type == TransactionType.EXPENSE }
                }
        }
    }

    val uiState: StateFlow<AnalyticsUiState> = combine(
        _period,
        _anchorDate,
        _selectedDate,
        periodWindowFlow,
        preferencesDataStore.preferencesFlow,
        dailyRangeFlow,
        selectedDateTxFlow,
        yesterdayVsTodayFlow,
        predictionFlow,
        categoryAnalyticsFlow,
        frequentItemsFlow,
        _selectedCategoryId,
        selectedCategoryTxFlow
    ) { values ->
        val period = values[0] as AnalyticsPeriod
        val anchor = values[1] as LocalDate
        val selectedDate = values[2] as LocalDate
        val window = values[3] as PeriodWindow
        val prefs = values[4] as com.nafiz.expensetracker.domain.model.UserProfileAndPreferences
        val dailyRange = values[5] as DailyRangeAnalytics
        @Suppress("UNCHECKED_CAST")
        val selectedDateTx = values[6] as List<TransactionWithCategory>
        val comparison = values[7] as YesterdayVsTodayComparison
        val prediction = values[8] as ExpensePrediction
        @Suppress("UNCHECKED_CAST")
        val catAnalytics = values[9] as List<CategoryAnalyticsItem>
        @Suppress("UNCHECKED_CAST")
        val items = values[10] as List<ItemSpendSummary>
        val selectedCatId = values[11] as String?
        @Suppress("UNCHECKED_CAST")
        val selectedCatTx = values[12] as List<TransactionWithCategory>

        val insights = SmartInsightsEngine.generateInsights(
            dailyAnalytics = dailyRange,
            categoryAnalytics = catAnalytics,
            frequentItems = items,
            dateFormat = prefs.dateFormat
        )

        AnalyticsUiState(
            isLoading = false,
            period = period,
            anchorDate = anchor.toString(),
            selectedDate = selectedDate.toString(),
            periodLabel = window.label,
            dateFormat = prefs.dateFormat,
            dailyRangeAnalytics = dailyRange,
            selectedDateTransactions = selectedDateTx,
            yesterdayVsToday = comparison,
            tomorrowPrediction = prediction,
            categoryAnalytics = catAnalytics,
            frequentItems = items,
            insights = insights,
            selectedCategoryId = selectedCatId,
            selectedCategoryTransactions = selectedCatTx
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AnalyticsUiState()
    )

    fun setPeriod(period: AnalyticsPeriod) {
        _period.value = period
    }

    fun previousPeriod() {
        val current = _anchorDate.value
        val next = when (_period.value) {
            AnalyticsPeriod.DAILY -> current.minusDays(1)
            AnalyticsPeriod.WEEKLY -> current.minusWeeks(1)
            AnalyticsPeriod.MONTHLY -> current.minusMonths(1)
            AnalyticsPeriod.YEARLY -> current.minusYears(1)
        }
        _anchorDate.value = next
        if (_period.value == AnalyticsPeriod.DAILY) {
            _selectedDate.value = next
        }
    }

    fun nextPeriod() {
        val current = _anchorDate.value
        val next = when (_period.value) {
            AnalyticsPeriod.DAILY -> current.plusDays(1)
            AnalyticsPeriod.WEEKLY -> current.plusWeeks(1)
            AnalyticsPeriod.MONTHLY -> current.plusMonths(1)
            AnalyticsPeriod.YEARLY -> current.plusYears(1)
        }
        _anchorDate.value = next
        if (_period.value == AnalyticsPeriod.DAILY) {
            _selectedDate.value = next
        }
    }

    fun selectDate(dateKey: String) {
        runCatching { LocalDate.parse(dateKey) }.getOrNull()?.let { parsed ->
            _selectedDate.value = parsed
        }
    }

    fun previousSelectedDate() {
        _selectedDate.value = _selectedDate.value.minusDays(1)
    }

    fun nextSelectedDate() {
        _selectedDate.value = _selectedDate.value.plusDays(1)
    }

    fun selectCategory(categoryId: String?) {
        _selectedCategoryId.value = if (_selectedCategoryId.value == categoryId) null else categoryId
    }

    private fun computePeriodWindow(period: AnalyticsPeriod, anchor: LocalDate): PeriodWindow {
        return when (period) {
            AnalyticsPeriod.DAILY -> {
                val start = anchor
                val end = anchor
                val prev = anchor.minusDays(1)
                PeriodWindow(
                    startDate = start.toString(),
                    endDate = end.toString(),
                    prevStartDate = prev.toString(),
                    prevEndDate = prev.toString(),
                    label = DateUtils.formatDisplayDate(start.toString(), DateFormatPreference.DD_MMM_YYYY),
                    daysCount = 1L
                )
            }
            AnalyticsPeriod.WEEKLY -> {
                val start = anchor.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                val end = start.plusDays(6)
                val prevStart = start.minusWeeks(1)
                val prevEnd = prevStart.plusDays(6)
                PeriodWindow(
                    startDate = start.toString(),
                    endDate = end.toString(),
                    prevStartDate = prevStart.toString(),
                    prevEndDate = prevEnd.toString(),
                    label = "${DateUtils.formatDisplayDate(start.toString(), DateFormatPreference.DD_MMM_YYYY)} – ${DateUtils.formatDisplayDate(end.toString(), DateFormatPreference.DD_MMM_YYYY)}",
                    daysCount = 7L
                )
            }
            AnalyticsPeriod.MONTHLY -> {
                val start = anchor.withDayOfMonth(1)
                val end = anchor.withDayOfMonth(anchor.lengthOfMonth())
                val prevMonth = anchor.minusMonths(1)
                val prevStart = prevMonth.withDayOfMonth(1)
                val prevEnd = prevMonth.withDayOfMonth(prevMonth.lengthOfMonth())
                val monthKey = "${anchor.year}-${anchor.monthValue.toString().padStart(2, '0')}"
                PeriodWindow(
                    startDate = start.toString(),
                    endDate = end.toString(),
                    prevStartDate = prevStart.toString(),
                    prevEndDate = prevEnd.toString(),
                    label = DateUtils.formatMonthLabel(monthKey),
                    daysCount = (ChronoUnit.DAYS.between(start, end) + 1L)
                )
            }
            AnalyticsPeriod.YEARLY -> {
                val start = LocalDate.of(anchor.year, 1, 1)
                val end = LocalDate.of(anchor.year, 12, 31)
                val prevStart = LocalDate.of(anchor.year - 1, 1, 1)
                val prevEnd = LocalDate.of(anchor.year - 1, 12, 31)
                PeriodWindow(
                    startDate = start.toString(),
                    endDate = end.toString(),
                    prevStartDate = prevStart.toString(),
                    prevEndDate = prevEnd.toString(),
                    label = anchor.year.toString(),
                    daysCount = (ChronoUnit.DAYS.between(start, end) + 1L)
                )
            }
        }
    }
}
