package com.example.myapplication.ORC

// File: BaiduOCRModels.kt
import com.google.gson.annotations.SerializedName

// Access Token请求响应
data class BaiduAccessTokenResponse(
    @SerializedName("access_token")
    val accessToken: String,

    @SerializedName("expires_in")
    val expiresIn: Long,

    @SerializedName("error")
    val error: String? = null,

    @SerializedName("error_description")
    val errorDescription: String? = null
)

// OCR识别请求
data class BaiduOCRRequest(
    @SerializedName("image")
    val image: String, // Base64编码的图片

    @SerializedName("language_type")
    val languageType: String = "CHN_ENG",

    @SerializedName("detect_direction")
    val detectDirection: Boolean = true,

    @SerializedName("paragraph")
    val paragraph: Boolean = false,

    @SerializedName("probability")
    val probability: Boolean = false
)

// OCR识别响应
data class BaiduOCRResponse(
    @SerializedName("log_id")
    val logId: Long,

    @SerializedName("words_result")
    val wordsResult: List<WordResult>,

    @SerializedName("words_result_num")
    val wordsResultNum: Int,

    @SerializedName("error_code")
    val errorCode: Int? = null,

    @SerializedName("error_msg")
    val errorMsg: String? = null
)

data class WordResult(
    @SerializedName("words")
    val words: String
)

// 高精度版请求
data class BaiduAccurateOCRRequest(
    @SerializedName("image")
    val image: String,

    @SerializedName("detect_direction")
    val detectDirection: Boolean = true,

    @SerializedName("paragraph")
    val paragraph: Boolean = false,

    @SerializedName("probability")
    val probability: Boolean = false
)