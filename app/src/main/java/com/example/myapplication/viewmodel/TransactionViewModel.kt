// TransactionViewModel.kt
package com.example.myapplication.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.myapplication.data.TransactionRepository
import com.example.myapplication.data.model.Transaction
import kotlinx.coroutines.launch
import java.util.*

class TransactionViewModel(
    application: Application,
    private val repository: TransactionRepository
) : AndroidViewModel(application) {

    // 公开的数据
    val transactions = MutableLiveData<List<Transaction>>()
    val filteredTransactions = MutableLiveData<List<Transaction>>()
    val categorySummary = MutableLiveData<List<com.example.myapplication.data.TransactionDao.CategorySummary>>()
    val totalIncome = MutableLiveData<Double>()
    val totalExpense = MutableLiveData<Double>()
    val netBalance = MutableLiveData<Double>()

    private var currentTimeRange = "week"

    init {
        loadAllTransactions()
    }

    private fun loadAllTransactions() {
        viewModelScope.launch {
            try {
                // 获取所有交易
                repository.getAllTransactions().collect { transactionList ->
                    transactions.value = transactionList
                    // 加载默认时间范围（最近一周）
                    loadTransactionsByTimeRange("week")
                }
            } catch (e: Exception) {
                e.printStackTrace()
                transactions.value = emptyList()
                filteredTransactions.value = emptyList()
            }
        }
    }

    fun loadTransactionsByTimeRange(timeRange: String) {
        currentTimeRange = timeRange
        viewModelScope.launch {
            try {
                val (startDate, endDate) = repository.getDateRange(timeRange)

                // 获取过滤后的交易
                val filtered = repository.getTransactionsByDateRange(startDate, endDate)
                filteredTransactions.value = filtered

                // 计算汇总数据
                calculateSummary(filtered, startDate, endDate)
            } catch (e: Exception) {
                e.printStackTrace()
                filteredTransactions.value = emptyList()
            }
        }
    }

    private suspend fun calculateSummary(
        transactions: List<Transaction>,
        startDate: Date,
        endDate: Date
    ) {
        // 直接计算收入和支出
        val income = transactions.filter { it.type == "收入" }.sumOf { it.amount }
        val expense = transactions.filter { it.type == "支出" }.sumOf { it.amount }

        totalIncome.value = income
        totalExpense.value = expense
        netBalance.value = income - expense

        // 获取分类汇总
        val summary = repository.getCategorySummary(startDate, endDate)
        categorySummary.value = summary
    }

    // 添加交易
    fun insert(transaction: Transaction) {
        viewModelScope.launch {
            val result = repository.insertTransaction(transaction)
            if (result > 0) {
                // 重新加载数据
                loadAllTransactions()
            }
        }
    }

    // 更新交易
    fun update(transaction: Transaction) {
        viewModelScope.launch {
            val result = repository.updateTransaction(transaction)
            if (result > 0) {
                loadAllTransactions()
            }
        }
    }

    // 删除交易
    fun delete(transaction: Transaction) {
        viewModelScope.launch {
            val result = repository.deleteTransaction(transaction)
            if (result > 0) {
                loadAllTransactions()
            }
        }
    }
}