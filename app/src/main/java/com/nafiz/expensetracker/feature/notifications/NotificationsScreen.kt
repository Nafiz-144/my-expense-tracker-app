package com.nafiz.expensetracker.feature.notifications

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.nafiz.expensetracker.core.common.CurrencyUtils
import com.nafiz.expensetracker.core.common.DateUtils
import com.nafiz.expensetracker.core.datastore.UserPreferencesDataStore
import com.nafiz.expensetracker.core.designsystem.AppDimensions
import com.nafiz.expensetracker.core.designsystem.AppSpacing
import com.nafiz.expensetracker.core.designsystem.EmptyStateView
import com.nafiz.expensetracker.core.designsystem.LocalAppColors
import com.nafiz.expensetracker.core.designsystem.ResponsiveMaxWidthContainer
import com.nafiz.expensetracker.domain.model.TransactionType
import com.nafiz.expensetracker.domain.repository.BudgetRepository
import com.nafiz.expensetracker.domain.repository.TransactionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import javax.inject.Inject

enum class AlertKind { BUDGET_WARNING, HIGH_SPEND, INCOME_RECEIVED, EXPENSE_RECORDED }

data class AppAlertItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val kind: AlertKind,
    val groupLabel: String
)

@HiltViewModel
class NotificationsViewModel @Inject constructor(
    transactionRepository: TransactionRepository,
    budgetRepository: BudgetRepository,
    preferencesDataStore: UserPreferencesDataStore
) : ViewModel() {

    private val currentMonth = DateUtils.getCurrentBangladeshMonth()
    private val today = LocalDate.now().toString()
    private val yesterday = LocalDate.now().minusDays(1).toString()

    val alerts: StateFlow<List<AppAlertItem>> = combine(
        transactionRepository.observeAll(),
        budgetRepository.observeBudgetsWithUsage(currentMonth, 80),
        preferencesDataStore.preferencesFlow
    ) { txs, budgets, prefs ->
        val list = mutableListOf<AppAlertItem>()

        budgets.filter { it.isExceeded || it.isNearLimit }.forEach { b ->
            list += AppAlertItem(
                id = "budget_${b.id}",
                title = if (b.isExceeded) "${b.categoryName} budget exceeded (${b.percentageUsed}%)"
                else "${b.categoryName} is close to its monthly limit (${b.percentageUsed}%)",
                subtitle = "Spent ${CurrencyUtils.formatBDT(b.spentPaisa)} of ${CurrencyUtils.formatBDT(b.limitPaisa)}",
                kind = AlertKind.BUDGET_WARNING,
                groupLabel = "Today"
            )
        }

        txs.take(10).forEach { tx ->
            val group = when (tx.transactionDate) {
                today -> "Today"
                yesterday -> "Yesterday"
                else -> DateUtils.formatDisplayDate(tx.transactionDate, prefs.dateFormat)
            }
            list += if (tx.type == TransactionType.INCOME) {
                AppAlertItem(
                    id = "tx_${tx.id}",
                    title = "You received ${CurrencyUtils.formatBDT(tx.amountPaisa)} for ${tx.title}.",
                    subtitle = "${tx.categoryName} · ${tx.paymentMethod.label}",
                    kind = AlertKind.INCOME_RECEIVED,
                    groupLabel = group
                )
            } else {
                AppAlertItem(
                    id = "tx_${tx.id}",
                    title = "${tx.title} (${CurrencyUtils.formatBDT(tx.amountPaisa)}) recorded.",
                    subtitle = "${tx.categoryName} · ${tx.paymentMethod.label}",
                    kind = AlertKind.EXPENSE_RECORDED,
                    groupLabel = group
                )
            }
        }
        list
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(
    onBack: () -> Unit,
    viewModel: NotificationsViewModel = hiltViewModel()
) {
    val alerts by viewModel.alerts.collectAsStateWithLifecycle()
    val colors = LocalAppColors.current

    Scaffold(
        containerColor = colors.surface,
        topBar = {
            TopAppBar(
                title = { Text("Notification", style = MaterialTheme.typography.titleLarge) },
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
            maxWidth = AppDimensions.maxListWidth,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (alerts.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    EmptyStateView(
                        icon = Icons.Rounded.NotificationsNone,
                        title = "No notifications yet",
                        subtitle = "Budget alerts and activity updates will appear here."
                    )
                }
            } else {
                val grouped = alerts.groupBy { it.groupLabel }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(AppSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.md)
                ) {
                    grouped.forEach { (groupTitle, items) ->
                        item(key = "header_$groupTitle") {
                            Text(
                                text = groupTitle,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.textSecondary,
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                            items.forEachIndexed { idx, alert ->
                                if (idx > 0) HorizontalDivider(thickness = 0.5.dp, color = colors.border)
                                AlertRow(alert = alert)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AlertRow(alert: AppAlertItem) {
    val colors = LocalAppColors.current
    val (icon: ImageVector, tint: Color, bg: Color) = when (alert.kind) {
        AlertKind.BUDGET_WARNING -> Triple(Icons.Rounded.WarningAmber, colors.expense, colors.expenseSoft)
        AlertKind.HIGH_SPEND -> Triple(Icons.Rounded.TrendingUp, colors.warning, colors.warningSoft)
        AlertKind.INCOME_RECEIVED -> Triple(Icons.Rounded.Payments, colors.primary, colors.primarySoft)
        AlertKind.EXPENSE_RECORDED -> Triple(Icons.Rounded.Payments, colors.expense, colors.expenseSoft)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(bg),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = alert.title, style = MaterialTheme.typography.bodyMedium, color = colors.text)
            Text(text = alert.subtitle, style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
        }
    }
}
