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
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mymoney.data.model.BudgetGoal
import com.example.mymoney.ui.components.CategoryUiHelper
import com.example.mymoney.ui.theme.*
import com.example.mymoney.ui.viewmodel.FinanceViewModel
import kotlin.math.abs

@Composable
fun NextMonthPlanScreen(
    financeViewModel: FinanceViewModel,
    onBack: () -> Unit
) {
    val totalCurrentExpense = financeViewModel.getTotalExpense()
    val nextMonthTargetTotal = financeViewModel.getTotalNextMonthBudget()
    val diffFromCurrent = nextMonthTargetTotal - totalCurrentExpense
    val reductionPercent = if (totalCurrentExpense > 0) {
        ((totalCurrentExpense - nextMonthTargetTotal) / totalCurrentExpense) * 100.0
    } else 0.0

    var editingGoal by remember { mutableStateOf<BudgetGoal?>(null) }
    var editingInput by remember { mutableStateOf("") }

    if (editingGoal != null) {
        val currentGoal = editingGoal!!
        AlertDialog(
            onDismissRequest = { editingGoal = null },
            title = {
                Text(
                    text = "Ngân sách T12: ${currentGoal.categoryName}",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Thực chi T11: ${CategoryUiHelper.formatVnd(currentGoal.usedAmount)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = VcnTextSecondary
                    )
                    OutlinedTextField(
                        value = editingInput,
                        onValueChange = { input -> editingInput = input.filter { it.isDigit() } },
                        label = { Text("Hạn mức tháng 12 (VND)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsed = editingInput.toDoubleOrNull() ?: (currentGoal.nextMonthTarget ?: 0.0)
                        financeViewModel.updateNextMonthBudget(currentGoal.categoryName ?: "", parsed)
                        editingGoal = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VcnOrange, contentColor = Color.White)
                ) {
                    Text("Cập nhật")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingGoal = null }) {
                    Text("Hủy")
                }
            }
        )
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
                        text = "Kế hoạch tháng sau",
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
                    IconButton(onClick = {
                        val firstGoal = financeViewModel.budgetGoals.firstOrNull()
                        if (firstGoal != null) {
                            editingGoal = firstGoal
                            editingInput = (firstGoal.nextMonthTarget?.toLong() ?: 0L).toString()
                        }
                    }) {
                        Icon(Icons.Default.Edit, contentDescription = "Sửa nhanh", tint = VcnTextPrimary, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // Tháng 12/2025 + Đặt lại mặc định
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
                        Text("Tháng 12/2025", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                }

                Text(
                    text = "Đặt lại mặc định",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = VcnOrange,
                    modifier = Modifier.clickable { financeViewModel.resetNextMonthPlan() }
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
                        text = "Ngân sách mục tiêu tháng 12",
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
                    val ratio = if (totalCurrentExpense > 0) (nextMonthTargetTotal / totalCurrentExpense).toFloat().coerceIn(0f, 1f) else 1f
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
                            Text("Tháng 11 đã chi", color = Color(0xFF9CA3AF), style = MaterialTheme.typography.labelSmall)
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

        // Green Status Banner
        item {
            Surface(
                color = VcnGreenBg,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(12.dp)
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = VcnGreen, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (reductionPercent >= 0) {
                            "Giảm ${String.format("%.1f", reductionPercent)}% so với chi tiêu thực tế tháng 11."
                        } else {
                            "Tăng ${String.format("%.1f", abs(reductionPercent))}% dự phòng cho tháng 12."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = VcnGreen
                    )
                }
            }
        }

        // Hướng dẫn điều chỉnh
        item {
            Text(
                text = "Điều chỉnh hạn mức từng danh mục cho tháng sau dựa trên mức thực chi tháng 11.",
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
                    financeViewModel.budgetGoals.forEachIndexed { index, goal ->
                        val nextVal = goal.nextMonthTarget ?: 0.0
                        val usedVal = goal.usedAmount ?: 0.0
                        val delta = nextVal - usedVal
                        val visual = CategoryUiHelper.getCategoryVisual(goal.categoryName)

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    editingGoal = goal
                                    editingInput = nextVal.toLong().toString()
                                }
                                .padding(vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .background(visual.bgColor, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(visual.icon, contentDescription = null, tint = visual.tintColor, modifier = Modifier.size(16.dp))
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(goal.categoryName ?: "", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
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
                                            text = CategoryUiHelper.formatVnd(nextVal),
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = VcnTextPrimary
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
                                    text = "T11 đã chi: ${CategoryUiHelper.formatVnd(usedVal)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = VcnTextSecondary
                                )
                                Text(
                                    text = when {
                                        delta < 0 -> "Giảm ${CategoryUiHelper.formatVnd(abs(delta))}"
                                        delta > 0 -> "Tăng ${CategoryUiHelper.formatVnd(delta)}"
                                        else -> "Giữ nguyên"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (delta < 0) VcnRed else if (delta > 0) VcnGreen else VcnTextSecondary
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

                        if (index < financeViewModel.budgetGoals.lastIndex) {
                            HorizontalDivider(color = VcnDividerGray, thickness = 0.8.dp)
                        }
                    }

                    HorizontalDivider(color = VcnDividerGray, modifier = Modifier.padding(vertical = 8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Tổng chi tháng 11", style = MaterialTheme.typography.bodySmall, color = VcnTextSecondary)
                        Text(CategoryUiHelper.formatVnd(totalCurrentExpense), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = VcnRed)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Tổng kế hoạch tháng 12", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                        Text(CategoryUiHelper.formatVnd(nextMonthTargetTotal), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.ExtraBold, color = VcnOrange)
                    }
                }
            }
        }

        // Mức điều chỉnh đề xuất
        item {
            Text("Mức điều chỉnh đề xuất", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }

        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = VcnCardSurface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    financeViewModel.budgetGoals.filter { it.categoryName in listOf("Ăn uống", "Mua sắm", "Di chuyển") }.forEach { g ->
                        val visual = CategoryUiHelper.getCategoryVisual(g.categoryName)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .background(visual.bgColor, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(visual.icon, contentDescription = null, tint = visual.tintColor, modifier = Modifier.size(16.dp))
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(g.categoryName ?: "", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                                Text(g.recommendationNote ?: "", style = MaterialTheme.typography.labelSmall, color = VcnTextSecondary)
                            }
                        }
                    }
                    Surface(
                        color = VcnGreenBg,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "250.000 + 350.000 - 100.000 + 50.000 = Tiết kiệm 550.000 đ/tháng",
                            style = MaterialTheme.typography.labelSmall,
                            color = VcnGreen,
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
                        Text("Cảnh báo khi đạt 80% ngân sách", style = MaterialTheme.typography.bodySmall)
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
                        Text("Tự động áp dụng khi sang tháng 12", style = MaterialTheme.typography.bodySmall)
                        Switch(
                            checked = financeViewModel.autoApplyNextMonth,
                            onCheckedChange = { financeViewModel.toggleAutoApplyNextMonth(it) },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = VcnOrange)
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
                Text("Lưu kế hoạch tháng 12", fontWeight = FontWeight.Bold)
            }
        }
    }
}
