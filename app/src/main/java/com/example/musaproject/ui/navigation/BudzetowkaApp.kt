package com.example.musaproject.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.musaproject.R
import com.example.musaproject.ui.categories.CategoriesScreen
import com.example.musaproject.ui.settings.SettingsScreen
import com.example.musaproject.ui.stats.StatsScreen
import com.example.musaproject.ui.transactions.EditTransactionScreen
import com.example.musaproject.ui.transactions.EditTransactionViewModel
import com.example.musaproject.ui.transactions.TransactionsScreen

private object Routes {
    const val TRANSACTIONS = "transactions"
    const val STATS = "stats"
    const val CATEGORIES = "categories"
    const val SETTINGS = "settings"
    const val EDIT = "edit?${EditTransactionViewModel.TRANSACTION_ID_ARG}={${EditTransactionViewModel.TRANSACTION_ID_ARG}}"

    fun edit(id: Long?) = "edit?${EditTransactionViewModel.TRANSACTION_ID_ARG}=${id ?: -1L}"
}

private enum class TopLevelDestination(val route: String, @StringRes val label: Int, val icon: ImageVector) {
    Transactions(Routes.TRANSACTIONS, R.string.nav_transactions, Icons.AutoMirrored.Filled.ReceiptLong),
    Stats(Routes.STATS, R.string.nav_stats, Icons.Default.PieChart),
    Categories(Routes.CATEGORIES, R.string.nav_categories, Icons.Default.Category),
    Settings(Routes.SETTINGS, R.string.nav_settings, Icons.Default.Settings),
}

@Composable
fun BudzetowkaApp() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val showBottomBar = TopLevelDestination.entries.any { dest ->
        currentDestination?.hierarchy?.any { it.route == dest.route } == true
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    TopLevelDestination.entries.forEach { dest ->
                        NavigationBarItem(
                            selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true,
                            onClick = {
                                navController.navigate(dest.route) {
                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(dest.icon, contentDescription = null) },
                            label = { Text(stringResource(dest.label)) },
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.TRANSACTIONS,
            modifier = Modifier.padding(innerPadding).consumeWindowInsets(innerPadding),
        ) {
            composable(Routes.TRANSACTIONS) {
                TransactionsScreen(
                    onAddClick = { navController.navigate(Routes.edit(null)) },
                    onEditClick = { navController.navigate(Routes.edit(it)) },
                )
            }
            composable(Routes.STATS) { StatsScreen() }
            composable(Routes.CATEGORIES) { CategoriesScreen() }
            composable(Routes.SETTINGS) { SettingsScreen() }
            composable(
                route = Routes.EDIT,
                arguments = listOf(
                    navArgument(EditTransactionViewModel.TRANSACTION_ID_ARG) {
                        type = NavType.LongType
                        defaultValue = -1L
                    },
                ),
            ) {
                EditTransactionScreen(onDone = { navController.popBackStack() })
            }
        }
    }
}
