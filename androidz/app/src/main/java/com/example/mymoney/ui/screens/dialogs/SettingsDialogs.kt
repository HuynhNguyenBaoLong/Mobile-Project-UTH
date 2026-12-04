package com.example.mymoney.ui.screens.dialogs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import com.example.mymoney.data.model.CategoryItem
import com.example.mymoney.data.model.WalletAccount
import com.example.mymoney.ui.components.CategoryUiHelper
import com.example.mymoney.ui.components.VcnCustomIconUploadCard
import com.example.mymoney.ui.components.VcnDialogActionRow
import com.example.mymoney.ui.components.VcnDialogButtonShape
import com.example.mymoney.ui.components.VcnDialogFieldShape
import com.example.mymoney.ui.components.VcnDropdownShape
import com.example.mymoney.ui.components.VcnIconPickerSection
import com.example.mymoney.ui.components.VcnLargeDialog
import com.example.mymoney.ui.components.VcnPopupDialog
import com.example.mymoney.ui.components.VcnUsdInputHint
import com.example.mymoney.ui.components.VcnUserAvatar
import com.example.mymoney.ui.components.VcnVisualBadge
import com.example.mymoney.ui.components.vcnOutlinedTextFieldColors
import com.example.mymoney.ui.theme.*
import com.example.mymoney.util.CustomIconCodec
import java.util.Locale

@Composable
internal fun AccountSettingsDialog(
    currentName: String,
    email: String,
    avatarData: String? = null,
    onPickAvatar: () -> Unit = {},
    onRemoveAvatar: () -> Unit = {},
    onSaveName: (String, (Boolean) -> Unit) -> Unit,
    onSendPasswordReset: ((Boolean) -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    var nameInput by remember(currentName) { mutableStateOf(currentName) }
    var isSavingName by remember { mutableStateOf(false) }
    var isSendingReset by remember { mutableStateOf(false) }
    var inlineError by remember { mutableStateOf<String?>(null) }

    VcnPopupDialog(
        title = "Tài khoản của tôi",
        subtitle = "Cập nhật hồ sơ & bảo mật tài khoản",
        icon = Icons.Default.Person,
        iconBg = PastelOrange,
        iconTint = VcnOrange,
        onDismiss = { if (!isSavingName && !isSendingReset) onDismiss() },
        footer = {
            VcnDialogActionRow(
                dismissLabel = "Đóng",
                confirmLabel = if (isSavingName) "Đang lưu..." else "Lưu thay đổi",
                confirmEnabled = !isSavingName && !isSendingReset,
                dismissEnabled = !isSavingName && !isSendingReset,
                onDismiss = onDismiss,
                onConfirm = {
                    val trimmed = nameInput.trim()
                    if (trimmed.isBlank()) {
                        inlineError = "Tên hiển thị không được để trống."
                        return@VcnDialogActionRow
                    }
                    isSavingName = true
                    onSaveName(trimmed) { ok ->
                        isSavingName = false
                        if (ok) onDismiss()
                    }
                }
            )
        }
    ) {
        // Khu vực ảnh đại diện (Avatar) — chạm để chọn ảnh từ thư viện hoặc xóa ảnh
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            VcnUserAvatar(
                avatarData = avatarData,
                size = 82.dp,
                showEditBadge = true,
                onClick = onPickAvatar
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onPickAvatar,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, VcnOrangeBorder),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = VcnOrange),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CameraAlt,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (avatarData.isNullOrBlank()) "Chọn ảnh đại diện" else "Đổi ảnh đại diện",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
                if (!avatarData.isNullOrBlank()) {
                    TextButton(
                        onClick = onRemoveAvatar,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "Xóa ảnh",
                            color = VcnRed,
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        }

        Surface(
            color = VcnSoftGray,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, VcnDividerGray),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(VcnOrangeLight, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Email, contentDescription = null, tint = VcnOrange, modifier = Modifier.size(19.dp))
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Email đăng nhập",
                        style = MaterialTheme.typography.labelSmall,
                        color = VcnTextSecondary
                    )
                    Text(
                        text = email,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = VcnTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        OutlinedTextField(
            value = nameInput,
            onValueChange = {
                nameInput = it
                inlineError = null
            },
            label = { Text("Tên hiển thị") },
            singleLine = true,
            enabled = !isSavingName && !isSendingReset,
            shape = VcnDialogFieldShape,
            colors = vcnOutlinedTextFieldColors(),
            modifier = Modifier.fillMaxWidth()
        )

        if (!inlineError.isNullOrBlank()) {
            Surface(
                color = VcnRedBg,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = inlineError!!,
                    style = MaterialTheme.typography.labelSmall,
                    color = VcnRed,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }

        HorizontalDivider(color = VcnDividerGray, thickness = 0.8.dp)

        var confirmPasswordReset by remember(email) { mutableStateOf(false) }

        if (confirmPasswordReset) {
            Surface(
                color = VcnOrangeLight,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, VcnOrangeBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Gửi email đặt lại mật khẩu đến $email?",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = VcnTextPrimary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { confirmPasswordReset = false },
                            enabled = !isSendingReset,
                            shape = VcnDialogButtonShape,
                            border = BorderStroke(1.dp, VcnDividerGray),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Hủy", color = VcnTextSecondary)
                        }
                        Button(
                            onClick = {
                                confirmPasswordReset = false
                                isSendingReset = true
                                onSendPasswordReset { isSendingReset = false }
                            },
                            enabled = !isSendingReset,
                            shape = VcnDialogButtonShape,
                            colors = ButtonDefaults.buttonColors(containerColor = VcnOrange, contentColor = Color.White),
                            modifier = Modifier.weight(1.2f)
                        ) {
                            Text("Xác nhận gửi", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else {
            OutlinedButton(
                onClick = { confirmPasswordReset = true },
                enabled = !isSavingName && !isSendingReset,
                border = BorderStroke(1.dp, VcnOrange.copy(alpha = 0.6f)),
                shape = VcnDialogButtonShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Email,
                    contentDescription = null,
                    tint = VcnOrange,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isSendingReset) "Đang gửi email..." else "Gửi email đổi mật khẩu",
                    color = VcnOrange,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/**
 * Cửa sổ lớn Quản lý danh sách ví — hiển thị rõ ràng số dư, mô tả, số giao dịch, chuyển tiền và nút thêm ví.
 */
@Composable
internal fun WalletListDialog(
    wallets: List<WalletAccount>,
    totalBalance: Double,
    transactionCountForWallet: (String?) -> Int,
    onEditWallet: (WalletAccount) -> Unit,
    onRequestDeleteWallet: (WalletAccount, Int) -> Unit,
    onTransferWallets: (() -> Unit)? = null,
    onAddWallet: () -> Unit,
    onDismiss: () -> Unit
) {
    var blockedMessage by remember { mutableStateOf<String?>(null) }

    VcnLargeDialog(
        title = "Quản lý ví & tài khoản",
        subtitle = "Chạm vào ví để chỉnh sửa tên, số dư và đổi biểu tượng",
        icon = Icons.Default.AccountBalanceWallet,
        iconBg = PastelOrange,
        iconTint = VcnOrange,
        badgeText = "${wallets.size} ví",
        heightFraction = 0.86f,
        onDismiss = onDismiss,
        footer = {
            Button(
                onClick = onAddWallet,
                shape = VcnDialogButtonShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = VcnOrange,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Thêm ví mới",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    ) {
        // Thẻ Hero tổng số dư
        Surface(
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.linearGradient(listOf(VcnOrangeGradientStart, VcnOrangeGradientEnd)))
                    .padding(horizontal = 16.dp, vertical = 15.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Tổng số dư tất cả ví",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.88f)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = CategoryUiHelper.formatVnd(totalBalance),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                    }
                    if (onTransferWallets != null && wallets.size >= 2) {
                        Surface(
                            color = Color.White.copy(alpha = 0.22f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onTransferWallets() }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SwapHoriz,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Chuyển tiền",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (!blockedMessage.isNullOrBlank()) {
            Surface(
                color = VcnRedBg,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, VcnRed.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = blockedMessage!!,
                    style = MaterialTheme.typography.labelSmall,
                    color = VcnRed,
                    modifier = Modifier.padding(12.dp)
                )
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
            wallets.forEach { wallet ->
                val visual = CategoryUiHelper.getWalletVisual(wallet.iconName)
                val txCount = transactionCountForWallet(wallet.name)
                Surface(
                    color = VcnSoftGray,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, VcnDividerGray),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onEditWallet(wallet) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            VcnVisualBadge(
                                visual = visual,
                                boxSize = 44.dp,
                                iconSize = 22.dp,
                                shape = RoundedCornerShape(14.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = wallet.name ?: "Ví",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = VcnTextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (!wallet.subtitle.isNullOrBlank()) {
                                    Text(
                                        text = wallet.subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = VcnTextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = CategoryUiHelper.formatVnd(wallet.balance),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = VcnOrange
                                    )
                                    Surface(
                                        color = VcnCardSurface,
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, VcnDividerGray)
                                    ) {
                                        Text(
                                            text = "$txCount GD",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontSize = 10.sp,
                                            color = VcnTextSecondary,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                color = VcnOrangeLight,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.size(36.dp)
                            ) {
                                IconButton(onClick = { onEditWallet(wallet) }) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = "Sửa ví",
                                        tint = VcnOrange,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            val isLastWallet = wallets.size <= 1
                            Surface(
                                color = if (txCount > 0 || isLastWallet) VcnCardSurface else VcnRedBg,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.size(36.dp)
                            ) {
                                IconButton(
                                    onClick = {
                                        when {
                                            txCount > 0 -> {
                                                blockedMessage = "Không thể xóa \"${wallet.name}\" vì đang có $txCount giao dịch liên kết. Hãy xóa hoặc chuyển các giao dịch trước."
                                                onRequestDeleteWallet(wallet, txCount)
                                            }
                                            isLastWallet -> {
                                                blockedMessage = "Cần giữ lại ít nhất 1 ví để ghi chép giao dịch."
                                            }
                                            else -> {
                                                blockedMessage = null
                                                onRequestDeleteWallet(wallet, txCount)
                                            }
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteOutline,
                                        contentDescription = "Xóa ví",
                                        tint = if (txCount > 0 || isLastWallet) VcnTextSecondary else VcnRed,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Cửa sổ lớn Thêm / Chỉnh sửa ví kèm bản xem trước trực tiếp và Kho 18 icon ví.
 */
@Composable
internal fun WalletEditorDialog(
    wallet: WalletAccount? = null,
    linkedTxCount: Int = 0,
    existingWalletNames: List<String>,
    onSave: (name: String, subtitle: String, balance: Double, iconName: String) -> Unit,
    onRequestDelete: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val isEdit = wallet != null
    var nameText by remember(wallet?.id) { mutableStateOf(wallet?.name.orEmpty()) }
    var subtitleText by remember(wallet?.id) { mutableStateOf(wallet?.subtitle.orEmpty()) }
    var balanceText by remember(wallet?.id) {
        mutableStateOf(
            if (isEdit) (wallet.balance?.toLong() ?: 0L).toString() else ""
        )
    }
    var selectedIconKey by remember(wallet?.id) {
        mutableStateOf(CategoryUiHelper.resolveWalletIconKey(wallet?.iconName))
    }
    var errorText by remember(wallet?.id) { mutableStateOf<String?>(null) }

    val previewVisual = CategoryUiHelper.getWalletVisual(selectedIconKey)
    val previewBalance = balanceText.toDoubleOrNull() ?: 0.0

    VcnLargeDialog(
        title = if (isEdit) "Chỉnh sửa ví" else "Thêm ví mới",
        subtitle = if (isEdit) {
            "Đang liên kết với $linkedTxCount giao dịch"
        } else {
            "Tùy chỉnh tên, số dư và tải file ảnh hoặc chọn biểu tượng ví"
        },
        icon = previewVisual.icon,
        iconBitmap = previewVisual.customBitmap,
        iconBg = previewVisual.bgColor,
        iconTint = previewVisual.tintColor,
        heightFraction = 0.88f,
        onDismiss = onDismiss,
        footer = {
            VcnDialogActionRow(
                dismissLabel = "Hủy",
                confirmLabel = if (isEdit) "Lưu thay đổi" else "Thêm ví mới",
                onDismiss = onDismiss,
                onConfirm = {
                    val cleanName = nameText.trim()
                    val duplicate = existingWalletNames.any { it.equals(cleanName, ignoreCase = true) }
                    val parsedBalance = if (balanceText.isBlank()) 0.0 else balanceText.toDoubleOrNull()
                    when {
                        cleanName.isBlank() -> errorText = "Tên ví không được để trống."
                        duplicate -> errorText = "Tên ví \"$cleanName\" đã tồn tại."
                        parsedBalance == null -> errorText = "Số dư không hợp lệ."
                        else -> onSave(cleanName, subtitleText.trim(), parsedBalance, selectedIconKey)
                    }
                }
            )
        }
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Xem trước thẻ ví trực tiếp
            Surface(
                color = VcnSoftGray,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, VcnOrangeBorder),
                modifier = Modifier.fillMaxWidth()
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
                        VcnVisualBadge(
                            visual = previewVisual,
                            boxSize = 46.dp,
                            iconSize = 24.dp,
                            shape = RoundedCornerShape(14.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = nameText.trim().ifBlank { "Tên ví của bạn" },
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Bold,
                                color = VcnTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = subtitleText.trim().ifBlank { "Tài khoản cá nhân" },
                                style = MaterialTheme.typography.labelSmall,
                                color = VcnTextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = CategoryUiHelper.formatVnd(previewBalance),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = VcnOrange
                    )
                }
            }

            OutlinedTextField(
                value = nameText,
                onValueChange = {
                    nameText = it
                    errorText = null
                },
                label = { Text("Tên ví (vd: MB Bank, ZaloPay)") },
                singleLine = true,
                shape = VcnDialogFieldShape,
                colors = vcnOutlinedTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = subtitleText,
                onValueChange = { subtitleText = it },
                label = { Text("Mô tả ngắn (không bắt buộc)") },
                singleLine = true,
                shape = VcnDialogFieldShape,
                colors = vcnOutlinedTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = balanceText,
                onValueChange = { v ->
                    val negative = v.startsWith("-")
                    val digits = v.filter { it.isDigit() }.take(12)
                    balanceText = if (negative) "-$digits" else digits
                    errorText = null
                },
                label = { Text(if (isEdit) "Số dư hiện tại (VND)" else "Số dư ban đầu (VND)") },
                placeholder = { Text("0") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = VcnDialogFieldShape,
                colors = vcnOutlinedTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            VcnUsdInputHint()

            if (!errorText.isNullOrBlank()) {
                Surface(
                    color = VcnRedBg,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errorText!!,
                        style = MaterialTheme.typography.labelSmall,
                        color = VcnRed,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            HorizontalDivider(color = VcnDividerGray, thickness = 0.8.dp)

            // Tải file icon / logo ngân hàng riêng từ thiết bị
            VcnCustomIconUploadCard(
                selectedKey = selectedIconKey,
                fallbackBuiltInKey = "Wallet",
                onCustomIconSelected = { selectedIconKey = it },
                onResetToBuiltIn = { selectedIconKey = it }
            )

            HorizontalDivider(color = VcnDividerGray, thickness = 0.8.dp)

            // Kho 18 icon ví có sẵn
            VcnIconPickerSection(
                title = "Hoặc chọn biểu tượng có sẵn",
                options = CategoryUiHelper.walletIconCatalog,
                selectedKey = selectedIconKey,
                onSelect = { selectedIconKey = it }
            )

            if (isEdit && onRequestDelete != null) {
                HorizontalDivider(color = VcnDividerGray, thickness = 0.8.dp)
                Surface(
                    color = VcnRedBg,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, VcnRed.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            if (linkedTxCount > 0) {
                                errorText = "Không thể xóa ví đang có $linkedTxCount giao dịch liên kết."
                            }
                            onRequestDelete()
                        }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = null,
                            tint = VcnRed,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Xóa ví này",
                            color = VcnRed,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

/**
 * Cửa sổ lớn Quản lý danh mục — có bộ lọc Tất cả / Chi tiêu / Thu nhập, danh sách rộng rãi & nút thêm mở bộ chọn icon.
 */
@Composable
internal fun CategoryManagerDialog(
    categories: List<CategoryItem>,
    transactionCountForCategory: (String?) -> Int,
    onRequestAdd: () -> Unit,
    onRequestEdit: (CategoryItem) -> Unit,
    onRequestDelete: (CategoryItem, Int) -> Unit,
    onDismiss: () -> Unit
) {
    var filterTab by remember { mutableStateOf("ALL") } // ALL, EXPENSE, INCOME
    var statusError by remember { mutableStateOf<String?>(null) }

    val expenseCount = categories.count { it.isExpense != false }
    val incomeCount = categories.count { it.isExpense == false }
    val visibleCategories = when (filterTab) {
        "EXPENSE" -> categories.filter { it.isExpense != false }
        "INCOME" -> categories.filter { it.isExpense == false }
        else -> categories.toList()
    }

    VcnLargeDialog(
        title = "Quản lý danh mục",
        subtitle = "Tải file icon riêng từ máy, tùy biến hoặc xóa danh mục",
        icon = Icons.Default.Category,
        iconBg = PastelPurple,
        iconTint = Color(0xFF8E24AA),
        badgeText = "${categories.size} mục",
        heightFraction = 0.86f,
        onDismiss = onDismiss,
        footer = {
            Button(
                onClick = {
                    statusError = null
                    onRequestAdd()
                },
                shape = VcnDialogButtonShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = VcnOrange,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Thêm danh mục mới",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    ) {
        // Thanh tab lọc nhanh Tất cả / Chi tiêu / Thu nhập
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                Triple("ALL", "Tất cả", categories.size),
                Triple("EXPENSE", "Chi tiêu", expenseCount),
                Triple("INCOME", "Thu nhập", incomeCount)
            ).forEach { (key, label, count) ->
                val active = filterTab == key
                Surface(
                    color = if (active) VcnOrange else VcnSoftGray,
                    shape = RoundedCornerShape(12.dp),
                    border = if (active) null else BorderStroke(1.dp, VcnDividerGray),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { filterTab = key }
                ) {
                    Text(
                        text = "$label ($count)",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (active) Color.White else VcnTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 9.dp, horizontal = 6.dp),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (!statusError.isNullOrBlank()) {
            Surface(
                color = VcnRedBg,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, VcnRed.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = statusError!!,
                    style = MaterialTheme.typography.labelSmall,
                    color = VcnRed,
                    modifier = Modifier.padding(12.dp)
                )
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
            if (visibleCategories.isEmpty()) {
                Surface(
                    color = VcnSoftGray,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Chưa có danh mục nào trong nhóm này. Bấm \"Thêm danh mục mới\" bên dưới để tạo.",
                        style = MaterialTheme.typography.bodySmall,
                        color = VcnTextSecondary,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                visibleCategories.forEach { cat ->
                    val visual = CategoryUiHelper.getCategoryVisual(cat.name, cat.iconName)
                    val txCount = transactionCountForCategory(cat.name)
                    val isExpense = cat.isExpense != false

                    Surface(
                        color = VcnSoftGray,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, VcnDividerGray),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                statusError = null
                                onRequestEdit(cat)
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                VcnVisualBadge(
                                    visual = visual,
                                    boxSize = 42.dp,
                                    iconSize = 21.dp,
                                    shape = RoundedCornerShape(13.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = cat.name ?: "Danh mục",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = VcnTextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Surface(
                                            color = if (isExpense) VcnOrangeLight else VcnGreenBg,
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = if (isExpense) "Chi tiêu" else "Thu nhập",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isExpense) VcnOrange else VcnGreen,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                        if (CustomIconCodec.isCustomIcon(cat.iconName)) {
                                            Surface(
                                                color = PastelPurple,
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text(
                                                    text = "File riêng",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFF8E24AA),
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = "• $txCount GD",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = VcnTextSecondary
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    color = VcnOrangeLight,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    IconButton(
                                        onClick = {
                                            statusError = null
                                            onRequestEdit(cat)
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = "Sửa danh mục",
                                            tint = VcnOrange,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                val sameTypeCount = if (cat.isExpense != false) expenseCount else incomeCount
                                val isProtectedOther = cat.name.equals("Khác", ignoreCase = true)
                                val cannotDelete = txCount > 0 || isProtectedOther || sameTypeCount <= 1
                                Surface(
                                    color = if (cannotDelete) VcnCardSurface else VcnRedBg,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    IconButton(
                                        onClick = {
                                            when {
                                                txCount > 0 -> {
                                                    statusError = "Không thể xóa \"${cat.name}\" vì đang có $txCount giao dịch liên kết."
                                                    onRequestDelete(cat, txCount)
                                                }
                                                isProtectedOther -> {
                                                    statusError = "Không thể xóa danh mục mặc định \"Khác\"."
                                                }
                                                sameTypeCount <= 1 -> {
                                                    val typeLabel = if (cat.isExpense != false) "chi tiêu" else "thu nhập"
                                                    statusError = "Cần giữ lại ít nhất 1 danh mục $typeLabel."
                                                }
                                                else -> {
                                                    statusError = null
                                                    onRequestDelete(cat, txCount)
                                                }
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.DeleteOutline,
                                            contentDescription = "Xóa danh mục",
                                            tint = if (cannotDelete) VcnTextSecondary else VcnRed,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Cửa sổ lớn Thêm / Chỉnh sửa danh mục kèm bản xem trước trực tiếp và Kho 25 icon danh mục.
 */
@Composable
internal fun CategoryEditorDialog(
    category: CategoryItem? = null,
    existingCategoryNames: List<String>,
    onSave: (name: String, isExpense: Boolean, iconName: String) -> Unit,
    onDismiss: () -> Unit
) {
    val isEdit = category != null
    var nameText by remember(category?.id) { mutableStateOf(category?.name.orEmpty()) }
    var isExpense by remember(category?.id) { mutableStateOf(category?.isExpense != false) }
    var selectedIconKey by remember(category?.id) {
        mutableStateOf(
            if (isEdit) {
                CategoryUiHelper.resolveCategoryIconKey(category.name, category.iconName)
            } else {
                "Fastfood"
            }
        )
    }
    var errorText by remember(category?.id) { mutableStateOf<String?>(null) }

    val previewVisual = CategoryUiHelper.getCategoryVisual(nameText, selectedIconKey)

    VcnLargeDialog(
        title = if (isEdit) "Chỉnh sửa danh mục" else "Thêm danh mục mới",
        subtitle = if (isEdit) {
            "Đổi tên, tải file ảnh icon từ máy hoặc chọn kho biểu tượng"
        } else {
            "Tạo danh mục riêng với file ảnh từ máy hoặc kho biểu tượng"
        },
        icon = previewVisual.icon,
        iconBitmap = previewVisual.customBitmap,
        iconBg = previewVisual.bgColor,
        iconTint = previewVisual.tintColor,
        heightFraction = 0.88f,
        onDismiss = onDismiss,
        footer = {
            VcnDialogActionRow(
                dismissLabel = "Hủy",
                confirmLabel = if (isEdit) "Lưu danh mục" else "Thêm danh mục",
                onDismiss = onDismiss,
                onConfirm = {
                    val trimmed = nameText.trim()
                    val duplicate = existingCategoryNames.any { it.equals(trimmed, ignoreCase = true) }
                    val renamingOther = isEdit &&
                        category.name.equals("Khác", ignoreCase = true) &&
                        !trimmed.equals("Khác", ignoreCase = true)
                    when {
                        trimmed.isBlank() -> errorText = "Tên danh mục không được để trống."
                        renamingOther -> errorText = "Không thể đổi tên danh mục mặc định \"Khác\"."
                        duplicate -> errorText = "Danh mục \"$trimmed\" đã tồn tại."
                        else -> onSave(trimmed, isExpense, selectedIconKey)
                    }
                }
            )
        }
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Xem trước danh mục trực tiếp
            Surface(
                color = VcnSoftGray,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, VcnOrangeBorder),
                modifier = Modifier.fillMaxWidth()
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
                        VcnVisualBadge(
                            visual = previewVisual,
                            boxSize = 46.dp,
                            iconSize = 24.dp,
                            shape = RoundedCornerShape(14.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = nameText.trim().ifBlank { "Tên danh mục" },
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Bold,
                                color = VcnTextPrimary
                            )
                            Text(
                                text = if (isExpense) "Danh mục Chi tiêu" else "Danh mục Thu nhập",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isExpense) VcnOrange else VcnGreen,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            if (!isEdit) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        color = if (isExpense) VcnOrangeLight else VcnSoftGray,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.2.dp, if (isExpense) VcnOrange else VcnDividerGray),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                isExpense = true
                                if (selectedIconKey == "Wallet") selectedIconKey = "Fastfood"
                            }
                    ) {
                        Text(
                            text = "Chi tiêu",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isExpense) VcnOrange else VcnTextSecondary,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    }
                    Surface(
                        color = if (!isExpense) VcnGreenBg else VcnSoftGray,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.2.dp, if (!isExpense) VcnGreen else VcnDividerGray),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                isExpense = false
                                if (selectedIconKey == "Fastfood") selectedIconKey = "Wallet"
                            }
                    ) {
                        Text(
                            text = "Thu nhập",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = if (!isExpense) VcnGreen else VcnTextSecondary,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    }
                }
            }

            OutlinedTextField(
                value = nameText,
                onValueChange = {
                    nameText = it
                    errorText = null
                },
                label = { Text("Tên danh mục (vd: Thú cưng, Thể thao)") },
                singleLine = true,
                shape = VcnDialogFieldShape,
                colors = vcnOutlinedTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            if (!errorText.isNullOrBlank()) {
                Surface(
                    color = VcnRedBg,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errorText!!,
                        style = MaterialTheme.typography.labelSmall,
                        color = VcnRed,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            HorizontalDivider(color = VcnDividerGray, thickness = 0.8.dp)

            // Tải file icon / ảnh tùy ý từ thiết bị
            VcnCustomIconUploadCard(
                selectedKey = selectedIconKey,
                fallbackBuiltInKey = CategoryUiHelper.defaultCategoryIconKey(nameText.trim()),
                onCustomIconSelected = { selectedIconKey = it },
                onResetToBuiltIn = { selectedIconKey = it }
            )

            HorizontalDivider(color = VcnDividerGray, thickness = 0.8.dp)

            // Kho 25 icon danh mục có sẵn
            VcnIconPickerSection(
                title = "Hoặc chọn biểu tượng có sẵn",
                options = CategoryUiHelper.categoryIconCatalog,
                selectedKey = selectedIconKey,
                onSelect = { selectedIconKey = it }
            )
        }
    }
}

@Composable
internal fun CurrencySettingsDialog(
    currentCurrencyCode: String,
    currentDarkMode: Boolean,
    onSave: (String, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedCurrency by remember(currentCurrencyCode) { mutableStateOf(currentCurrencyCode) }
    var selectedDarkMode by remember(currentDarkMode) { mutableStateOf(currentDarkMode) }
    val currencyOptions = listOf(
        Triple("VND", "Việt Nam Đồng (VND)", "Định dạng: 1.500.000 đ"),
        Triple("USD", "Đô la Mỹ (USD)", "Định dạng: $60.00 (1 USD ≈ 25.000 đ)")
    )

    VcnPopupDialog(
        title = "Giao diện & Tiền tệ",
        subtitle = "Tùy chỉnh chế độ Sáng/Tối và đơn vị hiển thị",
        icon = Icons.Default.Language,
        iconBg = PastelTeal,
        iconTint = Color(0xFF00897B),
        onDismiss = onDismiss,
        footer = {
            VcnDialogActionRow(
                dismissLabel = "Hủy",
                confirmLabel = "Lưu cài đặt",
                onDismiss = onDismiss,
                onConfirm = { onSave(selectedCurrency, selectedDarkMode) }
            )
        }
    ) {
        Text(
            text = "Chế độ giao diện",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = VcnTextPrimary
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ThemePreviewCard(
                label = "Sáng",
                sublabel = "Trắng cam năng động",
                icon = Icons.Default.LightMode,
                previewBg = Color(0xFFF7F8FA),
                previewBar = Color(0xFFFFFFFF),
                selected = !selectedDarkMode,
                onClick = { selectedDarkMode = false },
                modifier = Modifier.weight(1f)
            )
            ThemePreviewCard(
                label = "Tối",
                sublabel = "Dịu mắt ban đêm",
                icon = Icons.Default.DarkMode,
                previewBg = Color(0xFF0F131A),
                previewBar = Color(0xFF1A202C),
                selected = selectedDarkMode,
                onClick = { selectedDarkMode = true },
                modifier = Modifier.weight(1f)
            )
        }

        HorizontalDivider(color = VcnDividerGray, thickness = 0.8.dp)

        Text(
            text = "Đơn vị tiền tệ",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = VcnTextPrimary
        )

        currencyOptions.forEach { (code, title, sample) ->
            val isSelected = selectedCurrency == code
            Surface(
                color = if (isSelected) VcnOrangeLight else VcnSoftGray,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(
                    width = if (isSelected) 1.5.dp else 1.dp,
                    color = if (isSelected) VcnOrange else VcnDividerGray
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { selectedCurrency = code }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = isSelected,
                        onClick = { selectedCurrency = code },
                        colors = RadioButtonDefaults.colors(selectedColor = VcnOrange)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Column {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = VcnTextPrimary
                        )
                        Text(
                            text = sample,
                            style = MaterialTheme.typography.labelSmall,
                            color = VcnTextSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemePreviewCard(
    label: String,
    sublabel: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    previewBg: Color,
    previewBar: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (selected) VcnOrangeLight else VcnSoftGray,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(if (selected) 1.8.dp else 1.dp, if (selected) VcnOrange else VcnDividerGray),
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() }
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Mini UI preview swatch
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(previewBg)
                    .padding(6.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.55f)
                            .height(7.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(VcnOrange)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(16.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(previewBar)
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (selected) VcnOrange else VcnTextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) VcnOrange else VcnTextPrimary
                    )
                }
                if (selected) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = VcnOrange,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Text(
                text = sublabel,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 10.sp,
                color = VcnTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun TransferWalletDialog(
    wallets: List<WalletAccount>,
    onTransfer: (fromWalletId: String?, toWalletId: String?, amount: Double, note: String) -> String?,
    onDismiss: () -> Unit
) {
    var fromWallet by remember(wallets) { mutableStateOf(wallets.firstOrNull()) }
    var toWallet by remember(wallets) { mutableStateOf(wallets.getOrNull(1) ?: wallets.firstOrNull()) }
    var amountText by remember { mutableStateOf("") }
    var noteText by remember { mutableStateOf("") }
    var fromMenuExpanded by remember { mutableStateOf(false) }
    var toMenuExpanded by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val quickAmounts = listOf(100_000L to "100k", 200_000L to "200k", 500_000L to "500k", 1_000_000L to "1tr")

    VcnPopupDialog(
        title = "Chuyển tiền giữa ví",
        subtitle = "Cập nhật số dư 2 ví • Không tính vào thu/chi tháng",
        icon = Icons.Default.SwapHoriz,
        iconBg = PastelOrange,
        iconTint = VcnOrange,
        onDismiss = onDismiss,
        footer = {
            VcnDialogActionRow(
                dismissLabel = "Hủy",
                confirmLabel = "Chuyển tiền",
                confirmIcon = Icons.Default.SwapHoriz,
                onDismiss = onDismiss,
                onConfirm = {
                    val amt = amountText.toDoubleOrNull() ?: 0.0
                    val err = onTransfer(fromWallet?.id, toWallet?.id, amt, noteText.trim())
                    if (err != null) {
                        errorText = err
                    } else {
                        onDismiss()
                    }
                }
            )
        }
    ) {
        // Ví nguồn
        WalletSelectorField(
            label = "Từ ví nguồn",
            wallet = fromWallet,
            wallets = wallets,
            expanded = fromMenuExpanded,
            onExpandChange = { fromMenuExpanded = it },
            onSelect = { w ->
                fromWallet = w
                errorText = null
            }
        )

        // Nút đảo nhanh ví nguồn <-> ví đích
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center
        ) {
            Surface(
                color = VcnOrangeLight,
                shape = CircleShape,
                border = BorderStroke(1.dp, VcnOrangeBorder),
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable {
                        val tmp = fromWallet
                        fromWallet = toWallet
                        toWallet = tmp
                        errorText = null
                    }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Default.SwapHoriz, contentDescription = null, tint = VcnOrange, modifier = Modifier.size(16.dp))
                    Text(
                        text = "Đổi chiều ví",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = VcnOrange
                    )
                }
            }
        }

        // Ví đích
        WalletSelectorField(
            label = "Đến ví đích",
            wallet = toWallet,
            wallets = wallets,
            expanded = toMenuExpanded,
            onExpandChange = { toMenuExpanded = it },
            onSelect = { w ->
                toWallet = w
                errorText = null
            }
        )

        OutlinedTextField(
            value = amountText,
            onValueChange = { v ->
                amountText = v.filter { it.isDigit() }.take(12)
                errorText = null
            },
            label = { Text("Số tiền chuyển (VND)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            shape = VcnDialogFieldShape,
            colors = vcnOutlinedTextFieldColors(),
            modifier = Modifier.fillMaxWidth()
        )

        // Gợi ý số tiền nhanh
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            quickAmounts.forEach { (value, label) ->
                val active = amountText == value.toString()
                Surface(
                    color = if (active) VcnOrangeLight else VcnSoftGray,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (active) VcnOrange else VcnDividerGray),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            amountText = value.toString()
                            errorText = null
                        }
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (active) VcnOrange else VcnTextSecondary,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
            }
        }
        VcnUsdInputHint()

        OutlinedTextField(
            value = noteText,
            onValueChange = { noteText = it },
            label = { Text("Ghi chú (không bắt buộc)") },
            singleLine = true,
            shape = VcnDialogFieldShape,
            colors = vcnOutlinedTextFieldColors(),
            modifier = Modifier.fillMaxWidth()
        )

        if (!errorText.isNullOrBlank()) {
            Surface(
                color = VcnRedBg,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = errorText!!,
                    style = MaterialTheme.typography.labelSmall,
                    color = VcnRed,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }
    }
}

@Composable
private fun WalletSelectorField(
    label: String,
    wallet: WalletAccount?,
    wallets: List<WalletAccount>,
    expanded: Boolean,
    onExpandChange: (Boolean) -> Unit,
    onSelect: (WalletAccount) -> Unit
) {
    val visual = CategoryUiHelper.getWalletVisual(wallet?.iconName)
    Box(modifier = Modifier.fillMaxWidth()) {
        Surface(
            color = VcnSoftGray,
            shape = VcnDialogFieldShape,
            border = BorderStroke(1.dp, VcnDividerGray),
            modifier = Modifier
                .fillMaxWidth()
                .clip(VcnDialogFieldShape)
                .clickable { onExpandChange(true) }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    VcnVisualBadge(
                        visual = visual,
                        boxSize = 34.dp,
                        iconSize = 18.dp,
                        shape = RoundedCornerShape(10.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(label, style = MaterialTheme.typography.labelSmall, color = VcnTextSecondary)
                        Text(
                            text = "${wallet?.name ?: "Chọn ví"} • ${CategoryUiHelper.formatVnd(wallet?.balance)}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = VcnTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = VcnTextSecondary)
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { onExpandChange(false) },
            containerColor = VcnCardSurface,
            shape = VcnDropdownShape,
            tonalElevation = 0.dp
        ) {
            wallets.forEach { w ->
                val itemVisual = CategoryUiHelper.getWalletVisual(w.iconName)
                DropdownMenuItem(
                    leadingIcon = {
                        VcnVisualBadge(
                            visual = itemVisual,
                            boxSize = 28.dp,
                            iconSize = 15.dp,
                            shape = CircleShape
                        )
                    },
                    text = {
                        Text(
                            text = "${w.name ?: "Ví"} • ${CategoryUiHelper.formatVnd(w.balance)}",
                            color = VcnTextPrimary,
                            fontWeight = FontWeight.Medium
                        )
                    },
                    onClick = {
                        onSelect(w)
                        onExpandChange(false)
                    }
                )
            }
        }
    }
}

@Composable
internal fun HelpAndFeedbackDialog(
    appVersion: String,
    onReplayOnboarding: () -> Unit = {},
    onSendFeedbackEmail: () -> Unit,
    onDismiss: () -> Unit
) {
    val faqs = listOf(
        "Làm sao xóa toàn bộ dữ liệu hoặc đặt lại sổ từ đầu?" to
            "Vào tab Cá nhân (góc dưới bên phải) → chọn mục Bảo mật & Dữ liệu → bấm \"Đặt lại dữ liệu trống (0 giao dịch)\". Toàn bộ giao dịch và thông báo cũ sẽ được xóa sạch, số dư tất cả ví sẽ đặt lại về 0 đ.",
        "Tôi có thể đổi biểu tượng (icon) cho ví và danh mục không?" to
            "Có! Trong tab Cá nhân (Quản lý ví / Quản lý danh mục) hoặc ngay tại màn Nhập chi tiêu (Thêm danh mục / Mẫu thường dùng), bạn có thể tải file ảnh riêng (PNG, JPG, WebP) từ thiết bị hoặc chọn từ kho icon có sẵn.",
        "Làm sao sửa hoặc xóa một giao dịch đã ghi?" to
            "Chạm trực tiếp vào dòng giao dịch ở màn Tổng quan hoặc tab Giao dịch để mở chi tiết, sau đó bấm Sửa giao dịch hoặc Xóa. Số dư ví và ngân sách tháng sẽ tự động cập nhật lại.",
        "Dữ liệu của tôi được lưu ở đâu? Chế độ Khách có mất dữ liệu không?" to
            "Mọi giao dịch, ví, danh mục và ngân sách được đồng bộ trên Firebase Firestore theo tài khoản của bạn. Nếu đang dùng Chế độ Khách, khi đăng ký bằng email hệ thống sẽ tự động nâng cấp và giữ nguyên toàn bộ dữ liệu.",
        "Tại sao không thể xóa một số ví hoặc danh mục?" to
            "VCN chặn xóa ví và danh mục đang có giao dịch liên kết để tránh sai lệch báo cáo. Bạn có thể đổi tên, đổi icon hoặc xóa các giao dịch liên quan trước.",
        "Cảnh báo 80% / 100% ngân sách hoạt động thế nào?" to
            "Khi chi tiêu trong tháng của một danh mục chạm 80% hoặc vượt 100% hạn mức, ứng dụng sẽ gửi cảnh báo và hiển thị chấm cam trên biểu tượng chuông ở màn Tổng quan."
    )

    VcnLargeDialog(
        title = "Trợ giúp & Phản hồi",
        subtitle = "VCN Quản lý chi tiêu cá nhân • v$appVersion",
        icon = Icons.AutoMirrored.Filled.HelpOutline,
        iconBg = PastelOrange,
        iconTint = VcnOrange,
        heightFraction = 0.86f,
        onDismiss = onDismiss,
        footer = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onSendFeedbackEmail,
                    shape = VcnDialogButtonShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VcnOrange,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Email,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Gửi email phản hồi",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                TextButton(
                    onClick = onDismiss,
                    colors = ButtonDefaults.textButtonColors(contentColor = VcnTextSecondary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp)
                ) {
                    Text(
                        text = "Đóng",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Câu hỏi thường gặp & Hướng dẫn nhanh",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = VcnTextPrimary
            )

            faqs.forEach { (question, answer) ->
                Surface(
                    color = VcnSoftGray,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, VcnDividerGray),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = question,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = VcnTextPrimary
                        )
                        Text(
                            text = answer,
                            style = MaterialTheme.typography.bodySmall,
                            lineHeight = 19.sp,
                            color = VcnTextSecondary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            OutlinedButton(
                onClick = onReplayOnboarding,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, VcnOrange.copy(alpha = 0.55f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = VcnOrange),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.PlayCircleOutline,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Xem lại hướng dẫn sử dụng",
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
internal fun ReminderTimePickerDialog(
    initialHour: Int,
    initialMinute: Int,
    onConfirm: (Int, Int) -> Unit,
    onTestNotification: () -> Unit = {},
    onDismiss: () -> Unit
) {
    var selectedHour by remember { mutableIntStateOf(initialHour.coerceIn(0, 23)) }
    var selectedMinute by remember { mutableIntStateOf(initialMinute.coerceIn(0, 59)) }
    var useDirectInput by remember { mutableStateOf(false) }
    var hourText by remember { mutableStateOf(String.format(Locale.US, "%02d", initialHour.coerceIn(0, 23))) }
    var minuteText by remember { mutableStateOf(String.format(Locale.US, "%02d", initialMinute.coerceIn(0, 59))) }
    var inputError by remember { mutableStateOf<String?>(null) }
    var testFeedback by remember { mutableStateOf<String?>(null) }

    fun applyTime(h: Int, m: Int) {
        val safeH = h.coerceIn(0, 23)
        val safeM = m.coerceIn(0, 59)
        selectedHour = safeH
        selectedMinute = safeM
        hourText = String.format(Locale.US, "%02d", safeH)
        minuteText = String.format(Locale.US, "%02d", safeM)
        inputError = null
    }

    val quickPresets = listOf(
        8 to 0, 12 to 0, 18 to 30,
        20 to 0, 20 to 30, 21 to 30
    )

    VcnPopupDialog(
        title = "Chọn giờ nhắc nhở",
        subtitle = "VCN sẽ nhắc ghi chi tiêu vào khung giờ này mỗi ngày",
        icon = Icons.Default.Notifications,
        iconBg = PastelOrange,
        iconTint = VcnOrange,
        onDismiss = onDismiss,
        footer = {
            VcnDialogActionRow(
                dismissLabel = "Hủy",
                confirmLabel = "Lưu giờ nhắc",
                onDismiss = onDismiss,
                onConfirm = {
                    if (useDirectInput) {
                        val h = hourText.toIntOrNull()
                        val m = minuteText.toIntOrNull()
                        if (h == null || h !in 0..23 || m == null || m !in 0..59) {
                            inputError = "Vui lòng nhập giờ từ 00–23 và phút từ 00–59."
                            return@VcnDialogActionRow
                        }
                        onConfirm(h, m)
                    } else {
                        onConfirm(selectedHour, selectedMinute)
                    }
                }
            )
        }
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Thanh giờ đã chọn + Nút chuyển Cuộn chọn / Nhập số
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = VcnOrangeLight,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, VcnOrangeBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = null,
                            tint = VcnOrange,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = String.format(Locale.US, "Hằng ngày • %02d:%02d", selectedHour, selectedMinute),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = VcnOrange
                        )
                    }
                }

                Surface(
                    color = VcnSoftGray,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, VcnDividerGray),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            useDirectInput = !useDirectInput
                            hourText = String.format(Locale.US, "%02d", selectedHour)
                            minuteText = String.format(Locale.US, "%02d", selectedMinute)
                            inputError = null
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (useDirectInput) Icons.Default.Schedule else Icons.Default.Keyboard,
                            contentDescription = null,
                            tint = VcnOrange,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (useDirectInput) "Cuộn chọn" else "Nhập số",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = VcnOrange
                        )
                    }
                }
            }

            // Gợi ý nhanh các khung giờ phổ biến (2 hàng x 3 cột)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                quickPresets.chunked(3).forEach { rowPresets ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowPresets.forEach { (presetH, presetM) ->
                            val isSelected = selectedHour == presetH && selectedMinute == presetM
                            Surface(
                                color = if (isSelected) VcnOrangeLight else VcnSoftGray,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) VcnOrange else VcnDividerGray
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { applyTime(presetH, presetM) }
                            ) {
                                Text(
                                    text = String.format(Locale.US, "%02d:%02d", presetH, presetM),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    color = if (isSelected) VcnOrange else VcnTextPrimary,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (useDirectInput) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = hourText,
                        onValueChange = { raw ->
                            val digits = raw.filter { it.isDigit() }.take(2)
                            hourText = digits
                            inputError = null
                            digits.toIntOrNull()?.takeIf { it in 0..23 }?.let { selectedHour = it }
                        },
                        label = { Text("Giờ (0–23)") },
                        singleLine = true,
                        textStyle = TextStyle(
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            color = VcnTextPrimary
                        ),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = VcnDialogFieldShape,
                        colors = vcnOutlinedTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = ":",
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = VcnOrange
                    )
                    OutlinedTextField(
                        value = minuteText,
                        onValueChange = { raw ->
                            val digits = raw.filter { it.isDigit() }.take(2)
                            minuteText = digits
                            inputError = null
                            digits.toIntOrNull()?.takeIf { it in 0..59 }?.let { selectedMinute = it }
                        },
                        label = { Text("Phút (0–59)") },
                        singleLine = true,
                        textStyle = TextStyle(
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            color = VcnTextPrimary
                        ),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = VcnDialogFieldShape,
                        colors = vcnOutlinedTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                Surface(
                    color = VcnSoftGray,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, VcnDividerGray),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        VcnNumberWheelColumn(
                            label = "Giờ",
                            value = selectedHour,
                            maxValue = 23,
                            onValueChange = { applyTime(it, selectedMinute) }
                        )
                        Text(
                            text = ":",
                            fontSize = 28.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = VcnOrange,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                        VcnNumberWheelColumn(
                            label = "Phút",
                            value = selectedMinute,
                            maxValue = 59,
                            onValueChange = { applyTime(selectedHour, it) }
                        )
                    }
                }
            }

            if (!inputError.isNullOrBlank()) {
                Surface(
                    color = VcnRedBg,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = inputError!!,
                        style = MaterialTheme.typography.labelSmall,
                        color = VcnRed,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            OutlinedButton(
                onClick = {
                    onTestNotification()
                    testFeedback = "Đã gửi thông báo thử. Kiểm tra thanh trạng thái hoặc cài đặt quyền nếu không thấy."
                },
                shape = VcnDialogButtonShape,
                border = BorderStroke(1.dp, VcnOrangeBorder),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = VcnOrange),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Default.Notifications,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Gửi thử thông báo ngay", fontWeight = FontWeight.Bold)
            }
            if (!testFeedback.isNullOrBlank()) {
                Surface(
                    color = VcnGreenBg,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = testFeedback!!,
                        style = MaterialTheme.typography.labelSmall,
                        color = VcnGreen,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun VcnNumberWheelColumn(
    label: String,
    value: Int,
    maxValue: Int,
    onValueChange: (Int) -> Unit
) {
    val itemHeightDp = 44.dp
    val itemHeightPx = with(LocalDensity.current) { itemHeightDp.toPx() }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = value.coerceIn(0, maxValue))
    val currentValue by rememberUpdatedState(value)
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val scope = rememberCoroutineScope()

    LaunchedEffect(listState, maxValue, itemHeightPx) {
        snapshotFlow { listState.isScrollInProgress }
            .distinctUntilChanged()
            .filter { !it }
            .collect {
                val centered = (
                    listState.firstVisibleItemIndex +
                        if (listState.firstVisibleItemScrollOffset >= itemHeightPx / 2f) 1 else 0
                    ).coerceIn(0, maxValue)
                if (centered != currentValue) {
                    currentOnValueChange(centered)
                }
            }
    }

    LaunchedEffect(value) {
        val currentCentered = (
            listState.firstVisibleItemIndex +
                if (listState.firstVisibleItemScrollOffset >= itemHeightPx / 2f) 1 else 0
            ).coerceIn(0, maxValue)
        if (currentCentered != value && !listState.isScrollInProgress) {
            listState.animateScrollToItem(value.coerceIn(0, maxValue))
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = VcnTextSecondary
        )
        Box(
            modifier = Modifier
                .width(92.dp)
                .height(itemHeightDp * 3),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                color = VcnOrangeLight,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.2.dp, VcnOrangeBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(itemHeightDp)
            ) {}

            LazyColumn(
                state = listState,
                flingBehavior = rememberSnapFlingBehavior(lazyListState = listState),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxSize()
            ) {
                item(key = "top_spacer") {
                    Spacer(modifier = Modifier.height(itemHeightDp))
                }
                items(count = maxValue + 1, key = { it }) { num ->
                    val isSelected = num == value
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(itemHeightDp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                currentOnValueChange(num)
                                scope.launch { listState.animateScrollToItem(num) }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = String.format(Locale.US, "%02d", num),
                            fontSize = if (isSelected) 24.sp else 16.sp,
                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                            color = if (isSelected) VcnOrange else VcnTextSecondary.copy(alpha = 0.55f)
                        )
                    }
                }
                item(key = "bottom_spacer") {
                    Spacer(modifier = Modifier.height(itemHeightDp))
                }
            }
        }

        val count = maxValue + 1
        Row(
            modifier = Modifier.width(92.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                color = VcnCardSurface,
                shape = RoundedCornerShape(9.dp),
                border = BorderStroke(1.dp, VcnDividerGray),
                modifier = Modifier
                    .weight(1f)
                    .height(32.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .clickable { onValueChange((value - 1 + count) % count) }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Remove,
                        contentDescription = "Giảm $label",
                        tint = VcnTextPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Surface(
                color = VcnCardSurface,
                shape = RoundedCornerShape(9.dp),
                border = BorderStroke(1.dp, VcnDividerGray),
                modifier = Modifier
                    .weight(1f)
                    .height(32.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .clickable { onValueChange((value + 1) % count) }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Tăng $label",
                        tint = VcnTextPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}
