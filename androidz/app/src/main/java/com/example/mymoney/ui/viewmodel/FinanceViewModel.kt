package com.example.mymoney.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.example.mymoney.data.local.LocalFinanceStore
import com.example.mymoney.data.model.AppNotification
import com.example.mymoney.data.model.BudgetGoal
import com.example.mymoney.data.model.CategoryItem
import com.example.mymoney.data.model.DailySpendBar
import com.example.mymoney.data.model.MonthlyStat
import com.example.mymoney.data.model.QuickTemplate
import com.example.mymoney.data.model.TransactionItem
import com.example.mymoney.data.model.WalletAccount
import com.example.mymoney.data.repository.TransactionRepository
import com.example.mymoney.util.DateTimeUtils
import com.example.mymoney.util.VcnFeedbackManager
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.time.Duration.Companion.milliseconds

class FinanceViewModel @JvmOverloads constructor(
    private val repository: TransactionRepository = TransactionRepository(),
    private val mainDispatcher: CoroutineDispatcher = Dispatchers.Main,
    runInitialSkeleton: Boolean = true
) : ViewModel() {

    private val scopeDelegate = lazy { CoroutineScope(mainDispatcher + SupervisorJob()) }
    private val scope: CoroutineScope by scopeDelegate
    private var skeletonJob: Job? = null
    private var loadedUid: String? = null

    var isLoading by mutableStateOf(true)
        private set

    // Bộ lọc & sắp xếp giao dịch (Màn hình 3)
    var searchQuery by mutableStateOf("")
        private set
    var selectedPeriod by mutableStateOf("Tháng này")
        private set
    var selectedCategoryFilter by mutableStateOf("Tất cả")
        private set
    var selectedTypeFilter by mutableStateOf("Tất cả") // "Tất cả", "Chi tiêu", "Thu nhập"
        private set
    var selectedWalletFilter by mutableStateOf("Tất cả")
        private set
    var sortOrder by mutableStateOf("Mới nhất") // "Mới nhất", "Số tiền giảm dần", "Số tiền tăng dần"
        private set
    var customStartMillis by mutableStateOf<Long?>(null)
        private set
    var customEndMillis by mutableStateOf<Long?>(null)
        private set

    // Tháng đang xem (yyyy-MM)
    var selectedMonthKey by mutableStateOf(DateTimeUtils.currentMonthKey())
        private set

    val selectedMonth: String
        get() = DateTimeUtils.formatMonthTitle(selectedMonthKey)

    val nextMonthKey: String
        get() = DateTimeUtils.offsetMonthKey(DateTimeUtils.currentMonthKey(), 1)

    val nextMonthLabel: String
        get() = DateTimeUtils.formatMonthTitle(nextMonthKey)

    fun nextMonthKeyFor(monthKey: String): String = DateTimeUtils.offsetMonthKey(monthKey, 1)

    // Các setting đồng bộ qua repository
    val dailyReminderEnabled: Boolean get() = repository.dailyReminderEnabled
    val reminderHour: Int get() = repository.reminderHour
    val reminderMinute: Int get() = repository.reminderMinute
    val alertAt80Percent: Boolean get() = repository.alertAt80Percent
    val autoApplyNextMonth: Boolean get() = repository.autoApplyNextMonth
    val currencyCode: String get() = repository.currencyCode
    val darkModeEnabled: Boolean get() = repository.darkModeEnabled
    val dailyLimit: Double get() = repository.dailyLimit
    val userAvatarData: String? get() = repository.userAvatarData
    val hasPendingCloudSync: Boolean get() = repository.hasPendingCloudSync
    val lastSyncedAtMillis: Long get() = repository.lastSyncedAtMillis

    fun attachLocalStore(store: LocalFinanceStore) {
        repository.attachLocalStore(store)
    }

    // Overlay toàn màn hình
    var showAddTransactionSheet by mutableStateOf(false)
        private set
    var editingTransaction by mutableStateOf<TransactionItem?>(null)
        private set
    var showPrintPreviewScreen by mutableStateOf(false)
        private set
    var showReportsScreen by mutableStateOf(false)
        private set
    var showNextMonthPlanScreen by mutableStateOf(false)
        private set
    var showLogoutScreen by mutableStateOf(false)
        private set

    var feedbackMessage by mutableStateOf<String?>(null)
        private set

    init {
        if (runInitialSkeleton) {
            triggerSkeleton(450L)
        } else {
            isLoading = false
        }
    }

    fun loadForUser(
        uid: String?,
        forceReload: Boolean = false,
        migrateOfflineGuest: Boolean = false
    ) {
        if (!forceReload && loadedUid == uid && uid != null) return
        loadedUid = uid
        skeletonJob?.cancel()
        isLoading = true
        repository.attachUser(uid, migrateOfflineGuest = migrateOfflineGuest) {
            isLoading = false
        }
    }

    fun detachForSignOut() {
        loadedUid = null
        skeletonJob?.cancel()
        isLoading = false
        closeAllOverlays()
        resetAdvancedFilters()
        searchQuery = ""
        selectedMonthKey = DateTimeUtils.currentMonthKey()
        repository.detachUser()
    }

    fun syncPendingToCloud(showFeedbackOnResult: Boolean = false) {
        repository.syncPendingToCloud { ok ->
            if (showFeedbackOnResult) {
                feedbackMessage = if (ok) {
                    "Đã đồng bộ dữ liệu ngoại tuyến lên Firebase"
                } else {
                    "Chưa có kết nối mạng, dữ liệu vẫn an toàn trên máy"
                }
            }
        }
    }

    fun refreshFromCloud() {
        val uid = loadedUid
        if (!uid.isNullOrBlank()) {
            if (repository.hasPendingCloudSync) {
                repository.syncPendingToCloud {
                    loadForUser(uid, forceReload = true)
                }
            } else {
                loadForUser(uid, forceReload = true)
            }
        } else {
            triggerSkeleton(350L)
        }
    }

    fun triggerSkeleton(durationMs: Long = 450L) {
        skeletonJob?.cancel()
        isLoading = true
        skeletonJob = scope.launch {
            delay(durationMs.milliseconds)
            isLoading = false
        }
    }

    // ---------------- Bộ lọc giao dịch ----------------

    fun updateSearchQuery(query: String) {
        searchQuery = query
    }

    fun updateSelectedPeriod(period: String) {
        selectedPeriod = period
    }

    fun updateCustomDateRange(startMillis: Long?, endMillis: Long?) {
        customStartMillis = startMillis
        customEndMillis = endMillis
        if (startMillis != null && endMillis != null) {
            selectedPeriod = "Tùy chỉnh"
        }
    }

    fun updateSelectedCategoryFilter(category: String) {
        selectedCategoryFilter = category
    }

    fun updateAdvancedFilters(type: String, wallet: String, sort: String) {
        selectedTypeFilter = type
        selectedWalletFilter = wallet
        sortOrder = sort
    }

    fun resetOnlyAdvancedFilters() {
        selectedTypeFilter = "Tất cả"
        selectedWalletFilter = "Tất cả"
        sortOrder = "Mới nhất"
    }

    fun resetAdvancedFilters() {
        resetOnlyAdvancedFilters()
        selectedCategoryFilter = "Tất cả"
        selectedPeriod = "Tháng này"
        customStartMillis = null
        customEndMillis = null
    }

    // ---------------- Cài đặt ----------------

    fun toggleDailyReminder(enabled: Boolean) {
        repository.updateReminderSettings(enabled = enabled)
    }

    fun updateReminderTime(hour: Int, minute: Int) {
        repository.updateReminderSettings(enabled = true, hour = hour, minute = minute)
        feedbackMessage = String.format(Locale.US, "Đã đặt nhắc nhở hằng ngày lúc %02d:%02d", hour, minute)
    }

    fun toggleAlertAt80Percent(enabled: Boolean) {
        repository.updateAlertAt80Percent(enabled)
    }

    fun toggleAutoApplyNextMonth(enabled: Boolean) {
        repository.updateAutoApplyNextMonth(enabled)
    }

    fun updateCurrencyCode(code: String) {
        repository.updateCurrencyCode(code)
        feedbackMessage = "Đã lưu cài đặt đơn vị tiền tệ ($code)"
    }

    fun updateDarkMode(enabled: Boolean) {
        repository.updateDarkMode(enabled)
        feedbackMessage = if (enabled) "Đã chuyển sang Giao diện Tối" else "Đã chuyển sang Giao diện Sáng"
    }

    fun updateDailyLimit(newLimit: Double) {
        repository.updateDailyLimit(newLimit)
        feedbackMessage = "Đã cập nhật hạn mức chi tiêu hằng ngày"
    }

    fun updateUserAvatar(avatarData: String?) {
        repository.updateUserAvatar(avatarData)
        if (avatarData.isNullOrBlank()) {
            VcnFeedbackManager.playDelete()
            feedbackMessage = "Đã xóa ảnh đại diện"
        } else {
            VcnFeedbackManager.playSuccess()
            feedbackMessage = "Đã cập nhật ảnh đại diện mới"
        }
    }

    fun transferBetweenWallets(fromWalletId: String?, toWalletId: String?, amount: Double, note: String): String? {
        val error = repository.transferBetweenWallets(fromWalletId, toWalletId, amount, note)
        if (error == null) {
            VcnFeedbackManager.playSuccess()
            feedbackMessage = "Đã chuyển tiền giữa các ví thành công"
        }
        return error
    }

    fun clearAllUserData(silent: Boolean = false) {
        repository.clearAllUserData()
        if (!silent) {
            VcnFeedbackManager.playDelete()
            feedbackMessage = "Đã dọn sạch toàn bộ giao dịch và đặt lại số dư ví về 0"
        }
    }

    fun loadDemoSampleData() {
        selectedWalletFilter = "Tất cả"
        selectedCategoryFilter = "Tất cả"
        repository.loadDemoSampleData()
        feedbackMessage = "Đã nạp dữ liệu mẫu để trải nghiệm"
    }

    fun cycleSelectedMonth(forward: Boolean) {
        selectedMonthKey = DateTimeUtils.offsetMonthKey(selectedMonthKey, if (forward) 1 else -1)
    }

    fun selectMonthKey(monthKey: String) {
        selectedMonthKey = monthKey
    }

    fun getSelectableMonthKeys(): List<String> {
        val current = DateTimeUtils.currentMonthKey()
        return (-5..1).map { offset -> DateTimeUtils.offsetMonthKey(current, offset) }.reversed()
    }

    // ---------------- Điều hướng Overlay ----------------

    fun openAddTransaction() {
        editingTransaction = null
        showAddTransactionSheet = true
    }

    fun openEditTransaction(item: TransactionItem) {
        editingTransaction = item
        showAddTransactionSheet = true
    }

    fun closeAddTransaction() {
        editingTransaction = null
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
        editingTransaction = null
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

    // ---------------- Nghiệp vụ Giao dịch ----------------

    fun saveTransaction(
        title: String,
        amount: Double,
        isExpense: Boolean,
        category: String,
        walletName: String,
        note: String,
        timestampMillis: Long
    ) {
        val editingId = editingTransaction?.id
        val warning = if (!editingId.isNullOrBlank()) {
            repository.updateTransaction(
                id = editingId,
                title = title,
                amount = amount,
                isExpense = isExpense,
                category = category,
                walletName = walletName,
                note = note,
                timestampMillis = timestampMillis
            )
        } else {
            repository.addTransaction(
                title = title,
                amount = amount,
                isExpense = isExpense,
                category = category,
                walletName = walletName,
                note = note,
                timestampMillis = timestampMillis
            )
        }
        editingTransaction = null
        showAddTransactionSheet = false
        feedbackMessage = when {
            warning != null -> warning
            !editingId.isNullOrBlank() -> "Đã cập nhật giao dịch"
            isExpense -> "Đã lưu khoản chi mới"
            else -> "Đã lưu khoản thu mới"
        }
    }

    fun deleteTransaction(id: String?) {
        repository.deleteTransaction(id)
        VcnFeedbackManager.playDelete()
        feedbackMessage = "Đã xóa giao dịch"
    }

    // ---------------- Ví & Danh mục ----------------

    fun updateWalletBalance(walletId: String?, newBalance: Double) {
        repository.updateWalletBalance(walletId, newBalance)
        feedbackMessage = "Đã cập nhật số dư ví"
    }

    fun renameWallet(
        walletId: String?,
        newName: String,
        newSubtitle: String,
        newIconName: String? = null
    ): Boolean {
        val oldName = repository.wallets.firstOrNull { it.id == walletId }?.name
        val err = repository.renameWallet(walletId, newName, newSubtitle, newIconName)
        if (err != null) {
            feedbackMessage = err
            return false
        }
        val cleanNew = newName.trim()
        if (!oldName.isNullOrBlank() && selectedWalletFilter == oldName) {
            selectedWalletFilter = cleanNew
        }
        feedbackMessage = "Đã cập nhật thông tin ví"
        return true
    }

    fun deleteWallet(walletId: String?) {
        val oldName = repository.wallets.firstOrNull { it.id == walletId }?.name
        val err = repository.deleteWallet(walletId)
        if (err == null) {
            if (!oldName.isNullOrBlank() && selectedWalletFilter == oldName) {
                selectedWalletFilter = "Tất cả"
            }
            VcnFeedbackManager.playDelete()
            feedbackMessage = "Đã xóa ví"
        } else {
            feedbackMessage = err
        }
    }

    fun addWallet(
        name: String,
        subtitle: String,
        balance: Double,
        iconName: String = "Wallet"
    ): Boolean {
        val err = repository.addWallet(name, subtitle, balance, iconName)
        if (err != null) {
            feedbackMessage = err
            return false
        }
        feedbackMessage = "Đã thêm ví ${name.trim()}"
        return true
    }

    fun addCategory(
        name: String,
        isExpense: Boolean,
        iconName: String = "MoreHoriz"
    ): Boolean {
        val err = repository.addCategory(name, isExpense, iconName)
        if (err != null) {
            feedbackMessage = err
            return false
        }
        feedbackMessage = "Đã thêm danh mục ${name.trim()}"
        return true
    }

    fun renameCategory(
        categoryId: String?,
        newName: String,
        newIconName: String? = null
    ): Boolean {
        val oldName = repository.categories.firstOrNull { it.id == categoryId }?.name
        val err = repository.renameCategory(categoryId, newName, newIconName)
        if (err != null) {
            feedbackMessage = err
            return false
        }
        val cleanNew = newName.trim()
        if (!oldName.isNullOrBlank() && selectedCategoryFilter == oldName) {
            selectedCategoryFilter = cleanNew
        }
        feedbackMessage = "Đã cập nhật danh mục"
        return true
    }

    fun deleteCategory(categoryId: String?) {
        val oldName = repository.categories.firstOrNull { it.id == categoryId }?.name
        val err = repository.deleteCategory(categoryId)
        if (err == null) {
            if (!oldName.isNullOrBlank() && selectedCategoryFilter == oldName) {
                selectedCategoryFilter = "Tất cả"
            }
            VcnFeedbackManager.playDelete()
            feedbackMessage = "Đã xóa danh mục"
        } else {
            feedbackMessage = err
        }
    }

    // ---------------- Mẫu nhanh & Thông báo ----------------

    fun addQuickTemplate(
        title: String,
        amount: Double,
        category: String,
        wallet: String,
        iconName: String? = null
    ) {
        repository.addQuickTemplate(title, amount, category, wallet, iconName)
        feedbackMessage = "Đã thêm mẫu nhanh $title"
    }

    fun updateQuickTemplate(
        id: String,
        title: String,
        amount: Double,
        category: String,
        wallet: String,
        iconName: String? = null
    ) {
        repository.updateQuickTemplate(id, title, amount, category, wallet, iconName)
        feedbackMessage = "Đã cập nhật mẫu nhanh $title"
    }

    fun deleteQuickTemplate(id: String) {
        repository.deleteQuickTemplate(id)
        feedbackMessage = "Đã xóa mẫu nhanh"
    }

    fun markAllNotificationsRead() {
        repository.markAllNotificationsRead()
    }

    fun clearAllNotifications() {
        repository.clearAllNotifications()
        feedbackMessage = "Đã xóa tất cả thông báo"
    }

    fun unreadNotificationCount(): Int = repository.unreadNotificationCount()

    // ---------------- Ngân sách & Kế hoạch tháng sau ----------------

    fun updateCurrentMonthBudget(categoryName: String, newTarget: Double) {
        repository.updateBudgetTarget(selectedMonthKey, categoryName, newTarget)
        feedbackMessage = "Đã cập nhật hạn mức $categoryName"
    }

    fun updateNextMonthBudget(categoryName: String, newTarget: Double) {
        repository.updateBudgetTarget(nextMonthKey, categoryName, newTarget)
    }

    fun resetNextMonthPlan() {
        repository.resetNextMonthPlan(nextMonthKey)
        feedbackMessage = "Đã đặt lại kế hoạch ${DateTimeUtils.shortMonthLabel(nextMonthKey)} về mức đề xuất"
    }

    fun saveNextMonthPlan() {
        repository.saveNextMonthPlan(nextMonthKey)
        showNextMonthPlanScreen = false
        feedbackMessage = "Đã lưu kế hoạch ngân sách $nextMonthLabel"
    }

    // ---------------- Getters cho UI ----------------

    val transactions: List<TransactionItem> get() = repository.transactions
    val wallets: List<WalletAccount> get() = repository.wallets
    val categories: List<CategoryItem> get() = repository.categories
    val quickTemplates: List<QuickTemplate> get() = repository.quickTemplates
    val notifications: List<AppNotification> get() = repository.notifications

    val budgetGoals: List<BudgetGoal>
        get() = repository.getBudgetsForMonth(selectedMonthKey)

    val nextMonthBudgetGoals: List<BudgetGoal>
        get() = repository.getBudgetsForMonth(nextMonthKey)

    fun getBudgetsForMonth(monthKey: String): List<BudgetGoal> =
        repository.getBudgetsForMonth(monthKey)

    fun getFilteredTransactions(): List<TransactionItem> {
        val curMonthKey = DateTimeUtils.currentMonthKey()
        val prevMonthKey = DateTimeUtils.offsetMonthKey(curMonthKey, -1)

        val filtered = repository.transactions.filter { item ->
            val ts = item.timestamp ?: 0L
            val matchesSearch = searchQuery.isBlank() ||
                (item.title?.contains(searchQuery, ignoreCase = true) == true) ||
                (item.categoryName?.contains(searchQuery, ignoreCase = true) == true) ||
                (item.walletName?.contains(searchQuery, ignoreCase = true) == true) ||
                (item.note?.contains(searchQuery, ignoreCase = true) == true)
            val matchesCategory = selectedCategoryFilter == "Tất cả" || item.categoryName == selectedCategoryFilter
            val matchesType = when (selectedTypeFilter) {
                "Chi tiêu" -> item.isExpense == true
                "Thu nhập" -> item.isExpense == false
                else -> true
            }
            val matchesWallet = selectedWalletFilter == "Tất cả" || item.walletName == selectedWalletFilter
            val matchesPeriod = when (selectedPeriod) {
                "Tháng này" -> DateTimeUtils.monthKeyFromMillis(ts) == curMonthKey
                "Tháng trước" -> DateTimeUtils.monthKeyFromMillis(ts) == prevMonthKey
                "Tùy chỉnh" -> {
                    val start = customStartMillis
                    val end = customEndMillis ?: start
                    if (start != null && end != null) {
                        val startOfDay = DateTimeUtils.utcDateMillisToLocalStartOfDay(start)
                        val endOfDay = DateTimeUtils.utcDateMillisToLocalEndOfDay(end)
                        ts in startOfDay..endOfDay
                    } else true
                }
                else -> true
            }
            matchesSearch && matchesCategory && matchesType && matchesWallet && matchesPeriod
        }

        return when (sortOrder) {
            "Số tiền giảm dần" -> filtered.sortedByDescending { it.amount ?: 0.0 }
            "Số tiền tăng dần" -> filtered.sortedBy { it.amount ?: 0.0 }
            else -> filtered.sortedByDescending { it.timestamp ?: 0L }
        }
    }

    fun getTotalBalance(): Double = repository.getTotalBalance()
    fun getTotalIncome(): Double = repository.getTotalIncome(DateTimeUtils.currentMonthKey())
    fun getTotalExpense(): Double = repository.getTotalExpense(DateTimeUtils.currentMonthKey())
    fun getSelectedMonthIncome(): Double = repository.getTotalIncome(selectedMonthKey)
    fun getSelectedMonthExpense(): Double = repository.getTotalExpense(selectedMonthKey)
    fun getPrevSelectedMonthExpense(): Double =
        repository.getTotalExpense(DateTimeUtils.offsetMonthKey(selectedMonthKey, -1))
    fun getTodayExpense(): Double = repository.getTodayExpense()
    fun getTotalMonthlyBudget(): Double = repository.getTotalMonthlyBudget(selectedMonthKey)
    fun getTotalMonthlyBudgetFor(monthKey: String): Double = repository.getTotalMonthlyBudget(monthKey)
    fun getTotalNextMonthBudget(): Double = repository.getTotalMonthlyBudget(nextMonthKey)
    fun getWeeklySpendBars(): List<DailySpendBar> = repository.getWeeklySpendBars()
    fun getSevenDayTotal(): Double = repository.getSevenDayTotal()
    fun getThreeMonthComparison(): List<MonthlyStat> = repository.getThreeMonthComparison(selectedMonthKey)
    fun generateInsights(): List<String> = repository.generateInsights(selectedMonthKey)

    override fun onCleared() {
        super.onCleared()
        if (scopeDelegate.isInitialized()) {
            scope.cancel()
        }
    }
}
