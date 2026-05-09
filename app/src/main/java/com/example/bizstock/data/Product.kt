package com.example.bizstock.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity
data class Product(
    @PrimaryKey val id: String = "",
    val userId: String = "",
    val name: String = "",
    val quantity: Int = 0,
    val price: Double = 0.0,
    val buyingPrice: Double = 0.0, // Added to calculate profit/loss
    val lowStockThreshold: Int = 5,
    val imageUrl: String = ""
)
