package com.example.mymoney.ui.screens.dialogs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mymoney.data.model.QuickTemplate
import com.example.mymoney.data.model.TransactionItem
import com.example.mymoney.ui.components.CategoryUiHelper
import com.example.mymoney.util.DateTimeUtils
import com.example.mymoney.util.VcnFeedbackManager
import com.example.mymoney.ui.components.VcnDialogActionRow
import com.example.mymoney.ui.components.VcnDialogButtonShape
import com.example.mymoney.ui.components.VcnDialogFieldShape
import com.example.mymoney.ui.components.VcnDialogShape
import com.example.mymoney.ui.components.VcnDropdownShape
import com.example.mymoney.ui.components.VcnIconPickerSection
import com.example.mymoney.ui.components.VcnLargeDialog
import com.example.mymoney.ui.components.VcnUsdInputHint
import com.example.mymoney.ui.components.VcnVisualBadge
import com.example.mymoney.ui.components.vcnDatePickerColors
import com.example.mymoney.ui.components.vcnOutlinedTextFieldColors
import com.example.mymoney.ui.theme.*
import com.example.mymoney.ui.viewmodel.FinanceViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@Composable
fun AddTransactionSheet(
    financeViewModel: FinanceViewModel,
    editingTransaction: TransactionItem? = null,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        amount: Double,
        isExpense: Boolean,
        category: String,
        walletName: String,
        note: String,
        timestampMillis: Long
    ) -> Unit
) {
    val isEditMode = editingTransaction != null
    val editKey = editingTransaction?.id ?: "new"

    var isExpense by remember(editKey) {
        mutableStateOf(editingTransaction?.isExpense ?: true)
    }
    var amountDigits by remember(editKey) {
        mutableStateOf(
            if (editingTransaction != null) {
                (editingTransaction.amount?.toLong() ?: 0L).toString()
            } else {
                "0"
            }
        )
    }
    var selectedCategory by remember(editKey) {
        mutableStateOf(
            editingTransaction?.categoryName
                ?: financeViewModel.categories.firstOrNull { it.isExpense == true }?.name
                ?: "Ăn uống"
        )
    }
    var selectedWallet by remember(editKey) {
        mutableStateOf(
            editingTransaction?.walletName
                ?: financeViewModel.wallets.firstOrNull()?.name
                ?: "Ví MoMo"
        )
    }
    var selectedTimestamp by remember(editKey) {
        mutableLongStateOf(editingTransaction?.timestamp ?: System.currentTimeMillis())
    }
    var noteText by remember(editKey) {
        mutableStateOf(
            if (editingTransaction != null) {
                editingTransaction.note?.takeIf { it.isNotBlank() }
                    ?: editingTransaction.title
                    ?: ""
            } else {
                ""
            }
        )
    }
    var selectedTemplateId by remember(editKey) {
        mutableStateOf<String?>(null)
    }

    var showWalletMenu by remember { mutableStateOf(false) }
    var showCategoryMenu by remember { mutableStateOf(false) }
    var showDateMenu by remember { mutableStateOf(false) }
    var showDatePickerDialog by remember { mutableStateOf(false) }
    var showTemplateManagerDialog by remember { mutableStateOf(false) }
    var openTemplateAddFormDirectly by remember { mutableStateOf(false) }
    var showQuickAddCategoryDialog by remember { mutableStateOf(false) }

    val selectedDateLabel = remember(selectedTimestamp) {
        DateTimeUtils.formatDateGroup(selectedTimestamp)
    }

    // Material3 DatePickerDialog thật (xử lý đúng UTC+7)
    if (showDatePickerDialog) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = localMillisToUtcMidnight(selectedTimestamp)
        )
        val pickerColors = vcnDatePickerColors()
        DatePickerDialog(
            onDismissRequest = { showDatePickerDialog = false },
            shape = VcnDialogShape,
            tonalElevation = 0.dp,
            colors = pickerColors,
            confirmButton = {
                Button(
                    shape = VcnDialogButtonShape,
                    colors = ButtonDefaults.buttonColors(containerColor = VcnOrange, contentColor = Color.White),
                    onClick = {
                        datePickerState.selectedDateMillis?.let { utcMillis ->
                            selectedTimestamp = DateTimeUtils.mergeUtcDateWithLocalTime(
                                utcDateMillis = utcMillis,
                                referenceLocalMillis = selectedTimestamp
                            )
                        }
                        showDatePickerDialog = false
                    }
                ) {
                    Text("Chọn", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDatePickerDialog = false },
                    colors = ButtonDefaults.textButtonColors(contentColor = VcnTextSecondary)
                ) {
                    Text("Hủy", fontWeight = FontWeight.SemiBold)
                }
            }
        ) {
            DatePicker(
                state = datePickerState,
                colors = pickerColors,
                title = {
                    Text(
                        text = "Chọn ngày giao dịch",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = VcnTextPrimary,
                        modifier = Modifier.padding(start = 24.dp, top = 16.dp)
                    )
                }
            )
        }
    }

    // Dialog quản lý mẫu ghi nhanh (Danh sách + Thêm + Sửa + Xóa kèm kho icon có sẵn)
    if (showTemplateManagerDialog) {
        QuickTemplateManagerDialog(
            templates = financeViewModel.quickTemplates,
            categories = financeViewModel.categories.filter { it.isExpense == true }.mapNotNull { it.name },
            wallets = financeViewModel.wallets.mapNotNull { it.name },
            defaultWallet = selectedWallet,
            initialOpenAddForm = openTemplateAddFormDirectly,
            onAdd = { title, amount, category, wallet, iconName ->
                financeViewModel.addQuickTemplate(title, amount, category, wallet, iconName)
            },
            onUpdate = { id, title, amount, category, wallet, iconName ->
                financeViewModel.updateQuickTemplate(id, title, amount, category, wallet, iconName)
                if (selectedTemplateId == id) {
                    amountDigits = amount.toLong().toString()
                    selectedCategory = category
                    selectedWallet = wallet
                    noteText = title
                }
            },
            onDelete = { id ->
                financeViewModel.deleteQuickTemplate(id)
                if (selectedTemplateId == id) {
                    selectedTemplateId = null
                }
            },
            onDismiss = {
                showTemplateManagerDialog = false
                openTemplateAddFormDirectly = false
            }
        )
    }

    // Dialog thêm nhanh danh mục mới với kho icon có sẵn ngay trong màn Nhập chi tiêu
    if (showQuickAddCategoryDialog) {
        QuickAddCategoryDialog(
            isExpenseDefault = isExpense,
            existingCategoryNames = financeViewModel.categories.mapNotNull { it.name },
            onAdd = { name, catIsExpense, iconKey ->
                if (financeViewModel.addCategory(name, catIsExpense, iconKey)) {
                    isExpense = catIsExpense
                    selectedCategory = name
                    showQuickAddCategoryDialog = false
                }
            },
            onDismiss = { showQuickAddCategoryDialog = false }
        )
    }

    val amountValue = amountDigits.toDoubleOrNull() ?: 0.0
    val expenseCategories = financeViewModel.categories.filter { it.isExpense == true }
    val incomeCategories = financeViewModel.categories.filter { it.isExpense == false }
    val displayedGridCategories = if (isExpense) expenseCategories else incomeCategories

    // Tính ngân sách theo đúng tháng của ngày đã chọn (không cộng trùng khi đang sửa giao dịch)
    val selectedMonthKey = DateTimeUtils.monthKeyFromMillis(selectedTimestamp)
    val monthBudgets = financeViewModel.getBudgetsForMonth(selectedMonthKey)
    val matchingBudget = monthBudgets.firstOrNull { it.categoryName == selectedCategory }
        ?: monthBudgets.firstOrNull { it.categoryName == "Khác" }

    val oldContribution = remember(editingTransaction, selectedMonthKey, matchingBudget?.categoryName) {
        if (editingTransaction != null && editingTransaction.isExpense == true) {
            val oldMonthKey = DateTimeUtils.monthKeyFromMillis(editingTransaction.timestamp ?: 0L)
            val oldCat = editingTransaction.categoryName ?: "Khác"
            val oldBucket = if (monthBudgets.any { it.categoryName == oldCat }) oldCat else "Khác"
            if (oldMonthKey == selectedMonthKey && oldBucket == matchingBudget?.categoryName) {
                editingTransaction.amount ?: 0.0
            } else {
                0.0
            }
        } else {
            0.0
        }
    }

    val afterSaveUsed = ((matchingBudget?.usedAmount ?: 0.0) - oldContribution).coerceAtLeast(0.0) +
        if (isExpense) amountValue else 0.0
    val budgetTarget = matchingBudget?.targetAmount ?: 0.0
    val isExceedingBudget = isExpense && budgetTarget > 0 && afterSaveUsed > budgetTarget

    var hasSaved by remember(editKey) { mutableStateOf(false) }

    fun appendDigits(token: String) {
        selectedTemplateId = null
        val next = if (amountDigits == "0") token else amountDigits + token
        if (next.length <= 10) {
            amountDigits = next.trimStart('0').ifEmpty { "0" }
        }
    }

    fun backspaceDigit() {
        selectedTemplateId = null
        amountDigits = if (amountDigits.length <= 1) "0" else amountDigits.dropLast(1)
    }

    fun clearDigits() {
        selectedTemplateId = null
        amountDigits = "0"
    }

    fun addQuickAmount(delta: Long) {
        selectedTemplateId = null
        val current = amountDigits.toLongOrNull() ?: 0L
        amountDigits = (current + delta).coerceAtMost(9_999_999_999L).toString()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VcnSoftGray)
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = VcnCardSurface,
                shadowElevation = 1.dp,
                modifier = Modifier.size(38.dp)
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Quay lại",
                        tint = VcnTextPrimary
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            if (isEditMode) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = null,
                    tint = VcnOrange,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = if (isEditMode) "Sửa giao dịch" else "Nhập chi tiêu",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = VcnTextPrimary
            )
        }

        Text(
            text = if (isEditMode) {
                "Chỉnh sửa thông tin khoản thu chi. Số dư ví và ngân sách sẽ tự động cập nhật lại."
            } else {
                "Chọn mẫu thường dùng hoặc nhập chi tiết khoản thu chi mới."
            },
            style = MaterialTheme.typography.bodySmall,
            color = VcnTextSecondary
        )

        // Mẫu thường dùng (2xN Grid)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Mẫu thường dùng",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = VcnTextPrimary
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = VcnOrangeLight,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, VcnOrangeBorder),
                    modifier = Modifier.clickable {
                        openTemplateAddFormDirectly = true
                        showTemplateManagerDialog = true
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            tint = VcnOrange,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "Thêm mẫu",
                            style = MaterialTheme.typography.labelSmall,
                            color = VcnOrange,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Text(
                    text = "Sửa mẫu",
                    style = MaterialTheme.typography.labelSmall,
                    color = VcnTextSecondary,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable {
                        openTemplateAddFormDirectly = false
                        showTemplateManagerDialog = true
                    }
                )
            }
        }

        val templates = financeViewModel.quickTemplates
        if (templates.isEmpty()) {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = VcnCardSurface),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        openTemplateAddFormDirectly = true
                        showTemplateManagerDialog = true
                    }
            ) {
                Text(
                    text = "Chưa có mẫu ghi nhanh. Nhấn \"+ Thêm mẫu\" để tạo phím tắt kèm icon.",
                    style = MaterialTheme.typography.bodySmall,
                    color = VcnTextSecondary,
                    modifier = Modifier.padding(14.dp)
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                templates.chunked(2).forEach { rowTemplates ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowTemplates.forEach { tpl ->
                            val isSelected = selectedTemplateId == tpl.id
                            val visual = CategoryUiHelper.getCategoryVisual(tpl.categoryName, tpl.iconName)
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) VcnOrangeLight else VcnCardSurface,
                                border = BorderStroke(1.dp, if (isSelected) VcnOrange else VcnDividerGray),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        selectedTemplateId = tpl.id
                                        isExpense = true
                                        amountDigits = (tpl.amount?.toLong() ?: 0L).toString()
                                        selectedCategory = tpl.categoryName ?: "Ăn uống"
                                        selectedWallet = tpl.walletName ?: "Ví MoMo"
                                        noteText = tpl.note?.takeIf { it.isNotBlank() } ?: tpl.title ?: ""
                                    }
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        VcnVisualBadge(
                                            visual = visual,
                                            boxSize = 30.dp,
                                            iconSize = 16.dp
                                        )
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Default.CheckCircle,
                                                contentDescription = null,
                                                tint = VcnOrange,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = tpl.title ?: "",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = VcnTextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = CategoryUiHelper.formatVnd(tpl.amount),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) VcnOrange else VcnTextPrimary
                                    )
                                    Text(
                                        text = tpl.categoryName ?: "",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = VcnTextSecondary
                                    )
                                }
                            }
                        }
                        if (rowTemplates.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // Danh mục (4 cột + nút Thêm nhanh với kho icon có sẵn)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Danh mục",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = VcnTextPrimary
            )
            Surface(
                color = VcnOrangeLight,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, VcnOrangeBorder),
                modifier = Modifier.clickable { showQuickAddCategoryDialog = true }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        tint = VcnOrange,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "Thêm danh mục",
                        style = MaterialTheme.typography.labelSmall,
                        color = VcnOrange,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val gridSlots: List<com.example.mymoney.data.model.CategoryItem?> = displayedGridCategories + listOf(null)
            gridSlots.chunked(4).forEach { rowSlots ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowSlots.forEach { cat ->
                        if (cat == null) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = VcnOrangeLight,
                                border = BorderStroke(1.dp, VcnOrangeBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { showQuickAddCategoryDialog = true }
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .background(VcnOrange.copy(alpha = 0.16f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Add,
                                            contentDescription = "Thêm danh mục",
                                            tint = VcnOrange,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Thêm mới",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = VcnOrange,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        } else {
                            val catName = cat.name ?: "Khác"
                            val isSelected = selectedCategory == catName
                            val visual = CategoryUiHelper.getCategoryVisual(catName, cat.iconName)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = VcnCardSurface,
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) VcnOrange else VcnDividerGray
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { selectedCategory = catName }
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp)
                                ) {
                                    VcnVisualBadge(
                                        visual = visual,
                                        boxSize = 34.dp,
                                        iconSize = 18.dp,
                                        backgroundColor = if (isSelected && visual.customBitmap == null) VcnOrange else visual.bgColor,
                                        tintColor = if (isSelected) Color.White else visual.tintColor
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = catName,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) VcnOrange else VcnTextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                    repeat(4 - rowSlots.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        // Nhập số tiền Card
        Text(
            text = "Nhập số tiền",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = VcnTextPrimary
        )

        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = VcnCardSurface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Toggle Chi tiêu / Thu nhập
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(VcnSoftGray, RoundedCornerShape(12.dp))
                        .padding(4.dp)
                ) {
                    Surface(
                        color = if (isExpense) VcnOrange else Color.Transparent,
                        shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                            .weight(1f)
                            .clickable {
                                isExpense = true
                                if (expenseCategories.none { it.name == selectedCategory }) {
                                    selectedCategory = expenseCategories.firstOrNull()?.name ?: "Ăn uống"
                                }
                            }
                    ) {
                        Text(
                            text = "Chi tiêu",
                            color = if (isExpense) Color.White else VcnTextSecondary,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                    Surface(
                        color = if (!isExpense) VcnGreen else Color.Transparent,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                isExpense = false
                                if (incomeCategories.none { it.name == selectedCategory }) {
                                    selectedCategory = incomeCategories.firstOrNull()?.name ?: "Thu nhập"
                                }
                            }
                    ) {
                        Text(
                            text = "Thu nhập",
                            color = if (!isExpense) Color.White else VcnTextSecondary,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                }

                // Big amount display
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Số tiền", style = MaterialTheme.typography.labelSmall, color = VcnTextSecondary)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = CategoryUiHelper.formatVnd(amountValue),
                        fontSize = 30.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isExpense) VcnTextPrimary else VcnGreen
                    )
                    VcnUsdInputHint()
                }

                // Quick +5.000, +10.000, +50.000 chips
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(5000L to "+5.000", 10000L to "+10.000", 50000L to "+50.000").forEach { (delta, label) ->
                        Surface(
                            color = VcnOrangeLight,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { addQuickAmount(delta) }
                        ) {
                            Text(
                                text = label,
                                color = VcnOrange,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelMedium,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 7.dp)
                            )
                        }
                    }
                }

                // Selected Category Display with DropdownMenu
                val catVisual = CategoryUiHelper.getCategoryVisual(selectedCategory)
                Box(modifier = Modifier.fillMaxWidth()) {
                    Surface(
                        color = VcnSoftGray,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showCategoryMenu = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                VcnVisualBadge(
                                    visual = catVisual,
                                    boxSize = 24.dp,
                                    iconSize = 15.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(selectedCategory, fontWeight = FontWeight.SemiBold, color = VcnTextPrimary)
                            }
                            Icon(
                                Icons.Default.KeyboardArrowDown,
                                contentDescription = null,
                                tint = VcnTextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    DropdownMenu(
                        expanded = showCategoryMenu,
                        onDismissRequest = { showCategoryMenu = false },
                        containerColor = VcnCardSurface,
                        shape = VcnDropdownShape,
                        tonalElevation = 0.dp
                    ) {
                        val dropdownCats = if (isExpense) expenseCategories else incomeCategories
                        dropdownCats.forEach { cat ->
                            val name = cat.name ?: "Khác"
                            DropdownMenuItem(
                                text = { Text(name) },
                                onClick = {
                                    selectedCategory = name
                                    showCategoryMenu = false
                                }
                            )
                        }
                    }
                }

                // Ngày (DatePicker thật) & Tài khoản / Ví
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        Surface(
                            color = VcnSoftGray,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showDateMenu = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        Icons.Default.CalendarToday,
                                        contentDescription = null,
                                        tint = VcnOrange,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = selectedDateLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = VcnTextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    Icons.Default.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = VcnTextSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        DropdownMenu(
                            expanded = showDateMenu,
                            onDismissRequest = { showDateMenu = false },
                            containerColor = VcnCardSurface,
                            shape = VcnDropdownShape,
                            tonalElevation = 0.dp
                        ) {
                            val nowMillis = System.currentTimeMillis()
                            val yesterdayMillis = nowMillis - 86_400_000L
                            val dmFmt = SimpleDateFormat("dd/MM", Locale.getDefault())
                            DropdownMenuItem(
                                text = { Text("Hôm nay (${dmFmt.format(Date(nowMillis))})") },
                                onClick = {
                                    selectedTimestamp = System.currentTimeMillis()
                                    showDateMenu = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Hôm qua (${dmFmt.format(Date(yesterdayMillis))})") },
                                onClick = {
                                    selectedTimestamp = System.currentTimeMillis() - 86_400_000L
                                    showDateMenu = false
                                }
                            )
                            HorizontalDivider(color = VcnDividerGray)
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        "Chọn ngày trên lịch...",
                                        color = VcnOrange,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                },
                                onClick = {
                                    showDateMenu = false
                                    showDatePickerDialog = true
                                }
                            )
                        }
                    }

                    val activeWalletObj = financeViewModel.wallets.firstOrNull { it.name == selectedWallet }
                    val activeWalletVisual = CategoryUiHelper.getWalletVisual(activeWalletObj?.iconName)
                    Box(modifier = Modifier.weight(1f)) {
                        Surface(
                            color = VcnSoftGray,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showWalletMenu = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    VcnVisualBadge(
                                        visual = activeWalletVisual,
                                        boxSize = 22.dp,
                                        iconSize = 13.dp
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = selectedWallet,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = VcnTextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    Icons.Default.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = VcnTextSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        DropdownMenu(
                            expanded = showWalletMenu,
                            onDismissRequest = { showWalletMenu = false },
                            containerColor = VcnCardSurface,
                            shape = VcnDropdownShape,
                            tonalElevation = 0.dp
                        ) {
                            financeViewModel.wallets.forEach { wallet ->
                                val itemWalletVisual = CategoryUiHelper.getWalletVisual(wallet.iconName)
                                DropdownMenuItem(
                                    leadingIcon = {
                                        VcnVisualBadge(
                                            visual = itemWalletVisual,
                                            boxSize = 26.dp,
                                            iconSize = 14.dp
                                        )
                                    },
                                    text = { Text(wallet.name ?: "Ví", color = VcnTextPrimary) },
                                    onClick = {
                                        selectedWallet = wallet.name ?: "Ví MoMo"
                                        showWalletMenu = false
                                    }
                                )
                            }
                        }
                    }
                }

                // Ghi chú
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("Ghi chú / Tên giao dịch") },
                    shape = VcnDialogFieldShape,
                    colors = vcnOutlinedTextFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.LocalFireDepartment,
                        contentDescription = null,
                        tint = VcnOrange,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isExpense) {
                            "Tự động cập nhật vào ngân sách $selectedCategory"
                        } else {
                            "Tự động cộng vào số dư $selectedWallet"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = VcnOrange
                    )
                }
            }
        }

        // Bàn phím nhanh (4x3 keypad)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Bàn phím nhanh",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = VcnTextPrimary
            )
            Surface(
                color = VcnOrangeLight,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.clickable {
                    clearDigits()
                }
            ) {
                Text(
                    text = "Xóa (C)",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = VcnOrange,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = VcnCardSurface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val keypadView = LocalView.current
                val keys = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9"),
                    listOf("000", "0", "DEL")
                )
                keys.forEach { rowKeys ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowKeys.forEach { key ->
                            Surface(
                                color = if (key == "DEL") VcnOrangeLight else VcnSoftGray,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .clickable {
                                        VcnFeedbackManager.playTap(keypadView)
                                        if (key == "DEL") backspaceDigit() else appendDigits(key)
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (key == "DEL") {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Backspace,
                                            contentDescription = "Xóa",
                                            tint = VcnOrange,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    } else {
                                        Text(
                                            text = key,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 16.sp,
                                            color = VcnTextPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Kiểm tra trước khi lưu
        Text(
            text = "Kiểm tra trước khi lưu",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = VcnTextPrimary
        )

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = VcnCardSurface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SummaryCheckRow("Khoản mục", noteText.ifBlank { selectedCategory }, VcnTextPrimary)
                SummaryCheckRow("Thời gian", selectedDateLabel, VcnTextPrimary)
                SummaryCheckRow("Ví / Tài khoản", selectedWallet, VcnTextPrimary)
                SummaryCheckRow(
                    "Số tiền ghi nhận",
                    "${if (isExpense) "-" else "+"}${CategoryUiHelper.formatVnd(amountValue)}",
                    if (isExpense) VcnRed else VcnGreen
                )
                if (isExpense && budgetTarget > 0) {
                    val bucketName = matchingBudget?.categoryName ?: selectedCategory
                    val monthShort = DateTimeUtils.shortMonthLabel(selectedMonthKey)
                    HorizontalDivider(color = VcnDividerGray, modifier = Modifier.padding(vertical = 2.dp))
                    SummaryCheckRow(
                        "Ngân sách $bucketName ($monthShort)",
                        "${CategoryUiHelper.formatVnd(afterSaveUsed)} / ${CategoryUiHelper.formatVnd(budgetTarget)}",
                        if (isExceedingBudget) VcnRed else VcnTextPrimary
                    )
                    Text(
                        text = if (isExceedingBudget) {
                            "Sẽ vượt hạn mức đề ra trong $monthShort."
                        } else {
                            "Vẫn nằm trong kế hoạch chi tiêu $monthShort."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isExceedingBudget) VcnRed else VcnTextSecondary
                    )
                }
            }
        }

        if (isExceedingBudget) {
            Surface(
                color = VcnOrangeLight,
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
                        tint = VcnOrange,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Danh mục ${matchingBudget?.categoryName ?: selectedCategory} sẽ vượt hạn mức ${CategoryUiHelper.formatVnd(afterSaveUsed - budgetTarget)} sau khi lưu.",
                        style = MaterialTheme.typography.labelSmall,
                        color = VcnOrange
                    )
                }
            }
        }

        Button(
            onClick = {
                if (amountValue > 0.0 && !hasSaved) {
                    hasSaved = true
                    val trimmedNote = noteText.trim()
                    val existingTitle = editingTransaction?.title
                    val existingNote = editingTransaction?.note
                    val resolvedTitle = if (
                        !existingTitle.isNullOrBlank() &&
                        !existingNote.isNullOrBlank() &&
                        trimmedNote == existingNote.trim()
                    ) {
                        existingTitle
                    } else {
                        trimmedNote.ifBlank { selectedCategory }
                    }
                    onSave(
                        resolvedTitle,
                        amountValue,
                        isExpense,
                        selectedCategory,
                        selectedWallet,
                        trimmedNote,
                        selectedTimestamp
                    )
                }
            },
            enabled = amountValue > 0.0 && !hasSaved,
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isExpense) VcnOrange else VcnGreen,
                contentColor = Color.White
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
        ) {
            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isEditMode) {
                    "Cập nhật giao dịch - ${CategoryUiHelper.formatVnd(amountValue)}"
                } else {
                    "Lưu khoản ${if (isExpense) "chi" else "thu"} - ${CategoryUiHelper.formatVnd(amountValue)}"
                },
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun QuickAddCategoryDialog(
    isExpenseDefault: Boolean,
    existingCategoryNames: List<String>,
    onAdd: (name: String, isExpense: Boolean, iconKey: String) -> Unit,
    onDismiss: () -> Unit
) {
    var nameText by remember { mutableStateOf("") }
    var isExpense by remember { mutableStateOf(isExpenseDefault) }
    var selectedIconKey by remember { mutableStateOf(if (isExpenseDefault) "Fastfood" else "Wallet") }
    var errorText by remember { mutableStateOf<String?>(null) }
    val previewVisual = CategoryUiHelper.getCategoryVisual(nameText, selectedIconKey)

    VcnLargeDialog(
        title = "Thêm danh mục nhanh",
        subtitle = "Chọn biểu tượng có sẵn • Hoặc vào Cá nhân để tải file ảnh riêng",
        icon = previewVisual.icon,
        iconBg = previewVisual.bgColor,
        iconTint = previewVisual.tintColor,
        heightFraction = 0.85f,
        onDismiss = onDismiss,
        footer = {
            VcnDialogActionRow(
                dismissLabel = "Hủy",
                confirmLabel = "Thêm danh mục",
                onDismiss = onDismiss,
                onConfirm = {
                    val trimmed = nameText.trim()
                    val duplicate = existingCategoryNames.any { it.equals(trimmed, ignoreCase = true) }
                    when {
                        trimmed.isBlank() -> errorText = "Tên danh mục không được để trống."
                        duplicate -> errorText = "Danh mục \"$trimmed\" đã tồn tại."
                        else -> onAdd(trimmed, isExpense, selectedIconKey)
                    }
                }
            )
        }
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = if (isExpense) VcnOrangeLight else VcnSoftGray,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.2.dp, if (isExpense) VcnOrange else VcnDividerGray),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { isExpense = true }
                ) {
                    Text(
                        text = "Chi tiêu",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isExpense) VcnOrange else VcnTextSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 11.dp)
                    )
                }
                Surface(
                    color = if (!isExpense) VcnGreenBg else VcnSoftGray,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.2.dp, if (!isExpense) VcnGreen else VcnDividerGray),
                    modifier = Modifier
                        .weight(1f)
                        .clickable {
                            isExpense = false
                            if (selectedIconKey == "Fastfood") selectedIconKey = "Wallet"
                        }
                ) {
                    Text(
                        text = "Thu nhập",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = if (!isExpense) VcnGreen else VcnTextSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 11.dp)
                    )
                }
            }

            OutlinedTextField(
                value = nameText,
                onValueChange = {
                    nameText = it
                    errorText = null
                },
                label = { Text("Tên danh mục (vd: Cà phê, Thể thao)") },
                singleLine = true,
                shape = VcnDialogFieldShape,
                colors = vcnOutlinedTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            if (!errorText.isNullOrBlank()) {
                Surface(
                    color = VcnRedBg,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errorText!!,
                        style = MaterialTheme.typography.labelSmall,
                        color = VcnRed,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            HorizontalDivider(color = VcnDividerGray, thickness = 0.8.dp)

            VcnIconPickerSection(
                title = "Chọn biểu tượng có sẵn",
                options = CategoryUiHelper.categoryIconCatalog,
                selectedKey = selectedIconKey,
                onSelect = { selectedIconKey = it }
            )
        }
    }
}

@Composable
private fun QuickTemplateManagerDialog(
    templates: List<QuickTemplate>,
    categories: List<String>,
    wallets: List<String>,
    defaultWallet: String,
    initialOpenAddForm: Boolean = false,
    onAdd: (title: String, amount: Double, category: String, wallet: String, iconName: String) -> Unit,
    onUpdate: (id: String, title: String, amount: Double, category: String, wallet: String, iconName: String) -> Unit,
    onDelete: (id: String) -> Unit,
    onDismiss: () -> Unit
) {
    var editingId by remember { mutableStateOf<String?>(null) }
    var showForm by remember(initialOpenAddForm) { mutableStateOf(initialOpenAddForm) }
    var tplTitle by remember { mutableStateOf("") }
    var tplAmount by remember { mutableStateOf("") }
    var tplCategory by remember { mutableStateOf(categories.firstOrNull() ?: "Ăn uống") }
    var tplWallet by remember { mutableStateOf(defaultWallet) }
    var tplIconKey by remember {
        mutableStateOf(CategoryUiHelper.defaultCategoryIconKey(categories.firstOrNull() ?: "Ăn uống"))
    }
    var catMenuExpanded by remember { mutableStateOf(false) }
    var walletMenuExpanded by remember { mutableStateOf(false) }

    fun openAddForm() {
        editingId = null
        tplTitle = ""
        tplAmount = ""
        val firstCat = categories.firstOrNull() ?: "Ăn uống"
        tplCategory = firstCat
        tplWallet = defaultWallet
        tplIconKey = CategoryUiHelper.defaultCategoryIconKey(firstCat)
        showForm = true
    }

    fun openEditForm(tpl: QuickTemplate) {
        editingId = tpl.id
        tplTitle = tpl.title ?: ""
        tplAmount = (tpl.amount?.toLong() ?: 0L).toString()
        val cat = tpl.categoryName ?: categories.firstOrNull() ?: "Ăn uống"
        tplCategory = cat
        tplWallet = tpl.walletName ?: defaultWallet
        tplIconKey = CategoryUiHelper.resolveCategoryIconKey(cat, tpl.iconName)
        showForm = true
    }

    val formVisual = CategoryUiHelper.getCategoryVisual(tplCategory, tplIconKey)

    VcnLargeDialog(
        title = when {
            !showForm -> "Quản lý mẫu thường dùng"
            editingId != null -> "Sửa mẫu thường dùng"
            else -> "Thêm mẫu thường dùng"
        },
        subtitle = if (!showForm) {
            "Chạm nhanh để điền giao dịch chỉ trong 1 giây"
        } else {
            "Thiết lập tên, số tiền, danh mục và chọn icon có sẵn"
        },
        icon = if (showForm) formVisual.icon else Icons.Default.BookmarkAdded,
        iconBitmap = if (showForm) formVisual.customBitmap else null,
        iconBg = if (showForm) formVisual.bgColor else PastelOrange,
        iconTint = if (showForm) formVisual.tintColor else VcnOrange,
        badgeText = if (!showForm) "${templates.size} mẫu" else null,
        heightFraction = 0.86f,
        onDismiss = onDismiss,
        footer = {
            if (showForm) {
                VcnDialogActionRow(
                    dismissLabel = if (initialOpenAddForm && editingId == null) "Hủy" else "Quay lại",
                    confirmLabel = if (editingId != null) "Lưu thay đổi" else "Thêm mẫu",
                    enabled = tplTitle.isNotBlank() && (tplAmount.toDoubleOrNull() ?: 0.0) > 0.0,
                    onDismiss = {
                        if (initialOpenAddForm && editingId == null) {
                            onDismiss()
                        } else {
                            showForm = false
                        }
                    },
                    onConfirm = {
                        val amt = tplAmount.toDoubleOrNull() ?: 0.0
                        if (tplTitle.isNotBlank() && amt > 0.0) {
                            val currentId = editingId
                            if (currentId != null) {
                                onUpdate(
                                    currentId,
                                    tplTitle.trim(),
                                    amt,
                                    tplCategory.ifBlank { "Ăn uống" },
                                    tplWallet.ifBlank { defaultWallet },
                                    tplIconKey
                                )
                            } else {
                                onAdd(
                                    tplTitle.trim(),
                                    amt,
                                    tplCategory.ifBlank { "Ăn uống" },
                                    tplWallet.ifBlank { defaultWallet },
                                    tplIconKey
                                )
                            }
                            if (initialOpenAddForm && currentId == null) {
                                onDismiss()
                            } else {
                                showForm = false
                            }
                        }
                    }
                )
            } else {
                Button(
                    onClick = { openAddForm() },
                    shape = VcnDialogButtonShape,
                    colors = ButtonDefaults.buttonColors(containerColor = VcnOrange, contentColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Thêm mẫu mới", fontWeight = FontWeight.Bold)
                }
            }
        }
    ) {
        if (!showForm) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (templates.isEmpty()) {
                    Surface(
                        color = VcnSoftGray,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, VcnDividerGray),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Chưa có mẫu ghi nhanh nào. Bấm \"Thêm mẫu mới\" bên dưới để tạo phím tắt ghi chi tiêu.",
                            style = MaterialTheme.typography.bodySmall,
                            color = VcnTextSecondary,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                } else {
                    templates.forEach { tpl ->
                        val visual = CategoryUiHelper.getCategoryVisual(tpl.categoryName, tpl.iconName)
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = VcnSoftGray,
                            border = BorderStroke(1.dp, VcnDividerGray),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { openEditForm(tpl) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    VcnVisualBadge(
                                        visual = visual,
                                        boxSize = 40.dp,
                                        iconSize = 20.dp,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = tpl.title ?: "Mẫu",
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = VcnTextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${CategoryUiHelper.formatVnd(tpl.amount)} • ${tpl.categoryName ?: "Khác"}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = VcnOrange,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Surface(
                                        color = VcnOrangeLight,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        IconButton(onClick = { openEditForm(tpl) }) {
                                            Icon(
                                                Icons.Default.Edit,
                                                contentDescription = "Sửa mẫu",
                                                tint = VcnOrange,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    Surface(
                                        color = VcnRedBg,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        IconButton(onClick = { tpl.id?.let(onDelete) }) {
                                            Icon(
                                                Icons.Default.Delete,
                                                contentDescription = "Xóa mẫu",
                                                tint = VcnRed,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = tplTitle,
                    onValueChange = { tplTitle = it },
                    label = { Text("Tên mẫu (vd: Trà sữa, Cơm trưa)") },
                    singleLine = true,
                    shape = VcnDialogFieldShape,
                    colors = vcnOutlinedTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = tplAmount,
                    onValueChange = { v -> tplAmount = v.filter { it.isDigit() }.take(10) },
                    label = { Text("Số tiền (VND)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = VcnDialogFieldShape,
                    colors = vcnOutlinedTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                VcnUsdInputHint()
                // Chọn danh mục
                Box(modifier = Modifier.fillMaxWidth()) {
                    Surface(
                        color = VcnSoftGray,
                        shape = VcnDialogFieldShape,
                        border = BorderStroke(1.dp, VcnDividerGray),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { catMenuExpanded = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Danh mục", style = MaterialTheme.typography.labelSmall, color = VcnTextSecondary)
                                Text(tplCategory, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = VcnTextPrimary)
                            }
                            Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = VcnTextSecondary, modifier = Modifier.size(20.dp))
                        }
                    }
                    DropdownMenu(
                        expanded = catMenuExpanded,
                        onDismissRequest = { catMenuExpanded = false },
                        containerColor = VcnCardSurface,
                        shape = VcnDropdownShape,
                        tonalElevation = 0.dp
                    ) {
                        categories.ifEmpty { listOf("Ăn uống", "Di chuyển", "Mua sắm", "Hóa đơn", "Khác") }
                            .forEach { cat ->
                                val itemVisual = CategoryUiHelper.getCategoryVisual(cat)
                                DropdownMenuItem(
                                    leadingIcon = {
                                        VcnVisualBadge(
                                            visual = itemVisual,
                                            boxSize = 26.dp,
                                            iconSize = 14.dp
                                        )
                                    },
                                    text = { Text(cat, color = VcnTextPrimary) },
                                    onClick = {
                                        tplCategory = cat
                                        catMenuExpanded = false
                                    }
                                )
                            }
                    }
                }
                // Chọn ví
                Box(modifier = Modifier.fillMaxWidth()) {
                    Surface(
                        color = VcnSoftGray,
                        shape = VcnDialogFieldShape,
                        border = BorderStroke(1.dp, VcnDividerGray),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { walletMenuExpanded = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Ví mặc định", style = MaterialTheme.typography.labelSmall, color = VcnTextSecondary)
                                Text(tplWallet, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = VcnTextPrimary)
                            }
                            Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = VcnTextSecondary, modifier = Modifier.size(20.dp))
                        }
                    }
                    DropdownMenu(
                        expanded = walletMenuExpanded,
                        onDismissRequest = { walletMenuExpanded = false },
                        containerColor = VcnCardSurface,
                        shape = VcnDropdownShape,
                        tonalElevation = 0.dp
                    ) {
                        wallets.ifEmpty { listOf("Ví MoMo", "Tiền mặt") }
                            .forEach { wallet ->
                                DropdownMenuItem(
                                    text = { Text(wallet, color = VcnTextPrimary) },
                                    onClick = {
                                        tplWallet = wallet
                                        walletMenuExpanded = false
                                    }
                                )
                            }
                    }
                }

                HorizontalDivider(color = VcnDividerGray, thickness = 0.8.dp)

                // Kho biểu tượng có sẵn cho Mẫu thường dùng
                VcnIconPickerSection(
                    title = "Chọn biểu tượng có sẵn",
                    options = CategoryUiHelper.categoryIconCatalog,
                    selectedKey = tplIconKey,
                    onSelect = { tplIconKey = it }
                )
            }
        }
    }
}

@Composable
private fun SummaryCheckRow(label: String, value: String, valueColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = VcnTextSecondary)
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = valueColor)
    }
}

private fun localMillisToUtcMidnight(localMillis: Long): Long {
    val local = Calendar.getInstance().apply { timeInMillis = localMillis }
    return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear()
        set(local.get(Calendar.YEAR), local.get(Calendar.MONTH), local.get(Calendar.DAY_OF_MONTH))
    }.timeInMillis
}
