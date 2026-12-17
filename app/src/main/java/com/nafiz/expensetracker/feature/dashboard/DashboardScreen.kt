package com.nafiz.expensetracker.feature.dashboard

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.nafiz.expensetracker.core.common.CurrencyUtils
import com.nafiz.expensetracker.core.common.DateUtils
import com.nafiz.expensetracker.core.designsystem.AppDimensions
import com.nafiz.expensetracker.core.designsystem.AppSpacing
import com.nafiz.expensetracker.core.designsystem.BudgetProgressBar
import com.nafiz.expensetracker.core.designsystem.ChartContainer
import com.nafiz.expensetracker.core.designsystem.EmptyStateView
import com.nafiz.expensetracker.core.designsystem.FinancialSummaryCard
import com.nafiz.expensetracker.core.designsystem.IncomeExpenseSummaryPair
import com.nafiz.expensetracker.core.designsystem.LocalAdaptiveInfo
import com.nafiz.expensetracker.core.designsystem.LocalAppColors
import com.nafiz.expensetracker.core.designsystem.MonthSelectorBar
import com.nafiz.expensetracker.core.designsystem.ResponsiveMaxWidthContainer
import com.nafiz.expensetracker.core.designsystem.SectionHeader
import com.nafiz.expensetracker.core.designsystem.TransactionRowItem
import com.nafiz.expensetracker.core.designsystem.parseColorHexOrDefault
import com.nafiz.expensetracker.domain.model.CategoryBreakdownItem
import com.nafiz.expensetracker.domain.model.DailyFinancialTotal
import com.nafiz.expensetracker.domain.model.DashboardSummary
import com.nafiz.expensetracker.domain.model.InsightTone
import com.nafiz.expensetracker.domain.model.MonthlyTrendPoint
import com.nafiz.expensetracker.domain.model.OfflineInsight
import com.nafiz.expensetracker.domain.model.UserProfileAndPreferences
import java.io.File

@Composable
fun DashboardScreen(
    onAddTransaction: () -> Unit,
    onOpenTransactions: () -> Unit,
    onOpenTransactionDetail: (String) -> Unit,
    onOpenReports: () -> Unit,
    onOpenCategories: () -> Unit,
    onOpenBudgets: () -> Unit,
    onOpenNotifications: () -> Unit = {},
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = LocalAppColors.current
    val adaptiveInfo = LocalAdaptiveInfo.current

    if (state.isLoading || state.summary == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = colors.primary)
        }
        return
    }

    val summary = state.summary!!
    val prefs = state.prefs

    ResponsiveMaxWidthContainer(maxWidth = AppDimensions.maxContentWidth) {
        if (adaptiveInfo.isTwoColumnCapable) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.surface)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = AppSpacing.xl, vertical = AppSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.lg)
            ) {
                DashboardHeaderAndMonthRow(
                    prefs = prefs,
                    selectedMonth = state.selectedMonth,
                    isTwoColumn = true,
                    onPreviousMonth = viewModel::previousMonth,
                    onNextMonth = viewModel::nextMonth,
                    onOpenNotifications = onOpenNotifications
                )
                HorizontalDivider(thickness = 0.5.dp, color = colors.border)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.xxl),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.lg)
                    ) {
                        BalanceAndBudgetOverview(
                            summary = summary,
                            selectedMonth = state.selectedMonth,
                            onOpenBudgets = onOpenBudgets
                        )
                        IncomeExpenseSummaryPair(
                            incomePaisa = summary.totalIncomePaisa,
                            expensePaisa = summary.totalExpensePaisa
                        )
                        HorizontalDivider(thickness = 0.5.dp, color = colors.border)
                        SpendFrequencySection(
                            points = state.spendFrequencyPoints,
                            selectedPeriod = state.spendFrequencyPeriod,
                            onSelectPeriod = viewModel::setSpendFrequencyPeriod
                        )
                        HorizontalDivider(thickness = 0.5.dp, color = colors.border)
                        CashFlowChartBlock(points = summary.monthlyTrend)
                        HorizontalDivider(thickness = 0.5.dp, color = colors.border)
                        DailyExpenseTrendBlock(days = state.dailyTrend)
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.lg)
                    ) {
                        QuickLinksRow(
                            onOpenReports = onOpenReports,
                            onOpenBudgets = onOpenBudgets,
                            onOpenCategories = onOpenCategories
                        )
                        state.insight?.let {
                            HorizontalDivider(thickness = 0.5.dp, color = colors.border)
                            InsightLine(it)
                        }
                        if (summary.budgetAlerts.isNotEmpty()) {
                            HorizontalDivider(thickness = 0.5.dp, color = colors.border)
                            BudgetAlertsBlock(summary = summary)
                        }
                        if (summary.categoryBreakdown.isNotEmpty()) {
                            HorizontalDivider(thickness = 0.5.dp, color = colors.border)
                            CategoryBreakdownBlock(items = summary.categoryBreakdown.take(5))
                        }
                        HorizontalDivider(thickness = 0.5.dp, color = colors.border)
                        RecentTransactionsBlock(
                            summary = summary,
                            prefs = prefs,
                            onOpenTransactions = onOpenTransactions,
                            onOpenTransactionDetail = onOpenTransactionDetail
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.surface),
                contentPadding = PaddingValues(AppSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.lg)
            ) {
                item {
                    DashboardHeaderAndMonthRow(
                        prefs = prefs,
                        selectedMonth = state.selectedMonth,
                        isTwoColumn = false,
                        onPreviousMonth = viewModel::previousMonth,
                        onNextMonth = viewModel::nextMonth,
                        onOpenNotifications = onOpenNotifications
                    )
                }
                item {
                    BalanceAndBudgetOverview(
                        summary = summary,
                        selectedMonth = state.selectedMonth,
                        onOpenBudgets = onOpenBudgets
                    )
                }
                item {
                    IncomeExpenseSummaryPair(
                        incomePaisa = summary.totalIncomePaisa,
                        expensePaisa = summary.totalExpensePaisa
                    )
                }
                item {
                    HorizontalDivider(thickness = 0.5.dp, color = colors.border)
                    Spacer(modifier = Modifier.height(AppSpacing.md))
                    QuickLinksRow(
                        onOpenReports = onOpenReports,
                        onOpenBudgets = onOpenBudgets,
                        onOpenCategories = onOpenCategories
                    )
                }
                state.insight?.let { insight ->
                    item {
                        HorizontalDivider(thickness = 0.5.dp, color = colors.border)
                        Spacer(modifier = Modifier.height(AppSpacing.md))
                        InsightLine(insight)
                    }
                }
                if (summary.budgetAlerts.isNotEmpty()) {
                    item {
                        HorizontalDivider(thickness = 0.5.dp, color = colors.border)
                        Spacer(modifier = Modifier.height(AppSpacing.md))
                        BudgetAlertsBlock(summary = summary)
                    }
                }
                item {
                    HorizontalDivider(thickness = 0.5.dp, color = colors.border)
                    Spacer(modifier = Modifier.height(AppSpacing.md))
                    SpendFrequencySection(
                        points = state.spendFrequencyPoints,
                        selectedPeriod = state.spendFrequencyPeriod,
                        onSelectPeriod = viewModel::setSpendFrequencyPeriod
                    )
                }
                item {
                    HorizontalDivider(thickness = 0.5.dp, color = colors.border)
                    Spacer(modifier = Modifier.height(AppSpacing.md))
                    CashFlowChartBlock(points = summary.monthlyTrend)
                }
                item {
                    HorizontalDivider(thickness = 0.5.dp, color = colors.border)
                    Spacer(modifier = Modifier.height(AppSpacing.md))
                    DailyExpenseTrendBlock(days = state.dailyTrend)
                }
                if (summary.categoryBreakdown.isNotEmpty()) {
                    item {
                        HorizontalDivider(thickness = 0.5.dp, color = colors.border)
                        Spacer(modifier = Modifier.height(AppSpacing.md))
                        CategoryBreakdownBlock(items = summary.categoryBreakdown.take(5))
                    }
                }
                item {
                    HorizontalDivider(thickness = 0.5.dp, color = colors.border)
                    Spacer(modifier = Modifier.height(AppSpacing.md))
                    RecentTransactionsBlock(
                        summary = summary,
                        prefs = prefs,
                        onOpenTransactions = onOpenTransactions,
                        onOpenTransactionDetail = onOpenTransactionDetail
                    )
                }
            }
        }
    }
}

@Composable
private fun DashboardHeaderAndMonthRow(
    prefs: UserProfileAndPreferences,
    selectedMonth: String,
    isTwoColumn: Boolean,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onOpenNotifications: () -> Unit
) {
    val colors = LocalAppColors.current
    if (isTwoColumn) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            ProfileHeaderIdentity(prefs = prefs, modifier = Modifier.weight(1f))
            Row(verticalAlignment = Alignment.CenterVertically) {
                MonthSelectorBar(
                    monthKey = selectedMonth,
                    onPreviousMonth = onPreviousMonth,
                    onNextMonth = onNextMonth,
                    modifier = Modifier.width(240.dp)
                )
                IconButton(onClick = onOpenNotifications) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsNone,
                        contentDescription = "Notifications",
                        tint = colors.text
                    )
                }
            }
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                ProfileHeaderIdentity(prefs = prefs, modifier = Modifier.weight(1f))
                IconButton(onClick = onOpenNotifications) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsNone,
                        contentDescription = "Notifications",
                        tint = colors.text
                    )
                }
            }
            MonthSelectorBar(
                monthKey = selectedMonth,
                onPreviousMonth = onPreviousMonth,
                onNextMonth = onNextMonth
            )
        }
    }
}

@Composable
private fun ProfileHeaderIdentity(
    prefs: UserProfileAndPreferences,
    modifier: Modifier = Modifier
) {
    val colors = LocalAppColors.current
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier) {
        val avatarFile = prefs.profileAvatarPath?.let { File(it) }?.takeIf { it.exists() }
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(colors.surfaceElevated),
            contentAlignment = Alignment.Center
        ) {
            if (avatarFile != null) {
                AsyncImage(
                    model = avatarFile,
                    contentDescription = "Profile photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Person,
                    contentDescription = null,
                    tint = colors.textSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Spacer(modifier = Modifier.width(AppSpacing.md))
        Column {
            Text(
                text = prefs.profileName,
                style = MaterialTheme.typography.titleMedium,
                color = colors.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = prefs.profileSubtitle.ifBlank { "Offline Personal Finance" },
                style = MaterialTheme.typography.labelMedium,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun BalanceAndBudgetOverview(
    summary: DashboardSummary,
    selectedMonth: String,
    onOpenBudgets: () -> Unit
) {
    val colors = LocalAppColors.current
    val gradientColors = listOf(
        Color(0xFF7B4DFF),
        Color(0xFF8B62FF),
        Color(0xFFF68A6B)
    )
    Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.md)) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = Color.Transparent
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.linearGradient(gradientColors))
                    .padding(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Total Balance",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                        Text(
                            text = DateUtils.formatMonthLabel(selectedMonth),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                    Text(
                        text = CurrencyUtils.formatBDT(summary.remainingBalancePaisa),
                        style = MaterialTheme.typography.displaySmall,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.ArrowDownward,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.9f),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Column {
                                Text("Income", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
                                Text(
                                    CurrencyUtils.formatBDT(summary.totalIncomePaisa),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
                                    color = Color.White
                                )
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.ArrowUpward,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.9f),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Expenses", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
                                Text(
                                    CurrencyUtils.formatBDT(summary.totalExpensePaisa),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }

        val limit = summary.totalBudgetLimitPaisa
        val remaining = summary.remainingBudgetPaisa
        if (limit != null && limit > 0L && remaining != null) {
            val spent = (limit - remaining).coerceAtLeast(0L)
            val pct = ((spent.toFloat() / limit.toFloat()) * 100f).toInt()
            BudgetProgressBar(
                label = "Monthly Budget",
                usedPaisa = spent,
                limitPaisa = limit,
                percentageUsed = pct,
                isExceeded = remaining < 0L,
                onClick = onOpenBudgets
            )
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenBudgets)
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Monthly Budget", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                Text("Set limit", style = MaterialTheme.typography.labelMedium, color = colors.primary)
            }
        }
    }
}

@Composable
private fun QuickLinksRow(
    onOpenReports: () -> Unit,
    onOpenBudgets: () -> Unit,
    onOpenCategories: () -> Unit
) {
    val colors = LocalAppColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = "Reports",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = colors.reportsAccent.main,
            modifier = Modifier.clickable(onClick = onOpenReports).padding(vertical = 4.dp)
        )
        Text(
            text = "Budgets",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = colors.budgetAccent.main,
            modifier = Modifier.clickable(onClick = onOpenBudgets).padding(vertical = 4.dp)
        )
        Text(
            text = "Categories",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = colors.primary,
            modifier = Modifier.clickable(onClick = onOpenCategories).padding(vertical = 4.dp)
        )
    }
}

@Composable
private fun InsightLine(insight: OfflineInsight) {
    val colors = LocalAppColors.current
    val accent = when (insight.tone) {
        InsightTone.POSITIVE -> colors.income
        InsightTone.WARNING -> colors.warning
        InsightTone.NEUTRAL -> colors.primary
    }
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = insight.title,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = accent
        )
        Text(
            text = insight.message,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary
        )
    }
}

@Composable
private fun BudgetAlertsBlock(summary: DashboardSummary) {
    val colors = LocalAppColors.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Budget Alerts", style = MaterialTheme.typography.titleMedium, color = colors.text)
        summary.budgetAlerts.forEach { alert ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(alert.categoryName, style = MaterialTheme.typography.bodyMedium, color = colors.text)
                Text(
                    text = "${alert.percentageUsed}% used",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"),
                    color = if (alert.isExceeded) colors.expense else colors.warning
                )
            }
        }
    }
}

@Composable
private fun SpendFrequencySection(
    points: List<Long>,
    selectedPeriod: SpendFrequencyPeriod,
    onSelectPeriod: (SpendFrequencyPeriod) -> Unit
) {
    val colors = LocalAppColors.current
    val splineGreen = Color(0xFF00C853)
    val pillSoftGreen = if (colors.isDark) Color(0xFF153826) else Color(0xFFE8F8EE)
    val hasData = points.any { it > 0L }

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Spend Frequency",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = colors.text
        )
        Spacer(modifier = Modifier.height(12.dp))
        if (!hasData) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No expenses recorded for ${selectedPeriod.label.lowercase()}.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
            }
        } else {
            val maxVal = points.maxOrNull()?.coerceAtLeast(1L) ?: 1L
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
            ) {
                val h = size.height - 16f
                val w = size.width
                val stepX = if (points.size > 1) w / (points.size - 1) else w
                val coords = points.mapIndexed { index, value ->
                    val x = index * stepX
                    val y = (size.height - 8f) - (value.toFloat() / maxVal.toFloat()) * h
                    Offset(x, y)
                }

                if (coords.size >= 2) {
                    val strokePath = Path().apply {
                        moveTo(coords.first().x, coords.first().y)
                        for (i in 0 until coords.size - 1) {
                            val p0 = coords[i]
                            val p1 = coords[i + 1]
                            val controlX = (p0.x + p1.x) / 2f
                            cubicTo(controlX, p0.y, controlX, p1.y, p1.x, p1.y)
                        }
                    }

                    val fillPath = Path().apply {
                        addPath(strokePath)
                        lineTo(coords.last().x, size.height)
                        lineTo(coords.first().x, size.height)
                        close()
                    }

                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                splineGreen.copy(alpha = 0.24f),
                                splineGreen.copy(alpha = 0.0f)
                            )
                        )
                    )
                    drawPath(
                        path = strokePath,
                        color = splineGreen,
                        style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SpendFrequencyPeriod.entries.forEach { period ->
                val isSelected = period == selectedPeriod
                Surface(
                    shape = CircleShape,
                    color = if (isSelected) pillSoftGreen else Color.Transparent,
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .clickable { onSelectPeriod(period) }
                ) {
                    Text(
                        text = period.label,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                        ),
                        color = if (isSelected) splineGreen else colors.textSecondary,
                        maxLines = 1,
                        modifier = Modifier
                            .padding(vertical = 8.dp)
                            .let { it },
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun CashFlowChartBlock(points: List<MonthlyTrendPoint>) {
    val colors = LocalAppColors.current
    val hasData = points.any { it.incomePaisa > 0L || it.expensePaisa > 0L }
    ChartContainer(title = "Monthly Income vs Expense", periodBadge = "6 Months") {
        if (!hasData) {
            Text(
                text = "No monthly income or expense data yet.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary
            )
        } else {
            IncomeVsExpenseBarChart(
                points = points,
                incomeColor = colors.income,
                expenseColor = colors.expense,
                labelColor = colors.textSecondary
            )
        }
    }
}

@Composable
private fun DailyExpenseTrendBlock(days: List<DailyFinancialTotal>) {
    val colors = LocalAppColors.current
    val hasExpenses = days.any { it.expensePaisa > 0L }
    ChartContainer(title = "Daily Expense Trend", periodBadge = "${days.size}d") {
        if (!hasExpenses) {
            Text(
                text = "No daily expenses recorded for this month.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary
            )
        } else {
            val maxVal = days.maxOfOrNull { it.expensePaisa }?.coerceAtLeast(1L) ?: 1L
            Row(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.height(104.dp).padding(end = 8.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(CurrencyUtils.formatBDT(maxVal), style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                    Text("0", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                }
                Canvas(
                    modifier = Modifier
                        .weight(1f)
                        .height(104.dp)
                ) {
                    val h = size.height - 6f
                    listOf(0f, 1f).forEach { fraction ->
                        val y = h * (1f - fraction) + 3f
                        drawLine(
                            color = colors.border,
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1f
                        )
                    }
                    val count = days.size.coerceAtLeast(1)
                    val slotWidth = size.width / count
                    val barWidth = (slotWidth * 0.6f).coerceIn(3f, 20f)
                    days.forEachIndexed { idx, day ->
                        if (day.expensePaisa > 0L) {
                            val barH = (day.expensePaisa.toFloat() / maxVal.toFloat()) * h
                            drawRoundRect(
                                color = colors.expense,
                                topLeft = Offset(idx * slotWidth + (slotWidth - barWidth) / 2f, size.height - barH),
                                size = Size(barWidth, barH.coerceAtLeast(3f)),
                                cornerRadius = CornerRadius(3f, 3f)
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 32.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("1", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                Text("10", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                Text("20", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                Text(days.size.toString(), style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
            }
        }
    }
}

@Composable
private fun CategoryBreakdownBlock(items: List<CategoryBreakdownItem>) {
    ChartContainer(title = "Spending Breakdown") {
        CategoryDonutAndLegend(items = items)
    }
}

@Composable
private fun RecentTransactionsBlock(
    summary: DashboardSummary,
    prefs: UserProfileAndPreferences,
    onOpenTransactions: () -> Unit,
    onOpenTransactionDetail: (String) -> Unit
) {
    val colors = LocalAppColors.current
    Column {
        SectionHeader(
            title = "Recent Transactions",
            actionLabel = "See All",
            onActionClick = onOpenTransactions
        )
        Spacer(modifier = Modifier.height(AppSpacing.xs))
        if (summary.recentTransactions.isEmpty()) {
            EmptyStateView(
                icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                title = "No transactions this month",
                subtitle = "Tap Add to record your first income or expense."
            )
        } else {
            summary.recentTransactions.forEachIndexed { index, tx ->
                if (index > 0) {
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = colors.border,
                        modifier = Modifier.padding(start = 52.dp)
                    )
                }
                TransactionRowItem(
                    tx = tx,
                    dateFormat = prefs.dateFormat,
                    onClick = { onOpenTransactionDetail(tx.id) }
                )
            }
        }
    }
}

@Composable
fun IncomeVsExpenseBarChart(
    points: List<MonthlyTrendPoint>,
    incomeColor: Color,
    expenseColor: Color,
    labelColor: Color,
    modifier: Modifier = Modifier
) {
    val colors = LocalAppColors.current
    val maxVal = points.maxOfOrNull { maxOf(it.incomePaisa, it.expensePaisa) }?.coerceAtLeast(1L) ?: 1L
    Column(modifier = modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.height(128.dp).padding(end = 8.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(CurrencyUtils.formatBDT(maxVal), style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                Text("0", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
            }
            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .height(128.dp)
            ) {
                val chartHeight = size.height - 6f
                listOf(0f, 1f).forEach { fraction ->
                    val y = chartHeight * (1f - fraction) + 3f
                    drawLine(
                        color = colors.border,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1f
                    )
                }

                val groupCount = points.size.coerceAtLeast(1)
                val groupWidth = size.width / groupCount
                val barWidth = (groupWidth * 0.26f).coerceAtMost(24f)
                val gap = barWidth * 0.22f

                points.forEachIndexed { idx, pt ->
                    val centerX = groupWidth * idx + groupWidth / 2f
                    val incHeight = (pt.incomePaisa.toFloat() / maxVal.toFloat()) * chartHeight
                    val expHeight = (pt.expensePaisa.toFloat() / maxVal.toFloat()) * chartHeight

                    if (pt.incomePaisa > 0) {
                        drawRoundRect(
                            color = incomeColor,
                            topLeft = Offset(centerX - barWidth - gap / 2f, size.height - incHeight),
                            size = Size(barWidth, incHeight.coerceAtLeast(3f)),
                            cornerRadius = CornerRadius(3f, 3f)
                        )
                    }
                    if (pt.expensePaisa > 0) {
                        drawRoundRect(
                            color = expenseColor,
                            topLeft = Offset(centerX + gap / 2f, size.height - expHeight),
                            size = Size(barWidth, expHeight.coerceAtLeast(3f)),
                            cornerRadius = CornerRadius(3f, 3f)
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth().padding(start = 32.dp), horizontalArrangement = Arrangement.SpaceAround) {
            points.forEach { pt ->
                Text(text = pt.label, style = MaterialTheme.typography.labelSmall, color = labelColor)
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            ChartLegendDot(color = incomeColor, label = "Income")
            ChartLegendDot(color = expenseColor, label = "Expense")
        }
    }
}

@Composable
private fun ChartLegendDot(color: Color, label: String) {
    val colors = LocalAppColors.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(text = label, style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
    }
}

@Composable
fun CategoryDonutAndLegend(items: List<CategoryBreakdownItem>) {
    val colors = LocalAppColors.current
    val total = items.sumOf { it.totalPaisa }.coerceAtLeast(1L)

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(104.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(4.dp)) {
                val gapDegrees = if (items.size > 1) 3f else 0f
                var startAngle = -90f
                items.forEach { item ->
                    val rawSweep = (item.totalPaisa.toFloat() / total.toFloat()) * 360f
                    val sweep = (rawSweep - gapDegrees).coerceAtLeast(2f)
                    drawArc(
                        color = parseColorHexOrDefault(item.colorHex, colors.primary),
                        startAngle = startAngle,
                        sweepAngle = sweep,
                        useCenter = false,
                        style = Stroke(width = 18f, cap = StrokeCap.Round)
                    )
                    startAngle += rawSweep
                }
            }
            Text(
                text = CurrencyUtils.formatBDT(total),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 10.sp,
                    fontFeatureSettings = "tnum"
                ),
                color = colors.text,
                maxLines = 1
            )
        }
        Spacer(modifier = Modifier.width(16.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items.forEach { item ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(parseColorHexOrDefault(item.colorHex, colors.primary))
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = item.categoryName,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.text,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "${item.percentage}%",
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        color = colors.textSecondary
                    )
                }
            }
        }
    }
}
