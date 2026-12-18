package com.example.presentation.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
    var inspectingTx by remember { mutableStateOf<TransactionEntity?>(null) }
    var confirmDeleteId by remember { mutableStateOf<String?>(null) }

    val filtered = remember(
        uiState.monthTransactions,
        uiState.categoriesById,
        searchQuery,
        typeFilter,
        selectedCategoryId,
        strings
    ) {
        uiState.monthTransactions.filter { tx ->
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
                    onPrevMonth = onPrevMonth,
                    onNextMonth = onNextMonth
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

                    val activeMonthCategories = remember(uiState.monthTransactions, uiState.categoriesById) {
                        uiState.monthTransactions.mapNotNull { uiState.categoriesById[it.categoryId] }.distinctBy { it.id }
                    }
                    if (activeMonthCategories.isNotEmpty()) {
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
                            activeMonthCategories.forEach { cat ->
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

            if (filtered.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.ReceiptLong,
                        title = if (uiState.monthTransactions.isEmpty()) strings.noTransactionsYet else strings.noMatchingTransactions,
                        tip = strings.noTransactionsTip,
                        actionLabel = if (uiState.monthTransactions.isEmpty()) strings.addFirstTransaction else null,
                        onActionClick = if (uiState.monthTransactions.isEmpty()) onQuickAdd else null
                    )
                }
            } else {
                groupedByDate.forEach { (dateHeader, list) ->
                    item(key = "header_$dateHeader") {
                        Text(
                            text = dateHeader,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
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

        ModalBottomSheet(onDismissRequest = { inspectingTx = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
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
