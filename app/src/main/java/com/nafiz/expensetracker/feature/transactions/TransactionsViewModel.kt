package com.nafiz.expensetracker.feature.transactions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nafiz.expensetracker.core.common.DateUtils
import com.nafiz.expensetracker.core.datastore.UserPreferencesDataStore
import com.nafiz.expensetracker.domain.model.Category
import com.nafiz.expensetracker.domain.model.DateFormatPreference
import com.nafiz.expensetracker.domain.model.PaymentMethod
import com.nafiz.expensetracker.domain.model.TransactionType
import com.nafiz.expensetracker.domain.model.TransactionWithCategory
import com.nafiz.expensetracker.domain.repository.CategoryRepository
import com.nafiz.expensetracker.domain.repository.TransactionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class TransactionsFilterState(
    val searchQuery: String = "",
    val selectedType: TransactionType? = null,
    val selectedCategoryId: String? = null,
    val selectedPaymentMethod: PaymentMethod? = null,
    val selectedMonth: String = DateUtils.getCurrentBangladeshMonth(),
    val filterByMonth: Boolean = true
)

data class TransactionsUiState(
    val transactions: List<TransactionWithCategory> = emptyList(),
    val categories: List<Category> = emptyList(),
    val filter: TransactionsFilterState = TransactionsFilterState(),
    val dateFormat: DateFormatPreference = DateFormatPreference.DD_MMM_YYYY,
    val totalFilteredIncomePaisa: Long = 0L,
    val totalFilteredExpensePaisa: Long = 0L,
    val isLoading: Boolean = true
)

@HiltViewModel
class TransactionsViewModel @Inject constructor(
    transactionRepository: TransactionRepository,
    categoryRepository: CategoryRepository,
    preferencesDataStore: UserPreferencesDataStore
) : ViewModel() {

    private val filterFlow = MutableStateFlow(TransactionsFilterState())

    val uiState: StateFlow<TransactionsUiState> = combine(
        transactionRepository.observeAll(),
        categoryRepository.observeCategories(includeArchived = true),
        preferencesDataStore.preferencesFlow,
        filterFlow
    ) { allTxs, categories, prefs, filter ->
        val filtered = allTxs.filter { tx ->
            val matchesMonth = !filter.filterByMonth || tx.transactionDate.startsWith("${filter.selectedMonth}-")
            val matchesType = filter.selectedType == null || tx.type == filter.selectedType
            val matchesCat = filter.selectedCategoryId == null || tx.categoryId == filter.selectedCategoryId
            val matchesPay = filter.selectedPaymentMethod == null || tx.paymentMethod == filter.selectedPaymentMethod
            val q = filter.searchQuery.trim().lowercase()
            val matchesSearch = q.isEmpty() ||
                tx.title.lowercase().contains(q) ||
                tx.categoryName.lowercase().contains(q) ||
                (tx.note?.lowercase()?.contains(q) == true) ||
                (tx.shoppingStore?.lowercase()?.contains(q) == true)
            matchesMonth && matchesType && matchesCat && matchesPay && matchesSearch
        }

        TransactionsUiState(
            transactions = filtered,
            categories = categories,
            filter = filter,
            dateFormat = prefs.dateFormat,
            totalFilteredIncomePaisa = filtered.filter { it.type == TransactionType.INCOME }.sumOf { it.amountPaisa },
            totalFilteredExpensePaisa = filtered.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountPaisa },
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TransactionsUiState()
    )

    fun setSearchQuery(query: String) {
        filterFlow.value = filterFlow.value.copy(searchQuery = query)
    }

    fun setTypeFilter(type: TransactionType?) {
        filterFlow.value = filterFlow.value.copy(selectedType = type, selectedCategoryId = null)
    }

    fun setCategoryFilter(categoryId: String?) {
        filterFlow.value = filterFlow.value.copy(selectedCategoryId = categoryId)
    }

    fun setPaymentMethodFilter(method: PaymentMethod?) {
        filterFlow.value = filterFlow.value.copy(selectedPaymentMethod = method)
    }

    fun toggleFilterByMonth() {
        filterFlow.value = filterFlow.value.copy(filterByMonth = !filterFlow.value.filterByMonth)
    }

    fun previousMonth() {
        val prev = DateUtils.shiftMonth(filterFlow.value.selectedMonth, -1)
        filterFlow.value = filterFlow.value.copy(selectedMonth = prev, filterByMonth = true)
    }

    fun nextMonth() {
        val next = DateUtils.shiftMonth(filterFlow.value.selectedMonth, 1)
        filterFlow.value = filterFlow.value.copy(selectedMonth = next, filterByMonth = true)
    }
}
