package com.example.myapplication.ORC

// File: BaiduOCRService.kt
import android.content.Context
import com.google.gson.Gson
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

class BaiduOCRService(
    private val context: Context,
    private val apiKey: String,
    private val secretKey: String
) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val gson = Gson()
    private var accessToken: String? = null
    private var tokenExpireTime: Long = 0

    companion object {
        private const val ACCESS_TOKEN_URL = "https://aip.baidubce.com/oauth/2.0/token"
        private const val GENERAL_OCR_URL = "https://aip.baidubce.com/rest/2.0/ocr/v1/general_basic"
        private const val ACCURATE_OCR_URL = "https://aip.baidubce.com/rest/2.0/ocr/v1/accurate_basic"
        private const val RECEIPT_OCR_URL = "https://aip.baidubce.com/rest/2.0/ocr/v1/receipt"
    }

    /**
     * 获取Access Token
     */
    suspend fun getAccessToken(): Result<String> {
        return try {
            val url = "$ACCESS_TOKEN_URL?" +
                    "grant_type=client_credentials&" +
                    "client_id=$apiKey&" +
                    "client_secret=$secretKey"

            val request = Request.Builder()
                .url(url)
                .get()
                .build()

            val response = client.newCall(request).execute()

            if (response.isSuccessful) {
                val json = response.body?.string() ?: ""
                val tokenResponse = gson.fromJson(json, BaiduAccessTokenResponse::class.java)

                if (tokenResponse.error == null) {
                    accessToken = tokenResponse.accessToken
                    tokenExpireTime = System.currentTimeMillis() + (tokenResponse.expiresIn * 1000)
                    Result.success(tokenResponse.accessToken)
                } else {
                    Result.failure(Exception("${tokenResponse.error}: ${tokenResponse.errorDescription}"))
                }
            } else {
                Result.failure(Exception("HTTP ${response.code}: ${response.message}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * 通用文字识别
     */
    suspend fun recognizeGeneralText(imageBase64: String): Result<BaiduOCRResponse> {
        return recognizeText(GENERAL_OCR_URL, imageBase64)
    }

    /**
     * 高精度文字识别
     */
    suspend fun recognizeAccurateText(imageBase64: String): Result<BaiduOCRResponse> {
        return recognizeText(ACCURATE_OCR_URL, imageBase64)
    }

    /**
     * 小票识别（专用接口）
     */
    suspend fun recognizeReceipt(imageBase64: String): Result<BaiduOCRResponse> {
        return recognizeText(RECEIPT_OCR_URL, imageBase64)
    }

    private suspend fun recognizeText(url: String, imageBase64: String): Result<BaiduOCRResponse> {
        return try {
            // 检查并获取token
            val token = if (accessToken == null || System.currentTimeMillis() > tokenExpireTime) {
                getAccessToken().getOrNull() ?: return Result.failure(Exception("无法获取Access Token"))
            } else {
                accessToken!!
            }

            // 构建请求体
            val requestBody = FormBody.Builder()
                .add("access_token", token)
                .add("image", imageBase64)
                .add("detect_direction", "true")
                .build()

            val request = Request.Builder()
                .url(url)
                .post(requestBody)
                .addHeader("Content-Type", "application/x-www-form-urlencoded")
                .build()

            val response = client.newCall(request).execute()

            if (response.isSuccessful) {
                val json = response.body?.string() ?: ""
                val ocrResponse = gson.fromJson(json, BaiduOCRResponse::class.java)

                if (ocrResponse.errorCode == null) {
                    Result.success(ocrResponse)
                } else {
                    Result.failure(Exception("OCR识别失败: ${ocrResponse.errorMsg} (${ocrResponse.errorCode})"))
                }
            } else {
                Result.failure(Exception("HTTP ${response.code}: ${response.message}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}