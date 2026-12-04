package com.example.mymoney.ui.screens.tabs

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Build
import androidx.core.app.ActivityCompat
import androidx.core.net.toUri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.mymoney.data.model.CategoryItem
import com.example.mymoney.data.model.UserProfile
import com.example.mymoney.data.model.WalletAccount
import com.example.mymoney.notification.ReminderScheduler
import com.example.mymoney.util.CustomIconCodec
import com.example.mymoney.util.VcnFeedbackManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.mymoney.ui.components.CategoryUiHelper
import com.example.mymoney.ui.components.VcnDialogActionRow
import com.example.mymoney.ui.components.VcnDialogButtonShape
import com.example.mymoney.ui.components.VcnPopupDialog
import com.example.mymoney.ui.components.VcnUserAvatar
import com.example.mymoney.ui.components.VcnVisualBadge
import com.example.mymoney.ui.screens.dialogs.AccountSettingsDialog
import com.example.mymoney.ui.screens.dialogs.CategoryEditorDialog
import com.example.mymoney.ui.screens.dialogs.CategoryManagerDialog
import com.example.mymoney.ui.screens.dialogs.CurrencySettingsDialog
import com.example.mymoney.ui.screens.dialogs.HelpAndFeedbackDialog
import com.example.mymoney.ui.screens.dialogs.ReminderTimePickerDialog
import com.example.mymoney.ui.screens.dialogs.TransferWalletDialog
import com.example.mymoney.ui.screens.dialogs.WalletEditorDialog
import com.example.mymoney.ui.screens.dialogs.WalletListDialog
import com.example.mymoney.ui.theme.*
import com.example.mymoney.ui.viewmodel.FinanceViewModel
import java.util.Locale

@Composable
fun SettingsScreen(
    userProfile: UserProfile?,
    financeViewModel: FinanceViewModel,
    onOpenAuth: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenPrintPreview: () -> Unit,
    onOpenNextMonthPlan: () -> Unit,
    onOpenLogout: () -> Unit,
    onReplayOnboarding: () -> Unit = {},
    isRealLoggedIn: Boolean = !userProfile?.email.isNullOrBlank(),
    onUpdateDisplayName: (String, (Boolean) -> Unit) -> Unit = { _, done -> done(false) },
    onSendPasswordReset: ((Boolean) -> Unit) -> Unit = { done -> done(false) },
    onSyncNow: () -> Unit = { financeViewModel.syncPendingToCloud(showFeedbackOnResult = true) }
) {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    val avatarPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val encoded = withContext(Dispatchers.IO) {
                    CustomIconCodec.encodeAvatarUriToString(context, uri)
                }
                if (encoded != null) {
                    financeViewModel.updateUserAvatar(encoded)
                } else {
                    financeViewModel.showFeedback("Không thể đọc ảnh này. Vui lòng chọn file PNG/JPG khác.")
                }
            }
        }
    }
    var hasNotificationPermission by remember {
        mutableStateOf(ReminderScheduler.hasNotificationPermission(context))
    }
    var pendingTestNotification by remember { mutableStateOf(false) }

    // Tự động cập nhật lại trạng thái quyền thông báo khi quay lại từ Cài đặt Android
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val granted = ReminderScheduler.hasNotificationPermission(context)
                hasNotificationPermission = granted
                if (!granted && financeViewModel.dailyReminderEnabled) {
                    ReminderScheduler.cancelReminder(context)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val effectiveReminderEnabled = financeViewModel.dailyReminderEnabled && hasNotificationPermission
    val appVersion = remember(context) {
        try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.0.0"
        } catch (_: Exception) {
            "1.0.0"
        }
    }
    val isLoggedIn = isRealLoggedIn
    val totalBalance = financeViewModel.getTotalBalance()
    val displayName = userProfile?.displayName?.takeIf { it.isNotBlank() }
        ?: if (isLoggedIn) "Người dùng VCN" else "Khách VCN"
    val displayEmail = userProfile?.email?.takeIf { it.isNotBlank() }
        ?: "Chế độ khách • Đồng bộ ẩn danh"

    var showAccountDialog by remember { mutableStateOf(false) }
    var showAllWalletsDialog by remember { mutableStateOf(false) }
    var editingWallet by remember { mutableStateOf<WalletAccount?>(null) }
    var deletingWallet by remember { mutableStateOf<WalletAccount?>(null) }
    var showAddWalletDialog by remember { mutableStateOf(false) }

    var showCategoryDialog by remember { mutableStateOf(false) }
    var showAddCategoryDialog by remember { mutableStateOf(false) }
    var renamingCategory by remember { mutableStateOf<CategoryItem?>(null) }
    var deletingCategory by remember { mutableStateOf<CategoryItem?>(null) }

    var showLanguageCurrencyDialog by remember { mutableStateOf(false) }
    var showHelpDialog by remember { mutableStateOf(false) }
    var showSecurityInfoDialog by remember { mutableStateOf(false) }
    var showTransferDialog by remember { mutableStateOf(false) }
    var showConfirmClearDataDialog by remember { mutableStateOf(false) }
    var showConfirmLoadSampleDialog by remember { mutableStateOf(false) }
    var showReminderTimeDialog by remember { mutableStateOf(false) }
    var pendingReminderTime by remember { mutableStateOf<Pair<Int, Int>?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val pending = pendingReminderTime
        val shouldTest = pendingTestNotification
        pendingReminderTime = null
        pendingTestNotification = false
        val actuallyAllowed = granted && ReminderScheduler.hasNotificationPermission(context)
        hasNotificationPermission = actuallyAllowed
        if (actuallyAllowed) {
            VcnFeedbackManager.playSuccess(view)
            val targetHour = pending?.first ?: financeViewModel.reminderHour
            val targetMinute = pending?.second ?: financeViewModel.reminderMinute
            if (shouldTest) {
                ReminderScheduler.sendTestNotification(context)
                financeViewModel.showFeedback("Đã gửi thử thông báo! Kiểm tra thanh trạng thái nhé")
            } else if (pending != null) {
                financeViewModel.updateReminderTime(targetHour, targetMinute)
            } else {
                financeViewModel.toggleDailyReminder(true)
                financeViewModel.showFeedback(
                    String.format(
                        Locale.US,
                        "Đã bật nhắc nhở hằng ngày lúc %02d:%02d",
                        targetHour,
                        targetMinute
                    )
                )
            }
            if (financeViewModel.dailyReminderEnabled || pending != null || !shouldTest) {
                ReminderScheduler.scheduleDailyReminder(context, targetHour, targetMinute)
            }
        } else {
            VcnFeedbackManager.playDelete(view)
            financeViewModel.toggleDailyReminder(false)
            ReminderScheduler.cancelReminder(context)
            val activity = context as? Activity
            val permanentlyDenied = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                activity != null &&
                !ActivityCompat.shouldShowRequestPermissionRationale(
                    activity,
                    Manifest.permission.POST_NOTIFICATIONS
                )
            if (permanentlyDenied) {
                financeViewModel.showFeedback("Thông báo đang bị chặn trong Cài đặt máy — đang mở Cài đặt ứng dụng...")
                ReminderScheduler.openAppNotificationSettings(context)
            } else {
                financeViewModel.showFeedback("Bạn chưa cấp quyền thông báo nên nhắc nhở vẫn đang tắt")
            }
        }
    }

    fun enableAndScheduleReminder(hour: Int, minute: Int, isTimeChange: Boolean) {
        val allowed = ReminderScheduler.hasNotificationPermission(context)
        hasNotificationPermission = allowed
        if (allowed) {
            VcnFeedbackManager.playToggle(view)
            if (isTimeChange) {
                financeViewModel.updateReminderTime(hour, minute)
            } else {
                financeViewModel.toggleDailyReminder(true)
                financeViewModel.showFeedback(
                    String.format(
                        Locale.US,
                        "Đã bật nhắc nhở hằng ngày lúc %02d:%02d",
                        hour,
                        minute
                    )
                )
            }
            ReminderScheduler.scheduleDailyReminder(context, hour, minute)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pendingReminderTime = if (isTimeChange) hour to minute else null
            pendingTestNotification = false
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            financeViewModel.showFeedback("Thông báo ứng dụng đang bị tắt trong Cài đặt Android")
            ReminderScheduler.openAppNotificationSettings(context)
        }
    }

    fun triggerTestNotification() {
        val allowed = ReminderScheduler.hasNotificationPermission(context)
        hasNotificationPermission = allowed
        if (allowed) {
            val sent = ReminderScheduler.sendTestNotification(context)
            if (sent) {
                VcnFeedbackManager.playSuccess(view)
                financeViewModel.showFeedback("Đã gửi thử thông báo! Kiểm tra thanh trạng thái nhé")
            } else {
                financeViewModel.showFeedback("Không thể gửi thông báo, hãy kiểm tra quyền trong Cài đặt")
            }
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pendingTestNotification = true
            pendingReminderTime = null
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            financeViewModel.showFeedback("Hãy bật quyền thông báo cho VCN trong Cài đặt máy")
            ReminderScheduler.openAppNotificationSettings(context)
        }
    }

    if (showReminderTimeDialog) {
        ReminderTimePickerDialog(
            initialHour = financeViewModel.reminderHour,
            initialMinute = financeViewModel.reminderMinute,
            onConfirm = { hour, minute ->
                showReminderTimeDialog = false
                enableAndScheduleReminder(hour, minute, isTimeChange = true)
            },
            onTestNotification = { triggerTestNotification() },
            onDismiss = { showReminderTimeDialog = false }
        )
    }

    // 1. Dialog tài khoản: đổi ảnh đại diện, đổi tên hiển thị & gửi email đổi mật khẩu
    if (showAccountDialog && isLoggedIn) {
        AccountSettingsDialog(
            currentName = userProfile?.displayName.orEmpty(),
            email = userProfile?.email.orEmpty(),
            avatarData = financeViewModel.userAvatarData,
            onPickAvatar = {
                VcnFeedbackManager.playTap(view)
                avatarPickerLauncher.launch("image/*")
            },
            onRemoveAvatar = {
                financeViewModel.updateUserAvatar(null)
            },
            onSaveName = onUpdateDisplayName,
            onSendPasswordReset = onSendPasswordReset,
            onDismiss = { showAccountDialog = false }
        )
    }

    // 2. Cửa sổ lớn danh sách ví đầy đủ (mở khi bấm Tổng số dư hoặc Quản lý)
    if (showAllWalletsDialog) {
        WalletListDialog(
            wallets = financeViewModel.wallets,
            totalBalance = totalBalance,
            transactionCountForWallet = { walletName ->
                financeViewModel.transactions.count { it.walletName == walletName }
            },
            onEditWallet = { wallet ->
                editingWallet = wallet
            },
            onRequestDeleteWallet = { wallet, txCount ->
                if (txCount > 0) {
                    financeViewModel.deleteWallet(wallet.id)
                } else {
                    deletingWallet = wallet
                }
            },
            onTransferWallets = {
                showAllWalletsDialog = false
                showTransferDialog = true
            },
            onAddWallet = {
                showAddWalletDialog = true
            },
            onDismiss = { showAllWalletsDialog = false }
        )
    }

    // 3. Cửa sổ lớn sửa ví: đổi tên, mô tả, số dư, chọn icon & xóa ví
    if (editingWallet != null) {
        val w = editingWallet!!
        val linkedTxCount = financeViewModel.transactions.count { it.walletName == w.name }
        WalletEditorDialog(
            wallet = w,
            linkedTxCount = linkedTxCount,
            existingWalletNames = financeViewModel.wallets
                .filter { it.id != w.id }
                .mapNotNull { it.name },
            onSave = { newName, newSub, newBalance, newIcon ->
                val balanceChanged = newBalance != (w.balance ?: 0.0)
                val infoChanged = newName != (w.name ?: "") ||
                    newSub != (w.subtitle ?: "") ||
                    newIcon != (w.iconName ?: "Wallet")
                val renamedOk = if (infoChanged) {
                    financeViewModel.renameWallet(w.id, newName, newSub, newIcon)
                } else {
                    true
                }
                if (renamedOk) {
                    if (balanceChanged) {
                        financeViewModel.updateWalletBalance(w.id, newBalance)
                    }
                    editingWallet = null
                }
            },
            onRequestDelete = {
                if (linkedTxCount > 0) {
                    financeViewModel.deleteWallet(w.id)
                } else {
                    deletingWallet = w
                }
            },
            onDismiss = { editingWallet = null }
        )
    }

    // Xác nhận xóa ví (chỉ hiện khi ví không còn giao dịch)
    if (deletingWallet != null) {
        val w = deletingWallet!!
        VcnPopupDialog(
            title = "Xóa ví \"${w.name ?: "Ví"}\"?",
            subtitle = "Hành động không thể hoàn tác",
            icon = Icons.Default.DeleteOutline,
            iconBg = VcnRedBg,
            iconTint = VcnRed,
            onDismiss = { deletingWallet = null },
            footer = {
                VcnDialogActionRow(
                    dismissLabel = "Hủy",
                    confirmLabel = "Xóa ví",
                    confirmColor = VcnRed,
                    onDismiss = { deletingWallet = null },
                    onConfirm = {
                        financeViewModel.deleteWallet(w.id)
                        if (editingWallet?.id == w.id) editingWallet = null
                        deletingWallet = null
                    }
                )
            }
        ) {
            Text(
                text = "Ví này chưa có giao dịch liên kết. Bạn có chắc muốn xóa ví khỏi danh sách không?",
                style = MaterialTheme.typography.bodySmall,
                color = VcnTextSecondary
            )
        }
    }

    // 4. Cửa sổ lớn thêm ví mới kèm kho 18 biểu tượng
    if (showAddWalletDialog) {
        WalletEditorDialog(
            wallet = null,
            existingWalletNames = financeViewModel.wallets.mapNotNull { it.name },
            onSave = { name, sub, balance, icon ->
                val added = financeViewModel.addWallet(
                    name = name,
                    subtitle = sub,
                    balance = balance,
                    iconName = icon
                )
                if (added) {
                    showAddWalletDialog = false
                }
            },
            onDismiss = { showAddWalletDialog = false }
        )
    }

    // 5. Cửa sổ lớn quản lý danh mục (thêm, sửa tên & icon, xóa có chặn nếu còn giao dịch)
    if (showCategoryDialog) {
        CategoryManagerDialog(
            categories = financeViewModel.categories,
            transactionCountForCategory = { catName ->
                financeViewModel.transactions.count { it.categoryName == catName }
            },
            onRequestAdd = {
                showAddCategoryDialog = true
            },
            onRequestEdit = { cat ->
                renamingCategory = cat
            },
            onRequestDelete = { cat, txCount ->
                if (txCount > 0) {
                    financeViewModel.deleteCategory(cat.id)
                } else {
                    deletingCategory = cat
                }
            },
            onDismiss = { showCategoryDialog = false }
        )
    }

    // Cửa sổ lớn thêm danh mục mới kèm kho 25 biểu tượng
    if (showAddCategoryDialog) {
        CategoryEditorDialog(
            category = null,
            existingCategoryNames = financeViewModel.categories.mapNotNull { it.name },
            onSave = { name, isExpense, iconName ->
                if (financeViewModel.addCategory(name, isExpense, iconName)) {
                    showAddCategoryDialog = false
                }
            },
            onDismiss = { showAddCategoryDialog = false }
        )
    }

    // Cửa sổ lớn sửa tên & biểu tượng danh mục
    if (renamingCategory != null) {
        val cat = renamingCategory!!
        CategoryEditorDialog(
            category = cat,
            existingCategoryNames = financeViewModel.categories
                .filter { it.id != cat.id }
                .mapNotNull { it.name },
            onSave = { newName, _, newIcon ->
                if (financeViewModel.renameCategory(cat.id, newName, newIcon)) {
                    renamingCategory = null
                }
            },
            onDismiss = { renamingCategory = null }
        )
    }

    // Xác nhận xóa danh mục
    if (deletingCategory != null) {
        val cat = deletingCategory!!
        VcnPopupDialog(
            title = "Xóa danh mục \"${cat.name ?: ""}\"?",
            subtitle = "Hành động không thể hoàn tác",
            icon = Icons.Default.DeleteOutline,
            iconBg = VcnRedBg,
            iconTint = VcnRed,
            onDismiss = { deletingCategory = null },
            footer = {
                VcnDialogActionRow(
                    dismissLabel = "Hủy",
                    confirmLabel = "Xóa danh mục",
                    confirmColor = VcnRed,
                    onDismiss = { deletingCategory = null },
                    onConfirm = {
                        financeViewModel.deleteCategory(cat.id)
                        deletingCategory = null
                    }
                )
            }
        ) {
            Text(
                text = "Danh mục này chưa có giao dịch nào. Bạn có chắc muốn xóa không?",
                style = MaterialTheme.typography.bodySmall,
                color = VcnTextSecondary
            )
        }
    }

    // 6. Dialog Giao diện (Sáng/Tối) & Tiền tệ (VND/USD)
    if (showLanguageCurrencyDialog) {
        CurrencySettingsDialog(
            currentCurrencyCode = financeViewModel.currencyCode,
            currentDarkMode = financeViewModel.darkModeEnabled,
            onSave = { code, darkMode ->
                if (darkMode != financeViewModel.darkModeEnabled) {
                    financeViewModel.updateDarkMode(darkMode)
                }
                if (code != financeViewModel.currencyCode) {
                    financeViewModel.updateCurrencyCode(code)
                }
                showLanguageCurrencyDialog = false
            },
            onDismiss = { showLanguageCurrencyDialog = false }
        )
    }

    // Dialog chuyển tiền giữa 2 ví
    if (showTransferDialog) {
        TransferWalletDialog(
            wallets = financeViewModel.wallets,
            onTransfer = { fromId, toId, amount, note ->
                financeViewModel.transferBetweenWallets(fromId, toId, amount, note)
            },
            onDismiss = { showTransferDialog = false }
        )
    }

    // Xác nhận xóa sạch dữ liệu giao dịch & đặt số dư ví về 0
    if (showConfirmClearDataDialog) {
        VcnPopupDialog(
            title = "Đặt lại dữ liệu trống?",
            subtitle = "Xóa toàn bộ giao dịch & đặt số dư ví về 0 đ",
            icon = Icons.Default.RestartAlt,
            iconBg = VcnRedBg,
            iconTint = VcnRed,
            onDismiss = { showConfirmClearDataDialog = false },
            footer = {
                VcnDialogActionRow(
                    dismissLabel = "Hủy",
                    confirmLabel = "Xóa sạch dữ liệu",
                    confirmColor = VcnRed,
                    onDismiss = { showConfirmClearDataDialog = false },
                    onConfirm = {
                        financeViewModel.clearAllUserData()
                        showConfirmClearDataDialog = false
                    }
                )
            }
        ) {
            Surface(
                color = VcnRedBg,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, VcnRed.copy(alpha = 0.2f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Tất cả giao dịch và thông báo cũ sẽ bị xóa khỏi đám mây, số dư các ví sẽ đặt về 0 đ để bạn bắt đầu sổ chi tiêu mới hoàn toàn. Danh mục, biểu tượng tùy chỉnh và mẫu ghi nhanh vẫn được giữ lại.",
                    style = MaterialTheme.typography.bodySmall,
                    color = VcnTextPrimary,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }
    }

    // Xác nhận nạp dữ liệu mẫu để trải nghiệm
    if (showConfirmLoadSampleDialog) {
        VcnPopupDialog(
            title = "Nạp dữ liệu mẫu?",
            subtitle = "Dùng thử biểu đồ, ngân sách & báo cáo PDF",
            icon = Icons.Default.PlayCircleOutline,
            iconBg = PastelOrange,
            iconTint = VcnOrange,
            onDismiss = { showConfirmLoadSampleDialog = false },
            footer = {
                VcnDialogActionRow(
                    dismissLabel = "Hủy",
                    confirmLabel = "Nạp dữ liệu mẫu",
                    onDismiss = { showConfirmLoadSampleDialog = false },
                    onConfirm = {
                        financeViewModel.loadDemoSampleData()
                        showConfirmLoadSampleDialog = false
                    }
                )
            }
        ) {
            Text(
                text = "Ứng dụng sẽ nạp bộ giao dịch và số dư ví mẫu (3 tháng gần nhất) để bạn trải nghiệm đầy đủ biểu đồ và báo cáo. Bạn có thể đặt lại dữ liệu trống bất cứ lúc nào trong Bảo mật & Dữ liệu.",
                style = MaterialTheme.typography.bodySmall,
                color = VcnTextSecondary
            )
        }
    }

    // 7. Cửa sổ lớn Trợ giúp & Phản hồi
    if (showHelpDialog) {
        HelpAndFeedbackDialog(
            appVersion = appVersion,
            onReplayOnboarding = {
                showHelpDialog = false
                onReplayOnboarding()
            },
            onSendFeedbackEmail = {
                val intent = Intent(Intent.ACTION_SENDTO).apply {
                    data = "mailto:support@vcn-money.app".toUri()
                    putExtra(Intent.EXTRA_SUBJECT, "[VCN] Phản hồi người dùng")
                    putExtra(
                        Intent.EXTRA_TEXT,
                        "Phiên bản: VCN $appVersion\nTài khoản: $displayEmail\n\nNội dung phản hồi:\n"
                    )
                }
                try {
                    context.startActivity(Intent.createChooser(intent, "Gửi phản hồi qua email"))
                } catch (_: ActivityNotFoundException) {
                    financeViewModel.showFeedback("Không tìm thấy ứng dụng email trên thiết bị")
                } catch (_: Exception) {
                    financeViewModel.showFeedback("Không thể mở ứng dụng email lúc này")
                }
            },
            onDismiss = { showHelpDialog = false }
        )
    }

    // Dialog Bảo mật & Dữ liệu (cho cả tài khoản thật lẫn Khách)
    if (showSecurityInfoDialog) {
        VcnPopupDialog(
            title = "Bảo mật & Dữ liệu",
            subtitle = "Đồng bộ Firebase • Quản lý & xóa dữ liệu",
            icon = Icons.Default.Security,
            iconBg = PastelBlue,
            iconTint = Color(0xFF1E88E5),
            onDismiss = { showSecurityInfoDialog = false },
            footer = {
                VcnDialogActionRow(
                    dismissLabel = "Đóng",
                    confirmLabel = if (isLoggedIn) "Quản lý tài khoản" else "Đăng nhập / Nâng cấp",
                    onDismiss = { showSecurityInfoDialog = false },
                    onConfirm = {
                        showSecurityInfoDialog = false
                        if (isLoggedIn) showAccountDialog = true else onOpenAuth()
                    }
                )
            }
        ) {
            Surface(
                color = VcnSoftGray,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, VcnDividerGray),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (isLoggedIn) {
                            "• Tài khoản ($displayEmail) đang đồng bộ an toàn qua Firebase Firestore."
                        } else {
                            "• Đang dùng Chế độ Khách (ẩn danh). Khi đăng ký bằng email, toàn bộ dữ liệu hiện có sẽ tự động được giữ lại."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = VcnTextPrimary
                    )
                    Text(
                        text = "• Hiện có ${financeViewModel.transactions.size} giao dịch và ${financeViewModel.wallets.size} ví.",
                        style = MaterialTheme.typography.labelSmall,
                        color = VcnTextSecondary
                    )
                    Text(
                        text = "• Lưu ngoại tuyến trên máy: SQLite (bảng giao dịch, ví, danh mục, ngân sách) & SharedPreferences (giao diện, cài đặt).",
                        style = MaterialTheme.typography.labelSmall,
                        color = VcnTextSecondary
                    )
                    Text(
                        text = if (financeViewModel.hasPendingCloudSync) {
                            "• Có thay đổi ngoại tuyến chờ đồng bộ lên Firebase."
                        } else {
                            "• Trạng thái: Đã đồng bộ mới nhất với Firebase."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (financeViewModel.hasPendingCloudSync) VcnOrange else VcnGreen
                    )
                }
            }

            if (financeViewModel.hasPendingCloudSync) {
                OutlinedButton(
                    onClick = onSyncNow,
                    border = BorderStroke(1.dp, VcnOrangeBorder),
                    shape = VcnDialogButtonShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                ) {
                    Icon(Icons.Default.SwapHoriz, contentDescription = null, tint = VcnOrange, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Đồng bộ lên Firebase ngay", color = VcnOrange, fontWeight = FontWeight.Bold)
                }
            }

            OutlinedButton(
                onClick = {
                    showSecurityInfoDialog = false
                    onReplayOnboarding()
                },
                border = BorderStroke(1.dp, VcnDividerGray),
                shape = VcnDialogButtonShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
            ) {
                Icon(Icons.Default.PlayCircleOutline, contentDescription = null, tint = VcnOrange, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Xem lại hướng dẫn sử dụng", color = VcnTextPrimary, fontWeight = FontWeight.SemiBold)
            }

            OutlinedButton(
                onClick = {
                    showSecurityInfoDialog = false
                    showConfirmLoadSampleDialog = true
                },
                border = BorderStroke(1.dp, VcnDividerGray),
                shape = VcnDialogButtonShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
            ) {
                Icon(Icons.Default.BarChart, contentDescription = null, tint = VcnOrange, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Nạp dữ liệu mẫu để trải nghiệm", color = VcnTextPrimary, fontWeight = FontWeight.SemiBold)
            }

            Surface(
                color = VcnRedBg,
                shape = VcnDialogButtonShape,
                border = BorderStroke(1.dp, VcnRed.copy(alpha = 0.28f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        showSecurityInfoDialog = false
                        showConfirmClearDataDialog = true
                    }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 13.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.RestartAlt, contentDescription = null, tint = VcnRed, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Đặt lại dữ liệu trống (0 giao dịch)",
                        color = VcnRed,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(VcnSoftGray)
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 14.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Cá nhân",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = VcnTextPrimary
                )
                Surface(
                    shape = CircleShape,
                    color = VcnCardSurface,
                    shadowElevation = 1.dp
                ) {
                    IconButton(
                        onClick = {
                            if (isLoggedIn) showAccountDialog = true else onOpenAuth()
                        },
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Tài khoản",
                            tint = VcnTextPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // User Profile Card
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = VcnCardSurface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        if (isLoggedIn) showAccountDialog = true else onOpenAuth()
                    }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        VcnUserAvatar(
                            avatarData = financeViewModel.userAvatarData,
                            size = 52.dp,
                            showEditBadge = true,
                            onClick = {
                                VcnFeedbackManager.playTap(view)
                                avatarPickerLauncher.launch("image/*")
                            }
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = displayName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = VcnTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = displayEmail,
                                style = MaterialTheme.typography.bodySmall,
                                color = VcnTextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = VcnTextSecondary
                    )
                }
            }
        }

        // Ví và tài khoản
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Ví và tài khoản",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = VcnTextPrimary
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (financeViewModel.wallets.size >= 2) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { showTransferDialog = true }
                        ) {
                            Icon(
                                imageVector = Icons.Default.SwapHoriz,
                                contentDescription = null,
                                tint = VcnOrange,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "Chuyển tiền",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = VcnOrange
                            )
                        }
                    }
                    Text(
                        text = "Quản lý",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = VcnOrange,
                        modifier = Modifier.clickable { showAllWalletsDialog = true }
                    )
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = VcnCardSurface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showAllWalletsDialog = true }
                            .padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Tổng số dư",
                            style = MaterialTheme.typography.bodySmall,
                            color = VcnTextSecondary
                        )
                        Text(
                            text = "${CategoryUiHelper.formatVnd(totalBalance)} >",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = VcnOrange
                        )
                    }
                    HorizontalDivider(color = VcnDividerGray, thickness = 0.8.dp)

                    financeViewModel.wallets.forEachIndexed { index, wallet ->
                        val visual = CategoryUiHelper.getWalletVisual(wallet.iconName)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { editingWallet = wallet }
                                .padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                VcnVisualBadge(
                                    visual = visual,
                                    boxSize = 36.dp,
                                    iconSize = 18.dp
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = wallet.name ?: "Ví",
                                        fontWeight = FontWeight.SemiBold,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = VcnTextPrimary
                                    )
                                    Text(
                                        text = wallet.subtitle ?: "",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = VcnTextSecondary
                                    )
                                }
                            }
                            Text(
                                text = CategoryUiHelper.formatVnd(wallet.balance),
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.bodySmall,
                                color = VcnTextPrimary
                            )
                        }
                        if (index < financeViewModel.wallets.lastIndex) {
                            HorizontalDivider(color = VcnDividerGray, thickness = 0.8.dp)
                        }
                    }
                }
            }
        }

        // Danh mục mặc định
        item {
            Text(
                text = "Danh mục mặc định",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = VcnTextPrimary
            )
        }

        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = VcnCardSurface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                SettingsActionRow(
                    icon = Icons.Default.Category,
                    iconBg = PastelPurple,
                    iconTint = Color(0xFF8E24AA),
                    title = "Quản lý danh mục",
                    subtitle = "${financeViewModel.categories.size} danh mục chi tiêu & thu nhập",
                    onClick = { showCategoryDialog = true }
                )
            }
        }

        // Nhắc nhở & Tiện ích
        item {
            Text(
                text = "Nhắc nhở & Tiện ích",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = VcnTextPrimary
            )
        }

        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = VcnCardSurface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    // Toggle nhắc nhở & đổi giờ nhắc
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { showReminderTimeDialog = true },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(PastelOrange, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Notifications,
                                    contentDescription = null,
                                    tint = VcnOrange,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Nhắc nhở ghi chi tiêu",
                                    fontWeight = FontWeight.SemiBold,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = VcnTextPrimary
                                )
                                Text(
                                    text = when {
                                        effectiveReminderEnabled -> String.format(
                                            Locale.US,
                                            "Đang bật • %02d:%02d hằng ngày • Chạm đổi giờ / thử",
                                            financeViewModel.reminderHour,
                                            financeViewModel.reminderMinute
                                        )
                                        !hasNotificationPermission -> "Chưa cấp quyền thông báo • Bật công tắc để xin phép"
                                        else -> String.format(
                                            Locale.US,
                                            "Đang tắt • %02d:%02d • Chạm đổi giờ / gửi thử",
                                            financeViewModel.reminderHour,
                                            financeViewModel.reminderMinute
                                        )
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (effectiveReminderEnabled) VcnOrange else VcnTextSecondary
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = effectiveReminderEnabled,
                            onCheckedChange = { enabled ->
                                if (enabled) {
                                    enableAndScheduleReminder(
                                        hour = financeViewModel.reminderHour,
                                        minute = financeViewModel.reminderMinute,
                                        isTimeChange = false
                                    )
                                } else {
                                    VcnFeedbackManager.playToggle(view)
                                    financeViewModel.toggleDailyReminder(false)
                                    ReminderScheduler.cancelReminder(context)
                                    financeViewModel.showFeedback("Đã tắt nhắc nhở ghi chi tiêu")
                                }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = VcnOrange
                            )
                        )
                    }

                    HorizontalDivider(color = VcnDividerGray, thickness = 0.8.dp)

                    SettingsActionRow(
                        icon = Icons.Default.BarChart,
                        iconBg = PastelOrange,
                        iconTint = VcnOrange,
                        title = "Báo cáo chi tiêu",
                        subtitle = "Xem phân tích & thống kê ${financeViewModel.selectedMonth.lowercase(Locale.forLanguageTag("vi-VN"))}",
                        onClick = onOpenReports
                    )

                    HorizontalDivider(color = VcnDividerGray, thickness = 0.8.dp)

                    SettingsActionRow(
                        icon = Icons.Default.Print,
                        iconBg = PastelOrange,
                        iconTint = VcnOrange,
                        title = "Xem trước bản in",
                        subtitle = "Xuất báo cáo chi tiêu PDF / A4",
                        onClick = onOpenPrintPreview
                    )

                    HorizontalDivider(color = VcnDividerGray, thickness = 0.8.dp)

                    SettingsActionRow(
                        icon = Icons.Default.CalendarMonth,
                        iconBg = PastelOrange,
                        iconTint = VcnOrange,
                        title = "Kế hoạch tháng sau",
                        subtitle = "Dự toán ngân sách ${financeViewModel.nextMonthLabel.lowercase(Locale.forLanguageTag("vi-VN"))}",
                        onClick = onOpenNextMonthPlan
                    )
                }
            }
        }

        // Cài đặt & Hỗ trợ
        item {
            Text(
                text = "Cài đặt & Hỗ trợ",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = VcnTextPrimary
            )
        }

        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = VcnCardSurface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    SettingsActionRow(
                        icon = Icons.Default.Language,
                        iconBg = PastelTeal,
                        iconTint = Color(0xFF00897B),
                        title = "Giao diện & Tiền tệ",
                        subtitle = "${if (financeViewModel.darkModeEnabled) "Tối" else "Sáng"} • Tiếng Việt (${financeViewModel.currencyCode})",
                        onClick = { showLanguageCurrencyDialog = true }
                    )
                    HorizontalDivider(color = VcnDividerGray, thickness = 0.8.dp)
                    // Bật/tắt âm thanh khi bấm
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(PastelOrange, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (VcnFeedbackManager.soundEnabled) {
                                        Icons.AutoMirrored.Filled.VolumeUp
                                    } else {
                                        Icons.AutoMirrored.Filled.VolumeOff
                                    },
                                    contentDescription = null,
                                    tint = VcnOrange,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Âm thanh khi bấm",
                                    fontWeight = FontWeight.SemiBold,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = VcnTextPrimary
                                )
                                Text(
                                    text = if (VcnFeedbackManager.soundEnabled) {
                                        "Phát âm thanh nhẹ khi chạm, lưu và xóa giao dịch"
                                    } else {
                                        "Đang tắt âm thanh thao tác trong ứng dụng"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = VcnTextSecondary
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = VcnFeedbackManager.soundEnabled,
                            onCheckedChange = { enabled ->
                                VcnFeedbackManager.setSoundEnabled(context, enabled)
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = VcnOrange
                            )
                        )
                    }
                    HorizontalDivider(color = VcnDividerGray, thickness = 0.8.dp)
                    // Bật/tắt rung phản hồi
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(PastelPurple, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Vibration,
                                    contentDescription = null,
                                    tint = Color(0xFF8E24AA),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Rung phản hồi",
                                    fontWeight = FontWeight.SemiBold,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = VcnTextPrimary
                                )
                                Text(
                                    text = if (VcnFeedbackManager.hapticEnabled) {
                                        "Rung nhẹ khi chuyển tab và bấm nút chính"
                                    } else {
                                        "Đang tắt phản hồi rung"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = VcnTextSecondary
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = VcnFeedbackManager.hapticEnabled,
                            onCheckedChange = { enabled ->
                                VcnFeedbackManager.setHapticEnabled(context, enabled, view)
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = VcnOrange
                            )
                        )
                    }
                    HorizontalDivider(color = VcnDividerGray, thickness = 0.8.dp)
                    SettingsActionRow(
                        icon = Icons.Default.Security,
                        iconBg = PastelBlue,
                        iconTint = Color(0xFF1E88E5),
                        title = "Bảo mật & Dữ liệu",
                        subtitle = if (isLoggedIn) "Đồng bộ tài khoản • Quản lý dữ liệu" else "Chế độ khách • Nâng cấp & Dữ liệu",
                        onClick = { showSecurityInfoDialog = true }
                    )
                    HorizontalDivider(color = VcnDividerGray, thickness = 0.8.dp)
                    SettingsActionRow(
                        icon = Icons.AutoMirrored.Filled.HelpOutline,
                        iconBg = PastelGray,
                        iconTint = VcnTextSecondary,
                        title = "Trợ giúp & Hướng dẫn",
                        subtitle = "Câu hỏi thường gặp, hướng dẫn & phản hồi",
                        onClick = { showHelpDialog = true }
                    )
                }
            }
        }

        // Đăng nhập / Đăng xuất (ẩn nút Đăng xuất khi đang ở chế độ Khách)
        item {
            if (!isLoggedIn) {
                Button(
                    onClick = onOpenAuth,
                    colors = ButtonDefaults.buttonColors(containerColor = VcnOrange, contentColor = Color.White),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text("Đăng nhập / Đăng ký tài khoản", fontWeight = FontWeight.Bold)
                }
            } else {
                Surface(
                    color = VcnRedBg,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenLogout() }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 14.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = null,
                            tint = VcnRed,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Đăng xuất",
                            color = VcnRed,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }
    }
}


@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val view = LocalView.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                VcnFeedbackManager.playTap(view)
                onClick()
            }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(iconBg, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = title,
                    fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.bodyMedium,
                    color = VcnTextPrimary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = VcnTextSecondary
                )
            }
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = VcnTextSecondary
        )
    }
}
