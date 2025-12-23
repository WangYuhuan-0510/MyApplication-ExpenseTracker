// ChartActivity.kt
package com.example.myapplication.ui

import android.graphics.Color
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.example.myapplication.R
import com.example.myapplication.data.AppDatabase
import com.example.myapplication.data.TransactionRepository
import com.example.myapplication.data.model.Transaction
import com.example.myapplication.viewmodel.TransactionViewModel
import com.github.mikephil.charting.charts.PieChart
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.*
import com.github.mikephil.charting.formatter.ValueFormatter
import com.github.mikephil.charting.utils.ColorTemplate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class ChartActivity : AppCompatActivity() {

    private lateinit var pieChart: PieChart
    private lateinit var lineChart: LineChart
    private lateinit var timeRangeSpinner: Spinner
    private lateinit var chartTypeSpinner: Spinner
    private lateinit var btnRefresh: Button
    private lateinit var tvTotalIncome: TextView
    private lateinit var tvTotalExpense: TextView
    private lateinit var tvNetBalance: TextView

    private lateinit var transactionViewModel: TransactionViewModel
    private var currentTimeRange = "week"
    private var currentChartType = "expense"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_chart_analysis)

        initViews()
        setupViewModel()
        setupSpinners()
        setupCharts()
        loadChartData()
    }

    private fun initViews() {
        pieChart = findViewById(R.id.pieChart)
        lineChart = findViewById(R.id.lineChart)
        timeRangeSpinner = findViewById(R.id.timeRangeSpinner)
        chartTypeSpinner = findViewById(R.id.chartTypeSpinner)
        btnRefresh = findViewById(R.id.btnRefresh)
        tvTotalIncome = findViewById(R.id.tvTotalIncome)
        tvTotalExpense = findViewById(R.id.tvTotalExpense)
        tvNetBalance = findViewById(R.id.tvNetBalance)

        btnRefresh.setOnClickListener {
            loadChartData()
        }
    }

    private fun setupViewModel() {
        // 手动创建ViewModel
        val database = AppDatabase.getDatabase(applicationContext)
        val repository = TransactionRepository(database.transactionDao())
        transactionViewModel = TransactionViewModel(application, repository)

        // 监听数据变化
        transactionViewModel.filteredTransactions.observe(this) { transactions ->
            if (transactions != null && transactions.isNotEmpty()) {
                updateSummaryData(transactions)
                updateLineChart(transactions)
            } else {
                showEmptyState()
            }
        }

        transactionViewModel.categorySummary.observe(this) { summary ->
            if (summary != null && summary.isNotEmpty()) {
                updatePieChartData(summary)
            } else {
                pieChart.clear()
                pieChart.centerText = "暂无支出数据"
                pieChart.invalidate()
            }
        }

        transactionViewModel.totalIncome.observe(this) { income ->
            income?.let {
                tvTotalIncome.text = String.format("¥%.2f", it)
                updateNetBalance()
            }
        }

        transactionViewModel.totalExpense.observe(this) { expense ->
            expense?.let {
                tvTotalExpense.text = String.format("¥%.2f", it)
                updateNetBalance()
            }
        }
    }

    private fun updateNetBalance() {
        val income = transactionViewModel.totalIncome.value ?: 0.0
        val expense = transactionViewModel.totalExpense.value ?: 0.0
        tvNetBalance.text = String.format("¥%.2f", income - expense)
    }

    private fun showEmptyState() {
        tvTotalIncome.text = "¥0.00"
        tvTotalExpense.text = "¥0.00"
        tvNetBalance.text = "¥0.00"

        pieChart.clear()
        pieChart.centerText = "暂无数据"
        pieChart.invalidate()

        lineChart.clear()
        lineChart.description.text = "暂无数据"
        lineChart.invalidate()
    }

    private fun setupSpinners() {
        // 时间范围下拉框
        val timeAdapter = ArrayAdapter.createFromResource(
            this,
            R.array.time_ranges,
            android.R.layout.simple_spinner_item
        )
        timeAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        timeRangeSpinner.adapter = timeAdapter

        // 图表类型下拉框
        val typeAdapter = ArrayAdapter.createFromResource(
            this,
            R.array.chart_types,
            android.R.layout.simple_spinner_item
        )
        typeAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        chartTypeSpinner.adapter = typeAdapter

        // 时间范围选择监听
        timeRangeSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: android.view.View?, position: Int, id: Long) {
                currentTimeRange = when (position) {
                    0 -> "week"
                    1 -> "month"
                    2 -> "quarter"
                    3 -> "year"
                    else -> "week"
                }
                loadChartData()
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        // 图表类型选择监听
        chartTypeSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: android.view.View?, position: Int, id: Long) {
                currentChartType = when (position) {
                    0 -> "expense"
                    1 -> "income"
                    2 -> "both"
                    else -> "expense"
                }
                updateChartDisplay()
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
    }

    private fun setupCharts() {
        // 饼图基本设置
        pieChart.description.isEnabled = false
        pieChart.setDrawEntryLabels(true)
        pieChart.setEntryLabelColor(Color.BLACK)
        pieChart.setEntryLabelTextSize(12f)
        pieChart.setUsePercentValues(true)
        pieChart.centerText = "支出分布"
        pieChart.setCenterTextSize(16f)
        pieChart.transparentCircleRadius = 45f
        pieChart.holeRadius = 30f

        // 折线图基本设置
        lineChart.description.isEnabled = true
        lineChart.description.text = "收支趋势图"
        lineChart.description.textSize = 12f
        lineChart.setDrawGridBackground(false)
        lineChart.setTouchEnabled(true)
        lineChart.setDragEnabled(true)
        lineChart.setScaleEnabled(true)
        lineChart.setPinchZoom(true)

        // 设置X轴
        val xAxis = lineChart.xAxis
        xAxis.position = XAxis.XAxisPosition.BOTTOM
        xAxis.granularity = 1f
    }

    private fun loadChartData() {
        transactionViewModel.loadTransactionsByTimeRange(currentTimeRange)
    }

    private fun updateChartDisplay() {
        val transactions = transactionViewModel.filteredTransactions.value
        transactions?.let {
            updateLineChart(it)
        }
    }

    private fun updateSummaryData(transactions: List<Transaction>) {
        if (transactions.isEmpty()) return

        val totalIncome = transactions.filter { it.type == "收入" }.sumOf { it.amount }
        val totalExpense = transactions.filter { it.type == "支出" }.sumOf { it.amount }

        tvTotalIncome.text = String.format("¥%.2f", totalIncome)
        tvTotalExpense.text = String.format("¥%.2f", totalExpense)
        tvNetBalance.text = String.format("¥%.2f", totalIncome - totalExpense)
    }

    private fun updatePieChartData(summary: List<com.example.myapplication.data.TransactionDao.CategorySummary>?) {
        if (summary == null || summary.isEmpty()) {
            pieChart.clear()
            pieChart.centerText = "暂无支出数据"
            pieChart.invalidate()
            return
        }

        val entries = mutableListOf<PieEntry>()
        for (item in summary) {
            entries.add(PieEntry(item.total.toFloat(), item.category))
        }

        val dataSet = PieDataSet(entries, "")
        dataSet.colors = ColorTemplate.MATERIAL_COLORS.toMutableList()
        dataSet.valueTextSize = 12f
        dataSet.valueTextColor = Color.BLACK
        dataSet.valueFormatter = object : ValueFormatter() {
            override fun getFormattedValue(value: Float): String {
                return String.format("¥%.0f", value)
            }
        }

        val pieData = PieData(dataSet)
        pieChart.data = pieData
        pieChart.invalidate()
    }

    private fun updateLineChart(transactions: List<Transaction>) {
        if (transactions.isEmpty()) {
            lineChart.clear()
            lineChart.description.text = "暂无数据"
            lineChart.invalidate()
            return
        }

        // 按日期分组数据
        val dateMap = TreeMap<String, DoubleArray>()
        val sdf = SimpleDateFormat("MM-dd", Locale.getDefault())

        for (transaction in transactions) {
            val date = sdf.format(transaction.date)
            val amounts = dateMap.getOrDefault(date, doubleArrayOf(0.0, 0.0))

            if (transaction.type == "收入") {
                amounts[0] += transaction.amount
            } else {
                amounts[1] += transaction.amount
            }
            dateMap[date] = amounts
        }

        // 创建数据集
        val incomeEntries = mutableListOf<Entry>()
        val expenseEntries = mutableListOf<Entry>()
        val dates = dateMap.keys.toList()

        for ((index, date) in dates.withIndex()) {
            val amounts = dateMap[date] ?: doubleArrayOf(0.0, 0.0)

            if (currentChartType == "income" || currentChartType == "both") {
                incomeEntries.add(Entry(index.toFloat(), amounts[0].toFloat()))
            }
            if (currentChartType == "expense" || currentChartType == "both") {
                expenseEntries.add(Entry(index.toFloat(), amounts[1].toFloat()))
            }
        }

        val lineData = LineData()

        if (incomeEntries.isNotEmpty() && (currentChartType == "income" || currentChartType == "both")) {
            val incomeDataSet = LineDataSet(incomeEntries, "收入")
            incomeDataSet.color = Color.GREEN
            incomeDataSet.setCircleColor(Color.GREEN)
            incomeDataSet.lineWidth = 2f
            incomeDataSet.circleRadius = 4f
            incomeDataSet.valueTextSize = 10f
            lineData.addDataSet(incomeDataSet)
        }

        if (expenseEntries.isNotEmpty() && (currentChartType == "expense" || currentChartType == "both")) {
            val expenseDataSet = LineDataSet(expenseEntries, "支出")
            expenseDataSet.color = Color.RED
            expenseDataSet.setCircleColor(Color.RED)
            expenseDataSet.lineWidth = 2f
            expenseDataSet.circleRadius = 4f
            expenseDataSet.valueTextSize = 10f
            lineData.addDataSet(expenseDataSet)
        }

        lineChart.data = lineData

        // 设置X轴
        lineChart.xAxis.valueFormatter = object : ValueFormatter() {
            override fun getFormattedValue(value: Float): String {
                val index = value.toInt()
                return if (index in dates.indices) {
                    dates[index]
                } else ""
            }
        }
        lineChart.xAxis.labelCount = minOf(dates.size, 7)
        lineChart.xAxis.granularity = 1f

        lineChart.invalidate()
    }
}