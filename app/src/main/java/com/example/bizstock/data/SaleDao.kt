package com.example.bizstock.data

import androidx.room.Dao
import androidx.room.Insert
import kotlinx.coroutines.flow.Flow
import androidx.room.Query

@Dao
interface SaleDao {

    @Insert
    suspend fun insert(sale: Sale)

    @Query("SELECT * FROM Sale WHERE userId = :userId ORDER BY date DESC")
    fun getAllSales(userId: String): Flow<List<Sale>>

    @Query("""
        SELECT SUM(totalPrice) FROM Sale 
        WHERE userId = :userId AND date >= :startOfDay
    """)
    fun getTodayRevenue(userId: String, startOfDay: Long): Flow<Double?>

    @Query("""
        SELECT COUNT(*) FROM Sale 
        WHERE userId = :userId AND date >= :startOfDay
    """)
    fun getTodaySalesCount(userId: String, startOfDay: Long): Flow<Int>

    @Query("""
        SELECT strftime('%w', date / 1000, 'unixepoch') as day, SUM(totalPrice) as total 
        FROM Sale 
        WHERE userId = :userId
        GROUP BY day
        ORDER BY date ASC
    """)
    fun getDailySales(userId: String): Flow<List<DailySales>>

    @Query("""
        SELECT productId, SUM(quantitySold) as totalSold 
        FROM Sale 
        WHERE userId = :userId
        GROUP BY productId 
        ORDER BY totalSold DESC
        LIMIT 5
    """)
    fun getTopProducts(userId: String): Flow<List<TopProduct>>
}
