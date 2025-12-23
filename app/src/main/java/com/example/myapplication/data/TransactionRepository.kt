// TransactionRepository.kt
package com.example.myapplication.data

import com.example.myapplication.data.model.Transaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.Calendar
import java.util.Date
import java.text.SimpleDateFormat
import java.util.Locale

class TransactionRepository(
    private val transactionDao: TransactionDao
) {

    fun getAllTransactions(): Flow<List<Transaction>> = transactionDao.getAllTransactions()

    // 改为非挂起函数，但可以在协程中调用
    fun insertTransaction(transaction: Transaction): Long =
        transactionDao.insert(transaction)

    fun updateTransaction(transaction: Transaction): Int =
        transactionDao.update(transaction)

    fun deleteTransaction(transaction: Transaction): Int =
        transactionDao.delete(transaction)

    // 获取指定时间范围的交易
    fun getTransactionsByDateRange(startDate: Date, endDate: Date): Flow<List<Transaction>> {
        return transactionDao.getTransactionsByDateRange(startDate, endDate)
    }

    // 获取分类汇总数据
    fun getCategorySummary(startDate: Date, endDate: Date): Flow<List<TransactionDao.CategorySummary>> {
        return transactionDao.getCategorySummary(startDate, endDate)
    }

    // 获取总收入 - 处理可空值
    fun getTotalIncome(startDate: Date, endDate: Date): Flow<Double> {
        return transactionDao.getTotalIncome(startDate, endDate).map { it ?: 0.0 }
    }

    // 获取总支出 - 处理可空值
    fun getTotalExpense(startDate: Date, endDate: Date): Flow<Double> {
        return transactionDao.getTotalExpense(startDate, endDate).map { it ?: 0.0 }
    }

    // 根据时间范围字符串获取日期
    fun getDateRange(timeRange: String): Pair<Date, Date> {
        val calendar = Calendar.getInstance()
        val endDate = calendar.time

        // 将时间设置为当天的结束时间（23:59:59）
        calendar.set(Calendar.HOUR_OF_DAY, 23)
        calendar.set(Calendar.MINUTE, 59)
        calendar.set(Calendar.SECOND, 59)
        val endOfDay = calendar.time

        calendar.time = Date()
        when (timeRange) {
            "week" -> {
                calendar.add(Calendar.DAY_OF_YEAR, -7)
                // 设置为开始日期的开始时间（00:00:00）
                calendar.set(Calendar.HOUR_OF_DAY, 0)
                calendar.set(Calendar.MINUTE, 0)
                calendar.set(Calendar.SECOND, 0)
            }
            "month" -> {
                calendar.add(Calendar.MONTH, -1)
                calendar.set(Calendar.HOUR_OF_DAY, 0)
                calendar.set(Calendar.MINUTE, 0)
                calendar.set(Calendar.SECOND, 0)
            }
            "quarter" -> {
                calendar.add(Calendar.MONTH, -3)
                calendar.set(Calendar.HOUR_OF_DAY, 0)
                calendar.set(Calendar.MINUTE, 0)
                calendar.set(Calendar.SECOND, 0)
            }
            "year" -> {
                calendar.add(Calendar.YEAR, -1)
                calendar.set(Calendar.HOUR_OF_DAY, 0)
                calendar.set(Calendar.MINUTE, 0)
                calendar.set(Calendar.SECOND, 0)
            }
            else -> {
                calendar.add(Calendar.DAY_OF_YEAR, -7)
                calendar.set(Calendar.HOUR_OF_DAY, 0)
                calendar.set(Calendar.MINUTE, 0)
                calendar.set(Calendar.SECOND, 0)
            }
        }

        val startDate = calendar.time
        return Pair(startDate, endOfDay)
    }

    // 获取所有分类（用于筛选）
    fun getAllCategories(): Flow<List<String>> {
        return getAllTransactions().map { transactions ->
            transactions.map { it.category }.distinct()
        }
    }

    // 获取按月份分组的统计数据
    fun getMonthlySummary(months: Int = 12): Flow<Map<String, Pair<Double, Double>>> {
        return getTransactionsByDateRange(
            getStartDateForMonths(months),
            getEndDate()
        ).map { transactions ->
            val dateFormat = SimpleDateFormat("yyyy-MM", Locale.getDefault())

            transactions.groupBy { dateFormat.format(it.date) }
                .mapValues { (_, monthTransactions) ->
                    val income = monthTransactions.filter { it.type == "收入" }.sumOf { it.amount }
                    val expense = monthTransactions.filter { it.type == "支出" }.sumOf { it.amount }
                    Pair(income, expense)
                }
                .toSortedMap()
        }
    }

    private fun getStartDateForMonths(months: Int): Date {
        val calendar = Calendar.getInstance()
        calendar.add(Calendar.MONTH, -months)
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        return calendar.time
    }

    private fun getEndDate(): Date {
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.HOUR_OF_DAY, 23)
        calendar.set(Calendar.MINUTE, 59)
        calendar.set(Calendar.SECOND, 59)
        return calendar.time
    }
}