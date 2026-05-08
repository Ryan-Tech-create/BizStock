package com.example.bizstock.data

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(entities = [Product::class, Sale::class], version = 3, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun productDao(): ProductDao
    abstract fun saleDao(): SaleDao
}
