package com.example.myapplication.data

import com.example.myapplication.data.model.Transaction
import kotlinx.coroutines.flow.Flow
import java.util.*

class FinanceRepository(private val transactionDao: TransactionDao) {

    suspend fun addTransaction(transaction: Transaction): Long {
        return transactionDao.insert(transaction)
    }

    suspend fun deleteTransaction(transaction: Transaction) {
        transactionDao.delete(transaction)
    }

    fun getAllTransactions(): Flow<List<Transaction>> {
        return transactionDao.getAllTransactions()
    }

    fun getTodayTransactions(): Flow<List<Transaction>> {
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        val startDate = calendar.time

        calendar.add(Calendar.DAY_OF_YEAR, 1)
        calendar.add(Calendar.MILLISECOND, -1)
        val endDate = calendar.time

        return transactionDao.getTransactionsByDateRange(startDate, endDate)
    }

    fun getMonthlyTransactions(): Flow<List<Transaction>> {
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.DAY_OF_MONTH, 1)
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        val startDate = calendar.time

        calendar.add(Calendar.MONTH, 1)
        calendar.add(Calendar.MILLISECOND, -1)
        val endDate = calendar.time

        return transactionDao.getTransactionsByDateRange(startDate, endDate)
    }

    fun getCategorySummary(start: Date, end: Date): Flow<List<TransactionDao.CategorySummary>> {
        return transactionDao.getCategorySummary(start, end)
    }
}