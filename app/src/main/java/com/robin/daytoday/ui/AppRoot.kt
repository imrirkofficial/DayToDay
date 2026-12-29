package com.robin.daytoday.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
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
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.robin.daytoday.appContainer
import com.robin.daytoday.ui.entry.EntryScreen
import com.robin.daytoday.ui.entry.EntryViewModel
import com.robin.daytoday.ui.home.HomeScreen
import com.robin.daytoday.ui.home.HomeViewModel
import com.robin.daytoday.ui.recurring.RecurringScreen
import com.robin.daytoday.ui.recurring.RecurringViewModel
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

private const val ROUTE_HOME = "home"
private const val ROUTE_STATS = "stats"
private const val ROUTE_SETTINGS = "settings"
private const val ROUTE_ENTRY = "entry"
private const val ROUTE_SEARCH = "search"
private const val ROUTE_RECURRING = "recurring"
private const val ROUTE_TRASH = "trash"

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

    CompositionLocalProvider(LocalStrings provides strings) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (showBottomBar) {
                    NavigationBar {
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
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = ROUTE_HOME,
                modifier = Modifier.padding(innerPadding)
            ) {
                composable(ROUTE_HOME) {
                    val homeViewModel: HomeViewModel = viewModel(
                        factory = HomeViewModel.factory(container.repository, container.settings)
                    )
                    HomeScreen(
                        symbol = symbol,
                        viewModel = homeViewModel,
                        onAddClick = { navController.navigate(ROUTE_ENTRY) },
                        onExpenseClick = { id -> navController.navigate("$ROUTE_ENTRY?id=$id") },
                        onSearchClick = { navController.navigate(ROUTE_SEARCH) },
                        onBudgetClick = { navController.navigate(ROUTE_SETTINGS) }
                    )
                }

                composable(ROUTE_STATS) {
                    val statsViewModel: StatsViewModel = viewModel(
                        factory = StatsViewModel.factory(container.repository)
                    )
                    StatsScreen(symbol = symbol, viewModel = statsViewModel)
                }

                composable(ROUTE_SETTINGS) {
                    val settingsViewModel: SettingsViewModel = viewModel(
                        factory = SettingsViewModel.factory(container.repository, container.settings)
                    )
                    SettingsScreen(
                        viewModel = settingsViewModel,
                        onOpenRecurring = { navController.navigate(ROUTE_RECURRING) },
                        onOpenTrash = { navController.navigate(ROUTE_TRASH) }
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
                        factory = RecurringViewModel.factory(container.repository)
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
                    route = "$ROUTE_ENTRY?id={id}",
                    arguments = listOf(navArgument("id") {
                        type = NavType.LongType
                        defaultValue = 0L
                    })
                ) { entry ->
                    val id = entry.arguments?.getLong("id") ?: 0L
                    val entryViewModel: EntryViewModel = viewModel(
                        factory = EntryViewModel.factory(container.repository, id)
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
