package com.example.mymoney.data.model

// OOP Model Giao dịch thu chi - Thuộc tính dạng Nullable ?
data class TransactionItem(
    val id: String? = null,
    val title: String? = null,
    val amount: Double? = null,
    val isExpense: Boolean? = true,
    val categoryName: String? = null,
    val walletName: String? = null,
    val dateGroup: String? = null,
    val time: String? = null,
    val date: String? = null,
    val note: String? = null,
    val timestamp: Long? = null
)
