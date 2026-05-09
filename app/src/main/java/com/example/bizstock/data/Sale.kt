package com.example.bizstock.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity
data class Sale(
    @PrimaryKey val id: String = "",
    val userId: String = "",
    val productId: String = "",
    val productName: String = "", // Snapshot name for historical accuracy
    val quantitySold: Int = 0,
    val totalPrice: Double = 0.0,
    val unitCost: Double = 0.0,
    val date: Long = System.currentTimeMillis()
)
