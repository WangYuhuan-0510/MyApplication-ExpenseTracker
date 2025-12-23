// File: ExchangeRateService.kt
package com.example.myapplication.service

import android.content.Context
import com.example.myapplication.data.ApiResult
import com.example.myapplication.data.ExchangeRateResponse
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException

class ExchangeRateService(private val context: Context) {

    private val client = OkHttpClient.Builder().build()
    private val gson = Gson()

    companion object {
        private const val BASE_URL = "https://api.frankfurter.app"

        // 支持的货币列表（精简版）
        val SUPPORTED_CURRENCIES = listOf(
            "CNY", "USD", "EUR", "GBP", "JPY", "AUD", "CAD", "CHF", "HKD", "KRW"
        )
    }

    // 获取最新汇率
    suspend fun getLatestRates(base: String = "USD"): ApiResult<ExchangeRateResponse> {
        return withContext(Dispatchers.IO) {
            try {
                val url = "$BASE_URL/latest?base=$base"
                val request = Request.Builder()
                    .url(url)
                    .addHeader("Accept", "application/json")
                    .build()

                client.newCall(request).execute().use { response ->
                    if (response.isSuccessful) {
                        val json = response.body?.string() ?: ""
                        val rateResponse = gson.fromJson(json, ExchangeRateResponse::class.java)

                        if (rateResponse.error != null) {
                            ApiResult.Error("API错误: ${rateResponse.error}")
                        } else {
                            ApiResult.Success(rateResponse)
                        }
                    } else {
                        ApiResult.Error("网络请求失败: ${response.code}")
                    }
                }
            } catch (e: IOException) {
                ApiResult.Error("网络连接错误: ${e.message}")
            } catch (e: Exception) {
                ApiResult.Error("未知错误: ${e.message}")
            }
        }
    }

    // 获取特定货币对汇率
    suspend fun getExchangeRate(from: String, to: String): ApiResult<Double> {
        return withContext(Dispatchers.IO) {
            try {
                if (from == to) {
                    return@withContext ApiResult.Success(1.0)
                }

                val url = "$BASE_URL/latest?from=$from&to=$to"
                val request = Request.Builder()
                    .url(url)
                    .addHeader("Accept", "application/json")
                    .build()

                client.newCall(request).execute().use { response ->
                    if (response.isSuccessful) {
                        val json = response.body?.string() ?: ""
                        val rateResponse = gson.fromJson(json, ExchangeRateResponse::class.java)

                        if (rateResponse.error != null) {
                            ApiResult.Error("API错误: ${rateResponse.error}")
                        } else {
                            val rate = rateResponse.rates[to]
                            if (rate != null) {
                                ApiResult.Success(rate)
                            } else {
                                ApiResult.Error("未找到汇率数据")
                            }
                        }
                    } else {
                        ApiResult.Error("网络请求失败: ${response.code}")
                    }
                }
            } catch (e: IOException) {
                ApiResult.Error("网络连接错误: ${e.message}")
            } catch (e: Exception) {
                ApiResult.Error("未知错误: ${e.message}")
            }
        }
    }
}