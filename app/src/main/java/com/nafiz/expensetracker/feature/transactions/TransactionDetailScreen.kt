package com.nafiz.expensetracker.feature.transactions

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.nafiz.expensetracker.core.common.CurrencyUtils
import com.nafiz.expensetracker.core.common.DateUtils
import com.nafiz.expensetracker.core.datastore.UserPreferencesDataStore
import com.nafiz.expensetracker.core.designsystem.AppCard
import com.nafiz.expensetracker.core.designsystem.CategoryIconBadge
import com.nafiz.expensetracker.core.designsystem.LocalAppColors
import com.nafiz.expensetracker.domain.model.DateFormatPreference
import com.nafiz.expensetracker.domain.model.TransactionType
import com.nafiz.expensetracker.domain.model.TransactionWithCategory
import com.nafiz.expensetracker.domain.repository.TransactionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TransactionDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val transactionRepository: TransactionRepository,
    private val preferencesDataStore: UserPreferencesDataStore
) : ViewModel() {

    private val transactionId: String = checkNotNull(savedStateHandle["transactionId"])

    private val _tx = MutableStateFlow<TransactionWithCategory?>(null)
    val tx: StateFlow<TransactionWithCategory?> = _tx.asStateFlow()

    private val _dateFormat = MutableStateFlow(DateFormatPreference.DD_MMM_YYYY)
    val dateFormat: StateFlow<DateFormatPreference> = _dateFormat.asStateFlow()

    private val _deleted = MutableStateFlow(false)
    val deleted: StateFlow<Boolean> = _deleted.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _tx.value = transactionRepository.getById(transactionId)
            _dateFormat.value = preferencesDataStore.preferencesFlow.first().dateFormat
        }
    }

    fun delete() {
        viewModelScope.launch {
            transactionRepository.delete(transactionId)
            _deleted.value = true
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionDetailScreen(
    onBack: () -> Unit,
    onEdit: (String) -> Unit,
    viewModel: TransactionDetailViewModel = hiltViewModel()
) {
    val tx by viewModel.tx.collectAsStateWithLifecycle()
    val dateFormat by viewModel.dateFormat.collectAsStateWithLifecycle()
    val deleted by viewModel.deleted.collectAsStateWithLifecycle()
    val colors = LocalAppColors.current
    var showDeleteConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { viewModel.refresh() }
    LaunchedEffect(deleted) { if (deleted) onBack() }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Transaction?") },
            text = { Text("This action cannot be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    viewModel.delete()
                }) {
                    Text("Delete", color = colors.expense)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text("Transaction Details") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.surface,
                    titleContentColor = colors.text
                )
            )
        }
    ) { innerPadding ->
        val item = tx
        if (item == null) {
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = colors.primary)
            }
            return@Scaffold
        }

        val isIncome = item.type == TransactionType.INCOME
        val amountColor = if (isIncome) colors.income else colors.expense

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            AppCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CategoryIconBadge(
                        iconKey = item.categoryIcon,
                        colorHex = item.categoryColorHex,
                        fallbackColor = amountColor,
                        size = 48.dp
                    )
                    Spacer(modifier = Modifier.padding(horizontal = 6.dp))
                    Column {
                        Text(item.title, style = MaterialTheme.typography.titleLarge, color = colors.text)
                        Text(item.categoryName, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = CurrencyUtils.formatBDT(
                        paisa = if (isIncome) item.amountPaisa else -item.amountPaisa,
                        includeSign = isIncome
                    ),
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = amountColor
                )
            }

            AppCard {
                DetailRow("Type", if (isIncome) "Income" else "Expense")
                DetailRow("Date", DateUtils.formatDisplayDate(item.transactionDate, dateFormat))
                DetailRow("Payment Method", item.paymentMethod.label)
                if (!item.shoppingQuantity.isNullOrBlank()) {
                    DetailRow("Quantity", item.shoppingQuantity)
                }
                if (!item.shoppingStore.isNullOrBlank()) {
                    DetailRow("Store", item.shoppingStore)
                }
                if (!item.note.isNullOrBlank()) {
                    DetailRow("Note", item.note)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = { showDeleteConfirm = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Delete, contentDescription = null, tint = colors.expense)
                    Spacer(modifier = Modifier.padding(horizontal = 4.dp))
                    Text("Delete", color = colors.expense)
                }
                Button(
                    onClick = { onEdit(item.id) },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.primary),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null)
                    Spacer(modifier = Modifier.padding(horizontal = 4.dp))
                    Text("Edit")
                }
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    val colors = LocalAppColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
        Text(value, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), color = colors.text)
    }
}
