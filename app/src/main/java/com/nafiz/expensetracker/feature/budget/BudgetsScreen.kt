package com.nafiz.expensetracker.feature.budget

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nafiz.expensetracker.core.common.CurrencyUtils
import com.nafiz.expensetracker.core.common.DateUtils
import com.nafiz.expensetracker.core.designsystem.AppCard
import com.nafiz.expensetracker.core.designsystem.AppConfirmDialog
import com.nafiz.expensetracker.core.designsystem.AppDimensions
import com.nafiz.expensetracker.core.designsystem.AppSpacing
import com.nafiz.expensetracker.core.designsystem.AppTextField
import com.nafiz.expensetracker.core.designsystem.CategoryIconBadge
import com.nafiz.expensetracker.core.designsystem.CategorySelectorChips
import com.nafiz.expensetracker.core.designsystem.EmptyStateView
import com.nafiz.expensetracker.core.designsystem.LocalAdaptiveInfo
import com.nafiz.expensetracker.core.designsystem.LocalAppColors
import com.nafiz.expensetracker.core.designsystem.MonthSelectorBar
import com.nafiz.expensetracker.core.designsystem.ResponsiveMaxWidthContainer
import com.nafiz.expensetracker.domain.model.BudgetStatus

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BudgetsScreen(
    viewModel: BudgetsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = LocalAppColors.current
    val adaptiveInfo = LocalAdaptiveInfo.current

    var showCategoryBudgetDialog by remember { mutableStateOf(false) }
    var editingBudget by remember { mutableStateOf<BudgetStatus?>(null) }
    var deletingBudget by remember { mutableStateOf<BudgetStatus?>(null) }
    var showOverallLimitDialog by remember { mutableStateOf(false) }

    deletingBudget?.let { target ->
        AppConfirmDialog(
            title = "Delete Budget",
            message = "Remove the monthly spending limit for ${target.categoryName}?",
            confirmText = "Delete",
            isDestructive = true,
            onConfirm = {
                viewModel.deleteCategoryBudget(target.id)
                deletingBudget = null
            },
            onDismiss = { deletingBudget = null }
        )
    }

    if (showCategoryBudgetDialog || editingBudget != null) {
        val target = editingBudget
        val usedIds = state.budgets.map { it.categoryId }.toSet()
        val initialCatId = target?.categoryId
            ?: state.expenseCategories.firstOrNull { !usedIds.contains(it.id) }?.id
            ?: state.expenseCategories.firstOrNull()?.id.orEmpty()

        var selectedCatId by remember(target) { mutableStateOf(initialCatId) }
        var limitText by remember(target) {
            mutableStateOf(target?.let { CurrencyUtils.paisaToTakaInput(it.limitPaisa) } ?: "")
        }

        AlertDialog(
            onDismissRequest = {
                showCategoryBudgetDialog = false
                editingBudget = null
            },
            title = { Text(if (target == null) "Set Category Budget" else "Edit Category Budget") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (target == null) {
                        Text("Category", style = MaterialTheme.typography.labelMedium)
                        CategorySelectorChips(
                            categories = state.expenseCategories,
                            selectedCategoryId = selectedCatId,
                            onSelectCategory = { selectedCatId = it.id }
                        )
                    } else {
                        Text(target.categoryName, style = MaterialTheme.typography.titleMedium)
                    }

                    AppTextField(
                        value = limitText,
                        onValueChange = { limitText = it },
                        label = "Monthly Limit (৳)",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val paisa = CurrencyUtils.parseTakaToPaisa(limitText)
                    if (paisa != null && selectedCatId.isNotBlank()) {
                        viewModel.upsertCategoryBudget(selectedCatId, paisa)
                        showCategoryBudgetDialog = false
                        editingBudget = null
                    }
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showCategoryBudgetDialog = false
                    editingBudget = null
                }) { Text("Cancel") }
            }
        )
    }

    if (showOverallLimitDialog) {
        var overallText by remember {
            mutableStateOf(state.totalMonthlyLimitPaisa?.let { CurrencyUtils.paisaToTakaInput(it) } ?: "")
        }
        AlertDialog(
            onDismissRequest = { showOverallLimitDialog = false },
            title = { Text("Total Monthly Spending Limit") },
            text = {
                AppTextField(
                    value = overallText,
                    onValueChange = { overallText = it },
                    label = "Overall Limit (৳) — leave blank to clear",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val paisa = if (overallText.isBlank()) null else CurrencyUtils.parseTakaToPaisa(overallText)
                    viewModel.setTotalMonthlyLimit(paisa)
                    showOverallLimitDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showOverallLimitDialog = false }) { Text("Cancel") }
            }
        )
    }

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCategoryBudgetDialog = true },
                shape = CircleShape,
                containerColor = colors.budgetAccent.main,
                contentColor = Color.White
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add Budget")
            }
        }
    ) { innerPadding ->
        ResponsiveMaxWidthContainer(
            maxWidth = AppDimensions.maxContentWidth,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.surface),
                contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 88.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
            item {
                MonthSelectorBar(
                    monthKey = state.selectedMonth,
                    onPreviousMonth = viewModel::previousMonth,
                    onNextMonth = viewModel::nextMonth
                )
            }

            // Previous months quick history chips
            if (state.historyMonths.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        state.historyMonths.forEach { m ->
                            FilterChip(
                                selected = m == state.selectedMonth,
                                onClick = { viewModel.selectMonth(m) },
                                label = { Text(DateUtils.formatMonthLabel(m)) }
                            )
                        }
                    }
                }
            }

            // Total Monthly Spending Limit Card
            item {
                val effectiveLimit = state.totalMonthlyLimitPaisa ?: state.totalCategoryLimitsPaisa
                val remaining = effectiveLimit - state.totalMonthExpensePaisa
                val progress = if (effectiveLimit > 0L) {
                    (state.totalMonthExpensePaisa.toFloat() / effectiveLimit.toFloat()).coerceIn(0f, 1f)
                } else 0f

                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Monthly Budget Overview", style = MaterialTheme.typography.titleMedium, color = colors.text)
                        IconButton(onClick = { showOverallLimitDialog = true }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit overall limit", tint = colors.budgetAccent.main)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Total Limit", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                            Text(
                                text = if (effectiveLimit > 0L) CurrencyUtils.formatBDT(effectiveLimit) else "Not Set",
                                style = MaterialTheme.typography.titleLarge,
                                color = colors.text
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Remaining", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                            Text(
                                text = if (effectiveLimit > 0L) CurrencyUtils.formatBDT(remaining) else "—",
                                style = MaterialTheme.typography.titleLarge,
                                color = if (remaining < 0L) colors.expense else colors.income
                            )
                        }
                    }
                    if (effectiveLimit > 0L) {
                        Spacer(modifier = Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { progress },
                            color = if (remaining < 0L) colors.expense else colors.budgetAccent.main,
                            trackColor = colors.surfaceElevated,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Spent ${CurrencyUtils.formatBDT(state.totalMonthExpensePaisa)} this month",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textSecondary
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(thickness = 0.5.dp, color = colors.border)
                }
            }

            if (state.budgets.isEmpty()) {
                item {
                    EmptyStateView(
                        icon = Icons.Rounded.Savings,
                        title = "No category budgets for ${DateUtils.formatMonthLabel(state.selectedMonth)}",
                        subtitle = "Tap + to set spending limits for Food, Shopping, Transport, and more."
                    )
                }
            } else if (adaptiveInfo.isTwoColumnCapable) {
                val rows = state.budgets.chunked(2)
                items(rows, key = { row -> row.joinToString("_") { it.id } }) { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.md)
                    ) {
                        rowItems.forEach { budget ->
                            Box(modifier = Modifier.weight(1f)) {
                                BudgetItemCard(
                                    budget = budget,
                                    onEdit = { editingBudget = budget },
                                    onDelete = { deletingBudget = budget }
                                )
                            }
                        }
                        if (rowItems.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            } else {
                items(state.budgets, key = { it.id }) { budget ->
                    BudgetItemCard(
                        budget = budget,
                        onEdit = { editingBudget = budget },
                        onDelete = { deletingBudget = budget }
                    )
                }
            }
        }
        }
    }
}

@Composable
private fun BudgetItemCard(
    budget: BudgetStatus,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = LocalAppColors.current
    val barColor = when {
        budget.isExceeded -> colors.expense
        budget.isNearLimit -> colors.warning
        else -> colors.income
    }
    val progress = (budget.percentageUsed / 100f).coerceIn(0f, 1f)

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CategoryIconBadge(
                iconKey = budget.categoryIcon,
                colorHex = budget.categoryColorHex,
                fallbackColor = colors.budgetAccent.main
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(budget.categoryName, style = MaterialTheme.typography.titleMedium, color = colors.text)
                Text(
                    text = "${CurrencyUtils.formatBDT(budget.spentPaisa)} of ${CurrencyUtils.formatBDT(budget.limitPaisa)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary
                )
            }
            IconButton(onClick = onEdit) {
                Icon(Icons.Rounded.Edit, contentDescription = "Edit budget", tint = colors.primary)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete budget", tint = colors.expense)
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = { progress },
            color = barColor,
            trackColor = colors.surfaceElevated,
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = when {
                    budget.isExceeded -> "Exceeded by ${CurrencyUtils.formatBDT(-budget.remainingPaisa)}"
                    budget.isNearLimit -> "Warning: ${budget.percentageUsed}% used"
                    else -> "${budget.percentageUsed}% used"
                },
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = barColor
            )
            Text(
                text = "Remaining: ${CurrencyUtils.formatBDT(budget.remainingPaisa)}",
                style = MaterialTheme.typography.labelMedium,
                color = colors.textSecondary
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(thickness = 0.5.dp, color = colors.border)
    }
}
