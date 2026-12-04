package com.example.mymoney

import com.example.mymoney.data.local.LocalFinanceStore
import com.example.mymoney.data.local.LocalUserSnapshot
import com.example.mymoney.data.local.PendingDelete
import com.example.mymoney.data.model.AppNotification
import com.example.mymoney.data.model.BudgetGoal
import com.example.mymoney.data.model.CategoryItem
import com.example.mymoney.data.model.QuickTemplate
import com.example.mymoney.data.model.TransactionItem
import com.example.mymoney.data.model.WalletAccount
import com.example.mymoney.data.remote.FirestoreDataSource
import com.example.mymoney.data.remote.LoadedUserData
import com.example.mymoney.data.repository.TransactionRepository
import com.example.mymoney.ui.components.CategoryUiHelper
import com.example.mymoney.util.DateTimeUtils
import com.example.mymoney.ui.viewmodel.FinanceViewModel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @After
    fun resetCurrency() {
        CategoryUiHelper.activeCurrencyCode = "VND"
    }

    @Test
    fun offsetMonthKey_handlesYearBoundaries() {
        assertEquals("2026-01", DateTimeUtils.offsetMonthKey("2025-12", 1))
        assertEquals("2025-12", DateTimeUtils.offsetMonthKey("2026-01", -1))
        assertEquals("2026-06", DateTimeUtils.offsetMonthKey("2026-08", -2))
    }

    @Test
    fun monthLabels_formatCorrectly() {
        assertEquals("Tháng 11/2026", DateTimeUtils.formatMonthTitle("2026-11"))
        assertEquals("Tháng 11", DateTimeUtils.shortMonthLabel("2026-11"))
        assertEquals("T11", DateTimeUtils.monthNumberLabel("2026-11"))
    }

    @Test
    fun currencyFormatter_switchesBetweenVndAndUsd() {
        CategoryUiHelper.activeCurrencyCode = "VND"
        assertEquals("1.500.000 đ", CategoryUiHelper.formatVnd(1_500_000.0))

        CategoryUiHelper.activeCurrencyCode = "USD"
        assertEquals("$60.00", CategoryUiHelper.formatVnd(1_500_000.0))
        assertEquals("-$2.00", CategoryUiHelper.formatVnd(-50_000.0))
    }

    @Test
    fun utcDateRange_convertsToOrderedLocalDayBounds() {
        val utcMidnight = 1_763_078_400_000L // 2025-11-14T00:00:00Z
        val start = DateTimeUtils.utcDateMillisToLocalStartOfDay(utcMidnight)
        val end = DateTimeUtils.utcDateMillisToLocalEndOfDay(utcMidnight)
        assertTrue(end > start)
        assertEquals(86_399_999L, end - start)
    }

    @Test
    fun customIncomeCategory_isPreservedOnAddAndUpdate() {
        val repo = TransactionRepository()
        repo.addCategory("Thưởng dự án", isExpense = false, iconName = "Gift")
        repo.addTransaction(
            title = "Thưởng Q4",
            amount = 2_000_000.0,
            isExpense = false,
            category = "Thưởng dự án",
            walletName = "Tiền mặt",
            note = "Thưởng quý"
        )
        assertEquals("Thưởng dự án", repo.transactions.first().categoryName)
    }

    @Test
    fun renamedBudgetCategory_isNotDoubleCountedInOtherBucket() {
        val repo = TransactionRepository()
        val foodCat = repo.categories.first { it.name == "Ăn uống" }
        repo.renameCategory(foodCat.id, "Đồ ăn")
        repo.addTransaction(
            title = "Phở sáng",
            amount = 50_000.0,
            isExpense = true,
            category = "Đồ ăn",
            walletName = "Tiền mặt",
            note = ""
        )
        val budgets = repo.getBudgetsForMonth(DateTimeUtils.currentMonthKey())
        val renamedBudget = budgets.first { it.categoryName == "Đồ ăn" }
        val otherBudget = budgets.first { it.categoryName == "Khác" }
        assertEquals(50_000.0, renamedBudget.usedAmount ?: 0.0, 0.01)
        assertEquals(0.0, otherBudget.usedAmount ?: 0.0, 0.01)
    }

    @Test
    fun detachUser_resetsAllSettingsAndCurrency() {
        val repo = TransactionRepository()
        repo.updateReminderSettings(true, 7, 15)
        repo.updateAlertAt80Percent(false)
        repo.updateAutoApplyNextMonth(false)
        repo.updateCurrencyCode("USD")
        repo.updateDarkMode(true)
        repo.updateDailyLimit(900_000.0)
        repo.updateUserAvatar("img:fake-avatar")

        repo.detachUser()

        assertFalse(repo.dailyReminderEnabled)
        assertEquals(20, repo.reminderHour)
        assertEquals(30, repo.reminderMinute)
        assertTrue(repo.alertAt80Percent)
        assertTrue(repo.autoApplyNextMonth)
        assertEquals("VND", repo.currencyCode)
        assertEquals("VND", CategoryUiHelper.activeCurrencyCode)
        assertFalse(repo.darkModeEnabled)
        assertEquals(500_000.0, repo.dailyLimit, 0.01)
        assertNull(repo.userAvatarData)
    }

    @Test
    fun deleteWallet_enforcesAtLeastOneWallet() {
        val repo = TransactionRepository()
        val extraErr = repo.addWallet("Ví Test Phụ", "Kiểm thử", 100_000.0, "wallet_default")
        assertNull(extraErr)

        while (repo.wallets.size > 1) {
            val victim = repo.wallets.last()
            assertNull(repo.deleteWallet(victim.id))
        }

        assertEquals(1, repo.wallets.size)
        val lastWalletErr = repo.deleteWallet(repo.wallets.first().id)
        assertNotNull(lastWalletErr)
        assertEquals(1, repo.wallets.size)
    }

    @Test
    fun categoryCrud_protectsOtherAndUpdatesRename() {
        val repo = TransactionRepository()
        val otherCat = repo.categories.first { it.name == "Khác" }
        assertNotNull(repo.deleteCategory(otherCat.id))

        assertNull(repo.addCategory("Thú cưng", true, "other"))
        val added = repo.categories.first { it.name == "Thú cưng" }
        assertNotNull(repo.addCategory("thú cưng", true, "other"))

        assertNull(repo.renameCategory(added.id, "Cún yêu", "other"))
        assertTrue(repo.categories.any { it.id == added.id && it.name == "Cún yêu" })
        assertNull(repo.deleteCategory(added.id))
        assertFalse(repo.categories.any { it.id == added.id })
    }

    @Test
    fun autoApplyNextMonthFalse_doesNotInheritModifiedCurrentMonthTargets() {
        val repo = TransactionRepository()
        val curKey = DateTimeUtils.currentMonthKey()
        val nextKey = DateTimeUtils.offsetMonthKey(curKey, 1)

        repo.updateAutoApplyNextMonth(false)
        repo.updateBudgetTarget(curKey, "Ăn uống", 9_500_000.0)

        val nextBudgets = repo.getBudgetsForMonth(nextKey)
        val nextFood = nextBudgets.first { it.categoryName == "Ăn uống" }
        assertNotEquals(9_500_000.0, nextFood.targetAmount ?: 0.0, 0.01)

        repo.updateAutoApplyNextMonth(true)
        val monthPlusTwo = DateTimeUtils.offsetMonthKey(curKey, 2)
        val inheritedFood = repo.getBudgetsForMonth(monthPlusTwo).first { it.categoryName == "Ăn uống" }
        assertEquals(nextFood.targetAmount ?: 0.0, inheritedFood.targetAmount ?: 0.0, 0.01)
    }

    @Test
    fun updateBudgetTarget_enforcesMinimumTenThousand() {
        val repo = TransactionRepository()
        val curKey = DateTimeUtils.currentMonthKey()
        repo.updateBudgetTarget(curKey, "Ăn uống", 500.0)
        val updated = repo.getBudgetsForMonth(curKey).first { it.categoryName == "Ăn uống" }
        assertEquals(10_000.0, updated.targetAmount ?: 0.0, 0.01)
    }

    @Test
    fun transactionFilterAll_includesOlderTransactionsAndPreservesPeriodOnAdvancedReset() {
        val vm = FinanceViewModel(
            mainDispatcher = kotlinx.coroutines.Dispatchers.Unconfined,
            runInitialSkeleton = false
        )
        val cal = java.util.Calendar.getInstance().apply {
            add(java.util.Calendar.MONTH, -3)
        }
        val oldTs = cal.timeInMillis
        vm.saveTransaction(
            title = "Chi 3 tháng trước",
            amount = 80_000.0,
            isExpense = true,
            category = "Ăn uống",
            walletName = vm.wallets.first().name ?: "Tiền mặt",
            note = "",
            timestampMillis = oldTs
        )

        vm.updateSelectedPeriod("Tháng này")
        assertFalse(vm.getFilteredTransactions().any { it.title == "Chi 3 tháng trước" })

        vm.updateSelectedPeriod("Tất cả")
        assertTrue(vm.getFilteredTransactions().any { it.title == "Chi 3 tháng trước" })

        vm.updateAdvancedFilters("Chi tiêu", "Tất cả", "Số tiền giảm dần")
        vm.resetOnlyAdvancedFilters()
        assertEquals("Tất cả", vm.selectedPeriod)
        assertEquals("Tất cả", vm.selectedTypeFilter)
        assertEquals("Mới nhất", vm.sortOrder)
    }

    @Test
    fun renamedAndDeletedCategories_propagateAcrossMonthsInBudgets() {
        val repo = TransactionRepository()
        val foodId = repo.categories.first { it.name == "Ăn uống" }.id
        val transportId = repo.categories.first { it.name == "Di chuyển" }.id
        assertNull(repo.renameCategory(foodId, "Ẩm thực", "food"))
        assertNull(repo.deleteCategory(transportId))

        val curKey = DateTimeUtils.currentMonthKey()
        val nextGoals = repo.getBudgetsForMonth(DateTimeUtils.offsetMonthKey(curKey, 1))
        val prevGoals = repo.getBudgetsForMonth(DateTimeUtils.offsetMonthKey(curKey, -1))

        assertTrue(nextGoals.any { it.categoryName == "Ẩm thực" })
        assertFalse(nextGoals.any { it.categoryName == "Ăn uống" })
        assertFalse(nextGoals.any { it.categoryName == "Di chuyển" })

        assertTrue(prevGoals.any { it.categoryName == "Ẩm thực" })
        assertFalse(prevGoals.any { it.categoryName == "Ăn uống" })
        assertFalse(prevGoals.any { it.categoryName == "Di chuyển" })
    }

    @Test
    fun deleteWalletAndCategory_resetsStaleViewModelFilters() {
        val vm = FinanceViewModel(
            mainDispatcher = kotlinx.coroutines.Dispatchers.Unconfined,
            runInitialSkeleton = false
        )
        assertTrue(vm.addWallet("Ví Tạm Xóa", "Thử", 50_000.0, "wallet_default"))
        assertTrue(vm.addCategory("Mục Tạm Xóa", true, "other"))

        vm.updateAdvancedFilters("Tất cả", "Ví Tạm Xóa", "Mới nhất")
        vm.updateSelectedCategoryFilter("Mục Tạm Xóa")
        assertEquals("Ví Tạm Xóa", vm.selectedWalletFilter)
        assertEquals("Mục Tạm Xóa", vm.selectedCategoryFilter)

        val walletId = vm.wallets.first { it.name == "Ví Tạm Xóa" }.id
        val categoryId = vm.categories.first { it.name == "Mục Tạm Xóa" }.id
        vm.deleteWallet(walletId)
        vm.deleteCategory(categoryId)

        assertEquals("Tất cả", vm.selectedWalletFilter)
        assertEquals("Tất cả", vm.selectedCategoryFilter)
    }

    @Test
    fun updateTransaction_movingToOver80PercentMonth_doesNotEmitFalseAlert() {
        val repo = TransactionRepository()
        val curKey = DateTimeUtils.currentMonthKey()
        val prevKey = DateTimeUtils.offsetMonthKey(curKey, -1)
        val walletName = repo.wallets.first().name ?: "Tiền mặt"

        val prevCal = java.util.Calendar.getInstance().apply {
            val parts = prevKey.split("-")
            set(parts[0].toInt(), parts[1].toInt() - 1, 15, 10, 0, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val prevTs = prevCal.timeInMillis

        repo.updateBudgetTarget(prevKey, "Ăn uống", 1_000_000.0)
        repo.addTransaction(
            title = "Chi nền 85%",
            amount = 850_000.0,
            isExpense = true,
            category = "Ăn uống",
            walletName = walletName,
            note = "",
            timestampMillis = prevTs
        )
        repo.addTransaction(
            title = "Chờ chuyển tháng",
            amount = 50_000.0,
            isExpense = true,
            category = "Ăn uống",
            walletName = walletName,
            note = ""
        )

        val movedId = repo.transactions.first { it.title == "Chờ chuyển tháng" }.id!!
        val alert = repo.updateTransaction(
            id = movedId,
            title = "Chờ chuyển tháng",
            amount = 50_000.0,
            isExpense = true,
            category = "Ăn uống",
            walletName = walletName,
            note = "",
            timestampMillis = prevTs
        )
        assertNull(alert)
    }

    @Test
    fun loadDemoSampleData_resetsStaleFilters() {
        val vm = FinanceViewModel(
            mainDispatcher = kotlinx.coroutines.Dispatchers.Unconfined,
            runInitialSkeleton = false
        )
        assertTrue(vm.addWallet("Ví Riêng", "", 10_000.0, "wallet_default"))
        assertTrue(vm.addCategory("Mục Riêng", true, "other"))
        vm.updateAdvancedFilters("Tất cả", "Ví Riêng", "Mới nhất")
        vm.updateSelectedCategoryFilter("Mục Riêng")

        vm.loadDemoSampleData()

        assertEquals("Tất cả", vm.selectedWalletFilter)
        assertEquals("Tất cả", vm.selectedCategoryFilter)
    }

    @Test
    fun addCategory_withCustomImageIcon_immediatelySyncsIconLookup() {
        val repo = TransactionRepository()
        val customIcon = "img:dGVzdF9jdXN0b21faWNvbg=="
        assertNull(repo.addCategory("Thú cưng", isExpense = true, iconName = customIcon))
        assertEquals(customIcon, CategoryUiHelper.resolveCategoryIconKey("Thú cưng"))
        assertEquals(customIcon, CategoryUiHelper.resolveCategoryIconKey("  Thú cưng  "))
    }

    @Test
    fun customExpenseCategory_appearsInBudgetsWithoutInflatingTotalOrFalseOverBudget() {
        val repo = TransactionRepository()
        val curKey = DateTimeUtils.currentMonthKey()
        val nextKey = DateTimeUtils.offsetMonthKey(curKey, 1)
        val initialTotalBudget = repo.getTotalMonthlyBudget(curKey)

        assertNull(repo.addCategory("Thú cưng", isExpense = true, iconName = "Pets"))
        repo.addTransaction(
            title = "Mua hạt cho mèo",
            amount = 250_000.0,
            isExpense = true,
            category = "Thú cưng",
            walletName = repo.wallets.first().name ?: "Tiền mặt",
            note = ""
        )

        val curBudgets = repo.getBudgetsForMonth(curKey)
        val nextBudgets = repo.getBudgetsForMonth(nextKey)
        val petGoal = curBudgets.firstOrNull { it.categoryName == "Thú cưng" }
        val otherGoal = curBudgets.firstOrNull { it.categoryName == "Khác" }

        assertNotNull(petGoal)
        assertEquals(0.0, petGoal!!.targetAmount ?: -1.0, 0.01)
        assertEquals(250_000.0, petGoal.usedAmount ?: 0.0, 0.01)
        assertEquals(0.0, otherGoal?.usedAmount ?: 0.0, 0.01)
        assertTrue(nextBudgets.any { it.categoryName == "Thú cưng" && (it.targetAmount ?: -1.0) == 0.0 })
        assertEquals(initialTotalBudget, repo.getTotalMonthlyBudget(curKey), 0.01)
        assertFalse(repo.generateInsights(curKey).any { it.contains("vượt ngân sách", ignoreCase = true) })

        repo.updateBudgetTarget(curKey, "Thú cưng", 600_000.0)
        val updatedPet = repo.getBudgetsForMonth(curKey).first { it.categoryName == "Thú cưng" }
        assertEquals(600_000.0, updatedPet.targetAmount ?: 0.0, 0.01)
        assertEquals(initialTotalBudget + 600_000.0, repo.getTotalMonthlyBudget(curKey), 0.01)
    }

    @Test
    fun deleteCategory_removesCustomCategoryFromIconMapAndBudgets() {
        val repo = TransactionRepository()
        val curKey = DateTimeUtils.currentMonthKey()
        assertNull(repo.addCategory("Sưu tầm", isExpense = true, iconName = "img:Y3VzdG9t"))
        assertEquals("img:Y3VzdG9t", CategoryUiHelper.categoryIconMap["Sưu tầm"])
        assertTrue(repo.getBudgetsForMonth(curKey).any { it.categoryName == "Sưu tầm" })

        val id = repo.categories.first { it.name == "Sưu tầm" }.id
        assertNull(repo.deleteCategory(id))
        assertFalse(CategoryUiHelper.categoryIconMap.containsKey("Sưu tầm"))
        assertFalse(repo.getBudgetsForMonth(curKey).any { it.categoryName == "Sưu tầm" })
    }

    @Test
    fun resetNextMonthPlan_resetsCustomCategoryToZeroAndDefaultsToPresetTargets() {
        val repo = TransactionRepository()
        val nextKey = DateTimeUtils.offsetMonthKey(DateTimeUtils.currentMonthKey(), 1)
        assertNull(repo.addCategory("Yoga", isExpense = true, iconName = "Fitness"))
        repo.updateBudgetTarget(nextKey, "Ăn uống", 4_000_000.0)
        repo.updateBudgetTarget(nextKey, "Yoga", 800_000.0)

        repo.resetNextMonthPlan(nextKey)

        val nextBudgets = repo.getBudgetsForMonth(nextKey)
        assertEquals(2_400_000.0, nextBudgets.first { it.categoryName == "Ăn uống" }.targetAmount ?: 0.0, 0.01)
        assertEquals(0.0, nextBudgets.first { it.categoryName == "Yoga" }.targetAmount ?: -1.0, 0.01)
    }

    @Test
    fun utcDateRangeHelpers_roundTripThroughLocalDayBounds() {
        val todayUtc = DateTimeUtils.todayUtcMidnight(0)
        val sevenDaysAgoUtc = DateTimeUtils.todayUtcMidnight(-6)
        val weekStartUtc = DateTimeUtils.startOfCurrentWeekUtcMidnight()

        val todayStart = DateTimeUtils.utcDateMillisToLocalStartOfDay(todayUtc)
        val todayEnd = DateTimeUtils.utcDateMillisToLocalEndOfDay(todayUtc)
        val sevenAgoStart = DateTimeUtils.utcDateMillisToLocalStartOfDay(sevenDaysAgoUtc)
        val weekStart = DateTimeUtils.utcDateMillisToLocalStartOfDay(weekStartUtc)

        assertTrue(todayEnd > todayStart)
        assertEquals(86_399_999L, todayEnd - todayStart)
        assertTrue(sevenAgoStart < todayStart)
        assertTrue(weekStart <= todayStart)
        assertTrue(DateTimeUtils.isToday(todayStart))
    }

    private class FakeLocalFinanceStore : LocalFinanceStore {
        val snapshots = mutableMapOf<String, LoadedUserData>()
        val pendingFlags = mutableMapOf<String, Boolean>()
        val deletes = mutableMapOf<String, MutableList<PendingDelete>>()
        val lastSynced = mutableMapOf<String, Long>()

        override fun loadSnapshot(uid: String): LocalUserSnapshot? {
            val data = snapshots[uid] ?: return null
            return LocalUserSnapshot(
                data = data,
                hasPendingSync = pendingFlags[uid] == true,
                pendingDeletes = deletes[uid]?.toList() ?: emptyList(),
                lastSyncedAt = lastSynced[uid] ?: 0L
            )
        }

        override fun saveFullSnapshot(uid: String, data: LoadedUserData, markPendingSync: Boolean) {
            snapshots[uid] = data
            pendingFlags[uid] = markPendingSync
            if (!markPendingSync) {
                deletes[uid]?.clear()
                lastSynced[uid] = System.currentTimeMillis()
            }
        }

        override fun recordPendingDeletes(uid: String, collection: String, docIds: List<String>) {
            val list = deletes.getOrPut(uid) { mutableListOf() }
            docIds.forEach { id ->
                val pd = PendingDelete(collection, id)
                if (pd !in list) list += pd
            }
        }

        override fun clearPendingSync(uid: String) {
            pendingFlags[uid] = false
            deletes[uid]?.clear()
            lastSynced[uid] = System.currentTimeMillis()
        }

        override fun clearUser(uid: String) {
            snapshots.remove(uid)
            pendingFlags.remove(uid)
            deletes.remove(uid)
            lastSynced.remove(uid)
        }
    }

    private class TestFirestoreDataSource(var isOnline: Boolean) : FirestoreDataSource() {
        var cloudData: LoadedUserData? = null
        var syncedCount = 0
        var lastSyncedDeletes: List<PendingDelete> = emptyList()

        override fun loadAll(uid: String, onComplete: (LoadedUserData?) -> Unit) {
            onComplete(if (isOnline) cloudData else null)
        }

        override fun seedInitialData(
            uid: String,
            transactions: List<TransactionItem>,
            wallets: List<WalletAccount>,
            categories: List<CategoryItem>,
            templates: List<QuickTemplate>,
            budgets: List<BudgetGoal>,
            notifications: List<AppNotification>,
            settingsMap: Map<String, Any>,
            onComplete: ((Boolean) -> Unit)?
        ) {
            if (isOnline) {
                cloudData = LoadedUserData(
                    seeded = true,
                    transactions = transactions,
                    wallets = wallets,
                    categories = categories,
                    templates = templates,
                    budgets = budgets,
                    notifications = notifications,
                    dailyReminderEnabled = settingsMap["dailyReminderEnabled"] as? Boolean ?: false,
                    reminderHour = settingsMap["reminderHour"] as? Int ?: 20,
                    reminderMinute = settingsMap["reminderMinute"] as? Int ?: 30,
                    alertAt80Percent = settingsMap["alertAt80Percent"] as? Boolean ?: true,
                    autoApplyNextMonth = settingsMap["autoApplyNextMonth"] as? Boolean ?: true,
                    currencyCode = settingsMap["currencyCode"] as? String ?: "VND",
                    darkModeEnabled = settingsMap["darkModeEnabled"] as? Boolean ?: false,
                    dailyLimit = settingsMap["dailyLimit"] as? Double ?: 500_000.0,
                    userAvatarData = (settingsMap["avatarData"] as? String)?.takeIf { it.isNotBlank() }
                )
            }
            onComplete?.invoke(isOnline)
        }

        override fun saveTransactionWithWallets(
            uid: String,
            item: TransactionItem,
            walletsToSave: List<WalletAccount>,
            onComplete: ((Boolean) -> Unit)?
        ) {
            onComplete?.invoke(isOnline)
        }

        override fun deleteTransactionWithWallets(
            uid: String,
            txId: String,
            walletsToSave: List<WalletAccount>,
            onComplete: ((Boolean) -> Unit)?
        ) {
            onComplete?.invoke(isOnline)
        }

        override fun saveSettings(uid: String, settingsMap: Map<String, Any>, onComplete: ((Boolean) -> Unit)?) {
            onComplete?.invoke(isOnline)
        }

        override fun saveNotification(uid: String, notification: AppNotification, onComplete: ((Boolean) -> Unit)?) {
            onComplete?.invoke(isOnline)
        }

        override fun syncLocalSnapshotToCloud(
            uid: String,
            data: LoadedUserData,
            settingsMap: Map<String, Any>,
            pendingDeletes: List<PendingDelete>,
            onComplete: (Boolean) -> Unit
        ) {
            if (isOnline) {
                syncedCount += 1
                lastSyncedDeletes = pendingDeletes
                cloudData = data
            }
            onComplete(isOnline)
        }
    }

    @Test
    fun offlineMutations_persistLocallyAndRestoreOffline_thenSyncWhenOnline() {
        val localStore = FakeLocalFinanceStore()
        val remote = TestFirestoreDataSource(isOnline = false)
        val uid = "user_offline_test"

        val repo1 = TransactionRepository(remote = remote, localStore = localStore)
        var finished = false
        repo1.attachUser(uid) { finished = true }
        assertTrue(finished)

        repo1.updateDarkMode(true)
        repo1.updateUserAvatar("img:bG9jYWxfYXZhdGFy")
        repo1.addTransaction(
            title = "Cơm trưa offline",
            amount = 45_000.0,
            isExpense = true,
            category = "Ăn uống",
            walletName = repo1.wallets.first().name ?: "Tiền mặt",
            note = "Ghi khi rớt mạng"
        )
        val addedTxId = repo1.transactions.first { it.title == "Cơm trưa offline" }.id!!

        repo1.addTransaction(
            title = "Khoản sẽ xóa offline",
            amount = 20_000.0,
            isExpense = true,
            category = "Ăn uống",
            walletName = repo1.wallets.first().name ?: "Tiền mặt",
            note = ""
        )
        val deletedTxId = repo1.transactions.first { it.title == "Khoản sẽ xóa offline" }.id!!
        repo1.deleteTransaction(deletedTxId)

        assertTrue(repo1.hasPendingCloudSync)
        val savedSnap = localStore.loadSnapshot(uid)
        assertNotNull(savedSnap)
        assertTrue(savedSnap!!.hasPendingSync)
        assertTrue(savedSnap.pendingDeletes.any { it == PendingDelete("transactions", deletedTxId) })

        // Khởi tạo lại repository trong trạng thái rớt mạng -> dữ liệu vẫn nạp đầy đủ từ localStore
        val repo2 = TransactionRepository(remote = remote, localStore = localStore)
        var repo2Finished = false
        repo2.attachUser(uid) { repo2Finished = true }
        assertTrue(repo2Finished)
        assertTrue(repo2.darkModeEnabled)
        assertEquals("img:bG9jYWxfYXZhdGFy", repo2.userAvatarData)
        assertTrue(repo2.transactions.any { it.id == addedTxId })
        assertFalse(repo2.transactions.any { it.id == deletedTxId })
        assertTrue(repo2.hasPendingCloudSync)

        // Khi có mạng trở lại -> syncPendingToCloud đẩy toàn bộ snapshot + pendingDeletes lên Firebase
        remote.isOnline = true
        var syncOk = false
        repo2.syncPendingToCloud { syncOk = it }
        assertTrue(syncOk)
        assertFalse(repo2.hasPendingCloudSync)
        assertEquals(1, remote.syncedCount)
        assertTrue(remote.lastSyncedDeletes.any { it == PendingDelete("transactions", deletedTxId) })
        assertTrue(remote.cloudData!!.transactions.any { it.id == addedTxId })
        assertFalse(localStore.loadSnapshot(uid)!!.hasPendingSync)
    }

    @Test
    fun firstLaunchOffline_persistsUnderLocalGuest_thenMigratesAndSyncsToRealUidWhenOnline() {
        val localStore = FakeLocalFinanceStore()
        val remote = TestFirestoreDataSource(isOnline = false)

        // 1. Lần mở app đầu tiên khi tắt mạng (uid = null) -> dùng LOCAL_OFFLINE_GUEST_UID
        val repo1 = TransactionRepository(remote = remote, localStore = localStore)
        var done1 = false
        repo1.attachUser(null) { done1 = true }
        assertTrue(done1)

        repo1.updateDarkMode(true)
        repo1.addTransaction(
            title = "Chi tiêu offline lần đầu",
            amount = 35_000.0,
            isExpense = true,
            category = "Ăn uống",
            walletName = repo1.wallets.first().name ?: "Tiền mặt",
            note = "Mở app chưa có mạng"
        )
        val offlineTxId = repo1.transactions.first { it.title == "Chi tiêu offline lần đầu" }.id!!
        repo1.addTransaction(
            title = "Xóa khi offline",
            amount = 15_000.0,
            isExpense = true,
            category = "Ăn uống",
            walletName = repo1.wallets.first().name ?: "Tiền mặt",
            note = ""
        )
        val deletedTxId = repo1.transactions.first { it.title == "Xóa khi offline" }.id!!
        repo1.deleteTransaction(deletedTxId)

        assertTrue(repo1.hasPendingCloudSync)
        assertNull(remote.cloudData)
        assertEquals(0, remote.syncedCount)
        assertNotNull(localStore.loadSnapshot(TransactionRepository.LOCAL_OFFLINE_GUEST_UID))

        // 2. Mở lại app vẫn tắt mạng -> khôi phục từ LOCAL_OFFLINE_GUEST_UID
        val repo2 = TransactionRepository(remote = remote, localStore = localStore)
        var done2 = false
        repo2.attachUser(null) { done2 = true }
        assertTrue(done2)
        assertTrue(repo2.darkModeEnabled)
        assertTrue(repo2.transactions.any { it.id == offlineTxId })
        assertFalse(repo2.transactions.any { it.id == deletedTxId })

        // 3. Có mạng trở lại & cấp được UID ẩn danh thật -> di chuyển dữ liệu và đồng bộ lên Firebase
        remote.isOnline = true
        val realUid = "real_anon_uid"
        var done3 = false
        repo2.attachUser(realUid, migrateOfflineGuest = true) { done3 = true }
        assertTrue(done3)
        assertFalse(repo2.hasPendingCloudSync)
        assertEquals(1, remote.syncedCount)
        assertTrue(remote.lastSyncedDeletes.any { it == PendingDelete("transactions", deletedTxId) })
        assertTrue(remote.cloudData!!.transactions.any { it.id == offlineTxId })
        assertTrue(remote.cloudData!!.darkModeEnabled)
        assertNull(localStore.loadSnapshot(TransactionRepository.LOCAL_OFFLINE_GUEST_UID))
        assertNotNull(localStore.loadSnapshot(realUid))

        // 4. Tài khoản cũ có sẵn dữ liệu trên cloud đăng nhập (migrateOfflineGuest = false) không bị ghi đè bởi dữ liệu offline khách
        val staleGuestStore = FakeLocalFinanceStore()
        val existingRemote = TestFirestoreDataSource(isOnline = false)
        val tempRepo = TransactionRepository(remote = existingRemote, localStore = staleGuestStore)
        tempRepo.attachUser(null) {}
        tempRepo.addTransaction("Dữ liệu khách offline", 12_000.0, true, "Ăn uống", tempRepo.wallets.first().name ?: "Tiền mặt", "")
        assertNotNull(staleGuestStore.loadSnapshot(TransactionRepository.LOCAL_OFFLINE_GUEST_UID))

        existingRemote.isOnline = true
        existingRemote.cloudData = LoadedUserData(
            seeded = true,
            transactions = listOf(TransactionItem(id = "cloud_tx_1", title = "Giao dịch trên cloud", amount = 99_000.0, isExpense = true, categoryName = "Ăn uống", walletName = "Tiền mặt", timestamp = System.currentTimeMillis())),
            wallets = listOf(WalletAccount("w1", "Tiền mặt", "Ví", 500_000.0, "Cash")),
            categories = listOf(CategoryItem("c1", "Ăn uống", true, "Fastfood")),
            templates = emptyList(),
            budgets = emptyList(),
            notifications = emptyList(),
            dailyReminderEnabled = false,
            reminderHour = 20,
            reminderMinute = 30,
            alertAt80Percent = true,
            autoApplyNextMonth = true,
            currencyCode = "VND"
        )
        val returningRepo = TransactionRepository(remote = existingRemote, localStore = staleGuestStore)
        var done4 = false
        returningRepo.attachUser("returning_real_uid", migrateOfflineGuest = false) { done4 = true }
        assertTrue(done4)
        assertEquals(0, existingRemote.syncedCount)
        assertTrue(returningRepo.transactions.any { it.id == "cloud_tx_1" })
        assertFalse(returningRepo.transactions.any { it.title == "Dữ liệu khách offline" })
    }
}
