package com.example.presentation.screens

import androidx.compose.foundation.background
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.localization.LocalArthoStrings
import com.example.core.localization.formatDateHeader
import com.example.core.localization.formatFullDate
import com.example.core.localization.formatMoneyMinor
import com.example.core.localization.formatMonthYear
import com.example.core.localization.formatShortMonth
import com.example.core.localization.resolveCategoryLabel
import com.example.data.local.TransactionEntity
import com.example.domain.CashFlowGranularity
import com.example.domain.model.ArthoLanguage
import com.example.domain.model.TransactionType
import com.example.presentation.ArthoUiState
import com.example.presentation.components.EmptyStateCard
import com.example.presentation.components.MonthYearPickerDialog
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
    onSelectMonthYear: (year: Int, monthZeroBased: Int) -> Unit = { _, _ -> },
    onTransactionClick: (TransactionEntity) -> Unit,
    onQuickAdd: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalArthoStrings.current
    val semantic = LocalArthoColors.current
    val language = uiState.preferences.language
    val currencyMode = uiState.preferences.currencyDisplayMode
    val isBn = language == ArthoLanguage.BN

    var viewMode by remember { mutableStateOf(CashFlowGranularity.MONTHLY) }
    var anchorDayMillis by remember { mutableLongStateOf(startOfLocalDay(System.currentTimeMillis())) }
    var searchQuery by remember { mutableStateOf("") }
    var searchAllMonths by remember { mutableStateOf(false) }
    var typeFilter by remember { mutableStateOf<TransactionType?>(null) }
    var selectedCategoryId by remember(initialCategoryFilterId) {
        mutableStateOf(initialCategoryFilterId)
    }
    var showDatePicker by remember { mutableStateOf(false) }
    var showMonthYearPicker by remember { mutableStateOf(false) }

    val weekBounds = remember(anchorDayMillis) { rollingWeekBoundsEndingAt(anchorDayMillis) }
    val baseTransactions = remember(
        uiState.allTransactions,
        uiState.monthTransactions,
        viewMode,
        anchorDayMillis,
        weekBounds
    ) {
        when (viewMode) {
            CashFlowGranularity.DAILY -> uiState.allTransactions.filter {
                isSameLocalDay(it.transactionDateMillis, anchorDayMillis)
            }
            CashFlowGranularity.WEEKLY -> uiState.allTransactions.filter {
                it.transactionDateMillis in weekBounds.first until weekBounds.second
            }
            CashFlowGranularity.MONTHLY -> uiState.monthTransactions
        }
    }

    val isSearchingAll = searchAllMonths && searchQuery.trim().isNotEmpty()
    val filtered = remember(
        baseTransactions,
        uiState.allTransactions,
        uiState.categoriesById,
        searchQuery,
        isSearchingAll,
        typeFilter,
        selectedCategoryId,
        strings
    ) {
        val source = if (isSearchingAll) uiState.allTransactions else baseTransactions
        source.filter { tx ->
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

    val periodIncomeMinor = remember(filtered) {
        filtered.filter { it.type == TransactionType.INCOME.name }.sumOf { it.amountMinor }
    }
    val periodExpenseMinor = remember(filtered) {
        filtered.filter { it.type == TransactionType.EXPENSE.name }.sumOf { it.amountMinor }
    }
    val periodNetMinor = periodIncomeMinor - periodExpenseMinor

    val periodLabel = remember(
        viewMode,
        anchorDayMillis,
        weekBounds,
        uiState.selectedYear,
        uiState.selectedMonthZeroBased,
        language,
        strings
    ) {
        when (viewMode) {
            CashFlowGranularity.DAILY -> formatDateHeader(anchorDayMillis, strings, language)
            CashFlowGranularity.WEEKLY -> formatWeekRange(weekBounds.first, weekBounds.second - 1L, language)
            CashFlowGranularity.MONTHLY -> formatMonthYear(
                uiState.selectedYear,
                uiState.selectedMonthZeroBased,
                language
            )
        }
    }

    val groupedByDate = remember(filtered, language, strings) {
        filtered.groupBy { tx ->
            formatDateHeader(tx.transactionDateMillis, strings, language)
        }
    }

    val isTodaySelected = remember(anchorDayMillis) {
        isSameLocalDay(anchorDayMillis, System.currentTimeMillis())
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
            // Header: bold title + optional Jump to Today button when browsing past/future day or week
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
                    if (viewMode != CashFlowGranularity.MONTHLY && !isTodaySelected) {
                        Surface(
                            onClick = { anchorDayMillis = startOfLocalDay(System.currentTimeMillis()) },
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.testTag("tx_jump_today_btn")
                        ) {
                            Text(
                                text = strings.today,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            // Segmented timeframe toggle: Daily | Weekly | Monthly
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val options = listOf(
                            CashFlowGranularity.DAILY to strings.granularityDaily,
                            CashFlowGranularity.WEEKLY to strings.granularityWeekly,
                            CashFlowGranularity.MONTHLY to strings.granularityMonthly
                        )
                        options.forEach { (mode, label) ->
                            val selected = viewMode == mode
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .height(42.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(
                                        if (selected) MaterialTheme.colorScheme.primary
                                        else Color.Transparent
                                    )
                                    .clickable {
                                        viewMode = mode
                                        if (mode != CashFlowGranularity.MONTHLY) {
                                            // Anchor to today when inside current month, else end of selected month
                                            val nowCal = Calendar.getInstance()
                                            val isCurrentMonth =
                                                nowCal.get(Calendar.YEAR) == uiState.selectedYear &&
                                                    nowCal.get(Calendar.MONTH) == uiState.selectedMonthZeroBased
                                            anchorDayMillis = if (isCurrentMonth) {
                                                startOfLocalDay(nowCal.timeInMillis)
                                            } else {
                                                endDayOfMonth(uiState.selectedYear, uiState.selectedMonthZeroBased)
                                            }
                                        }
                                    }
                                    .testTag("tx_mode_${mode.name.lowercase()}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // Adaptive Period Navigator pill (< Today > | < Dec 15 – Dec 21 > | < Dec 2026 >)
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = {
                                when (viewMode) {
                                    CashFlowGranularity.DAILY -> anchorDayMillis = shiftDays(anchorDayMillis, -1)
                                    CashFlowGranularity.WEEKLY -> anchorDayMillis = shiftDays(anchorDayMillis, -7)
                                    CashFlowGranularity.MONTHLY -> onPrevMonth()
                                }
                            },
                            modifier = Modifier.testTag("tx_prev_month_btn")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                contentDescription = "Previous period",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(999.dp))
                                .clickable {
                                    if (viewMode == CashFlowGranularity.MONTHLY) {
                                        showMonthYearPicker = true
                                    } else {
                                        showDatePicker = true
                                    }
                                }
                                .padding(horizontal = 8.dp, vertical = 10.dp)
                                .testTag("tx_period_label_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CalendarMonth,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = periodLabel,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                when (viewMode) {
                                    CashFlowGranularity.DAILY -> anchorDayMillis = shiftDays(anchorDayMillis, 1)
                                    CashFlowGranularity.WEEKLY -> anchorDayMillis = shiftDays(anchorDayMillis, 7)
                                    CashFlowGranularity.MONTHLY -> onNextMonth()
                                }
                            },
                            modifier = Modifier.testTag("tx_next_month_btn")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = "Next period",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // Always-visible summary card for the active Daily, Weekly, or Monthly view
            item(key = "period_summary_card") {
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
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = when {
                                    isSearchingAll -> if (isBn) "সব মাস" else "All months"
                                    viewMode == CashFlowGranularity.DAILY -> formatFullDate(anchorDayMillis, language)
                                    viewMode == CashFlowGranularity.WEEKLY -> formatWeekRange(weekBounds.first, weekBounds.second - 1L, language)
                                    else -> formatMonthYear(
                                        uiState.selectedYear,
                                        uiState.selectedMonthZeroBased,
                                        language
                                    )
                                },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (isBn) "${filtered.size}টি লেনদেন" else "${filtered.size} ${strings.transactionsCountLabel}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.incomeLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = formatMoneyMinor(periodIncomeMinor, currencyMode, signedType = TransactionType.INCOME),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = strings.expenseLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = formatMoneyMinor(periodExpenseMinor, currencyMode, signedType = TransactionType.EXPENSE),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.End
                            ) {
                                Text(
                                    text = if (isBn) "নিট" else "Net",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = formatMoneyMinor(
                                        periodNetMinor,
                                        currencyMode,
                                        explicitPlusMinus = periodNetMinor != 0L
                                    ),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (periodNetMinor >= 0L) semantic.incomeText else semantic.expenseText,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Soft linen pill search bar
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = {
                        searchQuery = it
                        if (it.isBlank()) searchAllMonths = false
                    },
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
                            IconButton(
                                onClick = {
                                    searchQuery = ""
                                    searchAllMonths = false
                                }
                            ) {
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
                if (searchQuery.isNotBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = searchAllMonths,
                            onClick = { searchAllMonths = !searchAllMonths },
                            label = {
                                Text(
                                    if (isBn) "সব মাসে খুঁজুন" else "Search all months"
                                )
                            },
                            shape = RoundedCornerShape(999.dp),
                            border = null,
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                                labelColor = MaterialTheme.colorScheme.onSurface,
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.testTag("tx_search_all_months_chip")
                        )
                        Text(
                            text = if (isBn) "${filtered.size} টি ফলাফল" else "${filtered.size} ${if (filtered.size == 1) "match" else "matches"}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(end = 4.dp)
                        )
                    }
                }
            }

            // Horizontal pill filter bar (All, Expense, Income, Pick date, Categories)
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
                        selected = typeFilter == null && selectedCategoryId == null,
                        onClick = {
                            typeFilter = null
                            selectedCategoryId = null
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
                        selected = false,
                        onClick = { showDatePicker = true },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.CalendarMonth,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text(strings.filterByDate) },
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

            if (filtered.isEmpty()) {
                item {
                    val emptyTitle = when {
                        typeFilter != null || selectedCategoryId != null || searchQuery.isNotBlank() ->
                            strings.noMatchingTransactions
                        viewMode == CashFlowGranularity.DAILY -> strings.noTransactionsOnDate
                        viewMode == CashFlowGranularity.WEEKLY ->
                            if (isBn) "এই সপ্তাহে কোনো লেনদেন নেই" else "No transactions this week"
                        else -> strings.noTransactionsYet
                    }
                    val canExpandSearch = searchQuery.isNotBlank() && !searchAllMonths
                    EmptyStateCard(
                        icon = Icons.Rounded.ReceiptLong,
                        title = emptyTitle,
                        tip = if (canExpandSearch) {
                            if (isBn) "অন্য মাসের পুরোনো লেনদেন দেখতে সব মাসে খুঁজুন।"
                            else "Try searching across all months to find older entries."
                        } else {
                            strings.noTransactionsTip
                        },
                        actionLabel = when {
                            canExpandSearch -> if (isBn) "সব মাসে খুঁজুন" else "Search all months"
                            baseTransactions.isEmpty() -> strings.addFirstTransaction
                            else -> strings.filterAll
                        },
                        onActionClick = when {
                            canExpandSearch -> { { searchAllMonths = true } }
                            baseTransactions.isEmpty() -> onQuickAdd
                            else -> {
                                {
                                    typeFilter = null
                                    selectedCategoryId = null
                                    searchQuery = ""
                                    searchAllMonths = false
                                    onClearInitialCategoryFilter()
                                }
                            }
                        }
                    )
                }
            } else if (viewMode == CashFlowGranularity.DAILY) {
                items(filtered, key = { it.id }) { tx ->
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
            } else {
                groupedByDate.forEach { (dateHeader, list) ->
                    val headerDateMillis = list.firstOrNull()?.transactionDateMillis
                    val dayIncome = list.filter { it.type == TransactionType.INCOME.name }.sumOf { it.amountMinor }
                    val dayExpense = list.filter { it.type == TransactionType.EXPENSE.name }.sumOf { it.amountMinor }
                    val dayNet = dayIncome - dayExpense

                    item(key = "header_$dateHeader") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(enabled = headerDateMillis != null) {
                                    headerDateMillis?.let {
                                        anchorDayMillis = startOfLocalDay(it)
                                        viewMode = CashFlowGranularity.DAILY
                                    }
                                }
                                .padding(top = 8.dp, bottom = 2.dp, start = 2.dp, end = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = dateHeader,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = formatMoneyMinor(
                                    amountMinor = dayNet,
                                    currencyMode = currencyMode,
                                    explicitPlusMinus = dayNet != 0L
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (dayNet >= 0L) semantic.incomeText else semantic.expenseText
                            )
                        }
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

    if (showMonthYearPicker) {
        MonthYearPickerDialog(
            selectedYear = uiState.selectedYear,
            selectedMonthZeroBased = uiState.selectedMonthZeroBased,
            language = language,
            onDismiss = { showMonthYearPicker = false },
            onSelect = { year, month ->
                onSelectMonthYear(year, month)
            }
        )
    }

    if (showDatePicker) {
        val initialUtcMillis = remember(anchorDayMillis) {
            localMillisToUtcDate(anchorDayMillis)
        }
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialUtcMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { utcMillis ->
                            anchorDayMillis = utcDateToLocalDayStart(utcMillis)
                            if (viewMode == CashFlowGranularity.MONTHLY) {
                                viewMode = CashFlowGranularity.DAILY
                            }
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

private fun startOfLocalDay(millis: Long): Long =
    Calendar.getInstance().apply {
        timeInMillis = millis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

private fun endDayOfMonth(year: Int, monthZeroBased: Int): Long =
    Calendar.getInstance().apply {
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, monthZeroBased)
        set(Calendar.DAY_OF_MONTH, 1)
        set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

private fun shiftDays(dayStartMillis: Long, deltaDays: Int): Long =
    Calendar.getInstance().apply {
        timeInMillis = dayStartMillis
        add(Calendar.DAY_OF_YEAR, deltaDays)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

private fun rollingWeekBoundsEndingAt(anchorDayStartMillis: Long): Pair<Long, Long> {
    val endExclusive = shiftDays(anchorDayStartMillis, 1)
    val startInclusive = shiftDays(anchorDayStartMillis, -6)
    return startInclusive to endExclusive
}

private fun formatWeekRange(startMillis: Long, endInclusiveMillis: Long, language: ArthoLanguage): String {
    val sCal = Calendar.getInstance().apply { timeInMillis = startMillis }
    val eCal = Calendar.getInstance().apply { timeInMillis = endInclusiveMillis }
    val sText = "${formatShortMonth(sCal.get(Calendar.MONTH), language)} ${sCal.get(Calendar.DAY_OF_MONTH)}"
    val eText = "${formatShortMonth(eCal.get(Calendar.MONTH), language)} ${eCal.get(Calendar.DAY_OF_MONTH)}"
    return "$sText – $eText"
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
