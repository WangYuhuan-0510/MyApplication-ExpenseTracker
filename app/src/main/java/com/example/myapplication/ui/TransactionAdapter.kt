package com.example.myapplication.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.myapplication.R
import com.example.myapplication.data.TransactionEntity
import java.text.SimpleDateFormat
import java.util.*

class TransactionAdapter : ListAdapter<TransactionEntity, TransactionAdapter.TransactionViewHolder>(TransactionDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TransactionViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_transaction, parent, false)
        return TransactionViewHolder(view)
    }

    override fun onBindViewHolder(holder: TransactionViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class TransactionViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val textViewCategory: TextView = itemView.findViewById(R.id.textViewCategory)
        private val textViewAmount: TextView = itemView.findViewById(R.id.textViewAmount)
        private val textViewDescription: TextView = itemView.findViewById(R.id.textViewDescription)
        private val textViewDate: TextView = itemView.findViewById(R.id.textViewDate)

        fun bind(transaction: TransactionEntity) {
            textViewCategory.text = transaction.category
            textViewAmount.text = String.format("¥%.2f", transaction.amount)
            textViewDescription.text = transaction.description ?: ""

            // 根据收入/支出设置不同颜色
            val color = if (transaction.type == "收入") {
                itemView.context.getColor(R.color.income_color)
            } else {
                itemView.context.getColor(R.color.expense_color)
            }
            textViewAmount.setTextColor(color)

            // 格式化日期
            val dateFormat = SimpleDateFormat("MM-dd HH:mm", Locale.getDefault())
            textViewDate.text = dateFormat.format(transaction.date)
        }
    }

    class TransactionDiffCallback : DiffUtil.ItemCallback<TransactionEntity>() {
        override fun areItemsTheSame(oldItem: TransactionEntity, newItem: TransactionEntity): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: TransactionEntity, newItem: TransactionEntity): Boolean {
            return oldItem == newItem
        }
    }
}