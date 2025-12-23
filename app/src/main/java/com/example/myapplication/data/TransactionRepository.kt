// TransactionRepository.kt
package com.example.myapplication.data

import com.example.myapplication.data.model.Transaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.util.*

class TransactionRepository(private val transactionDao: TransactionDao) {

    suspend fun insertTransaction(transaction: Transaction): Long {
        return transactionDao.insert(transaction)
    }

    suspend fun updateTransaction(transaction: Transaction): Int {
        return transactionDao.update(transaction)
    }

    suspend fun deleteTransaction(transaction: Transaction): Int {
        return transactionDao.delete(transaction)
    }

    fun getAllTransactions(): Flow<List<Transaction>> {
        return transactionDao.getAllTransactions()
    }

    suspend fun getTransactionsByDateRange(start: Date, end: Date): List<Transaction> {
        // 使用 first() 来获取Flow的第一个值
        return transactionDao.getTransactionsByDateRange(start, end).first()
    }

    suspend fun getTotalIncome(start: Date, end: Date): Double {
        return transactionDao.getTotalIncome(start, end).first() ?: 0.0
    }

    suspend fun getTotalExpense(start: Date, end: Date): Double {
        return transactionDao.getTotalExpense(start, end).first() ?: 0.0
    }

    suspend fun getCategorySummary(start: Date, end: Date): List<TransactionDao.CategorySummary> {
        return transactionDao.getCategorySummary(start, end).first()
    }

    fun getDateRange(timeRange: String): Pair<Date, Date> {
        val calendar = Calendar.getInstance()
        val endDate = calendar.time

        when (timeRange) {
            "week" -> calendar.add(Calendar.DAY_OF_YEAR, -7)
            "month" -> calendar.add(Calendar.MONTH, -1)
            "quarter" -> calendar.add(Calendar.MONTH, -3)
            "year" -> calendar.add(Calendar.YEAR, -1)
            else -> calendar.add(Calendar.DAY_OF_YEAR, -7) // 默认一周
        }

        val startDate = calendar.time
        return Pair(startDate, endDate)
    }
}