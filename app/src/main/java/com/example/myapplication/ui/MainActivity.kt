package com.example.myapplication.ui

import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.util.Log
import android.view.inputmethod.EditorInfo
import android.widget.*
import com.example.myapplication.utils.BudgetManager
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.myapplication.data.AppDatabase
import com.example.myapplication.data.FinanceRepository
import com.example.myapplication.data.model.Transaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : AppCompatActivity() {
    private lateinit var incomeRadio: RadioButton
    private lateinit var expenseRadio: RadioButton
    private lateinit var categorySpinner: Spinner
    private lateinit var transactionListView: ListView
    private lateinit var balanceTextView: TextView
    private lateinit var incomeTextView: TextView
    private lateinit var expenseTextView: TextView
    private lateinit var amountInput: EditText
    private lateinit var descInput: EditText

    private lateinit var repository: FinanceRepository
    private val transactions = mutableListOf<String>()
    private val categories = arrayOf("餐饮", "交通", "购物", "娱乐", "学习", "医疗", "其他")
    private lateinit var adapter: ArrayAdapter<String>

    companion object {
        private const val OCR_REQUEST_CODE = 100
        private const val EXPORT_PERMISSION_REQUEST = 101
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        try {
            // 初始化数据库
            val database = AppDatabase.getDatabase(applicationContext)
            repository = FinanceRepository(database.transactionDao())

            // 使用代码创建UI
            createUI()

            // 加载现有交易
            loadTransactions()
        } catch (e: Exception) {
            e.printStackTrace()
            showErrorDialog("初始化失败: ${e.message}")
        }
    }

    private fun showErrorDialog(message: String) {
        AlertDialog.Builder(this)
            .setTitle("错误")
            .setMessage(message)
            .setPositiveButton("确定") { _, _ -> finish() }
            .setCancelable(false)
            .show()
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == OCR_REQUEST_CODE && resultCode == Activity.RESULT_OK) {
            val ocrResult = data?.getStringExtra("ocr_result")
            if (!ocrResult.isNullOrEmpty()) {
                parseAndFillOCRResult(ocrResult)
            }
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)

        when (requestCode) {
            EXPORT_PERMISSION_REQUEST -> {
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    exportData()
                } else {
                    Toast.makeText(this, "需要存储权限才能导出数据", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun parseAndFillOCRResult(ocrResult: String) {
        try {
            val parts = ocrResult.split(" ")
            var merchant = "未知商家"
            var amount = "0.00"

            if (parts.size >= 2) {
                merchant = parts[0]
                amount = parts[1].replace("¥", "").replace("￥", "")
            }

            AlertDialog.Builder(this)
                .setTitle("OCR识别结果")
                .setMessage("识别到交易信息：\n\n商家：$merchant\n金额：¥$amount\n\n是否自动填写到记账？")
                .setPositiveButton("自动填写") { _, _ ->
                    amountInput.setText(amount)
                    descInput.setText("OCR识别: $merchant")

                    val category = when {
                        merchant.contains("麦当劳") || merchant.contains("肯德基") ||
                                merchant.contains("餐厅") || merchant.contains("饭店") ||
                                merchant.contains("咖啡") || merchant.contains("奶茶") -> "餐饮"
                        merchant.contains("超市") || merchant.contains("商店") ||
                                merchant.contains("购物") || merchant.contains("商场") -> "购物"
                        merchant.contains("加油") || merchant.contains("公交") ||
                                merchant.contains("地铁") || merchant.contains("打车") -> "交通"
                        else -> "其他"
                    }

                    val categoryIndex = categories.indexOf(category)
                    if (categoryIndex >= 0) {
                        categorySpinner.setSelection(categoryIndex)
                    }

                    expenseRadio.isChecked = true
                    Toast.makeText(this, "已自动填写交易信息", Toast.LENGTH_LONG).show()
                }
                .setNegativeButton("手动填写", null)
                .show()
        } catch (e: Exception) {
            Toast.makeText(this, "OCR解析失败: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun createUI() {
        // 初始化 adapter
        adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, transactions)

        // 主布局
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
        val statsCard = createStatsCard()

        // 输入区域
        val inputCard = createInputCard()

        // 交易列表标题
        val listTitle = TextView(this).apply {
            text = "📋 最近交易"
            textSize = 18f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(0, dpToPx(24), 0, dpToPx(8))
        }

        // 交易列表
        transactionListView = ListView(this).apply {
            adapter = this@MainActivity.adapter
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0
            ).apply { weight = 1f }
            setBackgroundColor(android.graphics.Color.parseColor("#F5F5F5"))

            setOnItemLongClickListener { _, _, position, _ ->
                showDeleteDialog(position)
                true
            }
        }

        // 添加菜单按钮
        val menuLayout = createMenuLayout()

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

    private fun createStatsCard(): LinearLayout {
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

        return statsCard
    }

    private fun createInputCard(): LinearLayout {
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

        // 金额输入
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
                    android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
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

        categorySpinner = Spinner(this).apply {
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

        incomeRadio = RadioButton(this).apply {
            text = "收入"
            id = android.view.View.generateViewId()
        }

        expenseRadio = RadioButton(this).apply {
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
                addTransaction()
            }
        }

        // 设置键盘完成按钮事件
        descInput.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                addTransaction()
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

        return inputCard
    }

    private fun createMenuLayout(): LinearLayout {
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
                try {
                    // 启动ChartActivity
                    val intent = Intent(this@MainActivity, com.example.myapplication.ui.ChartActivity::class.java)
                    startActivity(intent)
                } catch (e: Exception) {
                    e.printStackTrace()
                    Toast.makeText(this@MainActivity, "启动图表失败: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }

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
                try {
                    // 直接使用完全限定名
                    val intent = Intent(this@MainActivity, com.example.myapplication.BudgetActivity::class.java)
                    startActivity(intent)
                } catch (e: Exception) {
                    Toast.makeText(this@MainActivity, "启动预算设置失败", Toast.LENGTH_SHORT).show()
                }
            }
        }

        val exportButton = Button(this).apply {
            text = "导出数据"
            setBackgroundColor(android.graphics.Color.parseColor("#FF9800"))
            setTextColor(android.graphics.Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                weight = 1f
                marginStart = dpToPx(8)
            }
            setOnClickListener {
                // 添加一个简单的测试，确保按钮正常工作
                Toast.makeText(this@MainActivity, "正在准备导出...", Toast.LENGTH_SHORT).show()
                Log.d("MainActivity", "导出按钮被点击")
                exportData()
            }
        }

        val ocrButton = Button(this).apply {
            text = "OCR识别"
            setBackgroundColor(android.graphics.Color.parseColor("#FF5722"))
            setTextColor(android.graphics.Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                weight = 1f
                marginStart = dpToPx(8)
            }
            setOnClickListener {
                try {
                    val intent = Intent().apply {
                        setClassName(
                            this@MainActivity,
                            "com.example.myapplication.OCRActivity"
                        )
                    }
                    startActivityForResult(intent, OCR_REQUEST_CODE)
                } catch (e: Exception) {
                    Toast.makeText(this@MainActivity, "OCR功能未实现", Toast.LENGTH_SHORT).show()
                }
            }
        }

        val exchangeButton = Button(this).apply {
            text = "汇率换算"
            setBackgroundColor(android.graphics.Color.parseColor("#9C27B0"))
            setTextColor(android.graphics.Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                weight = 1f
                marginStart = dpToPx(8)
            }
            setOnClickListener {
                try {
                    val intent = Intent().apply {
                        setClassName(
                            this@MainActivity,
                            "com.example.myapplication.ExchangeRateActivity"
                        )
                    }
                    startActivity(intent)
                } catch (e: Exception) {
                    Toast.makeText(this@MainActivity, "汇率换算功能未实现", Toast.LENGTH_SHORT).show()
                }
            }
        }

        menuLayout.addView(chartButton)
        menuLayout.addView(budgetButton)
        menuLayout.addView(exportButton)
        menuLayout.addView(ocrButton)
        menuLayout.addView(exchangeButton)

        return menuLayout
    }

    private fun showDeleteDialog(position: Int) {
        AlertDialog.Builder(this)
            .setTitle("删除交易")
            .setMessage("确定要删除这条交易记录吗？")
            .setPositiveButton("删除") { _, _ ->
                lifecycleScope.launch {
                    withContext(Dispatchers.IO) {
                        try {
                            // 直接获取所有交易并删除对应位置的记录
                            val allTransactions = repository.getAllTransactions()
                            var transactionsList = emptyList<Transaction>()

                            // 收集一次数据
                            allTransactions.collect { list ->
                                transactionsList = list
                            }

                            if (position < transactionsList.size) {
                                val transactionToDelete = transactionsList[position]
                                repository.deleteTransaction(transactionToDelete)
                            }

                            withContext(Dispatchers.Main) {
                                loadTransactions()
                                Toast.makeText(this@MainActivity, "交易已删除", Toast.LENGTH_SHORT).show()
                            }
                        } catch (e: Exception) {
                            withContext(Dispatchers.Main) {
                                Toast.makeText(this@MainActivity, "删除失败: ${e.message}", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                }
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun exportData() {

        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val allTransactions = repository.getAllTransactions()

                    // 使用 firstOrNull() 获取数据
                    val transactionsList = allTransactions.firstOrNull() ?: emptyList()

                    // 创建CSV内容
                    val csvContent = StringBuilder()
                    csvContent.append("日期,类型,分类,金额(元),备注\n")

                    val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
                    for (transaction in transactionsList) {
                        csvContent.append("${dateFormat.format(transaction.date)},${transaction.type},${transaction.category},${transaction.amount},${transaction.note ?: ""}\n")
                    }

                    withContext(Dispatchers.Main) {
                        showExportDialog(transactionsList, csvContent.toString())
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@MainActivity, "导出失败: ${e.message}", Toast.LENGTH_SHORT).show()
                    Log.e("Export", "导出数据失败", e)
                }
            }
        }
    }

    private fun showExportDialog(transactionsList: List<Transaction>, csvContent: String) {
        AlertDialog.Builder(this)
            .setTitle("导出数据")
            .setMessage("准备导出 ${transactionsList.size} 条交易记录\n\n是否保存为CSV文件？")
            .setPositiveButton("保存到文件") { _, _ ->
                saveToFile(csvContent)
            }
            .setNegativeButton("仅查看") { _, _ ->
                showCSVPreview(csvContent, transactionsList.size)
            }
            .setNeutralButton("取消", null)
            .show()
    }

    private fun showCSVPreview(csvContent: String, totalSize: Int) {
        // 限制预览行数，避免对话框过大
        val lines = csvContent.lines()
        val previewLines = if (lines.size > 11) lines.take(11) else lines
        val previewSize = if (lines.size > 11) 10 else (lines.size - 1)

        val previewText = if (lines.size > 11) {
            previewLines.joinToString("\n") + "\n\n... (还有${lines.size - 11}条记录)"
        } else {
            previewLines.joinToString("\n")
        }

        val scrollView = ScrollView(this)
        val textView = TextView(this).apply {
            text = previewText
            textSize = 12f
            setPadding(dpToPx(16), dpToPx(16), dpToPx(16), dpToPx(16))
            isScrollContainer = true
        }

        scrollView.addView(textView)

        AlertDialog.Builder(this)
            .setTitle("CSV预览 (前{$previewSize}条)")
            .setView(scrollView)
            .setPositiveButton("确定", null)
            .show()
    }

    private fun saveToFile(csvContent: String) {
        lifecycleScope.launch {
            withContext(Dispatchers.IO) {
                try {
                    val dateFormat = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault())
                    val fileName = "finance_export_${dateFormat.format(Date())}.csv"

                    // 保存到Download目录
                    val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                    val file = File(downloadsDir, fileName)

                    FileOutputStream(file).use { fos ->
                        fos.write(csvContent.toByteArray())
                    }

                    withContext(Dispatchers.Main) {
                        Toast.makeText(
                            this@MainActivity,
                            "已保存到: ${file.absolutePath}",
                            Toast.LENGTH_LONG
                        ).show()
                    }

                } catch (e: Exception) {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(
                            this@MainActivity,
                            "保存文件失败: ${e.message}",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        }
    }

    private fun addTransaction() {
        try {
            val amountStr = amountInput.text.toString()
            val category = categorySpinner.selectedItem.toString()
            val description = descInput.text.toString()

            if (amountStr.isNotEmpty()) {
                val amount = amountStr.toDoubleOrNull() ?: 0.0
                if (amount > 0) {
                    val type = if (incomeRadio.isChecked) "收入" else "支出"

                    val transaction = Transaction(
                        amount = amount,
                        category = category,
                        type = type,
                        note = description,
                        date = Date()
                    )

                    lifecycleScope.launch {
                        withContext(Dispatchers.IO) {
                            repository.addTransaction(transaction)

                            // 如果是支出，检查预算
                            if (type == "支出") {
                                // 立即检查是否超支
                                BudgetManager.checkImmediateOverspending(
                                    this@MainActivity,
                                    amount,
                                    category
                                )
                                // 发送预算提醒通知
                                BudgetManager.checkAndNotify(this@MainActivity)
                            }
                        }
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
        } catch (e: Exception) {
            Toast.makeText(this, "添加失败: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun loadTransactions() {
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val allTransactions = repository.getAllTransactions()

                    // 直接收集数据
                    allTransactions.collect { transactionsList ->
                        withContext(Dispatchers.Main) {
                            updateTransactionList(transactionsList)
                            updateStatistics(transactionsList)
                        }
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@MainActivity, "加载失败: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun updateTransactionList(transactionsList: List<Transaction>) {
        try {
            transactions.clear()
            val dateFormat = SimpleDateFormat("MM-dd HH:mm", Locale.getDefault())

            transactionsList.sortedByDescending { it.date }.forEach { transaction ->
                val amountFormatted = String.format("¥%.2f", transaction.amount)
                val transactionText = "${dateFormat.format(transaction.date)} ${transaction.type} [${transaction.category}] - ${transaction.note}: $amountFormatted"
                transactions.add(transactionText)
            }

            adapter.clear()
            adapter.addAll(transactions)
            adapter.notifyDataSetChanged()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun updateStatistics(transactionsList: List<Transaction>) {
        try {
            val totalIncome = transactionsList.filter { it.type == "收入" }.sumOf { it.amount }
            val totalExpense = transactionsList.filter { it.type == "支出" }.sumOf { it.amount }
            val totalBalance = totalIncome - totalExpense

            balanceTextView.text = String.format("余额: ¥%.2f", totalBalance)
            incomeTextView.text = String.format("收入: ¥%.2f", totalIncome)
            expenseTextView.text = String.format("支出: ¥%.2f", totalExpense)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun dpToPx(dp: Int): Int {
        val density = resources.displayMetrics.density
        return (dp * density).toInt()
    }
}