package com.example.mymoney.ui.screens.tabs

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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mymoney.data.model.BudgetGoal
import com.example.mymoney.ui.components.BudgetSkeleton
import com.example.mymoney.ui.components.CategoryUiHelper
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

    if (editingBudget != null) {
        val current = editingBudget!!
        AlertDialog(
            onDismissRequest = { editingBudget = null },
            title = {
                Text(
                    text = "Sửa hạn mức: ${current.categoryName}",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Đã chi: ${CategoryUiHelper.formatVnd(current.usedAmount)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = VcnTextSecondary
                    )
                    OutlinedTextField(
                        value = budgetInput,
                        onValueChange = { v -> budgetInput = v.filter { it.isDigit() } },
                        label = { Text("Hạn mức tháng hiện tại (VND)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsed = budgetInput.toDoubleOrNull() ?: (current.targetAmount ?: 0.0)
                        financeViewModel.updateCurrentMonthBudget(current.categoryName ?: "", parsed)
                        editingBudget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VcnOrange, contentColor = Color.White)
                ) {
                    Text("Lưu hạn mức")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingBudget = null }) {
                    Text("Hủy")
                }
            }
        )
    }

    val totalExpense = financeViewModel.getTotalExpense()
    val monthlyBudgetLimit = financeViewModel.getTotalMonthlyBudget()
    val rawRatio = if (monthlyBudgetLimit > 0) (totalExpense / monthlyBudgetLimit).toFloat() else 0f
    val clampedRatio = rawRatio.coerceIn(0f, 1f)
    val diff = monthlyBudgetLimit - totalExpense
    val isOverBudget = diff < 0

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

        // Month selector & quick links
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = VcnCardSurface,
                    shape = RoundedCornerShape(20.dp),
                    shadowElevation = 1.dp,
                    modifier = Modifier.clickable { financeViewModel.cycleSelectedMonth(false) }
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
                            contentDescription = null,
                            tint = VcnTextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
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
                        text = "Kế hoạch T12",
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
                        text = "Ngân sách tháng",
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
                        color = if (isOverBudget) VcnRed else VcnOrange,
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
                            text = if (isOverBudget) "Vượt ${CategoryUiHelper.formatVnd(abs(diff))}" else "Còn ${CategoryUiHelper.formatVnd(diff)}",
                            color = if (isOverBudget) Color(0xFFFF8A80) else Color(0xFF81C784),
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
        }

        // Status Banner
        item {
            Surface(
                color = if (isOverBudget) VcnOrangeLight else VcnGreenBg,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(12.dp)
                ) {
                    Icon(
                        imageVector = if (isOverBudget) Icons.Default.Warning else Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = if (isOverBudget) VcnOrange else VcnGreen,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isOverBudget) {
                            "Chi tiêu đã vượt ngân sách ${CategoryUiHelper.formatVnd(abs(diff))}. Hãy điều chỉnh kế hoạch tháng sau."
                        } else {
                            "Ngân sách tháng đang được theo dõi sát sao và nằm trong tầm kiểm soát."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isOverBudget) VcnOrange else VcnGreen,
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
        items(financeViewModel.budgetGoals) { item ->
            val target = item.targetAmount ?: 1.0
            val used = item.usedAmount ?: 0.0
            val rawCatRatio = (used / target).toFloat()
            val clampedCatRatio = rawCatRatio.coerceIn(0f, 1f)
            val pct = (rawCatRatio * 100).toInt()
            val remainingCat = target - used
            val visual = CategoryUiHelper.getCategoryVisual(item.categoryName)

            val barColor = when {
                rawCatRatio > 1.0f -> VcnRed
                rawCatRatio >= 0.85f -> VcnOrange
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
                        budgetInput = (item.targetAmount?.toLong() ?: 0L).toString()
                    }
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .background(visual.bgColor, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = visual.icon,
                                    contentDescription = null,
                                    tint = visual.tintColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = item.categoryName ?: "Danh mục",
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = VcnTextPrimary
                                )
                                Text(
                                    text = "${CategoryUiHelper.formatVnd(used)} / ${CategoryUiHelper.formatVnd(target)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = VcnTextSecondary
                                )
                            }
                        }

                        Text(
                            text = "$pct%",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.bodyMedium,
                            color = barColor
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
                        trackColor = Color(0xFFEDEDED)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = when {
                            remainingCat < 0 -> "⚠️ Vượt hạn mức ${CategoryUiHelper.formatVnd(abs(remainingCat))}"
                            rawCatRatio >= 0.85f -> "⚠️ Sắp chạm hạn mức • Còn ${CategoryUiHelper.formatVnd(remainingCat)}"
                            else -> "✓ Trong tầm kiểm soát • Còn ${CategoryUiHelper.formatVnd(remainingCat)}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (remainingCat < 0 || rawCatRatio >= 0.85f) barColor else VcnGreen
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
                    Text("Kế hoạch T12", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
