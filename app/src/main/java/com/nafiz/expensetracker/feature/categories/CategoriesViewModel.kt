package com.nafiz.expensetracker.feature.categories

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nafiz.expensetracker.domain.model.Category
import com.nafiz.expensetracker.domain.model.TransactionType
import com.nafiz.expensetracker.domain.repository.CategoryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CategoriesUiState(
    val selectedType: TransactionType = TransactionType.EXPENSE,
    val categories: List<Category> = emptyList(),
    val showArchived: Boolean = false,
    val message: String? = null
)

@HiltViewModel
class CategoriesViewModel @Inject constructor(
    private val categoryRepository: CategoryRepository
) : ViewModel() {

    private val selectedTypeFlow = MutableStateFlow(TransactionType.EXPENSE)
    private val showArchivedFlow = MutableStateFlow(false)
    private val messageFlow = MutableStateFlow<String?>(null)

    val uiState: StateFlow<CategoriesUiState> = combine(
        categoryRepository.observeCategories(includeArchived = true),
        selectedTypeFlow,
        showArchivedFlow,
        messageFlow
    ) { allCats, type, showArchived, msg ->
        val filtered = allCats.filter {
            it.type == type && (showArchived || !it.isArchived)
        }
        CategoriesUiState(
            selectedType = type,
            categories = filtered,
            showArchived = showArchived,
            message = msg
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CategoriesUiState()
    )

    fun setType(type: TransactionType) {
        selectedTypeFlow.value = type
    }

    fun toggleShowArchived() {
        showArchivedFlow.value = !showArchivedFlow.value
    }

    fun clearMessage() {
        messageFlow.value = null
    }

    fun createCategory(name: String, type: TransactionType, icon: String, colorHex: String) {
        viewModelScope.launch {
            runCatching {
                categoryRepository.create(name, type, icon, colorHex)
            }.onFailure {
                messageFlow.value = it.localizedMessage ?: "Unable to create category."
            }
        }
    }

    fun updateCategory(id: String, name: String, icon: String, colorHex: String?) {
        viewModelScope.launch {
            runCatching {
                categoryRepository.update(id, name, icon, colorHex)
            }.onFailure {
                messageFlow.value = it.localizedMessage ?: "Unable to update category."
            }
        }
    }

    fun setArchived(id: String, archived: Boolean) {
        viewModelScope.launch {
            runCatching {
                categoryRepository.setArchived(id, archived)
            }.onFailure {
                messageFlow.value = it.localizedMessage ?: "Unable to update category."
            }
        }
    }

    fun deleteCategory(id: String) {
        viewModelScope.launch {
            runCatching {
                categoryRepository.deleteIfUnused(id)
                messageFlow.value = "Category deleted."
            }.onFailure {
                messageFlow.value = it.localizedMessage ?: "Cannot delete category."
            }
        }
    }
}
