package com.example.mymoney.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Wallet
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mymoney.R
import com.example.mymoney.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun OnboardingScreen(
    isReplay: Boolean = false,
    onStartClean: () -> Unit
) {
    val totalPages = 5
    val pagerState = rememberPagerState(pageCount = { totalPages })
    val scope = rememberCoroutineScope()
    val isLastPage = pagerState.currentPage == totalPages - 1

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VcnSoftGray)
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        // Top bar: Brand + Skip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFFFF5F07),
                    modifier = Modifier.size(34.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.vcn_logo),
                        contentDescription = "Logo VCN",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "VCN • Hướng dẫn",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = VcnTextPrimary
                )
            }
            if (!isLastPage) {
                TextButton(
                    onClick = onStartClean,
                    colors = ButtonDefaults.textButtonColors(contentColor = VcnTextSecondary)
                ) {
                    Text(if (isReplay) "Đóng" else "Bỏ qua", fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // Slide content
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) { page ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 12.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                SamplePreviewBadge()
                Spacer(modifier = Modifier.height(14.dp))

                when (page) {
                    0 -> OnboardingOverviewPreview()
                    1 -> OnboardingQuickEntryAndWalletPreview()
                    2 -> OnboardingHistoryPreview()
                    3 -> OnboardingBudgetAlertPreview()
                    else -> OnboardingReportAndCleanStartPreview(isReplay = isReplay)
                }

                Spacer(modifier = Modifier.height(22.dp))

                val (title, desc) = when (page) {
                    0 -> "Kiểm soát thu chi mỗi ngày" to
                        "Xem tổng số dư tất cả ví, hạn mức chi tiêu hằng ngày có thể tự chỉnh và biểu đồ xu hướng 7 ngày trực quan."
                    1 -> "Ghi nhanh 1 chạm & Đa ví" to
                        "Bấm nút + ở giữa để ghi chi tiêu bằng mẫu thường dùng, quản lý nhiều ví và chuyển tiền trực tiếp giữa các ví."
                    2 -> "Xem lịch sử & Lọc thông minh" to
                        "Tra cứu lịch sử giao dịch theo ngày, tìm kiếm nhanh, lọc theo khoảng ngày tùy chỉnh, ví, loại thu/chi và chạm để sửa hoặc xóa."
                    3 -> "Ngân sách thông minh & Cảnh báo 80%" to
                        "Đặt hạn mức theo từng danh mục và từng tháng riêng biệt. VCN tự động báo sớm khi bạn sắp chạm hoặc vượt ngân sách."
                    else -> "Báo cáo PDF A4 & Sẵn sàng bắt đầu" to
                        if (isReplay) {
                            "Xuất báo cáo A4 ra PDF, in trực tiếp, chia sẻ và nhận nhắc nhở ghi chi tiêu hằng ngày. Dữ liệu hiện tại của bạn vẫn được giữ nguyên."
                        } else {
                            "Toàn bộ số liệu minh họa ở các trang trước chỉ để hướng dẫn. Khi bấm Bắt đầu, sổ của bạn sẽ trống hoàn toàn (0 giao dịch, số dư 0 đ) để bạn tự ghi số liệu thật!"
                        }
                }

                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = VcnTextPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = desc,
                    style = MaterialTheme.typography.bodySmall,
                    color = VcnTextSecondary,
                    textAlign = TextAlign.Center,
                    lineHeight = 20.sp,
                    modifier = Modifier.padding(horizontal = 6.dp)
                )
            }
        }

        // Page indicator dots
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(totalPages) { idx ->
                val selected = pagerState.currentPage == idx
                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .height(8.dp)
                        .width(if (selected) 24.dp else 8.dp)
                        .clip(CircleShape)
                        .background(if (selected) VcnOrange else VcnDividerGray)
                )
            }
        }

        // Bottom CTA button
        if (!isLastPage) {
            Button(
                onClick = {
                    scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                },
                colors = ButtonDefaults.buttonColors(containerColor = VcnOrange, contentColor = Color.White),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text("Tiếp theo", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Spacer(modifier = Modifier.width(6.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
            }
        } else {
            Button(
                onClick = onStartClean,
                colors = ButtonDefaults.buttonColors(containerColor = VcnOrange, contentColor = Color.White),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isReplay) "Quay lại ứng dụng" else "Bắt đầu sử dụng (Sổ trống)",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }
        }
    }
}

@Composable
private fun SamplePreviewBadge() {
    Surface(
        color = VcnOrangeLight,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, VcnOrangeBorder)
    ) {
        Text(
            text = "Dữ liệu minh họa • Sẽ dọn trống khi vào ứng dụng",
            style = MaterialTheme.typography.labelSmall,
            color = VcnOrange,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun OnboardingOverviewPreview() {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = VcnDarkSlate),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text("Tổng số dư minh họa", color = Color(0xFFB0B7C3), style = MaterialTheme.typography.labelSmall)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "12.450.000 đ",
                    color = Color.White,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        color = VcnDarkCardSurface,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("Thu nhập", color = Color(0xFFB0B7C3), style = MaterialTheme.typography.labelSmall)
                            Text("+20.000.000 đ", color = Color(0xFF4ADE80), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Surface(
                        color = VcnDarkCardSurface,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("Chi tiêu", color = Color(0xFFB0B7C3), style = MaterialTheme.typography.labelSmall)
                            Text("-7.550.000 đ", color = Color(0xFFF87171), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = VcnCardSurface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Chi tiêu hôm nay", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall, color = VcnTextPrimary)
                    Text("350.000 / 500.000 đ", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelSmall, color = VcnOrange)
                }
                LinearProgressIndicator(
                    progress = { 0.7f },
                    color = VcnOrange,
                    trackColor = VcnDividerGray,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                )
            }
        }
    }
}

@Composable
private fun OnboardingQuickEntryAndWalletPreview() {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = VcnCardSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .background(PastelOrange, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.BookmarkAdded, contentDescription = null, tint = VcnOrange, modifier = Modifier.size(18.dp))
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text("Mẫu ghi nhanh 1 chạm", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium, color = VcnTextPrimary)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                listOf("Cơm trưa\n55.000 đ", "Cà phê\n65.000 đ", "Đổ xăng\n100.000 đ").forEach { label ->
                    Surface(
                        color = VcnOrangeLight,
                        border = BorderStroke(1.dp, VcnOrangeBorder),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = VcnTextPrimary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp)
                        )
                    }
                }
            }

            HorizontalDivider(color = VcnDividerGray)

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, tint = VcnOrange, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Quản lý & Chuyển tiền giữa ví", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall, color = VcnTextPrimary)
                }
                Icon(Icons.Default.SwapHoriz, contentDescription = null, tint = VcnOrange, modifier = Modifier.size(20.dp))
            }
            Surface(color = VcnSoftGray, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Ngân hàng  →  Tiền mặt", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = VcnTextPrimary)
                    Text("500.000 đ", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = VcnOrange)
                }
            }
        }
    }
}

@Composable
private fun OnboardingHistoryPreview() {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = VcnCardSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Thanh tìm kiếm + lọc minh họa
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = VcnSoftGray,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Search, contentDescription = null, tint = VcnTextSecondary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Tìm giao dịch, ví, ghi chú...", style = MaterialTheme.typography.labelSmall, color = VcnTextSecondary)
                    }
                }
                Surface(
                    color = VcnOrangeLight,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, VcnOrangeBorder)
                ) {
                    Box(modifier = Modifier.padding(9.dp)) {
                        Icon(Icons.Default.Tune, contentDescription = null, tint = VcnOrange, modifier = Modifier.size(16.dp))
                    }
                }
            }

            // Chips thời gian minh họa
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Tháng này" to true, "Tháng trước" to false, "Tùy chỉnh" to false).forEach { (label, active) ->
                    Surface(
                        color = if (active) VcnOrange else VcnSoftGray,
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(
                            text = label,
                            color = if (active) Color.White else VcnTextSecondary,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            HorizontalDivider(color = VcnDividerGray)

            Text(
                text = "Hôm nay",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = VcnTextSecondary
            )

            PreviewHistoryItem(
                icon = Icons.Default.Fastfood,
                iconBg = PastelOrange,
                iconTint = VcnOrange,
                title = "Cà phê Highlands",
                meta = "Ăn uống • Ví MoMo • 08:30",
                amount = "-65.000 đ",
                amountColor = VcnTextPrimary
            )
            PreviewHistoryItem(
                icon = Icons.Default.ShoppingBag,
                iconBg = PastelPurple,
                iconTint = Color(0xFF8E24AA),
                title = "Siêu thị WinMart",
                meta = "Mua sắm • Ngân hàng • 10:15",
                amount = "-285.000 đ",
                amountColor = VcnTextPrimary
            )
            PreviewHistoryItem(
                icon = Icons.Default.Wallet,
                iconBg = PastelGreen,
                iconTint = VcnGreen,
                title = "Lương tháng",
                meta = "Thu nhập • Ngân hàng • Hôm qua",
                amount = "+15.000.000 đ",
                amountColor = VcnGreen
            )
        }
    }
}

@Composable
private fun PreviewHistoryItem(
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    title: String,
    meta: String,
    amount: String,
    amountColor: Color
) {
    Surface(
        color = VcnSoftGray,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .background(iconBg, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(16.dp))
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = VcnTextPrimary)
                    Text(meta, style = MaterialTheme.typography.labelSmall, fontSize = 10.sp, color = VcnTextSecondary)
                }
            }
            Text(amount, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = amountColor)
        }
    }
}

@Composable
private fun OnboardingBudgetAlertPreview() {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = VcnCardSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            PreviewBudgetRow("Ăn uống", "2.650.000 / 2.900.000 đ", 0.91f, VcnOrange, "Cảnh báo 80%")
            PreviewBudgetRow("Mua sắm", "1.850.000 / 1.500.000 đ", 1f, VcnRed, "Vượt hạn mức")
            PreviewBudgetRow("Di chuyển", "900.000 / 1.000.000 đ", 0.9f, VcnOrange, "Gần chạm ngưỡng")
            Surface(color = VcnOrangeLight, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Warning, contentDescription = null, tint = VcnOrange, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Tự động gửi thông báo khi chi tiêu chạm 80% hoặc vượt 100% ngân sách tháng.",
                        style = MaterialTheme.typography.labelSmall,
                        color = VcnOrange,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
private fun PreviewBudgetRow(
    name: String,
    amountText: String,
    progress: Float,
    color: Color,
    tag: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall, color = VcnTextPrimary)
            Text(tag, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall, color = color)
        }
        LinearProgressIndicator(
            progress = { progress },
            color = color,
            trackColor = VcnDividerGray,
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(4.dp))
        )
        Text(amountText, style = MaterialTheme.typography.labelSmall, color = VcnTextSecondary)
    }
}

@Composable
private fun OnboardingReportAndCleanStartPreview(isReplay: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        Card(
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.linearGradient(listOf(VcnOrangeGradientStart, VcnOrangeGradientEnd)))
                    .padding(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PreviewFeatureChip(Icons.Default.BarChart, "Báo cáo tự động", Modifier.weight(1f))
                        PreviewFeatureChip(Icons.Default.Print, "Xuất PDF / In A4", Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PreviewFeatureChip(Icons.Default.Notifications, "Nhắc ghi mỗi ngày", Modifier.weight(1f))
                        PreviewFeatureChip(Icons.Default.CheckCircle, "Đồng bộ đám mây", Modifier.weight(1f))
                    }
                }
            }
        }

        // Hướng dẫn rõ ràng vị trí xóa dữ liệu & tùy biến icon
        Surface(
            color = VcnCardSurface,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, VcnDividerGray),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .background(VcnRedBg, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.RestartAlt, contentDescription = null, tint = VcnRed, modifier = Modifier.size(16.dp))
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Xóa dữ liệu & Tùy chỉnh ở đâu?",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = VcnTextPrimary
                    )
                }
                Text(
                    text = "• Xóa toàn bộ dữ liệu / làm mới sổ: Vào tab Cá nhân → Bảo mật & Dữ liệu → Đặt lại dữ liệu trống (0 giao dịch).",
                    style = MaterialTheme.typography.labelSmall,
                    color = VcnTextSecondary,
                    lineHeight = 17.sp
                )
                Text(
                    text = "• Xóa hoặc sửa từng giao dịch: Chạm vào giao dịch ở Tổng quan hoặc Giao dịch → bấm Xóa / Sửa.",
                    style = MaterialTheme.typography.labelSmall,
                    color = VcnTextSecondary,
                    lineHeight = 17.sp
                )
                Text(
                    text = "• Đổi biểu tượng (icon) Ví & Danh mục: Vào Cá nhân → Quản lý ví hoặc Danh mục → bấm sửa hoặc thêm mới.",
                    style = MaterialTheme.typography.labelSmall,
                    color = VcnTextSecondary,
                    lineHeight = 17.sp
                )
            }
        }

        if (!isReplay) {
            Surface(
                color = VcnGreenBg,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = VcnGreen, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Sổ của bạn sẽ bắt đầu trống hoàn toàn (0 giao dịch, số dư 0 đ) để bạn tự ghi chi tiêu thật ngay!",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = VcnGreen
                    )
                }
            }
        }
    }
}

@Composable
private fun PreviewFeatureChip(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color.White.copy(alpha = 0.18f),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(label, color = Color.White, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
        }
    }
}
