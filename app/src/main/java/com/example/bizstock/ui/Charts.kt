package com.example.bizstock.ui

import android.graphics.Color
import android.graphics.Typeface
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.viewinterop.AndroidView
import com.example.bizstock.data.DailySales
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import java.util.*

@Composable
fun SalesChart(sales: List<DailySales>, label: String = "Revenue", color: Int? = null) {
    val entries = remember(sales) {
        sales.mapIndexed { index, sale -> Entry(index.toFloat(), sale.total.toFloat()) }
    }
    val labels = remember(sales) { sales.map { it.day } }
    
    val primaryColor = color ?: MaterialTheme.colorScheme.primary.toArgb()
    val textColor = MaterialTheme.colorScheme.onSurface.toArgb()
    val gridColor = MaterialTheme.colorScheme.outline.toArgb()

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
                setupChart(this, primaryColor, textColor, gridColor)
            }
        },
        update = { chart ->
            updateChartData(chart, entries, labels, primaryColor, textColor, gridColor, label)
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
    gridColor: Int,
    label: String
) {
    val dataSet = LineDataSet(entries, label).apply {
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
        
        fillDrawable = android.graphics.drawable.GradientDrawable(
            android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf((primaryColor and 0x00FFFFFF) or 0x4D000000, 0x00FFFFFF)
        )
        
        mode = LineDataSet.Mode.HORIZONTAL_BEZIER
        setDrawValues(true)
        valueTextSize = 9f
        valueTextColor = textColor
        
        valueFormatter = object : com.github.mikephil.charting.formatter.ValueFormatter() {
            override fun getFormattedValue(value: Float): String {
                return if (value > 0) "KES ${String.format(Locale.getDefault(), "%.0f", value)}" else ""
            }
        }
        
        setDrawHorizontalHighlightIndicator(false)
        setDrawVerticalHighlightIndicator(true)
        highLightColor = primaryColor
    }

    chart.apply {
        xAxis.valueFormatter = IndexAxisValueFormatter(labels)
        xAxis.textColor = (textColor and 0x00FFFFFF) or 0x77000000.toInt()
        axisLeft.textColor = (textColor and 0x00FFFFFF) or 0x77000000.toInt()
        axisLeft.gridColor = (gridColor and 0x00FFFFFF) or 0x1A000000
        
        data = LineData(dataSet)
        notifyDataSetChanged()
        invalidate()
    }
}
