package com.nafiz.expensetracker.feature.reports

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nafiz.expensetracker.core.common.DateUtils
import com.nafiz.expensetracker.domain.model.MonthlyReportData
import com.nafiz.expensetracker.domain.model.YearlyReportData
import com.nafiz.expensetracker.domain.repository.TransactionRepository
import com.nafiz.expensetracker.domain.usecase.BuildReportsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.Year
import javax.inject.Inject

enum class ReportPeriod { MONTHLY, YEARLY }

data class ReportsUiState(
    val period: ReportPeriod = ReportPeriod.MONTHLY,
    val selectedMonth: String = DateUtils.getCurrentBangladeshMonth(),
    val selectedYear: Int = Year.now(DateUtils.bangladeshZone).value,
    val monthlyReport: MonthlyReportData? = null,
    val yearlyReport: YearlyReportData? = null
)

@HiltViewModel
class ReportsViewModel @Inject constructor(
    transactionRepository: TransactionRepository,
    private val buildReports: BuildReportsUseCase
) : ViewModel() {

    private val periodFlow = MutableStateFlow(ReportPeriod.MONTHLY)
    private val monthFlow = MutableStateFlow(DateUtils.getCurrentBangladeshMonth())
    private val yearFlow = MutableStateFlow(Year.now(DateUtils.bangladeshZone).value)

    val uiState: StateFlow<ReportsUiState> = combine(
        transactionRepository.observeAll(),
        periodFlow,
        monthFlow,
        yearFlow
    ) { allTxs, period, month, year ->
        ReportsUiState(
            period = period,
            selectedMonth = month,
            selectedYear = year,
            monthlyReport = if (period == ReportPeriod.MONTHLY) buildReports.buildMonthlyReport(month, allTxs) else null,
            yearlyReport = if (period == ReportPeriod.YEARLY) buildReports.buildYearlyReport(year, allTxs) else null
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ReportsUiState()
    )

    fun setPeriod(period: ReportPeriod) {
        periodFlow.value = period
    }

    fun previousMonth() {
        monthFlow.value = DateUtils.shiftMonth(monthFlow.value, -1)
    }

    fun nextMonth() {
        monthFlow.value = DateUtils.shiftMonth(monthFlow.value, 1)
    }

    fun previousYear() {
        yearFlow.value -= 1
    }

    fun nextYear() {
        yearFlow.value += 1
    }
}
