package com.example.myapplication.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import java.util.Date

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val amount: Double,
    val category: String,
    val subCategory: String? = null,
    val type: String, // "收入" 或 "支出"
    val description: String? = null,
    @TypeConverters(DateConverter::class)
    val date: Date,
    @TypeConverters(DateConverter::class)
    val createdAt: Date = Date(),
    val isRecurring: Boolean = false,
    val recurringType: String? = null, // "每天"、"每周"、"每月"
    val attachmentPath: String? = null
)