package com.nafiz.expensetracker.feature.analytics

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nafiz.expensetracker.core.common.CurrencyUtils
import com.nafiz.expensetracker.core.common.DateUtils
import com.nafiz.expensetracker.core.designsystem.AppDimensions
import com.nafiz.expensetracker.core.designsystem.AppSpacing
import com.nafiz.expensetracker.core.designsystem.EmptyStateView
import com.nafiz.expensetracker.core.designsystem.LocalAdaptiveInfo
import com.nafiz.expensetracker.core.designsystem.LocalAppColors
import com.nafiz.expensetracker.core.designsystem.ResponsiveMaxWidthContainer
import com.nafiz.expensetracker.core.designsystem.TransactionRowItem
import com.nafiz.expensetracker.core.designsystem.parseColorHexOrDefault
import com.nafiz.expensetracker.domain.model.AnalyticsPeriod
import com.nafiz.expensetracker.domain.model.CategoryAnalyticsItem
import com.nafiz.expensetracker.domain.model.ComparisonDirection
import com.nafiz.expensetracker.domain.model.DailyFinancialTotal
import com.nafiz.expensetracker.domain.model.DailyRangeAnalytics
import com.nafiz.expensetracker.domain.model.DateFormatPreference
import com.nafiz.expensetracker.domain.model.ExpensePrediction
import com.nafiz.expensetracker.domain.model.InsightTone
import com.nafiz.expensetracker.domain.model.ItemSpendSummary
import com.nafiz.expensetracker.domain.model.SmartAnalyticsInsight
import com.nafiz.expensetracker.domain.model.TransactionType
import com.nafiz.expensetracker.domain.model.TransactionWithCategory
import com.nafiz.expensetracker.domain.model.YesterdayVsTodayComparison

@Composable
fun AnalyticsScreen(
    onOpenTransactionDetail: (String) -> Unit,
    viewModel: AnalyticsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = LocalAppColors.current
    val adaptiveInfo = LocalAdaptiveInfo.current
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    if (state.isLoading || state.dailyRangeAnalytics == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = colors.primary)
        }
        return
    }

    val dailyAnalytics = state.dailyRangeAnalytics!!

    ResponsiveMaxWidthContainer(maxWidth = AppDimensions.maxContentWidth) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.surface)
        ) {
            // Minimal Header: Title + Period Switcher + Subtle Text Tabs
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AppSpacing.lg, vertical = AppSpacing.md),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Analytics",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.text
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = viewModel::previousPeriod, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous", tint = colors.textSecondary)
                        }
                        Text(
                            text = state.periodLabel,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = colors.text
                        )
                        IconButton(onClick = viewModel::nextPeriod, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Rounded.ChevronRight, contentDescription = "Next", tint = colors.textSecondary)
                        }
                    }
                }

                // Simple Period Selector (text-only, no heavy boxes)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.lg)
                ) {
                    AnalyticsPeriod.entries.forEach { period ->
                        val selected = state.period == period
                        Text(
                            text = period.label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                            ),
                            color = if (selected) colors.primary else colors.textSecondary,
                            modifier = Modifier
                                .clickable { viewModel.setPeriod(period) }
                                .padding(vertical = 4.dp)
                        )
                    }
                }

                if (!adaptiveInfo.isTwoColumnCapable) {
                    HorizontalDivider(thickness = 0.5.dp, color = colors.border)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.lg)
                    ) {
                        listOf("Daily", "Compare", "Predict", "Categories", "Insights").forEachIndexed { idx, label ->
                            val selected = selectedTab == idx
                            Column(
                                modifier = Modifier
                                    .clickable { selectedTab = idx }
                                    .padding(vertical = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                    ),
                                    color = if (selected) colors.text else colors.textSecondary
                                )
                                if (selected) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Box(
                                        modifier = Modifier
                                            .width(24.dp)
                                            .height(2.dp)
                                            .background(colors.primary)
                                    )
                                }
                            }
                        }
                    }
                }
            }
            HorizontalDivider(thickness = 0.5.dp, color = colors.border)

            if (adaptiveInfo.isTwoColumnCapable) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(AppSpacing.xl)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.xxl),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(AppSpacing.xl)
                        ) {
                            DailyOverviewSection(
                                analytics = dailyAnalytics,
                                selectedDate = state.selectedDate,
                                selectedDateTransactions = state.selectedDateTransactions,
                                dateFormat = state.dateFormat,
                                onSelectDate = viewModel::selectDate,
                                onPrevDate = viewModel::previousSelectedDate,
                                onNextDate = viewModel::nextSelectedDate,
                                onOpenTransactionDetail = onOpenTransactionDetail
                            )
                            HorizontalDivider(thickness = 0.5.dp, color = colors.border)
                            state.yesterdayVsToday?.let {
                                YesterdayVsTodaySection(
                                    comparison = it,
                                    dateFormat = state.dateFormat,
                                    onOpenTransactionDetail = onOpenTransactionDetail
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(AppSpacing.xl)
                        ) {
                            state.tomorrowPrediction?.let {
                                TomorrowPredictionSection(prediction = it, dateFormat = state.dateFormat)
                            }
                            HorizontalDivider(thickness = 0.5.dp, color = colors.border)
                            CategoryAnalysisSection(
                                categories = state.categoryAnalytics,
                                frequentItems = state.frequentItems,
                                selectedCategoryId = state.selectedCategoryId,
                                selectedCategoryTransactions = state.selectedCategoryTransactions,
                                dateFormat = state.dateFormat,
                                onSelectCategory = viewModel::selectCategory,
                                onOpenTransactionDetail = onOpenTransactionDetail
                            )
                            HorizontalDivider(thickness = 0.5.dp, color = colors.border)
                            SmartInsightsSection(insights = state.insights)
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(AppSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.lg)
                ) {
                    when (selectedTab) {
                        0 -> item {
                            DailyOverviewSection(
                                analytics = dailyAnalytics,
                                selectedDate = state.selectedDate,
                                selectedDateTransactions = state.selectedDateTransactions,
                                dateFormat = state.dateFormat,
                                onSelectDate = viewModel::selectDate,
                                onPrevDate = viewModel::previousSelectedDate,
                                onNextDate = viewModel::nextSelectedDate,
                                onOpenTransactionDetail = onOpenTransactionDetail
                            )
                        }

                        1 -> item {
                            state.yesterdayVsToday?.let {
                                YesterdayVsTodaySection(
                                    comparison = it,
                                    dateFormat = state.dateFormat,
                                    onOpenTransactionDetail = onOpenTransactionDetail
                                )
                            }
                        }

                        2 -> item {
                            state.tomorrowPrediction?.let {
                                TomorrowPredictionSection(prediction = it, dateFormat = state.dateFormat)
                            }
                        }

                        3 -> item {
                            CategoryAnalysisSection(
                                categories = state.categoryAnalytics,
                                frequentItems = state.frequentItems,
                                selectedCategoryId = state.selectedCategoryId,
                                selectedCategoryTransactions = state.selectedCategoryTransactions,
                                dateFormat = state.dateFormat,
                                onSelectCategory = viewModel::selectCategory,
                                onOpenTransactionDetail = onOpenTransactionDetail
                            )
                        }

                        else -> item {
                            SmartInsightsSection(insights = state.insights)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyOverviewSection(
    analytics: DailyRangeAnalytics,
    selectedDate: String,
    selectedDateTransactions: List<TransactionWithCategory>,
    dateFormat: DateFormatPreference,
    onSelectDate: (String) -> Unit,
    onPrevDate: () -> Unit,
    onNextDate: () -> Unit,
    onOpenTransactionDetail: (String) -> Unit
) {
    val colors = LocalAppColors.current
    Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.md)) {
        // Key totals in a clean borderless row
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            MetricColumn("Spent", CurrencyUtils.formatBDT(analytics.totalExpensePaisa), colors.text)
            MetricColumn("Income", CurrencyUtils.formatBDT(analytics.totalIncomePaisa), colors.income)
            MetricColumn(
                "Net",
                CurrencyUtils.formatBDT(analytics.netBalancePaisa, includeSign = true),
                if (analytics.netBalancePaisa >= 0L) colors.income else colors.expense
            )
            MetricColumn("Tx", analytics.totalTransactions.toString(), colors.textSecondary, alignEnd = true)
        }

        if (analytics.highestSpendingDay != null || analytics.lowestSpendingDay != null) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = "Peak: " + (analytics.highestSpendingDay?.let {
                        "${DateUtils.formatDisplayDate(it.date, dateFormat)} (${CurrencyUtils.formatBDT(it.expensePaisa)})"
                    } ?: "—"),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary
                )
                Text(
                    text = "Low: " + (analytics.lowestSpendingDay?.let {
                        CurrencyUtils.formatBDT(it.expensePaisa)
                    } ?: "—"),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary
                )
            }
        }

        HorizontalDivider(thickness = 0.5.dp, color = colors.border)

        // Simple Daily Bar Chart
        Text("Daily Trend", style = MaterialTheme.typography.titleMedium, color = colors.text)
        DailyExpenseBarChart(
            days = analytics.days,
            selectedDate = selectedDate,
            barColor = colors.reports.copy(alpha = 0.65f),
            selectedBarColor = colors.primary
        )
        if (analytics.days.size > 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                analytics.days.filter { it.expensePaisa > 0L || it.date == selectedDate }.forEach { day ->
                    val isSelected = day.date == selectedDate
                    Text(
                        text = DateUtils.formatDisplayDate(day.date, dateFormat),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        ),
                        color = if (isSelected) colors.primary else colors.textSecondary,
                        modifier = Modifier
                            .clickable { onSelectDate(day.date) }
                            .padding(vertical = 4.dp)
                    )
                }
            }
        }

        HorizontalDivider(thickness = 0.5.dp, color = colors.border)

        // Selected Date Details
        val dayExpenses = selectedDateTransactions.filter { it.type == TransactionType.EXPENSE }
        val dayIncome = selectedDateTransactions.filter { it.type == TransactionType.INCOME }
        val dayExpTotal = dayExpenses.sumOf { it.amountPaisa }
        val dayIncTotal = dayIncome.sumOf { it.amountPaisa }
        val dayNet = dayIncTotal - dayExpTotal

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = DateUtils.formatDisplayDate(selectedDate, dateFormat),
                style = MaterialTheme.typography.titleMedium,
                color = colors.text
            )
            Row {
                IconButton(onClick = onPrevDate, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous date", tint = colors.textSecondary)
                }
                IconButton(onClick = onNextDate, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Rounded.ChevronRight, contentDescription = "Next date", tint = colors.textSecondary)
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            MetricColumn("Spent", CurrencyUtils.formatBDT(dayExpTotal), colors.text)
            MetricColumn("Income", CurrencyUtils.formatBDT(dayIncTotal), colors.income)
            MetricColumn("Net", CurrencyUtils.formatBDT(dayNet, includeSign = true), if (dayNet >= 0L) colors.income else colors.expense)
            MetricColumn("Count", selectedDateTransactions.size.toString(), colors.textSecondary, alignEnd = true)
        }

        if (dayExpenses.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                dayExpenses.groupBy { it.categoryName }.forEach { (catName, txs) ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(catName, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                        Text(
                            CurrencyUtils.formatBDT(txs.sumOf { it.amountPaisa }),
                            style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                            color = colors.text
                        )
                    }
                }
            }
        }

        if (selectedDateTransactions.isEmpty()) {
            EmptyStateView(
                icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                title = "No transactions on this date",
                subtitle = "Use the arrows above to inspect another day."
            )
        } else {
            Column {
                selectedDateTransactions.forEachIndexed { idx, tx ->
                    if (idx > 0) HorizontalDivider(thickness = 0.5.dp, color = colors.border)
                    TransactionRowItem(
                        tx = tx,
                        dateFormat = dateFormat,
                        onClick = { onOpenTransactionDetail(tx.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun YesterdayVsTodaySection(
    comparison: YesterdayVsTodayComparison,
    dateFormat: DateFormatPreference,
    onOpenTransactionDetail: (String) -> Unit
) {
    val colors = LocalAppColors.current
    val changeColor = when (comparison.direction) {
        ComparisonDirection.INCREASED -> colors.expense
        ComparisonDirection.DECREASED -> colors.income
        ComparisonDirection.UNCHANGED -> colors.textSecondary
    }
    val pctText = comparison.percentageChange?.let {
        if (it > 0) "+$it%" else "$it%"
    } ?: "New spend"

    Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.md)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Yesterday vs Today", style = MaterialTheme.typography.titleMedium, color = colors.text)
            Text(
                text = pctText,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = changeColor
            )
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            MetricColumn("Today", CurrencyUtils.formatBDT(comparison.todayExpensePaisa), colors.text)
            MetricColumn("Yesterday", CurrencyUtils.formatBDT(comparison.yesterdayExpensePaisa), colors.textSecondary)
            MetricColumn(
                label = when (comparison.direction) {
                    ComparisonDirection.INCREASED -> "More Today"
                    ComparisonDirection.DECREASED -> "Less Today"
                    ComparisonDirection.UNCHANGED -> "Difference"
                },
                value = CurrencyUtils.formatBDT(kotlin.math.abs(comparison.differencePaisa)),
                valueColor = changeColor,
                alignEnd = true
            )
        }

        if (comparison.categoryChanges.isNotEmpty()) {
            HorizontalDivider(thickness = 0.5.dp, color = colors.border)
            Text("By Category", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
            comparison.categoryChanges.forEach { cat ->
                val diffColor = when {
                    cat.differencePaisa > 0L -> colors.expense
                    cat.differencePaisa < 0L -> colors.income
                    else -> colors.textSecondary
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(cat.categoryName, style = MaterialTheme.typography.bodyMedium, color = colors.text)
                        Text(
                            "Today ${CurrencyUtils.formatBDT(cat.todayPaisa)} · Yest ${CurrencyUtils.formatBDT(cat.yesterdayPaisa)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary
                        )
                    }
                    Text(
                        text = CurrencyUtils.formatBDT(cat.differencePaisa, includeSign = true),
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"),
                        color = diffColor
                    )
                }
            }
        }

        if (comparison.topDriverTransactions.isNotEmpty()) {
            HorizontalDivider(thickness = 0.5.dp, color = colors.border)
            Text("Top Drivers Today", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
            comparison.topDriverTransactions.forEach { tx ->
                TransactionRowItem(tx = tx, dateFormat = dateFormat, onClick = { onOpenTransactionDetail(tx.id) })
            }
        }
    }
}

@Composable
private fun TomorrowPredictionSection(
    prediction: ExpensePrediction,
    dateFormat: DateFormatPreference
) {
    val colors = LocalAppColors.current
    Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Tomorrow's Estimate", style = MaterialTheme.typography.titleMedium, color = colors.text)
            Text(
                text = prediction.confidence.label,
                style = MaterialTheme.typography.labelMedium,
                color = colors.textSecondary
            )
        }
        Text(
            text = DateUtils.formatDisplayDate(prediction.targetDate, dateFormat),
            style = MaterialTheme.typography.labelMedium,
            color = colors.textSecondary
        )

        if (!prediction.isSufficient) {
            Text(
                text = prediction.explanation,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary
            )
        } else {
            Text(
                text = CurrencyUtils.formatBDT(prediction.estimatedPaisa),
                style = MaterialTheme.typography.displaySmall,
                color = colors.text
            )
            Text(
                text = "Expected range: ${CurrencyUtils.formatBDT(prediction.minRangePaisa)} – ${CurrencyUtils.formatBDT(prediction.maxRangePaisa)}",
                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                color = colors.primary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                MetricColumn("7d Avg", CurrencyUtils.formatBDT(prediction.recent7dAvgPaisa), colors.text)
                MetricColumn("30d Avg", CurrencyUtils.formatBDT(prediction.baseline30dAvgPaisa), colors.text)
                MetricColumn(
                    "Weekday",
                    prediction.weekdayAvgPaisa?.let { CurrencyUtils.formatBDT(it) } ?: "—",
                    colors.text,
                    alignEnd = true
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = prediction.explanation,
                style = MaterialTheme.typography.labelMedium,
                color = colors.textSecondary
            )
        }
    }
}

@Composable
private fun CategoryAnalysisSection(
    categories: List<CategoryAnalyticsItem>,
    frequentItems: List<ItemSpendSummary>,
    selectedCategoryId: String?,
    selectedCategoryTransactions: List<TransactionWithCategory>,
    dateFormat: DateFormatPreference,
    onSelectCategory: (String?) -> Unit,
    onOpenTransactionDetail: (String) -> Unit
) {
    val colors = LocalAppColors.current
    Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.md)) {
        if (categories.isEmpty()) {
            Text("No category expenses in this period.", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
            return
        }

        Text("Category Breakdown", style = MaterialTheme.typography.titleMedium, color = colors.text)
        val total = categories.sumOf { it.totalPaisa }.coerceAtLeast(1L)
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Canvas(modifier = Modifier.size(100.dp).padding(4.dp)) {
                val gap = if (categories.size > 1) 3f else 0f
                var start = -90f
                categories.take(6).forEach { cat ->
                    val rawSweep = (cat.totalPaisa.toFloat() / total.toFloat()) * 360f
                    drawArc(
                        color = parseColorHexOrDefault(cat.colorHex, colors.primary).copy(alpha = 0.85f),
                        startAngle = start,
                        sweepAngle = (rawSweep - gap).coerceAtLeast(2f),
                        useCenter = false,
                        style = Stroke(width = 18f, cap = StrokeCap.Round)
                    )
                    start += rawSweep
                }
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                categories.take(5).forEach { cat ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectCategory(cat.categoryId) },
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(parseColorHexOrDefault(cat.colorHex, colors.primary))
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(cat.categoryName, style = MaterialTheme.typography.bodyMedium, color = colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Text("${cat.percentageOfTotal}%", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                    }
                }
            }
        }

        HorizontalDivider(thickness = 0.5.dp, color = colors.border)

        categories.forEachIndexed { idx, cat ->
            if (idx > 0) HorizontalDivider(thickness = 0.5.dp, color = colors.border)
            val isSelected = cat.categoryId == selectedCategoryId
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (isSelected) colors.surfaceElevated else Color.Transparent)
                    .clickable { onSelectCategory(cat.categoryId) }
                    .padding(vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(cat.categoryName, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium), color = colors.text)
                        Text(
                            "${cat.transactionCount} tx · Avg ${CurrencyUtils.formatBDT(cat.averageTransactionPaisa)}/tx · Daily ${CurrencyUtils.formatBDT(cat.averageDailyPaisa)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            CurrencyUtils.formatBDT(cat.totalPaisa),
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"),
                            color = colors.text
                        )
                        val changeColor = when {
                            cat.changeVsPreviousPaisa > 0L -> colors.expense
                            cat.changeVsPreviousPaisa < 0L -> colors.income
                            else -> colors.textSecondary
                        }
                        Text(
                            text = "vs prev ${CurrencyUtils.formatBDT(cat.changeVsPreviousPaisa, includeSign = true)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = changeColor
                        )
                    }
                }
            }
        }

        val selectedCat = categories.firstOrNull { it.categoryId == selectedCategoryId }
        if (selectedCat != null) {
            val catItems = frequentItems.filter { it.categoryId == selectedCat.categoryId }
            HorizontalDivider(thickness = 0.5.dp, color = colors.border)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("${selectedCat.categoryName} Details", style = MaterialTheme.typography.titleMedium, color = colors.text)
                IconButton(onClick = { onSelectCategory(null) }, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = colors.textSecondary)
                }
            }
            if (catItems.isNotEmpty()) {
                catItems.take(5).forEach { item ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${item.title} (${item.count}x)", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                        Text(CurrencyUtils.formatBDT(item.totalPaisa), style = MaterialTheme.typography.bodyMedium, color = colors.text)
                    }
                }
            }
            selectedCategoryTransactions.take(10).forEach { tx ->
                TransactionRowItem(tx = tx, dateFormat = dateFormat, onClick = { onOpenTransactionDetail(tx.id) })
            }
        }
    }
}

@Composable
private fun SmartInsightsSection(insights: List<SmartAnalyticsInsight>) {
    val colors = LocalAppColors.current
    Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.md)) {
        Text("Spending Insights", style = MaterialTheme.typography.titleMedium, color = colors.text)
        if (insights.isEmpty()) {
            Text(
                text = "Not enough data yet for insights.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary
            )
        } else {
            insights.forEachIndexed { idx, insight ->
                if (idx > 0) HorizontalDivider(thickness = 0.5.dp, color = colors.border)
                val accent = when (insight.tone) {
                    InsightTone.POSITIVE -> colors.income
                    InsightTone.WARNING -> colors.expense
                    InsightTone.NEUTRAL -> colors.textSecondary
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(insight.title, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = accent)
                        Text(insight.supportingFigure, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"), color = colors.text)
                    }
                    Text(insight.message, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                }
            }
        }
    }
}

@Composable
private fun DailyExpenseBarChart(
    days: List<DailyFinancialTotal>,
    selectedDate: String,
    barColor: Color,
    selectedBarColor: Color
) {
    val colors = LocalAppColors.current
    val maxVal = days.maxOfOrNull { it.expensePaisa }?.coerceAtLeast(1L) ?: 1L
    Row(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.height(120.dp).padding(end = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(CurrencyUtils.formatBDT(maxVal), style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
            Text("0", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
        }
        Canvas(
            modifier = Modifier
                .weight(1f)
                .height(120.dp)
        ) {
            val h = size.height - 6f
            listOf(0f, 1f).forEach { fraction ->
                val y = h * (1f - fraction) + 3f
                drawLine(color = colors.border, start = Offset(0f, y), end = Offset(size.width, y), strokeWidth = 1f)
            }
            val count = days.size.coerceAtLeast(1)
            val slotWidth = size.width / count
            val barWidth = (slotWidth * 0.58f).coerceIn(4f, 24f)
            days.forEachIndexed { idx, day ->
                if (day.expensePaisa > 0L) {
                    val barH = (day.expensePaisa.toFloat() / maxVal.toFloat()) * h
                    drawRoundRect(
                        color = if (day.date == selectedDate) selectedBarColor else barColor,
                        topLeft = Offset(idx * slotWidth + (slotWidth - barWidth) / 2f, size.height - barH),
                        size = Size(barWidth, barH.coerceAtLeast(4f)),
                        cornerRadius = CornerRadius(3f, 3f)
                    )
                }
            }
        }
    }
}

@Composable
private fun MetricColumn(
    label: String,
    value: String,
    valueColor: Color,
    alignEnd: Boolean = false
) {
    val colors = LocalAppColors.current
    Column(horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"),
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
