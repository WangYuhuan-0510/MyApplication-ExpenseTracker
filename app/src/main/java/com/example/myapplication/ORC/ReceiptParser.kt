package com.example.myapplication.ORC

// File: ReceiptParser.kt
import java.text.SimpleDateFormat
import java.util.*
import java.util.regex.Pattern

object ReceiptParser {

    data class ParsedReceipt(
        val merchant: String = "",
        val totalAmount: Double = 0.0,
        val date: Date? = null,
        val items: List<ReceiptItem> = emptyList(),
        val rawText: String = ""
    )

    data class ReceiptItem(
        val name: String,
        val quantity: Double,
        val price: Double
    )

    /**
     * 解析OCR识别结果
     */
    fun parseOCRResult(words: List<String>): ParsedReceipt {
        val rawText = words.joinToString("\n")

        return ParsedReceipt(
            merchant = extractMerchant(words),
            totalAmount = extractTotalAmount(words),
            date = extractDate(words),
            items = extractItems(words),
            rawText = rawText
        )
    }

    /**
     * 提取商家名称
     */
    private fun extractMerchant(words: List<String>): String {
        // 策略1：通常商家名称在前几行
        val candidates = words.take(5)

        // 策略2：查找包含常见商家关键词
        val merchantKeywords = listOf("超市", "商场", "餐厅", "饭店", "酒店", "专卖店", "有限公司")

        for (word in candidates) {
            // 排除明显不是商家名称的行
            if (word.contains("时间|日期|电话|地址|单价|数量|金额|总计|合计|应收|实收".toRegex())) {
                continue
            }

            // 检查是否包含商家关键词
            if (merchantKeywords.any { word.contains(it) }) {
                return word.trim()
            }

            // 如果行较短且不包含数字，可能是商家名称
            if (word.length in 2..20 && !word.contains("\\d".toRegex())) {
                return word.trim()
            }
        }

        // 如果没有找到，返回第一行
        return candidates.firstOrNull()?.trim() ?: ""
    }

    /**
     * 提取总金额
     */
    private fun extractTotalAmount(words: List<String>): Double {
        val patterns = listOf(
            "(总计|合计|总计金额|应收|实收|金额)[:：\\s]*[¥￥]?\\s*(\\d+\\.?\\d*)",
            "[¥￥]\\s*(\\d+\\.?\\d*)\\s*(?:元)?(?:总计|合计)?",
            "\\b(?:total|amount)[:：\\s]*[¥￥]?\\s*(\\d+\\.?\\d*)",
            "(\\d+\\.?\\d*)\\s*(?:元)?\\s*(?:总计|合计|实收)"
        )

        for (pattern in patterns) {
            for (word in words) {
                val matcher = Pattern.compile(pattern).matcher(word)
                if (matcher.find()) {
                    val amountStr = matcher.group(matcher.groupCount()) ?: continue
                    try {
                        return amountStr.toDouble()
                    } catch (e: NumberFormatException) {
                        continue
                    }
                }
            }
        }

        // 备用策略：查找最大的数字
        var maxAmount = 0.0
        val numberPattern = Pattern.compile("\\d+\\.?\\d*")

        for (word in words) {
            val matcher = numberPattern.matcher(word)
            while (matcher.find()) {
                try {
                    val amount = matcher.group().toDouble()
                    if (amount in 1.0..10000.0 && amount > maxAmount) {
                        maxAmount = amount
                    }
                } catch (e: NumberFormatException) {
                    // 忽略
                }
            }
        }

        return maxAmount
    }

    /**
     * 提取日期
     */
    private fun extractDate(words: List<String>): Date? {
        val datePatterns = listOf(
            "\\d{4}[-/年]\\d{1,2}[-/月]\\d{1,2}[日]?",
            "\\d{1,2}[-/月]\\d{1,2}[-/日]\\d{4}",
            "\\d{1,2}[-/月]\\d{1,2}[-/日]",
            "\\d{4}\\.\\d{1,2}\\.\\d{1,2}",
            "\\d{1,2}/\\d{1,2}/\\d{2,4}"
        )

        val timePatterns = listOf(
            "\\d{1,2}:\\d{2}:\\d{2}",
            "\\d{1,2}:\\d{2}"
        )

        for (pattern in datePatterns) {
            for (word in words) {
                val matcher = Pattern.compile(pattern).matcher(word)
                if (matcher.find()) {
                    val dateStr = matcher.group()
                    try {
                        // 尝试多种日期格式
                        val formats = listOf(
                            "yyyy-MM-dd",
                            "yyyy/MM/dd",
                            "yyyy年MM月dd日",
                            "MM-dd-yyyy",
                            "MM/dd/yyyy",
                            "yyyy.MM.dd"
                        )

                        for (format in formats) {
                            try {
                                return SimpleDateFormat(format, Locale.getDefault()).parse(dateStr)
                            } catch (e: Exception) {
                                continue
                            }
                        }
                    } catch (e: Exception) {
                        continue
                    }
                }
            }
        }

        return null
    }

    /**
     * 提取商品明细（简化版）
     */
    private fun extractItems(words: List<String>): List<ReceiptItem> {
        val items = mutableListOf<ReceiptItem>()
        val itemPattern = Pattern.compile("(.+?)\\s+(\\d+\\.?\\d*)\\s*[xX*]?\\s*(\\d+\\.?\\d*)")
        val simpleItemPattern = Pattern.compile("(.+?)\\s+[¥￥]?(\\d+\\.?\\d*)")

        for (word in words) {
            // 跳过明显不是商品的行
            if (word.contains("小计|总计|合计|收款|支付|找零|会员".toRegex())) {
                continue
            }

            // 尝试匹配 "商品名 数量 x 单价" 格式
            val matcher = itemPattern.matcher(word)
            if (matcher.find() && matcher.groupCount() == 3) {
                try {
                    val name = matcher.group(1).trim()
                    val quantity = matcher.group(2).toDouble()
                    val price = matcher.group(3).toDouble()

                    items.add(ReceiptItem(name, quantity, price))
                    continue
                } catch (e: NumberFormatException) {
                    // 继续尝试其他模式
                }
            }

            // 尝试匹配 "商品名 金额" 格式
            val simpleMatcher = simpleItemPattern.matcher(word)
            if (simpleMatcher.find() && simpleMatcher.groupCount() == 2) {
                try {
                    val name = simpleMatcher.group(1).trim()
                    val price = simpleMatcher.group(2).toDouble()

                    // 默认数量为1
                    items.add(ReceiptItem(name, 1.0, price))
                } catch (e: NumberFormatException) {
                    // 忽略
                }
            }
        }

        return items
    }
}