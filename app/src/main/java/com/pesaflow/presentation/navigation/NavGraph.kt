package com.pesaflow.presentation.navigation

import android.content.Context
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.pesaflow.presentation.components.PinLockScreen
import com.pesaflow.presentation.dashboard.DashboardScreen
import com.pesaflow.presentation.onboarding.OnboardingScreen
import com.pesaflow.presentation.search.SearchScreen
import com.pesaflow.presentation.settings.SettingsScreen
import com.pesaflow.presentation.splash.SplashScreen
import com.pesaflow.presentation.theme.PesaFlowTheme
import com.pesaflow.presentation.transactiondetail.TransactionDetailScreen
import com.pesaflow.presentation.transactions.TransactionsScreen
import com.pesaflow.utils.SessionManager

object Routes {
    const val SPLASH = "splash"
    const val ONBOARDING = "onboarding"
    const val DASHBOARD = "dashboard"
    const val TRANSACTIONS = "transactions"
    const val TRANSACTION_DETAIL = "transaction_detail/{transactionId}"
    const val SEARCH = "search"
    const val SETTINGS = "settings"
    fun transactionDetail(transactionId: Long) = "transaction_detail/$transactionId"
}

data class BottomNavItem(
    val route: String, val label: String,
    val selectedIcon: ImageVector, val unselectedIcon: ImageVector
)

val bottomNavItems = listOf(
    BottomNavItem(Routes.DASHBOARD, "Home", Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
    BottomNavItem(Routes.TRANSACTIONS, "Transactions", Icons.Filled.Receipt, Icons.Outlined.Receipt),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PesaFlowNavGraph(
    navController: NavHostController = rememberNavController(),
    startDestination: String = Routes.SPLASH
) {
    val context = LocalContext.current
    val sessionManager = remember { SessionManager(context) }
    val prefs = context.getSharedPreferences("pesaflow_settings", Context.MODE_PRIVATE)
    var isDarkMode by remember { mutableStateOf(prefs.getBoolean("dark_mode", false)) }
    val pinEnabled = prefs.getBoolean("pin_enabled", false)
    val pinCode = prefs.getString("pin_code", "") ?: ""
    var isUnlocked by remember { mutableStateOf(!pinEnabled || pinCode.isEmpty() || !sessionManager.isLocked) }

    PesaFlowTheme(darkTheme = isDarkMode) {
        if (!isUnlocked) {
            PinLockScreen(correctPin = pinCode, onUnlocked = {
                sessionManager.unlock()
                isUnlocked = true
            })
            return@PesaFlowTheme
        }

        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = navBackStackEntry?.destination?.route
        val showBottomBar = currentRoute in listOf(Routes.DASHBOARD, Routes.TRANSACTIONS)

        Scaffold(
            bottomBar = {
                if (showBottomBar) {
                    NavigationBar {
                        bottomNavItems.forEach { item ->
                            val selected = currentRoute == item.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    if (currentRoute != item.route) {
                                        navController.navigate(item.route) {
                                            popUpTo(Routes.DASHBOARD) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                },
                                icon = {
                                    Icon(
                                        if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label) }
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = startDestination,
                modifier = Modifier.padding(innerPadding)
            ) {
                composable(Routes.SPLASH) {
                    SplashScreen(
                        onNavigateToOnboarding = {
                            navController.navigate(Routes.ONBOARDING) {
                                popUpTo(Routes.SPLASH) { inclusive = true }
                            }
                        },
                        onNavigateToDashboard = {
                            navController.navigate(Routes.DASHBOARD) {
                                popUpTo(Routes.SPLASH) { inclusive = true }
                            }
                        }
                    )
                }

                composable(Routes.ONBOARDING) {
                    OnboardingScreen(
                        onOnboardingComplete = {
                            navController.navigate(Routes.DASHBOARD) {
                                popUpTo(Routes.ONBOARDING) { inclusive = true }
                            }
                        }
                    )
                }

                composable(Routes.DASHBOARD) {
                    DashboardScreen(
                        onNavigateToTransactions = { navController.navigate(Routes.TRANSACTIONS) },
                        onNavigateToAnalytics = {},
                        onNavigateToSearch = { navController.navigate(Routes.SEARCH) },
                        onNavigateToSettings = { navController.navigate(Routes.SETTINGS) },
                        onNavigateToTransactionDetail = { id ->
                            navController.navigate(Routes.transactionDetail(id))
                        }
                    )
                }

                composable(Routes.TRANSACTIONS) {
                    TransactionsScreen(
                        onNavigateToTransactionDetail = { id ->
                            navController.navigate(Routes.transactionDetail(id))
                        },
                        onNavigateToSearch = { navController.navigate(Routes.SEARCH) },
                        onNavigateToSettings = { navController.navigate(Routes.SETTINGS) }
                    )
                }

                composable(
                    route = Routes.TRANSACTION_DETAIL,
                    arguments = listOf(navArgument("transactionId") { type = NavType.LongType })
                ) { entry ->
                    val transactionId = entry.arguments?.getLong("transactionId") ?: return@composable
                    TransactionDetailScreen(
                        transactionId = transactionId,
                        onNavigateBack = { navController.popBackStack() }
                    )
                }

                composable(Routes.SEARCH) {
                    SearchScreen(
                        onNavigateBack = { navController.popBackStack() },
                        onNavigateToTransactionDetail = { id ->
                            navController.navigate(Routes.transactionDetail(id))
                        }
                    )
                }

                composable(Routes.SETTINGS) {
                    SettingsScreen(
                        onNavigateBack = { navController.popBackStack() },
                        onToggleDarkMode = { isDarkMode = !isDarkMode }
                    )
                }
            }
        }
    }
}
