package com.example.mymoney.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.mymoney.data.model.TransactionItem
import com.example.mymoney.ui.theme.*
import com.example.mymoney.util.CustomIconCodec
import com.example.mymoney.util.VcnFeedbackManager
import kotlin.math.hypot

val VcnDialogShape = RoundedCornerShape(24.dp)
val VcnDropdownShape = RoundedCornerShape(14.dp)
val VcnDialogButtonShape = RoundedCornerShape(14.dp)
val VcnDialogFieldShape = RoundedCornerShape(14.dp)

/**
 * Bộ quan sát chạm thụ động bên trong các cửa sổ Dialog (vì Dialog có Window riêng ngoài MainActivity)
 * giúp mọi nút, chip, công tắc và mục danh sách trong hộp thoại đều phát âm thanh chạm đồng nhất.
 */
@Composable
fun Modifier.vcnDialogTapSound(): Modifier {
    val view = LocalView.current
    val touchSlop = LocalViewConfiguration.current.touchSlop
    return this.pointerInput(view, touchSlop) {
        awaitPointerEventScope {
            var downX = 0f
            var downY = 0f
            var downTime = 0L
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Final)
                val change = event.changes.firstOrNull() ?: continue
                if (change.pressed && !change.previousPressed) {
                    downX = change.position.x
                    downY = change.position.y
                    downTime = change.uptimeMillis
                } else if (!change.pressed && change.previousPressed) {
                    val moved = hypot(change.position.x - downX, change.position.y - downY)
                    val duration = change.uptimeMillis - downTime
                    if (moved <= touchSlop && duration in 0..450) {
                        VcnFeedbackManager.playGlobalTapIfSilent(view)
                    }
                }
            }
        }
    }
}

/**
 * Hiển thị badge biểu tượng chuẩn VCN — tự động ưu tiên file ảnh/icon người dùng tải lên nếu có,
 * nếu không hiển thị icon vector từ kho biểu tượng có sẵn.
 */
@Composable
fun VcnVisualBadge(
    visual: CategoryVisual,
    boxSize: Dp,
    iconSize: Dp,
    shape: Shape = CircleShape,
    backgroundColor: Color = visual.bgColor,
    tintColor: Color = visual.tintColor
) {
    Box(
        modifier = Modifier
            .size(boxSize)
            .clip(shape)
            .background(backgroundColor, shape),
        contentAlignment = Alignment.Center
    ) {
        if (visual.customBitmap != null) {
            Image(
                bitmap = visual.customBitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(shape)
            )
        } else {
            Icon(
                imageVector = visual.icon,
                contentDescription = null,
                tint = tintColor,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}

/**
 * Ảnh đại diện (Avatar) tròn chuẩn VCN: hiển thị ảnh người dùng tự tải lên (đồng bộ Firestore),
 * mặc định hiện icon Người trên nền cam thương hiệu; hỗ trợ gắn huy hiệu camera để đổi ảnh nhanh.
 */
@Composable
fun VcnUserAvatar(
    avatarData: String?,
    size: Dp = 48.dp,
    showEditBadge: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val bitmap = remember(avatarData) { CustomIconCodec.decodeIconToBitmap(avatarData) }
    val baseModifier = Modifier
        .size(size)
        .then(
            if (onClick != null) {
                Modifier
                    .clip(CircleShape)
                    .clickable { onClick() }
            } else {
                Modifier
            }
        )

    Box(modifier = baseModifier) {
        Surface(
            shape = CircleShape,
            color = VcnOrange,
            border = if (bitmap != null) BorderStroke(1.5.dp, VcnOrangeBorder) else null,
            modifier = Modifier.fillMaxSize()
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap,
                        contentDescription = "Ảnh đại diện",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = "Ảnh đại diện",
                        tint = Color.White,
                        modifier = Modifier.size(size * 0.56f)
                    )
                }
            }
        }
        if (showEditBadge) {
            val badgeSize = (size * 0.36f).coerceIn(18.dp, 26.dp)
            Surface(
                shape = CircleShape,
                color = VcnCardSurface,
                border = BorderStroke(1.dp, VcnOrangeBorder),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(badgeSize)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.CameraAlt,
                        contentDescription = "Đổi ảnh đại diện",
                        tint = VcnOrange,
                        modifier = Modifier.size(badgeSize * 0.58f)
                    )
                }
            }
        }
    }
}

@Composable
fun vcnOutlinedTextFieldColors(): TextFieldColors = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = VcnOrange,
    unfocusedBorderColor = VcnDividerGray,
    focusedLabelColor = VcnOrange,
    unfocusedLabelColor = VcnTextSecondary,
    cursorColor = VcnOrange,
    focusedTextColor = VcnTextPrimary,
    unfocusedTextColor = VcnTextPrimary,
    focusedContainerColor = VcnSoftGray,
    unfocusedContainerColor = VcnSoftGray,
    disabledContainerColor = VcnSoftGray,
    disabledBorderColor = VcnDividerGray,
    disabledTextColor = VcnTextSecondary
)

@Composable
fun vcnDatePickerColors(): DatePickerColors = DatePickerDefaults.colors(
    containerColor = VcnCardSurface,
    titleContentColor = VcnTextPrimary,
    headlineContentColor = VcnTextPrimary,
    weekdayContentColor = VcnTextSecondary,
    subheadContentColor = VcnTextSecondary,
    navigationContentColor = VcnTextPrimary,
    yearContentColor = VcnTextPrimary,
    currentYearContentColor = VcnOrange,
    selectedYearContentColor = Color.White,
    selectedYearContainerColor = VcnOrange,
    dayContentColor = VcnTextPrimary,
    selectedDayContentColor = Color.White,
    selectedDayContainerColor = VcnOrange,
    todayContentColor = VcnOrange,
    todayDateBorderColor = VcnOrange,
    dayInSelectionRangeContainerColor = VcnOrangeLight,
    dayInSelectionRangeContentColor = VcnOrange,
    dividerColor = VcnDividerGray
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun vcnTimePickerColors(): TimePickerColors = TimePickerDefaults.colors(
    clockDialColor = VcnSoftGray,
    clockDialSelectedContentColor = Color.White,
    clockDialUnselectedContentColor = VcnTextPrimary,
    selectorColor = VcnOrange,
    containerColor = VcnCardSurface,
    periodSelectorBorderColor = VcnDividerGray,
    periodSelectorSelectedContainerColor = VcnOrangeLight,
    periodSelectorUnselectedContainerColor = VcnSoftGray,
    periodSelectorSelectedContentColor = VcnOrange,
    periodSelectorUnselectedContentColor = VcnTextSecondary,
    timeSelectorSelectedContainerColor = VcnOrangeLight,
    timeSelectorUnselectedContainerColor = VcnSoftGray,
    timeSelectorSelectedContentColor = VcnOrange,
    timeSelectorUnselectedContentColor = VcnTextPrimary
)

@Composable
fun VcnDialogTitleRow(
    title: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    iconBitmap: ImageBitmap? = null,
    iconBg: Color = VcnOrangeLight,
    iconTint: Color = VcnOrange,
    badgeText: String? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (iconBitmap != null || icon != null) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(iconBg, RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (iconBitmap != null) {
                        Image(
                            bitmap = iconBitmap,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(14.dp))
                        )
                    } else if (icon != null) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = iconTint,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = VcnTextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = VcnTextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        if (!badgeText.isNullOrBlank()) {
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                color = VcnOrangeLight,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, VcnOrangeBorder)
            ) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall,
                    color = VcnOrange,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                )
            }
        }
    }
}

/**
 * Cửa sổ lớn chuẩn VCN dành cho các màn quản lý danh sách, biểu mẫu nhiều trường, kho icon, thông báo, trợ giúp.
 */
@Composable
fun VcnLargeDialog(
    title: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    iconBitmap: ImageBitmap? = null,
    iconBg: Color = VcnOrangeLight,
    iconTint: Color = VcnOrange,
    badgeText: String? = null,
    heightFraction: Float = 0.86f,
    onDismiss: () -> Unit,
    footer: (@Composable ColumnScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(heightFraction)
                .imePadding()
                .vcnDialogTapSound(),
            shape = RoundedCornerShape(26.dp),
            color = VcnCardSurface,
            tonalElevation = 0.dp,
            shadowElevation = 12.dp,
            border = BorderStroke(1.dp, VcnDividerGray)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        VcnDialogTitleRow(
                            title = title,
                            subtitle = subtitle,
                            icon = icon,
                            iconBitmap = iconBitmap,
                            iconBg = iconBg,
                            iconTint = iconTint,
                            badgeText = badgeText
                        )
                    }
                    Surface(
                        color = VcnSoftGray,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, VcnDividerGray),
                        modifier = Modifier.size(36.dp)
                    ) {
                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Đóng",
                                tint = VcnTextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                HorizontalDivider(color = VcnDividerGray)

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    content = content
                )

                if (footer != null) {
                    HorizontalDivider(color = VcnDividerGray)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        content = footer
                    )
                }
            }
        }
    }
}

/**
 * Hộp thoại chuẩn VCN cỡ vừa/nhỏ (rộng 93%, tự co giãn chiều cao, có cuộn khi màn nhỏ).
 */
@Composable
fun VcnPopupDialog(
    title: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    iconBitmap: ImageBitmap? = null,
    iconBg: Color = VcnOrangeLight,
    iconTint: Color = VcnOrange,
    badgeText: String? = null,
    scrollable: Boolean = true,
    onDismiss: () -> Unit,
    footer: (@Composable ColumnScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.93f)
                .heightIn(max = 680.dp)
                .imePadding()
                .vcnDialogTapSound(),
            shape = VcnDialogShape,
            color = VcnCardSurface,
            tonalElevation = 0.dp,
            shadowElevation = 10.dp,
            border = BorderStroke(1.dp, VcnDividerGray)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        VcnDialogTitleRow(
                            title = title,
                            subtitle = subtitle,
                            icon = icon,
                            iconBitmap = iconBitmap,
                            iconBg = iconBg,
                            iconTint = iconTint,
                            badgeText = badgeText
                        )
                    }
                    Surface(
                        color = VcnSoftGray,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, VcnDividerGray),
                        modifier = Modifier.size(34.dp)
                    ) {
                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Đóng",
                                tint = VcnTextSecondary,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }

                HorizontalDivider(color = VcnDividerGray)

                val bodyModifier = if (scrollable) {
                    Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 16.dp)
                } else {
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp)
                }

                Column(
                    modifier = bodyModifier,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    content = content
                )

                if (footer != null) {
                    HorizontalDivider(color = VcnDividerGray)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        content = footer
                    )
                }
            }
        }
    }
}

/**
 * Cặp nút hành động cân đối (Hủy + Xác nhận) dùng thống nhất ở chân các hộp thoại VCN.
 */
@Composable
fun VcnDialogActionRow(
    dismissLabel: String = "Hủy",
    confirmLabel: String,
    confirmColor: Color = VcnOrange,
    confirmIcon: ImageVector? = null,
    enabled: Boolean = true,
    confirmEnabled: Boolean = enabled,
    dismissEnabled: Boolean = true,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedButton(
            onClick = onDismiss,
            enabled = dismissEnabled,
            shape = VcnDialogButtonShape,
            border = BorderStroke(1.dp, VcnDividerGray),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = VcnTextSecondary),
            modifier = Modifier
                .weight(1f)
                .height(46.dp)
        ) {
            Text(dismissLabel, fontWeight = FontWeight.SemiBold)
        }
        Button(
            onClick = onConfirm,
            enabled = confirmEnabled,
            shape = VcnDialogButtonShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = confirmColor,
                contentColor = Color.White
            ),
            modifier = Modifier
                .weight(1.35f)
                .height(46.dp)
        ) {
            if (confirmIcon != null) {
                Icon(
                    imageVector = confirmIcon,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = confirmLabel,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Thẻ nhập file ảnh / icon từ thiết bị (PNG, JPG, WebP) — dành cho màn Quản lý Danh mục & Quản lý Ví.
 */
@Composable
fun VcnCustomIconUploadCard(
    selectedKey: String,
    fallbackBuiltInKey: String,
    onCustomIconSelected: (String) -> Unit,
    onResetToBuiltIn: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isEncoding by remember { mutableStateOf(false) }
    var uploadError by remember { mutableStateOf<String?>(null) }
    val isUsingCustom = CustomIconCodec.isCustomIcon(selectedKey)
    val customBitmap = remember(selectedKey) { CustomIconCodec.decodeIconToBitmap(selectedKey) }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null && !isEncoding) {
            isEncoding = true
            scope.launch {
                val encoded = withContext(Dispatchers.IO) {
                    CustomIconCodec.encodeUriToIconString(context, uri)
                }
                isEncoding = false
                if (encoded != null) {
                    uploadError = null
                    onCustomIconSelected(encoded)
                } else {
                    uploadError = "Không thể đọc file ảnh này. Vui lòng chọn file PNG, JPG hoặc WebP."
                }
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Tải file icon riêng từ thiết bị",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = VcnTextPrimary
        )

        Surface(
            color = if (isUsingCustom) VcnOrangeLight else VcnSoftGray,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(
                width = if (isUsingCustom) 1.5.dp else 1.dp,
                color = if (isUsingCustom) VcnOrange else VcnDividerGray
            ),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable(enabled = !isEncoding) { filePickerLauncher.launch(arrayOf("image/*")) }
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isUsingCustom) VcnCardSurface else PastelOrange, RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (customBitmap != null) {
                            Image(
                                bitmap = customBitmap,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(14.dp))
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.UploadFile,
                                contentDescription = null,
                                tint = VcnOrange,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isUsingCustom) {
                                "Đang dùng file icon riêng của bạn"
                            } else {
                                "Thêm file ảnh / icon tùy chọn"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isUsingCustom) VcnOrange else VcnTextPrimary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Chọn file PNG, JPG hoặc WebP từ máy để làm biểu tượng riêng (tự động cắt vuông & đồng bộ).",
                            style = MaterialTheme.typography.labelSmall,
                            color = VcnTextSecondary
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { filePickerLauncher.launch(arrayOf("image/*")) },
                        enabled = !isEncoding,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = VcnOrange,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
                    ) {
                        Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = when {
                                isEncoding -> "Đang xử lý ảnh..."
                                isUsingCustom -> "Đổi file khác"
                                else -> "Chọn file từ máy"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (isUsingCustom) {
                        OutlinedButton(
                            onClick = {
                                uploadError = null
                                onResetToBuiltIn(fallbackBuiltInKey)
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, VcnDividerGray),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = VcnTextSecondary),
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp)
                        ) {
                            Text(
                                text = "Về icon có sẵn",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        if (!uploadError.isNullOrBlank()) {
            Surface(
                color = VcnRedBg,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = uploadError!!,
                    style = MaterialTheme.typography.labelSmall,
                    color = VcnRed,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }
    }
}

/**
 * Kho chọn biểu tượng có sẵn (Icon Picker) trực quan dạng lưới 4 cột cho Ví, Danh mục & Mẫu thường dùng.
 */
@Composable
fun VcnIconPickerSection(
    title: String = "Chọn biểu tượng có sẵn",
    options: List<VcnIconOption>,
    selectedKey: String,
    onSelect: (String) -> Unit
) {
    val isCustom = CustomIconCodec.isCustomIcon(selectedKey)
    val selectedOption = options.firstOrNull { it.key == selectedKey }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = VcnTextPrimary
            )
            if (isCustom) {
                Surface(
                    color = VcnOrangeLight,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, VcnOrangeBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Image,
                            contentDescription = null,
                            tint = VcnOrange,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "File ảnh riêng",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = VcnOrange
                        )
                    }
                }
            } else if (selectedOption != null) {
                Surface(
                    color = selectedOption.bgColor,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = selectedOption.icon,
                            contentDescription = null,
                            tint = selectedOption.tintColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = selectedOption.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = selectedOption.tintColor
                        )
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            options.chunked(4).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowItems.forEach { opt ->
                        val isSelected = !isCustom && opt.key == selectedKey
                        Surface(
                            color = if (isSelected) VcnOrangeLight else VcnSoftGray,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                width = if (isSelected) 1.8.dp else 1.dp,
                                color = if (isSelected) VcnOrange else VcnDividerGray
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelect(opt.key) }
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 10.dp, horizontal = 4.dp)
                            ) {
                                if (isSelected) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(end = 2.dp)
                                            .size(16.dp)
                                            .background(VcnOrange, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(11.dp)
                                        )
                                    }
                                }
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .background(opt.bgColor, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = opt.icon,
                                            contentDescription = opt.label,
                                            tint = opt.tintColor,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                    Text(
                                        text = opt.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 10.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) VcnOrange else VcnTextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                    repeat(4 - rowItems.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
fun VcnTransactionDetailDialog(
    item: TransactionItem,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val isExp = item.isExpense ?: true
    val visual = CategoryUiHelper.getCategoryVisual(item.categoryName)
    var confirmDelete by remember(item.id) { mutableStateOf(false) }

    VcnPopupDialog(
        title = item.title ?: "Chi tiết giao dịch",
        subtitle = if (isExp) "Khoản chi tiêu" else "Khoản thu nhập",
        icon = visual.icon,
        iconBitmap = visual.customBitmap,
        iconBg = visual.bgColor,
        iconTint = visual.tintColor,
        onDismiss = onDismiss,
        footer = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (confirmDelete) {
                    OutlinedButton(
                        onClick = { confirmDelete = false },
                        shape = VcnDialogButtonShape,
                        border = BorderStroke(1.dp, VcnDividerGray),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = VcnTextSecondary),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                    ) {
                        Text("Hủy", fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = onDelete,
                        shape = VcnDialogButtonShape,
                        colors = ButtonDefaults.buttonColors(containerColor = VcnRed, contentColor = Color.White),
                        modifier = Modifier
                            .weight(1.4f)
                            .height(46.dp)
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Xác nhận xóa", fontWeight = FontWeight.Bold)
                    }
                } else {
                    OutlinedButton(
                        onClick = { confirmDelete = true },
                        shape = VcnDialogButtonShape,
                        border = BorderStroke(1.dp, VcnRed.copy(alpha = 0.45f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = VcnRedBg,
                            contentColor = VcnRed
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Xóa", fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = onEdit,
                        shape = VcnDialogButtonShape,
                        colors = ButtonDefaults.buttonColors(containerColor = VcnOrange, contentColor = Color.White),
                        modifier = Modifier
                            .weight(1.4f)
                            .height(46.dp)
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Sửa giao dịch", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    ) {
        Surface(
            color = if (isExp) VcnRedBg else VcnGreenBg,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(
                1.dp,
                if (isExp) VcnRed.copy(alpha = 0.18f) else VcnGreen.copy(alpha = 0.22f)
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (isExp) "Số tiền chi" else "Số tiền thu",
                    style = MaterialTheme.typography.labelMedium,
                    color = VcnTextSecondary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${if (isExp) "-" else "+"}${CategoryUiHelper.formatVnd(item.amount)}",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isExp) VcnRed else VcnGreen
                )
            }
        }

        Surface(
            color = VcnSoftGray,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, VcnDividerGray),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DetailInfoRow("Danh mục", item.categoryName ?: "Khác")
                HorizontalDivider(color = VcnDividerGray, thickness = 0.8.dp)
                DetailInfoRow("Ví / Tài khoản", item.walletName ?: "Ví MoMo")
                HorizontalDivider(color = VcnDividerGray, thickness = 0.8.dp)
                DetailInfoRow("Thời gian", "${item.dateGroup ?: ""} • ${item.time ?: ""}")
                if (!item.note.isNullOrBlank()) {
                    HorizontalDivider(color = VcnDividerGray, thickness = 0.8.dp)
                    DetailInfoRow("Ghi chú", item.note)
                }
            }
        }
    }
}

@Composable
fun VcnUsdInputHint() {
    if (CategoryUiHelper.activeCurrencyCode == "USD") {
        Text(
            text = "Đang hiển thị USD (1 USD ≈ 25.000 đ) • Vui lòng nhập số tiền gốc theo VND.",
            style = MaterialTheme.typography.labelSmall,
            color = VcnOrange
        )
    }
}

@Composable
private fun DetailInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = VcnTextSecondary
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = VcnTextPrimary,
            textAlign = TextAlign.End
        )
    }
}
