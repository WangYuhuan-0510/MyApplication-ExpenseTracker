package com.example.myapplication.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import java.util.Date

@Entity(tableName = "budgets")
data class BudgetEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val category: String,
    val amount: Double,
    val period: String, // "每周"、"每月"、"每年"
    @TypeConverters(DateConverter::class)
    val startDate: Date,
    @TypeConverters(DateConverter::class)
    val endDate: Date,
    val notificationEnabled: Boolean = true,
    val notificationThreshold: Int = 80 // 提醒阈值百分比
)