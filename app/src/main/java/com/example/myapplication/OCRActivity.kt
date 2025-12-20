package com.example.myapplication

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.provider.Settings
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import java.io.IOException

class OCRActivity : AppCompatActivity() {

    companion object {
        private const val CAMERA_PERMISSION_REQUEST = 100
        private const val STORAGE_PERMISSION_REQUEST = 101
        private const val PICK_IMAGE_REQUEST = 1
        const val EXTRA_OCR_RESULT = "ocr_result"
    }

    private lateinit var imageViewPreview: ImageView
    private lateinit var tvStatus: TextView
    private lateinit var btnRecognize: Button
    private lateinit var progressBar: ProgressBar
    private lateinit var tvResult: TextView
    private lateinit var btnAutoFill: Button
    private lateinit var btnDemo: Button
    private lateinit var btnSelectImage: Button

    private var currentBitmap: Bitmap? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 创建布局
        val scrollView = ScrollView(this)
        val mainLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = android.view.Gravity.CENTER_HORIZONTAL
            setPadding(dpToPx(16), dpToPx(16), dpToPx(16), dpToPx(16))
        }

        // 标题
        val title = TextView(this).apply {
            text = "📸 OCR小票识别"
            textSize = 24f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setTextColor(android.graphics.Color.parseColor("#6200EE"))
            gravity = android.view.Gravity.CENTER
            setPadding(0, 0, 0, dpToPx(16))
        }

        // 状态提示
        tvStatus = TextView(this).apply {
            text = "选择小票图片进行识别"
            textSize = 14f
            gravity = android.view.Gravity.CENTER
            setPadding(0, 0, 0, dpToPx(16))
        }

        // 图片预览
        imageViewPreview = ImageView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dpToPx(200)
            ).apply {
                setMargins(0, 0, 0, dpToPx(16))
            }
            scaleType = ImageView.ScaleType.CENTER_CROP
            setBackgroundColor(android.graphics.Color.parseColor("#E0E0E0"))
            setImageResource(R.drawable.receipt_demo)
        }

        // 选择图片按钮
        btnSelectImage = Button(this).apply {
            text = "📷 选择小票图片"
            setBackgroundColor(android.graphics.Color.parseColor("#FF5722"))
            setTextColor(android.graphics.Color.WHITE)
            textSize = 16f
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(0, 0, 0, dpToPx(8))
            }
            setOnClickListener {
                checkAndRequestPermissions()
            }
        }

        // 识别按钮
        btnRecognize = Button(this).apply {
            text = "🔍 开始识别"
            setBackgroundColor(android.graphics.Color.parseColor("#2196F3"))
            setTextColor(android.graphics.Color.WHITE)
            textSize = 16f
            isEnabled = false
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(0, 0, 0, dpToPx(8))
            }
            setOnClickListener {
                currentBitmap?.let { bitmap ->
                    recognizeReceipt(bitmap)
                } ?: run {
                    Toast.makeText(this@OCRActivity, "请先选择图片", Toast.LENGTH_SHORT).show()
                }
            }
        }

        // 演示模式按钮
        btnDemo = Button(this).apply {
            text = "🎯 演示模式"
            setBackgroundColor(android.graphics.Color.parseColor("#9C27B0"))
            setTextColor(android.graphics.Color.WHITE)
            textSize = 16f
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(0, 0, 0, dpToPx(16))
            }
            setOnClickListener {
                showDemoResult()
            }
        }

        // 进度条
        progressBar = ProgressBar(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                gravity = android.view.Gravity.CENTER
                setMargins(0, 0, 0, dpToPx(16))
            }
            visibility = android.view.View.GONE
        }

        // 结果展示
        tvResult = TextView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(0, 0, 0, dpToPx(16))
            }
            textSize = 14f
            visibility = android.view.View.GONE
            setLineSpacing(dpToPx(4).toFloat(), 1f)
        }

        // 自动填充按钮
        btnAutoFill = Button(this).apply {
            text = "📝 自动记账"
            setBackgroundColor(android.graphics.Color.parseColor("#4CAF50"))
            setTextColor(android.graphics.Color.WHITE)
            textSize = 16f
            visibility = android.view.View.GONE
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(0, 0, 0, dpToPx(16))
            }
            setOnClickListener {
                autoFillExpense()
            }
        }

        // 返回按钮
        val btnBack = Button(this).apply {
            text = "返回"
            setBackgroundColor(android.graphics.Color.parseColor("#9E9E9E"))
            setTextColor(android.graphics.Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(0, dpToPx(16), 0, 0)
            }
            setOnClickListener {
                finish()
            }
        }

        // 添加视图
        mainLayout.addView(title)
        mainLayout.addView(tvStatus)
        mainLayout.addView(imageViewPreview)
        mainLayout.addView(btnSelectImage)
        mainLayout.addView(btnRecognize)
        mainLayout.addView(btnDemo)
        mainLayout.addView(progressBar)
        mainLayout.addView(tvResult)
        mainLayout.addView(btnAutoFill)
        mainLayout.addView(btnBack)

        scrollView.addView(mainLayout)
        setContentView(scrollView)
    }

    private fun checkAndRequestPermissions() {
        val requiredPermissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            arrayOf(Manifest.permission.READ_MEDIA_IMAGES)
        } else {
            arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        }

        // 检查是否已经拥有权限
        val hasAllPermissions = requiredPermissions.all { permission ->
            ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED
        }

        if (hasAllPermissions) {
            openImagePicker()
        } else {
            // 请求权限
            ActivityCompat.requestPermissions(this, requiredPermissions, STORAGE_PERMISSION_REQUEST)
        }
    }

    private fun openImagePicker() {
        try {
            val intent = Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI).apply {
                type = "image/*"
            }
            startActivityForResult(intent, PICK_IMAGE_REQUEST)
        } catch (e: Exception) {
            Toast.makeText(this, "无法打开图片选择器: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == PICK_IMAGE_REQUEST && resultCode == Activity.RESULT_OK) {
            data?.data?.let { uri ->
                try {
                    val bitmap = MediaStore.Images.Media.getBitmap(contentResolver, uri)
                    currentBitmap = bitmap
                    imageViewPreview.setImageBitmap(bitmap)
                    tvStatus.text = "图片已选择，点击识别按钮开始识别"
                    btnRecognize.isEnabled = true
                    btnRecognize.setBackgroundColor(android.graphics.Color.parseColor("#2196F3"))
                } catch (e: IOException) {
                    e.printStackTrace()
                    Toast.makeText(this, "图片加载失败: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        when (requestCode) {
            STORAGE_PERMISSION_REQUEST -> {
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    openImagePicker()
                } else {
                    // 权限被拒绝，显示解释并引导用户去设置
                    showPermissionDeniedDialog()
                }
            }
            CAMERA_PERMISSION_REQUEST -> {
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    // 这里可以打开相机
                    Toast.makeText(this, "相机权限已获取", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this, "需要相机权限才能拍照", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun showPermissionDeniedDialog() {
        AlertDialog.Builder(this)
            .setTitle("权限被拒绝")
            .setMessage("需要存储权限来选择图片。您可以在设置中手动授予权限。")
            .setPositiveButton("去设置") { _, _ ->
                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                val uri = Uri.fromParts("package", packageName, null)
                intent.data = uri
                startActivity(intent)
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun recognizeReceipt(bitmap: Bitmap) {
        progressBar.visibility = android.view.View.VISIBLE
        btnRecognize.isEnabled = false
        btnRecognize.setBackgroundColor(android.graphics.Color.parseColor("#9E9E9E"))
        tvStatus.text = "正在识别中..."

        // 模拟识别过程
        Thread {
            try {
                // 模拟网络请求延迟
                Thread.sleep(2000)

                runOnUiThread {
                    progressBar.visibility = android.view.View.GONE
                    btnRecognize.isEnabled = true
                    btnRecognize.setBackgroundColor(android.graphics.Color.parseColor("#2196F3"))
                    tvStatus.text = "识别完成"

                    // 显示识别结果
                    val mockResult = """
                        识别结果：
                        -----------------
                        商户：麦当劳
                        时间：2023-10-27 14:30
                        总金额：¥68.00
                        
                        商品明细：
                        1. 巨无霸汉堡    ¥32.00
                        2. 薯条          ¥12.00
                        3. 可乐          ¥8.00
                        4. 鸡翅          ¥16.00
                        -----------------
                        合计：¥68.00
                    """.trimIndent()

                    tvResult.text = mockResult
                    tvResult.visibility = android.view.View.VISIBLE
                    btnAutoFill.visibility = android.view.View.VISIBLE
                }
            } catch (e: InterruptedException) {
                e.printStackTrace()
                runOnUiThread {
                    progressBar.visibility = android.view.View.GONE
                    btnRecognize.isEnabled = true
                    btnRecognize.setBackgroundColor(android.graphics.Color.parseColor("#2196F3"))
                    tvStatus.text = "识别失败"
                    Toast.makeText(this, "识别过程被中断", Toast.LENGTH_SHORT).show()
                }
            }
        }.start()
    }

    private fun showDemoResult() {
        // 模拟OCR识别结果
        val demoResult = "午餐 ¥68.00 (麦当劳)"

        AlertDialog.Builder(this)
            .setTitle("OCR识别结果")
            .setMessage("识别到交易：$demoResult\n\n是否添加到记账？")
            .setPositiveButton("添加") { _, _ ->
                // 返回结果到主界面
                returnOCRResult(demoResult)
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun autoFillExpense() {
        val resultText = tvResult.text.toString()
        val amountRegex = """合计：¥(\d+\.?\d*)""".toRegex()
        val matchResult = amountRegex.find(resultText)

        matchResult?.groupValues?.getOrNull(1)?.let { amountStr ->
            val merchantRegex = """商户：(.+)""".toRegex()
            val merchantMatch = merchantRegex.find(resultText)
            val merchant = merchantMatch?.groupValues?.getOrNull(1) ?: "未知商家"

            val result = "$merchant ¥$amountStr"

            AlertDialog.Builder(this)
                .setTitle("OCR识别结果")
                .setMessage("识别到交易：$result\n\n是否添加到记账？")
                .setPositiveButton("添加") { _, _ ->
                    returnOCRResult(result)
                }
                .setNegativeButton("取消", null)
                .show()
        } ?: run {
            Toast.makeText(this, "未识别到金额信息", Toast.LENGTH_SHORT).show()
        }
    }

    private fun returnOCRResult(result: String) {
        val intent = Intent()
        intent.putExtra(EXTRA_OCR_RESULT, result)
        setResult(Activity.RESULT_OK, intent)
        finish()
    }

    private fun dpToPx(dp: Int): Int {
        val density = resources.displayMetrics.density
        return (dp * density).toInt()
    }
}