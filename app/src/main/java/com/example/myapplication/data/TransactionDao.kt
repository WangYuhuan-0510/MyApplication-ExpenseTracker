package com.example.myapplication.data

import androidx.lifecycle.LiveData
import androidx.room.*
import kotlinx.coroutines.flow.Flow
import java.util.Date

@Dao
interface TransactionDao {

    @Insert
    suspend fun insert(transaction: TransactionEntity): Long

    @Update
    suspend fun update(transaction: TransactionEntity)

    @Delete
    suspend fun delete(transaction: TransactionEntity)

    @Query("SELECT * FROM transactions ORDER BY date DESC")
    fun getAllTransactions(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE date BETWEEN :start AND :end ORDER BY date DESC")
    fun getTransactionsByDateRange(start: Date, end: Date): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE id = :id")
    fun getTransactionById(id: Long): Flow<TransactionEntity?>

    @Query("""
        SELECT 
            type,
            category,
            SUM(amount) as total
        FROM transactions 
        WHERE date BETWEEN :start AND :end
        GROUP BY type, category
        ORDER BY total DESC
    """)
    fun getTransactionSummary(start: Date, end: Date): Flow<List<TransactionSummary>>

    @Query("SELECT SUM(amount) FROM transactions WHERE type = '收入' AND date BETWEEN :start AND :end")
    fun getTotalIncome(start: Date, end: Date): Flow<Double>

    @Query("SELECT SUM(amount) FROM transactions WHERE type = '支出' AND date BETWEEN :start AND :end")
    fun getTotalExpense(start: Date, end: Date): Flow<Double>

    data class TransactionSummary(
        val type: String,
        val category: String,
        val total: Double
    )
}