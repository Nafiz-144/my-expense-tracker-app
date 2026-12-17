package com.nafiz.expensetracker.feature.transactions

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nafiz.expensetracker.core.common.CurrencyUtils
import com.nafiz.expensetracker.core.common.DateUtils
import com.nafiz.expensetracker.core.designsystem.AppDimensions
import com.nafiz.expensetracker.core.designsystem.AppSearchBar
import com.nafiz.expensetracker.core.designsystem.EmptyStateView
import com.nafiz.expensetracker.core.designsystem.IncomeExpenseSummaryPair
import com.nafiz.expensetracker.core.designsystem.LocalAppColors
import com.nafiz.expensetracker.core.designsystem.MonthSelectorBar
import com.nafiz.expensetracker.core.designsystem.ResponsiveMaxWidthContainer
import com.nafiz.expensetracker.core.designsystem.TransactionRowItem
import com.nafiz.expensetracker.domain.model.PaymentMethod
import com.nafiz.expensetracker.domain.model.TransactionType

@Composable
fun TransactionsScreen(
    onAddTransaction: () -> Unit,
    onOpenTransactionDetail: (String) -> Unit,
    viewModel: TransactionsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = LocalAppColors.current

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddTransaction,
                shape = CircleShape,
                containerColor = colors.primary,
                contentColor = colors.primaryText
            ) {
                Icon(imageVector = Icons.Rounded.Add, contentDescription = "Add Transaction")
            }
        }
    ) { innerPadding ->
        ResponsiveMaxWidthContainer(
            maxWidth = AppDimensions.maxListWidth,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.surface)
                    .padding(horizontal = 16.dp)
            ) {
                Spacer(modifier = Modifier.height(12.dp))

                // Reusable Search Bar
                AppSearchBar(
                    query = state.filter.searchQuery,
                    onQueryChange = viewModel::setSearchQuery,
                    placeholder = "Search title, category, store..."
                )

            Spacer(modifier = Modifier.height(10.dp))

            // Type & Month toggle chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = state.filter.filterByMonth,
                    onClick = viewModel::toggleFilterByMonth,
                    label = { Text(if (state.filter.filterByMonth) "Monthly" else "All Dates") }
                )
                FilterChip(
                    selected = state.filter.selectedType == null,
                    onClick = { viewModel.setTypeFilter(null) },
                    label = { Text("All") }
                )
                FilterChip(
                    selected = state.filter.selectedType == TransactionType.EXPENSE,
                    onClick = { viewModel.setTypeFilter(TransactionType.EXPENSE) },
                    label = { Text("Expense") }
                )
                FilterChip(
                    selected = state.filter.selectedType == TransactionType.INCOME,
                    onClick = { viewModel.setTypeFilter(TransactionType.INCOME) },
                    label = { Text("Income") }
                )
                PaymentMethod.entries.forEach { method ->
                    FilterChip(
                        selected = state.filter.selectedPaymentMethod == method,
                        onClick = {
                            val next = if (state.filter.selectedPaymentMethod == method) null else method
                            viewModel.setPaymentMethodFilter(next)
                        },
                        label = { Text(method.label) }
                    )
                }
            }

            if (state.filter.filterByMonth) {
                Spacer(modifier = Modifier.height(8.dp))
                MonthSelectorBar(
                    monthKey = state.filter.selectedMonth,
                    onPreviousMonth = viewModel::previousMonth,
                    onNextMonth = viewModel::nextMonth
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Flat Summary Row
            IncomeExpenseSummaryPair(
                incomePaisa = state.totalFilteredIncomePaisa,
                expensePaisa = state.totalFilteredExpensePaisa
            )

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(thickness = 0.5.dp, color = colors.border)

            if (state.transactions.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    EmptyStateView(
                        icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                        title = "No matching transactions",
                        subtitle = "Try clearing filters or add a new transaction."
                    )
                }
            } else {
                val groupedByDate = remember(state.transactions) {
                    state.transactions.groupBy { it.transactionDate }
                }
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    contentPadding = PaddingValues(top = 8.dp, bottom = 88.dp)
                ) {
                    groupedByDate.forEach { (dateKey, dayTransactions) ->
                        item(key = "group_$dateKey") {
                            Column {
                                Text(
                                    text = DateUtils.formatDisplayDate(dateKey, state.dateFormat),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.textSecondary,
                                    modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                                )
                                dayTransactions.forEachIndexed { idx, tx ->
                                    if (idx > 0) {
                                        HorizontalDivider(
                                            thickness = 0.5.dp,
                                            color = colors.border,
                                            modifier = Modifier.padding(start = 52.dp)
                                        )
                                    }
                                    TransactionRowItem(
                                        tx = tx,
                                        dateFormat = state.dateFormat,
                                        onClick = { onOpenTransactionDetail(tx.id) }
                                    )
                                }
                                HorizontalDivider(thickness = 0.5.dp, color = colors.border)
                            }
                        }
                    }
                }
            }
            }
        }
    }
}
