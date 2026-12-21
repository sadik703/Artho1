package com.example.presentation.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.localization.LocalArthoStrings
import com.example.core.localization.formatDateHeader
import com.example.core.localization.formatFullDate
import com.example.core.localization.formatMoneyMinor
import com.example.core.localization.formatTimeShort
import com.example.core.localization.resolveCategoryLabel
import com.example.data.local.TransactionEntity
import com.example.domain.model.TransactionType
import com.example.presentation.ArthoUiState
import com.example.presentation.components.EmptyStateCard
import com.example.presentation.components.MonthSelectorBar
import com.example.presentation.components.TransactionRowCard
import com.example.ui.theme.LocalArthoColors
import java.util.Calendar
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionsScreen(
    uiState: ArthoUiState,
    initialCategoryFilterId: String?,
    onClearInitialCategoryFilter: () -> Unit,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit,
    onDeleteTransaction: (String) -> Unit,
    onQuickAdd: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalArthoStrings.current
    val semantic = LocalArthoColors.current
    val language = uiState.preferences.language
    val currencyMode = uiState.preferences.currencyDisplayMode

    var searchQuery by remember { mutableStateOf("") }
    var typeFilter by remember { mutableStateOf<TransactionType?>(null) }
    var selectedCategoryId by remember(initialCategoryFilterId) {
        mutableStateOf(initialCategoryFilterId)
    }
    var selectedDateMillis by remember { mutableStateOf<Long?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var inspectingTx by remember { mutableStateOf<TransactionEntity?>(null) }
    var confirmDeleteId by remember { mutableStateOf<String?>(null) }

    // When a specific date is picked, search across all transactions (even other months)
    val baseTransactions = remember(uiState.allTransactions, uiState.monthTransactions, selectedDateMillis) {
        val targetDay = selectedDateMillis
        if (targetDay == null) {
            uiState.monthTransactions
        } else {
            uiState.allTransactions.filter { isSameLocalDay(it.transactionDateMillis, targetDay) }
        }
    }

    val filtered = remember(
        baseTransactions,
        uiState.categoriesById,
        searchQuery,
        typeFilter,
        selectedCategoryId,
        strings
    ) {
        baseTransactions.filter { tx ->
            val matchesType = typeFilter == null || tx.type == typeFilter?.name
            val matchesCat = selectedCategoryId == null || tx.categoryId == selectedCategoryId
            val q = searchQuery.trim().lowercase()
            val matchesQuery = if (q.isEmpty()) {
                true
            } else {
                val catLabel = resolveCategoryLabel(uiState.categoriesById[tx.categoryId], strings).lowercase()
                tx.note.lowercase().contains(q) || catLabel.contains(q)
            }
            matchesType && matchesCat && matchesQuery
        }
    }

    val dailyIncomeMinor = remember(filtered, selectedDateMillis) {
        if (selectedDateMillis == null) 0L
        else filtered.filter { it.type == TransactionType.INCOME.name }.sumOf { it.amountMinor }
    }
    val dailyExpenseMinor = remember(filtered, selectedDateMillis) {
        if (selectedDateMillis == null) 0L
        else filtered.filter { it.type == TransactionType.EXPENSE.name }.sumOf { it.amountMinor }
    }

    val groupedByDate = remember(filtered, language, strings) {
        filtered.groupBy { tx ->
            formatDateHeader(tx.transactionDateMillis, strings, language)
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Text(
                    text = strings.navTransactions,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.Bold
                )
            }

            item {
                MonthSelectorBar(
                    year = uiState.selectedYear,
                    monthZeroBased = uiState.selectedMonthZeroBased,
                    language = language,
                    onPrevMonth = {
                        selectedDateMillis = null
                        onPrevMonth()
                    },
                    onNextMonth = {
                        selectedDateMillis = null
                        onNextMonth()
                    }
                )
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tx_search_input"),
                    placeholder = { Text(strings.searchTransactionsHint) },
                    leadingIcon = {
                        Icon(imageVector = Icons.Rounded.Search, contentDescription = null)
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(imageVector = Icons.Rounded.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp)
                )
            }

            // Type & Category Filter Chips
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val activeDate = selectedDateMillis
                        FilterChip(
                            selected = activeDate != null,
                            onClick = { showDatePicker = true },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.CalendarMonth,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = {
                                Text(
                                    if (activeDate != null) formatFullDate(activeDate, language)
                                    else strings.filterByDate
                                )
                            },
                            modifier = Modifier.testTag("tx_filter_date")
                        )
                        FilterChip(
                            selected = typeFilter == null,
                            onClick = { typeFilter = null },
                            label = { Text(strings.filterAll) },
                            modifier = Modifier.testTag("tx_filter_all")
                        )
                        FilterChip(
                            selected = typeFilter == TransactionType.EXPENSE,
                            onClick = {
                                typeFilter = if (typeFilter == TransactionType.EXPENSE) null else TransactionType.EXPENSE
                            },
                            label = { Text(strings.filterExpense) },
                            modifier = Modifier.testTag("tx_filter_expense")
                        )
                        FilterChip(
                            selected = typeFilter == TransactionType.INCOME,
                            onClick = {
                                typeFilter = if (typeFilter == TransactionType.INCOME) null else TransactionType.INCOME
                            },
                            label = { Text(strings.filterIncome) },
                            modifier = Modifier.testTag("tx_filter_income")
                        )
                    }

                    val activeCategories = remember(baseTransactions, uiState.categoriesById) {
                        baseTransactions.mapNotNull { uiState.categoriesById[it.categoryId] }.distinctBy { it.id }
                    }
                    if (activeCategories.isNotEmpty()) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = selectedCategoryId == null,
                                onClick = {
                                    selectedCategoryId = null
                                    onClearInitialCategoryFilter()
                                },
                                label = { Text(strings.allCategories) }
                            )
                            activeCategories.forEach { cat ->
                                FilterChip(
                                    selected = selectedCategoryId == cat.id,
                                    onClick = {
                                        selectedCategoryId = if (selectedCategoryId == cat.id) null else cat.id
                                    },
                                    label = { Text(resolveCategoryLabel(cat, strings)) }
                                )
                            }
                        }
                    }
                }
            }

            // Daily summary card when filtered to a specific date
            val activeDateForSummary = selectedDateMillis
            if (activeDateForSummary != null) {
                item(key = "daily_summary_card") {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tx_daily_summary_card"),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = formatFullDate(activeDateForSummary, language),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                TextButton(
                                    onClick = { selectedDateMillis = null },
                                    modifier = Modifier.testTag("tx_clear_date_btn")
                                ) {
                                    Text(strings.clearDateFilter)
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        text = strings.incomeLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = formatMoneyMinor(dailyIncomeMinor, currencyMode, signedType = TransactionType.INCOME),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = semantic.incomeText,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = strings.expenseLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = formatMoneyMinor(dailyExpenseMinor, currencyMode, signedType = TransactionType.EXPENSE),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = semantic.expenseText,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = strings.netCashFlow,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    val net = dailyIncomeMinor - dailyExpenseMinor
                                    Text(
                                        text = formatMoneyMinor(net, currencyMode, explicitPlusMinus = true),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (net >= 0) semantic.incomeText else semantic.expenseText,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    val emptyTitle = when {
                        selectedDateMillis != null -> strings.noTransactionsOnDate
                        uiState.monthTransactions.isEmpty() -> strings.noTransactionsYet
                        else -> strings.noMatchingTransactions
                    }
                    EmptyStateCard(
                        icon = Icons.Rounded.ReceiptLong,
                        title = emptyTitle,
                        tip = strings.noTransactionsTip,
                        actionLabel = if (selectedDateMillis != null) strings.clearDateFilter else if (uiState.monthTransactions.isEmpty()) strings.addFirstTransaction else null,
                        onActionClick = if (selectedDateMillis != null) { { selectedDateMillis = null } } else if (uiState.monthTransactions.isEmpty()) onQuickAdd else null
                    )
                }
            } else {
                groupedByDate.forEach { (dateHeader, list) ->
                    val headerDateMillis = list.firstOrNull()?.transactionDateMillis
                    item(key = "header_$dateHeader") {
                        Text(
                            text = dateHeader,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = headerDateMillis != null && selectedDateMillis == null) {
                                    headerDateMillis?.let { selectedDateMillis = it }
                                }
                                .padding(top = 8.dp, bottom = 2.dp)
                        )
                    }
                    items(list, key = { it.id }) { tx ->
                        TransactionRowCard(
                            transaction = tx,
                            category = uiState.categoriesById[tx.categoryId],
                            currencyMode = currencyMode,
                            language = language,
                            onClick = { inspectingTx = tx }
                        )
                    }
                }
            }
        }
    }

    // Transaction Details Bottom Sheet
    val currentInspect = inspectingTx
    if (currentInspect != null) {
        val cat = uiState.categoriesById[currentInspect.categoryId]
        val txType = TransactionType.fromRaw(currentInspect.type)
        val amountColor = if (txType == TransactionType.INCOME) semantic.incomeText else semantic.expenseText

        val detailSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { inspectingTx = null },
            sheetState = detailSheetState,
            contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
            modifier = Modifier.statusBarsPadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                Text(
                    text = strings.transactionDetails,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = formatMoneyMinor(currentInspect.amountMinor, currencyMode, signedType = txType),
                    style = MaterialTheme.typography.headlineMedium,
                    color = amountColor,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(12.dp))

                DetailRow(label = strings.categoryLabel, value = resolveCategoryLabel(cat, strings))
                Spacer(modifier = Modifier.height(8.dp))
                DetailRow(
                    label = strings.dateLabel,
                    value = "${formatFullDate(currentInspect.transactionDateMillis, language)} • ${formatTimeShort(currentInspect.transactionDateMillis)}"
                )
                if (currentInspect.note.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    DetailRow(label = strings.noteOptionalLabel, value = currentInspect.note)
                }

                Spacer(modifier = Modifier.height(22.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            confirmDeleteId = currentInspect.id
                            inspectingTx = null
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tx_detail_delete_btn"),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        )
                    ) {
                        Icon(Icons.Rounded.Delete, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(strings.delete)
                    }
                    Button(
                        onClick = {
                            inspectingTx = null
                            onEditTransaction(currentInspect)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tx_detail_edit_btn")
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(strings.editTransaction)
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }

    val deleteTarget = confirmDeleteId
    if (deleteTarget != null) {
        AlertDialog(
            onDismissRequest = { confirmDeleteId = null },
            title = { Text(strings.confirmDeleteTitle) },
            text = { Text(strings.confirmDeleteTransactionMsg) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteTransaction(deleteTarget)
                        confirmDeleteId = null
                    }
                ) {
                    Text(strings.delete, color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteId = null }) {
                    Text(strings.cancel)
                }
            }
        )
    }
    if (showDatePicker) {
        val initialUtcMillis = remember(selectedDateMillis) {
            selectedDateMillis?.let { localMillisToUtcDate(it) }
        }
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialUtcMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { utcMillis ->
                            selectedDateMillis = utcDateToLocalDayStart(utcMillis)
                        }
                        showDatePicker = false
                    },
                    modifier = Modifier.testTag("tx_date_picker_confirm_btn")
                ) {
                    Text(strings.save)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(strings.cancel)
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

private fun isSameLocalDay(millisA: Long, millisB: Long): Boolean {
    val a = Calendar.getInstance().apply { timeInMillis = millisA }
    val b = Calendar.getInstance().apply { timeInMillis = millisB }
    return a.get(Calendar.YEAR) == b.get(Calendar.YEAR) &&
        a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)
}

private fun utcDateToLocalDayStart(utcMillis: Long): Long {
    val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        timeInMillis = utcMillis
    }
    return Calendar.getInstance().apply {
        set(Calendar.YEAR, utc.get(Calendar.YEAR))
        set(Calendar.MONTH, utc.get(Calendar.MONTH))
        set(Calendar.DAY_OF_MONTH, utc.get(Calendar.DAY_OF_MONTH))
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}

private fun localMillisToUtcDate(localMillis: Long): Long {
    val local = Calendar.getInstance().apply {
        timeInMillis = localMillis
    }
    return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        set(Calendar.YEAR, local.get(Calendar.YEAR))
        set(Calendar.MONTH, local.get(Calendar.MONTH))
        set(Calendar.DAY_OF_MONTH, local.get(Calendar.DAY_OF_MONTH))
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Medium
        )
    }
}
