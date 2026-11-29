package com.example.mymoney.data.model

// OOP Model Báo cáo thống kê - Thuộc tính dạng Nullable ?
data class ReportSummary(
    val monthYear: String? = null,
    val totalIncome: Double? = null,
    val totalExpense: Double? = null,
    val balance: Double? = null,
    val budgetLimit: Double? = null
)

data class QuickTemplate(
    val id: String? = null,
    val title: String? = null,
    val amount: Double? = null,
    val categoryName: String? = null,
    val walletName: String? = null,
    val note: String? = null
)

data class MonthlyStat(
    val label: String? = null,
    val amountMillions: Float? = null,
    val amount: Double? = null,
    val isCurrent: Boolean? = false
)

data class DailySpendBar(
    val dayLabel: String? = null,
    val amount: Double? = null,
    val ratio: Float? = null,
    val isHighlight: Boolean? = false
)
