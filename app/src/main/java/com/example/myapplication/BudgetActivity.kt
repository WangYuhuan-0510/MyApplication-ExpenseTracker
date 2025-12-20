package com.example.myapplication

import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity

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

        // 餐饮预算
        val foodBudgetLayout = createBudgetItem("餐饮", 1000.0)
        val transportBudgetLayout = createBudgetItem("交通", 500.0)
        val shoppingBudgetLayout = createBudgetItem("购物", 800.0)
        val entertainmentBudgetLayout = createBudgetItem("娱乐", 300.0)

        // 保存按钮
        val saveButton = Button(this).apply {
            text = "保存预算"
            setBackgroundColor(android.graphics.Color.parseColor("#4CAF50"))
            setTextColor(android.graphics.Color.WHITE)
            setOnClickListener {
                Toast.makeText(this@BudgetActivity, "预算已保存", Toast.LENGTH_SHORT).show()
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

        // 添加所有视图
        layout.addView(title)
        layout.addView(foodBudgetLayout)
        layout.addView(transportBudgetLayout)
        layout.addView(shoppingBudgetLayout)
        layout.addView(entertainmentBudgetLayout)
        layout.addView(saveButton)
        layout.addView(backButton)

        setContentView(layout)
    }

    private fun createBudgetItem(category: String, defaultAmount: Double): LinearLayout {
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
                hint = "预算金额"
                setText(defaultAmount.toString())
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

    private fun dpToPx(dp: Int): Int {
        val density = resources.displayMetrics.density
        return (dp * density).toInt()
    }
}