package com.example.bizstock.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bizstock.data.DailySales
import com.example.bizstock.data.Product
import com.example.bizstock.data.Sale
import com.example.bizstock.data.TimeRange
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FinancialInsightsScreen(
    allSales: List<Sale>,
    allProducts: List<Product>,
    onBack: () -> Unit
) {
    var selectedRange by remember { mutableStateOf(TimeRange.WEEK) }
    
    // Strict Filtering: Only analyze sales for existing products
    val validSales = remember(allSales, allProducts) {
        allSales.filter { sale -> allProducts.any { it.id == sale.productId } }
    }
    
    val financialData = remember(validSales, selectedRange) {
        calculateFinancials(validSales, selectedRange)
    }

    val chartData = remember(financialData, selectedRange) {
        if (selectedRange == TimeRange.WEEK) {
            financialData.breakdown.map { 
                DailySales(it.label.take(3), it.profit) 
            }
        } else {
            // For Month, show individual dates
            financialData.dailyBreakdown.map { 
                DailySales(it.label, it.profit) 
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Financial Intelligence", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState())
                .padding(24.dp)
        ) {
            // Range Selector
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.align(Alignment.End)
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

            Spacer(modifier = Modifier.height(24.dp))

            // Trend Chart
            Text(
                "Profit Trend",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(12.dp))
            Card(
                modifier = Modifier.fillMaxWidth().height(240.dp),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Box(modifier = Modifier.padding(16.dp)) {
                    SalesChart(
                        sales = chartData, 
                        label = "Net Profit", 
                        color = android.graphics.Color.parseColor("#4CAF50")
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Main Metrics
            FinancialMetricCard(
                title = "Total Revenue",
                value = financialData.totalRevenue,
                icon = Icons.Default.AccountBalanceWallet,
                color = MaterialTheme.colorScheme.primary,
                subtitle = "Gross income from sales"
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                FinancialMetricCard(
                    title = "Net Profit",
                    value = financialData.totalProfit,
                    icon = Icons.Default.TrendingUp,
                    color = Color(0xFF4CAF50), // Premium Green
                    subtitle = "Income after costs",
                    modifier = Modifier.weight(1f)
                )
                FinancialMetricCard(
                    title = "Total Costs",
                    value = financialData.totalLosses,
                    icon = Icons.Default.TrendingDown,
                    color = Color(0xFFE91E63), // Premium Pink/Red
                    subtitle = "Expenditure on stock",
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(32.dp))

            Text(
                "Breakdown by ${if (selectedRange == TimeRange.WEEK) "Day" else "Week"}",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            
            Spacer(modifier = Modifier.height(16.dp))

            // Breakdown List
            financialData.breakdown.forEach { item ->
                BreakdownRow(item)
                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            }
            
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
fun FinancialMetricCard(
    title: String,
    value: Double,
    icon: ImageVector,
    color: Color,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(color.copy(alpha = 0.1f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(22.dp))
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                "KES ${String.format("%,.0f", value)}",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Black,
                color = color
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
        }
    }
}

@Composable
fun BreakdownRow(item: FinancialBreakdownItem) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(item.label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("${item.salesCount} transactions", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        
        Column(horizontalAlignment = Alignment.End) {
            Text(
                "KES ${String.format("%,.0f", item.revenue)}",
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                val profitColor = if (item.profit >= 0) Color(0xFF4CAF50) else Color(0xFFE91E63)
                Icon(
                    if (item.profit >= 0) Icons.Default.ArrowDropUp else Icons.Default.ArrowDropDown,
                    contentDescription = null,
                    tint = profitColor,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    "Profit: KES ${String.format("%,.0f", item.profit)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = profitColor,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

data class FinancialData(
    val totalRevenue: Double,
    val totalProfit: Double,
    val totalLosses: Double,
    val breakdown: List<FinancialBreakdownItem>,
    val dailyBreakdown: List<FinancialBreakdownItem> = emptyList()
)

data class FinancialBreakdownItem(
    val label: String,
    val revenue: Double,
    val profit: Double,
    val salesCount: Int
)

fun calculateFinancials(sales: List<Sale>, range: TimeRange): FinancialData {
    val totalRevenue = sales.sumOf { it.totalPrice }
    val totalCost = sales.sumOf { it.unitCost * it.quantitySold }
    val totalProfit = totalRevenue - totalCost
    
    return when (range) {
        TimeRange.WEEK -> {
            val breakdown = calculateWeeklyBreakdown(sales)
            FinancialData(totalRevenue, totalProfit, totalCost, breakdown)
        }
        TimeRange.MONTH -> {
            val weeklyBreakdown = calculateMonthlyWeeklyBreakdown(sales)
            val dailyBreakdown = calculateMonthlyDailyBreakdown(sales)
            FinancialData(totalRevenue, totalProfit, totalCost, weeklyBreakdown, dailyBreakdown)
        }
    }
}

fun calculateWeeklyBreakdown(sales: List<Sale>): List<FinancialBreakdownItem> {
    val calendar = Calendar.getInstance()
    calendar.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
    calendar.set(Calendar.HOUR_OF_DAY, 0)
    calendar.set(Calendar.MINUTE, 0)
    calendar.set(Calendar.SECOND, 0)
    
    val days = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")
    val formatter = SimpleDateFormat("EEEE", Locale.getDefault())
    
    return days.map { day ->
        val daySales = sales.filter { 
            formatter.format(Date(it.date)) == day 
        }
        val rev = daySales.sumOf { it.totalPrice }
        val cost = daySales.sumOf { it.unitCost * it.quantitySold }
        FinancialBreakdownItem(day, rev, rev - cost, daySales.size)
    }
}

fun calculateMonthlyWeeklyBreakdown(sales: List<Sale>): List<FinancialBreakdownItem> {
    val calendar = Calendar.getInstance()
    val grouped = sales.groupBy { 
        calendar.timeInMillis = it.date
        calendar.get(Calendar.WEEK_OF_MONTH)
    }
    
    return (1..5).map { week ->
        val weekSales = grouped[week] ?: emptyList()
        val rev = weekSales.sumOf { it.totalPrice }
        val cost = weekSales.sumOf { it.unitCost * it.quantitySold }
        FinancialBreakdownItem("Week $week", rev, rev - cost, weekSales.size)
    }
}

fun calculateMonthlyDailyBreakdown(sales: List<Sale>): List<FinancialBreakdownItem> {
    val formatter = SimpleDateFormat("dd", Locale.getDefault())
    val grouped = sales.groupBy { formatter.format(Date(it.date)) }
    
    return (1..31).map { dayNum ->
        val dayStr = dayNum.toString().padStart(2, '0')
        val daySales = grouped[dayStr] ?: emptyList()
        val rev = daySales.sumOf { it.totalPrice }
        val cost = daySales.sumOf { it.unitCost * it.quantitySold }
        FinancialBreakdownItem(dayStr, rev, rev - cost, daySales.size)
    }
}
