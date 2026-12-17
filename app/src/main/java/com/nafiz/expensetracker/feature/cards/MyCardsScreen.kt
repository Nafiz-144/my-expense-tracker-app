package com.nafiz.expensetracker.feature.cards

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.nafiz.expensetracker.core.common.CurrencyUtils
import com.nafiz.expensetracker.core.datastore.UserPreferencesDataStore
import com.nafiz.expensetracker.core.designsystem.AppDimensions
import com.nafiz.expensetracker.core.designsystem.AppSpacing
import com.nafiz.expensetracker.core.designsystem.EmptyStateView
import com.nafiz.expensetracker.core.designsystem.LocalAppColors
import com.nafiz.expensetracker.core.designsystem.ResponsiveMaxWidthContainer
import com.nafiz.expensetracker.core.designsystem.TransactionRowItem
import com.nafiz.expensetracker.domain.model.DateFormatPreference
import com.nafiz.expensetracker.domain.model.PaymentMethod
import com.nafiz.expensetracker.domain.model.TransactionType
import com.nafiz.expensetracker.domain.model.TransactionWithCategory
import com.nafiz.expensetracker.domain.repository.TransactionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class WalletCardSummary(
    val method: PaymentMethod,
    val balancePaisa: Long,
    val incomePaisa: Long,
    val expensePaisa: Long,
    val txCount: Int,
    val transactions: List<TransactionWithCategory>
)

data class MyCardsUiState(
    val ownerName: String = "Personal Account",
    val dateFormat: DateFormatPreference = DateFormatPreference.DD_MMM_YYYY,
    val cards: List<WalletCardSummary> = emptyList()
)

@HiltViewModel
class MyCardsViewModel @Inject constructor(
    transactionRepository: TransactionRepository,
    preferencesDataStore: UserPreferencesDataStore
) : ViewModel() {

    val uiState: StateFlow<MyCardsUiState> = combine(
        transactionRepository.observeAll(),
        preferencesDataStore.preferencesFlow
    ) { allTxs, prefs ->
        val grouped = allTxs.groupBy { it.paymentMethod }
        val cards = PaymentMethod.entries.mapNotNull { method ->
            val txs = grouped[method].orEmpty()
            if (txs.isEmpty() && method != PaymentMethod.CASH && method != PaymentMethod.BKASH && method != PaymentMethod.CARD) {
                return@mapNotNull null
            }
            val inc = txs.filter { it.type == TransactionType.INCOME }.sumOf { it.amountPaisa }
            val exp = txs.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountPaisa }
            WalletCardSummary(
                method = method,
                balancePaisa = inc - exp,
                incomePaisa = inc,
                expensePaisa = exp,
                txCount = txs.size,
                transactions = txs
            )
        }
        MyCardsUiState(
            ownerName = prefs.profileName,
            dateFormat = prefs.dateFormat,
            cards = cards
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MyCardsUiState())
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyCardsScreen(
    onAddTransaction: () -> Unit,
    onOpenTransactionDetail: (String) -> Unit,
    viewModel: MyCardsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = LocalAppColors.current
    var selectedMethod by remember { mutableStateOf<PaymentMethod?>(null) }

    val selectedCard = state.cards.firstOrNull { it.method == selectedMethod }

    val cardGradients = listOf(
        listOf(Color(0xFF7B4DFF), Color(0xFFF68A6B)),
        listOf(Color(0xFFF46B45), Color(0xFFE040FB)),
        listOf(Color(0xFF5E35B1), Color(0xFF26C6DA)),
        listOf(Color(0xFFEC407A), Color(0xFFFFB74D))
    )

    Scaffold(
        containerColor = colors.surface,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (selectedCard != null) "${selectedCard.method.label} Details" else "My Cards & Wallets",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    if (selectedCard != null) {
                        IconButton(onClick = { selectedMethod = null }) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                        }
                    }
                },
                actions = {
                    IconButton(onClick = onAddTransaction) {
                        Icon(Icons.Rounded.Add, contentDescription = "Add Transaction", tint = colors.primary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.surface,
                    titleContentColor = colors.text
                )
            )
        }
    ) { innerPadding ->
        ResponsiveMaxWidthContainer(
            maxWidth = AppDimensions.maxListWidth,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (selectedCard != null) {
                val gradIndex = state.cards.indexOfFirst { it.method == selectedCard.method }.coerceAtLeast(0)
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(AppSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.md)
                ) {
                    item {
                        WalletGradientCard(
                            card = selectedCard,
                            ownerName = state.ownerName,
                            gradient = cardGradients[gradIndex % cardGradients.size],
                            onClick = {}
                        )
                    }
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Income", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                                Text(
                                    CurrencyUtils.formatBDT(selectedCard.incomePaisa),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
                                    color = colors.income
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Expenses", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                                Text(
                                    CurrencyUtils.formatBDT(selectedCard.expensePaisa),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
                                    color = colors.expense
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(AppSpacing.md))
                        HorizontalDivider(thickness = 0.5.dp, color = colors.border)
                    }
                    if (selectedCard.transactions.isEmpty()) {
                        item {
                            EmptyStateView(
                                icon = Icons.Rounded.CreditCard,
                                title = "No transactions for ${selectedCard.method.label}",
                                subtitle = "Tap + to record an entry with this account."
                            )
                        }
                    } else {
                        item {
                            selectedCard.transactions.forEachIndexed { idx, tx ->
                                if (idx > 0) HorizontalDivider(thickness = 0.5.dp, color = colors.border)
                                TransactionRowItem(
                                    tx = tx,
                                    dateFormat = state.dateFormat,
                                    onClick = { onOpenTransactionDetail(tx.id) }
                                )
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(AppSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.lg)
                ) {
                    item {
                        state.cards.forEachIndexed { idx, card ->
                            if (idx > 0) Spacer(modifier = Modifier.height(AppSpacing.md))
                            WalletGradientCard(
                                card = card,
                                ownerName = state.ownerName,
                                gradient = cardGradients[idx % cardGradients.size],
                                onClick = { selectedMethod = card.method }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WalletGradientCard(
    card: WalletCardSummary,
    ownerName: String,
    gradient: List<Color>,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        color = Color.Transparent
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(gradient))
                .padding(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = card.method.label.uppercase(),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "Current Balance",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                        Text(
                            text = CurrencyUtils.formatBDT(card.balancePaisa),
                            style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                            color = Color.White
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column {
                        Text(
                            text = "${card.txCount} transaction(s)",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                        Text(
                            text = ownerName,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = Color.White
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.CreditCard,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        }
    }
}
