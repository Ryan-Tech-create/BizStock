package com.example.bizstock.data

enum class Screen {
    DASHBOARD, PRODUCTS, INVENTORY, SALES, SETTINGS, FINANCIAL_INSIGHTS, LOW_STOCK
}

enum class TimeRange {
    WEEK, MONTH
}

data class DailySales(
    val day: String,
    val total: Double
)

data class TopProduct(
    val productId: String,
    val totalSold: Int
)
