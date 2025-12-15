package com.example.myapplication.ui

import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : AppCompatActivity() {

    private lateinit var transactionListView: ListView
    private lateinit var balanceTextView: TextView
    private lateinit var incomeTextView: TextView
    private lateinit var expenseTextView: TextView

    private val transactions = mutableListOf<String>()
    private var totalBalance = 0.0
    private var totalIncome = 0.0
    private var totalExpense = 0.0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 使用代码创建UI，避免XML问题
        createUI()

        // 添加示例数据
        addSampleData()

        Toast.makeText(this, "财务管家已启动", Toast.LENGTH_SHORT).show()
    }

    private fun createUI() {
        // 主布局 - 垂直线性布局
        val mainLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dpToPx(32), dpToPx(32), dpToPx(32), dpToPx(32))
        }

        // 标题
        val title = TextView(this).apply {
            text = "💰 财务管家"
            textSize = 24f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setTextColor(android.graphics.Color.parseColor("#6200EE"))
            gravity = android.view.Gravity.CENTER
            setPadding(0, 0, 0, dpToPx(32))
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
            setPadding(0, 0, 0, dpToPx(16))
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
            text = "添加交易"
            textSize = 18f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(0, 0, 0, dpToPx(16))
        }

        val amountInput = EditText(this).apply {
            hint = "金额"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or
                    android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dpToPx(8) }
        }

        val descInput = EditText(this).apply {
            hint = "描述"
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dpToPx(8) }
        }

        val typeGroup = RadioGroup(this).apply {
            orientation = RadioGroup.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dpToPx(16) }
        }

        val incomeRadio = RadioButton(this).apply {
            text = "收入"
            id = View.generateViewId()
        }

        val expenseRadio = RadioButton(this).apply {
            text = "支出"
            id = View.generateViewId()
            isChecked = true
        }

        typeGroup.addView(incomeRadio)
        typeGroup.addView(expenseRadio)

        val addButton = Button(this).apply {
            text = "添加交易"
            setBackgroundColor(android.graphics.Color.parseColor("#6200EE"))
            setTextColor(android.graphics.Color.WHITE)
            setOnClickListener {
                val amountStr = amountInput.text.toString()
                val description = descInput.text.toString()

                if (amountStr.isNotEmpty()) {
                    val amount = amountStr.toDoubleOrNull() ?: 0.0
                    if (amount > 0) {
                        val isIncome = incomeRadio.isChecked
                        val type = if (isIncome) "收入" else "支出"

                        if (isIncome) {
                            totalIncome += amount
                            totalBalance += amount
                        } else {
                            totalExpense += amount
                            totalBalance -= amount
                        }

                        val dateFormat = SimpleDateFormat("MM-dd HH:mm", Locale.getDefault())
                        val transaction = "${dateFormat.format(Date())} $type - $description: ¥$amount"
                        transactions.add(0, transaction)

                        // 更新UI
                        updateStatistics()
                        (transactionListView.adapter as ArrayAdapter<String>).notifyDataSetChanged()

                        // 清空输入
                        amountInput.text.clear()
                        descInput.text.clear()

                        Toast.makeText(this@MainActivity, "交易已添加", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }

        inputCard.addView(inputTitle)
        inputCard.addView(amountInput)
        inputCard.addView(descInput)
        inputCard.addView(typeGroup)
        inputCard.addView(addButton)

        // 交易列表标题
        val listTitle = TextView(this).apply {
            text = "📋 交易记录"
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

        // 将所有视图添加到主布局
        mainLayout.addView(title)
        mainLayout.addView(statsCard)
        mainLayout.addView(inputCard)
        mainLayout.addView(listTitle)
        mainLayout.addView(transactionListView)

        // 设置滚动视图
        val scrollView = ScrollView(this)
        scrollView.addView(mainLayout)

        setContentView(scrollView)
    }

    private fun updateStatistics() {
        balanceTextView.text = String.format("余额: ¥%.2f", totalBalance)
        incomeTextView.text = String.format("收入: ¥%.2f", totalIncome)
        expenseTextView.text = String.format("支出: ¥%.2f", totalExpense)
    }

    private fun addSampleData() {
        totalIncome = 3000.0
        totalExpense = 350.0
        totalBalance = totalIncome - totalExpense

        transactions.addAll(listOf(
            "01-15 12:30 支出 - 午餐: ¥100.00",
            "01-14 08:00 支出 - 地铁: ¥50.00",
            "01-13 10:00 收入 - 工资: ¥3000.00",
            "01-12 19:00 支出 - 购物: ¥200.00"
        ))

        updateStatistics()
        (transactionListView.adapter as ArrayAdapter<String>).notifyDataSetChanged()
    }

    private fun dpToPx(dp: Int): Int {
        val density = resources.displayMetrics.density
        return (dp * density).toInt()
    }
}