package com.example.myapplication

import android.os.Bundle
import android.view.inputmethod.EditorInfo
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.myapplication.data.AppDatabase
import com.example.myapplication.data.FinanceRepository
import com.example.myapplication.data.Transaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : AppCompatActivity() {

    private lateinit var transactionListView: ListView
    private lateinit var balanceTextView: TextView
    private lateinit var incomeTextView: TextView
    private lateinit var expenseTextView: TextView
    private lateinit var amountInput: EditText
    private lateinit var descInput: EditText

    private lateinit var repository: FinanceRepository
    private val transactions = mutableListOf<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 初始化数据库
        val database = AppDatabase.getDatabase(applicationContext)
        repository = FinanceRepository(database.transactionDao())

        // 使用代码创建UI，避免XML问题
        createUI()

        // 添加示例数据
       // addSampleData()

        Toast.makeText(this, "财务管家已启动", Toast.LENGTH_SHORT).show()
    }

    private fun createUI() {
        // 在createUI()方法中添加导出按钮
        val exportButton = Button(this).apply {
            text = "导出数据"
            setBackgroundColor(android.graphics.Color.parseColor("#FF9800"))
            setTextColor(android.graphics.Color.WHITE)
            layoutParams = android.widget.LinearLayout.LayoutParams(
                0,
                android.widget.LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                weight = 1f
                marginStart = dpToPx(8)
            }
            setOnClickListener {
                exportData()
            }
        }
//        val chartButton = Button(this).apply {
//            text = "图表分析"
//            setBackgroundColor(android.graphics.Color.parseColor("#4CAF50"))
//            setTextColor(android.graphics.Color.WHITE)
//            layoutParams = LinearLayout.LayoutParams(
//                0,
//                LinearLayout.LayoutParams.WRAP_CONTENT
//            ).apply {
//                weight = 1f
//                marginEnd = dpToPx(8)
//            }
//            setOnClickListener {
//                // 跳转到图表Activity
//                val intent = android.content.Intent(this@MainActivity, ChartActivity::class.java)
//                startActivity(intent)
//            }
//        }
        // 主布局 - 垂直线性布局
        val mainLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dpToPx(16), dpToPx(16), dpToPx(16), dpToPx(16))
        }

        // 标题
        val title = TextView(this).apply {
            text = "💰 财务管家"
            textSize = 24f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setTextColor(android.graphics.Color.parseColor("#6200EE"))
            gravity = android.view.Gravity.CENTER
            setPadding(0, 0, 0, dpToPx(24))
        }

        // 统计信息卡片
        val statsCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(android.graphics.Color.WHITE)
            elevation = 4f
            setPadding(dpToPx(16), dpToPx(16), dpToPx(16), dpToPx(16))
        }

        val statsTitle = TextView(this).apply {
            text = "财务概览"
            textSize = 18f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(0, 0, 0, dpToPx(12))
        }

        balanceTextView = TextView(this).apply {
            text = "余额: ¥0.00"
            textSize = 20f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(0, 0, 0, dpToPx(8))
        }

        incomeTextView = TextView(this).apply {
            text = "收入: ¥0.00"
            textSize = 16f
            setTextColor(android.graphics.Color.parseColor("#4CAF50"))
            setPadding(0, 0, 0, dpToPx(8))
        }

        expenseTextView = TextView(this).apply {
            text = "支出: ¥0.00"
            textSize = 16f
            setTextColor(android.graphics.Color.parseColor("#F44336"))
            setPadding(0, 0, 0, dpToPx(16))
        }

        statsCard.addView(statsTitle)
        statsCard.addView(balanceTextView)
        statsCard.addView(incomeTextView)
        statsCard.addView(expenseTextView)

        // 输入区域
        val inputCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(android.graphics.Color.WHITE)
            elevation = 4f
            setPadding(dpToPx(16), dpToPx(16), dpToPx(16), dpToPx(16))
        }

        val inputTitle = TextView(this).apply {
            text = "快速记账"
            textSize = 18f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(0, 0, 0, dpToPx(12))
        }

        // 金额输入 - 设置键盘类型
        val amountLayout = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dpToPx(8) }
        }

        val amountLabel = TextView(this).apply {
            text = "金额:"
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { weight = 0.3f }
        }

        amountInput = EditText(this).apply {
            hint = "0.00"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or
                    android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL or
                    android.text.InputType.TYPE_NUMBER_FLAG_SIGNED
            imeOptions = EditorInfo.IME_ACTION_NEXT
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { weight = 0.7f }
        }

        amountLayout.addView(amountLabel)
        amountLayout.addView(amountInput)

        // 分类选择
        val categoryLayout = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dpToPx(8) }
        }

        val categoryLabel = TextView(this).apply {
            text = "分类:"
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { weight = 0.3f }
        }

        val categories = arrayOf("餐饮", "交通", "购物", "娱乐", "学习", "医疗", "其他")
        val categorySpinner = Spinner(this).apply {
            adapter = ArrayAdapter(
                this@MainActivity,
                android.R.layout.simple_spinner_item,
                categories
            )
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { weight = 0.7f }
        }

        categoryLayout.addView(categoryLabel)
        categoryLayout.addView(categorySpinner)

        // 备注输入
        val descLayout = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dpToPx(8) }
        }

        val descLabel = TextView(this).apply {
            text = "备注:"
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { weight = 0.3f }
        }

        descInput = EditText(this).apply {
            hint = "可选"
            imeOptions = EditorInfo.IME_ACTION_DONE
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { weight = 0.7f }
        }

        descLayout.addView(descLabel)
        descLayout.addView(descInput)

        // 类型选择
        val typeGroup = RadioGroup(this).apply {
            orientation = RadioGroup.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dpToPx(16) }
        }

        val incomeRadio = RadioButton(this).apply {
            text = "收入"
            id = android.view.View.generateViewId()
        }

        val expenseRadio = RadioButton(this).apply {
            text = "支出"
            id = android.view.View.generateViewId()
            isChecked = true
        }

        typeGroup.addView(incomeRadio)
        typeGroup.addView(expenseRadio)

        // 添加按钮
        val addButton = Button(this).apply {
            text = "添加交易"
            setBackgroundColor(android.graphics.Color.parseColor("#6200EE"))
            setTextColor(android.graphics.Color.WHITE)
            setOnClickListener {
                addTransaction(
                    amountInput = amountInput,
                    categorySpinner = categorySpinner,
                    descInput = descInput,
                    incomeRadio = incomeRadio,
                    expenseRadio = expenseRadio
                )
            }
        }

        // 设置键盘完成按钮事件
        descInput.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                addTransaction(
                    amountInput = amountInput,
                    categorySpinner = categorySpinner,
                    descInput = descInput,
                    incomeRadio = incomeRadio,
                    expenseRadio = expenseRadio
                )
                true
            } else {
                false
            }
        }

        inputCard.addView(inputTitle)
        inputCard.addView(amountLayout)
        inputCard.addView(categoryLayout)
        inputCard.addView(descLayout)
        inputCard.addView(typeGroup)
        inputCard.addView(addButton)

        // 交易列表标题
        val listTitle = TextView(this).apply {
            text = "📋 最近交易"
            textSize = 18f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(0, dpToPx(24), 0, dpToPx(8))
        }

        // 交易列表
        transactionListView = ListView(this).apply {
            adapter = ArrayAdapter(
                this@MainActivity,
                android.R.layout.simple_list_item_1,
                transactions
            )
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0
            ).apply { weight = 1f }
            setBackgroundColor(android.graphics.Color.parseColor("#F5F5F5"))
        }

        // 添加菜单按钮
        val menuLayout = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER
            setPadding(0, dpToPx(16), 0, 0)
        }

        val chartButton = Button(this).apply {
            text = "图表分析"
            setBackgroundColor(android.graphics.Color.parseColor("#4CAF50"))
            setTextColor(android.graphics.Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                weight = 1f
                marginEnd = dpToPx(8)
            }
            setOnClickListener {
                Toast.makeText(this@MainActivity, "图表功能开发中", Toast.LENGTH_SHORT).show()
            }
        }

        val ocrButton = Button(this).apply {
            text = "OCR识别"
            setBackgroundColor(android.graphics.Color.parseColor("#FF5722"))
            setTextColor(android.graphics.Color.WHITE)
            layoutParams = android.widget.LinearLayout.LayoutParams(
                0,
                android.widget.LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                weight = 1f
                marginStart = dpToPx(8)
            }
            setOnClickListener {
                // 跳转到OCR Activity
                val intent = android.content.Intent(this@MainActivity, OCRActivity::class.java)
                startActivityForResult(intent, 100)
            }
        }

//        override fun onActivityResult(requestCode: Int, resultCode: Int, data: android.content.Intent?) {
//            super.onActivityResult(requestCode, resultCode, data)
//            if (requestCode == 100 && resultCode == RESULT_OK) {
//                val ocrResult = data?.getStringExtra("ocr_result")
//                if (!ocrResult.isNullOrEmpty()) {
//                    Toast.makeText(this, "OCR结果: $ocrResult", Toast.LENGTH_SHORT).show()
//                    // 这里可以解析OCR结果并自动填写到输入框
//                }
//            }

        val budgetButton = Button(this).apply {
            text = "预算设置"
            setBackgroundColor(android.graphics.Color.parseColor("#2196F3"))
            setTextColor(android.graphics.Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                weight = 1f
                marginStart = dpToPx(8)
            }
            setOnClickListener {
                // 跳转到预算Activity
                val intent = android.content.Intent(this@MainActivity, BudgetActivity::class.java)
                startActivity(intent)
            }
        }
        val exchangeButton = Button(this).apply {
            text = "汇率换算"
            setBackgroundColor(android.graphics.Color.parseColor("#9C27B0"))
            setTextColor(android.graphics.Color.WHITE)
            layoutParams = android.widget.LinearLayout.LayoutParams(
                0,
                android.widget.LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                weight = 1f
                marginStart = dpToPx(8)
            }
            setOnClickListener {
                // 跳转到汇率换算Activity
                val intent = android.content.Intent(this@MainActivity, ExchangeRateActivity::class.java)
                startActivity(intent)
            }
        }

        menuLayout.addView(chartButton)
        menuLayout.addView(budgetButton)
        menuLayout.addView(exportButton)
        menuLayout.addView(ocrButton)
        menuLayout.addView(exchangeButton)

        // 将所有视图添加到主布局
        mainLayout.addView(title)
        mainLayout.addView(statsCard)
        mainLayout.addView(inputCard)
        mainLayout.addView(listTitle)
        mainLayout.addView(transactionListView)
        mainLayout.addView(menuLayout)

        // 设置滚动视图
        val scrollView = ScrollView(this)
        scrollView.addView(mainLayout)

        setContentView(scrollView)
    }

    // 添加导出函数
    private fun exportData() {
        lifecycleScope.launch {
            withContext(Dispatchers.IO) {
                val allTransactions = repository.getAllTransactions()
                allTransactions.collect { transactionsList ->
                    // 创建CSV内容
                    val csvContent = StringBuilder()
                    csvContent.append("日期,类型,分类,金额,备注\n")

                    val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
                    transactionsList.forEach { transaction ->
                        csvContent.append("${dateFormat.format(transaction.date)},${transaction.type},${transaction.category},${transaction.amount},${transaction.description}\n")
                    }

                    // 保存文件
                    val fileName = "finance_export_${System.currentTimeMillis()}.csv"
                    val file = android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOCUMENTS)
                    if (!file.exists()) {
                        file.mkdirs()
                    }

                    val exportFile = java.io.File(file, fileName)
                    java.io.FileWriter(exportFile).use { writer ->
                        writer.write(csvContent.toString())
                    }

                    withContext(Dispatchers.Main) {
                        Toast.makeText(this@MainActivity, "数据已导出到: ${exportFile.absolutePath}", Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
    }

    private fun addTransaction(
        amountInput: EditText,
        categorySpinner: Spinner,
        descInput: EditText,
        incomeRadio: RadioButton,
        expenseRadio: RadioButton
    ) {
        val amountStr = amountInput.text.toString()
        val category = categorySpinner.selectedItem.toString()
        val description = descInput.text.toString()

        if (amountStr.isNotEmpty()) {
            val amount = amountStr.toDoubleOrNull() ?: 0.0
            if (amount > 0) {
                val type = if (incomeRadio.isChecked) "收入" else "支出"

                // 创建交易对象
                val transaction = Transaction(
                    amount = amount,
                    category = category,
                    type = type,
                    description = description
                )

                // 保存到数据库
                lifecycleScope.launch {
                    withContext(Dispatchers.IO) {
                        repository.addTransaction(transaction)
                    }
                    // 重新加载数据
                    loadTransactions()
                }

                // 清空输入
                amountInput.text.clear()
                descInput.text.clear()

                // 隐藏键盘
                val imm = getSystemService(android.content.Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
                imm.hideSoftInputFromWindow(amountInput.windowToken, 0)

                Toast.makeText(this, "交易已添加", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "请输入有效金额", Toast.LENGTH_SHORT).show()
            }
        } else {
            Toast.makeText(this, "请输入金额", Toast.LENGTH_SHORT).show()
        }
    }

    private fun loadTransactions() {
        lifecycleScope.launch {
            withContext(Dispatchers.IO) {
                val allTransactions = repository.getAllTransactions()

                // 监听数据变化
                allTransactions.collect { transactionsList ->
                    withContext(Dispatchers.Main) {
                        updateTransactionList(transactionsList)
                        updateStatistics(transactionsList)
                    }
                }
            }
        }
    }

    private fun updateTransactionList(transactionsList: List<Transaction>) {
        transactions.clear()
        val dateFormat = SimpleDateFormat("MM-dd HH:mm", Locale.getDefault())

        transactionsList.forEach { transaction ->
            val amountFormatted = String.format("¥%.2f", transaction.amount)
            val transactionText = "${dateFormat.format(transaction.date)} ${transaction.type} [${transaction.category}] - ${transaction.description}: $amountFormatted"
            transactions.add(transactionText)
        }

        (transactionListView.adapter as ArrayAdapter<String>).notifyDataSetChanged()
    }

    private fun updateStatistics(transactionsList: List<Transaction>) {
        val totalIncome = transactionsList.filter { it.type == "收入" }.sumOf { it.amount }
        val totalExpense = transactionsList.filter { it.type == "支出" }.sumOf { it.amount }
        val totalBalance = totalIncome - totalExpense

        balanceTextView.text = String.format("余额: ¥%.2f", totalBalance)
        incomeTextView.text = String.format("收入: ¥%.2f", totalIncome)
        expenseTextView.text = String.format("支出: ¥%.2f", totalExpense)
    }

    private fun dpToPx(dp: Int): Int {
        val density = resources.displayMetrics.density
        return (dp * density).toInt()
    }
}