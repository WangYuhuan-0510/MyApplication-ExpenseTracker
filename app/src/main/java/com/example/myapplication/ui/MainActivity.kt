package com.example.myapplication.ui

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.myapplication.R
import com.example.myapplication.data.AppDatabase
import com.example.myapplication.data.Repository
import com.example.myapplication.databinding.ActivityMainBinding
import com.example.myapplication.viewmodel.MainViewModel
import com.example.myapplication.viewmodel.MainViewModelFactory
import com.github.mikephil.charting.data.PieData
import com.github.mikephil.charting.data.PieDataSet
import com.github.mikephil.charting.data.PieEntry
import java.util.*

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var viewModel: MainViewModel
    private lateinit var transactionAdapter: TransactionAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // 初始化数据库和ViewModel
        val database = AppDatabase.getDatabase(applicationContext)
        val repository = Repository(database)
        val viewModelFactory = MainViewModelFactory(repository)
        viewModel = ViewModelProvider(this, viewModelFactory).get(MainViewModel::class.java)

        // 初始化UI
        setupUI()
        setupObservers()

        // 初始化默认数据（首次运行）
        initDefaultData()
    }

    private fun setupUI() {
        // 设置RecyclerView
        transactionAdapter = TransactionAdapter()
        binding.recyclerViewTransactions.apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            adapter = transactionAdapter
        }

        // 设置底部导航
        binding.bottomNavigationView.setOnItemSelectedListener { menuItem ->
            when (menuItem.itemId) {
                R.id.navigation_home -> {
                    // 显示主界面
                    true
                }
                R.id.navigation_add -> {
                    // 打开添加交易对话框
                    showAddTransactionDialog()
                    true
                }
                R.id.navigation_chart -> {
                    // 打开图表界面
                    showCharts()
                    true
                }
                else -> false
            }
        }

        // 添加交易按钮
        binding.fabAddTransaction.setOnClickListener {
            showAddTransactionDialog()
        }

        // 刷新按钮
        binding.swipeRefreshLayout.setOnRefreshListener {
            loadData()
            binding.swipeRefreshLayout.isRefreshing = false
        }
    }

    private fun setupObservers() {
        // 观察交易数据
        viewModel.allTransactions.observe(this) { transactions ->
            transactionAdapter.submitList(transactions)
            updateSummary(transactions)
            updateChart(transactions)
        }

        // 观察月度统计数据
        viewModel.getCurrentMonthTransactions().observe(this) { transactions ->
            // 更新月度统计显示
            val totalIncome = transactions.filter { it.type == "收入" }.sumOf { it.amount }
            val totalExpense = transactions.filter { it.type == "支出" }.sumOf { it.amount }
            binding.textViewIncome.text = String.format("收入: ¥%.2f", totalIncome)
            binding.textViewExpense.text = String.format("支出: ¥%.2f", totalExpense)
            binding.textViewBalance.text = String.format("结余: ¥%.2f", totalIncome - totalExpense)
        }
    }

    private fun initDefaultData() {
        // 初始化默认分类
        viewModel.initDefaultCategories()
    }

    private fun loadData() {
        // 加载数据
    }

    private fun showAddTransactionDialog() {
        val dialog = AddTransactionDialogFragment { amount, category, type, description ->
            viewModel.addTransaction(amount, category, type, description)
            Toast.makeText(this, "交易已添加", Toast.LENGTH_SHORT).show()
        }
        dialog.show(supportFragmentManager, "AddTransactionDialog")
    }

    private fun showCharts() {
        // 打开图表Activity或Fragment
    }

    private fun updateSummary(transactions: List<TransactionEntity>) {
        val today = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.time

        val todayTransactions = transactions.filter {
            it.date.after(today) || it.date == today
        }

        val todayIncome = todayTransactions.filter { it.type == "收入" }.sumOf { it.amount }
        val todayExpense = todayTransactions.filter { it.type == "支出" }.sumOf { it.amount }

        binding.textViewTodayIncome.text = String.format("今日收入: ¥%.2f", todayIncome)
        binding.textViewTodayExpense.text = String.format("今日支出: ¥%.2f", todayExpense)
    }

    private fun updateChart(transactions: List<TransactionEntity>) {
        // 创建饼图数据
        val expenseTransactions = transactions.filter { it.type == "支出" }
        val categoryMap = mutableMapOf<String, Float>()

        expenseTransactions.forEach { transaction ->
            val currentAmount = categoryMap[transaction.category] ?: 0f
            categoryMap[transaction.category] = currentAmount + transaction.amount.toFloat()
        }

        val entries = mutableListOf<PieEntry>()
        categoryMap.forEach { (category, amount) ->
            entries.add(PieEntry(amount, category))
        }

        if (entries.isNotEmpty()) {
            val dataSet = PieDataSet(entries, "支出分类")
            dataSet.colors = getChartColors()
            dataSet.valueTextSize = 12f

            val pieData = PieData(dataSet)
            binding.pieChart.data = pieData
            binding.pieChart.description.isEnabled = false
            binding.pieChart.animateY(1000)
            binding.pieChart.invalidate()
        }
    }

    private fun getChartColors(): List<Int> {
        return listOf(
            resources.getColor(R.color.chart_color_1, theme),
            resources.getColor(R.color.chart_color_2, theme),
            resources.getColor(R.color.chart_color_3, theme),
            resources.getColor(R.color.chart_color_4, theme),
            resources.getColor(R.color.chart_color_5, theme)
        )
    }
}