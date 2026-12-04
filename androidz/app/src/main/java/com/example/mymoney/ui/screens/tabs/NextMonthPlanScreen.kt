package com.example.mymoney.ui.screens.tabs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mymoney.data.model.BudgetGoal
import com.example.mymoney.ui.components.CategoryUiHelper
import com.example.mymoney.util.DateTimeUtils
import com.example.mymoney.ui.components.VcnDialogActionRow
import com.example.mymoney.ui.components.VcnDialogFieldShape
import com.example.mymoney.ui.components.VcnPopupDialog
import com.example.mymoney.ui.components.VcnUsdInputHint
import com.example.mymoney.ui.components.VcnVisualBadge
import com.example.mymoney.ui.components.vcnOutlinedTextFieldColors
import com.example.mymoney.ui.theme.*
import com.example.mymoney.ui.viewmodel.FinanceViewModel
import java.util.Locale
import kotlin.math.abs

@Composable
fun NextMonthPlanScreen(
    financeViewModel: FinanceViewModel,
    onBack: () -> Unit
) {
    val currentMonthKey = DateTimeUtils.currentMonthKey()
    val currentMonthShort = DateTimeUtils.shortMonthLabel(currentMonthKey)
    val currentMonthNum = DateTimeUtils.monthNumberLabel(currentMonthKey)

    val nextMonthKey = financeViewModel.nextMonthKey
    val nextMonthLabel = financeViewModel.nextMonthLabel
    val nextMonthShort = DateTimeUtils.shortMonthLabel(nextMonthKey)
    val nextMonthNum = DateTimeUtils.monthNumberLabel(nextMonthKey)

    // Đọc thực chi của tháng hiện tại và kế hoạch riêng của tháng sau (không bị ảnh hưởng bởi selectedMonthKey)
    val currentMonthGoals = financeViewModel.getBudgetsForMonth(currentMonthKey)
    val currentUsedByCategory = currentMonthGoals.associate { (it.categoryName ?: "") to (it.usedAmount ?: 0.0) }
    val nextMonthGoals = financeViewModel.nextMonthBudgetGoals

    val totalCurrentExpense = financeViewModel.getTotalExpense()
    val nextMonthTargetTotal = financeViewModel.getTotalNextMonthBudget()
    val diffFromCurrent = nextMonthTargetTotal - totalCurrentExpense
    val reductionPercent = if (totalCurrentExpense > 0) {
        ((totalCurrentExpense - nextMonthTargetTotal) / totalCurrentExpense) * 100.0
    } else 0.0

    var editingGoal by remember { mutableStateOf<BudgetGoal?>(null) }
    var editingInput by remember { mutableStateOf("") }
    var editingError by remember { mutableStateOf<String?>(null) }
    var showResetConfirm by remember { mutableStateOf(false) }

    if (showResetConfirm) {
        VcnPopupDialog(
            title = "Đặt lại kế hoạch $nextMonthShort?",
            subtitle = "Toàn bộ hạn mức dự kiến $nextMonthLabel sẽ quay về mặc định ban đầu.",
            icon = Icons.Default.RestartAlt,
            iconBg = VcnOrangeLight,
            iconTint = VcnOrange,
            onDismiss = { showResetConfirm = false },
            footer = {
                VcnDialogActionRow(
                    dismissLabel = "Hủy",
                    confirmLabel = "Đặt lại",
                    onDismiss = { showResetConfirm = false },
                    onConfirm = {
                        financeViewModel.resetNextMonthPlan()
                        showResetConfirm = false
                    }
                )
            }
        ) {
            Text(
                text = "Các thay đổi bạn đã tùy chỉnh cho $nextMonthLabel sẽ bị ghi đè.",
                style = MaterialTheme.typography.bodySmall,
                color = VcnTextSecondary
            )
        }
    }

    if (editingGoal != null) {
        val currentGoal = editingGoal!!
        val usedThisMonth = currentUsedByCategory[currentGoal.categoryName ?: ""] ?: 0.0
        val visual = CategoryUiHelper.getCategoryVisual(currentGoal.categoryName)
        val quickTargets = listOf(1_000_000L to "1tr", 2_000_000L to "2tr", 3_000_000L to "3tr", 5_000_000L to "5tr")

        VcnPopupDialog(
            title = "Ngân sách $nextMonthNum: ${currentGoal.categoryName ?: "Khác"}",
            subtitle = "Dự toán cho $nextMonthLabel",
            icon = visual.icon,
            iconBitmap = visual.customBitmap,
            iconBg = visual.bgColor,
            iconTint = visual.tintColor,
            onDismiss = {
                editingGoal = null
                editingError = null
            },
            footer = {
                VcnDialogActionRow(
                    dismissLabel = "Hủy",
                    confirmLabel = "Cập nhật",
                    onDismiss = {
                        editingGoal = null
                        editingError = null
                    },
                    onConfirm = {
                        val parsed = editingInput.toDoubleOrNull()
                        if (parsed == null || parsed < 10_000.0) {
                            editingError = "Vui lòng nhập hạn mức tối thiểu ${CategoryUiHelper.formatVnd(10_000.0)}"
                        } else {
                            financeViewModel.updateNextMonthBudget(currentGoal.categoryName ?: "", parsed)
                            editingGoal = null
                            editingError = null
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
                        text = "Thực chi $currentMonthNum",
                        style = MaterialTheme.typography.bodySmall,
                        color = VcnTextSecondary
                    )
                    Text(
                        text = CategoryUiHelper.formatVnd(usedThisMonth),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = VcnTextPrimary
                    )
                }
            }
            OutlinedTextField(
                value = editingInput,
                onValueChange = { input ->
                    editingInput = input.filter { it.isDigit() }.take(12)
                    editingError = null
                },
                label = { Text("Hạn mức $nextMonthShort (VND)") },
                isError = editingError != null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = VcnDialogFieldShape,
                colors = vcnOutlinedTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            if (editingError != null) {
                Text(
                    text = editingError!!,
                    style = MaterialTheme.typography.labelSmall,
                    color = VcnRed,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                quickTargets.forEach { (value, label) ->
                    val active = editingInput == value.toString()
                    Surface(
                        color = if (active) VcnOrangeLight else VcnSoftGray,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (active) VcnOrange else VcnDividerGray),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                editingInput = value.toString()
                                editingError = null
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
        }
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
                        text = "Kế hoạch $nextMonthShort",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = VcnTextPrimary
                    )
                }
            }
        }

        // Tháng kế hoạch + Đặt lại mặc định
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = VcnCardSurface,
                    shape = RoundedCornerShape(18.dp),
                    shadowElevation = 1.dp
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = VcnOrange, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(nextMonthLabel, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                }

                Text(
                    text = "Đặt lại mặc định",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = VcnOrange,
                    modifier = Modifier.clickable { showResetConfirm = true }
                )
            }
        }

        // Dark Slate Target Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = VcnDarkSlate),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "Ngân sách mục tiêu $nextMonthShort",
                        color = Color(0xFFB4BAC5),
                        style = MaterialTheme.typography.labelMedium
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = CategoryUiHelper.formatVnd(nextMonthTargetTotal),
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    val ratio = if (totalCurrentExpense > 0) {
                        (nextMonthTargetTotal / totalCurrentExpense).toFloat().coerceIn(0f, 1f)
                    } else 1f
                    LinearProgressIndicator(
                        progress = { ratio },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = VcnOrange,
                        trackColor = Color.White.copy(alpha = 0.16f)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("$currentMonthShort đã chi", color = Color(0xFF9CA3AF), style = MaterialTheme.typography.labelSmall)
                            Text(CategoryUiHelper.formatVnd(totalCurrentExpense), color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Mục tiêu điều chỉnh", color = Color(0xFF9CA3AF), style = MaterialTheme.typography.labelSmall)
                            Text(
                                text = "${if (diffFromCurrent <= 0) "-" else "+"}${CategoryUiHelper.formatVnd(abs(diffFromCurrent))}",
                                color = if (diffFromCurrent <= 0) Color(0xFF81C784) else Color(0xFFFF8A80),
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
        }

        // Plan Status Banner
        item {
            val isIncreasePlan = totalCurrentExpense > 0.0 && reductionPercent < 0.0
            val bannerBg = if (isIncreasePlan) VcnOrangeLight else VcnGreenBg
            val bannerTint = if (isIncreasePlan) VcnOrange else VcnGreen
            val bannerIcon = if (isIncreasePlan) Icons.Default.Warning else Icons.Default.CheckCircle

            Surface(
                color = bannerBg,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(12.dp)
                ) {
                    Icon(bannerIcon, contentDescription = null, tint = bannerTint, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = when {
                            totalCurrentExpense <= 0.0 -> "Kế hoạch $nextMonthShort được khởi tạo sẵn theo hạn mức mặc định."
                            reductionPercent > 0 -> "Giảm ${String.format(Locale.US, "%.1f", reductionPercent)}% so với chi tiêu thực tế $currentMonthShort."
                            reductionPercent < 0 -> "Tăng ${String.format(Locale.US, "%.1f", abs(reductionPercent))}% dự phòng cho $nextMonthShort."
                            else -> "Kế hoạch $nextMonthShort tương đương chi tiêu thực tế $currentMonthShort."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = bannerTint
                    )
                }
            }
        }

        // Hướng dẫn điều chỉnh
        item {
            Text(
                text = "Điều chỉnh hạn mức từng danh mục cho $nextMonthShort dựa trên mức thực chi $currentMonthShort. Thay đổi này không ghi đè ngân sách $currentMonthShort.",
                style = MaterialTheme.typography.labelSmall,
                color = VcnTextSecondary
            )
        }

        // Ngân sách theo danh mục (Chạm để sửa)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Ngân sách theo danh mục", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text("Chạm để sửa", style = MaterialTheme.typography.labelSmall, color = VcnOrange, fontWeight = FontWeight.SemiBold)
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = VcnCardSurface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    nextMonthGoals.forEachIndexed { index, goal ->
                        val nextVal = goal.targetAmount ?: 0.0
                        val hasTarget = nextVal > 0.0
                        val usedVal = currentUsedByCategory[goal.categoryName ?: ""] ?: 0.0
                        val delta = nextVal - usedVal
                        val visual = CategoryUiHelper.getCategoryVisual(goal.categoryName)

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    editingGoal = goal
                                    editingInput = if (hasTarget) nextVal.toLong().toString() else ""
                                    editingError = null
                                }
                                .padding(vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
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
                                    Text(
                                        text = goal.categoryName ?: "",
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Surface(
                                    color = VcnSoftGray,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, VcnDividerGray)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    ) {
                                        Text(
                                            text = if (hasTarget) CategoryUiHelper.formatVnd(nextVal) else "Chưa đặt",
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (hasTarget) VcnTextPrimary else VcnOrange
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = null,
                                            tint = VcnOrange,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "$currentMonthNum đã chi: ${CategoryUiHelper.formatVnd(usedVal)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = VcnTextSecondary
                                )
                                Text(
                                    text = when {
                                        !hasTarget -> "Chạm để đặt hạn mức"
                                        delta < 0 -> "Giảm ${CategoryUiHelper.formatVnd(abs(delta))}"
                                        delta > 0 -> "Tăng ${CategoryUiHelper.formatVnd(delta)}"
                                        else -> "Giữ nguyên"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = when {
                                        !hasTarget -> VcnOrange
                                        delta < 0 -> VcnGreen
                                        delta > 0 -> VcnOrange
                                        else -> VcnTextSecondary
                                    }
                                )
                            }

                            if (!goal.recommendationNote.isNullOrBlank()) {
                                Text(
                                    text = goal.recommendationNote,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = VcnTextSecondary
                                )
                            }
                        }

                        if (index < nextMonthGoals.lastIndex) {
                            HorizontalDivider(color = VcnDividerGray, thickness = 0.8.dp)
                        }
                    }

                    HorizontalDivider(color = VcnDividerGray, modifier = Modifier.padding(vertical = 8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Tổng chi $currentMonthShort", style = MaterialTheme.typography.bodySmall, color = VcnTextSecondary)
                        Text(CategoryUiHelper.formatVnd(totalCurrentExpense), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = VcnRed)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Tổng kế hoạch $nextMonthShort", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                        Text(CategoryUiHelper.formatVnd(nextMonthTargetTotal), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.ExtraBold, color = VcnOrange)
                    }
                }
            }
        }

        // Mức điều chỉnh đề xuất (tính toán thật)
        item {
            Text("Mức điều chỉnh đề xuất", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }

        item {
            val topAdjustments = nextMonthGoals
                .filter { (it.targetAmount ?: 0.0) > 0.0 }
                .map { g ->
                    val usedVal = currentUsedByCategory[g.categoryName ?: ""] ?: 0.0
                    val nextVal = g.targetAmount ?: 0.0
                    Triple(g, usedVal, nextVal - usedVal)
                }
                .sortedBy { it.third }
                .take(3)

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = VcnCardSurface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    topAdjustments.forEach { (g, _, delta) ->
                        val visual = CategoryUiHelper.getCategoryVisual(g.categoryName)
                        val deltaDesc = when {
                            delta < 0 -> "Giảm ${CategoryUiHelper.formatVnd(abs(delta))}"
                            delta > 0 -> "Tăng ${CategoryUiHelper.formatVnd(delta)}"
                            else -> "Giữ nguyên"
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            VcnVisualBadge(
                                visual = visual,
                                boxSize = 30.dp,
                                iconSize = 16.dp
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "${g.categoryName ?: ""} • $deltaDesc",
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    text = g.recommendationNote ?: "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = VcnTextSecondary
                                )
                            }
                        }
                    }

                    val savingSummary = when {
                        diffFromCurrent < 0 -> "Dự kiến tiết kiệm ${CategoryUiHelper.formatVnd(abs(diffFromCurrent))}/tháng so với thực chi $currentMonthShort."
                        diffFromCurrent > 0 -> "Dự phòng tăng thêm ${CategoryUiHelper.formatVnd(diffFromCurrent)}/tháng so với thực chi $currentMonthShort."
                        else -> "Tổng kế hoạch $nextMonthShort giữ bằng mức thực chi $currentMonthShort."
                    }
                    Surface(
                        color = if (diffFromCurrent <= 0) VcnGreenBg else VcnOrangeLight,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = savingSummary,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (diffFromCurrent <= 0) VcnGreen else VcnOrange,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        }

        // Cài đặt áp dụng tự động
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = VcnCardSurface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Cài đặt áp dụng tự động", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Cảnh báo khi đạt 80% / 100% ngân sách",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f).padding(end = 12.dp)
                        )
                        Switch(
                            checked = financeViewModel.alertAt80Percent,
                            onCheckedChange = { financeViewModel.toggleAlertAt80Percent(it) },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = VcnOrange)
                        )
                    }
                    HorizontalDivider(color = VcnDividerGray, thickness = 0.8.dp)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Tự động áp dụng khi sang $nextMonthShort",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f).padding(end = 12.dp)
                        )
                        Switch(
                            checked = financeViewModel.autoApplyNextMonth,
                            onCheckedChange = { financeViewModel.toggleAutoApplyNextMonth(it) },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = VcnOrange)
                        )
                    }
                    if (!financeViewModel.autoApplyNextMonth) {
                        Text(
                            text = "Đang tắt tự động áp dụng: sang $nextMonthShort, VCN sẽ dùng hạn mức mặc định trừ khi bạn bật lại hoặc chỉnh thủ công.",
                            style = MaterialTheme.typography.labelSmall,
                            color = VcnOrange
                        )
                    }
                }
            }
        }

        // Save button
        item {
            Button(
                onClick = { financeViewModel.saveNextMonthPlan() },
                colors = ButtonDefaults.buttonColors(containerColor = VcnOrange, contentColor = Color.White),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Lưu kế hoạch $nextMonthShort", fontWeight = FontWeight.Bold)
            }
        }
    }
}
