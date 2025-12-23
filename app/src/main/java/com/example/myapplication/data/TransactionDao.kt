// TransactionDao.kt
package com.example.myapplication.data

import androidx.room.*
import com.example.myapplication.data.model.Transaction
import kotlinx.coroutines.flow.Flow
import java.util.Date

@Dao
interface TransactionDao {

    @Insert
    fun insert(transaction: Transaction): Long  // 不要用 suspend，直接返回 Long

    @Update
    fun update(transaction: Transaction): Int  // 返回受影响的行数

    @Delete
    fun delete(transaction: Transaction): Int  // 返回受影响的行数

    @Query("SELECT * FROM transactions ORDER BY date DESC")
    fun getAllTransactions(): Flow<List<Transaction>>

    @Query("SELECT * FROM transactions WHERE date BETWEEN :start AND :end ORDER BY date DESC")
    fun getTransactionsByDateRange(start: Date, end: Date): Flow<List<Transaction>>

    @Query("SELECT SUM(amount) FROM transactions WHERE type = '收入' AND date BETWEEN :start AND :end")
    fun getTotalIncome(start: Date, end: Date): Flow<Double?>

    @Query("SELECT SUM(amount) FROM transactions WHERE type = '支出' AND date BETWEEN :start AND :end")
    fun getTotalExpense(start: Date, end: Date): Flow<Double?>

    @Query("SELECT category, SUM(amount) as total FROM transactions WHERE type = '支出' AND date BETWEEN :start AND :end GROUP BY category")
    fun getCategorySummary(start: Date, end: Date): Flow<List<CategorySummary>>

    data class CategorySummary(
        val category: String,
        val total: Double
    )
}