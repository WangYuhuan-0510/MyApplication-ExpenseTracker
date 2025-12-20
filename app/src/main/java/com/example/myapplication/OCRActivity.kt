package com.example.myapplication

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class OCRActivity : AppCompatActivity() {

    companion object {
        private const val CAMERA_PERMISSION_REQUEST = 100
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        
        // 创建布局
        val layout = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            gravity = android.view.Gravity.CENTER
            setPadding(dpToPx(32), dpToPx(32), dpToPx(32), dpToPx(32))
        }

        // 标题
        val title = android.widget.TextView(this).apply {
            text = "📸 OCR小票识别"
            textSize = 24f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setTextColor(android.graphics.Color.parseColor("#6200EE"))
            gravity = android.view.Gravity.CENTER
            setPadding(0, 0, 0, dpToPx(32))
        }

        // 说明文字
        val description = android.widget.TextView(this).apply {
            text = "拍摄小票照片，自动识别金额和商家信息"
            textSize = 16f
            gravity = android.view.Gravity.CENTER
            setPadding(0, 0, 0, dpToPx(48))
        }

        // 拍照按钮
        val cameraButton = Button(this).apply {
            text = "📷 拍照识别"
            setBackgroundColor(android.graphics.Color.parseColor("#FF5722"))
            setTextColor(android.graphics.Color.WHITE)
            textSize = 18f
            setPadding(dpToPx(32), dpToPx(16), dpToPx(32), dpToPx(16))
            setOnClickListener {
                requestCameraPermission()
            }
        }

        // 模拟识别按钮（用于演示）
        val demoButton = Button(this).apply {
            text = "🎯 演示模式"
            setBackgroundColor(android.graphics.Color.parseColor("#9C27B0"))
            setTextColor(android.graphics.Color.WHITE)
            textSize = 16f
            setPadding(dpToPx(32), dpToPx(12), dpToPx(32), dpToPx(12))
            setOnClickListener {
                showDemoResult()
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
            setPadding(0, dpToPx(48), 0, 0)
        }

        layout.addView(title)
        layout.addView(description)
        layout.addView(cameraButton)
        layout.addView(demoButton)
        layout.addView(backButton)

        setContentView(layout)
    }

    private fun requestCameraPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
            != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.CAMERA),
                CAMERA_PERMISSION_REQUEST
            )
        } else {
            openCamera()
        }
    }

    private fun openCamera() {
        Toast.makeText(this, "相机功能开发中，请使用演示模式", Toast.LENGTH_SHORT).show()
    }

    private fun showDemoResult() {
        // 模拟OCR识别结果
        Toast.makeText(this, "模拟识别：午餐 ¥68.00 (麦当劳)", Toast.LENGTH_LONG).show()

        // 这里可以添加将识别结果返回给主界面的逻辑
        val result = "午餐 ¥68.00 (麦当劳)"

        // 创建对话框显示识别结果
        android.app.AlertDialog.Builder(this)
            .setTitle("OCR识别结果")
            .setMessage("识别到交易：$result\n\n是否添加到记账？")
            .setPositiveButton("添加") { _, _ ->
                // 返回结果到主界面
                val intent = android.content.Intent()
                intent.putExtra("ocr_result", result)
                setResult(RESULT_OK, intent)
                finish()
            }
            .setNegativeButton("取消", null)
            .show()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == CAMERA_PERMISSION_REQUEST) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                openCamera()
            } else {
                Toast.makeText(this, "需要相机权限才能拍照", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun dpToPx(dp: Int): Int {
        val density = resources.displayMetrics.density
        return (dp * density).toInt()
    }
}