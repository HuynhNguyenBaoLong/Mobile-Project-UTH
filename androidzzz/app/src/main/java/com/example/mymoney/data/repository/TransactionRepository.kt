package com.example.mymoney.data.repository

import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.snapshots.SnapshotStateList
import com.example.mymoney.data.model.BudgetGoal
import com.example.mymoney.data.model.CategoryItem
import com.example.mymoney.data.model.DailySpendBar
import com.example.mymoney.data.model.MonthlyStat
import com.example.mymoney.data.model.QuickTemplate
import com.example.mymoney.data.model.TransactionItem
import com.example.mymoney.data.model.WalletAccount
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Repository OOP quản lý Dữ liệu Giao dịch, Ví, Danh mục & Ngân sách trong Bộ nhớ (Reactive State)
class TransactionRepository {

    companion object {
        const val DAILY_LIMIT = 470000.0
        const val MONTHLY_BUDGET_DEFAULT = 7000000.0
        const val PREV_MONTH_EXPENSE = 6900000.0
    }

    // Danh sách Giao dịch (khớp số liệu thiết kế: Thu 20.000.000 đ, Chi 7.550.000 đ, Hôm nay 350.000 đ)
    val transactions: SnapshotStateList<TransactionItem> = mutableStateListOf(
        TransactionItem(
            id = "t1",
            title = "Cà phê Highlands",
            amount = 65000.0,
            isExpense = true,
            categoryName = "Ăn uống",
            walletName = "Ví MoMo",
            dateGroup = "Hôm nay, 13/11",
            time = "08:30",
            date = "Hôm nay • 08:30",
            note = "Cà phê sáng cùng bạn"
        ),
        TransactionItem(
            id = "t2",
            title = "Siêu thị WinMart",
            amount = 285000.0,
            isExpense = true,
            categoryName = "Mua sắm",
            walletName = "Thẻ Vietcombank",
            dateGroup = "Hôm nay, 13/11",
            time = "10:15",
            date = "Hôm nay • 10:15",
            note = "Mua thực phẩm tuần"
        ),
        TransactionItem(
            id = "t3",
            title = "Lương tháng 11",
            amount = 15000000.0,
            isExpense = false,
            categoryName = "Thu nhập",
            walletName = "Thẻ Vietcombank",
            dateGroup = "Hôm qua, 12/11",
            time = "18:00",
            date = "Hôm qua • 18:00",
            note = "Lương chuyển khoản"
        ),
        TransactionItem(
            id = "t4",
            title = "Grab đi làm",
            amount = 42000.0,
            isExpense = true,
            categoryName = "Di chuyển",
            walletName = "Ví MoMo",
            dateGroup = "Hôm qua, 12/11",
            time = "07:30",
            date = "Hôm qua • 07:30",
            note = "Xe ôm công nghệ"
        ),
        TransactionItem(
            id = "t5",
            title = "Ăn tối gia đình",
            amount = 350000.0,
            isExpense = true,
            categoryName = "Ăn uống",
            walletName = "Tiền mặt",
            dateGroup = "Hôm qua, 12/11",
            time = "19:45",
            date = "Hôm qua • 19:45",
            note = "Bữa tối cuối ngày"
        ),
        TransactionItem(
            id = "t6",
            title = "Thưởng dự án Q4",
            amount = 5000000.0,
            isExpense = false,
            categoryName = "Thu nhập",
            walletName = "Thẻ Vietcombank",
            dateGroup = "10/11/2025",
            time = "15:00",
            date = "10/11/2025 • 15:00",
            note = "Thưởng hoàn thành dự án"
        ),
        TransactionItem(
            id = "t7",
            title = "Tiền điện & Internet T11",
            amount = 1200000.0,
            isExpense = true,
            categoryName = "Hóa đơn",
            walletName = "Thẻ Vietcombank",
            dateGroup = "08/11/2025",
            time = "09:20",
            date = "08/11/2025 • 09:20",
            note = "Thanh toán hóa đơn định kỳ"
        ),
        TransactionItem(
            id = "t8",
            title = "Chi tiêu ăn uống đầu tháng",
            amount = 2235000.0,
            isExpense = true,
            categoryName = "Ăn uống",
            walletName = "Ví MoMo",
            dateGroup = "06/11/2025",
            time = "12:10",
            date = "06/11/2025 • 12:10",
            note = "Tổng hợp bữa ăn & đặt món"
        ),
        TransactionItem(
            id = "t9",
            title = "Mua sắm đồ dùng tháng 11",
            amount = 1565000.0,
            isExpense = true,
            categoryName = "Mua sắm",
            walletName = "Thẻ Vietcombank",
            dateGroup = "05/11/2025",
            time = "17:00",
            date = "05/11/2025 • 17:00",
            note = "Đồ gia dụng & cá nhân"
        ),
        TransactionItem(
            id = "t10",
            title = "Xăng xe & di chuyển T11",
            amount = 858000.0,
            isExpense = true,
            categoryName = "Di chuyển",
            walletName = "Tiền mặt",
            dateGroup = "04/11/2025",
            time = "08:00",
            date = "04/11/2025 • 08:00",
            note = "Chi phí đi lại trong tháng"
        ),
        TransactionItem(
            id = "t11",
            title = "Chi phí phát sinh tháng 11",
            amount = 950000.0,
            isExpense = true,
            categoryName = "Khác",
            walletName = "Tiền mặt",
            dateGroup = "03/11/2025",
            time = "14:20",
            date = "03/11/2025 • 14:20",
            note = "Hiếu hỉ & chi tiêu vặt"
        )
    )

    // Danh sách Ví (Tổng = 12.450.000 đ)
    val wallets: SnapshotStateList<WalletAccount> = mutableStateListOf(
        WalletAccount("w1", "Ví MoMo", "Ví điện tử • Đang dùng chính", 2450000.0, "Wallet"),
        WalletAccount("w2", "Thẻ Vietcombank", "Ngân hàng • Liên kết tự động", 8200000.0, "CreditCard"),
        WalletAccount("w3", "Tiền mặt", "Ví tiêu vặt hằng ngày", 1800000.0, "Cash"),
        WalletAccount("w4", "Sổ tiết kiệm", "Tài khoản tích lũy • Kỳ hạn 6 tháng", 0.0, "Savings")
    )

    // Danh sách 8 danh mục chi tiêu + Thu nhập
    val categories: SnapshotStateList<CategoryItem> = mutableStateListOf(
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

    // Mẫu thường dùng
    val quickTemplates: SnapshotStateList<QuickTemplate> = mutableStateListOf(
        QuickTemplate("qt1", "Cơm trưa", 55000.0, "Ăn uống", "Ví MoMo", "Cơm trưa văn phòng"),
        QuickTemplate("qt2", "Cà phê", 65000.0, "Ăn uống", "Ví MoMo", "Cà phê sáng"),
        QuickTemplate("qt3", "Đổ xăng", 100000.0, "Di chuyển", "Tiền mặt", "Đổ xăng xe máy"),
        QuickTemplate("qt4", "Gửi xe", 10000.0, "Di chuyển", "Tiền mặt", "Vé gửi xe")
    )

    // Danh sách Ngân sách (Tổng T11 target = 7.000.000 đ, Đã dùng = 7.550.000 đ, T10 = 6.900.000 đ)
    val budgetGoals: SnapshotStateList<BudgetGoal> = mutableStateListOf(
        BudgetGoal(
            id = "b1",
            categoryName = "Ăn uống",
            targetAmount = 2400000.0,
            usedAmount = 2650000.0,
            monthYear = "Tháng 11/2025",
            prevMonthAmount = 2300000.0,
            nextMonthTarget = 2400000.0,
            recommendationNote = "Hạn chế đặt đồ ăn ngoài, ưu tiên nấu ăn tại nhà"
        ),
        BudgetGoal(
            id = "b2",
            categoryName = "Mua sắm",
            targetAmount = 1500000.0,
            usedAmount = 1850000.0,
            monthYear = "Tháng 11/2025",
            prevMonthAmount = 1550000.0,
            nextMonthTarget = 1500000.0,
            recommendationNote = "Lập danh sách trước khi mua, tránh mua sắm ngẫu hứng"
        ),
        BudgetGoal(
            id = "b3",
            categoryName = "Hóa đơn",
            targetAmount = 1200000.0,
            usedAmount = 1200000.0,
            monthYear = "Tháng 11/2025",
            prevMonthAmount = 1200000.0,
            nextMonthTarget = 1200000.0,
            recommendationNote = "Giữ nguyên định mức hóa đơn cố định"
        ),
        BudgetGoal(
            id = "b4",
            categoryName = "Di chuyển",
            targetAmount = 1000000.0,
            usedAmount = 900000.0,
            monthYear = "Tháng 11/2025",
            prevMonthAmount = 950000.0,
            nextMonthTarget = 1000000.0,
            recommendationNote = "Dự phòng +100.000 đ cho đi lại cuối năm"
        ),
        BudgetGoal(
            id = "b5",
            categoryName = "Khác",
            targetAmount = 900000.0,
            usedAmount = 950000.0,
            monthYear = "Tháng 11/2025",
            prevMonthAmount = 900000.0,
            nextMonthTarget = 900000.0,
            recommendationNote = "Kiểm soát các khoản chi vặt phát sinh"
        )
    )

    // Thêm giao dịch mới vào hệ thống
    fun addTransaction(
        title: String,
        amount: Double,
        isExpense: Boolean,
        category: String,
        walletName: String,
        note: String,
        dateGroup: String = "Hôm nay, 13/11"
    ) {
        if (amount <= 0.0) return
        val nowTime = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
        val resolvedCategory = if (!isExpense && category !in listOf("Thu nhập", "Khác")) "Thu nhập" else category
        val dayPrefix = if (dateGroup.startsWith("Hôm qua")) "Hôm qua" else if (dateGroup.startsWith("Hôm nay")) "Hôm nay" else dateGroup
        val newItem = TransactionItem(
            id = "t_${System.currentTimeMillis()}",
            title = title.ifBlank { if (isExpense) resolvedCategory else "Thu nhập mới" },
            amount = amount,
            isExpense = isExpense,
            categoryName = resolvedCategory,
            walletName = walletName,
            dateGroup = dateGroup,
            time = nowTime,
            date = "$dayPrefix • $nowTime",
            note = note
        )
        transactions.add(0, newItem)

        // Cập nhật số dư Ví tương ứng
        val walletIndex = wallets.indexOfFirst { it.name == walletName }
        if (walletIndex != -1) {
            val wallet = wallets[walletIndex]
            val currentBalance = wallet.balance ?: 0.0
            val newBalance = if (isExpense) currentBalance - amount else currentBalance + amount
            wallets[walletIndex] = wallet.copy(balance = newBalance)
        }

        // Nếu là chi tiêu, cập nhật hạn mức ngân sách của danh mục (hoặc gom vào Khác nếu là danh mục mở rộng)
        if (isExpense) {
            val budgetIndex = budgetGoals.indexOfFirst { it.categoryName == resolvedCategory }
                .takeIf { it != -1 }
                ?: budgetGoals.indexOfFirst { it.categoryName == "Khác" }
            if (budgetIndex != -1) {
                val budget = budgetGoals[budgetIndex]
                val currentUsed = budget.usedAmount ?: 0.0
                budgetGoals[budgetIndex] = budget.copy(usedAmount = currentUsed + amount)
            }
        }
    }

    fun deleteTransaction(id: String?) {
        if (id.isNullOrBlank()) return
        val index = transactions.indexOfFirst { it.id == id }
        if (index == -1) return
        val removed = transactions.removeAt(index)
        val amount = removed.amount ?: 0.0
        val isExpense = removed.isExpense ?: true

        val walletIndex = wallets.indexOfFirst { it.name == removed.walletName }
        if (walletIndex != -1) {
            val wallet = wallets[walletIndex]
            val currentBalance = wallet.balance ?: 0.0
            val restored = if (isExpense) currentBalance + amount else currentBalance - amount
            wallets[walletIndex] = wallet.copy(balance = restored)
        }

        if (isExpense) {
            val budgetIndex = budgetGoals.indexOfFirst { it.categoryName == removed.categoryName }
                .takeIf { it != -1 }
                ?: budgetGoals.indexOfFirst { it.categoryName == "Khác" }
            if (budgetIndex != -1) {
                val budget = budgetGoals[budgetIndex]
                val currentUsed = budget.usedAmount ?: 0.0
                budgetGoals[budgetIndex] = budget.copy(usedAmount = (currentUsed - amount).coerceAtLeast(0.0))
            }
        }
    }

    fun updateWalletBalance(walletId: String?, newBalance: Double) {
        if (walletId.isNullOrBlank()) return
        val index = wallets.indexOfFirst { it.id == walletId }
        if (index != -1) {
            wallets[index] = wallets[index].copy(balance = newBalance.coerceAtLeast(0.0))
        }
    }

    fun addWallet(name: String, subtitle: String, balance: Double) {
        val cleanName = name.trim()
        if (cleanName.isBlank()) return
        wallets.add(
            WalletAccount(
                id = "w_${System.currentTimeMillis()}",
                name = cleanName,
                subtitle = subtitle.ifBlank { "Tài khoản cá nhân" },
                balance = balance.coerceAtLeast(0.0),
                iconName = "Wallet"
            )
        )
    }

    fun addCategory(name: String, isExpense: Boolean) {
        val cleanName = name.trim()
        if (cleanName.isBlank() || categories.any { it.name.equals(cleanName, ignoreCase = true) }) return
        categories.add(
            CategoryItem(
                id = "c_${System.currentTimeMillis()}",
                name = cleanName,
                isExpense = isExpense,
                iconName = "MoreHoriz"
            )
        )
    }

    fun updateCurrentMonthTarget(categoryName: String, newTarget: Double) {
        val index = budgetGoals.indexOfFirst { it.categoryName == categoryName }
        if (index != -1) {
            budgetGoals[index] = budgetGoals[index].copy(targetAmount = newTarget.coerceAtLeast(0.0))
        }
    }

    fun addQuickTemplate(title: String, amount: Double, category: String, wallet: String) {
        val cleanTitle = title.trim()
        if (cleanTitle.isBlank() || amount <= 0.0) return
        quickTemplates.add(
            QuickTemplate(
                id = "qt_${System.currentTimeMillis()}",
                title = cleanTitle,
                amount = amount,
                categoryName = category,
                walletName = wallet,
                note = cleanTitle
            )
        )
    }

    fun updateNextMonthTarget(categoryName: String, newTarget: Double) {
        val index = budgetGoals.indexOfFirst { it.categoryName == categoryName }
        if (index != -1) {
            val item = budgetGoals[index]
            budgetGoals[index] = item.copy(nextMonthTarget = newTarget.coerceAtLeast(0.0))
        }
    }

    fun resetNextMonthPlan() {
        val defaults = mapOf(
            "Ăn uống" to 2400000.0,
            "Mua sắm" to 1500000.0,
            "Hóa đơn" to 1200000.0,
            "Di chuyển" to 1000000.0,
            "Khác" to 900000.0
        )
        for (i in budgetGoals.indices) {
            val goal = budgetGoals[i]
            val defaultVal = defaults[goal.categoryName] ?: goal.targetAmount ?: 0.0
            budgetGoals[i] = goal.copy(nextMonthTarget = defaultVal)
        }
    }

    // Áp dụng mục tiêu kế hoạch tháng sau thành hạn mức hiện tại nếu người dùng chọn lưu
    fun applyNextMonthPlanToBudgetTargets() {
        for (i in budgetGoals.indices) {
            val goal = budgetGoals[i]
            val nextVal = goal.nextMonthTarget ?: goal.targetAmount ?: 0.0
            budgetGoals[i] = goal.copy(targetAmount = nextVal)
        }
    }

    fun getTotalIncome(): Double {
        return transactions.filter { it.isExpense == false }.sumOf { it.amount ?: 0.0 }
    }

    fun getTotalExpense(): Double {
        return transactions.filter { it.isExpense == true }.sumOf { it.amount ?: 0.0 }
    }

    fun getTodayExpense(): Double {
        return transactions
            .filter {
                it.isExpense == true && (
                    it.dateGroup?.startsWith("Hôm nay") == true ||
                        it.date?.contains("Hôm nay") == true
                    )
            }
            .sumOf { it.amount ?: 0.0 }
    }

    fun getTotalBalance(): Double {
        return wallets.sumOf { it.balance ?: 0.0 }
    }

    fun getTotalMonthlyBudget(): Double {
        return budgetGoals.sumOf { it.targetAmount ?: 0.0 }.takeIf { it > 0 } ?: MONTHLY_BUDGET_DEFAULT
    }

    fun getTotalNextMonthBudget(): Double {
        return budgetGoals.sumOf { it.nextMonthTarget ?: 0.0 }
    }

    fun getWeeklySpendBars(): List<DailySpendBar> {
        val todayTotal = getTodayExpense()
        val maxVal = maxOf(420000.0, todayTotal)
        return listOf(
            DailySpendBar("T2", 180000.0, (180000.0 / maxVal).toFloat().coerceIn(0.15f, 1f), false),
            DailySpendBar("T3", 250000.0, (250000.0 / maxVal).toFloat().coerceIn(0.15f, 1f), false),
            DailySpendBar("T4", 120000.0, (120000.0 / maxVal).toFloat().coerceIn(0.15f, 1f), false),
            DailySpendBar("T5", 340000.0, (340000.0 / maxVal).toFloat().coerceIn(0.15f, 1f), false),
            DailySpendBar("T6", 290000.0, (290000.0 / maxVal).toFloat().coerceIn(0.15f, 1f), false),
            DailySpendBar("T7", 320000.0, (320000.0 / maxVal).toFloat().coerceIn(0.15f, 1f), false),
            DailySpendBar("CN", todayTotal, (todayTotal / maxVal).toFloat().coerceIn(0.15f, 1f), true)
        )
    }

    fun getSevenDayTotal(): Double {
        return getWeeklySpendBars().sumOf { it.amount ?: 0.0 }
    }

    fun getThreeMonthComparison(): List<MonthlyStat> {
        val currentExpense = getTotalExpense()
        return listOf(
            MonthlyStat("Tháng 9", 6.4f, 6400000.0, false),
            MonthlyStat("Tháng 10", 6.9f, PREV_MONTH_EXPENSE, false),
            MonthlyStat("Tháng 11", (currentExpense / 1_000_000.0).toFloat(), currentExpense, true)
        )
    }
}
