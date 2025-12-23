// Transaction.kt
package com.example.myapplication.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.*

@Entity(tableName = "transactions")
data class Transaction(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val amount: Double,
    val category: String,
    val type: String, // "收入" 或 "支出"
    val date: Date,
    val note: String = "",
    val currency: String = "CNY" // 货币类型
)
