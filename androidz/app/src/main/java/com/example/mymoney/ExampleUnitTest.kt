package com.example.mymoney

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
}
