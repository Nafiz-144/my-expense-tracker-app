package com.nafiz.expensetracker.feature.transactions

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nafiz.expensetracker.core.common.CurrencyUtils
import com.nafiz.expensetracker.core.common.DateUtils
import com.nafiz.expensetracker.core.datastore.UserPreferencesDataStore
import com.nafiz.expensetracker.domain.model.Category
import com.nafiz.expensetracker.domain.model.CategorySuggestionItem
import com.nafiz.expensetracker.domain.model.FrequentTemplate
import com.nafiz.expensetracker.domain.model.PaymentMethod
import com.nafiz.expensetracker.domain.model.SmartTransactionSuggestion
import com.nafiz.expensetracker.domain.model.TransactionType
import com.nafiz.expensetracker.domain.model.TransactionWithCategory
import com.nafiz.expensetracker.domain.repository.CategoryRepository
import com.nafiz.expensetracker.domain.repository.TransactionRepository
import com.nafiz.expensetracker.domain.usecase.SuggestionEngine
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AddEditTransactionUiState(
    val isEditMode: Boolean = false,
    val type: TransactionType = TransactionType.EXPENSE,
    val amountInput: String = "",
    val categoryId: String = "",
    val title: String = "",
    val note: String = "",
    val paymentMethod: PaymentMethod = PaymentMethod.CASH,
    val transactionDate: String = DateUtils.getTodayBangladeshDate(),
    val shoppingQuantity: String = "",
    val shoppingStore: String = "",
    val categories: List<Category> = emptyList(),
    val categorySuggestions: List<CategorySuggestionItem> = emptyList(),
    val frequentTemplates: List<FrequentTemplate> = emptyList(),
    val smartSuggestion: SmartTransactionSuggestion? = null,
    val isSaving: Boolean = false,
    val errorMessage: String? = null,
    val savedSuccessfully: Boolean = false
)

@HiltViewModel
class AddEditTransactionViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val transactionRepository: TransactionRepository,
    private val categoryRepository: CategoryRepository,
    private val preferencesDataStore: UserPreferencesDataStore,
    private val suggestionEngine: SuggestionEngine
) : ViewModel() {

    private val transactionId: String? = savedStateHandle.get<String>("transactionId")?.takeIf { it.isNotBlank() }
    private val initialTypeArg: TransactionType = savedStateHandle.get<String>("type")
        ?.let { TransactionType.fromValue(it) }
        ?: TransactionType.EXPENSE

    private val _uiState = MutableStateFlow(
        AddEditTransactionUiState(
            isEditMode = transactionId != null,
            type = initialTypeArg
        )
    )
    val uiState: StateFlow<AddEditTransactionUiState> = _uiState.asStateFlow()

    private var cachedHistory: List<TransactionWithCategory> = emptyList()
    private var ignoredSuggestions: Set<String> = emptySet()

    init {
        observeCategories()
        loadInitialData()
    }

    private fun observeCategories() {
        viewModelScope.launch {
            categoryRepository.ensureDefaultCategoriesSeeded()
            categoryRepository.observeCategories(
                type = null,
                includeArchived = transactionId != null
            ).collect { categories ->
                _uiState.update { state ->
                    val currentSelectedValid = categories.any {
                        it.id == state.categoryId && it.type == state.type && (transactionId != null || !it.isArchived)
                    }
                    val resolvedCategoryId = if (currentSelectedValid) {
                        state.categoryId
                    } else {
                        categories.firstOrNull { it.type == state.type && !it.isArchived }?.id.orEmpty()
                    }
                    state.copy(
                        categories = categories,
                        categoryId = resolvedCategoryId
                    )
                }
                refreshCategorySuggestions()
            }
        }
    }

    private fun loadInitialData() {
        viewModelScope.launch {
            cachedHistory = transactionRepository.observeAll().first()
            ignoredSuggestions = preferencesDataStore.preferencesFlow.first().ignoredSuggestions

            val existing = transactionId?.let { transactionRepository.getById(it) }
            if (existing != null) {
                _uiState.update { state ->
                    state.copy(
                        isEditMode = true,
                        type = existing.type,
                        amountInput = CurrencyUtils.paisaToTakaInput(existing.amountPaisa),
                        categoryId = existing.categoryId,
                        title = existing.title,
                        note = existing.note ?: "",
                        paymentMethod = existing.paymentMethod,
                        transactionDate = existing.transactionDate,
                        shoppingQuantity = existing.shoppingQuantity ?: "",
                        shoppingStore = existing.shoppingStore ?: ""
                    )
                }
            } else {
                _uiState.update { state ->
                    state.copy(
                        frequentTemplates = suggestionEngine.getFrequentExpenseTemplates(cachedHistory, 5)
                    )
                }
            }
            refreshCategorySuggestions()
        }
    }

    fun setType(type: TransactionType) {
        val current = _uiState.value
        val firstCatForType = current.categories.firstOrNull { it.type == type && !it.isArchived }?.id.orEmpty()
        _uiState.update {
            it.copy(
                type = type,
                categoryId = firstCatForType,
                smartSuggestion = null,
                errorMessage = null
            )
        }
        refreshCategorySuggestions()
    }

    fun setCategory(categoryId: String) {
        _uiState.update { it.copy(categoryId = categoryId, errorMessage = null) }
        refreshCategorySuggestions()
    }

    fun setTitle(title: String) {
        _uiState.update { it.copy(title = title, errorMessage = null) }
        refreshCategorySuggestions()
        if (!_uiState.value.isEditMode) {
            val smart = suggestionEngine.computeSmartSuggestion(
                titleQuery = title,
                type = _uiState.value.type,
                history = cachedHistory,
                categories = _uiState.value.categories
            )
            _uiState.update { it.copy(smartSuggestion = smart) }
        }
    }

    fun applyCategorySuggestion(item: CategorySuggestionItem) {
        _uiState.update { state ->
            state.copy(
                title = item.title,
                amountInput = if (state.amountInput.isBlank() && item.amountPaisa != null) {
                    CurrencyUtils.paisaToTakaInput(item.amountPaisa)
                } else state.amountInput,
                paymentMethod = item.paymentMethod ?: state.paymentMethod,
                errorMessage = null
            )
        }
        refreshCategorySuggestions()
    }

    fun applyFrequentTemplate(template: FrequentTemplate) {
        _uiState.update { state ->
            state.copy(
                type = TransactionType.EXPENSE,
                categoryId = template.categoryId,
                title = template.title,
                amountInput = CurrencyUtils.paisaToTakaInput(template.amountPaisa),
                paymentMethod = template.paymentMethod,
                errorMessage = null
            )
        }
        refreshCategorySuggestions()
    }

    fun applySmartSuggestion(suggestion: SmartTransactionSuggestion) {
        _uiState.update { state ->
            state.copy(
                categoryId = suggestion.categoryId,
                paymentMethod = suggestion.paymentMethod ?: state.paymentMethod,
                amountInput = if (state.amountInput.isBlank() && suggestion.suggestedAmountPaisa != null) {
                    CurrencyUtils.paisaToTakaInput(suggestion.suggestedAmountPaisa)
                } else state.amountInput,
                smartSuggestion = null
            )
        }
        refreshCategorySuggestions()
    }

    fun ignoreSuggestion(title: String) {
        viewModelScope.launch {
            preferencesDataStore.addIgnoredSuggestion(title)
            ignoredSuggestions = ignoredSuggestions + title.lowercase()
            refreshCategorySuggestions()
        }
    }

    fun setAmount(amount: String) {
        _uiState.update { it.copy(amountInput = amount, errorMessage = null) }
    }

    fun setPaymentMethod(method: PaymentMethod) {
        _uiState.update { it.copy(paymentMethod = method) }
    }

    fun setDate(isoDate: String) {
        _uiState.update { it.copy(transactionDate = isoDate, errorMessage = null) }
    }

    fun setNote(note: String) {
        _uiState.update { it.copy(note = note) }
    }

    fun setShoppingQuantity(quantity: String) {
        _uiState.update { it.copy(shoppingQuantity = quantity) }
    }

    fun setShoppingStore(store: String) {
        _uiState.update { it.copy(shoppingStore = store) }
    }

    private fun refreshCategorySuggestions() {
        val state = _uiState.value
        val cat = state.categories.firstOrNull { it.id == state.categoryId }
        val ranked = suggestionEngine.getRankedCategorySuggestions(
            categoryId = state.categoryId,
            categoryName = cat?.name,
            type = state.type,
            query = state.title,
            history = cachedHistory,
            ignoredSuggestions = ignoredSuggestions
        )
        _uiState.update { it.copy(categorySuggestions = ranked) }
    }

    fun save() {
        val state = _uiState.value
        val amountPaisa = CurrencyUtils.parseTakaToPaisa(state.amountInput)
        if (amountPaisa == null) {
            _uiState.update { it.copy(errorMessage = "Enter a valid amount greater than ৳0.") }
            return
        }
        if (state.categoryId.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Please select a category.") }
            return
        }
        if (state.title.trim().isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Please enter a title or item name.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null) }
            try {
                if (transactionId != null) {
                    transactionRepository.update(
                        id = transactionId,
                        type = state.type,
                        amountPaisa = amountPaisa,
                        categoryId = state.categoryId,
                        title = state.title,
                        note = state.note,
                        paymentMethod = state.paymentMethod,
                        transactionDate = state.transactionDate,
                        shoppingQuantity = state.shoppingQuantity,
                        shoppingStore = state.shoppingStore
                    )
                } else {
                    transactionRepository.create(
                        type = state.type,
                        amountPaisa = amountPaisa,
                        categoryId = state.categoryId,
                        title = state.title,
                        note = state.note,
                        paymentMethod = state.paymentMethod,
                        transactionDate = state.transactionDate,
                        shoppingQuantity = state.shoppingQuantity,
                        shoppingStore = state.shoppingStore
                    )
                }
                _uiState.update { it.copy(isSaving = false, savedSuccessfully = true) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isSaving = false, errorMessage = e.localizedMessage ?: "Failed to save transaction.")
                }
            }
        }
    }
}
