package com.robin.daytoday.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.robin.daytoday.QuickAddBus
import com.robin.daytoday.appContainer
import com.robin.daytoday.ui.accounts.AccountsScreen
import com.robin.daytoday.ui.accounts.AccountsViewModel
import com.robin.daytoday.ui.budgets.BudgetsScreen
import com.robin.daytoday.ui.budgets.BudgetsViewModel
import com.robin.daytoday.ui.categories.CategoriesScreen
import com.robin.daytoday.ui.debts.DebtsScreen
import com.robin.daytoday.ui.debts.DebtsViewModel
import com.robin.daytoday.ui.emi.EmiScreen
import com.robin.daytoday.ui.entry.EntryScreen
import com.robin.daytoday.ui.entry.EntryViewModel
import com.robin.daytoday.ui.goals.GoalsScreen
import com.robin.daytoday.ui.goals.GoalsViewModel
import com.robin.daytoday.ui.home.HomeScreen
import com.robin.daytoday.ui.home.HomeViewModel
import com.robin.daytoday.ui.lock.LockScreen
import com.robin.daytoday.ui.recurring.RecurringScreen
import com.robin.daytoday.ui.recurring.RecurringViewModel
import com.robin.daytoday.ui.report.ReportScreen
import com.robin.daytoday.ui.report.ReportViewModel
import com.robin.daytoday.ui.search.SearchScreen
import com.robin.daytoday.ui.search.SearchViewModel
import com.robin.daytoday.ui.settings.SettingsScreen
import com.robin.daytoday.ui.settings.SettingsViewModel
import com.robin.daytoday.ui.stats.StatsScreen
import com.robin.daytoday.ui.stats.StatsViewModel
import com.robin.daytoday.ui.trash.TrashScreen
import com.robin.daytoday.ui.trash.TrashViewModel
import com.robin.daytoday.util.AppStrings
import com.robin.daytoday.util.LocalStrings
import com.robin.daytoday.util.LockManager

private const val ROUTE_HOME = "home"
private const val ROUTE_STATS = "stats"
private const val ROUTE_SETTINGS = "settings"
private const val ROUTE_ENTRY = "entry"
private const val ROUTE_SEARCH = "search"
private const val ROUTE_RECURRING = "recurring"
private const val ROUTE_TRASH = "trash"
private const val ROUTE_ACCOUNTS = "accounts"
private const val ROUTE_BUDGETS = "budgets"
private const val ROUTE_REPORT = "report"
private const val ROUTE_GOALS = "goals"
private const val ROUTE_DEBTS = "debts"
private const val ROUTE_EMI = "emi"
private const val ROUTE_CATEGORIES = "categories"

private data class TabItem(
    val route: String,
    val label: String,
    val icon: @Composable () -> Unit
)

@Composable
fun AppRoot() {
    val context = LocalContext.current
    val container = context.appContainer
    val navController = rememberNavController()
    val symbol by container.settings.currencySymbol.collectAsState()
    val language by container.settings.language.collectAsState()
    val strings = remember(language) { AppStrings(language) }
    val locked by LockManager.locked.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    // App-level snackbar so Undo survives navigating back from the entry screen.
    LaunchedEffect(strings) {
        UiMessenger.messages.collect { message ->
            val result = snackbarHostState.showSnackbar(
                message = message.text,
                actionLabel = message.actionLabel,
                duration = if (message.onAction != null) SnackbarDuration.Long else SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) message.onAction?.invoke()
        }
    }

    CompositionLocalProvider(LocalStrings provides strings) {
        if (locked) {
            LockScreen()
            return@CompositionLocalProvider
        }

        // Launcher shortcuts, the widget and notifications request quick add here.
        // While the app is locked the request stays pending until it is unlocked.
        LaunchedEffect(Unit) {
            QuickAddBus.requests.collect { type ->
                if (type == "expense" || type == "income") {
                    // If an entry form is already open, replace it so a fresh
                    // view model picks up the requested income/expense type.
                    if (navController.currentDestination?.route ==
                        "$ROUTE_ENTRY?id={id}&type={type}"
                    ) {
                        navController.popBackStack()
                    }
                    navController.navigate("$ROUTE_ENTRY?type=$type") {
                        launchSingleTop = true
                    }
                    QuickAddBus.consume()
                }
            }
        }

        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = backStackEntry?.destination?.route
        val showBottomBar = currentRoute == ROUTE_HOME ||
            currentRoute == ROUTE_STATS ||
            currentRoute == ROUTE_SETTINGS

        val tabs = listOf(
            TabItem(ROUTE_HOME, strings.tr("Home")) {
                Icon(Icons.Default.Home, contentDescription = null)
            },
            TabItem(ROUTE_STATS, strings.tr("Stats")) {
                Icon(Icons.Default.BarChart, contentDescription = null)
            },
            TabItem(ROUTE_SETTINGS, strings.tr("Settings")) {
                Icon(Icons.Default.Settings, contentDescription = null)
            }
        )

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                Column {
                    AnimatedVisibility(
                        visible = showBottomBar && currentRoute == ROUTE_HOME,
                        enter = fadeIn(tween(200)) + slideInVertically(tween(260)) { it / 2 },
                        exit = fadeOut(tween(140)) + slideOutVertically(tween(200)) { it / 2 }
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 8.dp)
                        ) {
                            Button(
                                onClick = { navController.navigate("$ROUTE_ENTRY?type=expense") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp),
                                shape = CircleShape
                            ) {
                                Icon(
                                    Icons.Default.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = strings.tr("Add expense"),
                                    style = MaterialTheme.typography.titleSmall
                                )
                            }
                        }
                    }
                    AnimatedVisibility(
                        visible = showBottomBar,
                        enter = slideInVertically(tween(280)) { it } + fadeIn(tween(200)),
                        exit = slideOutVertically(tween(220)) { it } + fadeOut(tween(160))
                    ) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            tonalElevation = 0.dp
                        ) {
                            tabs.forEach { tab ->
                                NavigationBarItem(
                                    selected = currentRoute == tab.route,
                                    onClick = {
                                        if (currentRoute != tab.route) {
                                            navController.navigate(tab.route) {
                                                popUpTo(navController.graph.findStartDestination().id) {
                                                    saveState = true
                                                }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        }
                                    },
                                    icon = tab.icon,
                                    label = { Text(tab.label) }
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = ROUTE_HOME,
                modifier = Modifier.padding(innerPadding),
                enterTransition = {
                    fadeIn(tween(240)) + slideInHorizontally(tween(300)) { it / 12 }
                },
                exitTransition = {
                    fadeOut(tween(180)) + slideOutHorizontally(tween(260)) { -it / 18 }
                },
                popEnterTransition = {
                    fadeIn(tween(240)) + slideInHorizontally(tween(300)) { -it / 12 }
                },
                popExitTransition = {
                    fadeOut(tween(180)) + slideOutHorizontally(tween(260)) { it / 18 }
                }
            ) {
                composable(ROUTE_HOME) {
                    val homeViewModel: HomeViewModel = viewModel(
                        factory = HomeViewModel.factory(container.repository, container.settings)
                    )
                    HomeScreen(
                        symbol = symbol,
                        viewModel = homeViewModel,
                        onExpenseClick = { id -> navController.navigate("$ROUTE_ENTRY?id=$id") },
                        onSearchClick = { navController.navigate(ROUTE_SEARCH) },
                        onBudgetClick = { navController.navigate(ROUTE_BUDGETS) },
                        onAccountsClick = { navController.navigate(ROUTE_ACCOUNTS) },
                        onGoalsClick = { navController.navigate(ROUTE_GOALS) },
                        onDebtsClick = { navController.navigate(ROUTE_DEBTS) }
                    )
                }

                composable(ROUTE_STATS) {
                    val statsViewModel: StatsViewModel = viewModel(
                        factory = StatsViewModel.factory(container.repository)
                    )
                    StatsScreen(
                        symbol = symbol,
                        viewModel = statsViewModel,
                        onOpenReport = { navController.navigate(ROUTE_REPORT) }
                    )
                }

                composable(ROUTE_SETTINGS) {
                    val settingsViewModel: SettingsViewModel = viewModel(
                        factory = SettingsViewModel.factory(container.repository, container.settings)
                    )
                    SettingsScreen(
                        viewModel = settingsViewModel,
                        onOpenRecurring = { navController.navigate(ROUTE_RECURRING) },
                        onOpenTrash = { navController.navigate(ROUTE_TRASH) },
                        onOpenBudgets = { navController.navigate(ROUTE_BUDGETS) },
                        onOpenAccounts = { navController.navigate(ROUTE_ACCOUNTS) },
                        onOpenGoals = { navController.navigate(ROUTE_GOALS) },
                        onOpenDebts = { navController.navigate(ROUTE_DEBTS) },
                        onOpenEmi = { navController.navigate(ROUTE_EMI) },
                        onOpenCategories = { navController.navigate(ROUTE_CATEGORIES) }
                    )
                }

                composable(ROUTE_CATEGORIES) {
                    val settingsViewModel: SettingsViewModel = viewModel(
                        factory = SettingsViewModel.factory(container.repository, container.settings)
                    )
                    CategoriesScreen(
                        viewModel = settingsViewModel,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(ROUTE_GOALS) {
                    val goalsViewModel: GoalsViewModel = viewModel(
                        factory = GoalsViewModel.factory(container.repository)
                    )
                    GoalsScreen(
                        symbol = symbol,
                        viewModel = goalsViewModel,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(ROUTE_DEBTS) {
                    val debtsViewModel: DebtsViewModel = viewModel(
                        factory = DebtsViewModel.factory(container.repository)
                    )
                    DebtsScreen(
                        symbol = symbol,
                        viewModel = debtsViewModel,
                        onBack = { navController.popBackStack() },
                        onOpenEmi = { navController.navigate(ROUTE_EMI) }
                    )
                }

                composable(ROUTE_EMI) {
                    EmiScreen(
                        symbol = symbol,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(ROUTE_ACCOUNTS) {
                    val accountsViewModel: AccountsViewModel = viewModel(
                        factory = AccountsViewModel.factory(container.repository)
                    )
                    AccountsScreen(
                        symbol = symbol,
                        viewModel = accountsViewModel,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(ROUTE_BUDGETS) {
                    val budgetsViewModel: BudgetsViewModel = viewModel(
                        factory = BudgetsViewModel.factory(container.repository, container.settings)
                    )
                    BudgetsScreen(
                        symbol = symbol,
                        viewModel = budgetsViewModel,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(ROUTE_REPORT) {
                    val reportViewModel: ReportViewModel = viewModel(
                        factory = ReportViewModel.factory(container.repository, container.settings)
                    )
                    ReportScreen(
                        viewModel = reportViewModel,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(ROUTE_SEARCH) {
                    val searchViewModel: SearchViewModel = viewModel(
                        factory = SearchViewModel.factory(container.repository)
                    )
                    SearchScreen(
                        symbol = symbol,
                        viewModel = searchViewModel,
                        onBack = { navController.popBackStack() },
                        onExpenseClick = { id -> navController.navigate("$ROUTE_ENTRY?id=$id") }
                    )
                }

                composable(ROUTE_RECURRING) {
                    val recurringViewModel: RecurringViewModel = viewModel(
                        factory = RecurringViewModel.factory(
                            container.repository,
                            context.applicationContext
                        )
                    )
                    RecurringScreen(
                        symbol = symbol,
                        viewModel = recurringViewModel,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(ROUTE_TRASH) {
                    val trashViewModel: TrashViewModel = viewModel(
                        factory = TrashViewModel.factory(container.repository)
                    )
                    TrashScreen(
                        symbol = symbol,
                        viewModel = trashViewModel,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(
                    route = "$ROUTE_ENTRY?id={id}&type={type}",
                    arguments = listOf(
                        navArgument("id") {
                            type = NavType.LongType
                            defaultValue = 0L
                        },
                        navArgument("type") {
                            type = NavType.StringType
                            defaultValue = "expense"
                        }
                    )
                ) { entry ->
                    val id = entry.arguments?.getLong("id") ?: 0L
                    val type = entry.arguments?.getString("type") ?: "expense"
                    val entryViewModel: EntryViewModel = viewModel(
                        factory = EntryViewModel.factory(
                            container.repository,
                            context.applicationContext,
                            id,
                            initialIncome = type == "income"
                        )
                    )
                    EntryScreen(
                        symbol = symbol,
                        viewModel = entryViewModel,
                        onBack = { navController.popBackStack() }
                    )
                }
            }
        }
    }
}
