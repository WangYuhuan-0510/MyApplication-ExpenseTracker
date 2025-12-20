package com.example.myapplication.viewmodel

import android.app.Application

class FinancialApp : Application() {
    companion object {
        // 从安全存储获取，不要硬编码在代码中
        const val BAIDU_API_KEY = "Hpt8GpCOQWY0m2zHqPBlhoc9"
        const val BAIDU_SECRET_KEY = "KFwgXqnPgpvvT4oI7KKue9MvaHYN5URu"
    }
}