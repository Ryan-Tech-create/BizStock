package com.example.bizstock.ui

import android.graphics.Color
import android.graphics.Typeface
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bizstock.data.*
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun AnalyticsScreen(
    allSales: List<Sale>,
    allProducts: List<Product>,
    onNavigateToFinancials: () -> Unit,
    onNavigateToSales: () -> Unit,
    onNavigateToInventory: () -> Unit,
    onNavigateToLowStock: () -> Unit
) {
    var selectedRange by remember { mutableStateOf(TimeRange.WEEK) }

    val validSales = remember(allSales, allProducts) {
        allSales.filter { sale -> allProducts.any { it.id == sale.productId } }
    }

    val groupedSales = remember(selectedRange, validSales) {
        when (selectedRange) {
            TimeRange.WEEK -> groupWeeklySales(validSales)
            TimeRange.MONTH -> groupMonthlySales(validSales)
        }
    }

    val todayRevenue = remember(validSales) {
        val startOfDay = getStartOfDay()
        validSales.filter { it.date >= startOfDay }.sumOf { it.totalPrice }
    }
    
    val todaySalesCount = remember(validSales) {
        val startOfDay = getStartOfDay()
        validSales.count { it.date >= startOfDay }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp)
        ) {
            Text(
                "Business Insights",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                "Track your operational performance",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(32.dp))

            DashboardSection(
                products = allProducts,
                todayRevenue = todayRevenue,
                todaySalesCount = todaySalesCount,
                onRevenueClick = onNavigateToFinancials,
                onSalesClick = onNavigateToSales,
                onInventoryClick = onNavigateToInventory,
                onLowStockClick = onNavigateToLowStock
            )

            Spacer(modifier = Modifier.height(32.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Sales Trend",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                
                // Elegant Range Switcher
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(modifier = Modifier.padding(4.dp)) {
                        RangeButton(
                            text = "Week",
                            selected = selectedRange == TimeRange.WEEK,
                            onClick = { selectedRange = TimeRange.WEEK }
                        )
                        RangeButton(
                            text = "Month",
                            selected = selectedRange == TimeRange.MONTH,
                            onClick = { selectedRange = TimeRange.MONTH }
                        )
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(16.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp)
                        .padding(20.dp)
                ) {
                    SalesChart(groupedSales)
                }
            }
            
            Spacer(modifier = Modifier.height(32.dp))
            
            Text(
                "Top Performance",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(16.dp))
            
            val topProducts = remember(allSales, allProducts) {
                allProducts.map { product -> 
                    val totalSold = allSales.filter { it.productId == product.id }.sumOf { it.quantitySold }
                    product to totalSold
                }
                .filter { it.second > 0 }
                .sortedByDescending { it.second }
                .take(5)
            }

            if (topProducts.isEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                ) {
                    Text(
                        "No sales recorded yet",
                        modifier = Modifier.padding(24.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                topProducts.forEach { (product, totalSold) ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    product.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    "KES ${product.price} / unit",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    "$totalSold units",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    "Total: KES ${totalSold * product.price}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

val weekDays = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

fun groupWeeklySales(sales: List<Sale>): List<DailySales> {
    val formatter = SimpleDateFormat("EEE", Locale.getDefault())
    val grouped = sales.groupBy { formatter.format(Date(it.date)) }
        .mapValues { it.value.sumOf { sale -> sale.totalPrice } }

    return weekDays.map { day ->
        DailySales(day, grouped[day] ?: 0.0)
    }
}

fun groupMonthlySales(sales: List<Sale>): List<DailySales> {
    val formatter = SimpleDateFormat("dd", Locale.getDefault())
    val grouped = sales.groupBy { formatter.format(Date(it.date)) }
        .mapValues { it.value.sumOf { sale -> sale.totalPrice } }

    return (1..31).map { it.toString().padStart(2, '0') }.map { day ->
        DailySales(day, grouped[day] ?: 0.0)
    }
}

