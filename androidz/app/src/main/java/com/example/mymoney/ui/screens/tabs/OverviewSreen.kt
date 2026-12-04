package com.example.mymoney.ui.screens.tabs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mymoney.data.model.TransactionItem
import com.example.mymoney.ui.components.CategoryUiHelper
import com.example.mymoney.util.DateTimeUtils
import com.example.mymoney.ui.components.DashboardSkeleton
import com.example.mymoney.ui.components.VcnDialogActionRow
import com.example.mymoney.ui.components.VcnDialogButtonShape
import com.example.mymoney.ui.components.VcnDialogFieldShape
import com.example.mymoney.ui.components.VcnLargeDialog
import com.example.mymoney.ui.components.VcnPopupDialog
import com.example.mymoney.ui.components.VcnTransactionDetailDialog
import com.example.mymoney.ui.components.VcnUsdInputHint
import com.example.mymoney.ui.components.VcnUserAvatar
import com.example.mymoney.ui.components.VcnVisualBadge
import com.example.mymoney.ui.components.vcnOutlinedTextFieldColors
import com.example.mymoney.ui.theme.*
import com.example.mymoney.ui.viewmodel.FinanceViewModel

@Composable
fun OverviewScreen(
    userDisplayName: String?,
    userEmail: String?,
    financeViewModel: FinanceViewModel,
    onNavigateToTransactions: () -> Unit,
    onNavigateToReports: () -> Unit = {}
) {
    if (financeViewModel.isLoading) {
        DashboardSkeleton()
        return
    }

    var showNotificationsDialog by remember { mutableStateOf(false) }
    var selectedTransaction by remember { mutableStateOf<TransactionItem?>(null) }
    var showDailyLimitDialog by remember { mutableStateOf(false) }

    val unreadCount = financeViewModel.unreadNotificationCount()

    // Hộp thoại chỉnh hạn mức chi tiêu hằng ngày (rộng rãi + gợi ý nhanh)
    if (showDailyLimitDialog) {
        var limitInput by remember { mutableStateOf(financeViewModel.dailyLimit.toLong().toString()) }
        var limitError by remember { mutableStateOf<String?>(null) }
        val todaySpentNow = financeViewModel.getTodayExpense()
        val quickLimits = listOf(200_000L to "200k", 300_000L to "300k", 500_000L to "500k", 1_000_000L to "1tr")

        VcnPopupDialog(
            title = "Hạn mức chi tiêu ngày",
            subtitle = "Cảnh báo khi chi vượt 80% / 100% mục tiêu",
            icon = Icons.Default.Edit,
            iconBg = PastelOrange,
            iconTint = VcnOrange,
            onDismiss = { showDailyLimitDialog = false },
            footer = {
                VcnDialogActionRow(
                    dismissLabel = "Hủy",
                    confirmLabel = "Lưu hạn mức",
                    onDismiss = { showDailyLimitDialog = false },
                    onConfirm = {
                        val parsed = limitInput.toDoubleOrNull() ?: 0.0
                        if (parsed < 10_000.0) {
                            limitError = "Hạn mức ngày tối thiểu là 10.000 đ."
                        } else {
                            financeViewModel.updateDailyLimit(parsed)
                            showDailyLimitDialog = false
                        }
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
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Đã chi hôm nay",
                        style = MaterialTheme.typography.bodySmall,
                        color = VcnTextSecondary
                    )
                    Text(
                        text = CategoryUiHelper.formatVnd(todaySpentNow),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = VcnOrange
                    )
                }
            }

            OutlinedTextField(
                value = limitInput,
                onValueChange = { v ->
                    limitInput = v.filter { it.isDigit() }.take(12)
                    limitError = null
                },
                label = { Text("Hạn mức mỗi ngày (VND)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = VcnDialogFieldShape,
                colors = vcnOutlinedTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                quickLimits.forEach { (value, label) ->
                    val active = limitInput == value.toString()
                    Surface(
                        color = if (active) VcnOrangeLight else VcnSoftGray,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (active) VcnOrange else VcnDividerGray),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                limitInput = value.toString()
                                limitError = null
                            }
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (active) VcnOrange else VcnTextSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                }
            }

            VcnUsdInputHint()
            if (!limitError.isNullOrBlank()) {
                Surface(
                    color = VcnRedBg,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = limitError!!,
                        style = MaterialTheme.typography.labelSmall,
                        color = VcnRed,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }
    }

    // Cửa sổ lớn thông báo trong ứng dụng (tự đánh dấu đã đọc khi đóng để ẩn chấm cam)
    var showClearNotifsConfirm by remember { mutableStateOf(false) }

    if (showClearNotifsConfirm) {
        VcnPopupDialog(
            title = "Xóa tất cả thông báo?",
            subtitle = "Toàn bộ cảnh báo ngân sách và hoạt động sẽ bị xóa khỏi hộp thư.",
            icon = Icons.Default.DeleteOutline,
            iconBg = VcnRedBg,
            iconTint = VcnRed,
            onDismiss = { showClearNotifsConfirm = false },
            footer = {
                VcnDialogActionRow(
                    dismissLabel = "Hủy",
                    confirmLabel = "Xóa tất cả",
                    confirmColor = VcnRed,
                    onDismiss = { showClearNotifsConfirm = false },
                    onConfirm = {
                        financeViewModel.clearAllNotifications()
                        showClearNotifsConfirm = false
                    }
                )
            }
        ) {
            Text(
                text = "Thao tác này không thể hoàn tác.",
                style = MaterialTheme.typography.bodySmall,
                color = VcnTextSecondary
            )
        }
    }

    if (showNotificationsDialog) {
        val notifications = financeViewModel.notifications
        VcnLargeDialog(
            title = "Thông báo",
            subtitle = "Cảnh báo ngân sách & cập nhật hoạt động VCN",
            icon = Icons.Default.Notifications,
            iconBg = PastelOrange,
            iconTint = VcnOrange,
            badgeText = if (unreadCount > 0) "$unreadCount mới" else null,
            heightFraction = 0.82f,
            onDismiss = {
                financeViewModel.markAllNotificationsRead()
                showNotificationsDialog = false
            },
            footer = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            financeViewModel.markAllNotificationsRead()
                            showNotificationsDialog = false
                            onNavigateToReports()
                        },
                        shape = VcnDialogButtonShape,
                        border = BorderStroke(1.dp, VcnOrange.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = VcnOrange),
                        modifier = Modifier
                            .weight(1.1f)
                            .height(46.dp)
                    ) {
                        Icon(Icons.Default.BarChart, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Xem báo cáo", fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = {
                            financeViewModel.markAllNotificationsRead()
                            showNotificationsDialog = false
                        },
                        shape = VcnDialogButtonShape,
                        colors = ButtonDefaults.buttonColors(containerColor = VcnOrange, contentColor = Color.White),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                    ) {
                        Text("Đóng", fontWeight = FontWeight.Bold)
                    }
                }
            }
        ) {
            if (notifications.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${notifications.size} thông báo",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = VcnTextSecondary
                    )
                    Surface(
                        color = VcnRedBg,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { showClearNotifsConfirm = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = null,
                                tint = VcnRed,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Xóa tất cả",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = VcnRed
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (notifications.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = VcnSoftGray,
                        border = BorderStroke(1.dp, VcnDividerGray),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp, horizontal = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .background(VcnOrangeLight, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Notifications,
                                    contentDescription = null,
                                    tint = VcnOrange,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Text(
                                text = "Chưa có thông báo mới",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = VcnTextPrimary
                            )
                            Text(
                                text = "Các cảnh báo chạm 80% ngân sách, chuyển tiền ví và cập nhật quan trọng sẽ xuất hiện tại đây.",
                                style = MaterialTheme.typography.bodySmall,
                                color = VcnTextSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    notifications.forEach { notif ->
                        val isWarning = notif.type == "WARNING"
                        val isUnread = notif.isRead != true
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (isUnread) VcnOrangeLight else VcnSoftGray,
                            border = BorderStroke(
                                1.dp,
                                if (isUnread) VcnOrangeBorder else VcnDividerGray
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .background(
                                            if (isWarning) VcnOrange.copy(alpha = 0.16f) else VcnCardSurface,
                                            RoundedCornerShape(12.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isWarning) Icons.Default.Warning else Icons.Default.Notifications,
                                        contentDescription = null,
                                        tint = if (isWarning) VcnOrange else VcnTextPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = notif.title ?: "Thông báo",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = VcnTextPrimary,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (isUnread) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .background(VcnOrange, CircleShape)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = notif.message ?: "",
                                        style = MaterialTheme.typography.bodySmall,
                                        lineHeight = 19.sp,
                                        color = VcnTextSecondary
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    val ts = notif.timestamp ?: 0L
                                    Text(
                                        text = if (ts <= 0L) "Vừa xong" else DateTimeUtils.formatDisplayDate(ts),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 11.sp,
                                        color = VcnTextSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Dialog chi tiết / Sửa / Xóa khi bấm dòng giao dịch gần đây
    if (selectedTransaction != null) {
        val item = selectedTransaction!!
        VcnTransactionDetailDialog(
            item = item,
            onEdit = {
                selectedTransaction = null
                financeViewModel.openEditTransaction(item)
            },
            onDelete = {
                financeViewModel.deleteTransaction(item.id)
                selectedTransaction = null
            },
            onDismiss = { selectedTransaction = null }
        )
    }

    val totalBalance = financeViewModel.getTotalBalance()
    val totalIncome = financeViewModel.getTotalIncome()
    val totalExpense = financeViewModel.getTotalExpense()
    val todayExpense = financeViewModel.getTodayExpense()
    val dailyLimit = financeViewModel.dailyLimit
    val rawDailyRatio = if (dailyLimit > 0) (todayExpense / dailyLimit).toFloat() else 0f
    val dailyRatio = rawDailyRatio.coerceIn(0f, 1f)
    val remainingDaily = (dailyLimit - todayExpense).coerceAtLeast(0.0)
    val showDailyWarning = rawDailyRatio >= 1.0f || (financeViewModel.alertAt80Percent && rawDailyRatio >= 0.8f)
    val sevenDayTotal = financeViewModel.getSevenDayTotal()
    val sevenDayAvg = sevenDayTotal / 7.0
    val weeklyBars = financeViewModel.getWeeklySpendBars()
    val recentTransactions = financeViewModel.transactions.take(4)

    val displayName = userDisplayName?.takeIf { it.isNotBlank() }
        ?: userEmail?.substringBefore("@")?.uppercase()
        ?: "Khách VCN"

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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    VcnUserAvatar(
                        avatarData = financeViewModel.userAvatarData,
                        size = 38.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Xin chào,",
                            style = MaterialTheme.typography.labelSmall,
                            color = VcnTextSecondary
                        )
                        Text(
                            text = displayName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = VcnTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = VcnCardSurface,
                        shadowElevation = 1.dp,
                        modifier = Modifier.size(38.dp)
                    ) {
                        IconButton(onClick = { financeViewModel.refreshFromCloud() }) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Làm mới",
                                tint = VcnTextSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = VcnCardSurface,
                        shadowElevation = 1.dp,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            IconButton(onClick = { showNotificationsDialog = true }) {
                                Icon(
                                    imageVector = Icons.Default.Notifications,
                                    contentDescription = "Thông báo",
                                    tint = VcnTextPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            if (unreadCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(top = 7.dp, end = 8.dp)
                                        .size(7.dp)
                                        .background(VcnOrange, CircleShape)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Thẻ cam Gradient Số dư hiện tại
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(VcnOrangeGradientStart, VcnOrangeGradientEnd)
                            )
                        )
                        .padding(18.dp)
                ) {
                    Column {
                        Text(
                            text = "Số dư hiện tại",
                            color = Color.White.copy(alpha = 0.9f),
                            style = MaterialTheme.typography.bodySmall
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = CategoryUiHelper.formatVnd(totalBalance),
                            color = Color.White,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Thu nhập tháng này",
                                    color = Color.White.copy(alpha = 0.85f),
                                    style = MaterialTheme.typography.labelSmall
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = CategoryUiHelper.formatVnd(totalIncome),
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Chi tiêu tháng này",
                                    color = Color.White.copy(alpha = 0.85f),
                                    style = MaterialTheme.typography.labelSmall
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = CategoryUiHelper.formatVnd(totalExpense),
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }
            }
        }

        // Chi tiêu hôm nay
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = VcnCardSurface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showDailyLimitDialog = true }
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Chi tiêu hôm nay",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleSmall,
                                color = VcnTextPrimary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Sửa hạn mức ngày",
                                tint = VcnTextSecondary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        if (showDailyWarning) {
                            val isOverDaily = rawDailyRatio >= 1.0f
                            Surface(
                                color = if (isOverDaily) VcnRed.copy(alpha = 0.12f) else VcnOrangeLight,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Warning,
                                        contentDescription = null,
                                        tint = if (isOverDaily) VcnRed else VcnOrange,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (isOverDaily) "Vượt hạn mức" else "Sắp chạm hạn mức",
                                        color = if (isOverDaily) VcnRed else VcnOrange,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Text(
                            text = CategoryUiHelper.formatVnd(todayExpense),
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = VcnTextPrimary
                        )
                        Text(
                            text = "Hạn mức: ${CategoryUiHelper.formatVnd(dailyLimit)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = VcnTextSecondary
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    LinearProgressIndicator(
                        progress = { dailyRatio },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = if (rawDailyRatio >= 1f) VcnRed else VcnOrange,
                        trackColor = VcnDividerGray
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Đã dùng ${(rawDailyRatio * 100).toInt()}% hạn mức ngày",
                            style = MaterialTheme.typography.labelSmall,
                            color = VcnTextSecondary
                        )
                        Text(
                            text = if (todayExpense > dailyLimit) {
                                "Vượt ${CategoryUiHelper.formatVnd(todayExpense - dailyLimit)}"
                            } else {
                                "Còn ${CategoryUiHelper.formatVnd(remainingDaily)}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (todayExpense > dailyLimit) VcnRed else VcnOrange
                        )
                    }
                }
            }
        }

        // Chi tiêu 7 ngày qua (Bar Chart)
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = VcnCardSurface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Chi tiêu 7 ngày qua",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleSmall,
                            color = VcnTextPrimary
                        )
                        Text(
                            text = CategoryUiHelper.formatVnd(sevenDayTotal),
                            fontWeight = FontWeight.Bold,
                            color = VcnOrange,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Trung bình: ${CategoryUiHelper.formatVnd(sevenDayAvg)}/ngày",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = VcnOrange
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = VcnDividerGray, thickness = 0.8.dp)
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(116.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        weeklyBars.forEach { bar ->
                            val isHighlight = bar.isHighlight == true
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth(),
                                    contentAlignment = Alignment.BottomCenter
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(18.dp)
                                            .fillMaxHeight(bar.ratio ?: 0.2f)
                                            .background(
                                                color = if (isHighlight) VcnOrange else Color(0xFFFFB58A),
                                                shape = RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp)
                                            )
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = bar.dayLabel ?: "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isHighlight) VcnOrange else VcnTextSecondary,
                                    fontWeight = if (isHighlight) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }
            }
        }

        // Giao dịch gần đây
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Giao dịch gần đây",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = VcnTextPrimary
                )
                Text(
                    text = "Xem tất cả >",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = VcnOrange,
                    modifier = Modifier.clickable { onNavigateToTransactions() }
                )
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = VcnCardSurface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (recentTransactions.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Chưa có giao dịch nào trong sổ của bạn.",
                            style = MaterialTheme.typography.bodySmall,
                            color = VcnTextSecondary
                        )
                        Button(
                            onClick = { financeViewModel.openAddTransaction() },
                            shape = VcnDialogButtonShape,
                            colors = ButtonDefaults.buttonColors(containerColor = VcnOrange, contentColor = Color.White)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Ghi giao dịch đầu tiên", fontWeight = FontWeight.Bold)
                        }
                    }
                } else {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
                        recentTransactions.forEachIndexed { index, item ->
                            val isExp = item.isExpense ?: true
                            val visual = CategoryUiHelper.getCategoryVisual(item.categoryName)

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedTransaction = item }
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
                                        boxSize = 40.dp,
                                        iconSize = 20.dp
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = item.title ?: "Giao dịch",
                                            fontWeight = FontWeight.SemiBold,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = VcnTextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${item.categoryName ?: "Khác"} • ${item.date ?: ""}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = VcnTextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "${if (isExp) "-" else "+"}${CategoryUiHelper.formatVnd(item.amount)}",
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isExp) VcnTextPrimary else VcnGreen
                                )
                            }

                            if (index < recentTransactions.lastIndex) {
                                HorizontalDivider(color = VcnDividerGray, thickness = 0.8.dp)
                            }
                        }
                    }
                }
            }
        }
    }
}
