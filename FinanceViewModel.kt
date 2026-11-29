package com.example.mymoney.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.example.mymoney.data.model.BudgetGoal
import com.example.mymoney.data.model.CategoryItem
import com.example.mymoney.data.model.DailySpendBar
import com.example.mymoney.data.model.MonthlyStat
import com.example.mymoney.data.model.QuickTemplate
import com.example.mymoney.data.model.TransactionItem
import com.example.mymoney.data.model.WalletAccount
import com.example.mymoney.data.repository.TransactionRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class FinanceViewModel(
    val repository: TransactionRepository = TransactionRepository()
) : ViewModel() {

    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var skeletonJob: Job? = null

    // Trạng thái Skeleton loading khi tải hoặc làm mới dữ liệu
    var isLoading by mutableStateOf(true)
        private set

    // Trạng thái bộ lọc giao dịch (Màn hình 3)
    var searchQuery by mutableStateOf("")
        private set
    var selectedPeriod by mutableStateOf("Tháng này")
        private set
    var selectedCategoryFilter by mutableStateOf("Tất cả")
        private set

    // Trạng thái Ngân sách & Cài đặt (Màn hình 5, 6, 8, 9)
    var selectedMonth by mutableStateOf("Tháng 11/2025")
        private set
    var dailyReminderEnabled by mutableStateOf(true)
        private set
    var alertAt80Percent by mutableStateOf(true)
        private set
    var autoApplyNextMonth by mutableStateOf(true)
        private set

    // Trạng thái các màn hình con / overlay toàn màn hình (Màn 4, 7, 8, 9, 10)
    var showAddTransactionSheet by mutableStateOf(false)
        private set
    var showPrintPreviewScreen by mutableStateOf(false)
        private set
    var showReportsScreen by mutableStateOf(false)
        private set
    var showNextMonthPlanScreen by mutableStateOf(false)
        private set
    var showLogoutScreen by mutableStateOf(false)
        private set

    // Thông báo ngắn (Snackbar / Banner feedback)
    var feedbackMessage by mutableStateOf<String?>(null)
        private set

    init {
        triggerSkeleton(450L)
    }

    fun triggerSkeleton(durationMs: Long = 450L) {
        skeletonJob?.cancel()
        isLoading = true
        skeletonJob = scope.launch {
            delay(durationMs)
            isLoading = false
        }
    }

    fun updateSearchQuery(query: String) {
        searchQuery = query
    }

    fun updateSelectedPeriod(period: String) {
        selectedPeriod = period
    }

    fun updateSelectedCategoryFilter(category: String) {
        selectedCategoryFilter = category
    }

    fun toggleDailyReminder(enabled: Boolean) {
        dailyReminderEnabled = enabled
    }

    fun toggleAlertAt80Percent(enabled: Boolean) {
        alertAt80Percent = enabled
    }

    fun toggleAutoApplyNextMonth(enabled: Boolean) {
        autoApplyNextMonth = enabled
    }

    fun cycleSelectedMonth(forward: Boolean) {
        val months = listOf("Tháng 9/2025", "Tháng 10/2025", "Tháng 11/2025")
        val idx = months.indexOf(selectedMonth).takeIf { it != -1 } ?: 2
        val nextIdx = if (forward) (idx + 1).coerceAtMost(months.lastIndex) else (idx - 1).coerceAtLeast(0)
        selectedMonth = months[nextIdx]
    }

    // Điều hướng các màn hình chức năng
    fun openAddTransaction() {
        showAddTransactionSheet = true
    }

    fun closeAddTransaction() {
        showAddTransactionSheet = false
    }

    fun openReports() {
        showReportsScreen = true
    }

    fun closeReports() {
        showReportsScreen = false
    }

    fun openPrintPreview() {
        showPrintPreviewScreen = true
    }

    fun closePrintPreview() {
        showPrintPreviewScreen = false
    }

    fun openNextMonthPlan() {
        showNextMonthPlanScreen = true
    }

    fun closeNextMonthPlan() {
        showNextMonthPlanScreen = false
    }

    fun openLogoutConfirm() {
        showLogoutScreen = true
    }

    fun closeLogoutConfirm() {
        showLogoutScreen = false
    }

    fun closeAllOverlays() {
        showAddTransactionSheet = false
        showPrintPreviewScreen = false
        showReportsScreen = false
        showNextMonthPlanScreen = false
        showLogoutScreen = false
    }

    fun consumeFeedback() {
        feedbackMessage = null
    }

    fun showFeedback(message: String) {
        feedbackMessage = message
    }

    // Nghiệp vụ Giao dịch
    fun addTransaction(
        title: String,
        amount: Double,
        isExpense: Boolean,
        category: String,
        walletName: String,
        note: String,
        dateGroup: String = "Hôm nay, 13/11"
    ) {
        repository.addTransaction(
            title = title,
            amount = amount,
            isExpense = isExpense,
            category = category,
            walletName = walletName,
            note = note,
            dateGroup = dateGroup
        )
        showAddTransactionSheet = false
        feedbackMessage = if (isExpense) "Đã lưu khoản chi mới" else "Đã lưu khoản thu mới"
    }

    fun deleteTransaction(id: String?) {
        repository.deleteTransaction(id)
        feedbackMessage = "Đã xóa giao dịch"
    }

    fun updateWalletBalance(walletId: String?, newBalance: Double) {
        repository.updateWalletBalance(walletId, newBalance)
        feedbackMessage = "Đã cập nhật số dư ví"
    }

    fun addWallet(name: String, subtitle: String, balance: Double) {
        repository.addWallet(name, subtitle, balance)
        feedbackMessage = "Đã thêm ví $name"
    }

    fun addCategory(name: String, isExpense: Boolean) {
        repository.addCategory(name, isExpense)
        feedbackMessage = "Đã thêm danh mục $name"
    }

    fun updateCurrentMonthBudget(categoryName: String, newTarget: Double) {
        repository.updateCurrentMonthTarget(categoryName, newTarget)
        feedbackMessage = "Đã cập nhật hạn mức $categoryName"
    }

    fun addQuickTemplate(title: String, amount: Double, category: String, wallet: String) {
        repository.addQuickTemplate(title, amount, category, wallet)
        feedbackMessage = "Đã thêm mẫu nhanh $title"
    }

    // Nghiệp vụ Kế hoạch tháng sau
    fun updateNextMonthBudget(categoryName: String, newTarget: Double) {
        repository.updateNextMonthTarget(categoryName, newTarget)
    }

    fun resetNextMonthPlan() {
        repository.resetNextMonthPlan()
        feedbackMessage = "Đã đặt lại kế hoạch tháng 12 về mức đề xuất"
    }

    fun saveNextMonthPlan() {
        if (autoApplyNextMonth) {
            repository.applyNextMonthPlanToBudgetTargets()
        }
        showNextMonthPlanScreen = false
        feedbackMessage = "Đã lưu kế hoạch ngân sách tháng 12/2025"
    }

    // Getters cho UI
    val transactions: List<TransactionItem> get() = repository.transactions
    val wallets: List<WalletAccount> get() = repository.wallets
    val categories: List<CategoryItem> get() = repository.categories
    val quickTemplates: List<QuickTemplate> get() = repository.quickTemplates
    val budgetGoals: List<BudgetGoal> get() = repository.budgetGoals

    fun getFilteredTransactions(): List<TransactionItem> {
        return repository.transactions.filter { item ->
            val matchesSearch = searchQuery.isBlank() ||
                (item.title?.contains(searchQuery, ignoreCase = true) == true) ||
                (item.categoryName?.contains(searchQuery, ignoreCase = true) == true) ||
                (item.walletName?.contains(searchQuery, ignoreCase = true) == true)
            val matchesCategory = selectedCategoryFilter == "Tất cả" || item.categoryName == selectedCategoryFilter
            val matchesPeriod = when (selectedPeriod) {
                "Tháng trước" -> item.dateGroup?.contains("10/2025") == true
                else -> true
            }
            matchesSearch && matchesCategory && matchesPeriod
        }
    }

    fun getTotalBalance(): Double = repository.getTotalBalance()
    fun getTotalIncome(): Double = repository.getTotalIncome()
    fun getTotalExpense(): Double = repository.getTotalExpense()
    fun getTodayExpense(): Double = repository.getTodayExpense()
    fun getTotalMonthlyBudget(): Double = repository.getTotalMonthlyBudget()
    fun getTotalNextMonthBudget(): Double = repository.getTotalNextMonthBudget()
    fun getWeeklySpendBars(): List<DailySpendBar> = repository.getWeeklySpendBars()
    fun getSevenDayTotal(): Double = repository.getSevenDayTotal()
    fun getThreeMonthComparison(): List<MonthlyStat> = repository.getThreeMonthComparison()

    override fun onCleared() {
        super.onCleared()
        scope.cancel()
    }
}
