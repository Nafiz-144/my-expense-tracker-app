package com.nafiz.expensetracker.feature.reports

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nafiz.expensetracker.core.common.CurrencyUtils
import com.nafiz.expensetracker.core.designsystem.AppCard
import com.nafiz.expensetracker.core.designsystem.AppDimensions
import com.nafiz.expensetracker.core.designsystem.ChartContainer
import com.nafiz.expensetracker.core.designsystem.EmptyStateView
import com.nafiz.expensetracker.core.designsystem.LocalAppColors
import com.nafiz.expensetracker.core.designsystem.MonthSelectorBar
import com.nafiz.expensetracker.core.designsystem.ResponsiveMaxWidthContainer
import com.nafiz.expensetracker.core.designsystem.parseColorHexOrDefault
import com.nafiz.expensetracker.domain.model.DailySpendingPoint
import com.nafiz.expensetracker.feature.dashboard.CategoryDonutAndLegend
import com.nafiz.expensetracker.feature.dashboard.IncomeVsExpenseBarChart

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsScreen(
    onBack: () -> Unit,
    viewModel: ReportsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = LocalAppColors.current

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text("Reports & Analytics") },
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
        ResponsiveMaxWidthContainer(
            maxWidth = AppDimensions.maxContentWidth,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = state.period == ReportPeriod.MONTHLY,
                        onClick = { viewModel.setPeriod(ReportPeriod.MONTHLY) },
                        shape = SegmentedButtonDefaults.itemShape(0, 2)
                    ) { Text("Monthly") }
                    SegmentedButton(
                        selected = state.period == ReportPeriod.YEARLY,
                        onClick = { viewModel.setPeriod(ReportPeriod.YEARLY) },
                        shape = SegmentedButtonDefaults.itemShape(1, 2)
                    ) { Text("Yearly") }
                }
            }

            if (state.period == ReportPeriod.MONTHLY) {
                item {
                    MonthSelectorBar(
                        monthKey = state.selectedMonth,
                        onPreviousMonth = viewModel::previousMonth,
                        onNextMonth = viewModel::nextMonth
                    )
                }

                val report = state.monthlyReport
                if (report != null) {
                    item {
                        CashFlowSummaryCard(
                            incomePaisa = report.totalIncomePaisa,
                            expensePaisa = report.totalExpensePaisa,
                            netPaisa = report.netCashFlowPaisa
                        )
                    }

                    if (report.categoryExpenses.isEmpty()) {
                        item {
                            EmptyStateView(
                                icon = Icons.Rounded.BarChart,
                                title = "No expenses for this month",
                                subtitle = "Add expenses to see category and daily spending charts."
                            )
                        }
                    } else {
                        item {
                            ChartContainer(title = "Category Breakdown") {
                                CategoryDonutAndLegend(items = report.categoryExpenses)
                                Spacer(modifier = Modifier.height(12.dp))
                                report.categoryExpenses.forEach { cat ->
                                    Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(cat.categoryName, style = MaterialTheme.typography.bodyMedium, color = colors.text)
                                            Text(
                                                "${CurrencyUtils.formatBDT(cat.totalPaisa)} (${cat.percentage}%)",
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                                color = colors.text
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        LinearProgressIndicator(
                                            progress = { (cat.percentage / 100f).coerceIn(0f, 1f) },
                                            color = parseColorHexOrDefault(cat.colorHex, colors.reportsAccent.main),
                                            trackColor = colors.surfaceElevated,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(3.dp))
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            ChartContainer(title = "Daily Spending Trend") {
                                DailySpendingChart(
                                    points = report.dailySpending,
                                    barColor = colors.reportsAccent.main
                                )
                            }
                        }

                        item {
                            AppCard {
                                Text("By Payment Method", style = MaterialTheme.typography.titleMedium, color = colors.text)
                                Spacer(modifier = Modifier.height(8.dp))
                                report.paymentMethodBreakdown.forEach { item ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 5.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            "${item.paymentMethod.label} (${item.count})",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colors.text
                                        )
                                        Text(
                                            "${CurrencyUtils.formatBDT(item.totalPaisa)} • ${item.percentage}%",
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = colors.textSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colors.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            IconButton(onClick = viewModel::previousYear) {
                                Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous year", tint = colors.text)
                            }
                            Text(
                                text = state.selectedYear.toString(),
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.text
                            )
                            IconButton(onClick = viewModel::nextYear) {
                                Icon(Icons.Rounded.ChevronRight, contentDescription = "Next year", tint = colors.text)
                            }
                        }
                    }
                }

                val yearly = state.yearlyReport
                if (yearly != null) {
                    item {
                        CashFlowSummaryCard(
                            incomePaisa = yearly.totalIncomePaisa,
                            expensePaisa = yearly.totalExpensePaisa,
                            netPaisa = yearly.netCashFlowPaisa
                        )
                    }
                    item {
                        ChartContainer(title = "Income vs Expense (${yearly.year})") {
                            IncomeVsExpenseBarChart(
                                points = yearly.monthlyComparison,
                                incomeColor = colors.income,
                                expenseColor = colors.expense,
                                labelColor = colors.textSecondary
                            )
                        }
                    }
                    item {
                        AppCard {
                            Text("Yearly Highlights", style = MaterialTheme.typography.titleMedium, color = colors.text)
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("Highest Spending Month", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                                    Text(
                                        yearly.highestSpendingMonth?.let {
                                            "${it.label} (${CurrencyUtils.formatBDT(it.expensePaisa)})"
                                        } ?: "—",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.expense
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("Lowest Spending Month", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                                    Text(
                                        yearly.lowestSpendingMonth?.let {
                                            "${it.label} (${CurrencyUtils.formatBDT(it.expensePaisa)})"
                                        } ?: "—",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.income
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun CashFlowSummaryCard(
    incomePaisa: Long,
    expensePaisa: Long,
    netPaisa: Long
) {
    val colors = LocalAppColors.current
    AppCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("Income", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                Text(
                    CurrencyUtils.formatBDT(incomePaisa),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.income
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Expenses", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                Text(
                    CurrencyUtils.formatBDT(expensePaisa),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.expense
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("Net", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                Text(
                    CurrencyUtils.formatBDT(netPaisa, includeSign = true),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (netPaisa >= 0) colors.income else colors.expense
                )
            }
        }
    }
}

@Composable
private fun DailySpendingChart(
    points: List<DailySpendingPoint>,
    barColor: Color
) {
    val maxVal = points.maxOfOrNull { it.totalPaisa }?.coerceAtLeast(1L) ?: 1L
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(110.dp)
    ) {
        val count = points.size.coerceAtLeast(1)
        val slotWidth = size.width / count
        val barWidth = (slotWidth * 0.65f).coerceAtLeast(4f)
        points.forEachIndexed { idx, pt ->
            val height = (pt.totalPaisa.toFloat() / maxVal.toFloat()) * (size.height - 6f)
            drawRoundRect(
                color = barColor,
                topLeft = Offset(idx * slotWidth + (slotWidth - barWidth) / 2f, size.height - height),
                size = Size(barWidth, height.coerceAtLeast(2f)),
                cornerRadius = CornerRadius(4f, 4f)
            )
        }
    }
}
