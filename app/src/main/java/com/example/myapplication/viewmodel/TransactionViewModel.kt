// TransactionViewModel.kt
package com.example.myapplication.viewmodel

import android.app.Application
import androidx.lifecycle.*
import com.example.myapplication.data.AppDatabase
import com.example.myapplication.data.TransactionDao
import com.example.myapplication.data.TransactionRepository
import com.example.myapplication.data.model.Transaction
import kotlinx.coroutines.launch
import java.util.*

class TransactionViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: TransactionRepository

    // 公开的数据
    val transactions: LiveData<List<Transaction>>
    val filteredTransactions = MutableLiveData<List<Transaction>>()
    val categorySummary = MutableLiveData<List<TransactionDao.CategorySummary>>()
    val totalIncome = MutableLiveData<Double>()
    val totalExpense = MutableLiveData<Double>()
    val netBalance = MutableLiveData<Double>()

    private var currentTimeRange = "week"

    init {
        val database = AppDatabase.getDatabase(application)
        val dao = database.transactionDao()
        repository = TransactionRepository(dao)

        // 将 Flow 转换为 LiveData
        transactions = repository.getAllTransactions().asLiveData()
    }

    // 加载指定时间范围的数据
    fun loadTransactionsByTimeRange(timeRange: String) {
        currentTimeRange = timeRange
        viewModelScope.launch {
            val all = transactions.value ?: emptyList()
            val filtered = filterTransactionsByTimeRange(all, timeRange)
            filteredTransactions.postValue(filtered)

            // 同时加载汇总数据
            loadSummaryData(timeRange)
        }
    }

    private fun filterTransactionsByTimeRange(
        transactions: List<Transaction>,
        timeRange: String
    ): List<Transaction> {
        val (startDate, endDate) = repository.getDateRange(timeRange)
        return transactions.filter { transaction ->
            transaction.date.time in startDate.time..endDate.time
        }
    }

    // 加载汇总数据
    private suspend fun loadSummaryData(timeRange: String) {
        val (startDate, endDate) = repository.getDateRange(timeRange)

        // 获取分类汇总
        repository.getCategorySummary(startDate, endDate).collect { summary ->
            categorySummary.postValue(summary)
        }

        // 获取总收入
        repository.getTotalIncome(startDate, endDate).collect { income ->
            totalIncome.postValue(income)
        }

        // 获取总支出
        repository.getTotalExpense(startDate, endDate).collect { expense ->
            totalExpense.postValue(expense)

            // 计算净余额
            val incomeValue = totalIncome.value ?: 0.0
            netBalance.postValue(incomeValue - expense)
        }
    }

    // 添加交易
    fun insert(transaction: Transaction) = viewModelScope.launch {
        val result = repository.insertTransaction(transaction)
        if (result > 0) {
            // 重新加载当前时间范围的数据
            loadTransactionsByTimeRange(currentTimeRange)
        }
    }

    // 更新交易
    fun update(transaction: Transaction) = viewModelScope.launch {
        val result = repository.updateTransaction(transaction)
        if (result > 0) {
            loadTransactionsByTimeRange(currentTimeRange)
        }
    }

    // 删除交易
    fun delete(transaction: Transaction) = viewModelScope.launch {
        val result = repository.deleteTransaction(transaction)
        if (result > 0) {
            loadTransactionsByTimeRange(currentTimeRange)
        }
    }

    // 获取当前时间范围的汇总数据
    fun getCurrentTimeRange(): String = currentTimeRange
}