package com.example.mymoney.data.repository

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import com.example.mymoney.data.local.LocalFinanceStore
import com.example.mymoney.data.model.AppNotification
import com.example.mymoney.data.model.BudgetGoal
import com.example.mymoney.data.model.CategoryItem
import com.example.mymoney.data.model.DailySpendBar
import com.example.mymoney.data.model.MonthlyStat
import com.example.mymoney.data.model.QuickTemplate
import com.example.mymoney.data.model.TransactionItem
import com.example.mymoney.data.model.WalletAccount
import com.example.mymoney.data.remote.FirestoreDataSource
import com.example.mymoney.data.remote.LoadedUserData
import com.example.mymoney.ui.components.CategoryUiHelper
import com.example.mymoney.util.DateTimeUtils
import java.util.Calendar
import java.util.Locale
import java.util.UUID
import kotlin.math.abs

// Repository OOP quản lý Giao dịch, Ví, Danh mục, Ngân sách theo tháng, lưu trữ SQLite/SharedPreferences ngoại tuyến & đồng bộ Firestore
class TransactionRepository(
    private val remote: FirestoreDataSource = FirestoreDataSource(),
    private var localStore: LocalFinanceStore? = null
) {

    companion object {
        const val LOCAL_OFFLINE_GUEST_UID = "local_offline_guest"
        const val DAILY_LIMIT = 500000.0
        const val MIN_BUDGET_TARGET = 10000.0

        private fun nextId(prefix: String): String =
            "${prefix}_${UUID.randomUUID().toString().replace("-", "").take(12)}"

        private val DEFAULT_BUDGET_TARGETS = mapOf(
            "Ăn uống" to 2400000.0,
            "Mua sắm" to 1500000.0,
            "Hóa đơn" to 1200000.0,
            "Di chuyển" to 1000000.0,
            "Khác" to 900000.0
        )

        private val DEFAULT_NOTES = mapOf(
            "Ăn uống" to "Hạn chế đặt đồ ăn ngoài, ưu tiên nấu ăn tại nhà",
            "Mua sắm" to "Lập danh sách trước khi mua, tránh mua sắm ngẫu hứng",
            "Hóa đơn" to "Giữ nguyên định mức hóa đơn cố định",
            "Di chuyển" to "Theo dõi chi phí đi lại hằng ngày",
            "Khác" to "Kiểm soát các khoản chi vặt phát sinh"
        )

        private fun monthKeyFromMillis(millis: Long): String = DateTimeUtils.monthKeyFromMillis(millis)
        private fun currentMonthKey(): String = DateTimeUtils.currentMonthKey()
        private fun offsetMonthKey(monthKey: String, offset: Int): String = DateTimeUtils.offsetMonthKey(monthKey, offset)
        private fun formatMonthTitle(monthKey: String): String = DateTimeUtils.formatMonthTitle(monthKey)
        private fun shortMonthLabel(monthKey: String): String = DateTimeUtils.shortMonthLabel(monthKey)
        private fun formatDateGroup(millis: Long): String = DateTimeUtils.formatDateGroup(millis)
        private fun formatDisplayDate(millis: Long): String = DateTimeUtils.formatDisplayDate(millis)
        private fun formatTime(millis: Long): String = DateTimeUtils.formatTime(millis)
        private fun isSameDay(c1: Calendar, c2: Calendar): Boolean = DateTimeUtils.isSameDay(c1, c2)
        private fun isToday(millis: Long): Boolean = DateTimeUtils.isToday(millis)
        private fun dayOfWeekShort(cal: Calendar): String = DateTimeUtils.dayOfWeekShort(cal)

        private fun daysAgoAt(daysAgo: Int, hour: Int, minute: Int): Long {
            return Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, -daysAgo)
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
        }

        private fun prevMonthDayAt(monthsAgo: Int, dayOfMonth: Int, hour: Int, minute: Int): Long {
            return Calendar.getInstance().apply {
                add(Calendar.MONTH, -monthsAgo)
                val maxDay = getActualMaximum(Calendar.DAY_OF_MONTH)
                set(Calendar.DAY_OF_MONTH, dayOfMonth.coerceAtMost(maxDay))
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
        }
    }

    private var activeUid: String? = null
    private var localRevision: Long = 0L
    private var isSyncingToCloud: Boolean = false

    private fun remoteUid(): String? =
        activeUid?.takeIf { it.isNotBlank() && it != LOCAL_OFFLINE_GUEST_UID }

    var hasPendingCloudSync by mutableStateOf(false)
        private set
    var lastSyncedAtMillis by mutableLongStateOf(0L)
        private set

    fun attachLocalStore(store: LocalFinanceStore) {
        localStore = store
    }

    val transactions: SnapshotStateList<TransactionItem> = mutableStateListOf()
    val wallets: SnapshotStateList<WalletAccount> = mutableStateListOf()
    val categories: SnapshotStateList<CategoryItem> = mutableStateListOf()
    val quickTemplates: SnapshotStateList<QuickTemplate> = mutableStateListOf()
    val budgetGoals: SnapshotStateList<BudgetGoal> = mutableStateListOf()
    val notifications: SnapshotStateList<AppNotification> = mutableStateListOf()

    var dailyReminderEnabled by mutableStateOf(false)
        private set
    var reminderHour by mutableIntStateOf(20)
        private set
    var reminderMinute by mutableIntStateOf(30)
        private set
    var alertAt80Percent by mutableStateOf(true)
        private set
    var autoApplyNextMonth by mutableStateOf(true)
        private set
    var currencyCode by mutableStateOf("VND")
        private set
    var darkModeEnabled by mutableStateOf(false)
        private set
    var dailyLimit by mutableDoubleStateOf(DAILY_LIMIT)
        private set
    var userAvatarData by mutableStateOf<String?>(null)
        private set

    init {
        seedCleanInMemoryDefaults()
    }

    private fun buildDefaultTransactions(): List<TransactionItem> {
        val list = mutableListOf<TransactionItem>()
        fun item(
            id: String,
            title: String,
            amount: Double,
            isExpense: Boolean,
            category: String,
            wallet: String,
            ts: Long,
            note: String
        ) = TransactionItem(
            id = id,
            title = title,
            amount = amount,
            isExpense = isExpense,
            categoryName = category,
            walletName = wallet,
            dateGroup = formatDateGroup(ts),
            time = formatTime(ts),
            date = formatDisplayDate(ts),
            note = note,
            timestamp = ts
        )

        list += item("t1", "Cà phê Highlands", 65000.0, true, "Ăn uống", "Ví MoMo", daysAgoAt(0, 8, 30), "Cà phê sáng cùng bạn")
        list += item("t2", "Siêu thị WinMart", 285000.0, true, "Mua sắm", "Thẻ Vietcombank", daysAgoAt(0, 10, 15), "Mua thực phẩm tuần")
        list += item("t3", "Lương tháng này", 15000000.0, false, "Thu nhập", "Thẻ Vietcombank", daysAgoAt(1, 18, 0), "Lương chuyển khoản")
        list += item("t4", "Grab đi làm", 42000.0, true, "Di chuyển", "Ví MoMo", daysAgoAt(1, 7, 30), "Xe ôm công nghệ")
        list += item("t5", "Ăn tối gia đình", 350000.0, true, "Ăn uống", "Tiền mặt", daysAgoAt(1, 19, 45), "Bữa tối cuối ngày")
        list += item("t6", "Thưởng dự án", 5000000.0, false, "Thu nhập", "Thẻ Vietcombank", daysAgoAt(2, 15, 0), "Thưởng hoàn thành dự án")
        list += item("t7", "Tiền điện & Internet", 1200000.0, true, "Hóa đơn", "Thẻ Vietcombank", daysAgoAt(3, 9, 20), "Thanh toán hóa đơn định kỳ")
        list += item("t8", "Chi tiêu ăn uống", 2235000.0, true, "Ăn uống", "Ví MoMo", daysAgoAt(4, 12, 10), "Tổng hợp bữa ăn & đặt món")
        list += item("t9", "Mua sắm đồ dùng", 1565000.0, true, "Mua sắm", "Thẻ Vietcombank", daysAgoAt(5, 17, 0), "Đồ gia dụng & cá nhân")
        list += item("t10", "Xăng xe & di chuyển", 858000.0, true, "Di chuyển", "Tiền mặt", daysAgoAt(6, 8, 0), "Chi phí đi lại trong tháng")
        list += item("t11", "Chi phí phát sinh", 950000.0, true, "Khác", "Tiền mặt", daysAgoAt(6, 14, 20), "Hiếu hỉ & chi tiêu vặt")
        // Giao dịch tháng trước và 2 tháng trước để biểu đồ & lọc "Tháng trước" có số liệu thật
        list += item("t12", "Chi tiêu ăn uống tháng trước", 2300000.0, true, "Ăn uống", "Ví MoMo", prevMonthDayAt(1, 12, 12, 0), "Tổng hợp ăn uống tháng trước")
        list += item("t13", "Mua sắm tháng trước", 1550000.0, true, "Mua sắm", "Thẻ Vietcombank", prevMonthDayAt(1, 15, 16, 30), "Mua sắm tháng trước")
        list += item("t14", "Hóa đơn tháng trước", 1200000.0, true, "Hóa đơn", "Thẻ Vietcombank", prevMonthDayAt(1, 8, 9, 0), "Điện nước tháng trước")
        list += item("t15", "Di chuyển & khác tháng trước", 1850000.0, true, "Di chuyển", "Tiền mặt", prevMonthDayAt(1, 20, 18, 0), "Đi lại & chi vặt tháng trước")
        list += item("t16", "Lương tháng trước", 18000000.0, false, "Thu nhập", "Thẻ Vietcombank", prevMonthDayAt(1, 5, 17, 0), "Lương tháng trước")
        list += item("t17", "Chi tiêu tổng hợp 2 tháng trước", 6400000.0, true, "Ăn uống", "Thẻ Vietcombank", prevMonthDayAt(2, 14, 11, 0), "Tổng hợp chi tiêu")
        return list.sortedByDescending { it.timestamp ?: 0L }
    }

    private fun buildCleanWallets(): List<WalletAccount> = listOf(
        WalletAccount("w1", "Tiền mặt", "Ví tiêu vặt hằng ngày", 0.0, "Cash"),
        WalletAccount("w2", "Ngân hàng", "Tài khoản ngân hàng chính", 0.0, "CreditCard"),
        WalletAccount("w3", "Ví MoMo", "Ví điện tử thanh toán nhanh", 0.0, "Wallet"),
        WalletAccount("w4", "Sổ tiết kiệm", "Tài khoản tích lũy", 0.0, "Savings")
    )

    private fun buildDefaultWallets(): List<WalletAccount> = listOf(
        WalletAccount("w1", "Ví MoMo", "Ví điện tử • Đang dùng chính", 2450000.0, "Wallet"),
        WalletAccount("w2", "Thẻ Vietcombank", "Ngân hàng • Liên kết tự động", 8200000.0, "CreditCard"),
        WalletAccount("w3", "Tiền mặt", "Ví tiêu vặt hằng ngày", 1800000.0, "Cash"),
        WalletAccount("w4", "Sổ tiết kiệm", "Tài khoản tích lũy • Kỳ hạn 6 tháng", 0.0, "Savings")
    )

    private fun buildDefaultCategories(): List<CategoryItem> = listOf(
        CategoryItem("c1", "Ăn uống", true, "Fastfood"),
        CategoryItem("c2", "Di chuyển", true, "DirectionsCar"),
        CategoryItem("c3", "Mua sắm", true, "ShoppingBag"),
        CategoryItem("c4", "Hóa đơn", true, "Receipt"),
        CategoryItem("c5", "Giải trí", true, "Movie"),
        CategoryItem("c6", "Sức khỏe", true, "Favorite"),
        CategoryItem("c7", "Giáo dục", true, "School"),
        CategoryItem("c8", "Khác", true, "MoreHoriz"),
        CategoryItem("c9", "Thu nhập", false, "Wallet")
    )

    private fun buildDefaultTemplates(): List<QuickTemplate> = listOf(
        QuickTemplate("qt1", "Cơm trưa", 55000.0, "Ăn uống", "Ví MoMo", "Cơm trưa văn phòng"),
        QuickTemplate("qt2", "Cà phê", 65000.0, "Ăn uống", "Ví MoMo", "Cà phê sáng"),
        QuickTemplate("qt3", "Đổ xăng", 100000.0, "Di chuyển", "Tiền mặt", "Đổ xăng xe máy"),
        QuickTemplate("qt4", "Gửi xe", 10000.0, "Di chuyển", "Tiền mặt", "Vé gửi xe")
    )

    private fun buildDefaultBudgetsForMonth(monthKey: String): List<BudgetGoal> {
        val monthLabel = formatMonthTitle(monthKey)
        return DEFAULT_BUDGET_TARGETS.entries.mapIndexed { idx, (cat, target) ->
            BudgetGoal(
                id = "b_${monthKey}_$idx",
                categoryName = cat,
                targetAmount = target,
                usedAmount = 0.0,
                monthYear = monthLabel,
                monthKey = monthKey,
                prevMonthAmount = 0.0,
                nextMonthTarget = target,
                recommendationNote = DEFAULT_NOTES[cat] ?: "Theo dõi chi tiêu định kỳ"
            )
        }
    }

    private fun buildWelcomeNotification(message: String = "Bấm nút + ở giữa để ghi khoản thu chi đầu tiên của bạn."): AppNotification =
        AppNotification(
            id = nextId("n_welcome"),
            title = "Chào mừng đến với VCN",
            message = message,
            timestamp = System.currentTimeMillis(),
            isRead = false,
            type = "INFO"
        )

    private fun seedCleanInMemoryDefaults() {
        val curKey = currentMonthKey()
        transactions.clear()
        wallets.clear()
        wallets.addAll(buildCleanWallets())
        categories.clear()
        categories.addAll(buildDefaultCategories())
        CategoryUiHelper.syncCategoryIcons(categories)
        quickTemplates.clear()
        quickTemplates.addAll(buildDefaultTemplates())
        budgetGoals.clear()
        budgetGoals.addAll(buildDefaultBudgetsForMonth(curKey))
        notifications.clear()
        notifications.add(buildWelcomeNotification())
    }

    private fun seedDemoInMemoryDefaults() {
        val curKey = currentMonthKey()
        transactions.clear()
        transactions.addAll(buildDefaultTransactions())
        wallets.clear()
        wallets.addAll(buildDefaultWallets())
        categories.clear()
        categories.addAll(buildDefaultCategories())
        CategoryUiHelper.syncCategoryIcons(categories)
        quickTemplates.clear()
        quickTemplates.addAll(buildDefaultTemplates())
        budgetGoals.clear()
        budgetGoals.addAll(buildDefaultBudgetsForMonth(curKey))
        notifications.clear()
        notifications.add(
            buildWelcomeNotification("Đã nạp dữ liệu mẫu để trải nghiệm báo cáo và ngân sách. Bạn có thể xóa sạch bất cứ lúc nào trong Cá nhân.")
        )
    }

    fun clearAllUserData() {
        val oldTxIds = transactions.mapNotNull { it.id }
        val oldNotifIds = notifications.mapNotNull { it.id }
        transactions.clear()
        for (i in wallets.indices) {
            wallets[i] = wallets[i].copy(balance = 0.0)
        }
        if (wallets.isEmpty()) {
            wallets.addAll(buildCleanWallets())
        }
        val welcome = buildWelcomeNotification("Toàn bộ giao dịch đã được dọn sạch. Hãy bắt đầu ghi chép sổ chi tiêu mới của bạn.")
        notifications.clear()
        notifications.add(welcome)

        activeUid?.let { uid ->
            localStore?.recordPendingDeletes(uid, "transactions", oldTxIds)
            localStore?.recordPendingDeletes(uid, "notifications", oldNotifIds)
        }
        val rev = persistLocalSnapshot(markPendingSync = true)
        remoteUid()?.let { uid ->
            remote.resetUserDataToClean(
                uid = uid,
                txIds = oldTxIds,
                notifIds = oldNotifIds,
                wallets = wallets.toList(),
                welcomeNotif = welcome,
                onComplete = { ok -> onRemoteWriteCompleted(uid, rev, ok) }
            )
        }
    }

    fun loadDemoSampleData() {
        val oldTxIds = transactions.mapNotNull { it.id }
        val oldNotifIds = notifications.mapNotNull { it.id }
        val oldWalletIds = wallets.mapNotNull { it.id }
        val oldCategoryIds = categories.mapNotNull { it.id }
        val oldTemplateIds = quickTemplates.mapNotNull { it.id }
        val oldBudgetIds = budgetGoals.mapNotNull { it.id }
        seedDemoInMemoryDefaults()

        activeUid?.let { uid ->
            val newTxIds = transactions.mapNotNull { it.id }.toSet()
            val newNotifIds = notifications.mapNotNull { it.id }.toSet()
            val newWalletIds = wallets.mapNotNull { it.id }.toSet()
            val newCategoryIds = categories.mapNotNull { it.id }.toSet()
            val newTemplateIds = quickTemplates.mapNotNull { it.id }.toSet()
            val newBudgetIds = budgetGoals.mapNotNull { it.id }.toSet()
            localStore?.recordPendingDeletes(uid, "transactions", oldTxIds.filter { it !in newTxIds })
            localStore?.recordPendingDeletes(uid, "notifications", oldNotifIds.filter { it !in newNotifIds })
            localStore?.recordPendingDeletes(uid, "wallets", oldWalletIds.filter { it !in newWalletIds })
            localStore?.recordPendingDeletes(uid, "categories", oldCategoryIds.filter { it !in newCategoryIds })
            localStore?.recordPendingDeletes(uid, "templates", oldTemplateIds.filter { it !in newTemplateIds })
            localStore?.recordPendingDeletes(uid, "budgets", oldBudgetIds.filter { it !in newBudgetIds })
        }
        val rev = persistLocalSnapshot(markPendingSync = true)
        remoteUid()?.let { uid ->
            remote.replaceWithSampleData(
                uid = uid,
                oldTxIds = oldTxIds,
                oldNotifIds = oldNotifIds,
                oldWalletIds = oldWalletIds,
                oldCategoryIds = oldCategoryIds,
                oldTemplateIds = oldTemplateIds,
                oldBudgetIds = oldBudgetIds,
                transactions = transactions.toList(),
                wallets = wallets.toList(),
                categories = categories.toList(),
                templates = quickTemplates.toList(),
                budgets = budgetGoals.toList(),
                notifications = notifications.toList(),
                settingsMap = currentSettingsMap(),
                onComplete = { ok -> onRemoteWriteCompleted(uid, rev, ok) }
            )
        }
    }

    private fun resetAllSettingsToDefaults() {
        dailyReminderEnabled = false
        reminderHour = 20
        reminderMinute = 30
        alertAt80Percent = true
        autoApplyNextMonth = true
        currencyCode = "VND"
        com.example.mymoney.ui.components.CategoryUiHelper.activeCurrencyCode = "VND"
        darkModeEnabled = false
        dailyLimit = DAILY_LIMIT
        userAvatarData = null
    }

    private fun buildCurrentLoadedData(): LoadedUserData = LoadedUserData(
        seeded = true,
        transactions = transactions.toList(),
        wallets = wallets.toList(),
        categories = categories.toList(),
        templates = quickTemplates.toList(),
        budgets = budgetGoals.toList(),
        notifications = notifications.toList(),
        dailyReminderEnabled = dailyReminderEnabled,
        reminderHour = reminderHour,
        reminderMinute = reminderMinute,
        alertAt80Percent = alertAt80Percent,
        autoApplyNextMonth = autoApplyNextMonth,
        currencyCode = currencyCode,
        darkModeEnabled = darkModeEnabled,
        dailyLimit = dailyLimit,
        userAvatarData = userAvatarData
    )

    private fun persistLocalSnapshot(markPendingSync: Boolean): Long {
        if (markPendingSync) {
            localRevision += 1
            if (!activeUid.isNullOrBlank()) {
                hasPendingCloudSync = true
            }
        }
        val uid = activeUid
        if (!uid.isNullOrBlank()) {
            localStore?.saveFullSnapshot(uid, buildCurrentLoadedData(), markPendingSync = markPendingSync)
        }
        return localRevision
    }

    private fun onRemoteWriteCompleted(uid: String, revision: Long, ok: Boolean) {
        if (ok && activeUid == uid && localRevision == revision) {
            localStore?.clearPendingSync(uid)
            hasPendingCloudSync = false
            lastSyncedAtMillis = System.currentTimeMillis()
        }
    }

    private fun applyLoadedUserData(loaded: LoadedUserData) {
        transactions.clear()
        transactions.addAll(loaded.transactions.map { normalizeTransaction(it) })
        wallets.clear()
        wallets.addAll(loaded.wallets.ifEmpty { buildCleanWallets() })
        categories.clear()
        categories.addAll(loaded.categories.ifEmpty { buildDefaultCategories() })
        CategoryUiHelper.syncCategoryIcons(categories)
        quickTemplates.clear()
        // Nếu tài khoản đã seeded, giữ đúng danh sách mẫu nhanh hiện có (không tự hồi sinh mẫu đã xóa)
        quickTemplates.addAll(loaded.templates)
        budgetGoals.clear()
        val normalizedBudgets = loaded.budgets.map { goal ->
            if (goal.monthKey.isNullOrBlank()) {
                val fallbackKey = currentMonthKey()
                goal.copy(
                    monthKey = fallbackKey,
                    monthYear = goal.monthYear ?: formatMonthTitle(fallbackKey)
                )
            } else goal
        }
        budgetGoals.addAll(
            normalizedBudgets.ifEmpty { buildDefaultBudgetsForMonth(currentMonthKey()) }
        )
        notifications.clear()
        notifications.addAll(loaded.notifications)
        dailyReminderEnabled = loaded.dailyReminderEnabled
        reminderHour = loaded.reminderHour
        reminderMinute = loaded.reminderMinute
        alertAt80Percent = loaded.alertAt80Percent
        autoApplyNextMonth = loaded.autoApplyNextMonth
        currencyCode = loaded.currencyCode
        CategoryUiHelper.activeCurrencyCode = currencyCode
        darkModeEnabled = loaded.darkModeEnabled
        dailyLimit = loaded.dailyLimit.coerceAtLeast(MIN_BUDGET_TARGET)
        userAvatarData = loaded.userAvatarData
    }

    fun detachUser() {
        activeUid = null
        hasPendingCloudSync = false
        lastSyncedAtMillis = 0L
        localRevision = 0L
        isSyncingToCloud = false
        resetAllSettingsToDefaults()
        seedCleanInMemoryDefaults()
    }

    private fun migrateOfflineGuestSnapshot(
        uid: String,
        offlineGuestSnap: com.example.mymoney.data.local.LocalUserSnapshot
    ) {
        applyLoadedUserData(offlineGuestSnap.data)
        offlineGuestSnap.pendingDeletes
            .groupBy { it.collection }
            .forEach { (collection, group) ->
                localStore?.recordPendingDeletes(uid, collection, group.map { it.docId })
            }
        persistLocalSnapshot(markPendingSync = true)
        localStore?.clearUser(LOCAL_OFFLINE_GUEST_UID)
    }

    fun attachUser(uid: String?, migrateOfflineGuest: Boolean = false, onFinished: () -> Unit) {
        if (uid.isNullOrBlank()) {
            activeUid = LOCAL_OFFLINE_GUEST_UID
            isSyncingToCloud = false
            localRevision = 0L
            lastSyncedAtMillis = 0L
            val offlineSnap = localStore?.loadSnapshot(LOCAL_OFFLINE_GUEST_UID)
            if (offlineSnap != null) {
                applyLoadedUserData(offlineSnap.data)
                hasPendingCloudSync = offlineSnap.hasPendingSync
            } else {
                hasPendingCloudSync = false
                resetAllSettingsToDefaults()
                seedCleanInMemoryDefaults()
            }
            onFinished()
            return
        }
        val switchingUser = activeUid != null && activeUid != uid
        activeUid = uid
        if (switchingUser) {
            // Xóa sạch trạng thái người dùng cũ trước khi nạp tài khoản mới để tránh rò rỉ dữ liệu nếu tải đám mây lỗi
            hasPendingCloudSync = false
            lastSyncedAtMillis = 0L
            localRevision = 0L
            isSyncingToCloud = false
            resetAllSettingsToDefaults()
            seedCleanInMemoryDefaults()
        }

        var finishedCalled = false
        fun finishOnce() {
            if (!finishedCalled) {
                finishedCalled = true
                onFinished()
            }
        }

        // 1. Nạp ngay bản lưu ngoại tuyến từ SQLite + SharedPreferences để app chạy bình thường khi rớt mạng
        val localSnapshot = localStore?.loadSnapshot(uid)
        if (localSnapshot != null) {
            applyLoadedUserData(localSnapshot.data)
            hasPendingCloudSync = localSnapshot.hasPendingSync
            lastSyncedAtMillis = localSnapshot.lastSyncedAt
            finishOnce()
        } else if (migrateOfflineGuest) {
            val offlineGuestSnap = localStore?.loadSnapshot(LOCAL_OFFLINE_GUEST_UID)?.takeIf { it.hasPendingSync }
            if (offlineGuestSnap != null) {
                migrateOfflineGuestSnapshot(uid, offlineGuestSnap)
                finishOnce()
                syncPendingToCloud()
                return
            }
        }

        // 2. Nếu có thay đổi ngoại tuyến chưa đẩy lên Firebase -> ưu tiên đồng bộ lên cloud (không ghi đè dữ liệu máy)
        if (localSnapshot != null && localSnapshot.hasPendingSync) {
            syncPendingToCloud()
            return
        }

        val revisionAtStart = localRevision
        remote.loadAll(uid) { loaded ->
            if (activeUid != uid) return@loadAll
            if (loaded == null) {
                // Offline hoặc lỗi quyền/mạng: giữ nguyên dữ liệu cục bộ trên máy, KHÔNG ghi đè đám mây
                if (localSnapshot == null && wallets.isEmpty()) {
                    seedCleanInMemoryDefaults()
                }
                finishOnce()
                return@loadAll
            }
            if (!loaded.seeded) {
                if (localSnapshot != null) {
                    hasPendingCloudSync = true
                    syncPendingToCloud()
                } else {
                    val offlineGuestSnap = localStore?.loadSnapshot(LOCAL_OFFLINE_GUEST_UID)?.takeIf { it.hasPendingSync }
                    if (offlineGuestSnap != null) {
                        migrateOfflineGuestSnapshot(uid, offlineGuestSnap)
                        syncPendingToCloud()
                    } else {
                        seedCleanInMemoryDefaults()
                        val rev = persistLocalSnapshot(markPendingSync = true)
                        remote.seedInitialData(
                            uid = uid,
                            transactions = transactions.toList(),
                            wallets = wallets.toList(),
                            categories = categories.toList(),
                            templates = quickTemplates.toList(),
                            budgets = budgetGoals.toList(),
                            notifications = notifications.toList(),
                            settingsMap = currentSettingsMap(),
                            onComplete = { ok -> onRemoteWriteCompleted(uid, rev, ok) }
                        )
                    }
                }
            } else if (!hasPendingCloudSync && localRevision == revisionAtStart) {
                applyLoadedUserData(loaded)
                localStore?.saveFullSnapshot(uid, buildCurrentLoadedData(), markPendingSync = false)
                hasPendingCloudSync = false
                lastSyncedAtMillis = System.currentTimeMillis()
            }
            finishOnce()
        }
    }

    fun syncPendingToCloud(onDone: ((Boolean) -> Unit)? = null) {
        val uid = remoteUid()
        if (uid.isNullOrBlank()) {
            onDone?.invoke(false)
            return
        }
        if (isSyncingToCloud) return

        val snapshot = localStore?.loadSnapshot(uid)
        if (!hasPendingCloudSync && snapshot?.hasPendingSync != true) {
            onDone?.invoke(true)
            return
        }

        val rev = localRevision
        isSyncingToCloud = true
        remote.syncLocalSnapshotToCloud(
            uid = uid,
            data = buildCurrentLoadedData(),
            settingsMap = currentSettingsMap(),
            pendingDeletes = snapshot?.pendingDeletes.orEmpty(),
            onComplete = { ok ->
                isSyncingToCloud = false
                onRemoteWriteCompleted(uid, rev, ok)
                onDone?.invoke(ok)
            }
        )
    }

    private fun normalizeTransaction(item: TransactionItem): TransactionItem {
        val ts = item.timestamp ?: System.currentTimeMillis()
        return item.copy(
            timestamp = ts,
            dateGroup = formatDateGroup(ts),
            time = formatTime(ts),
            date = formatDisplayDate(ts)
        )
    }

    private fun currentSettingsMap(): Map<String, Any> = mapOf(
        "dailyReminderEnabled" to dailyReminderEnabled,
        "reminderHour" to reminderHour,
        "reminderMinute" to reminderMinute,
        "alertAt80Percent" to alertAt80Percent,
        "autoApplyNextMonth" to autoApplyNextMonth,
        "currencyCode" to currencyCode,
        "darkModeEnabled" to darkModeEnabled,
        "dailyLimit" to dailyLimit,
        "avatarData" to (userAvatarData ?: "")
    )

    private fun persistSettings() {
        val rev = persistLocalSnapshot(markPendingSync = true)
        val uid = remoteUid() ?: return
        remote.saveSettings(uid, currentSettingsMap()) { ok ->
            onRemoteWriteCompleted(uid, rev, ok)
        }
    }

    fun updateReminderSettings(enabled: Boolean, hour: Int = reminderHour, minute: Int = reminderMinute) {
        dailyReminderEnabled = enabled
        reminderHour = hour.coerceIn(0, 23)
        reminderMinute = minute.coerceIn(0, 59)
        persistSettings()
    }

    fun updateAlertAt80Percent(enabled: Boolean) {
        alertAt80Percent = enabled
        persistSettings()
    }

    fun updateAutoApplyNextMonth(enabled: Boolean) {
        autoApplyNextMonth = enabled
        persistSettings()
    }

    fun updateCurrencyCode(code: String) {
        currencyCode = code
        CategoryUiHelper.activeCurrencyCode = code
        persistSettings()
    }

    fun updateDarkMode(enabled: Boolean) {
        darkModeEnabled = enabled
        persistSettings()
    }

    fun updateDailyLimit(newLimit: Double) {
        dailyLimit = newLimit.coerceAtLeast(10_000.0)
        persistSettings()
    }

    fun updateUserAvatar(avatarData: String?) {
        userAvatarData = avatarData?.takeIf { it.isNotBlank() }
        persistSettings()
    }

    // ---------------- Giao dịch CRUD ----------------

    private fun resolveTransactionCategory(isExpense: Boolean, category: String): String {
        val clean = category.trim()
        if (isExpense) return clean.ifBlank { "Khác" }
        val validIncomeNames = categories
            .filter { it.isExpense == false }
            .mapNotNull { it.name?.trim() }
            .toSet()
        return if (clean.isNotBlank() && (clean in validIncomeNames || clean == "Khác")) {
            clean
        } else {
            categories.firstOrNull { it.isExpense == false }?.name ?: "Thu nhập"
        }
    }

    fun addTransaction(
        title: String,
        amount: Double,
        isExpense: Boolean,
        category: String,
        walletName: String,
        note: String,
        timestampMillis: Long = System.currentTimeMillis()
    ): String? {
        if (amount <= 0.0) return null
        val prevTodaySpent = getTodayExpense()
        val resolvedCategory = resolveTransactionCategory(isExpense, category)
        val monthKey = monthKeyFromMillis(timestampMillis)
        val prevCatUsed = getCategoryUsedInMonth(resolvedCategory, monthKey)

        val newItem = TransactionItem(
            id = nextId("t"),
            title = title.ifBlank { resolvedCategory },
            amount = amount,
            isExpense = isExpense,
            categoryName = resolvedCategory,
            walletName = walletName,
            dateGroup = formatDateGroup(timestampMillis),
            time = formatTime(timestampMillis),
            date = formatDisplayDate(timestampMillis),
            note = note,
            timestamp = timestampMillis
        )
        transactions.add(0, newItem)
        transactions.sortByDescending { it.timestamp ?: 0L }

        val updatedWallet = adjustWalletBalanceInMemory(walletName, if (isExpense) -amount else amount)
        val rev = persistLocalSnapshot(markPendingSync = true)
        remoteUid()?.let { uid ->
            remote.saveTransactionWithWallets(uid, newItem, listOfNotNull(updatedWallet)) { ok ->
                onRemoteWriteCompleted(uid, rev, ok)
            }
        }

        val budgetWarn = checkBudgetThresholdWarning(
            category = resolvedCategory,
            isExpense = isExpense,
            monthKey = monthKey,
            previousUsed = prevCatUsed
        )
        val dailyWarn = if (isExpense && isToday(timestampMillis)) {
            checkDailyLimitWarning(prevTodaySpent, getTodayExpense())
        } else null
        return budgetWarn ?: dailyWarn
    }

    fun updateTransaction(
        id: String,
        title: String,
        amount: Double,
        isExpense: Boolean,
        category: String,
        walletName: String,
        note: String,
        timestampMillis: Long
    ): String? {
        if (amount <= 0.0) return null
        val index = transactions.indexOfFirst { it.id == id }
        if (index == -1) return null
        val oldItem = transactions[index]
        val oldAmount = oldItem.amount ?: 0.0
        val oldIsExpense = oldItem.isExpense ?: true
        val oldWallet = oldItem.walletName ?: ""
        val newMonthKey = monthKeyFromMillis(timestampMillis)
        val prevTodaySpent = getTodayExpense()
        val resolvedCategory = resolveTransactionCategory(isExpense, category)
        val prevCatUsed = getCategoryUsedInMonth(resolvedCategory, newMonthKey)

        val touchedWallets = mutableListOf<WalletAccount>()
        // Hoàn tác số dư ví cũ
        adjustWalletBalanceInMemory(oldWallet, if (oldIsExpense) oldAmount else -oldAmount)?.let {
            touchedWallets.add(it)
        }

        val updated = oldItem.copy(
            title = title.ifBlank { resolvedCategory },
            amount = amount,
            isExpense = isExpense,
            categoryName = resolvedCategory,
            walletName = walletName,
            dateGroup = formatDateGroup(timestampMillis),
            time = formatTime(timestampMillis),
            date = formatDisplayDate(timestampMillis),
            note = note,
            timestamp = timestampMillis
        )
        transactions[index] = updated
        transactions.sortByDescending { it.timestamp ?: 0L }

        // Áp dụng số dư ví mới
        adjustWalletBalanceInMemory(walletName, if (isExpense) -amount else amount)?.let { newWallet ->
            touchedWallets.removeAll { it.id == newWallet.id }
            touchedWallets.add(newWallet)
        }

        val rev = persistLocalSnapshot(markPendingSync = true)
        remoteUid()?.let { uid ->
            remote.saveTransactionWithWallets(uid, updated, touchedWallets) { ok ->
                onRemoteWriteCompleted(uid, rev, ok)
            }
        }

        val budgetWarn = checkBudgetThresholdWarning(
            category = resolvedCategory,
            isExpense = isExpense,
            monthKey = newMonthKey,
            previousUsed = prevCatUsed
        )
        val dailyWarn = if (isExpense && isToday(timestampMillis)) {
            checkDailyLimitWarning(prevTodaySpent, getTodayExpense())
        } else null
        return budgetWarn ?: dailyWarn
    }

    fun deleteTransaction(id: String?) {
        if (id.isNullOrBlank()) return
        val index = transactions.indexOfFirst { it.id == id }
        if (index == -1) return
        val removed = transactions.removeAt(index)

        val amount = removed.amount ?: 0.0
        val isExpense = removed.isExpense ?: true
        val updatedWallet = adjustWalletBalanceInMemory(
            removed.walletName ?: "",
            if (isExpense) amount else -amount
        )
        activeUid?.let { uid -> localStore?.recordPendingDeletes(uid, "transactions", listOf(id)) }
        val rev = persistLocalSnapshot(markPendingSync = true)
        remoteUid()?.let { uid ->
            remote.deleteTransactionWithWallets(uid, id, listOfNotNull(updatedWallet)) { ok ->
                onRemoteWriteCompleted(uid, rev, ok)
            }
        }
    }

    private fun adjustWalletBalanceInMemory(walletName: String, delta: Double): WalletAccount? {
        val walletIndex = wallets.indexOfFirst { it.name == walletName }
        if (walletIndex == -1) return null
        val wallet = wallets[walletIndex]
        val updated = wallet.copy(balance = (wallet.balance ?: 0.0) + delta)
        wallets[walletIndex] = updated
        return updated
    }

    private fun getCategoryUsedInMonth(category: String, monthKey: String): Double {
        val budgets = getBudgetsForMonth(monthKey)
        val trackedNames = budgets.mapNotNull { it.categoryName }.filter { it != "Khác" }.toSet()
        val bucket = if (category in trackedNames) category else "Khác"
        return budgets.firstOrNull { it.categoryName == bucket }?.usedAmount ?: 0.0
    }

    private fun checkBudgetThresholdWarning(
        category: String,
        isExpense: Boolean,
        monthKey: String,
        previousUsed: Double
    ): String? {
        if (!isExpense || !alertAt80Percent) return null
        val monthBudgets = getBudgetsForMonth(monthKey)
        val trackedNames = monthBudgets.mapNotNull { it.categoryName }.filter { it != "Khác" }.toSet()
        val budgetBucket = if (category in trackedNames) category else "Khác"
        val goal = monthBudgets.firstOrNull { it.categoryName == budgetBucket } ?: return null
        val target = goal.targetAmount ?: 0.0
        val used = goal.usedAmount ?: 0.0
        if (target <= 0.0 || used <= previousUsed) return null

        val prevPct = ((previousUsed / target) * 100).toInt()
        val pct = ((used / target) * 100).toInt()
        val crossed100 = prevPct < 100 && pct >= 100
        val crossed80 = prevPct < 80 && pct >= 80
        if (!crossed100 && !crossed80) return null

        val title = if (pct >= 100) "Vượt hạn mức $budgetBucket" else "Sắp chạm hạn mức $budgetBucket"
        val msg = "Danh mục $budgetBucket (${formatMonthTitle(monthKey)}) đã dùng $pct% hạn mức."
        addNotification(title, msg, "WARNING")
        return msg
    }

    private fun checkDailyLimitWarning(previousTodayExpense: Double, newTodayExpense: Double): String? {
        if (!alertAt80Percent || dailyLimit <= 0.0 || newTodayExpense <= previousTodayExpense) return null
        val prevPct = ((previousTodayExpense / dailyLimit) * 100).toInt()
        val newPct = ((newTodayExpense / dailyLimit) * 100).toInt()
        val crossed100 = prevPct < 100 && newPct >= 100
        val crossed80 = prevPct < 80 && newPct >= 80
        if (!crossed100 && !crossed80) return null

        val title = if (newPct >= 100) "Vượt hạn mức chi tiêu ngày" else "Sắp chạm hạn mức ngày"
        val msg = "Chi tiêu hôm nay đã đạt ${formatMoney(newTodayExpense)} / ${formatMoney(dailyLimit)} ($newPct%)."
        addNotification(title, msg, "WARNING")
        return msg
    }

    // ---------------- Thông báo trong app ----------------

    fun addNotification(title: String, message: String, type: String = "INFO") {
        val now = System.currentTimeMillis()
        val notif = AppNotification(
            id = nextId("n"),
            title = title,
            message = message,
            timestamp = now,
            isRead = false,
            type = type
        )
        notifications.add(0, notif)
        val rev = persistLocalSnapshot(markPendingSync = true)
        remoteUid()?.let { uid ->
            remote.saveNotification(uid, notif) { ok ->
                onRemoteWriteCompleted(uid, rev, ok)
            }
        }
    }

    fun markAllNotificationsRead() {
        val updatedNotifs = mutableListOf<AppNotification>()
        for (i in notifications.indices) {
            if (notifications[i].isRead != true) {
                val updated = notifications[i].copy(isRead = true)
                notifications[i] = updated
                updatedNotifs += updated
            }
        }
        if (updatedNotifs.isNotEmpty()) {
            val rev = persistLocalSnapshot(markPendingSync = true)
            remoteUid()?.let { uid ->
                updatedNotifs.forEach { updated ->
                    remote.saveNotification(uid, updated) { ok ->
                        onRemoteWriteCompleted(uid, rev, ok)
                    }
                }
            }
        }
    }

    fun clearAllNotifications() {
        val ids = notifications.mapNotNull { it.id }
        notifications.clear()
        activeUid?.let { uid -> localStore?.recordPendingDeletes(uid, "notifications", ids) }
        val rev = persistLocalSnapshot(markPendingSync = true)
        remoteUid()?.let { uid ->
            remote.clearNotifications(uid, ids) { ok ->
                onRemoteWriteCompleted(uid, rev, ok)
            }
        }
    }

    fun unreadNotificationCount(): Int = notifications.count { it.isRead != true }

    // ---------------- Ví & Danh mục CRUD ----------------

    fun transferBetweenWallets(
        fromWalletId: String?,
        toWalletId: String?,
        amount: Double,
        note: String = ""
    ): String? {
        if (fromWalletId.isNullOrBlank() || toWalletId.isNullOrBlank()) {
            return "Vui lòng chọn ví nguồn và ví đích."
        }
        if (fromWalletId == toWalletId) {
            return "Ví nguồn và ví đích phải khác nhau."
        }
        if (amount <= 0.0) {
            return "Số tiền chuyển phải lớn hơn 0."
        }
        val fromIdx = wallets.indexOfFirst { it.id == fromWalletId }
        val toIdx = wallets.indexOfFirst { it.id == toWalletId }
        if (fromIdx == -1 || toIdx == -1) {
            return "Không tìm thấy ví được chọn."
        }
        val fromWallet = wallets[fromIdx]
        val toWallet = wallets[toIdx]
        val fromBalance = fromWallet.balance ?: 0.0
        if (amount > fromBalance) {
            return "Số dư ${fromWallet.name ?: "ví nguồn"} không đủ để chuyển."
        }

        val updatedFrom = fromWallet.copy(balance = (fromBalance - amount).coerceAtLeast(0.0))
        val updatedTo = toWallet.copy(balance = (toWallet.balance ?: 0.0) + amount)
        wallets[fromIdx] = updatedFrom
        wallets[toIdx] = updatedTo

        val rev = persistLocalSnapshot(markPendingSync = true)
        remoteUid()?.let { uid ->
            remote.saveWalletsBatch(uid, listOf(updatedFrom, updatedTo)) { ok ->
                onRemoteWriteCompleted(uid, rev, ok)
            }
        }

        val noteSuffix = if (note.isNotBlank()) " • $note" else ""
        addNotification(
            title = "Chuyển tiền giữa ví",
            message = "Đã chuyển ${formatMoney(amount)} từ ${fromWallet.name ?: "Ví nguồn"} sang ${toWallet.name ?: "Ví đích"}$noteSuffix.",
            type = "INFO"
        )
        return null
    }

    fun updateWalletBalance(walletId: String?, newBalance: Double) {
        if (walletId.isNullOrBlank()) return
        val index = wallets.indexOfFirst { it.id == walletId }
        if (index != -1) {
            val updated = wallets[index].copy(balance = newBalance)
            wallets[index] = updated
            val rev = persistLocalSnapshot(markPendingSync = true)
            remoteUid()?.let { uid ->
                remote.saveWallet(uid, updated) { ok ->
                    onRemoteWriteCompleted(uid, rev, ok)
                }
            }
        }
    }

    fun renameWallet(
        walletId: String?,
        newName: String,
        newSubtitle: String,
        newIconName: String? = null
    ): String? {
        if (walletId.isNullOrBlank()) return "Không tìm thấy ví."
        val cleanName = newName.trim()
        if (cleanName.isBlank()) return "Tên ví không được để trống."
        if (wallets.any { it.id != walletId && it.name.equals(cleanName, ignoreCase = true) }) {
            return "Tên ví \"$cleanName\" đã tồn tại."
        }
        val index = wallets.indexOfFirst { it.id == walletId }
        if (index == -1) return "Không tìm thấy ví."
        val oldName = wallets[index].name
        val updated = wallets[index].copy(
            name = cleanName,
            subtitle = newSubtitle.trim(),
            iconName = newIconName?.takeIf { it.isNotBlank() } ?: wallets[index].iconName ?: "Wallet"
        )
        wallets[index] = updated

        val updatedTxs = mutableListOf<TransactionItem>()
        val updatedTemplates = mutableListOf<QuickTemplate>()
        if (!oldName.isNullOrBlank() && oldName != cleanName) {
            for (i in transactions.indices) {
                if (transactions[i].walletName == oldName) {
                    val tx = transactions[i].copy(walletName = cleanName)
                    transactions[i] = tx
                    updatedTxs += tx
                }
            }
            for (i in quickTemplates.indices) {
                if (quickTemplates[i].walletName == oldName) {
                    val qt = quickTemplates[i].copy(walletName = cleanName)
                    quickTemplates[i] = qt
                    updatedTemplates += qt
                }
            }
        }
        val rev = persistLocalSnapshot(markPendingSync = true)
        remoteUid()?.let { uid ->
            remote.renameWalletBatch(uid, updated, updatedTxs, updatedTemplates) { ok ->
                onRemoteWriteCompleted(uid, rev, ok)
            }
        }
        return null
    }

    fun deleteWallet(walletId: String?): String? {
        if (walletId.isNullOrBlank()) return "Không tìm thấy ví."
        if (wallets.size <= 1) return "Cần giữ lại ít nhất 1 ví để ghi chép giao dịch."
        val index = wallets.indexOfFirst { it.id == walletId }
        if (index == -1) return "Không tìm thấy ví."
        val walletName = wallets[index].name
        if (transactions.any { it.walletName == walletName }) {
            return "Không thể xóa ví đang có giao dịch liên kết."
        }
        wallets.removeAt(index)

        val fallbackWalletName = wallets.firstOrNull()?.name ?: "Tiền mặt"
        val updatedTemplates = mutableListOf<QuickTemplate>()
        if (!walletName.isNullOrBlank()) {
            for (i in quickTemplates.indices) {
                if (quickTemplates[i].walletName == walletName) {
                    val updatedTpl = quickTemplates[i].copy(walletName = fallbackWalletName)
                    quickTemplates[i] = updatedTpl
                    updatedTemplates += updatedTpl
                }
            }
        }
        activeUid?.let { uid -> localStore?.recordPendingDeletes(uid, "wallets", listOf(walletId)) }
        val rev = persistLocalSnapshot(markPendingSync = true)
        remoteUid()?.let { uid ->
            remote.deleteWalletBatch(uid, walletId, updatedTemplates) { ok ->
                onRemoteWriteCompleted(uid, rev, ok)
            }
        }
        return null
    }

    fun addWallet(
        name: String,
        subtitle: String,
        balance: Double,
        iconName: String = "Wallet"
    ): String? {
        val cleanName = name.trim()
        if (cleanName.isBlank()) return "Tên ví không được để trống."
        if (wallets.any { it.name.equals(cleanName, ignoreCase = true) }) {
            return "Ví \"$cleanName\" đã tồn tại."
        }
        val wallet = WalletAccount(
            id = nextId("w"),
            name = cleanName,
            subtitle = subtitle.trim().ifBlank { "Tài khoản cá nhân" },
            balance = balance,
            iconName = iconName.ifBlank { "Wallet" }
        )
        wallets.add(wallet)
        val rev = persistLocalSnapshot(markPendingSync = true)
        remoteUid()?.let { uid ->
            remote.saveWallet(uid, wallet) { ok ->
                onRemoteWriteCompleted(uid, rev, ok)
            }
        }
        return null
    }

    fun addCategory(
        name: String,
        isExpense: Boolean,
        iconName: String = "MoreHoriz"
    ): String? {
        val cleanName = name.trim()
        if (cleanName.isBlank()) return "Tên danh mục không được để trống."
        if (categories.any { it.name.equals(cleanName, ignoreCase = true) }) {
            return "Danh mục \"$cleanName\" đã tồn tại."
        }
        val cat = CategoryItem(
            id = nextId("c"),
            name = cleanName,
            isExpense = isExpense,
            iconName = iconName.ifBlank { "MoreHoriz" }
        )
        categories.add(cat)
        CategoryUiHelper.syncCategoryIcons(categories)
        val rev = persistLocalSnapshot(markPendingSync = true)
        remoteUid()?.let { uid ->
            remote.saveCategory(uid, cat) { ok ->
                onRemoteWriteCompleted(uid, rev, ok)
            }
        }
        return null
    }

    fun renameCategory(
        categoryId: String?,
        newName: String,
        newIconName: String? = null
    ): String? {
        if (categoryId.isNullOrBlank()) return "Không tìm thấy danh mục."
        val cleanName = newName.trim()
        if (cleanName.isBlank()) return "Tên danh mục không được để trống."
        val index = categories.indexOfFirst { it.id == categoryId }
        if (index == -1) return "Không tìm thấy danh mục."
        val oldName = categories[index].name
        if (oldName.equals("Khác", ignoreCase = true) && !cleanName.equals("Khác", ignoreCase = true)) {
            return "Không thể đổi tên danh mục mặc định \"Khác\"."
        }
        if (categories.any { it.id != categoryId && it.name.equals(cleanName, ignoreCase = true) }) {
            return "Danh mục \"$cleanName\" đã tồn tại."
        }
        val updated = categories[index].copy(
            name = cleanName,
            iconName = newIconName?.takeIf { it.isNotBlank() } ?: categories[index].iconName ?: "MoreHoriz"
        )
        categories[index] = updated
        CategoryUiHelper.syncCategoryIcons(categories)

        val updatedTxs = mutableListOf<TransactionItem>()
        val updatedTemplates = mutableListOf<QuickTemplate>()
        val updatedBudgets = mutableListOf<BudgetGoal>()
        if (!oldName.isNullOrBlank() && oldName != cleanName) {
            for (i in transactions.indices) {
                if (transactions[i].categoryName == oldName) {
                    val tx = transactions[i].copy(categoryName = cleanName)
                    transactions[i] = tx
                    updatedTxs += tx
                }
            }
            for (i in quickTemplates.indices) {
                if (quickTemplates[i].categoryName == oldName) {
                    val qt = quickTemplates[i].copy(categoryName = cleanName)
                    quickTemplates[i] = qt
                    updatedTemplates += qt
                }
            }
            for (i in budgetGoals.indices) {
                if (budgetGoals[i].categoryName == oldName) {
                    val bg = budgetGoals[i].copy(categoryName = cleanName)
                    budgetGoals[i] = bg
                    updatedBudgets += bg
                }
            }
        }
        val rev = persistLocalSnapshot(markPendingSync = true)
        remoteUid()?.let { uid ->
            remote.renameCategoryBatch(uid, updated, updatedTxs, updatedTemplates, updatedBudgets) { ok ->
                onRemoteWriteCompleted(uid, rev, ok)
            }
        }
        return null
    }

    fun deleteCategory(categoryId: String?): String? {
        if (categoryId.isNullOrBlank()) return "Không tìm thấy danh mục."
        val index = categories.indexOfFirst { it.id == categoryId }
        if (index == -1) return "Không tìm thấy danh mục."
        val target = categories[index]
        val catName = target.name
        if (catName.equals("Khác", ignoreCase = true)) {
            return "Không thể xóa danh mục tổng hợp mặc định \"Khác\"."
        }
        val sameTypeCount = categories.count { (it.isExpense ?: true) == (target.isExpense ?: true) }
        if (sameTypeCount <= 1) {
            return if (target.isExpense != false) {
                "Cần giữ lại ít nhất 1 danh mục Chi tiêu."
            } else {
                "Cần giữ lại ít nhất 1 danh mục Thu nhập."
            }
        }
        if (transactions.any { it.categoryName == catName }) {
            return "Không thể xóa danh mục đang có giao dịch."
        }
        categories.removeAt(index)
        CategoryUiHelper.syncCategoryIcons(categories)

        val fallbackCategory = categories.firstOrNull { (it.isExpense ?: true) == (target.isExpense ?: true) }?.name ?: "Khác"
        val updatedTemplates = mutableListOf<QuickTemplate>()
        for (i in quickTemplates.indices) {
            if (quickTemplates[i].categoryName == catName) {
                val updatedTpl = quickTemplates[i].copy(categoryName = fallbackCategory)
                quickTemplates[i] = updatedTpl
                updatedTemplates += updatedTpl
            }
        }
        val deletedBudgetIds = budgetGoals.filter { it.categoryName == catName }.mapNotNull { it.id }
        if (deletedBudgetIds.isNotEmpty()) {
            budgetGoals.removeAll { it.categoryName == catName }
        }
        activeUid?.let { uid ->
            localStore?.recordPendingDeletes(uid, "categories", listOf(categoryId))
            if (deletedBudgetIds.isNotEmpty()) {
                localStore?.recordPendingDeletes(uid, "budgets", deletedBudgetIds)
            }
        }
        val rev = persistLocalSnapshot(markPendingSync = true)
        remoteUid()?.let { uid ->
            remote.deleteCategoryBatch(uid, categoryId, updatedTemplates, deletedBudgetIds) { ok ->
                onRemoteWriteCompleted(uid, rev, ok)
            }
        }
        return null
    }

    // ---------------- Mẫu nhanh CRUD ----------------

    fun addQuickTemplate(
        title: String,
        amount: Double,
        category: String,
        wallet: String,
        iconName: String? = null
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isBlank() || amount <= 0.0) return
        val tpl = QuickTemplate(
            id = nextId("qt"),
            title = cleanTitle,
            amount = amount,
            categoryName = category,
            walletName = wallet,
            note = cleanTitle,
            iconName = iconName?.takeIf { it.isNotBlank() }
        )
        quickTemplates.add(tpl)
        val rev = persistLocalSnapshot(markPendingSync = true)
        remoteUid()?.let { uid ->
            remote.saveQuickTemplate(uid, tpl) { ok ->
                onRemoteWriteCompleted(uid, rev, ok)
            }
        }
    }

    fun updateQuickTemplate(
        id: String,
        title: String,
        amount: Double,
        category: String,
        wallet: String,
        iconName: String? = null
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isBlank() || amount <= 0.0) return
        val index = quickTemplates.indexOfFirst { it.id == id }
        if (index == -1) return
        val updated = quickTemplates[index].copy(
            title = cleanTitle,
            amount = amount,
            categoryName = category,
            walletName = wallet,
            note = cleanTitle,
            iconName = iconName?.takeIf { it.isNotBlank() } ?: quickTemplates[index].iconName
        )
        quickTemplates[index] = updated
        val rev = persistLocalSnapshot(markPendingSync = true)
        remoteUid()?.let { uid ->
            remote.saveQuickTemplate(uid, updated) { ok ->
                onRemoteWriteCompleted(uid, rev, ok)
            }
        }
    }

    fun deleteQuickTemplate(id: String) {
        val index = quickTemplates.indexOfFirst { it.id == id }
        if (index == -1) return
        quickTemplates.removeAt(index)
        activeUid?.let { uid -> localStore?.recordPendingDeletes(uid, "templates", listOf(id)) }
        val rev = persistLocalSnapshot(markPendingSync = true)
        remoteUid()?.let { uid ->
            remote.deleteQuickTemplate(uid, id) { ok ->
                onRemoteWriteCompleted(uid, rev, ok)
            }
        }
    }

    // ---------------- Ngân sách theo tháng ----------------

    private fun resolveBudgetsReadOnly(monthKey: String): List<BudgetGoal> {
        val liveExpenseCategories = categories
            .filter { it.isExpense != false }
            .mapNotNull { it.name?.trim()?.takeIf { n -> n.isNotBlank() } }
            .distinct()
            .let { list -> if ("Khác" in list) list else list + "Khác" }

        val monthLabel = formatMonthTitle(monthKey)
        val existing = budgetGoals.filter { it.monthKey == monthKey }
        val baseGoals = if (existing.isNotEmpty()) {
            existing
        } else {
            val prevKey = offsetMonthKey(monthKey, -1)
            val prevGoalsAll = budgetGoals.filter { it.monthKey == prevKey }
            val prevTargets = if (autoApplyNextMonth) {
                prevGoalsAll.associate { (it.categoryName ?: "") to (it.targetAmount ?: 0.0) }
            } else {
                emptyMap()
            }

            val referenceGoals = prevGoalsAll.ifEmpty {
                val nearestKey = budgetGoals.mapNotNull { it.monthKey }.maxOrNull()
                if (nearestKey != null) budgetGoals.filter { it.monthKey == nearestKey } else emptyList()
            }

            val liveCategoryOrder = if (referenceGoals.isNotEmpty()) {
                val refNames = referenceGoals.mapNotNull { it.categoryName }.filter { it in liveExpenseCategories }
                val defaultsForLive = DEFAULT_BUDGET_TARGETS.keys.filter { it in liveExpenseCategories }
                val merged = (refNames + if ("Khác" in liveExpenseCategories) listOf("Khác") else emptyList()).distinct()
                merged.ifEmpty { defaultsForLive.ifEmpty { liveExpenseCategories } }
            } else {
                val defaultsForLive = DEFAULT_BUDGET_TARGETS.keys.filter { it in liveExpenseCategories }
                defaultsForLive.ifEmpty { liveExpenseCategories }
            }

            liveCategoryOrder.mapIndexed { idx, cat ->
                val defaultVal = DEFAULT_BUDGET_TARGETS[cat]
                    ?: (referenceGoals.firstOrNull { it.categoryName == cat }?.targetAmount ?: 0.0)
                val inheritedTarget = if (autoApplyNextMonth) {
                    prevTargets[cat] ?: defaultVal
                } else {
                    defaultVal
                }
                BudgetGoal(
                    id = "b_${monthKey}_$idx",
                    categoryName = cat,
                    targetAmount = inheritedTarget,
                    usedAmount = 0.0,
                    monthYear = monthLabel,
                    monthKey = monthKey,
                    prevMonthAmount = 0.0,
                    nextMonthTarget = inheritedTarget,
                    recommendationNote = DEFAULT_NOTES[cat] ?: "Theo dõi chi tiêu định kỳ"
                )
            }
        }

        val existingNames = baseGoals.mapNotNull { it.categoryName }.toSet()
        val missingUnbudgeted = liveExpenseCategories
            .filter { it !in existingNames }
            .map { cat ->
                BudgetGoal(
                    id = "b_unbudgeted_${monthKey}_$cat",
                    categoryName = cat,
                    targetAmount = 0.0,
                    usedAmount = 0.0,
                    monthYear = monthLabel,
                    monthKey = monthKey,
                    prevMonthAmount = 0.0,
                    nextMonthTarget = 0.0,
                    recommendationNote = "Chưa đặt hạn mức • Chạm để thiết lập"
                )
            }
        if (missingUnbudgeted.isEmpty()) return baseGoals
        val otherGoals = baseGoals.filter { it.categoryName == "Khác" }
        val nonOtherGoals = baseGoals.filter { it.categoryName != "Khác" }
        return nonOtherGoals + missingUnbudgeted + otherGoals
    }

    private fun ensureMonthBudgetsExist(monthKey: String) {
        if (budgetGoals.any { it.monthKey == monthKey }) return
        val newGoals = resolveBudgetsReadOnly(monthKey).filter { (it.targetAmount ?: 0.0) > 0.0 }
        budgetGoals.addAll(newGoals)
        if (newGoals.isNotEmpty()) {
            val rev = persistLocalSnapshot(markPendingSync = true)
            remoteUid()?.let { uid ->
                newGoals.forEach { goal ->
                    remote.saveBudgetGoal(uid, goal) { ok ->
                        onRemoteWriteCompleted(uid, rev, ok)
                    }
                }
            }
        }
    }

    fun getBudgetsForMonth(monthKey: String): List<BudgetGoal> {
        val prevKey = offsetMonthKey(monthKey, -1)
        val nextKey = offsetMonthKey(monthKey, 1)
        val curExpenses = transactions.filter {
            it.isExpense == true && monthKeyFromMillis(it.timestamp ?: 0L) == monthKey
        }
        val prevExpenses = transactions.filter {
            it.isExpense == true && monthKeyFromMillis(it.timestamp ?: 0L) == prevKey
        }
        val baseGoals = resolveBudgetsReadOnly(monthKey)
        val nextGoals = budgetGoals.filter { it.monthKey == nextKey }
        val trackedCategories = baseGoals
            .mapNotNull { it.categoryName }
            .filter { it != "Khác" }
            .toSet()

        return baseGoals.map { goal ->
            val cat = goal.categoryName ?: "Khác"
            val used = curExpenses.filter { tx ->
                val txCat = tx.categoryName ?: "Khác"
                if (cat == "Khác") txCat !in trackedCategories
                else txCat == cat
            }.sumOf { it.amount ?: 0.0 }
            val prevUsed = prevExpenses.filter { tx ->
                val txCat = tx.categoryName ?: "Khác"
                if (cat == "Khác") txCat !in trackedCategories
                else txCat == cat
            }.sumOf { it.amount ?: 0.0 }
            val nextTarget = nextGoals.firstOrNull { it.categoryName == cat }?.targetAmount
                ?: goal.nextMonthTarget
                ?: goal.targetAmount
            goal.copy(
                usedAmount = used,
                prevMonthAmount = prevUsed,
                nextMonthTarget = nextTarget
            )
        }
    }

    fun updateBudgetTarget(monthKey: String, categoryName: String, newTarget: Double) {
        val cleanCat = categoryName.trim()
        if (cleanCat.isBlank()) return
        ensureMonthBudgetsExist(monthKey)
        val safeTarget = newTarget.coerceAtLeast(MIN_BUDGET_TARGET)
        val index = budgetGoals.indexOfFirst { it.monthKey == monthKey && it.categoryName == cleanCat }
        if (index != -1) {
            val updated = budgetGoals[index].copy(
                targetAmount = safeTarget,
                nextMonthTarget = safeTarget
            )
            budgetGoals[index] = updated
            val rev = persistLocalSnapshot(markPendingSync = true)
            remoteUid()?.let { uid ->
                remote.saveBudgetGoal(uid, updated) { ok ->
                    onRemoteWriteCompleted(uid, rev, ok)
                }
            }
        } else {
            val created = BudgetGoal(
                id = nextId("b_${monthKey}"),
                categoryName = cleanCat,
                targetAmount = safeTarget,
                usedAmount = 0.0,
                monthYear = formatMonthTitle(monthKey),
                monthKey = monthKey,
                prevMonthAmount = 0.0,
                nextMonthTarget = safeTarget,
                recommendationNote = DEFAULT_NOTES[cleanCat] ?: "Theo dõi chi tiêu định kỳ"
            )
            val otherIdx = budgetGoals.indexOfFirst { it.monthKey == monthKey && it.categoryName == "Khác" }
            if (otherIdx != -1) {
                budgetGoals.add(otherIdx, created)
            } else {
                budgetGoals.add(created)
            }
            val rev = persistLocalSnapshot(markPendingSync = true)
            remoteUid()?.let { uid ->
                remote.saveBudgetGoal(uid, created) { ok ->
                    onRemoteWriteCompleted(uid, rev, ok)
                }
            }
        }
    }

    fun resetNextMonthPlan(nextMonthKey: String) {
        ensureMonthBudgetsExist(nextMonthKey)
        val toRemove = mutableListOf<BudgetGoal>()
        val updatedGoals = mutableListOf<BudgetGoal>()
        for (i in budgetGoals.indices) {
            val goal = budgetGoals[i]
            if (goal.monthKey == nextMonthKey) {
                val defaultVal = DEFAULT_BUDGET_TARGETS[goal.categoryName]
                if (defaultVal != null) {
                    val updated = goal.copy(targetAmount = defaultVal, nextMonthTarget = defaultVal)
                    budgetGoals[i] = updated
                    updatedGoals += updated
                } else {
                    toRemove += goal
                }
            }
        }
        val removedIds = toRemove.mapNotNull { it.id }
        if (toRemove.isNotEmpty()) {
            budgetGoals.removeAll(toRemove.toSet())
            activeUid?.let { uid ->
                if (removedIds.isNotEmpty()) {
                    localStore?.recordPendingDeletes(uid, "budgets", removedIds)
                }
            }
        }
        val rev = persistLocalSnapshot(markPendingSync = true)
        remoteUid()?.let { uid ->
            updatedGoals.forEach { updated ->
                remote.saveBudgetGoal(uid, updated) { ok ->
                    onRemoteWriteCompleted(uid, rev, ok)
                }
            }
            removedIds.forEach { id ->
                remote.deleteBudgetGoal(uid, id) { ok ->
                    onRemoteWriteCompleted(uid, rev, ok)
                }
            }
        }
    }

    fun saveNextMonthPlan(nextMonthKey: String) {
        ensureMonthBudgetsExist(nextMonthKey)
        val monthGoals = budgetGoals.filter { it.monthKey == nextMonthKey }
        val rev = persistLocalSnapshot(markPendingSync = true)
        remoteUid()?.let { uid ->
            monthGoals.forEach { goal ->
                remote.saveBudgetGoal(uid, goal) { ok ->
                    onRemoteWriteCompleted(uid, rev, ok)
                }
            }
        }
    }

    // ---------------- Thống kê & Báo cáo động ----------------

    fun getTotalIncome(monthKey: String? = null): Double {
        return transactions
            .filter {
                it.isExpense == false &&
                    (monthKey == null || monthKeyFromMillis(it.timestamp ?: 0L) == monthKey)
            }
            .sumOf { it.amount ?: 0.0 }
    }

    fun getTotalExpense(monthKey: String? = null): Double {
        return transactions
            .filter {
                it.isExpense == true &&
                    (monthKey == null || monthKeyFromMillis(it.timestamp ?: 0L) == monthKey)
            }
            .sumOf { it.amount ?: 0.0 }
    }

    fun getTodayExpense(): Double {
        return transactions
            .filter { it.isExpense == true && isToday(it.timestamp ?: 0L) }
            .sumOf { it.amount ?: 0.0 }
    }

    fun getTotalBalance(): Double = wallets.sumOf { it.balance ?: 0.0 }

    fun getTotalMonthlyBudget(monthKey: String = currentMonthKey()): Double {
        val goals = getBudgetsForMonth(monthKey)
        return if (goals.isNotEmpty()) {
            goals.sumOf { it.targetAmount ?: 0.0 }
        } else {
            DEFAULT_BUDGET_TARGETS.values.sum()
        }
    }

    fun getWeeklySpendBars(): List<DailySpendBar> {
        val amounts = mutableListOf<Pair<String, Double>>()
        for (daysAgo in 6 downTo 0) {
            val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -daysAgo) }
            val sum = transactions
                .filter { tx ->
                    if (tx.isExpense != true) return@filter false
                    val txCal = Calendar.getInstance().apply { timeInMillis = tx.timestamp ?: 0L }
                    isSameDay(cal, txCal)
                }
                .sumOf { it.amount ?: 0.0 }
            amounts.add(dayOfWeekShort(cal) to sum)
        }
        val maxVal = (amounts.maxOfOrNull { it.second } ?: 0.0).coerceAtLeast(100000.0)
        return amounts.mapIndexed { idx, (label, amt) ->
            val ratio = if (amt <= 0.0) 0.06f else (amt / maxVal).toFloat().coerceIn(0.12f, 1f)
            DailySpendBar(
                dayLabel = label,
                amount = amt,
                ratio = ratio,
                isHighlight = idx == amounts.lastIndex
            )
        }
    }

    fun getSevenDayTotal(): Double = getWeeklySpendBars().sumOf { it.amount ?: 0.0 }

    fun getThreeMonthComparison(selectedMonthKey: String): List<MonthlyStat> {
        val keys = listOf(
            offsetMonthKey(selectedMonthKey, -2),
            offsetMonthKey(selectedMonthKey, -1),
            selectedMonthKey
        )
        return keys.mapIndexed { idx, key ->
            val exp = getTotalExpense(key)
            MonthlyStat(
                label = shortMonthLabel(key),
                amountMillions = (exp / 1_000_000.0).toFloat(),
                amount = exp,
                isCurrent = idx == keys.lastIndex
            )
        }
    }

    fun generateInsights(monthKey: String): List<String> {
        val budgets = getBudgetsForMonth(monthKey)
        val totalExp = getTotalExpense(monthKey)
        val totalBudget = getTotalMonthlyBudget(monthKey)
        val prevKey = offsetMonthKey(monthKey, -1)
        val prevExp = getTotalExpense(prevKey)
        val overList = budgets.filter { (it.targetAmount ?: 0.0) > 0.0 && (it.usedAmount ?: 0.0) > (it.targetAmount ?: 0.0) }
        val result = mutableListOf<String>()

        if (overList.isNotEmpty()) {
            val sortedOver = overList.sortedByDescending { (it.usedAmount ?: 0.0) - (it.targetAmount ?: 0.0) }
            val topOver = sortedOver.take(2)
            val names = topOver.joinToString(" và ") { it.categoryName ?: "" }
            val label = if (sortedOver.size > 2) {
                "$names và ${sortedOver.size - 2} danh mục khác"
            } else {
                names
            }
            val overTotal = sortedOver.sumOf { (it.usedAmount ?: 0.0) - (it.targetAmount ?: 0.0) }
            result += "$label đang vượt ngân sách ${formatMoney(overTotal)} trong ${formatMonthTitle(monthKey)}. Nên cắt giảm các khoản chi chưa cần thiết để cân bằng lại."
        } else if (totalExp > 0) {
            result += "Tổng chi ${formatMonthTitle(monthKey)} đang nằm trong hạn mức (${formatMoney(totalExp)} / ${formatMoney(totalBudget)}). Hãy duy trì nhịp chi tiêu hiện tại."
        } else {
            result += "Chưa có khoản chi nào trong ${formatMonthTitle(monthKey)}. Nhấn nút + ở giữa để ghi chép giao dịch đầu tiên."
        }

        if (prevExp > 0) {
            val diffPct = ((totalExp - prevExp) / prevExp) * 100
            result += if (diffPct >= 0) {
                "Chi tiêu ${formatMonthTitle(monthKey)} tăng ${String.format(Locale.US, "%.1f", diffPct)}% so với ${shortMonthLabel(prevKey)}."
            } else {
                "Chi tiêu ${formatMonthTitle(monthKey)} giảm ${String.format(Locale.US, "%.1f", abs(diffPct))}% so với ${shortMonthLabel(prevKey)}."
            }
        }
        return result
    }

    private fun formatMoney(amount: Double): String {
        return if (currencyCode == "USD") {
            val usd = amount / CategoryUiHelper.USD_EXCHANGE_RATE
            if (usd < 0) String.format(Locale.US, "-$%.2f", -usd)
            else String.format(Locale.US, "$%.2f", usd)
        } else {
            CategoryUiHelper.formatRawVnd(amount)
        }
    }
}
