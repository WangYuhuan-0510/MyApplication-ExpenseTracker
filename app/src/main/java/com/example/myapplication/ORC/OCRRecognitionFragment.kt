package com.example.myapplication.ORC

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
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.example.myapplication.R
import com.example.myapplication.databinding.FragmentOcrRecognitionBinding
import java.io.IOException

class OCRRecognitionFragment : Fragment() {

    // 使用 View Binding
    private var _binding: FragmentOcrRecognitionBinding? = null
    private val binding get() = _binding!!

    // 存储当前选择的图片
    private var currentBitmap: Bitmap? = null

    // 权限请求相关
    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val allGranted = permissions.entries.all { it.value }
        if (allGranted) {
            openImagePicker()
        } else {
            Toast.makeText(
                requireContext(),
                "需要存储权限来选择图片",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    // 图片选择结果回调
    private val pickImageLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            result.data?.data?.let { uri ->
                try {
                    val bitmap = MediaStore.Images.Media.getBitmap(
                        requireContext().contentResolver,
                        uri
                    )
                    currentBitmap = bitmap
                    displaySelectedImage(bitmap)

                    binding.tvStatus.text = "图片已选择，点击识别按钮开始识别"
                    binding.btnRecognize.isEnabled = true
                } catch (e: IOException) {
                    e.printStackTrace()
                    Toast.makeText(requireContext(), "图片加载失败", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentOcrRecognitionBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        initViews()
        setupClickListeners()
    }

    private fun initViews() {
        // 初始化状态
        binding.tvStatus.text = "选择小票图片进行识别"
        binding.btnRecognize.isEnabled = false
        binding.progressBar.visibility = View.GONE
        binding.tvRecognitionResult.visibility = View.GONE
        binding.btnAutoFill.visibility = View.GONE
    }

    private fun setupClickListeners() {
        // 选择图片按钮
        binding.btnSelectImage.setOnClickListener {
            checkAndRequestPermissions()
        }

        // 开始识别按钮
        binding.btnRecognize.setOnClickListener {
            currentBitmap?.let { bitmap ->
                recognizeReceipt(bitmap)
            } ?: run {
                Toast.makeText(requireContext(), "请先选择图片", Toast.LENGTH_SHORT).show()
            }
        }

        // 演示模式按钮
//        binding.btnDemoMode.setOnClickListener {
//            loadDemoImage()
//        }

        // 示例1按钮
        binding.btnExample1.setOnClickListener {
            loadExampleImage(R.drawable.receipt_demo)
        }

        // 示例2按钮 - 如果没有第二个示例图片，也使用同一个
        binding.btnExample2.setOnClickListener {
            loadExampleImage(R.drawable.receipt_demo)
        }

        // 自动填充按钮
        binding.btnAutoFill.setOnClickListener {
            autoFillExpense()
        }
    }

    private fun checkAndRequestPermissions() {
        val requiredPermissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            arrayOf(
                Manifest.permission.READ_MEDIA_IMAGES
            )
        } else {
            arrayOf(
                Manifest.permission.READ_EXTERNAL_STORAGE
            )
        }

        // 检查是否已经拥有权限
        val hasAllPermissions = requiredPermissions.all { permission ->
            ContextCompat.checkSelfPermission(
                requireContext(),
                permission
            ) == PackageManager.PERMISSION_GRANTED
        }

        if (hasAllPermissions) {
            openImagePicker()
        } else {
            // 请求权限
            requestPermissionLauncher.launch(requiredPermissions)
        }
    }

    private fun openImagePicker() {
        val intent = Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI).apply {
            type = "image/*"
        }
        pickImageLauncher.launch(intent)
    }

    private fun loadDemoImage() {
        try {
            // 使用你的 receipt_demo.png
            val bitmap = BitmapFactory.decodeResource(resources, R.drawable.receipt_demo)
            currentBitmap = bitmap
            displaySelectedImage(bitmap)

            binding.tvStatus.text = "已选择演示图片，点击识别按钮开始识别"
            binding.btnRecognize.isEnabled = true
        } catch (e: Exception) {
            Toast.makeText(requireContext(), "演示图片加载失败", Toast.LENGTH_SHORT).show()
        }
    }

    private fun loadExampleImage(resourceId: Int) {
        try {
            val bitmap = BitmapFactory.decodeResource(resources, resourceId)
            currentBitmap = bitmap
            displaySelectedImage(bitmap)

            binding.tvStatus.text = "已选择示例图片，点击识别按钮开始识别"
            binding.btnRecognize.isEnabled = true
        } catch (e: Exception) {
            Toast.makeText(requireContext(), "加载示例图片失败", Toast.LENGTH_SHORT).show()
        }
    }

    private fun displaySelectedImage(bitmap: Bitmap) {
        binding.ivReceiptPreview.setImageBitmap(bitmap)
    }

    private fun recognizeReceipt(bitmap: Bitmap) {
        // 显示进度条
        showLoading(true)

        // 模拟OCR识别过程
        Thread {
            try {
                // 模拟网络请求延迟
                Thread.sleep(2000)

                requireActivity().runOnUiThread {
                    // 隐藏进度条
                    showLoading(false)

                    // 显示识别结果（这里使用模拟数据）
                    val mockResult = """
                        识别结果：
                        -----------------
                        商户：XX超市
                        时间：2023-10-27 14:30
                        总金额：¥156.80
                        
                        商品明细：
                        1. 矿泉水    ¥2.50
                        2. 面包      ¥8.00
                        3. 牛奶      ¥12.50
                        4. 水果      ¥25.80
                        5. 零食      ¥108.00
                        -----------------
                        合计：¥156.80
                    """.trimIndent()

                    displayRecognitionResult(mockResult)
                }
            } catch (e: InterruptedException) {
                e.printStackTrace()
                requireActivity().runOnUiThread {
                    showLoading(false)
                    Toast.makeText(requireContext(), "识别过程被中断", Toast.LENGTH_SHORT).show()
                }
            }
        }.start()
    }

    private fun showLoading(show: Boolean) {
        binding.progressBar.visibility = if (show) View.VISIBLE else View.GONE
        binding.btnRecognize.isEnabled = !show
        binding.tvStatus.text = if (show) "正在识别中..." else "识别完成"
    }

    private fun displayRecognitionResult(result: String) {
        binding.tvRecognitionResult.text = result
        binding.tvRecognitionResult.visibility = View.VISIBLE
        binding.btnAutoFill.visibility = View.VISIBLE
    }

    private fun autoFillExpense() {
        // 这里实现自动填充记账的逻辑
        Toast.makeText(requireContext(), "自动填充功能待实现", Toast.LENGTH_SHORT).show()

        // 示例：解析金额
        val resultText = binding.tvRecognitionResult.text.toString()
        val amountRegex = """合计：¥(\d+\.?\d*)""".toRegex()
        val matchResult = amountRegex.find(resultText)

        matchResult?.groupValues?.getOrNull(1)?.let { amountStr ->
            Toast.makeText(requireContext(), "检测到金额：¥$amountStr", Toast.LENGTH_LONG).show()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        fun newInstance(): OCRRecognitionFragment {
            return OCRRecognitionFragment()
        }
    }
}