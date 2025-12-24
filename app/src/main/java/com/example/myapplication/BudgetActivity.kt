// BudgetActivity.kt
package com.example.myapplication

import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.example.myapplication.utils.BudgetManager

class BudgetActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 创建布局
        val layout = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            setPadding(dpToPx(16), dpToPx(16), dpToPx(16), dpToPx(16))
        }

        // 标题
        val title = android.widget.TextView(this).apply {
            text = "💰 预算设置"
            textSize = 24f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setTextColor(android.graphics.Color.parseColor("#6200EE"))
            gravity = android.view.Gravity.CENTER
            setPadding(0, 0, 0, dpToPx(24))
        }

        // 总体预算
        val totalBudgetLayout = createTotalBudgetLayout()
        layout.addView(title)
        layout.addView(totalBudgetLayout)

        // 分隔线
        val divider = TextView(this).apply {
            text = "分类预算设置"
            textSize = 18f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(0, dpToPx(24), 0, dpToPx(12))
        }
        layout.addView(divider)

        // 分类预算
        val categories = listOf(
            "餐饮" to BudgetManager.KEY_FOOD_BUDGET,
            "交通" to BudgetManager.KEY_TRANSPORT_BUDGET,
            "购物" to BudgetManager.KEY_SHOPPING_BUDGET,
            "娱乐" to BudgetManager.KEY_ENTERTAINMENT_BUDGET,
            "学习" to BudgetManager.KEY_STUDY_BUDGET,
            "医疗" to BudgetManager.KEY_MEDICAL_BUDGET,
            "其他" to BudgetManager.KEY_OTHER_BUDGET
        )

        categories.forEach { (categoryName, budgetKey) ->
            val budgetLayout = createBudgetItem(categoryName, budgetKey)
            layout.addView(budgetLayout)
        }

        // 保存按钮
        val saveButton = Button(this).apply {
            text = "保存所有预算"
            setBackgroundColor(android.graphics.Color.parseColor("#4CAF50"))
            setTextColor(android.graphics.Color.WHITE)
            setOnClickListener {
                saveAllBudgets()
            }
            setPadding(0, dpToPx(24), 0, 0)
        }

        // 返回按钮
        val backButton = Button(this).apply {
            text = "返回"
            setBackgroundColor(android.graphics.Color.parseColor("#9E9E9E"))
            setTextColor(android.graphics.Color.WHITE)
            setOnClickListener {
                finish()
            }
            setPadding(0, dpToPx(8), 0, 0)
        }

        layout.addView(saveButton)
        layout.addView(backButton)

        setContentView(layout)
    }

    private fun createTotalBudgetLayout(): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(android.graphics.Color.WHITE)
            elevation = 2f
            setPadding(dpToPx(16), dpToPx(16), dpToPx(16), dpToPx(16))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dpToPx(16) }

            val totalTitle = TextView(this@BudgetActivity).apply {
                text = "总体预算"
                textSize = 18f
                setTypeface(null, android.graphics.Typeface.BOLD)
                setPadding(0, 0, 0, dpToPx(12))
            }
            addView(totalTitle)

            // 月度预算
            val monthlyLayout = createBudgetRow("月度预算", "monthly_budget", BudgetManager.KEY_MONTHLY_BUDGET, 5000.0)
            addView(monthlyLayout)

            // 周预算
            val weeklyLayout = createBudgetRow("周预算", "weekly_budget", BudgetManager.KEY_WEEKLY_BUDGET, 1000.0)
            addView(weeklyLayout)

            // 日预算
            val dailyLayout = createBudgetRow("日预算", "daily_budget", BudgetManager.KEY_DAILY_BUDGET, 200.0)
            addView(dailyLayout)
        }
    }

    private fun createBudgetRow(label: String, idPrefix: String, budgetKey: String, defaultValue: Double): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dpToPx(8) }

            val labelView = TextView(this@BudgetActivity).apply {
                text = "$label:"
                textSize = 16f
                layoutParams = LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { weight = 0.5f }
            }

            val amountInput = EditText(this@BudgetActivity).apply {
                id = android.view.View.generateViewId()
                tag = budgetKey
                hint = "¥${String.format("%.2f", defaultValue)}"
                val currentBudget = BudgetManager.getBudget(this@BudgetActivity, budgetKey)
                if (currentBudget > 0) {
                    setText(currentBudget.toString())
                } else {
                    setText(defaultValue.toString())
                }
                inputType = android.text.InputType.TYPE_CLASS_NUMBER or
                        android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
                layoutParams = LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { weight = 0.5f }
            }

            addView(labelView)
            addView(amountInput)
        }
    }

    private fun createBudgetItem(category: String, budgetKey: String): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(android.graphics.Color.WHITE)
            elevation = 2f
            setPadding(dpToPx(16), dpToPx(12), dpToPx(16), dpToPx(12))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dpToPx(12) }

            val categoryLabel = TextView(this@BudgetActivity).apply {
                text = category
                textSize = 16f
                layoutParams = LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { weight = 0.4f }
            }

            val amountInput = EditText(this@BudgetActivity).apply {
                tag = budgetKey
                val currentBudget = BudgetManager.getBudget(this@BudgetActivity, budgetKey)
                val defaultBudget = BudgetManager.defaultBudgets[budgetKey] ?: 0.0
                if (currentBudget > 0) {
                    setText(String.format("%.2f", currentBudget))
                } else {
                    setText(String.format("%.2f", defaultBudget))
                }
                inputType = android.text.InputType.TYPE_CLASS_NUMBER or
                        android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
                layoutParams = LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { weight = 0.6f }
            }

            addView(categoryLabel)
            addView(amountInput)
        }
    }

    private fun saveAllBudgets() {
        val layout = findViewById<LinearLayout>(android.R.id.content)

        // 保存总体预算
        saveBudgetFromLayout(layout, BudgetManager.KEY_MONTHLY_BUDGET)
        saveBudgetFromLayout(layout, BudgetManager.KEY_WEEKLY_BUDGET)
        saveBudgetFromLayout(layout, BudgetManager.KEY_DAILY_BUDGET)

        // 保存分类预算
        saveBudgetFromLayout(layout, BudgetManager.KEY_FOOD_BUDGET)
        saveBudgetFromLayout(layout, BudgetManager.KEY_TRANSPORT_BUDGET)
        saveBudgetFromLayout(layout, BudgetManager.KEY_SHOPPING_BUDGET)
        saveBudgetFromLayout(layout, BudgetManager.KEY_ENTERTAINMENT_BUDGET)
        saveBudgetFromLayout(layout, BudgetManager.KEY_STUDY_BUDGET)
        saveBudgetFromLayout(layout, BudgetManager.KEY_MEDICAL_BUDGET)
        saveBudgetFromLayout(layout, BudgetManager.KEY_OTHER_BUDGET)

        Toast.makeText(this, "所有预算已保存", Toast.LENGTH_SHORT).show()
    }

    private fun saveBudgetFromLayout(layout: LinearLayout, budgetKey: String) {
        for (i in 0 until layout.childCount) {
            val child = layout.getChildAt(i)
            if (child is LinearLayout) {
                for (j in 0 until child.childCount) {
                    val innerChild = child.getChildAt(j)
                    if (innerChild is EditText && innerChild.tag == budgetKey) {
                        val amountText = innerChild.text.toString()
                        if (amountText.isNotEmpty()) {
                            val amount = amountText.toDoubleOrNull() ?: 0.0
                            BudgetManager.saveBudget(this, budgetKey, amount)
                        }
                        return
                    }
                }
            }
        }
    }

    private fun dpToPx(dp: Int): Int {
        val density = resources.displayMetrics.density
        return (dp * density).toInt()
    }
}