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
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mymoney.ui.components.CategoryUiHelper
import com.example.mymoney.ui.theme.*
import com.example.mymoney.ui.viewmodel.FinanceViewModel
import com.example.mymoney.util.DateTimeUtils
import com.example.mymoney.util.PdfReportExporter
import com.example.mymoney.util.ReportPdfData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

@Composable
fun ReportDetailDialog(
    userEmail: String?,
    financeViewModel: FinanceViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isExporting by remember { mutableStateOf(false) }

    val selectedKey = financeViewModel.selectedMonthKey
    val selectedShort = DateTimeUtils.shortMonthLabel(selectedKey)
    val selectedNum = DateTimeUtils.monthNumberLabel(selectedKey)
    val prevKey = DateTimeUtils.offsetMonthKey(selectedKey, -1)
    val prevShort = DateTimeUtils.shortMonthLabel(prevKey)
    val prevNum = DateTimeUtils.monthNumberLabel(prevKey)
    val targetNextMonthKey = financeViewModel.nextMonthKeyFor(selectedKey)
    val nextMonthParts = targetNextMonthKey.split("-")
    val nextMonthLabel = if (nextMonthParts.size == 2) {
        "Tháng ${nextMonthParts[1].toIntOrNull() ?: 1}/${nextMonthParts[0]}"
    } else {
        financeViewModel.nextMonthLabel
    }
    val isUsd = financeViewModel.currencyCode == "USD"
    val exportDate = remember { SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date()) }

    val totalIncome = financeViewModel.getSelectedMonthIncome()
    val totalExpense = financeViewModel.getSelectedMonthExpense()
    val totalBalance = financeViewModel.getTotalBalance()
    val monthlyBudget = financeViewModel.getTotalMonthlyBudget()
    val prevMonthExpense = financeViewModel.getPrevSelectedMonthExpense()
    val diffPrev = totalExpense - prevMonthExpense
    val diffPercent = if (prevMonthExpense > 0) (diffPrev / prevMonthExpense) * 100.0 else 0.0
    val overBudget = totalExpense - monthlyBudget
    val nextMonthTotal = financeViewModel.getTotalMonthlyBudgetFor(targetNextMonthKey)
    val budgetGoals = financeViewModel.budgetGoals
    val visibleBudgetGoals = budgetGoals.filter {
        (it.targetAmount ?: 0.0) > 0.0 || (it.usedAmount ?: 0.0) > 0.0 || (it.prevMonthAmount ?: 0.0) > 0.0
    }
    val nextMonthGoals = financeViewModel.getBudgetsForMonth(targetNextMonthKey)
    val plannedNextMonthGoals = nextMonthGoals.filter { (it.targetAmount ?: 0.0) > 0.0 }
    val nextTargetMap = nextMonthGoals.associateBy { it.categoryName }
    val insights = financeViewModel.generateInsights()

    val recommendations = visibleBudgetGoals
        .filter { (it.targetAmount ?: 0.0) > 0.0 || (nextTargetMap[it.categoryName]?.targetAmount ?: 0.0) > 0.0 }
        .map { goal ->
            val used = goal.usedAmount ?: 0.0
            val nextTarget = nextTargetMap[goal.categoryName]?.targetAmount ?: goal.nextMonthTarget ?: goal.targetAmount ?: 0.0
            val delta = nextTarget - used
            Triple(goal, delta, used)
        }
        .sortedBy { it.second }
        .take(3)

    val accountLabel = userEmail?.takeIf { it.isNotBlank() } ?: "Khách VCN"

    fun buildReportPdfData(): ReportPdfData = ReportPdfData(
        accountLabel = accountLabel,
        selectedMonthTitle = financeViewModel.selectedMonth,
        selectedMonthKey = selectedKey,
        selectedShort = selectedShort,
        selectedNum = selectedNum,
        prevShort = prevShort,
        prevNum = prevNum,
        nextMonthLabel = nextMonthLabel,
        exportDate = exportDate,
        totalIncome = totalIncome,
        totalExpense = totalExpense,
        totalBalance = totalBalance,
        monthlyBudget = monthlyBudget,
        prevMonthExpense = prevMonthExpense,
        nextMonthTotal = nextMonthTotal,
        budgetGoals = visibleBudgetGoals.toList(),
        nextMonthGoals = plannedNextMonthGoals.toList(),
        insights = insights.toList(),
        recommendations = recommendations,
        isUsd = isUsd
    )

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
                IconButton(
                    enabled = !isExporting,
                    onClick = {
                        isExporting = true
                        val pdfData = buildReportPdfData()
                        scope.launch {
                            val fileResult = withContext(Dispatchers.IO) {
                                PdfReportExporter.prepareTempPdfFile(context, pdfData)
                            }
                            isExporting = false
                            fileResult
                                .onSuccess { pdfFile ->
                                    PdfReportExporter.launchSharePdf(context, pdfData, pdfFile)
                                        .onFailure { err ->
                                            financeViewModel.showFeedback(
                                                err.message ?: "Không thể chia sẻ báo cáo PDF"
                                            )
                                        }
                                }
                                .onFailure { err ->
                                    financeViewModel.showFeedback(
                                        err.message ?: "Không thể tạo tệp PDF để chia sẻ"
                                    )
                                }
                        }
                    }
                ) {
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

        // A4 Document Preview Sheet (luôn hiển thị kiểu trang giấy A4 trắng mực tối kể cả ở Chế độ tối)
        val paperInkPrimary = Color(0xFF1A1D21)
        val paperInkSecondary = Color(0xFF6B7280)
        val paperSoftBg = Color(0xFFF6F7F9)
        val paperDivider = Color(0xFFECEFF3)
        val paperGreen = Color(0xFF2E7D32)
        val paperRed = Color(0xFFE53935)
        val paperPastelOrange = Color(0xFFFFE6D5)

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
                    Text("Ngày xuất: $exportDate", style = MaterialTheme.typography.labelSmall, color = paperInkSecondary)
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "BÁO CÁO CHI TIÊU",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = paperInkPrimary
                    )
                    Text(
                        text = "Tài khoản: ${userEmail?.takeIf { it.isNotBlank() } ?: "Khách VCN"} • Kỳ: ${financeViewModel.selectedMonth}",
                        style = MaterialTheme.typography.labelSmall,
                        color = paperInkSecondary
                    )
                    Text(
                        text = "Báo cáo tổng hợp thu chi cá nhân, mức sử dụng ngân sách theo danh mục và đề xuất tối ưu chi tiêu tháng tiếp theo.",
                        style = MaterialTheme.typography.labelSmall,
                        color = paperInkSecondary
                    )
                }

                HorizontalDivider(color = paperDivider)

                // Tổng quan tài chính
                Text("Tổng quan tài chính", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium, color = paperInkPrimary)
                Surface(
                    color = paperSoftBg,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        A4Row("Tổng thu $selectedShort", CategoryUiHelper.formatVnd(totalIncome), paperGreen, paperInkSecondary)
                        A4Row("Tổng chi $selectedShort", CategoryUiHelper.formatVnd(totalExpense), paperRed, paperInkSecondary)
                        A4Row("Số dư hiện tại (tất cả ví)", CategoryUiHelper.formatVnd(totalBalance), paperInkPrimary, paperInkSecondary)
                        A4Row("Ngân sách $selectedShort", CategoryUiHelper.formatVnd(monthlyBudget), paperInkPrimary, paperInkSecondary)
                    }
                }

                // So sánh chi tiêu
                Text("So sánh chi tiêu", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium, color = paperInkPrimary)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    A4Row("Chi tiêu $prevShort", CategoryUiHelper.formatVnd(prevMonthExpense), paperInkPrimary, paperInkSecondary)
                    val diffText = if (prevMonthExpense <= 0.0) {
                        "${if (diffPrev >= 0) "+" else "-"}${CategoryUiHelper.formatVnd(abs(diffPrev))}"
                    } else {
                        val sign = if (diffPrev >= 0) "+" else "-"
                        "$sign${CategoryUiHelper.formatVnd(abs(diffPrev))} ($sign${String.format(Locale.US, "%.1f", abs(diffPercent))}%)"
                    }
                    A4Row(
                        "Chênh lệch so với $prevShort",
                        diffText,
                        if (diffPrev > 0) paperRed else paperGreen,
                        paperInkSecondary
                    )
                    A4Row(
                        "So với ngân sách",
                        if (overBudget > 0) "Vượt ${CategoryUiHelper.formatVnd(overBudget)}" else "Dư ${CategoryUiHelper.formatVnd(-overBudget)}",
                        if (overBudget > 0) paperRed else paperGreen,
                        paperInkSecondary
                    )
                }

                // Bảng Phân bổ theo danh mục
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Phân bổ theo danh mục", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium, color = paperInkPrimary)
                    Text("Đơn vị: ${if (isUsd) "USD" else "VND"}", style = MaterialTheme.typography.labelSmall, color = paperInkSecondary)
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(paperSoftBg, RoundedCornerShape(8.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Text("Danh mục", modifier = Modifier.weight(1.3f), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = paperInkSecondary)
                        Text(prevNum, modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = paperInkSecondary, textAlign = TextAlign.End)
                        Text(selectedNum, modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = paperInkSecondary, textAlign = TextAlign.End)
                        Text("NS", modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = paperInkSecondary, textAlign = TextAlign.End)
                    }
                    HorizontalDivider(color = paperDivider)
                    visibleBudgetGoals.forEach { g ->
                        val used = g.usedAmount ?: 0.0
                        val rawTarget = g.targetAmount ?: 0.0
                        val hasTarget = rawTarget > 0.0
                        val diffCat = if (hasTarget) used - rawTarget else 0.0
                        val pctCat = if (hasTarget) (diffCat / rawTarget) * 100.0 else 0.0
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = g.categoryName ?: "",
                                    modifier = Modifier.weight(1.3f),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = paperInkPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = CategoryUiHelper.formatNumberOnly(g.prevMonthAmount),
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = paperInkSecondary,
                                    textAlign = TextAlign.End,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Text(
                                    text = CategoryUiHelper.formatNumberOnly(used),
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = paperInkPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.End,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Text(
                                    text = if (hasTarget) CategoryUiHelper.formatNumberOnly(rawTarget) else "—",
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = paperInkSecondary,
                                    textAlign = TextAlign.End,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                            Text(
                                text = when {
                                    !hasTarget -> "Chưa đặt hạn mức"
                                    diffCat > 0 -> "Vượt ${CategoryUiHelper.formatVnd(diffCat)} so với ngân sách (+${String.format(Locale.US, "%.1f", pctCat)}%)"
                                    diffCat < 0 -> "Tiết kiệm ${CategoryUiHelper.formatVnd(-diffCat)} so với ngân sách (${String.format(Locale.US, "%.1f", pctCat)}%)"
                                    else -> "Đạt đúng 100% ngân sách đề ra"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                color = if (hasTarget && diffCat > 0) paperRed else paperInkSecondary
                            )
                        }
                        HorizontalDivider(color = paperDivider, thickness = 0.6.dp)
                    }
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Text("Tổng cộng", modifier = Modifier.weight(1.3f), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = paperInkPrimary)
                        Text(CategoryUiHelper.formatNumberOnly(prevMonthExpense), modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = paperInkPrimary, textAlign = TextAlign.End)
                        Text(CategoryUiHelper.formatNumberOnly(totalExpense), modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = VcnOrange, textAlign = TextAlign.End)
                        Text(CategoryUiHelper.formatNumberOnly(monthlyBudget), modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = paperInkPrimary, textAlign = TextAlign.End)
                    }
                }

                // Nhận xét động từ generateInsights()
                Text("Nhận xét", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium, color = paperInkPrimary)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    insights.forEach { insight ->
                        Text(
                            text = "• $insight",
                            style = MaterialTheme.typography.bodySmall,
                            color = paperInkSecondary
                        )
                    }
                }

                // Khuyến nghị động cho tháng sau
                Text("Khuyến nghị $nextMonthLabel", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium, color = paperInkPrimary)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    recommendations.forEach { (goal, delta, _) ->
                        val actionLabel = when {
                            delta < 0 -> "giảm ${CategoryUiHelper.formatVnd(abs(delta))}"
                            delta > 0 -> "tăng ${CategoryUiHelper.formatVnd(delta)}"
                            else -> "giữ nguyên hạn mức"
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .background(paperPastelOrange, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Lightbulb, contentDescription = null, tint = VcnOrange, modifier = Modifier.size(15.dp))
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "${goal.categoryName ?: "Khác"}: $actionLabel",
                                    fontWeight = FontWeight.SemiBold,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = paperInkPrimary
                                )
                                Text(
                                    text = goal.recommendationNote ?: "Theo dõi sát chi tiêu định kỳ.",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    color = paperInkSecondary
                                )
                            }
                        }
                    }
                }

                // Ngân sách đề xuất tháng sau
                Text("Ngân sách đề xuất $nextMonthLabel", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium, color = paperInkPrimary)
                val expectedSaving = (totalExpense - nextMonthTotal).coerceAtLeast(0.0)
                val netCashFlow = totalIncome - totalExpense
                Surface(
                    color = paperSoftBg,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        plannedNextMonthGoals.forEach { g ->
                            A4Row(g.categoryName ?: "", CategoryUiHelper.formatVnd(g.targetAmount), paperInkPrimary, paperInkSecondary)
                        }
                        HorizontalDivider(color = paperDivider, modifier = Modifier.padding(vertical = 4.dp))
                        A4Row("Tổng chi dự kiến", CategoryUiHelper.formatVnd(nextMonthTotal), VcnOrange, paperInkSecondary)
                        A4Row("Tiết kiệm kỳ vọng", CategoryUiHelper.formatVnd(expectedSaving), paperGreen, paperInkSecondary)
                        A4Row(
                            "Dòng tiền ròng $selectedShort",
                            "${if (netCashFlow >= 0) "+" else "-"}${CategoryUiHelper.formatVnd(abs(netCashFlow))}",
                            if (netCashFlow >= 0) paperGreen else paperRed,
                            paperInkSecondary
                        )
                    }
                }

                Text(
                    text = "VCN - Báo cáo chi tiêu tự động",
                    style = MaterialTheme.typography.labelSmall,
                    color = paperInkSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Bottom Print & Save PDF Buttons
        Button(
            enabled = !isExporting,
            onClick = {
                isExporting = true
                val pdfData = buildReportPdfData()
                scope.launch {
                    val fileResult = withContext(Dispatchers.IO) {
                        PdfReportExporter.prepareTempPdfFile(context, pdfData)
                    }
                    isExporting = false
                    fileResult
                        .onSuccess { pdfFile ->
                            PdfReportExporter.launchPrintPdf(context, pdfData, pdfFile)
                                .onFailure { err ->
                                    financeViewModel.showFeedback(
                                        err.message ?: "Không thể mở trình in hệ thống"
                                    )
                                }
                        }
                        .onFailure { err ->
                            financeViewModel.showFeedback(
                                err.message ?: "Không thể tạo tệp PDF để in"
                            )
                        }
                }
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
            enabled = !isExporting,
            onClick = {
                isExporting = true
                val pdfData = buildReportPdfData()
                scope.launch {
                    val result = withContext(Dispatchers.IO) {
                        PdfReportExporter.savePdfToDevice(context, pdfData)
                    }
                    isExporting = false
                    result
                        .onSuccess { message -> financeViewModel.showFeedback(message) }
                        .onFailure { err ->
                            financeViewModel.showFeedback(
                                err.message ?: "Không thể lưu tệp PDF báo cáo"
                            )
                        }
                }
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
            Text(if (isExporting) "Đang xuất PDF..." else "Lưu bản PDF", fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun A4Row(label: String, value: String, valueColor: Color, labelColor: Color = VcnTextSecondary) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = labelColor)
        Text(value, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = valueColor)
    }
}
