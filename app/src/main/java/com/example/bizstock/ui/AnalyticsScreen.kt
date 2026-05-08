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
import androidx.compose.ui.viewinterop.AndroidView
import com.example.bizstock.data.DailySales
import com.example.bizstock.data.Product
import com.example.bizstock.data.Sale
import com.example.bizstock.data.TimeRange
import com.example.bizstock.data.TopProduct
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun AnalyticsScreen(
    allSales: List<Sale>,
    allProducts: List<Product>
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
                "Analytics",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                "Track your business performance",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(32.dp))

            DashboardSection(
                products = allProducts,
                todayRevenue = todayRevenue,
                todaySalesCount = todaySalesCount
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

@Composable
fun RangeButton(text: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        color = if (selected) MaterialTheme.colorScheme.primary else ComposeColor.Transparent,
        shape = RoundedCornerShape(8.dp),
        contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        )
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

@Composable
fun SalesChart(sales: List<DailySales>) {
    val entries = remember(sales) {
        sales.mapIndexed { index, sale -> Entry(index.toFloat(), sale.total.toFloat()) }
    }
    val labels = remember(sales) { sales.map { it.day } }
    
    val primaryColor = MaterialTheme.colorScheme.primary.toArgb()
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface.toArgb()
    val outlineColor = MaterialTheme.colorScheme.outline.toArgb()
    val isDark = !MaterialTheme.colorScheme.surface.toArgb().let { 
        val r = (it shr 16) and 0xFF
        val g = (it shr 8) and 0xFF
        val b = it and 0xFF
        (0.299 * r + 0.587 * g + 0.114 * b) > 128
    }

    var targetAlpha by remember { mutableStateOf(0f) }
    val animatedAlpha by animateFloatAsState(
        targetValue = targetAlpha,
        animationSpec = tween(durationMillis = 800),
        label = "chartAlpha"
    )

    LaunchedEffect(sales) {
        targetAlpha = 1f
    }

    AndroidView(
        factory = { context ->
            LineChart(context).apply {
                setupChart(this, primaryColor, onSurfaceColor, outlineColor)
            }
        },
        update = { chart ->
            updateChartData(chart, entries, labels, primaryColor, onSurfaceColor, outlineColor)
        },
        modifier = Modifier
            .fillMaxSize()
            .alpha(animatedAlpha)
    )
}

private fun setupChart(chart: LineChart, primaryColor: Int, textColor: Int, gridColor: Int) {
    chart.apply {
        description.isEnabled = false
        legend.isEnabled = false
        setTouchEnabled(true)
        setPinchZoom(true)
        setDrawGridBackground(false)
        extraBottomOffset = 15f
        extraTopOffset = 30f
        
        // Remove borders
        setDrawBorders(false)

        xAxis.apply {
            position = XAxis.XAxisPosition.BOTTOM
            setDrawGridLines(false)
            this.textColor = textColor
            axisLineColor = Color.TRANSPARENT
            granularity = 1f
            yOffset = 10f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }

        axisLeft.apply {
            setDrawGridLines(true)
            this.gridColor = (gridColor and 0x00FFFFFF) or 0x1A000000 
            this.textColor = textColor
            axisLineColor = Color.TRANSPARENT
            xOffset = 10f
            setLabelCount(5, true)
            axisMinimum = 0f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }

        axisRight.isEnabled = false
        animateX(1200)
    }
}

private fun updateChartData(
    chart: LineChart,
    entries: List<Entry>,
    labels: List<String>,
    primaryColor: Int,
    textColor: Int,
    gridColor: Int
) {
    val dataSet = LineDataSet(entries, "Revenue").apply {
        color = primaryColor
        setCircleColor(primaryColor)
        lineWidth = 3.5f
        circleRadius = 5f
        setDrawCircleHole(true)
        circleHoleColor = Color.WHITE
        circleHoleRadius = 2.5f
        valueTextColor = textColor
        valueTextSize = 10f
        setDrawFilled(true)
        
        // Premium Gradient Fill
        fillDrawable = android.graphics.drawable.GradientDrawable(
            android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf((primaryColor and 0x00FFFFFF) or 0x4D000000, 0x00FFFFFF)
        )
        
        mode = LineDataSet.Mode.HORIZONTAL_BEZIER
        setDrawValues(true)
        valueTextSize = 9f
        valueTextColor = textColor
        
        // Format values as KES amounts
        valueFormatter = object : com.github.mikephil.charting.formatter.ValueFormatter() {
            override fun getFormattedValue(value: Float): String {
                return if (value > 0) "KES ${String.format(Locale.getDefault(), "%.0f", value)}" else ""
            }
        }
        
        // Smooth shadow
        setDrawHorizontalHighlightIndicator(false)
        setDrawVerticalHighlightIndicator(true)
        highLightColor = primaryColor
    }

    chart.apply {
        xAxis.valueFormatter = IndexAxisValueFormatter(labels)
        xAxis.textColor = (textColor and 0x00FFFFFF) or 0x77000000.toInt() // Subtle text
        axisLeft.textColor = (textColor and 0x00FFFFFF) or 0x77000000.toInt()
        axisLeft.gridColor = (gridColor and 0x00FFFFFF) or 0x1A000000
        
        data = LineData(dataSet)
        notifyDataSetChanged()
        invalidate()
    }
}
