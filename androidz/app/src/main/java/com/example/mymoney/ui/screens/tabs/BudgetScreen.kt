package com.example.mymoney.ui.screens.tabs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mymoney.data.model.BudgetGoal
import com.example.mymoney.ui.components.BudgetSkeleton
import com.example.mymoney.util.DateTimeUtils
import com.example.mymoney.ui.components.CategoryUiHelper
import com.example.mymoney.ui.components.VcnDialogActionRow
import com.example.mymoney.ui.components.VcnDialogFieldShape
import com.example.mymoney.ui.components.VcnDropdownShape
import com.example.mymoney.ui.components.VcnPopupDialog
import com.example.mymoney.ui.components.VcnUsdInputHint
import com.example.mymoney.ui.components.VcnVisualBadge
import com.example.mymoney.ui.components.vcnOutlinedTextFieldColors
import com.example.mymoney.ui.theme.*
import com.example.mymoney.ui.viewmodel.FinanceViewModel
import kotlin.math.abs

@Composable
fun BudgetScreen(
    financeViewModel: FinanceViewModel,
    onOpenNextMonthPlan: () -> Unit,
    onOpenReports: () -> Unit
) {
    if (financeViewModel.isLoading) {
        BudgetSkeleton()
        return
    }

    var editingBudget by remember { mutableStateOf<BudgetGoal?>(null) }
    var budgetInput by remember { mutableStateOf("") }
    var budgetError by remember { mutableStateOf<String?>(null) }
    var showMonthDropdown by remember { mutableStateOf(false) }

    if (editingBudget != null) {
        val current = editingBudget!!
        val visual = CategoryUiHelper.getCategoryVisual(current.categoryName)
        val used = current.usedAmount ?: 0.0
        val previewTarget = budgetInput.toDoubleOrNull() ?: 0.0
        val previewRatio = if (previewTarget > 0.0) (used / previewTarget).toFloat().coerceIn(0f, 1f) else 0f
        val quickTargets = listOf(1_000_000L to "1tr", 2_000_000L to "2tr", 3_000_000L to "3tr", 5_000_000L to "5tr")

        VcnPopupDialog(
            title = "Hạn mức: ${current.categoryName ?: "Khác"}",
            subtitle = "Ngân sách dành cho ${financeViewModel.selectedMonth}",
            icon = visual.icon,
            iconBitmap = visual.customBitmap,
            iconBg = visual.bgColor,
            iconTint = visual.tintColor,
            onDismiss = {
                editingBudget = null
                budgetError = null
            },
            footer = {
                VcnDialogActionRow(
                    dismissLabel = "Hủy",
                    confirmLabel = "Lưu hạn mức",
                    onDismiss = {
                        editingBudget = null
                        budgetError = null
                    },
                    onConfirm = {
                        val parsed = budgetInput.toDoubleOrNull()
                        if (parsed == null || parsed < 10_000.0) {
                            budgetError = "Hạn mức danh mục tối thiểu là 10.000 đ."
                        } else {
                            financeViewModel.updateCurrentMonthBudget(current.categoryName ?: "", parsed)
                            editingBudget = null
                            budgetError = null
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
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Đã chi (${financeViewModel.selectedMonth})",
                            style = MaterialTheme.typography.bodySmall,
                            color = VcnTextSecondary
                        )
                        Text(
                            text = CategoryUiHelper.formatVnd(used),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = VcnTextPrimary
                        )
                    }
                    LinearProgressIndicator(
                        progress = { previewRatio },
                        color = if (previewTarget > 0 && used > previewTarget) VcnRed else VcnOrange,
                        trackColor = VcnDividerGray,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                }
            }
            OutlinedTextField(
                value = budgetInput,
                onValueChange = { v ->
                    budgetInput = v.filter { it.isDigit() }.take(12)
                    budgetError = null
                },
                label = { Text("Hạn mức ${financeViewModel.selectedMonth} (VND)") },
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
                quickTargets.forEach { (value, label) ->
                    val active = budgetInput == value.toString()
                    Surface(
                        color = if (active) VcnOrangeLight else VcnSoftGray,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (active) VcnOrange else VcnDividerGray),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                budgetInput = value.toString()
                                budgetError = null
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
            if (!budgetError.isNullOrBlank()) {
                Surface(
                    color = VcnRedBg,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = budgetError!!,
                        style = MaterialTheme.typography.labelSmall,
                        color = VcnRed,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }
    }

    val goals = financeViewModel.budgetGoals
    val totalExpense = financeViewModel.getSelectedMonthExpense()
    val monthlyBudgetLimit = financeViewModel.getTotalMonthlyBudget()
    val rawRatio = if (monthlyBudgetLimit > 0) (totalExpense / monthlyBudgetLimit).toFloat() else 0f
    val clampedRatio = rawRatio.coerceIn(0f, 1f)
    val diff = monthlyBudgetLimit - totalExpense
    val isOverBudget = diff < 0
    val nextMonthShort = DateTimeUtils.monthNumberLabel(financeViewModel.nextMonthKey)

    val overCategories = goals.filter { g ->
        val target = g.targetAmount ?: 0.0
        val used = g.usedAmount ?: 0.0
        target > 0 && used > target
    }
    val warningCategories = goals.filter { g ->
        val target = g.targetAmount ?: 0.0
        val used = g.usedAmount ?: 0.0
        target > 0 && (used / target) >= 0.8
    }
    val has80PercentAlert = financeViewModel.alertAt80Percent && (rawRatio >= 0.8f || warningCategories.isNotEmpty())
    val hasOverCategory = overCategories.isNotEmpty()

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
                Text(
                    text = "Ngân sách",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = VcnTextPrimary
                )
                Surface(
                    shape = CircleShape,
                    color = VcnCardSurface,
                    shadowElevation = 1.dp
                ) {
                    IconButton(
                        onClick = onOpenNextMonthPlan,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Chỉnh sửa kế hoạch ngân sách",
                            tint = VcnTextPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Month selector dropdown & quick links
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box {
                    Surface(
                        color = VcnCardSurface,
                        shape = RoundedCornerShape(20.dp),
                        shadowElevation = 1.dp,
                        modifier = Modifier.clickable { showMonthDropdown = true }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = financeViewModel.selectedMonth,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = VcnTextPrimary
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = "Chọn tháng",
                                tint = VcnTextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = showMonthDropdown,
                        onDismissRequest = { showMonthDropdown = false },
                        containerColor = VcnCardSurface,
                        shape = VcnDropdownShape,
                        tonalElevation = 0.dp
                    ) {
                        financeViewModel.getSelectableMonthKeys().forEach { monthKey ->
                            val isSelected = monthKey == financeViewModel.selectedMonthKey
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = DateTimeUtils.formatMonthTitle(monthKey),
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isSelected) VcnOrange else VcnTextPrimary
                                    )
                                },
                                trailingIcon = if (isSelected) {
                                    {
                                        Icon(
                                            Icons.Default.Check,
                                            contentDescription = null,
                                            tint = VcnOrange,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                } else null,
                                onClick = {
                                    financeViewModel.selectMonthKey(monthKey)
                                    showMonthDropdown = false
                                }
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Báo cáo",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = VcnOrange,
                        modifier = Modifier.clickable { onOpenReports() }
                    )
                    Text(
                        text = "Kế hoạch $nextMonthShort",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = VcnOrange,
                        modifier = Modifier.clickable { onOpenNextMonthPlan() }
                    )
                }
            }
        }

        // Dark Slate Monthly Budget Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = VcnDarkSlate),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "Ngân sách ${financeViewModel.selectedMonth}",
                        color = Color(0xFFB4BAC5),
                        style = MaterialTheme.typography.labelMedium
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Text(
                            text = CategoryUiHelper.formatVnd(monthlyBudgetLimit),
                            fontSize = 26.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Text(
                            text = "Đã chi ${CategoryUiHelper.formatVnd(totalExpense)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFCFD5E0)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    LinearProgressIndicator(
                        progress = { clampedRatio },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = when {
                            isOverBudget -> VcnRed
                            rawRatio >= 0.8f -> VcnOrange
                            else -> Color(0xFF66BB6A)
                        },
                        trackColor = Color.White.copy(alpha = 0.16f)
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Đã dùng ${(rawRatio * 100).toInt()}%",
                            color = Color(0xFFCFD5E0),
                            style = MaterialTheme.typography.labelSmall
                        )
                        Text(
                            text = if (isOverBudget) {
                                "Vượt ${CategoryUiHelper.formatVnd(abs(diff))}"
                            } else {
                                "Còn ${CategoryUiHelper.formatVnd(diff)}"
                            },
                            color = if (isOverBudget) Color(0xFFFF8A80) else Color(0xFF81C784),
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
        }

        // Status Banner (cảnh báo vượt 100% hoặc chạm ngưỡng 80%)
        item {
            val isBannerWarning = isOverBudget || hasOverCategory || has80PercentAlert
            val bannerBg = when {
                isOverBudget || hasOverCategory -> VcnRed.copy(alpha = 0.10f)
                has80PercentAlert -> VcnOrangeLight
                else -> VcnGreenBg
            }
            val bannerColor = when {
                isOverBudget || hasOverCategory -> VcnRed
                has80PercentAlert -> VcnOrange
                else -> VcnGreen
            }
            val bannerText = when {
                isOverBudget -> "Chi tiêu ${financeViewModel.selectedMonth} đã vượt ngân sách ${CategoryUiHelper.formatVnd(abs(diff))}. Hãy điều chỉnh kế hoạch tháng sau."
                hasOverCategory -> {
                    val names = overCategories.mapNotNull { it.categoryName }.joinToString(", ")
                    "Cảnh báo: $names đã vượt hạn mức 100% trong ${financeViewModel.selectedMonth}."
                }
                has80PercentAlert && warningCategories.isNotEmpty() -> {
                    val names = warningCategories.mapNotNull { it.categoryName }.joinToString(", ")
                    "Cảnh báo ngưỡng 80%: $names đang sắp chạm hoặc vượt hạn mức trong ${financeViewModel.selectedMonth}."
                }
                has80PercentAlert -> "Tổng chi tiêu ${financeViewModel.selectedMonth} đã đạt ${(rawRatio * 100).toInt()}% hạn mức tháng."
                else -> "Ngân sách ${financeViewModel.selectedMonth} đang được theo dõi sát sao và nằm trong tầm kiểm soát."
            }

            Surface(
                color = bannerBg,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(12.dp)
                ) {
                    Icon(
                        imageVector = if (isBannerWarning) Icons.Default.Warning else Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = bannerColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = bannerText,
                        style = MaterialTheme.typography.labelSmall,
                        color = bannerColor,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        // Section Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Ngân sách theo danh mục",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = VcnTextPrimary
                )
                Text(
                    text = "Chạm để sửa",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = VcnOrange
                )
            }
        }

        // Category Budget Cards
        items(goals, key = { it.id ?: it.categoryName ?: "" }) { item ->
            val target = (item.targetAmount ?: 0.0).coerceAtLeast(0.0)
            val hasTarget = target > 0.0
            val used = item.usedAmount ?: 0.0
            val rawCatRatio = if (hasTarget) (used / target).toFloat() else 0f
            val clampedCatRatio = rawCatRatio.coerceIn(0f, 1f)
            val pct = if (hasTarget) (rawCatRatio * 100).toInt() else 0
            val remainingCat = target - used
            val visual = CategoryUiHelper.getCategoryVisual(item.categoryName)

            val barColor = when {
                !hasTarget -> VcnTextSecondary
                rawCatRatio >= 1.0f -> VcnRed
                rawCatRatio >= 0.8f -> VcnOrange
                else -> VcnGreen
            }

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = VcnCardSurface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        editingBudget = item
                        budgetInput = if (target > 0.0) target.toLong().toString() else ""
                        budgetError = null
                    }
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            VcnVisualBadge(
                                visual = visual,
                                boxSize = 38.dp,
                                iconSize = 18.dp
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.categoryName ?: "Danh mục",
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = VcnTextPrimary
                                )
                                Text(
                                    text = if (hasTarget) {
                                        "${CategoryUiHelper.formatVnd(used)} / ${CategoryUiHelper.formatVnd(target)}"
                                    } else {
                                        "Đã chi ${CategoryUiHelper.formatVnd(used)} • Chưa đặt hạn mức"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = VcnTextSecondary
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (hasTarget) "$pct%" else "Chưa đặt",
                            fontWeight = FontWeight.Bold,
                            style = if (hasTarget) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.labelSmall,
                            color = if (hasTarget) barColor else VcnOrange
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    LinearProgressIndicator(
                        progress = { clampedCatRatio },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = barColor,
                        trackColor = VcnDividerGray
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = when {
                            !hasTarget -> "Chạm để đặt hạn mức cho danh mục này"
                            remainingCat < 0 -> "Vượt hạn mức ${CategoryUiHelper.formatVnd(abs(remainingCat))}"
                            rawCatRatio >= 0.8f -> "Sắp chạm hạn mức ($pct%) • Còn ${CategoryUiHelper.formatVnd(remainingCat)}"
                            else -> "Trong tầm kiểm soát • Còn ${CategoryUiHelper.formatVnd(remainingCat)}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = when {
                            !hasTarget -> VcnOrange
                            remainingCat < 0 || rawCatRatio >= 0.8f -> barColor
                            else -> VcnGreen
                        }
                    )
                }
            }
        }

        // Quick navigation actions at bottom
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenReports,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.BarChart, contentDescription = null, modifier = Modifier.size(16.dp), tint = VcnOrange)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Báo cáo", color = VcnTextPrimary, style = MaterialTheme.typography.labelMedium)
                }
                Button(
                    onClick = onOpenNextMonthPlan,
                    colors = ButtonDefaults.buttonColors(containerColor = VcnOrange, contentColor = Color.White),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Kế hoạch $nextMonthShort", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
