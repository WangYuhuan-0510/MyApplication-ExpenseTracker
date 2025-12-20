package com.example.myapplication
import android.widget.Toast
import android.graphics.Color
import android.os.Bundle
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity
import com.github.mikephil.charting.charts.PieChart
import com.github.mikephil.charting.data.PieData
import com.github.mikephil.charting.data.PieDataSet
import com.github.mikephil.charting.data.PieEntry
import com.github.mikephil.charting.utils.ColorTemplate
import java.util.*

class ChartActivity : AppCompatActivity() {

    private lateinit var pieChart: PieChart

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 创建布局
        val layout = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            setPadding(dpToPx(16), dpToPx(16), dpToPx(16), dpToPx(16))
        }

        // 标题
        val title = android.widget.TextView(this).apply {
            text = "📊 图表分析"
            textSize = 24f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setTextColor(android.graphics.Color.parseColor("#6200EE"))
            gravity = android.view.Gravity.CENTER
            setPadding(0, 0, 0, dpToPx(16))
        }

        // 按钮组
        val buttonLayout = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER
            setPadding(0, 0, 0, dpToPx(16))
        }

        val pieChartButton = Button(this).apply {
            text = "饼图"
            setBackgroundColor(android.graphics.Color.parseColor("#4CAF50"))
            setTextColor(android.graphics.Color.WHITE)
            layoutParams = android.widget.LinearLayout.LayoutParams(
                0,
                android.widget.LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                weight = 1f
                marginEnd = dpToPx(8)
            }
            setOnClickListener {
                showPieChart()
            }
        }

        val lineChartButton = Button(this).apply {
            text = "折线图"
            setBackgroundColor(android.graphics.Color.parseColor("#2196F3"))
            setTextColor(android.graphics.Color.WHITE)
            layoutParams = android.widget.LinearLayout.LayoutParams(
                0,
                android.widget.LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                weight = 1f
                marginStart = dpToPx(8)
            }
            setOnClickListener {
                Toast.makeText(this@ChartActivity, "折线图开发中", Toast.LENGTH_SHORT).show()
            }
        }

        buttonLayout.addView(pieChartButton)
        buttonLayout.addView(lineChartButton)

        // 饼图容器
        val chartContainer = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            layoutParams = android.widget.LinearLayout.LayoutParams(
                android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                0
            ).apply { weight = 1f }
        }

        val chartTitle = android.widget.TextView(this).apply {
            text = "支出分类分布"
            textSize = 18f
            setTypeface(null, android.graphics.Typeface.BOLD)
            gravity = android.view.Gravity.CENTER
            setPadding(0, 0, 0, dpToPx(8))
        }

        pieChart = PieChart(this).apply {
            layoutParams = android.widget.LinearLayout.LayoutParams(
                android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                android.widget.LinearLayout.LayoutParams.MATCH_PARENT
            )
        }

        chartContainer.addView(chartTitle)
        chartContainer.addView(pieChart)

        // 返回按钮
        val backButton = Button(this).apply {
            text = "返回"
            setBackgroundColor(android.graphics.Color.parseColor("#9E9E9E"))
            setTextColor(android.graphics.Color.WHITE)
            setOnClickListener {
                finish()
            }
            setPadding(0, dpToPx(16), 0, 0)
        }

        // 添加所有视图
        layout.addView(title)
        layout.addView(buttonLayout)
        layout.addView(chartContainer)
        layout.addView(backButton)

        setContentView(layout)

        // 显示饼图
        showPieChart()
    }

    private fun showPieChart() {
        // 模拟数据
        val entries = ArrayList<PieEntry>()
        entries.add(PieEntry(40f, "餐饮"))
        entries.add(PieEntry(25f, "交通"))
        entries.add(PieEntry(20f, "购物"))
        entries.add(PieEntry(10f, "娱乐"))
        entries.add(PieEntry(5f, "其他"))

        val dataSet = PieDataSet(entries, "支出分类")
        dataSet.colors = ColorTemplate.MATERIAL_COLORS.toList()
        dataSet.valueTextSize = 12f
        dataSet.valueTextColor = Color.WHITE

        val pieData = PieData(dataSet)
        pieChart.data = pieData
        pieChart.description.isEnabled = false
        pieChart.setEntryLabelColor(Color.BLACK)
        pieChart.setEntryLabelTextSize(12f)
        pieChart.animateY(1000)
        pieChart.invalidate()
    }

    private fun dpToPx(dp: Int): Int {
        val density = resources.displayMetrics.density
        return (dp * density).toInt()
    }
}