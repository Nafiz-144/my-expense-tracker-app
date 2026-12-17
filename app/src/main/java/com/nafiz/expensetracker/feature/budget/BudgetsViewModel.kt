package com.nafiz.expensetracker.feature.budget

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nafiz.expensetracker.core.common.DateUtils
import com.nafiz.expensetracker.core.datastore.UserPreferencesDataStore
import com.nafiz.expensetracker.domain.model.BudgetStatus
import com.nafiz.expensetracker.domain.model.Category
import com.nafiz.expensetracker.domain.model.TransactionType
import com.nafiz.expensetracker.domain.repository.BudgetRepository
import com.nafiz.expensetracker.domain.repository.CategoryRepository
import com.nafiz.expensetracker.domain.repository.TransactionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class BudgetsUiState(
    val selectedMonth: String = DateUtils.getCurrentBangladeshMonth(),
    val budgets: List<BudgetStatus> = emptyList(),
    val expenseCategories: List<Category> = emptyList(),
    val historyMonths: List<String> = emptyList(),
    val totalMonthlyLimitPaisa: Long? = null,
    val totalMonthExpensePaisa: Long = 0L,
    val totalCategoryLimitsPaisa: Long = 0L,
    val totalCategorySpentPaisa: Long = 0L,
    val errorMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class BudgetsViewModel @Inject constructor(
    private val budgetRepository: BudgetRepository,
    private val categoryRepository: CategoryRepository,
    private val transactionRepository: TransactionRepository,
    private val preferencesDataStore: UserPreferencesDataStore
) : ViewModel() {

    private val selectedMonthFlow = MutableStateFlow(DateUtils.getCurrentBangladeshMonth())
    private val errorFlow = MutableStateFlow<String?>(null)

    val uiState: StateFlow<BudgetsUiState> = combine(
        selectedMonthFlow,
        preferencesDataStore.preferencesFlow
    ) { month, prefs -> month to prefs }
        .flatMapLatest { (month, prefs) ->
            combine(
                budgetRepository.observeBudgetsWithUsage(month, prefs.budgetAlertThreshold),
                categoryRepository.observeCategories(TransactionType.EXPENSE, includeArchived = false),
                transactionRepository.observeForMonth(month),
                budgetRepository.observeBudgetMonths(),
                errorFlow
            ) { budgets, categories, monthTxs, historyMonths, err ->
                val totalMonthExpense = monthTxs
                    .filter { it.type == TransactionType.EXPENSE }
                    .sumOf { it.amountPaisa }

                BudgetsUiState(
                    selectedMonth = month,
                    budgets = budgets,
                    expenseCategories = categories,
                    historyMonths = historyMonths,
                    totalMonthlyLimitPaisa = prefs.totalMonthlyBudgetLimitPaisa,
                    totalMonthExpensePaisa = totalMonthExpense,
                    totalCategoryLimitsPaisa = budgets.sumOf { it.limitPaisa },
                    totalCategorySpentPaisa = budgets.sumOf { it.spentPaisa },
                    errorMessage = err
                )
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = BudgetsUiState()
        )

    fun previousMonth() {
        selectedMonthFlow.value = DateUtils.shiftMonth(selectedMonthFlow.value, -1)
    }

    fun nextMonth() {
        selectedMonthFlow.value = DateUtils.shiftMonth(selectedMonthFlow.value, 1)
    }

    fun selectMonth(month: String) {
        if (DateUtils.isValidMonthKey(month)) {
            selectedMonthFlow.value = month
        }
    }

    fun upsertCategoryBudget(categoryId: String, limitPaisa: Long) {
        viewModelScope.launch {
            runCatching {
                budgetRepository.upsertBudget(categoryId, selectedMonthFlow.value, limitPaisa)
            }.onFailure {
                errorFlow.value = it.localizedMessage ?: "Failed to save budget."
            }
        }
    }

    fun deleteCategoryBudget(id: String) {
        viewModelScope.launch {
            budgetRepository.deleteBudget(id)
        }
    }

    fun setTotalMonthlyLimit(limitPaisa: Long?) {
        viewModelScope.launch {
            preferencesDataStore.setTotalMonthlyBudgetLimit(limitPaisa)
        }
    }

    fun clearError() {
        errorFlow.value = null
    }
}
