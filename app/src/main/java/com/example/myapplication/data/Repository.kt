package com.example.myapplication.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import java.util.*

class Repository(private val database: AppDatabase) {

    private val transactionDao = database.transactionDao()
    private val budgetDao = database.budgetDao()
    private val categoryDao = database.categoryDao()

    // 交易相关操作
    suspend fun addTransaction(transaction: TransactionEntity): Long {
        return transactionDao.insert(transaction)
    }

    fun getAllTransactions(): Flow<List<TransactionEntity>> {
        return transactionDao.getAllTransactions()
    }

    fun getTransactionsByMonth(year: Int, month: Int): Flow<List<TransactionEntity>> {
        val calendar = Calendar.getInstance()
        calendar.set(year, month, 1, 0, 0, 0)
        val startDate = calendar.time

        calendar.add(Calendar.MONTH, 1)
        calendar.add(Calendar.SECOND, -1)
        val endDate = calendar.time

        return transactionDao.getTransactionsByDateRange(startDate, endDate)
    }

    fun getTransactionSummary(startDate: Date, endDate: Date): Flow<List<TransactionDao.TransactionSummary>> {
        return transactionDao.getTransactionSummary(startDate, endDate)
    }

    // 预算相关操作
    suspend fun addBudget(budget: BudgetEntity) {
        budgetDao.insert(budget)
    }

    fun getCurrentBudgets(): Flow<List<BudgetDao.BudgetWithSpending>> {
        return budgetDao.getBudgetsWithSpending(Date())
    }

    // 分类相关操作
    suspend fun initDefaultCategories() {
        CoroutineScope(Dispatchers.IO).launch {
            // 检查是否已有分类，如果没有则添加默认分类
            val existingCategories = categoryDao.getAllCategories()

            // 由于Flow的异步特性，这里需要特殊处理
            // 实际应用中可以使用其他方式检查
        }
    }

    fun getAllCategories(): Flow<List<CategoryEntity>> {
        return categoryDao.getAllCategories()
    }

    fun getIncomeCategories(): Flow<List<CategoryEntity>> {
        return categoryDao.getCategoriesByType("收入")
    }

    fun getExpenseCategories(): Flow<List<CategoryEntity>> {
        return categoryDao.getCategoriesByType("支出")
    }

    // 数据统计
    fun getMonthlyIncome(year: Int, month: Int): Flow<Double> {
        val calendar = Calendar.getInstance()
        calendar.set(year, month, 1, 0, 0, 0)
        val startDate = calendar.time

        calendar.add(Calendar.MONTH, 1)
        calendar.add(Calendar.SECOND, -1)
        val endDate = calendar.time

        return transactionDao.getTotalIncome(startDate, endDate)
    }

    fun getMonthlyExpense(year: Int, month: Int): Flow<Double> {
        val calendar = Calendar.getInstance()
        calendar.set(year, month, 1, 0, 0, 0)
        val startDate = calendar.time

        calendar.add(Calendar.MONTH, 1)
        calendar.add(Calendar.SECOND, -1)
        val endDate = calendar.time

        return transactionDao.getTotalExpense(startDate, endDate)
    }

    // 数据导出
    suspend fun exportTransactionsToCsv(startDate: Date, endDate: Date): String {
        val transactions = transactionDao.getTransactionsByDateRange(startDate, endDate)

        // 构建CSV内容
        val csvBuilder = StringBuilder()
        csvBuilder.append("日期,类型,分类,金额,备注\n")

        // 这里需要处理Flow的收集
        // 简化版本，实际需要异步处理
        return csvBuilder.toString()
    }
}