package com.example.mymoney.ui.screens.dialogs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mymoney.ui.components.VcnDialogButtonShape
import com.example.mymoney.ui.components.VcnPopupDialog
import com.example.mymoney.ui.theme.*

@Composable
fun LogoutConfirmDialog(
    userDisplayName: String?,
    userEmail: String?,
    onConfirmLogout: () -> Unit,
    onDismiss: () -> Unit
) {
    val isRealAccount = !userEmail.isNullOrBlank()
    val displayName = userDisplayName?.takeIf { it.isNotBlank() }
        ?: if (isRealAccount) "Người dùng VCN" else "Khách VCN"
    val displayEmail = userEmail?.takeIf { it.isNotBlank() } ?: "Chế độ khách (ẩn danh)"
    var showSecurityDialog by remember { mutableStateOf(false) }

    if (showSecurityDialog) {
        VcnPopupDialog(
            title = "Bảo mật & Dữ liệu VCN",
            subtitle = "Đồng bộ an toàn qua Firebase",
            icon = Icons.Default.Security,
            iconBg = PastelBlue,
            iconTint = Color(0xFF1E88E5),
            onDismiss = { showSecurityDialog = false },
            footer = {
                Button(
                    onClick = { showSecurityDialog = false },
                    shape = VcnDialogButtonShape,
                    colors = ButtonDefaults.buttonColors(containerColor = VcnOrange, contentColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                ) {
                    Text("Đã hiểu", fontWeight = FontWeight.Bold)
                }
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
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "• Tài khoản được xác thực an toàn bằng Firebase Authentication.",
                        style = MaterialTheme.typography.bodySmall,
                        color = VcnTextPrimary
                    )
                    Text(
                        text = "• Toàn bộ giao dịch, ví, danh mục và ngân sách được lưu tách biệt theo từng người dùng trên Firebase Firestore — chỉ tài khoản của bạn mới có quyền đọc và chỉnh sửa.",
                        style = MaterialTheme.typography.bodySmall,
                        color = VcnTextPrimary
                    )
                    Text(
                        text = "• Khi đăng xuất khỏi tài khoản đã đăng ký email, dữ liệu vẫn được bảo toàn trên đám mây và sẽ tự động khôi phục khi bạn đăng nhập lại.",
                        style = MaterialTheme.typography.bodySmall,
                        color = VcnTextPrimary
                    )
                }
            }
            if (!isRealAccount) {
                Surface(
                    color = VcnOrangeLight,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, VcnOrangeBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Lưu ý: Bạn đang ở chế độ Khách (ẩn danh). Hãy đăng ký tài khoản email trước khi đăng xuất nếu muốn giữ lại dữ liệu về sau.",
                        style = MaterialTheme.typography.labelSmall,
                        color = VcnOrange,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VcnSoftGray)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = VcnCardSurface,
                    shadowElevation = 1.dp,
                    modifier = Modifier.size(38.dp)
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại", tint = VcnTextPrimary)
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "Đăng xuất",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = VcnTextPrimary
                )
            }
            Surface(
                shape = CircleShape,
                color = VcnCardSurface,
                shadowElevation = 1.dp,
                modifier = Modifier.size(38.dp)
            ) {
                IconButton(onClick = { showSecurityDialog = true }) {
                    Icon(
                        imageVector = Icons.Default.Security,
                        contentDescription = "Thông tin bảo mật dữ liệu",
                        tint = VcnTextPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Main Card
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = VcnCardSurface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .background(VcnOrangeLight, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = null,
                        tint = VcnOrange,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Bạn muốn đăng xuất?",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = VcnTextPrimary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Bạn sẽ thoát khỏi phiên đăng nhập hiện tại và có thể đăng nhập lại bất kỳ lúc nào.",
                    style = MaterialTheme.typography.bodySmall,
                    color = VcnTextSecondary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(16.dp))

                // User summary row
                Surface(
                    color = VcnSoftGray,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .background(VcnOrange, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Person, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(displayName, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium, color = VcnTextPrimary)
                            Text(
                                text = if (isRealAccount) "$displayEmail • Đã đồng bộ" else displayEmail,
                                style = MaterialTheme.typography.labelSmall,
                                color = VcnTextSecondary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Data preservation notice based on account type
                if (isRealAccount) {
                    Surface(
                        color = VcnGreenBg,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = VcnGreen, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "Dữ liệu của bạn được giữ an toàn",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = VcnGreen
                                )
                                Text(
                                    text = "Các giao dịch, ví và ngân sách sẽ được khôi phục khi bạn đăng nhập lại bằng email.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = VcnGreen
                                )
                            }
                        }
                    }
                } else {
                    Surface(
                        color = VcnOrangeLight,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, VcnOrangeBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = VcnOrange, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "Đang dùng tài khoản Khách (ẩn danh)",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = VcnOrange
                                )
                                Text(
                                    text = "Dữ liệu khách chỉ gắn với phiên ẩn danh này; nếu đăng xuất hoặc gỡ app, bạn sẽ không khôi phục lại được. Hãy đăng ký email nếu muốn lưu lâu dài.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = VcnOrange
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Button(
                    onClick = onConfirmLogout,
                    colors = ButtonDefaults.buttonColors(containerColor = VcnOrange, contentColor = Color.White),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Đăng xuất khỏi tài khoản", fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedButton(
                    onClick = onDismiss,
                    border = BorderStroke(1.dp, VcnDividerGray),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                ) {
                    Text("Hủy, quay lại Cá nhân", color = VcnTextPrimary, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "Bạn có thể đăng nhập lại bất cứ lúc nào bằng email đã đăng ký.",
            style = MaterialTheme.typography.labelSmall,
            color = VcnTextSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 24.dp)
        )

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = "VCN",
            fontWeight = FontWeight.ExtraBold,
            fontSize = 16.sp,
            color = VcnTextPrimary
        )
        Text(
            text = "Quản lý chi tiêu cá nhân",
            style = MaterialTheme.typography.labelSmall,
            color = VcnTextSecondary
        )
        Spacer(modifier = Modifier.height(12.dp))
    }
}
