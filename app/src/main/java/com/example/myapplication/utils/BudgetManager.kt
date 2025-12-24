// BudgetManager.kt
package com.example.myapplication.utils

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.myapplication.R
import com.example.myapplication.data.AppDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import java.util.*

object BudgetManager {

    const val PREFS_NAME = "budget_prefs"
    const val KEY_MONTHLY_BUDGET = "monthly_budget"
    const val KEY_WEEKLY_BUDGET = "weekly_budget"
    const val KEY_DAILY_BUDGET = "daily_budget"

    // 分类预算
    const val KEY_FOOD_BUDGET = "food_budget"
    const val KEY_TRANSPORT_BUDGET = "transport_budget"
    const val KEY_SHOPPING_BUDGET = "shopping_budget"
    const val KEY_ENTERTAINMENT_BUDGET = "entertainment_budget"
    const val KEY_STUDY_BUDGET = "study_budget"
    const val KEY_MEDICAL_BUDGET = "medical_budget"
    const val KEY_OTHER_BUDGET = "other_budget"

    private const val CHANNEL_ID = "budget_alerts"
    private const val CHANNEL_NAME = "预算提醒"

    // 获取默认预算值
    val defaultBudgets = mapOf(
        KEY_MONTHLY_BUDGET to 5000.0,
        KEY_WEEKLY_BUDGET to 1000.0,
        KEY_DAILY_BUDGET to 200.0,
        KEY_FOOD_BUDGET to 1000.0,
        KEY_TRANSPORT_BUDGET to 500.0,
        KEY_SHOPPING_BUDGET to 800.0,
        KEY_ENTERTAINMENT_BUDGET to 300.0,
        KEY_STUDY_BUDGET to 200.0,
        KEY_MEDICAL_BUDGET to 0.0,
        KEY_OTHER_BUDGET to 500.0
    )

    // 保存预算
    fun saveBudget(context: Context, key: String, amount: Double) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putFloat(key, amount.toFloat()).apply()
    }

    // 获取预算
    fun getBudget(context: Context, key: String): Double {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val default = defaultBudgets[key] ?: 0.0
        return prefs.getFloat(key, default.toFloat()).toDouble()
    }

    // 获取所有预算
    fun getAllBudgets(context: Context): Map<String, Double> {
        val result = mutableMapOf<String, Double>()
        defaultBudgets.keys.forEach { key ->
            result[key] = getBudget(context, key)
        }
        return result
    }

    // 根据分类获取预算
    fun getCategoryBudget(context: Context, category: String): Double {
        return when (category) {
            "餐饮" -> getBudget(context, KEY_FOOD_BUDGET)
            "交通" -> getBudget(context, KEY_TRANSPORT_BUDGET)
            "购物" -> getBudget(context, KEY_SHOPPING_BUDGET)
            "娱乐" -> getBudget(context, KEY_ENTERTAINMENT_BUDGET)
            "学习" -> getBudget(context, KEY_STUDY_BUDGET)
            "医疗" -> getBudget(context, KEY_MEDICAL_BUDGET)
            "其他" -> getBudget(context, KEY_OTHER_BUDGET)
            else -> 0.0
        }
    }

    // 检查超支并提醒
    fun checkAndNotify(context: Context) {
        GlobalScope.launch(Dispatchers.IO) {
            val database = AppDatabase.getDatabase(context)
            val dao = database.transactionDao()

            val calendar = Calendar.getInstance()
            val now = calendar.time

            // 获取月度支出
            calendar.set(Calendar.DAY_OF_MONTH, 1)
            calendar.set(Calendar.HOUR_OF_DAY, 0)
            calendar.set(Calendar.MINUTE, 0)
            calendar.set(Calendar.SECOND, 0)
            val monthStart = calendar.time

            val monthlyExpense = dao.getTotalExpense(monthStart, now).firstOrNull() ?: 0.0
            val monthlyBudget = getBudget(context, KEY_MONTHLY_BUDGET)

            // 获取周支出
            calendar.time = now
            calendar.add(Calendar.DAY_OF_YEAR, -7)
            val weekStart = calendar.time

            val weeklyExpense = dao.getTotalExpense(weekStart, now).firstOrNull() ?: 0.0
            val weeklyBudget = getBudget(context, KEY_WEEKLY_BUDGET)

            // 获取日支出
            calendar.time = now
            calendar.set(Calendar.HOUR_OF_DAY, 0)
            calendar.set(Calendar.MINUTE, 0)
            calendar.set(Calendar.SECOND, 0)
            val dayStart = calendar.time

            val dailyExpense = dao.getTotalExpense(dayStart, now).firstOrNull() ?: 0.0
            val dailyBudget = getBudget(context, KEY_DAILY_BUDGET)

            // 检查分类预算
            val categorySummary = dao.getCategorySummary(monthStart, now).firstOrNull() ?: emptyList()
            val categoryAlerts = mutableListOf<String>()

            for (summary in categorySummary) {
                val categoryBudget = getCategoryBudget(context, summary.category)
                if (categoryBudget > 0) {
                    if (summary.total > categoryBudget) {
                        val overspend = summary.total - categoryBudget
                        categoryAlerts.add("${summary.category}预算超支 ¥${String.format("%.2f", overspend)}")
                    } else if (summary.total > categoryBudget * 0.8) {
                        val remaining = categoryBudget - summary.total
                        categoryAlerts.add("${summary.category}预算仅剩 ¥${String.format("%.2f", remaining)}")
                    }
                }
            }

            // 检查是否超支
            val alerts = mutableListOf<String>()

            if (monthlyExpense > monthlyBudget) {
                alerts.add("月度预算超支 ¥${String.format("%.2f", monthlyExpense - monthlyBudget)}")
            } else if (monthlyExpense > monthlyBudget * 0.8) {
                alerts.add("月度预算仅剩 ¥${String.format("%.2f", monthlyBudget - monthlyExpense)}")
            }

            if (weeklyExpense > weeklyBudget) {
                alerts.add("周预算超支 ¥${String.format("%.2f", weeklyExpense - weeklyBudget)}")
            } else if (weeklyExpense > weeklyBudget * 0.8) {
                alerts.add("周预算仅剩 ¥${String.format("%.2f", weeklyBudget - weeklyExpense)}")
            }

            if (dailyExpense > dailyBudget) {
                alerts.add("日预算超支 ¥${String.format("%.2f", dailyExpense - dailyBudget)}")
            } else if (dailyExpense > dailyBudget * 0.8) {
                alerts.add("日预算仅剩 ¥${String.format("%.2f", dailyBudget - dailyExpense)}")
            }

            // 添加分类提醒
            alerts.addAll(categoryAlerts)

            // 如果有提醒，发送通知
            if (alerts.isNotEmpty()) {
                showNotification(context, alerts)
            }
        }
    }

    // 立即检查是否会超支
    fun checkImmediateOverspending(context: Context, amount: Double, category: String) {
        GlobalScope.launch(Dispatchers.IO) {
            val database = AppDatabase.getDatabase(context)
            val dao = database.transactionDao()

            val calendar = Calendar.getInstance()
            val now = calendar.time

            // 获取日支出
            calendar.set(Calendar.HOUR_OF_DAY, 0)
            calendar.set(Calendar.MINUTE, 0)
            calendar.set(Calendar.SECOND, 0)
            val dayStart = calendar.time

            val dailyExpenseFlow = dao.getTotalExpense(dayStart, now)
            val dailyExpense = dailyExpenseFlow.firstOrNull() ?: 0.0
            val dailyBudget = getBudget(context, KEY_DAILY_BUDGET)

            // 检查分类预算
            val categoryBudget = getCategoryBudget(context, category)
            if (categoryBudget > 0) {
                calendar.set(Calendar.DAY_OF_MONTH, 1)
                calendar.set(Calendar.HOUR_OF_DAY, 0)
                calendar.set(Calendar.MINUTE, 0)
                calendar.set(Calendar.SECOND, 0)
                val monthStart = calendar.time

                val categorySummaryFlow = dao.getCategorySummary(monthStart, now)
                val categorySummary = categorySummaryFlow.firstOrNull() ?: emptyList()
                val categoryExpense = categorySummary.find { it.category == category }?.total ?: 0.0

                val newCategoryExpense = categoryExpense + amount
                if (newCategoryExpense > categoryBudget) {
                    val overspend = newCategoryExpense - categoryBudget
                    showToast(context, "⚠️ ${category}预算将超支 ¥${String.format("%.2f", overspend)}")
                }
            }

            // 检查日预算
            val newDailyExpense = dailyExpense + amount
            if (newDailyExpense > dailyBudget) {
                val overspend = newDailyExpense - dailyBudget
                showToast(context, "⚠️ 添加这笔支出将导致今日超支 ¥${String.format("%.2f", overspend)}")
            }
        }
    }

    private fun showNotification(context: Context, messages: List<String>) {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        // 创建通知渠道（Android 8.0+）
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "预算超支提醒"
            }
            notificationManager.createNotificationChannel(channel)
        }

        // 创建通知
        val notificationBuilder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("💰 预算提醒")
            .setContentText(messages.first())
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText(messages.joinToString("\n"))
            )
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)

        notificationManager.notify(1, notificationBuilder.build())
    }

    private fun showToast(context: Context, message: String) {
        GlobalScope.launch(Dispatchers.Main) {
            android.widget.Toast.makeText(context, message, android.widget.Toast.LENGTH_LONG).show()
        }
    }
}