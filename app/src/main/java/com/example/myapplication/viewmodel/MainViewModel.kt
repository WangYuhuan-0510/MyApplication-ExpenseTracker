package com.example.myapplication.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import com.example.myapplication.data.Repository
import com.example.myapplication.data.TransactionEntity
import kotlinx.coroutines.launch
import java.util.*

class MainViewModel(private val repository: Repository) : ViewModel() {

    // 获取所有交易
    val allTransactions = repository.getAllTransactions().asLiveData()

    // 获取当前月份的交易
    fun getCurrentMonthTransactions(): LiveData<List<TransactionEntity>> {
        val calendar = Calendar.getInstance()
        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH)
        return repository.getTransactionsByMonth(year, month).asLiveData()
    }

    // 添加交易
    fun addTransaction(amount: Double, category: String, type: String, description: String?) {
        viewModelScope.launch {
            val transaction = TransactionEntity(
                amount = amount,
                category = category,
                type = type,
                description = description,
                date = Date()
            )
            repository.addTransaction(transaction)
        }
    }

    // 获取月度统计
    fun getMonthlyStatistics(year: Int, month: Int) {
        // 可以通过LiveData或StateFlow返回统计结果
    }
}

// ViewModel工厂
class MainViewModelFactory(private val repository: Repository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MainViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return MainViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}