package com.example.bizstock

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.bizstock.data.Screen
import com.example.bizstock.ui.*
import com.example.bizstock.ui.theme.BizStockTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()
        setContent {
            var isDarkMode by remember { mutableStateOf(false) }
            var showSplash by remember { mutableStateOf(true) }

            BizStockTheme(darkTheme = isDarkMode) {
                val authViewModel: AuthViewModel = viewModel()
                
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    Crossfade(
                        targetState = showSplash,
                        animationSpec = tween(700),
                        label = "splash_transition"
                    ) { isShowingSplash ->
                        if (isShowingSplash) {
                            SplashScreen(onAnimationFinished = { showSplash = false })
                        } else {
                            MainContent(authViewModel, isDarkMode, { isDarkMode = it })
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MainContent(
    authViewModel: AuthViewModel,
    isDarkMode: Boolean,
    onDarkModeChange: (Boolean) -> Unit
) {
    if (authViewModel.authState == null) {
        var authSubScreen by remember { mutableStateOf("login") }
        AnimatedContent(
            targetState = authSubScreen,
            transitionSpec = {
                fadeIn(tween(500)) togetherWith fadeOut(tween(500))
            },
            label = "auth_transition"
        ) { subScreen ->
            if (subScreen == "login") {
                LoginScreen(
                    viewModel = authViewModel,
                    onRegisterNavigate = { authSubScreen = "register" }
                )
            } else {
                RegisterScreen(
                    viewModel = authViewModel,
                    onLoginNavigate = { authSubScreen = "login" }
                )
            }
        }
    } else {
        MainAppScreen(
            viewModel = authViewModel,
            isDarkMode = isDarkMode,
            onDarkModeChange = onDarkModeChange,
            onLogout = { authViewModel.logout() }
        )
    }
}

@Composable
fun MainAppScreen(
    viewModel: AuthViewModel,
    isDarkMode: Boolean,
    onDarkModeChange: (Boolean) -> Unit,
    onLogout: () -> Unit
) {
    var currentScreen by remember { mutableStateOf(Screen.DASHBOARD) }

    val products by viewModel.getProductsFlow().collectAsState(initial = emptyList())
    val allSales by viewModel.getSalesFlow().collectAsState(initial = emptyList())

    Scaffold(
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 0.dp,
                modifier = Modifier.padding(bottom = 0.dp) // Edge to edge padding handled by Scaffold
            ) {
                BottomNavItem(
                    selected = currentScreen == Screen.DASHBOARD,
                    onClick = { currentScreen = Screen.DASHBOARD },
                    label = "Dashboard",
                    icon = Icons.Default.GridView,
                    selectedIcon = Icons.Default.GridView
                )
                BottomNavItem(
                    selected = currentScreen == Screen.INVENTORY,
                    onClick = { currentScreen = Screen.INVENTORY },
                    label = "Stock",
                    icon = Icons.Default.Inventory2,
                    selectedIcon = Icons.Default.Inventory2
                )
                BottomNavItem(
                    selected = currentScreen == Screen.PRODUCTS,
                    onClick = { currentScreen = Screen.PRODUCTS },
                    label = "Add",
                    icon = Icons.Default.AddCircleOutline,
                    selectedIcon = Icons.Default.AddCircle
                )
                BottomNavItem(
                    selected = currentScreen == Screen.SALES,
                    onClick = { currentScreen = Screen.SALES },
                    label = "Sales",
                    icon = Icons.Default.ReceiptLong,
                    selectedIcon = Icons.Default.ReceiptLong
                )
                BottomNavItem(
                    selected = currentScreen == Screen.SETTINGS,
                    onClick = { currentScreen = Screen.SETTINGS },
                    label = "Settings",
                    icon = Icons.Default.Settings,
                    selectedIcon = Icons.Default.Settings
                )
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            AnimatedContent(
                targetState = currentScreen,
                transitionSpec = {
                    (fadeIn(animationSpec = tween(400, delayMillis = 100)) + 
                     scaleIn(initialScale = 0.95f, animationSpec = tween(400, delayMillis = 100))) togetherWith 
                    fadeOut(animationSpec = tween(300))
                },
                label = "screen_transition"
            ) { screen ->
                when (screen) {
                    Screen.DASHBOARD -> AnalyticsScreen(
                        allSales = allSales, 
                        allProducts = products,
                        onNavigateToFinancials = { currentScreen = Screen.FINANCIAL_INSIGHTS },
                        onNavigateToSales = { currentScreen = Screen.SALES },
                        onNavigateToInventory = { currentScreen = Screen.INVENTORY },
                        onNavigateToLowStock = { currentScreen = Screen.LOW_STOCK }
                    )
                    Screen.PRODUCTS -> ManageProductsScreen(viewModel)
                    Screen.INVENTORY -> InventoryListScreen(viewModel)
                    Screen.SALES -> SalesHistoryScreen(allSales, products)
                    Screen.SETTINGS -> SettingsScreen(viewModel, isDarkMode, onDarkModeChange, onLogout)
                    Screen.FINANCIAL_INSIGHTS -> FinancialInsightsScreen(allSales, products) {
                        currentScreen = Screen.DASHBOARD
                    }
                    Screen.LOW_STOCK -> LowStockScreen(
                        products = products,
                        onRestock = { viewModel.updateProduct(it) },
                        onBack = { currentScreen = Screen.DASHBOARD }
                    )
                }
            }
        }
    }
}

@Composable
fun RowScope.BottomNavItem(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    icon: ImageVector,
    selectedIcon: ImageVector
) {
    NavigationBarItem(
        selected = selected,
        onClick = onClick,
        label = { 
            Text(
                text = label, 
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ) 
        },
        icon = { 
            Icon(
                imageVector = if (selected) selectedIcon else icon, 
                contentDescription = label,
                modifier = Modifier.size(24.dp)
            ) 
        },
        colors = NavigationBarItemDefaults.colors(
            selectedIconColor = MaterialTheme.colorScheme.primary,
            selectedTextColor = MaterialTheme.colorScheme.primary,
            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            indicatorColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
        )
    )
}
