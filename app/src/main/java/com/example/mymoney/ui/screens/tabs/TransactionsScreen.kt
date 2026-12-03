package com.example.mymoney.ui.screens.tabs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.mymoney.data.model.TransactionItem
import com.example.mymoney.ui.components.CategoryUiHelper
import com.example.mymoney.util.DateTimeUtils
import com.example.mymoney.ui.components.ListSkeleton
import com.example.mymoney.ui.components.VcnDialogButtonShape
import com.example.mymoney.ui.components.VcnDialogShape
import com.example.mymoney.ui.components.VcnTransactionDetailDialog
import com.example.mymoney.ui.components.VcnVisualBadge
import com.example.mymoney.ui.components.vcnDatePickerColors
import com.example.mymoney.ui.components.vcnDialogTapSound
import com.example.mymoney.ui.theme.*
import com.example.mymoney.ui.viewmodel.FinanceViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionsScreen(
    financeViewModel: FinanceViewModel
) {
    if (financeViewModel.isLoading) {
        ListSkeleton()
        return
    }

    var selectedTransaction by remember { mutableStateOf<TransactionItem?>(null) }
    var showAdvancedFilterSheet by remember { mutableStateOf(false) }
    var showDateRangePicker by remember { mutableStateOf(false) }

    // Dialog chi tiết giao dịch (có Sửa & Xóa)
    if (selectedTransaction != null) {
        val item = selectedTransaction!!
        VcnTransactionDetailDialog(
            item = item,
            onEdit = {
                selectedTransaction = null
                financeViewModel.openEditTransaction(item)
            },
            onDelete = {
                financeViewModel.deleteTransaction(item.id)
                selectedTransaction = null
            },
            onDismiss = { selectedTransaction = null }
        )
    }

    // BottomSheet Bộ lọc nâng cao (Thu/Chi, Ví, Sắp xếp)
    if (showAdvancedFilterSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var draftType by remember { mutableStateOf(financeViewModel.selectedTypeFilter) }
        var draftWallet by remember { mutableStateOf(financeViewModel.selectedWalletFilter) }
        var draftSort by remember { mutableStateOf(financeViewModel.sortOrder) }
        val walletOptions = listOf("Tất cả") + financeViewModel.wallets.mapNotNull { it.name }.distinct()

        ModalBottomSheet(
            onDismissRequest = { showAdvancedFilterSheet = false },
            sheetState = sheetState,
            containerColor = VcnCardSurface,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            dragHandle = {
                BottomSheetDefaults.DragHandle(color = VcnDividerGray)
            }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .vcnDialogTapSound()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Bộ lọc nâng cao",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = VcnTextPrimary
                    )
                    TextButton(
                        onClick = {
                            financeViewModel.resetAdvancedFilters()
                            showAdvancedFilterSheet = false
                        }
                    ) {
                        Text("Đặt lại tất cả", color = VcnRed, fontWeight = FontWeight.SemiBold)
                    }
                }

                // 1. Loại giao dịch
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Loại giao dịch",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = VcnTextPrimary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("Tất cả", "Chi tiêu", "Thu nhập").forEach { typeOption ->
                            val isSelected = draftType == typeOption
                            Surface(
                                color = if (isSelected) VcnOrange else VcnSoftGray,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { draftType = typeOption }
                            ) {
                                Text(
                                    text = typeOption,
                                    color = if (isSelected) Color.White else VcnTextPrimary,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 10.dp)
                                )
                            }
                        }
                    }
                }

                // 2. Ví / Tài khoản
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Ví / Tài khoản",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = VcnTextPrimary
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(walletOptions) { walletName ->
                            val isSelected = draftWallet == walletName
                            Surface(
                                color = if (isSelected) VcnOrangeLight else VcnSoftGray,
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (isSelected) VcnOrange else Color.Transparent
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.clickable { draftWallet = walletName }
                            ) {
                                Text(
                                    text = walletName,
                                    color = if (isSelected) VcnOrange else VcnTextPrimary,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }

                // 3. Sắp xếp
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Sắp xếp theo",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = VcnTextPrimary
                    )
                    listOf("Mới nhất", "Số tiền giảm dần", "Số tiền tăng dần").forEach { sortOption ->
                        val isSelected = draftSort == sortOption
                        Surface(
                            color = if (isSelected) VcnOrangeLight else VcnSoftGray,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (isSelected) VcnOrange else Color.Transparent
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { draftSort = sortOption }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = sortOption,
                                    color = if (isSelected) VcnOrange else VcnTextPrimary,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                                RadioButton(
                                    selected = isSelected,
                                    onClick = { draftSort = sortOption },
                                    colors = RadioButtonDefaults.colors(selectedColor = VcnOrange),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                // Action buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { showAdvancedFilterSheet = false },
                        border = BorderStroke(1.dp, VcnDividerGray),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                    ) {
                        Text("Hủy", color = VcnTextPrimary, fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = {
                            financeViewModel.updateAdvancedFilters(
                                type = draftType,
                                wallet = draftWallet,
                                sort = draftSort
                            )
                            showAdvancedFilterSheet = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = VcnOrange, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                    ) {
                        Text("Áp dụng", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    // Material3 DateRangePicker cho chip "Tùy chỉnh"
    if (showDateRangePicker) {
        val dateRangeState = rememberDateRangePickerState(
            initialSelectedStartDateMillis = financeViewModel.customStartMillis,
            initialSelectedEndDateMillis = financeViewModel.customEndMillis
        )
        val pickerColors = vcnDatePickerColors()
        DatePickerDialog(
            onDismissRequest = { showDateRangePicker = false },
            shape = VcnDialogShape,
            tonalElevation = 0.dp,
            colors = pickerColors,
            confirmButton = {
                Button(
                    enabled = dateRangeState.selectedStartDateMillis != null,
                    shape = VcnDialogButtonShape,
                    colors = ButtonDefaults.buttonColors(containerColor = VcnOrange, contentColor = Color.White),
                    onClick = {
                        val start = dateRangeState.selectedStartDateMillis
                        val end = dateRangeState.selectedEndDateMillis ?: start
                        if (start != null && end != null) {
                            financeViewModel.updateCustomDateRange(start, end)
                        }
                        showDateRangePicker = false
                    }
                ) {
                    Text("Áp dụng", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDateRangePicker = false },
                    colors = ButtonDefaults.textButtonColors(contentColor = VcnTextSecondary)
                ) {
                    Text("Hủy", fontWeight = FontWeight.SemiBold)
                }
            }
        ) {
            DateRangePicker(
                state = dateRangeState,
                colors = pickerColors,
                title = {
                    Text(
                        text = "Chọn khoảng ngày",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = VcnTextPrimary,
                        modifier = Modifier.padding(start = 24.dp, top = 16.dp)
                    )
                },
                showModeToggle = false,
                modifier = Modifier.heightIn(max = 420.dp)
            )
        }
    }

    val searchText = financeViewModel.searchQuery
    val selectedPeriod = financeViewModel.selectedPeriod
    val selectedCategory = financeViewModel.selectedCategoryFilter

    val hasActiveAdvancedFilters = financeViewModel.selectedTypeFilter != "Tất cả" ||
        financeViewModel.selectedWalletFilter != "Tất cả" ||
        financeViewModel.sortOrder != "Mới nhất"

    val customRangeLabel = remember(financeViewModel.customStartMillis, financeViewModel.customEndMillis) {
        val start = financeViewModel.customStartMillis
        val end = financeViewModel.customEndMillis ?: start
        if (start != null && end != null) {
            val localStart = DateTimeUtils.utcDateMillisToLocalStartOfDay(start)
            val localEnd = DateTimeUtils.utcDateMillisToLocalStartOfDay(end)
            val calStart = java.util.Calendar.getInstance().apply { timeInMillis = localStart }
            val calEnd = java.util.Calendar.getInstance().apply { timeInMillis = localEnd }
            val currentYear = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
            val sameYear = calStart.get(java.util.Calendar.YEAR) == calEnd.get(java.util.Calendar.YEAR)
            val sameDay = sameYear && calStart.get(java.util.Calendar.DAY_OF_YEAR) == calEnd.get(java.util.Calendar.DAY_OF_YEAR)
            val pattern = if (sameYear && calStart.get(java.util.Calendar.YEAR) == currentYear) "dd/MM" else "dd/MM/yy"
            val fmt = SimpleDateFormat(pattern, Locale.getDefault())
            if (sameDay) {
                "Tùy chỉnh (${fmt.format(Date(localStart))})"
            } else {
                "Tùy chỉnh (${fmt.format(Date(localStart))} - ${fmt.format(Date(localEnd))})"
            }
        } else {
            "Tùy chỉnh"
        }
    }

    val categoryOptions = listOf("Tất cả") + financeViewModel.categories.mapNotNull { it.name }.distinct()

    val filteredList = financeViewModel.getFilteredTransactions()
    val totalExpense = filteredList.filter { it.isExpense == true }.sumOf { it.amount ?: 0.0 }
    val totalIncome = filteredList.filter { it.isExpense == false }.sumOf { it.amount ?: 0.0 }
    val netBalance = totalIncome - totalExpense

    val groupedTransactions = if (financeViewModel.sortOrder == "Mới nhất") {
        filteredList.groupBy { tx ->
            val ts = tx.timestamp ?: 0L
            if (ts > 0L) DateTimeUtils.formatDateGroup(ts) else (tx.dateGroup ?: "Khác")
        }
    } else if (filteredList.isNotEmpty()) {
        mapOf("${financeViewModel.sortOrder} (${filteredList.size} giao dịch)" to filteredList)
    } else {
        emptyMap()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(VcnSoftGray)
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 14.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Giao dịch",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = VcnTextPrimary
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (hasActiveAdvancedFilters) VcnOrangeLight else VcnCardSurface,
                    border = if (hasActiveAdvancedFilters) BorderStroke(1.dp, VcnOrange) else null,
                    shadowElevation = 1.dp
                ) {
                    Box {
                        IconButton(
                            onClick = { showAdvancedFilterSheet = true },
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = "Bộ lọc nâng cao",
                                tint = if (hasActiveAdvancedFilters) VcnOrange else VcnTextPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        if (hasActiveAdvancedFilters) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .align(Alignment.TopEnd)
                                    .offset(x = (-5).dp, y = 5.dp)
                                    .background(VcnOrange, CircleShape)
                            )
                        }
                    }
                }
            }
        }

        // Thanh tìm kiếm
        item {
            OutlinedTextField(
                value = searchText,
                onValueChange = { financeViewModel.updateSearchQuery(it) },
                placeholder = { Text("Tìm kiếm giao dịch...", color = VcnTextSecondary) },
                leadingIcon = {
                    Icon(Icons.Default.Search, contentDescription = null, tint = VcnTextSecondary)
                },
                trailingIcon = {
                    if (searchText.isNotBlank()) {
                        IconButton(onClick = { financeViewModel.updateSearchQuery("") }) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "Xóa tìm kiếm",
                                tint = VcnTextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = VcnCardSurface,
                    unfocusedContainerColor = VcnCardSurface,
                    focusedBorderColor = VcnOrange,
                    unfocusedBorderColor = VcnDividerGray
                ),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(14.dp)
            )
        }

        // Period Chips
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("Tháng này", "Tháng trước", "Tất cả", "Tùy chỉnh")) { period ->
                    val isSelected = selectedPeriod == period
                    val displayLabel = if (period == "Tùy chỉnh" && isSelected) customRangeLabel else period
                    Surface(
                        color = if (isSelected) VcnOrange else VcnCardSurface,
                        shape = RoundedCornerShape(20.dp),
                        shadowElevation = if (isSelected) 0.dp else 1.dp,
                        modifier = Modifier.clickable {
                            if (period == "Tùy chỉnh") {
                                showDateRangePicker = true
                            } else {
                                financeViewModel.updateSelectedPeriod(period)
                            }
                        }
                    ) {
                        Text(
                            text = displayLabel,
                            color = if (isSelected) Color.White else VcnTextPrimary,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        // Category Filter Chips
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(categoryOptions) { cat ->
                    val isSelected = selectedCategory == cat
                    Surface(
                        color = if (isSelected) VcnOrangeLight else VcnCardSurface,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.clickable { financeViewModel.updateSelectedCategoryFilter(cat) }
                    ) {
                        Text(
                            text = cat,
                            color = if (isSelected) VcnOrange else VcnTextSecondary,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // Thanh hiển thị bộ lọc nâng cao đang bật (nếu có)
        if (hasActiveAdvancedFilters) {
            item {
                val activeParts = buildList {
                    if (financeViewModel.selectedTypeFilter != "Tất cả") add(financeViewModel.selectedTypeFilter)
                    if (financeViewModel.selectedWalletFilter != "Tất cả") add(financeViewModel.selectedWalletFilter)
                    if (financeViewModel.sortOrder != "Mới nhất") add(financeViewModel.sortOrder)
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = VcnOrangeLight,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Đang lọc: ${activeParts.joinToString(" • ")}",
                            style = MaterialTheme.typography.labelSmall,
                            color = VcnOrange,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Xóa lọc",
                            style = MaterialTheme.typography.labelSmall,
                            color = VcnRed,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.clickable { financeViewModel.resetOnlyAdvancedFilters() }
                        )
                    }
                }
            }
        }

        // Summary Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = VcnCardSurface),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Tổng chi", style = MaterialTheme.typography.labelSmall, color = VcnTextSecondary)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "-${CategoryUiHelper.formatVnd(totalExpense)}",
                                color = VcnRed,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Tổng thu", style = MaterialTheme.typography.labelSmall, color = VcnTextSecondary)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "+${CategoryUiHelper.formatVnd(totalIncome)}",
                                color = VcnGreen,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = VcnDividerGray, thickness = 0.8.dp)
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Số dư kỳ lọc", style = MaterialTheme.typography.labelSmall, color = VcnTextSecondary)
                        Text(
                            text = "${if (netBalance >= 0) "+" else "-"}${CategoryUiHelper.formatVnd(kotlin.math.abs(netBalance))}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (netBalance >= 0) VcnTextPrimary else VcnRed
                        )
                    }
                }
            }
        }

        if (groupedTransactions.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = VcnCardSurface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Không tìm thấy giao dịch phù hợp.", color = VcnTextSecondary)
                    }
                }
            }
        } else {
            groupedTransactions.forEach { (groupLabel, groupItems) ->
                val groupNet = groupItems.sumOf {
                    val amt = it.amount ?: 0.0
                    if (it.isExpense == true) -amt else amt
                }
                item(key = "header_$groupLabel") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = groupLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = VcnTextSecondary
                        )
                        Text(
                            text = "${if (groupNet >= 0) "+" else "-"}${CategoryUiHelper.formatVnd(kotlin.math.abs(groupNet))}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (groupNet >= 0) VcnGreen else VcnTextSecondary
                        )
                    }
                }

                itemsIndexed(
                    items = groupItems,
                    key = { index, item -> "${groupLabel}_${item.id ?: index}" }
                ) { index, item ->
                    val isExp = item.isExpense ?: true
                    val visual = CategoryUiHelper.getCategoryVisual(item.categoryName)
                    val isFirst = index == 0
                    val isLast = index == groupItems.lastIndex
                    val itemShape = when {
                        isFirst && isLast -> RoundedCornerShape(16.dp)
                        isFirst -> RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
                        isLast -> RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp)
                        else -> RoundedCornerShape(0.dp)
                    }
                    val ts = item.timestamp ?: 0L
                    val timeDetail = if (financeViewModel.sortOrder != "Mới nhất" && ts > 0L) {
                        "${DateTimeUtils.formatDisplayDate(ts)} • ${item.time ?: ""}"
                    } else {
                        item.time ?: ""
                    }

                    Surface(
                        color = VcnCardSurface,
                        shape = itemShape,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedTransaction = item }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    VcnVisualBadge(
                                        visual = visual,
                                        boxSize = 40.dp,
                                        iconSize = 20.dp
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = item.title ?: "Giao dịch",
                                            fontWeight = FontWeight.SemiBold,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = VcnTextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${item.categoryName ?: "Khác"} • $timeDetail",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = VcnTextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "${if (isExp) "-" else "+"}${CategoryUiHelper.formatVnd(item.amount)}",
                                        fontWeight = FontWeight.Bold,
                                        color = if (isExp) VcnTextPrimary else VcnGreen,
                                        maxLines = 1,
                                        softWrap = false,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Text(
                                        text = item.walletName ?: "Ví MoMo",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = VcnTextSecondary,
                                        maxLines = 1
                                    )
                                }
                            }

                            if (!isLast) {
                                HorizontalDivider(
                                    color = VcnDividerGray,
                                    thickness = 0.8.dp,
                                    modifier = Modifier.padding(horizontal = 14.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
