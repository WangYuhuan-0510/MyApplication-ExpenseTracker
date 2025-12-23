// MyApplication.kt
package com.example.myapplication

import android.app.Application
import com.example.myapplication.data.AppDatabase

class MyApplication : Application() {
    val database: AppDatabase by lazy { AppDatabase.getDatabase(this) }
}