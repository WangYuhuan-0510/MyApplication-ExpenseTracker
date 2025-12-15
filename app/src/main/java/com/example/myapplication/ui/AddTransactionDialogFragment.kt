package com.example.myapplication.ui

import android.app.AlertDialog
import android.app.Dialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.ArrayAdapter
import androidx.fragment.app.DialogFragment
import com.example.myapplication.R
import com.example.myapplication.databinding.DialogAddTransactionBinding

class AddTransactionDialogFragment(
    private val onTransactionAdded: (Double, String, String, String?) -> Unit
) : DialogFragment() {

    private lateinit var binding: DialogAddTransactionBinding

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        binding = DialogAddTransactionBinding.inflate(LayoutInflater.from(context))

        // 设置收入/支出切换
        binding.radioGroupType.setOnCheckedChangeListener { _, checkedId ->
            when (checkedId) {
                R.id.radio_income -> {
                    // 显示收入分类
                    setupCategorySpinner(true)
                }
                R.id.radio_expense -> {
                    // 显示支出分类
                    setupCategorySpinner(false)
                }
            }
        }

        // 默认显示支出分类
        setupCategorySpinner(false)

        // 创建对话框
        return AlertDialog.Builder(requireContext())
            .setView(binding.root)
            .setTitle("添加交易")
            .setPositiveButton("确定") { _, _ ->
                val amount = binding.editTextAmount.text.toString().toDoubleOrNull() ?: 0.0
                val category = binding.spinnerCategory.selectedItem.toString()
                val type = if (binding.radioIncome.isChecked) "收入" else "支出"
                val description = binding.editTextDescription.text.toString()

                if (amount > 0 && category.isNotEmpty()) {
                    onTransactionAdded(amount, category, type, description)
                }
            }
            .setNegativeButton("取消", null)
            .create()
    }

    private fun setupCategorySpinner(isIncome: Boolean) {
        val categories = if (isIncome) {
            arrayOf("工资", "兼职", "奖金", "理财收益", "其他收入")
        } else {
            arrayOf("餐饮", "交通", "购物", "娱乐", "学习", "医疗", "住房", "其他支出")
        }

        val adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, categories)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.spinnerCategory.adapter = adapter
    }
}