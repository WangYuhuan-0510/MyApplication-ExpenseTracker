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
import android.os.Environment
import android.provider.MediaStore
import android.provider.Settings
import android.util.Base64
import android.util.Log
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.example.myapplication.ORC.BaiduOCRService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.*

class OCRActivity : AppCompatActivity() {

    companion object {
        private const val STORAGE_PERMISSION_REQUEST = 101
        private const val PICK_IMAGE_REQUEST = 1
        const val EXTRA_OCR_RESULT = "ocr_result"
        private const val DEMO_IMAGE_NAME = "receipt_demo.png"

        // 百度OCR API配置 - 请替换为您自己的API Key和Secret Key
        private const val BAIDU_API_KEY = "Hpt8GpCOQWY0m2zHqPBlhoc9"
        private const val BAIDU_SECRET_KEY = "KFwgXqnPgpvvT4oI7KKue9MvaHYN5URu"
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
    private var currentImageUri: Uri? = null
    private lateinit var baiduOCRService: BaiduOCRService

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 初始化百度OCR服务
        baiduOCRService = BaiduOCRService(this, BAIDU_API_KEY, BAIDU_SECRET_KEY)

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
            // 添加点击事件，点击图片也能选择
            setOnClickListener {
                checkAndRequestPermissions()
            }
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
                    recognizeReceiptWithBaiduOCR(bitmap)
                } ?: run {
                    Toast.makeText(this@OCRActivity, "请先选择图片", Toast.LENGTH_SHORT).show()
                }
            }
        }

        // 演示模式按钮
        btnDemo = Button(this).apply {
            text = "🎯 使用演示图片"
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
                useDemoImage()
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

        // 检查并复制演示图片到相册
        checkAndCopyDemoImage()
    }

    private fun checkAndCopyDemoImage() {
        GlobalScope.launch(Dispatchers.IO) {
            try {
                // 首先检查是否有存储权限
                if (hasStoragePermission()) {
                    copyDemoImageToGallery()
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun hasStoragePermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.READ_MEDIA_IMAGES
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
        }
    }

    private fun copyDemoImageToGallery() {
        try {
            // 从drawable读取演示图片
            val bitmap = BitmapFactory.decodeResource(resources, R.drawable.receipt_demo)

            // 保存到相册目录
            val picturesDir = Environment.getExternalStoragePublicDirectory(
                Environment.DIRECTORY_PICTURES
            )
            val appDir = File(picturesDir, "财务管家")
            if (!appDir.exists()) {
                appDir.mkdirs()
            }

            val imageFile = File(appDir, DEMO_IMAGE_NAME)

            // 如果文件已存在，则不重复复制
            if (!imageFile.exists()) {
                val outputStream = FileOutputStream(imageFile)
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, outputStream)
                outputStream.flush()
                outputStream.close()

                // 通知系统扫描新文件
                MediaStore.Images.Media.insertImage(
                    contentResolver,
                    imageFile.absolutePath,
                    imageFile.name,
                    "财务管家演示小票"
                )

                runOnUiThread {
                    Toast.makeText(
                        this,
                        "演示图片已保存到相册的'财务管家'文件夹",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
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
                putExtra(Intent.EXTRA_LOCAL_ONLY, true) // 只允许选择本地图片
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
                currentImageUri = uri
                try {
                    val bitmap = MediaStore.Images.Media.getBitmap(contentResolver, uri)
                    currentBitmap = bitmap
                    imageViewPreview.setImageBitmap(bitmap)
                    tvStatus.text = "图片已选择，点击识别按钮开始识别"
                    btnRecognize.isEnabled = true
                    btnRecognize.setBackgroundColor(android.graphics.Color.parseColor("#2196F3"))

                    // 显示图片路径信息
                    displayImageInfo(uri)
                } catch (e: IOException) {
                    e.printStackTrace()
                    Toast.makeText(this, "图片加载失败: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun displayImageInfo(uri: Uri) {
        try {
            val projection = arrayOf(MediaStore.Images.Media.DISPLAY_NAME)
            val cursor = contentResolver.query(uri, projection, null, null, null)
            cursor?.use {
                if (it.moveToFirst()) {
                    val nameIndex = it.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
                    val displayName = it.getString(nameIndex)

                    // 检查是否是演示图片
                    if (displayName.contains("receipt_demo", ignoreCase = true)) {
                        tvStatus.text = "已选择演示图片，点击识别按钮开始识别"
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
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

    private fun useDemoImage() {
        try {
            // 从drawable加载演示图片
            val bitmap = BitmapFactory.decodeResource(resources, R.drawable.receipt_demo)
            currentBitmap = bitmap
            imageViewPreview.setImageBitmap(bitmap)

            tvStatus.text = "已加载演示小票图片，点击识别按钮开始识别"
            btnRecognize.isEnabled = true
            btnRecognize.setBackgroundColor(android.graphics.Color.parseColor("#2196F3"))

            Toast.makeText(this, "已加载演示图片，点击'开始识别'进行识别", Toast.LENGTH_SHORT).show()

        } catch (e: Exception) {
            Toast.makeText(this, "加载演示图片失败: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    // 使用百度OCR识别小票
    private fun recognizeReceiptWithBaiduOCR(bitmap: Bitmap) {
        progressBar.visibility = android.view.View.VISIBLE
        btnRecognize.isEnabled = false
        btnRecognize.setBackgroundColor(android.graphics.Color.parseColor("#9E9E9E"))
        tvStatus.text = "正在识别中..."

        // 压缩图片以减少传输大小
        val compressedBitmap = compressBitmap(bitmap, 800, 800)

        GlobalScope.launch(Dispatchers.IO) {
            try {
                // 将Bitmap转换为Base64
                val imageBase64 = bitmapToBase64(compressedBitmap)

                // 使用百度OCR进行识别
                val result = baiduOCRService.recognizeReceipt(imageBase64)

                withContext(Dispatchers.Main) {
                    progressBar.visibility = android.view.View.GONE
                    btnRecognize.isEnabled = true
                    btnRecognize.setBackgroundColor(android.graphics.Color.parseColor("#2196F3"))

                    when {
                        result.isSuccess -> {
                            val ocrResponse = result.getOrNull()
                            if (ocrResponse != null && ocrResponse.errorCode == null) {
                                tvStatus.text = "识别完成"
                                displayOCRResult(ocrResponse)
                            } else {
                                tvStatus.text = "识别失败"
                                Toast.makeText(
                                    this@OCRActivity,
                                    "OCR识别失败: ${ocrResponse?.errorMsg ?: "未知错误"}",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                        result.isFailure -> {
                            tvStatus.text = "识别失败"
                            Toast.makeText(
                                this@OCRActivity,
                                "识别失败: ${result.exceptionOrNull()?.message}",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    progressBar.visibility = android.view.View.GONE
                    btnRecognize.isEnabled = true
                    btnRecognize.setBackgroundColor(android.graphics.Color.parseColor("#2196F3"))
                    tvStatus.text = "识别失败"
                    Toast.makeText(this@OCRActivity, "识别过程出错: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun displayOCRResult(ocrResponse: com.example.myapplication.ORC.BaiduOCRResponse) {
        // 将所有识别的文字拼接起来
        val textResult = StringBuilder()
        textResult.append("识别结果：\n")
        textResult.append("-------------------------\n")

        ocrResponse.wordsResult.forEachIndexed { index, wordResult ->
            textResult.append("${index + 1}. ${wordResult.words}\n")
        }
        textResult.append("-------------------------\n")
        textResult.append("共识别到 ${ocrResponse.wordsResultNum} 条记录")

        tvResult.text = textResult.toString()
        tvResult.visibility = android.view.View.VISIBLE
        btnAutoFill.visibility = android.view.View.VISIBLE

        // 保存OCR结果供后续处理
        saveOCRResult(ocrResponse)
    }

    private fun saveOCRResult(ocrResponse: com.example.myapplication.ORC.BaiduOCRResponse) {
        // 这里可以保存到数据库或共享首选项，但暂时只显示在界面上
        Log.d("OCR", "OCR识别结果保存完成，共${ocrResponse.wordsResultNum}条记录")
    }

    private fun autoFillExpense() {
        val resultText = tvResult.text.toString()

        // 从OCR结果中提取关键信息
        val merchant = extractMerchant(resultText)
        val amount = extractAmount(resultText)
        val date = extractDate(resultText)
        val description = extractDescription(resultText)

        if (amount.isNotEmpty()) {
            val result = if (merchant.isNotEmpty()) {
                "$merchant ¥$amount"
            } else {
                "小票消费 ¥$amount"
            }

            AlertDialog.Builder(this)
                .setTitle("OCR识别结果")
                .setMessage("识别到交易：\n\n商家：${if (merchant.isNotEmpty()) merchant else "未识别"}\n金额：¥$amount\n时间：${if (date.isNotEmpty()) date else "未识别"}\n\n是否添加到记账？")
                .setPositiveButton("添加") { _, _ ->
                    returnOCRResult("$merchant ¥$amount")
                }
                .setNegativeButton("取消", null)
                .show()
        } else {
            Toast.makeText(this, "未识别到金额信息", Toast.LENGTH_SHORT).show()
        }
    }

    private fun extractMerchant(text: String): String {
        // 常见的商家关键词
        val merchantKeywords = listOf(
            "麦当劳", "肯德基", "星巴克", "必胜客", "超市", "商场", "便利店",
            "餐厅", "饭店", "酒店", "咖啡", "奶茶", "火锅", "烧烤"
        )

        for (line in text.split("\n")) {
            for (keyword in merchantKeywords) {
                if (line.contains(keyword)) {
                    return keyword
                }
            }
        }

        return ""
    }

    private fun extractAmount(text: String): String {
        // 方法1：直接查找"总计:"后面的数字
        val totalRegex = """总计[:：]\s*(\d+(?:\.\d{1,2})?)""".toRegex()
        val totalMatch = totalRegex.find(text)
        if (totalMatch != null) {
            return totalMatch.groupValues[1]
        }

        // 方法2：查找"应收:"后面的数字（备用）
        val receivableRegex = """应收[:：]\s*(\d+(?:\.\d{1,2})?)""".toRegex()
        val receivableMatch = receivableRegex.find(text)
        if (receivableMatch != null) {
            return receivableMatch.groupValues[1]
        }

        // 方法3：查找"实收:"后面的数字（备用）
        val receivedRegex = """实收[:：]\s*(\d+(?:\.\d{1,2})?)""".toRegex()
        val receivedMatch = receivedRegex.find(text)
        if (receivedMatch != null) {
            return receivedMatch.groupValues[1]
        }

        // 方法4：查找所有数字，取最大值（备用方案）
        val amountRegex = """(\d+(?:\.\d{1,2})?)""".toRegex()
        val amounts = mutableListOf<Double>()

        for (match in amountRegex.findAll(text)) {
            try {
                val amount = match.value.toDouble()
                amounts.add(amount)
            } catch (e: Exception) {
                // 跳过转换错误
            }
        }

        // 过滤掉可能是日期、编号等的数字（如2025, 0607等）
        val filteredAmounts = amounts.filter {
            it < 10000 && it > 0.01 // 假设金额不会超过10000且大于0.01
        }

        return if (filteredAmounts.isNotEmpty()) {
            // 通常总金额是最大的
            filteredAmounts.max().toString()
        } else {
            ""
        }
    }

    private fun extractDate(text: String): String {
        // 匹配日期格式
        val dateRegex = """(\d{4}[-/]\d{1,2}[-/]\d{1,2})""".toRegex()
        val match = dateRegex.find(text)
        return match?.value ?: ""
    }

    private fun extractDescription(text: String): String {
        // 提取第一行非标题的文字作为描述
        val lines = text.split("\n")
        for (line in lines) {
            if (line.isNotEmpty() &&
                !line.contains("识别结果") &&
                !line.contains("---") &&
                line.length > 2) {
                return line
            }
        }
        return "小票消费"
    }

    private fun bitmapToBase64(bitmap: Bitmap): String {
        val byteArrayOutputStream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 80, byteArrayOutputStream)
        val byteArray = byteArrayOutputStream.toByteArray()
        return Base64.encodeToString(byteArray, Base64.DEFAULT)
    }

    private fun compressBitmap(bitmap: Bitmap, maxWidth: Int, maxHeight: Int): Bitmap {
        var width = bitmap.width
        var height = bitmap.height

        if (width <= maxWidth && height <= maxHeight) {
            return bitmap
        }

        val ratio = if (width > height) {
            maxWidth.toFloat() / width
        } else {
            maxHeight.toFloat() / height
        }

        width = (width * ratio).toInt()
        height = (height * ratio).toInt()

        return Bitmap.createScaledBitmap(bitmap, width, height, true)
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