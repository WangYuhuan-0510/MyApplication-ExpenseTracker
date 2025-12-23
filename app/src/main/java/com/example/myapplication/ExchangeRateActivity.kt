package com.example.myapplication

import android.os.Bundle
import android.util.Log
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

class ExchangeRateActivity : AppCompatActivity() {

    companion object {
        private const val TAG = "ExchangeRateActivity"
    }

    private lateinit var resultTextView: TextView
    private lateinit var amountEditText: EditText
    private lateinit var fromCurrencySpinner: Spinner
    private lateinit var toCurrencySpinner: Spinner
    private lateinit var convertButton: Button
    private lateinit var rateStatusText: TextView  // 新增：显示汇率状态

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    private val gson = Gson()

    // 本地缓存汇率（用于离线情况）
    private val cachedRates = mutableMapOf<String, Double>()
    private var lastUpdateTime: Long = 0
    private val CACHE_DURATION = 30 * 60 * 1000L // 30分钟

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_exchange_rate)

        // 初始化视图
        initializeViews()

        // 设置下拉菜单
        setupSpinners()

        // 设置按钮点击事件
        convertButton.setOnClickListener {
            convertCurrency()
        }

        // 尝试获取一次实时汇率（可选）
        // updateRateStatus()
    }

    private fun initializeViews() {
        resultTextView = findViewById(R.id.resultTextView)
        amountEditText = findViewById(R.id.amountEditText)
        fromCurrencySpinner = findViewById(R.id.fromCurrencySpinner)
        toCurrencySpinner = findViewById(R.id.toCurrencySpinner)
        convertButton = findViewById(R.id.convertButton)
        rateStatusText = findViewById(R.id.rateStatusText) // 确保XML中有这个id
    }

    private fun setupSpinners() {
        // 货币列表
        val currencies = arrayOf("CNY", "USD", "EUR", "GBP", "JPY", "HKD", "KRW", "CAD", "AUD")

        val adapter = ArrayAdapter(this,
            android.R.layout.simple_spinner_item, currencies)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)

        fromCurrencySpinner.adapter = adapter
        toCurrencySpinner.adapter = adapter

        // 设置默认选择
        fromCurrencySpinner.setSelection(0)  // CNY
        toCurrencySpinner.setSelection(1)    // USD

        // 监听货币选择变化
        fromCurrencySpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: android.view.View?, position: Int, id: Long) {
                updateRateStatus()
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        toCurrencySpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: android.view.View?, position: Int, id: Long) {
                updateRateStatus()
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
    }

    /**
     * 更新汇率状态显示
     */
    private fun updateRateStatus() {
        val fromCurrency = fromCurrencySpinner.selectedItem.toString()
        val toCurrency = toCurrencySpinner.selectedItem.toString()

        // 检查缓存中是否有该货币对的汇率
        val cacheKey = "$fromCurrency-$toCurrency"
        if (cachedRates.containsKey(cacheKey) &&
            System.currentTimeMillis() - lastUpdateTime < CACHE_DURATION) {

            val rate = cachedRates[cacheKey] ?: 0.0
            rateStatusText.text = String.format("当前汇率: 1 %s = %.4f %s",
                fromCurrency, rate, toCurrency)
            rateStatusText.setTextColor(getColor(android.R.color.holo_green_dark))
        } else {
            // 显示准备获取实时汇率
            rateStatusText.text = "准备获取实时汇率..."
            rateStatusText.setTextColor(getColor(android.R.color.holo_orange_dark))
        }
    }

    private fun convertCurrency() {
        // 获取输入金额
        val amountText = amountEditText.text.toString()
        if (amountText.isEmpty()) {
            Toast.makeText(this, "请输入金额", Toast.LENGTH_SHORT).show()
            return
        }

        val amount = amountText.toDoubleOrNull()
        if (amount == null || amount <= 0) {
            Toast.makeText(this, "请输入有效的金额", Toast.LENGTH_SHORT).show()
            return
        }

        val fromCurrency = fromCurrencySpinner.selectedItem.toString()
        val toCurrency = toCurrencySpinner.selectedItem.toString()

        // 显示转换中状态
        rateStatusText.text = "正在获取实时汇率..."
        resultTextView.text = "计算中..."
        convertButton.isEnabled = false

        // 启动协程进行网络请求
        lifecycleScope.launch {
            try {
                // 获取实时汇率
                val rate = getRealTimeExchangeRate(fromCurrency, toCurrency)

                // 缓存汇率
                val cacheKey = "$fromCurrency-$toCurrency"
                cachedRates[cacheKey] = rate
                lastUpdateTime = System.currentTimeMillis()

                // 计算转换结果
                val result = amount * rate

                // 更新UI
                runOnUiThread {
                    // 显示汇率和结果
                    rateStatusText.text = String.format("实时汇率: 1 %s = %.4f %s",
                        fromCurrency, rate, toCurrency)
                    rateStatusText.setTextColor(getColor(android.R.color.holo_green_dark))

                    resultTextView.text = String.format("%.2f %s = %.2f %s",
                        amount, fromCurrency, result, toCurrency)

                    convertButton.isEnabled = true

                    // 显示成功提示
                    Toast.makeText(this@ExchangeRateActivity,
                        "汇率已更新", Toast.LENGTH_SHORT).show()
                }

            } catch (e: Exception) {
                Log.e(TAG, "获取汇率失败: ${e.message}", e)

                runOnUiThread {
                    // 显示错误状态
                    rateStatusText.text = "网络连接失败，使用本地数据"
                    rateStatusText.setTextColor(getColor(android.R.color.holo_red_dark))

                    // 降级方案：使用本地固定汇率
                    val localResult = calculateWithLocalRate(amount, fromCurrency, toCurrency)
                    resultTextView.text = String.format("%.2f %s = %.2f %s (本地数据)",
                        amount, fromCurrency, localResult, toCurrency)

                    convertButton.isEnabled = true

                    Toast.makeText(this@ExchangeRateActivity,
                        "使用本地汇率数据", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    /**
     * 获取实时汇率
     */
    private suspend fun getRealTimeExchangeRate(from: String, to: String): Double {
        return withContext(Dispatchers.IO) {
            // 如果是相同货币，返回1.0
            if (from == to) return@withContext 1.0

            try {
                val url = "https://api.frankfurter.app/latest?from=$from&to=$to"
                Log.d(TAG, "请求URL: $url")

                val request = Request.Builder()
                    .url(url)
                    .addHeader("Accept", "application/json")
                    .build()

                val response = client.newCall(request).execute()

                if (!response.isSuccessful) {
                    throw Exception("网络请求失败: ${response.code}")
                }

                val json = response.body?.string() ?: ""
                Log.d(TAG, "API响应: ${if (json.length > 100) json.substring(0, 100) + "..." else json}")

                if (json.isEmpty()) {
                    throw Exception("API返回空数据")
                }

                // 解析JSON
                val map = gson.fromJson(json, Map::class.java)

                // 检查错误
                val error = map["error"] as? String
                if (error != null) {
                    throw Exception("API错误: $error")
                }

                // 获取汇率
                val rates = map["rates"] as? Map<*, *>
                val rate = rates?.get(to) as? Double

                if (rate == null) {
                    throw Exception("未找到汇率数据")
                }

                Log.d(TAG, "获取到实时汇率: 1 $from = $rate $to")
                return@withContext rate

            } catch (e: Exception) {
                Log.e(TAG, "获取汇率异常: ${e.message}")
                throw e
            }
        }
    }

    /**
     * 使用本地固定汇率计算
     */
    private fun calculateWithLocalRate(amount: Double, from: String, to: String): Double {
        if (from == to) return amount

        // 扩展的本地汇率表
        val exchangeRates = mapOf(
            "CNY" to mapOf("USD" to 0.138, "EUR" to 0.128, "GBP" to 0.109, "JPY" to 15.47, "HKD" to 1.07, "KRW" to 184.5),
            "USD" to mapOf("CNY" to 7.25, "EUR" to 0.93, "GBP" to 0.81, "JPY" to 112.0, "HKD" to 7.82, "KRW" to 1335.0),
            "EUR" to mapOf("CNY" to 7.81, "USD" to 1.08, "GBP" to 0.87, "JPY" to 120.5, "HKD" to 8.45, "KRW" to 1440.0),
            "GBP" to mapOf("CNY" to 9.18, "USD" to 1.27, "EUR" to 1.15, "JPY" to 138.0, "HKD" to 9.95, "KRW" to 1650.0),
            "JPY" to mapOf("CNY" to 0.0646, "USD" to 0.00894, "EUR" to 0.0083, "GBP" to 0.00725, "HKD" to 0.0698, "KRW" to 11.92),
            "HKD" to mapOf("CNY" to 0.935, "USD" to 0.128, "EUR" to 0.118, "GBP" to 0.101, "JPY" to 14.33, "KRW" to 170.8),
            "KRW" to mapOf("CNY" to 0.00542, "USD" to 0.00075, "EUR" to 0.000694, "GBP" to 0.000606, "JPY" to 0.0839, "HKD" to 0.00586)
        )

        // 直接汇率
        val directRate = exchangeRates[from]?.get(to)
        if (directRate != null) {
            return amount * directRate
        }

        // 通过美元中转
        val toUSD = exchangeRates[from]?.get("USD")
        val fromUSD = exchangeRates["USD"]?.get(to)

        return if (toUSD != null && fromUSD != null) {
            amount * toUSD * fromUSD
        } else {
            amount  // 默认不转换
        }
    }

    /**
     * 获取货币符号
     */
    private fun getCurrencySymbol(currency: String): String {
        return when (currency) {
            "CNY", "JPY" -> "¥"
            "USD", "CAD", "AUD", "HKD" -> "$"
            "EUR" -> "€"
            "GBP" -> "£"
            "KRW" -> "₩"
            else -> currency
        }
    }
}