package com.example.myapplication.data

import com.google.gson.annotations.SerializedName

// API响应模型
data class ExchangeRateResponse(
    @SerializedName("base")
    val base: String,

    @SerializedName("rates")
    val rates: Map<String, Double>,

    @SerializedName("date")
    val date: String,

    @SerializedName("error")  // 错误信息
    val error: String? = null
)
