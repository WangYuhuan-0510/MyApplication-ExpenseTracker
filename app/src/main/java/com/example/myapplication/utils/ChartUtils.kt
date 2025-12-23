// ChartUtils.kt
package com.example.myapplication.utils

import android.graphics.Color
import com.example.myapplication.data.TransactionDao
import com.example.myapplication.data.model.Transaction
import com.github.mikephil.charting.charts.PieChart
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.*
import com.github.mikephil.charting.formatter.ValueFormatter
import com.github.mikephil.charting.utils.ColorTemplate
import java.text.SimpleDateFormat
import java.util.*

object ChartUtils {

    // 设置饼图 - 使用正确的方法名
    fun setupPieChart(
        pieChart: PieChart,
        categorySummary: List<TransactionDao.CategorySummary>?,
        chartTitle: String = "支出分布"
    ) {
        pieChart.clear()

        if (categorySummary.isNullOrEmpty()) {
            pieChart.centerText = "暂无数据"
            return
        }

        val entries = categorySummary.map {
            PieEntry(it.total.toFloat(), it.category)
        }

        val dataSet = PieDataSet(entries, "")
        dataSet.colors = ColorTemplate.MATERIAL_COLORS.toMutableList()
        dataSet.valueTextSize = 12f
        dataSet.valueTextColor = Color.BLACK
        dataSet.setDrawValues(true)

        val pieData = PieData(dataSet)
        pieChart.data = pieData

        // 基本设置 - 使用正确的方法名
        pieChart.description.isEnabled = false
        pieChart.setDrawEntryLabels(true)
        pieChart.setEntryLabelColor(Color.BLACK)
        pieChart.setEntryLabelTextSize(12f)
        pieChart.setUsePercentValues(true)
        pieChart.centerText = chartTitle
        pieChart.setCenterTextSize(16f) // 注意方法名
        pieChart.holeRadius = 30f

        pieChart.invalidate()
        pieChart.animateY(1000)
    }

    // 设置折线图 - 使用正确的方法名
    fun setupLineChart(
        lineChart: LineChart,
        transactions: List<Transaction>?,
        timeRange: String = "week"
    ) {
        lineChart.clear()

        if (transactions.isNullOrEmpty()) {
            lineChart.description.text = "暂无数据"
            return
        }

        // 按日期分组
        val dateFormat = SimpleDateFormat("MM-dd", Locale.getDefault())
        val groupedData = transactions.groupBy { dateFormat.format(it.date) }
            .toSortedMap()

        val dates = groupedData.keys.toList()
        val incomeEntries = mutableListOf<Entry>()
        val expenseEntries = mutableListOf<Entry>()

        for ((index, date) in dates.withIndex()) {
            val dayTransactions = groupedData[date] ?: emptyList()

            val income = dayTransactions.filter { it.type == "收入" }.sumOf { it.amount }.toFloat()
            val expense = dayTransactions.filter { it.type == "支出" }.sumOf { it.amount }.toFloat()

            incomeEntries.add(Entry(index.toFloat(), income))
            expenseEntries.add(Entry(index.toFloat(), expense))
        }

        val lineData = LineData()

        // 收入线
        if (incomeEntries.any { it.y > 0 }) {
            val incomeDataSet = LineDataSet(incomeEntries, "收入")
            incomeDataSet.color = Color.GREEN
            incomeDataSet.setCircleColor(Color.GREEN)
            incomeDataSet.lineWidth = 2f
            incomeDataSet.circleRadius = 4f
            incomeDataSet.valueTextSize = 10f
            lineData.addDataSet(incomeDataSet)
        }

        // 支出线
        if (expenseEntries.any { it.y > 0 }) {
            val expenseDataSet = LineDataSet(expenseEntries, "支出")
            expenseDataSet.color = Color.RED
            expenseDataSet.setCircleColor(Color.RED)
            expenseDataSet.lineWidth = 2f
            expenseDataSet.circleRadius = 4f
            expenseDataSet.valueTextSize = 10f
            lineData.addDataSet(expenseDataSet)
        }

        lineChart.data = lineData
        lineChart.description.text = "收支趋势图"
        lineChart.description.textSize = 12f

        // X轴设置
        val xAxis = lineChart.xAxis
        xAxis.position = XAxis.XAxisPosition.BOTTOM
        xAxis.valueFormatter = object : ValueFormatter() {
            override fun getFormattedValue(value: Float): String {
                val index = value.toInt()
                return if (index in dates.indices) dates[index] else ""
            }
        }
        xAxis.labelCount = minOf(dates.size, 7)
        xAxis.granularity = 1f

        lineChart.invalidate()
        lineChart.animateX(1000)
    }
}