package com.example.myapplication.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow
import java.util.Date

@Dao
interface TransactionDao {

    @Insert
    suspend fun insert(transaction: Transaction): Long

    @Update
    suspend fun update(transaction: Transaction)

    @Delete
    suspend fun delete(transaction: Transaction)

    @Query("SELECT * FROM transactions ORDER BY date DESC")
    fun getAllTransactions(): Flow<List<Transaction>>

    @Query("SELECT * FROM transactions WHERE date BETWEEN :start AND :end ORDER BY date DESC")
    fun getTransactionsByDateRange(start: Date, end: Date): Flow<List<Transaction>>

    @Query("SELECT SUM(amount) FROM transactions WHERE type = '收入' AND date BETWEEN :start AND :end")
    fun getTotalIncome(start: Date, end: Date): Flow<Double>

    @Query("SELECT SUM(amount) FROM transactions WHERE type = '支出' AND date BETWEEN :start AND :end")
    fun getTotalExpense(start: Date, end: Date): Flow<Double>

    @Query("SELECT category, SUM(amount) as total FROM transactions WHERE type = '支出' AND date BETWEEN :start AND :end GROUP BY category")
    fun getCategorySummary(start: Date, end: Date): Flow<List<CategorySummary>>

    data class CategorySummary(
        val category: String,
        val total: Double
    )
}