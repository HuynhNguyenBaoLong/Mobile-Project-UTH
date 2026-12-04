package com.example.mymoney.data.model

// Các OOP Model phụ cho Mẫu nhanh, Biểu đồ & Thông báo - Thuộc tính dạng Nullable ?
data class QuickTemplate(
    val id: String? = null,
    val title: String? = null,
    val amount: Double? = null,
    val categoryName: String? = null,
    val walletName: String? = null,
    val note: String? = null,
    val iconName: String? = null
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

data class AppNotification(
    val id: String? = null,
    val title: String? = null,
    val message: String? = null,
    val timestamp: Long? = null,
    val isRead: Boolean? = false,
    val type: String? = null
)
