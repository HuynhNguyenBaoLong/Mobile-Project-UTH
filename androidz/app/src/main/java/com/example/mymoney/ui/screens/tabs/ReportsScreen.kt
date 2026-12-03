package com.example.mymoney.ui.screens.tabs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mymoney.ui.components.CategoryUiHelper
import com.example.mymoney.ui.components.ListSkeleton
import com.example.mymoney.ui.components.VcnVisualBadge
import com.example.mymoney.ui.theme.*
import com.example.mymoney.ui.viewmodel.FinanceViewModel
import com.example.mymoney.util.DateTimeUtils
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs

@Composable
fun ReportsScreen(
    financeViewModel: FinanceViewModel,
    onBack: () -> Unit,
    onOpenPrintPreview: () -> Unit,
    onOpenNextMonthPlan: () -> Unit
) {
    val selectedMonthKey = financeViewModel.selectedMonthKey
    val selectedMonthShort = DateTimeUtils.shortMonthLabel(selectedMonthKey)
    val prevMonthKey = DateTimeUtils.offsetMonthKey(selectedMonthKey, -1)
    val prevMonthShort = DateTimeUtils.shortMonthLabel(prevMonthKey)
    val prevMonthNum = DateTimeUtils.monthNumberLabel(prevMonthKey)
    val targetNextMonthKey = financeViewModel.nextMonthKeyFor(selectedMonthKey)
    val nextMonthShort = DateTimeUtils.shortMonthLabel(targetNextMonthKey)
    val isUsd = financeViewModel.currencyCode == "USD"

    val totalExpense = financeViewModel.getSelectedMonthExpense()
    val monthlyBudget = financeViewModel.getTotalMonthlyBudget()
    val prevExpense = financeViewModel.getPrevSelectedMonthExpense()
    val diffPrev = totalExpense - prevExpense
    val diffPercent = if (prevExpense > 0) (diffPrev / prevExpense) * 100.0 else 0.0
    val daysInPeriod = if (selectedMonthKey == DateTimeUtils.currentMonthKey()) {
        Calendar.getInstance().get(Calendar.DAY_OF_MONTH).coerceAtLeast(1)
    } else {
        daysInMonthKey(selectedMonthKey).coerceAtLeast(1)
    }
    val dailyAvg = totalExpense / daysInPeriod.toDouble()
    val overBudget = (totalExpense - monthlyBudget).coerceAtLeast(0.0)
    val usageRatio = if (monthlyBudget > 0) totalExpense / monthlyBudget else 0.0
    val isAlert80 = financeViewModel.alertAt80Percent && overBudget <= 0.0 && usageRatio >= 0.8

    val threeMonths = financeViewModel.getThreeMonthComparison()
    val maxMonthAmount = threeMonths.maxOfOrNull { it.amount ?: 0.0 }?.coerceAtLeast(1.0) ?: 1.0
    val budgetGoals = financeViewModel.budgetGoals
    val insights = financeViewModel.generateInsights()
    val nextMonthBudgetTotal = financeViewModel.getTotalMonthlyBudgetFor(targetNextMonthKey)
    val expectedSaving = (totalExpense - nextMonthBudgetTotal).coerceAtLeast(0.0)

    if (financeViewModel.isLoading) {
        ListSkeleton()
        return
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(VcnSoftGray)
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top Bar
        item {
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
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại", tint = VcnTextPrimary)
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Báo cáo chi tiêu",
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
                    IconButton(onClick = onOpenPrintPreview) {
                        Icon(Icons.Default.Print, contentDescription = "Xem trước bản in", tint = VcnTextPrimary, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // Month selector bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { financeViewModel.cycleSelectedMonth(false) }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Tháng trước", tint = VcnTextSecondary)
                }
                Surface(
                    color = VcnCardSurface,
                    shape = RoundedCornerShape(18.dp),
                    shadowElevation = 1.dp
                ) {
                    Text(
                        text = financeViewModel.selectedMonth,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = VcnTextPrimary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
                IconButton(onClick = { financeViewModel.cycleSelectedMonth(true) }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Tháng sau", tint = VcnTextSecondary)
                }
            }
        }

        // Big Orange Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(listOf(VcnOrangeGradientStart, VcnOrangeGradientEnd))
                        )
                        .padding(18.dp)
                ) {
                    Column {
                        Text(
                            text = "Tổng chi $selectedMonthShort",
                            color = Color.White.copy(alpha = 0.9f),
                            style = MaterialTheme.typography.bodySmall
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = CategoryUiHelper.formatVnd(totalExpense),
                            fontSize = 28.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            color = Color.White.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Icon(
                                    imageVector = if (diffPrev >= 0) {
                                        Icons.AutoMirrored.Filled.TrendingUp
                                    } else {
                                        Icons.AutoMirrored.Filled.TrendingDown
                                    },
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = when {
                                        prevExpense <= 0.0 -> "Chưa có dữ liệu $prevMonthNum để so sánh"
                                        diffPrev >= 0 -> "Tăng ${CategoryUiHelper.formatVnd(diffPrev)} (+${String.format(Locale.US, "%.1f", diffPercent)}%) so với $prevMonthNum"
                                        else -> "Giảm ${CategoryUiHelper.formatVnd(abs(diffPrev))} (-${String.format(Locale.US, "%.1f", abs(diffPercent))}%) so với $prevMonthNum"
                                    },
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Trung bình/ngày", color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.labelSmall)
                                Text(CategoryUiHelper.formatVnd(dailyAvg), color = Color.White, fontWeight = FontWeight.Bold)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Ngân sách", color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.labelSmall)
                                Text(CategoryUiHelper.formatVnd(monthlyBudget), color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // Mô tả tổng quan dưới thẻ cam
        item {
            Text(
                text = "Phân tích xu hướng chi tiêu ${financeViewModel.selectedMonth} và tỷ trọng từng danh mục so với ngân sách đã lập.",
                style = MaterialTheme.typography.labelSmall,
                color = VcnTextSecondary
            )
        }

        // So sánh 3 tháng gần nhất (dữ liệu thật)
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = VcnCardSurface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "So sánh 3 tháng gần nhất",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleSmall,
                        color = VcnTextPrimary
                    )
                    Text(
                        text = if (isUsd) "Đơn vị: USD ($)" else "Đơn vị: Triệu đồng",
                        style = MaterialTheme.typography.labelSmall,
                        color = VcnTextSecondary
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(148.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        threeMonths.forEachIndexed { idx, stat ->
                            val isCurr = stat.isCurrent == true
                            val amt = stat.amount ?: 0.0
                            val ratio = if (amt <= 0.0) 0.08f else (amt / maxMonthAmount).toFloat().coerceIn(0.16f, 1f)
                            val barColor = when {
                                isCurr -> VcnOrange
                                idx == 1 -> Color(0xFFB0B7C3)
                                else -> Color(0xFFFFC5A3)
                            }
                            val barLabel = if (isUsd) {
                                val usdVal = amt / CategoryUiHelper.USD_EXCHANGE_RATE
                                if (usdVal >= 1000.0) {
                                    "${String.format(Locale.US, "%.1f", usdVal / 1000.0)}k$"
                                } else {
                                    "${String.format(Locale.US, "%.0f", usdVal)}$"
                                }
                            } else {
                                "${String.format(Locale.US, "%.2f", stat.amountMillions ?: 0f)}tr"
                            }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            ) {
                                Text(
                                    text = barLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isCurr) VcnOrange else VcnTextSecondary,
                                    maxLines = 1
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth(),
                                    contentAlignment = Alignment.BottomCenter
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(34.dp)
                                            .fillMaxHeight(ratio)
                                            .background(barColor, RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = stat.label ?: "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isCurr) VcnTextPrimary else VcnTextSecondary,
                                    fontWeight = if (isCurr) FontWeight.Bold else FontWeight.Normal,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = VcnDividerGray)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Mức chi $prevMonthShort", style = MaterialTheme.typography.bodySmall, color = VcnTextSecondary)
                        Text(CategoryUiHelper.formatVnd(prevExpense), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Chênh lệch", style = MaterialTheme.typography.bodySmall, color = VcnTextSecondary)
                        val diffLabel = if (prevExpense <= 0.0) {
                            "${if (diffPrev >= 0) "+" else "-"}${CategoryUiHelper.formatVnd(abs(diffPrev))}"
                        } else {
                            val sign = if (diffPrev >= 0) "+" else "-"
                            "$sign${CategoryUiHelper.formatVnd(abs(diffPrev))} ($sign${String.format(Locale.US, "%.1f", abs(diffPercent))}%)"
                        }
                        Text(
                            text = diffLabel,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = if (diffPrev > 0) VcnRed else VcnGreen
                        )
                    }
                }
            }
        }

        // Banner cảnh báo vượt 100% hoặc chạm ngưỡng 80%
        if (overBudget > 0 || isAlert80) {
            item {
                val isOver = overBudget > 0
                Surface(
                    color = if (isOver) VcnRed.copy(alpha = 0.10f) else VcnOrangeLight,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Warning,
                            contentDescription = null,
                            tint = if (isOver) VcnRed else VcnOrange,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isOver) {
                                "Vượt ngân sách ${CategoryUiHelper.formatVnd(overBudget)} so với kế hoạch ${CategoryUiHelper.formatVnd(monthlyBudget)} trong $selectedMonthShort."
                            } else {
                                "Chi tiêu $selectedMonthShort đã đạt ${(usageRatio * 100).toInt()}% hạn mức (${CategoryUiHelper.formatVnd(totalExpense)} / ${CategoryUiHelper.formatVnd(monthlyBudget)})."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isOver) VcnRed else VcnOrange
                        )
                    }
                }
            }
        }

        // Chi tiêu theo danh mục
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = VcnCardSurface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Chi tiêu theo danh mục",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleSmall,
                        color = VcnTextPrimary
                    )

                    budgetGoals.forEach { goal ->
                        val used = goal.usedAmount ?: 0.0
                        val target = goal.targetAmount ?: 0.0
                        val hasTarget = target > 0.0
                        val prev = goal.prevMonthAmount ?: 0.0
                        val rawRatio = if (hasTarget) (used / target).toFloat() else if (used > 0.0) 1f else 0f
                        val ratio = rawRatio.coerceIn(0f, 1f)
                        val sharePct = if (totalExpense > 0) ((used / totalExpense) * 100).toInt() else 0
                        val vsPrevPct = if (prev > 0) ((used - prev) / prev) * 100.0 else 0.0
                        val visual = CategoryUiHelper.getCategoryVisual(goal.categoryName)
                        val overCat = if (hasTarget) used - target else 0.0

                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    VcnVisualBadge(
                                        visual = visual,
                                        boxSize = 32.dp,
                                        iconSize = 16.dp
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = goal.categoryName ?: "",
                                            fontWeight = FontWeight.SemiBold,
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text("$sharePct% tổng chi", style = MaterialTheme.typography.labelSmall, color = VcnTextSecondary)
                                    }
                                }
                                Text(CategoryUiHelper.formatVnd(used), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                            }
                            LinearProgressIndicator(
                                progress = { ratio },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                color = when {
                                    !hasTarget -> VcnTextSecondary
                                    overCat > 0 -> VcnRed
                                    rawRatio >= 0.8f -> VcnOrange
                                    else -> visual.tintColor
                                },
                                trackColor = VcnDividerGray
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (hasTarget) "Ngân sách: ${CategoryUiHelper.formatVnd(target)}" else "Chưa đặt hạn mức",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = VcnTextSecondary,
                                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                                )
                                Text(
                                    text = if (prev > 0) {
                                        "${if (vsPrevPct >= 0) "+" else ""}${String.format(Locale.US, "%.1f", vsPrevPct)}% so với $prevMonthNum"
                                    } else {
                                        "Chưa có dữ liệu $prevMonthNum"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = when {
                                        prev <= 0 -> VcnTextSecondary
                                        vsPrevPct > 0 -> VcnRed
                                        vsPrevPct < 0 -> VcnGreen
                                        else -> VcnTextSecondary
                                    }
                                )
                            }
                            Text(
                                text = when {
                                    !hasTarget -> "Đã chi ${CategoryUiHelper.formatVnd(used)} (chưa có hạn mức)"
                                    overCat > 0 -> "Vượt hạn mức ${CategoryUiHelper.formatVnd(overCat)}"
                                    rawRatio >= 0.8f -> "Đã dùng ${(rawRatio * 100).toInt()}% hạn mức • Còn ${CategoryUiHelper.formatVnd(-overCat)}"
                                    else -> "Còn ${CategoryUiHelper.formatVnd(-overCat)} so với hạn mức"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = when {
                                    !hasTarget -> VcnTextSecondary
                                    overCat > 0 -> VcnRed
                                    rawRatio >= 0.8f -> VcnOrange
                                    else -> VcnGreen
                                },
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    HorizontalDivider(color = VcnDividerGray)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Tổng cộng", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                        Text(CategoryUiHelper.formatVnd(totalExpense), fontWeight = FontWeight.ExtraBold, color = VcnOrange)
                    }
                }
            }
        }

        // Nhận xét động từ generateInsights()
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = VcnCardSurface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Nhận xét ${financeViewModel.selectedMonth}",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleSmall
                    )
                    insights.forEach { insight ->
                        Text(
                            text = "• $insight",
                            style = MaterialTheme.typography.bodySmall,
                            color = VcnTextSecondary
                        )
                    }
                }
            }
        }

        // Đề xuất động cho tháng tiếp theo
        item {
            val prioritizedGoals = budgetGoals
                .sortedByDescending { (it.usedAmount ?: 0.0) - (it.targetAmount ?: 0.0) }
                .take(3)

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = VcnCardSurface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Đề xuất cho $nextMonthShort",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleSmall
                    )

                    prioritizedGoals.forEach { goal ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .background(PastelOrange, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Lightbulb, contentDescription = null, tint = VcnOrange, modifier = Modifier.size(16.dp))
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(goal.categoryName ?: "", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall)
                                Text(goal.recommendationNote ?: "", style = MaterialTheme.typography.labelSmall, color = VcnTextSecondary)
                            }
                        }
                    }

                    Surface(
                        color = VcnGreenBg,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = VcnGreen, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (expectedSaving > 0) {
                                    "Mục tiêu tiết kiệm $nextMonthShort: ${CategoryUiHelper.formatVnd(expectedSaving)}"
                                } else {
                                    "Kế hoạch ngân sách $nextMonthShort: ${CategoryUiHelper.formatVnd(nextMonthBudgetTotal)}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = VcnGreen
                            )
                        }
                    }
                }
            }
        }

        // Action Buttons
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onOpenNextMonthPlan,
                    colors = ButtonDefaults.buttonColors(containerColor = VcnOrange, contentColor = Color.White),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Lập kế hoạch ${DateTimeUtils.shortMonthLabel(financeViewModel.nextMonthKey)}", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = onOpenPrintPreview,
                    border = BorderStroke(1.dp, VcnDividerGray),
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = VcnCardSurface, contentColor = VcnOrange),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Xem trước bản in A4", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

private fun daysInMonthKey(monthKey: String): Int {
    val parts = monthKey.split("-")
    val year = parts.getOrNull(0)?.toIntOrNull() ?: Calendar.getInstance().get(Calendar.YEAR)
    val month = (parts.getOrNull(1)?.toIntOrNull() ?: (Calendar.getInstance().get(Calendar.MONTH) + 1)) - 1
    return Calendar.getInstance().apply {
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, month)
        set(Calendar.DAY_OF_MONTH, 1)
    }.getActualMaximum(Calendar.DAY_OF_MONTH)
}
