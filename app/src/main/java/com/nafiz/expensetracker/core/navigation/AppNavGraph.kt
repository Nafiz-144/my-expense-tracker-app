package com.nafiz.expensetracker.core.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.nafiz.expensetracker.core.designsystem.LocalAdaptiveInfo
import com.nafiz.expensetracker.core.designsystem.LocalAppColors
import com.nafiz.expensetracker.core.designsystem.WallpaperContainer
import com.nafiz.expensetracker.domain.model.TransactionType
import com.nafiz.expensetracker.domain.model.UserProfileAndPreferences
import com.nafiz.expensetracker.feature.analytics.AnalyticsScreen
import com.nafiz.expensetracker.feature.budget.BudgetsScreen
import com.nafiz.expensetracker.feature.cards.MyCardsScreen
import com.nafiz.expensetracker.feature.categories.CategoriesScreen
import com.nafiz.expensetracker.feature.dashboard.DashboardScreen
import com.nafiz.expensetracker.feature.notifications.NotificationsScreen
import com.nafiz.expensetracker.feature.reports.ReportsScreen
import com.nafiz.expensetracker.feature.settings.SettingsScreen
import com.nafiz.expensetracker.feature.transactions.AddEditTransactionScreen
import com.nafiz.expensetracker.feature.transactions.QuickAddScreen
import com.nafiz.expensetracker.feature.transactions.TransactionDetailScreen
import com.nafiz.expensetracker.feature.transactions.TransactionsScreen

private data class NavTabItem(
    val route: String,
    val label: String,
    val icon: ImageVector
)

@Composable
fun AppNavGraph(prefs: UserProfileAndPreferences) {
    val navController = rememberNavController()
    val colors = LocalAppColors.current
    val adaptiveInfo = LocalAdaptiveInfo.current
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val mainTabs = listOf(
        NavTabItem(Routes.DASHBOARD, "Home", Icons.Rounded.Home),
        NavTabItem(Routes.ANALYTICS, "Analytics", Icons.Rounded.Insights),
        NavTabItem(Routes.MY_CARDS, "Cards", Icons.Rounded.CreditCard),
        NavTabItem(Routes.SETTINGS, "Profile", Icons.Rounded.Person)
    )
    val showTopLevelNav = currentRoute in mainTabs.map { it.route }
    val useRail = showTopLevelNav && adaptiveInfo.useNavigationRail
    val useBottomBar = showTopLevelNav && !adaptiveInfo.useNavigationRail

    val navigateToTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    WallpaperContainer(
        wallpaperPath = prefs.wallpaperPath,
        wallpaperOpacity = prefs.wallpaperOpacity
    ) {
        Row(modifier = Modifier.fillMaxSize()) {
            if (useRail) {
                NavigationRail(
                    containerColor = colors.tabBarBg,
                    modifier = Modifier
                        .fillMaxHeight()
                        .windowInsetsPadding(
                            WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.Start)
                        ),
                    header = {
                        FloatingActionButton(
                            onClick = { navController.navigate(Routes.QUICK_ADD) },
                            shape = CircleShape,
                            containerColor = colors.primary,
                            contentColor = colors.primaryText,
                            elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 2.dp),
                            modifier = Modifier.padding(top = 8.dp, bottom = 12.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Add Transaction")
                        }
                    }
                ) {
                    Spacer(modifier = Modifier.weight(0.15f))
                    mainTabs.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateToTab(tab.route) },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                    ),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = colors.primary,
                                selectedTextColor = colors.primary,
                                indicatorColor = Color.Transparent,
                                unselectedIconColor = colors.textSecondary,
                                unselectedTextColor = colors.textSecondary
                            )
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                }
                VerticalDivider(
                    thickness = 0.5.dp,
                    color = colors.border
                )
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                containerColor = Color.Transparent,
                contentWindowInsets = if (useRail) {
                    WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.End)
                } else {
                    WindowInsets.safeDrawing
                },
                bottomBar = {
                    if (useBottomBar) {
                        Surface(
                            color = colors.tabBarBg,
                            tonalElevation = 0.dp
                        ) {
                            Column {
                                HorizontalDivider(thickness = 0.5.dp, color = colors.border)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(64.dp)
                                        .padding(horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceAround
                                ) {
                                    // Left two tabs
                                    mainTabs.take(2).forEach { tab ->
                                        val selected = currentRoute == tab.route
                                        IconButton(onClick = { navigateToTab(tab.route) }) {
                                            Icon(
                                                imageVector = tab.icon,
                                                contentDescription = tab.label,
                                                tint = if (selected) colors.primary else colors.textSecondary
                                            )
                                        }
                                    }

                                    // Center Violet '+' FAB
                                    FloatingActionButton(
                                        onClick = { navController.navigate(Routes.QUICK_ADD) },
                                        shape = CircleShape,
                                        containerColor = colors.primary,
                                        contentColor = colors.primaryText,
                                        elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 4.dp),
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = "Add")
                                    }

                                    // Right two tabs
                                    mainTabs.drop(2).forEach { tab ->
                                        val selected = currentRoute == tab.route
                                        IconButton(onClick = { navigateToTab(tab.route) }) {
                                            Icon(
                                                imageVector = tab.icon,
                                                contentDescription = tab.label,
                                                tint = if (selected) colors.primary else colors.textSecondary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                NavHost(
                    navController = navController,
                    startDestination = Routes.DASHBOARD,
                    modifier = Modifier.padding(innerPadding),
                    enterTransition = { fadeIn(animationSpec = tween(200)) },
                    exitTransition = { fadeOut(animationSpec = tween(180)) }
                ) {
                    composable(Routes.DASHBOARD) {
                        DashboardScreen(
                            onAddTransaction = { navController.navigate(Routes.QUICK_ADD) },
                            onOpenTransactions = { navController.navigate(Routes.TRANSACTIONS) },
                            onOpenTransactionDetail = { id -> navController.navigate(Routes.transactionDetail(id)) },
                            onOpenReports = { navController.navigate(Routes.REPORTS) },
                            onOpenCategories = { navController.navigate(Routes.CATEGORIES) },
                            onOpenBudgets = { navController.navigate(Routes.BUDGETS) },
                            onOpenNotifications = { navController.navigate(Routes.NOTIFICATIONS) }
                        )
                    }

                    composable(Routes.TRANSACTIONS) {
                        TransactionsScreen(
                            onAddTransaction = { navController.navigate(Routes.addTransaction()) },
                            onOpenTransactionDetail = { id -> navController.navigate(Routes.transactionDetail(id)) }
                        )
                    }

                    composable(Routes.BUDGETS) {
                        BudgetsScreen()
                    }

                    composable(Routes.ANALYTICS) {
                        AnalyticsScreen(
                            onOpenTransactionDetail = { id -> navController.navigate(Routes.transactionDetail(id)) }
                        )
                    }

                    composable(Routes.MY_CARDS) {
                        MyCardsScreen(
                            onAddTransaction = { navController.navigate(Routes.QUICK_ADD) },
                            onOpenTransactionDetail = { id -> navController.navigate(Routes.transactionDetail(id)) }
                        )
                    }

                    composable(Routes.NOTIFICATIONS) {
                        NotificationsScreen(onBack = { navController.popBackStack() })
                    }

                    composable(Routes.QUICK_ADD) {
                        QuickAddScreen(
                            onBack = { navController.popBackStack() },
                            onAddIncome = { navController.navigate(Routes.addTransaction(TransactionType.INCOME.value)) },
                            onAddExpense = { navController.navigate(Routes.addTransaction(TransactionType.EXPENSE.value)) },
                            onOpenTransactionDetail = { id -> navController.navigate(Routes.transactionDetail(id)) }
                        )
                    }

                    composable(Routes.REPORTS) {
                        ReportsScreen(onBack = { navController.popBackStack() })
                    }

                    composable(Routes.SETTINGS) {
                        SettingsScreen(
                            onOpenCategories = { navController.navigate(Routes.CATEGORIES) }
                        )
                    }

                    composable(Routes.CATEGORIES) {
                        CategoriesScreen(onBack = { navController.popBackStack() })
                    }

                    composable(
                        route = Routes.ADD_TRANSACTION,
                        arguments = listOf(
                            navArgument("type") {
                                type = NavType.StringType
                                nullable = true
                                defaultValue = null
                            }
                        )
                    ) {
                        AddEditTransactionScreen(onBack = { navController.popBackStack() })
                    }

                    composable(
                        route = Routes.EDIT_TRANSACTION,
                        arguments = listOf(navArgument("transactionId") { type = NavType.StringType })
                    ) {
                        AddEditTransactionScreen(onBack = { navController.popBackStack() })
                    }

                    composable(
                        route = Routes.TRANSACTION_DETAIL,
                        arguments = listOf(navArgument("transactionId") { type = NavType.StringType })
                    ) {
                        TransactionDetailScreen(
                            onBack = { navController.popBackStack() },
                            onEdit = { id -> navController.navigate(Routes.editTransaction(id)) }
                        )
                    }
                }
            }
        }
    }
}
