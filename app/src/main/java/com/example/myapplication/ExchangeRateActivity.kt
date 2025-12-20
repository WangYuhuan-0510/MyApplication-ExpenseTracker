package com.example.myapplication

import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity

class ExchangeRateActivity : AppCompatActivity() {

    // 声明 resultTextView 变量
    private lateinit var resultTextView: TextView

    // 如果还有其他视图，也可以在这里声明
    private lateinit var amountEditText: EditText
    private lateinit var fromCurrencySpinner: Spinner
    private lateinit var toCurrencySpinner: Spinner
    private lateinit var convertButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_exchange_rate)

        // 初始化所有视图
        initializeViews()

        // 设置下拉菜单
        setupSpinners()

        // 设置按钮点击事件
        convertButton.setOnClickListener {
            convertCurrency()
        }
    }

    private fun initializeViews() {
        // 初始化所有视图
        resultTextView = findViewById(R.id.resultTextView)
        amountEditText = findViewById(R.id.amountEditText)
        fromCurrencySpinner = findViewById(R.id.fromCurrencySpinner)
        toCurrencySpinner = findViewById(R.id.toCurrencySpinner)
        convertButton = findViewById(R.id.convertButton)
    }

    private fun setupSpinners() {
        // 货币列表
        val currencies = arrayOf("CNY", "USD", "EUR", "GBP", "JPY")

        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, currencies)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)

        fromCurrencySpinner.adapter = adapter
        toCurrencySpinner.adapter = adapter

        // 设置默认选择
        fromCurrencySpinner.setSelection(0)  // 默认选择 CNY
        toCurrencySpinner.setSelection(1)    // 默认选择 USD
    }

    private fun convertCurrency() {
        try {
            // 获取输入金额
            val amountText = amountEditText.text.toString()
            if (amountText.isEmpty()) {
                Toast.makeText(this, "请输入金额", Toast.LENGTH_SHORT).show()
                return
            }

            val amount = amountText.toDouble()

            // 获取选择的货币
            val fromCurrency = fromCurrencySpinner.selectedItem.toString()
            val toCurrency = toCurrencySpinner.selectedItem.toString()

            // 货币转换逻辑
            val result = calculateExchange(amount, fromCurrency, toCurrency)

            // 显示结果 - 这就是第215行应该的代码
            resultTextView.text = String.format("%.2f %s = %.2f %s",
                amount, fromCurrency, result, toCurrency)

        } catch (e: NumberFormatException) {
            Toast.makeText(this, "请输入有效的金额", Toast.LENGTH_SHORT).show()
        }
    }

    private fun calculateExchange(amount: Double, fromCurrency: String, toCurrency: String): Double {
        // 汇率数据（示例汇率，实际应用应该从API获取）
        val exchangeRates = mapOf(
            "CNY" to mapOf("USD" to 0.14, "EUR" to 0.13, "GBP" to 0.11, "JPY" to 15.5),
            "USD" to mapOf("CNY" to 7.2, "EUR" to 0.92, "GBP" to 0.79, "JPY" to 110.0),
            "EUR" to mapOf("CNY" to 7.8, "USD" to 1.09, "GBP" to 0.86, "JPY" to 120.0),
            "GBP" to mapOf("CNY" to 9.1, "USD" to 1.27, "EUR" to 1.16, "JPY" to 140.0),
            "JPY" to mapOf("CNY" to 0.064, "USD" to 0.0091, "EUR" to 0.0083, "GBP" to 0.0071)
        )

        // 如果是相同货币，直接返回
        if (fromCurrency == toCurrency) {
            return amount
        }

        // 获取汇率并计算
        val rate = exchangeRates[fromCurrency]?.get(toCurrency)
        return if (rate != null) {
            amount * rate
        } else {
            // 如果没有直接汇率，通过美元中转计算
            val toUSD = exchangeRates[fromCurrency]?.get("USD")
            val fromUSD = exchangeRates["USD"]?.get(toCurrency)

            if (toUSD != null && fromUSD != null) {
                amount * toUSD * fromUSD
            } else {
                amount  // 默认不转换
            }
        }
    }
}