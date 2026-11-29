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
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mymoney.data.repository.TransactionRepository
import com.example.mymoney.ui.components.CategoryUiHelper
import com.example.mymoney.ui.theme.*
import com.example.mymoney.ui.viewmodel.FinanceViewModel

@Composable
fun ReportDetailDialog(
    userEmail: String?,
    financeViewModel: FinanceViewModel,
    onDismiss: () -> Unit
) {
    val totalIncome = financeViewModel.getTotalIncome()
    val totalExpense = financeViewModel.getTotalExpense()
    val totalBalance = financeViewModel.getTotalBalance()
    val monthlyBudget = financeViewModel.getTotalMonthlyBudget()
    val prevMonthExpense = TransactionRepository.PREV_MONTH_EXPENSE
    val diffPrev = totalExpense - prevMonthExpense
    val diffPercent = if (prevMonthExpense > 0) (diffPrev / prevMonthExpense) * 100.0 else 0.0
    val overBudget = totalExpense - monthlyBudget
    val nextMonthTotal = financeViewModel.getTotalNextMonthBudget()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VcnSoftGray)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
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
                    text = "Xem trước bản in",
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
                IconButton(onClick = { financeViewModel.showFeedback("Đã chuẩn bị liên kết chia sẻ báo cáo") }) {
                    Icon(Icons.Default.Share, contentDescription = "Chia sẻ", tint = VcnTextPrimary, modifier = Modifier.size(18.dp))
                }
            }
        }

        // Paper Format Card
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = VcnCardSurface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Khổ giấy in", style = MaterialTheme.typography.labelSmall, color = VcnTextSecondary)
                    Text("A4 dọc (210 × 297 mm)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = VcnTextPrimary)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(color = VcnSoftGray, shape = RoundedCornerShape(8.dp)) {
                        Text(
                            text = financeViewModel.selectedMonth,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                    Surface(color = VcnSoftGray, shape = RoundedCornerShape(8.dp)) {
                        Text(
                            text = "Tất cả danh mục",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // Mô tả xem trước bản in
        Text(
            text = "Bản xem trước trang in A4 được trình bày chuẩn để lưu PDF hoặc gửi in trực tiếp.",
            style = MaterialTheme.typography.labelSmall,
            color = VcnTextSecondary
        )

        // A4 Document Preview Sheet
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header VCN
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("VCN", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = VcnOrange)
                    Text("Ngày xuất: 13/11/2025", style = MaterialTheme.typography.labelSmall, color = VcnTextSecondary)
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "BÁO CÁO CHI TIÊU",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = VcnTextPrimary
                    )
                    Text(
                        text = "Tài khoản: ${userEmail?.ifBlank { null } ?: "abc@gmail.com"} • Kỳ: ${financeViewModel.selectedMonth}",
                        style = MaterialTheme.typography.labelSmall,
                        color = VcnTextSecondary
                    )
                    Text(
                        text = "Báo cáo tổng hợp thu chi cá nhân, mức sử dụng ngân sách theo danh mục và đề xuất tối ưu chi tiêu tháng tiếp theo.",
                        style = MaterialTheme.typography.labelSmall,
                        color = VcnTextSecondary
                    )
                }

                HorizontalDivider(color = VcnDividerGray)

                // Tổng quan tài chính
                Text("Tổng quan tài chính", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium, color = VcnTextPrimary)
                Surface(
                    color = VcnSoftGray,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        A4Row("Tổng thu tháng 11", CategoryUiHelper.formatVnd(totalIncome), VcnTextPrimary)
                        A4Row("Tổng chi tháng 11", CategoryUiHelper.formatVnd(totalExpense), VcnRed)
                        A4Row("Số dư cuối kỳ", CategoryUiHelper.formatVnd(totalBalance), VcnTextPrimary)
                        A4Row("Ngân sách tháng 11", CategoryUiHelper.formatVnd(monthlyBudget), VcnTextPrimary)
                    }
                }

                // So sánh chi tiêu
                Text("So sánh chi tiêu", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium, color = VcnTextPrimary)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    A4Row("Chi tiêu tháng 10", CategoryUiHelper.formatVnd(prevMonthExpense), VcnTextPrimary)
                    A4Row(
                        "Chênh lệch so với tháng 10",
                        "+${CategoryUiHelper.formatVnd(diffPrev)} (${String.format("%.1f", diffPercent)}%)",
                        VcnTextPrimary
                    )
                    A4Row(
                        "So với ngân sách",
                        if (overBudget > 0) "Vượt ${CategoryUiHelper.formatVnd(overBudget)}" else "Dư ${CategoryUiHelper.formatVnd(-overBudget)}",
                        if (overBudget > 0) VcnRed else VcnGreen
                    )
                }

                // Bảng Phân bổ theo danh mục
                Text("Phân bổ theo danh mục", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium, color = VcnTextPrimary)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(VcnSoftGray, RoundedCornerShape(8.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Text("Danh mục", modifier = Modifier.weight(1.3f), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = VcnTextSecondary)
                        Text("T10", modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = VcnTextSecondary, textAlign = TextAlign.End)
                        Text("T11", modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = VcnTextSecondary, textAlign = TextAlign.End)
                        Text("NS", modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = VcnTextSecondary, textAlign = TextAlign.End)
                    }
                    HorizontalDivider(color = VcnDividerGray)
                    financeViewModel.budgetGoals.forEach { g ->
                        val used = g.usedAmount ?: 0.0
                        val target = g.targetAmount ?: 1.0
                        val diffCat = used - target
                        val pctCat = if (target > 0) (diffCat / target) * 100.0 else 0.0
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(modifier = Modifier.fillMaxWidth()) {
                                Text(g.categoryName ?: "", modifier = Modifier.weight(1.3f), style = MaterialTheme.typography.labelSmall, color = VcnTextPrimary, fontWeight = FontWeight.SemiBold)
                                Text(CategoryUiHelper.formatNumberOnly(g.prevMonthAmount), modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, color = VcnTextSecondary, textAlign = TextAlign.End)
                                Text(CategoryUiHelper.formatNumberOnly(used), modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, color = VcnTextPrimary, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.End)
                                Text(CategoryUiHelper.formatNumberOnly(target), modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, color = VcnTextSecondary, textAlign = TextAlign.End)
                            }
                            Text(
                                text = when {
                                    diffCat > 0 -> "Vượt ${CategoryUiHelper.formatVnd(diffCat)} so với ngân sách (+${String.format("%.1f", pctCat)}%)"
                                    diffCat < 0 -> "Tiết kiệm ${CategoryUiHelper.formatVnd(-diffCat)} so với ngân sách (${String.format("%.1f", pctCat)}%)"
                                    else -> "Đạt đúng 100% ngân sách đề ra"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                color = if (diffCat > 0) VcnRed else VcnTextSecondary
                            )
                        }
                        HorizontalDivider(color = VcnDividerGray, thickness = 0.6.dp)
                    }
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Text("Tổng cộng", modifier = Modifier.weight(1.3f), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = VcnTextPrimary)
                        Text(CategoryUiHelper.formatNumberOnly(prevMonthExpense), modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = VcnTextPrimary, textAlign = TextAlign.End)
                        Text(CategoryUiHelper.formatNumberOnly(totalExpense), modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = VcnOrange, textAlign = TextAlign.End)
                        Text(CategoryUiHelper.formatNumberOnly(monthlyBudget), modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = VcnTextPrimary, textAlign = TextAlign.End)
                    }
                }

                // Nhận xét
                Text("Nhận xét", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium, color = VcnTextPrimary)
                Text(
                    text = "Chi tiêu tháng 11 tập trung cao ở nhóm Ăn uống và Mua sắm, khiến tổng chi vượt ngân sách ${CategoryUiHelper.formatVnd(overBudget.coerceAtLeast(0.0))}. Cần siết chặt các khoản chi không thiết yếu trong tháng 12.",
                    style = MaterialTheme.typography.bodySmall,
                    color = VcnTextSecondary
                )

                // Khuyến nghị tháng 12/2025
                Text("Khuyến nghị tháng 12/2025", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium, color = VcnTextPrimary)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        "Ăn uống: giảm 250.000 đ" to "Ưu tiên nấu ăn tại nhà, hạn chế đặt đồ ăn ngoài.",
                        "Mua sắm: giảm 350.000 đ" to "Lập danh sách trước khi mua để tránh chi ngoài kế hoạch.",
                        "Khác: giảm 50.000 đ" to "Kiểm soát các khoản chi vặt phát sinh trong tuần."
                    ).forEach { (title, desc) ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .background(PastelOrange, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Lightbulb, contentDescription = null, tint = VcnOrange, modifier = Modifier.size(15.dp))
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(title, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelSmall, color = VcnTextPrimary)
                                Text(desc, style = MaterialTheme.typography.labelSmall, fontSize = 10.sp, color = VcnTextSecondary)
                            }
                        }
                    }
                }

                // Ngân sách đề xuất tháng sau
                Text("Ngân sách đề xuất tháng sau", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium, color = VcnTextPrimary)
                val expectedSaving = (totalExpense - nextMonthTotal).coerceAtLeast(0.0)
                val expectedEndBalance = totalBalance + expectedSaving
                Surface(
                    color = VcnSoftGray,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        financeViewModel.budgetGoals.forEach { g ->
                            A4Row(g.categoryName ?: "", CategoryUiHelper.formatVnd(g.nextMonthTarget), VcnTextPrimary)
                        }
                        HorizontalDivider(color = VcnDividerGray, modifier = Modifier.padding(vertical = 4.dp))
                        A4Row("Tổng chi dự kiến", CategoryUiHelper.formatVnd(nextMonthTotal), VcnOrange)
                        A4Row("Tiết kiệm kỳ vọng", CategoryUiHelper.formatVnd(expectedSaving), VcnGreen)
                        A4Row("Số dư dự kiến cuối tháng", CategoryUiHelper.formatVnd(expectedEndBalance), VcnTextPrimary)
                    }
                }

                Text(
                    text = "VCN - Báo cáo chi tiêu tự động • Trang 1/1",
                    style = MaterialTheme.typography.labelSmall,
                    color = VcnTextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Bottom Print & Save PDF Buttons
        Button(
            onClick = {
                financeViewModel.showFeedback("Đã gửi báo cáo A4 tới trình in hệ thống")
                onDismiss()
            },
            colors = ButtonDefaults.buttonColors(containerColor = VcnOrange, contentColor = Color.White),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("In báo cáo", fontWeight = FontWeight.Bold)
        }

        OutlinedButton(
            onClick = {
                financeViewModel.showFeedback("Đã lưu bản PDF báo cáo chi tiêu")
                onDismiss()
            },
            border = BorderStroke(1.dp, VcnDividerGray),
            colors = ButtonDefaults.outlinedButtonColors(containerColor = VcnCardSurface, contentColor = VcnOrange),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Lưu bản PDF", fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun A4Row(label: String, value: String, valueColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = VcnTextSecondary)
        Text(value, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = valueColor)
    }
}
