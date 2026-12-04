package com.example.mymoney.data.model

// OOP Model Ngân sách - Thuộc tính dạng Nullable ?
data class BudgetGoal(
    val id: String? = null,
    val categoryName: String? = null,
    val targetAmount: Double? = null,
    val usedAmount: Double? = null,
    val monthYear: String? = null,
    val monthKey: String? = null,
    val prevMonthAmount: Double? = null,
    val nextMonthTarget: Double? = null,
    val recommendationNote: String? = null
)
