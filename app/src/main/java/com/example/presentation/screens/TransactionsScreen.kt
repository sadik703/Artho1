package com.example.presentation.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.localization.LocalArthoStrings
import com.example.core.localization.formatDateHeader
import com.example.core.localization.formatFullDate
import com.example.core.localization.formatMoneyMinor
import com.example.core.localization.formatMonthYear
import com.example.core.localization.resolveCategoryLabel
import com.example.data.local.TransactionEntity
import com.example.domain.model.TransactionType
import com.example.presentation.ArthoUiState
import com.example.presentation.components.EmptyStateCard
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
    onTransactionClick: (TransactionEntity) -> Unit,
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
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Bold title + compact month switcher
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = strings.navTransactions,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    selectedDateMillis = null
                                    onPrevMonth()
                                },
                                modifier = Modifier.testTag("tx_prev_month_btn")
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                    contentDescription = "Previous month",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = formatMonthYear(uiState.selectedYear, uiState.selectedMonthZeroBased, language),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            IconButton(
                                onClick = {
                                    selectedDateMillis = null
                                    onNextMonth()
                                },
                                modifier = Modifier.testTag("tx_next_month_btn")
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = "Next month",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Pure white pill search bar matching Transactions_3307a241.png
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tx_search_input"),
                    placeholder = {
                        Text(
                            text = strings.searchTransactionsHint,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(imageVector = Icons.Rounded.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(999.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = Color.Transparent
                    )
                )
            }

            // Single clean horizontal pill filter bar (All, Expenses, Income, Pick date, Categories)
            item {
                val chipColors = FilterChipDefaults.filterChipColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    labelColor = MaterialTheme.colorScheme.onSurface,
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                )
                val activeCategories = remember(baseTransactions, uiState.categoriesById) {
                    baseTransactions.mapNotNull { uiState.categoriesById[it.categoryId] }.distinctBy { it.id }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = typeFilter == null && selectedCategoryId == null && selectedDateMillis == null,
                        onClick = {
                            typeFilter = null
                            selectedCategoryId = null
                            selectedDateMillis = null
                            onClearInitialCategoryFilter()
                        },
                        label = { Text(strings.filterAll) },
                        shape = RoundedCornerShape(999.dp),
                        border = null,
                        colors = chipColors,
                        modifier = Modifier.testTag("tx_filter_all")
                    )
                    FilterChip(
                        selected = typeFilter == TransactionType.EXPENSE,
                        onClick = {
                            typeFilter = if (typeFilter == TransactionType.EXPENSE) null else TransactionType.EXPENSE
                        },
                        label = { Text(strings.filterExpense) },
                        shape = RoundedCornerShape(999.dp),
                        border = null,
                        colors = chipColors,
                        modifier = Modifier.testTag("tx_filter_expense")
                    )
                    FilterChip(
                        selected = typeFilter == TransactionType.INCOME,
                        onClick = {
                            typeFilter = if (typeFilter == TransactionType.INCOME) null else TransactionType.INCOME
                        },
                        label = { Text(strings.filterIncome) },
                        shape = RoundedCornerShape(999.dp),
                        border = null,
                        colors = chipColors,
                        modifier = Modifier.testTag("tx_filter_income")
                    )
                    FilterChip(
                        selected = selectedDateMillis != null,
                        onClick = { showDatePicker = true },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.CalendarMonth,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = {
                            val activeDate = selectedDateMillis
                            Text(
                                if (activeDate != null) formatFullDate(activeDate, language)
                                else strings.filterByDate
                            )
                        },
                        shape = RoundedCornerShape(999.dp),
                        border = null,
                        colors = chipColors,
                        modifier = Modifier.testTag("tx_filter_date")
                    )
                    activeCategories.forEach { cat ->
                        FilterChip(
                            selected = selectedCategoryId == cat.id,
                            onClick = {
                                selectedCategoryId = if (selectedCategoryId == cat.id) null else cat.id
                            },
                            label = { Text(resolveCategoryLabel(cat, strings)) },
                            shape = RoundedCornerShape(999.dp),
                            border = null,
                            colors = chipColors
                        )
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
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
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
                                        color = MaterialTheme.colorScheme.primary,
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
                                        color = MaterialTheme.colorScheme.onSurface,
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
                                        color = if (net >= 0) MaterialTheme.colorScheme.primary else semantic.expenseText,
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
                        actionLabel = if (selectedDateMillis != null) {
                            strings.clearDateFilter
                        } else if (uiState.monthTransactions.isEmpty()) {
                            strings.addFirstTransaction
                        } else null,
                        onActionClick = if (selectedDateMillis != null) {
                            { selectedDateMillis = null }
                        } else if (uiState.monthTransactions.isEmpty()) {
                            onQuickAdd
                        } else null
                    )
                }
            } else {
                groupedByDate.forEach { (dateHeader, list) ->
                    val headerDateMillis = list.firstOrNull()?.transactionDateMillis
                    item(key = "header_$dateHeader") {
                        Text(
                            text = dateHeader,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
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
                            onClick = { onTransactionClick(tx) },
                            showCategoryLetter = true,
                            showTime = true
                        )
                    }
                }
            }
        }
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
                ) { Text(strings.save) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text(strings.cancel) }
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
    val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = utcMillis }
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
    val local = Calendar.getInstance().apply { timeInMillis = localMillis }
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
