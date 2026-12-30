package com.example.presentation.sheets

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.localization.LocalArthoStrings
import com.example.core.localization.formatFullDate
import com.example.core.localization.formatMoneyMinor
import com.example.core.localization.iconForCategoryKey
import com.example.core.localization.resolveCategoryLabel
import com.example.data.local.CategoryEntity
import com.example.data.local.TransactionEntity
import com.example.domain.FinanceCalculator
import com.example.domain.model.ArthoLanguage
import com.example.domain.model.CurrencyDisplayMode
import com.example.domain.model.TransactionType
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.width
import com.example.presentation.components.CategoryIconBadge
import com.example.presentation.components.CircleIconButton
import com.example.ui.theme.LocalArthoColors
import com.example.ui.theme.PureWhite
import java.util.Calendar
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionEditorSheet(
    existingTransaction: TransactionEntity?,
    categories: List<CategoryEntity>,
    transactions: List<TransactionEntity> = emptyList(),
    language: ArthoLanguage,
    currencyMode: CurrencyDisplayMode = CurrencyDisplayMode.CODE,
    onDismiss: () -> Unit,
    onSave: (
        existingId: String?,
        type: TransactionType,
        amountMinor: Long,
        categoryId: String,
        dateMillis: Long,
        note: String
    ) -> Unit
) {
    BackHandler(onBack = onDismiss)

    val strings = LocalArthoStrings.current
    val semantic = LocalArthoColors.current
    val isBn = language == ArthoLanguage.BN

    var selectedType by remember(existingTransaction) {
        mutableStateOf(
            existingTransaction?.let { TransactionType.fromRaw(it.type) } ?: TransactionType.EXPENSE
        )
    }
    var amountInput by remember(existingTransaction) {
        mutableStateOf(
            existingTransaction?.let { FinanceCalculator.formatMinorForInput(it.amountMinor) } ?: ""
        )
    }
    val filteredCategories = remember(categories, transactions, selectedType) {
        val usageByCategory = mutableMapOf<String, Pair<Int, Long>>()
        for (tx in transactions) {
            if (tx.type == selectedType.name && tx.deletedAtMillis == null) {
                val prev = usageByCategory[tx.categoryId]
                val count = (prev?.first ?: 0) + 1
                val lastUsed = maxOf(prev?.second ?: Long.MIN_VALUE, tx.transactionDateMillis)
                usageByCategory[tx.categoryId] = count to lastUsed
            }
        }
        categories
            .filter { it.type == selectedType.name && !it.isArchived }
            .sortedWith(
                compareByDescending<CategoryEntity> { usageByCategory[it.id]?.first ?: 0 }
                    .thenByDescending { usageByCategory[it.id]?.second ?: Long.MIN_VALUE }
            )
    }
    var selectedCategoryId by remember(existingTransaction, selectedType) {
        val initialId = existingTransaction?.categoryId
        val valid = filteredCategories.any { it.id == initialId }
        mutableStateOf(if (valid) initialId else filteredCategories.firstOrNull()?.id)
    }
    var dateMillis by remember(existingTransaction) {
        mutableLongStateOf(existingTransaction?.transactionDateMillis ?: System.currentTimeMillis())
    }
    var noteInput by remember(existingTransaction) {
        mutableStateOf(existingTransaction?.note ?: "")
    }
    var errorText by remember { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showAllCategoriesPicker by remember { mutableStateOf(false) }
    var categorySearchQuery by remember { mutableStateOf("") }

    val currencyPrefix = if (currencyMode == CurrencyDisplayMode.SYMBOL) "৳ " else "BDT "
    val displayAmount = if (amountInput.isEmpty()) "0" else amountInput
    val operators = setOf('+', '−', '×', '÷')
    val hasOperator = remember(amountInput) { FinanceCalculator.hasMathOperator(amountInput) }
    val previewMinor = remember(amountInput) {
        if (hasOperator) FinanceCalculator.evaluateExpressionToMinor(amountInput) else null
    }

    fun onKeyPress(key: String) {
        errorText = null
        when (key) {
            "DEL" -> {
                if (amountInput.isNotEmpty()) amountInput = amountInput.dropLast(1)
            }
            "=" -> {
                val evaluated = FinanceCalculator.evaluateExpressionToMinor(amountInput)
                if (evaluated != null) {
                    amountInput = FinanceCalculator.formatMinorForInput(evaluated)
                } else if (hasOperator) {
                    errorText = strings.validationAmountError
                }
            }
            "+", "−", "×", "÷" -> {
                if (amountInput.isEmpty() || amountInput == "0.") return
                val last = amountInput.last()
                if (last in operators) {
                    amountInput = amountInput.dropLast(1) + key
                } else if (amountInput.length < 27) {
                    amountInput = amountInput.trimEnd('.') + key
                }
            }
            "." -> {
                val currentSegment = amountInput.takeLastWhile { it !in operators }
                if (!currentSegment.contains(".") && amountInput.length < 27) {
                    amountInput = if (currentSegment.isEmpty()) "${amountInput}0." else "$amountInput."
                }
            }
            else -> {
                if (amountInput.length < 28) {
                    val currentSegment = amountInput.takeLastWhile { it !in operators }
                    val dotIdx = currentSegment.indexOf('.')
                    if (dotIdx >= 0 && currentSegment.length - dotIdx > 2) return
                    amountInput = if (currentSegment == "0") {
                        amountInput.dropLast(1) + key
                    } else {
                        amountInput + key
                    }
                }
            }
        }
    }

    // Full-screen steady editor matching Add_transaction_90c646ff.png
    // (eliminates ModalBottomSheet vibration/oscillation across all Android devices!)
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .imePadding()
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header: circular back, centered title, circular close
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    CircleIconButton(
                        icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = "Back",
                        onClick = onDismiss,
                        testTag = "tx_back_btn"
                    )
                    Text(
                        text = if (existingTransaction == null) {
                            if (isBn) "নতুন লেনদেন" else "New transaction"
                        } else {
                            strings.editTransaction
                        },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    CircleIconButton(
                        icon = Icons.Rounded.Close,
                        contentDescription = "Close",
                        onClick = onDismiss,
                        testTag = "tx_close_btn"
                    )
                }

                // Segmented pill toggle (Expense | Income)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp)
                    ) {
                        val isExpense = selectedType == TransactionType.EXPENSE
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (isExpense) semantic.heroStart else Color.Transparent)
                                .clickable { selectedType = TransactionType.EXPENSE }
                                .testTag("tx_type_expense"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = strings.expenseLabel,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isExpense) PureWhite else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (!isExpense) semantic.heroStart else Color.Transparent)
                                .clickable { selectedType = TransactionType.INCOME }
                                .testTag("tx_type_income"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = strings.incomeLabel,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (!isExpense) PureWhite else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                // Amount display
                Column(modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)) {
                    Text(
                        text = strings.amountLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "$currencyPrefix$displayAmount",
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = when {
                                displayAmount.length > 16 -> 26.sp
                                displayAmount.length > 11 -> 32.sp
                                else -> 38.sp
                            }
                        ),
                        color = if (amountInput.isEmpty()) {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("tx_amount_display")
                    )
                    if (hasOperator && previewMinor != null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Surface(
                            onClick = { onKeyPress("=") },
                            shape = RoundedCornerShape(999.dp),
                            color = semantic.heroStart,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("tx_calc_preview")
                        ) {
                            Text(
                                text = "= ${formatMoneyMinor(previewMinor, currencyMode)}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = PureWhite,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                    }
                    if (!errorText.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = errorText.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }

                // Category quick-pick grid + full searchable "All" picker (never hides categories!)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${strings.categoryLabel} (${filteredCategories.size})",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                        if (filteredCategories.size > 6) {
                            Surface(
                                onClick = {
                                    categorySearchQuery = ""
                                    showAllCategoriesPicker = true
                                },
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("tx_show_all_categories_btn")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(horizontal = 14.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.GridView,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "${strings.showAllCategories} (${filteredCategories.size})",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }

                    val hasOverflow = filteredCategories.size > 6
                    val quickPickCategories = remember(filteredCategories, selectedCategoryId, hasOverflow) {
                        if (!hasOverflow) {
                            filteredCategories
                        } else {
                            val selectedCat = filteredCategories.find { it.id == selectedCategoryId }
                            val firstFive = filteredCategories.take(5)
                            if (selectedCat != null && firstFive.none { it.id == selectedCat.id }) {
                                listOf(selectedCat) + filteredCategories.filterNot { it.id == selectedCat.id }.take(4)
                            } else {
                                firstFive
                            }
                        }
                    }
                    val remainingCount = (filteredCategories.size - quickPickCategories.size).coerceAtLeast(0)
                    val slots: List<CategoryEntity?> = if (hasOverflow) {
                        quickPickCategories + listOf<CategoryEntity?>(null) // null represents the "+N more" pill
                    } else {
                        quickPickCategories
                    }

                    slots.chunked(3).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowItems.forEach { cat ->
                                if (cat == null) {
                                    Surface(
                                        onClick = {
                                            categorySearchQuery = ""
                                            showAllCategoriesPicker = true
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("tx_more_categories_btn"),
                                        shape = RoundedCornerShape(999.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        border = BorderStroke(
                                            1.dp,
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                                        )
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center,
                                            modifier = Modifier.padding(horizontal = 8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.GridView,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text(
                                                text = if (isBn) "+$remainingCount আরও" else "+$remainingCount more",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                } else {
                                    val selected = selectedCategoryId == cat.id
                                    Surface(
                                        onClick = {
                                            selectedCategoryId = cat.id
                                            errorText = null
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("tx_category_chip_${cat.id}"),
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (selected) semantic.heroStart else MaterialTheme.colorScheme.surface
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center,
                                            modifier = Modifier.padding(horizontal = 8.dp)
                                        ) {
                                            Icon(
                                                imageVector = iconForCategoryKey(cat.iconKey),
                                                contentDescription = null,
                                                tint = if (selected) PureWhite else Color(cat.colorHex),
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text(
                                                text = resolveCategoryLabel(cat, strings),
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (selected) PureWhite else MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                            repeat(3 - rowItems.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                // Date row pill
                Surface(
                    onClick = { showDatePicker = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("tx_date_row"),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = strings.dateLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = formatFullDate(dateMillis, language),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                // Optional note field
                OutlinedTextField(
                    value = noteInput,
                    onValueChange = { if (it.length <= 300) noteInput = it },
                    placeholder = {
                        Text(
                            text = if (isBn) "নোট যোগ করুন (ঐচ্ছিক)" else "Add a note (optional)",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = Color.Transparent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tx_note_input")
                )

                // Built-in steady 4x4 numeric keypad with operators along the right column
                val keypadRows = listOf(
                    listOf("1", "2", "3", "÷"),
                    listOf("4", "5", "6", "×"),
                    listOf("7", "8", "9", "−"),
                    listOf(".", "0", "DEL", "+")
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    keypadRows.forEach { rowKeys ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowKeys.forEach { key ->
                                val isOp = key == "+" || key == "−" || key == "×" || key == "÷"
                                val opLabel = when (key) {
                                    "+" -> "Add"
                                    "−" -> "Subtract"
                                    "×" -> "Multiply"
                                    "÷" -> "Divide"
                                    else -> ""
                                }
                                Surface(
                                    onClick = { onKeyPress(key) },
                                    modifier = Modifier
                                        .weight(if (isOp) 0.92f else 1f)
                                        .height(52.dp)
                                        .testTag(if (isOp) "tx_calc_op_$opLabel" else "tx_key_$key"),
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isOp) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surface
                                    }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        if (key == "DEL") {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                                contentDescription = "Backspace",
                                                tint = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        } else {
                                            Text(
                                                text = key,
                                                style = MaterialTheme.typography.titleLarge,
                                                fontWeight = if (isOp) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isOp) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Full-width dark emerald pill Save button
                Button(
                    onClick = {
                        val minor = FinanceCalculator.evaluateExpressionToMinor(amountInput)
                        val catId = selectedCategoryId
                        when {
                            minor == null || minor <= 0L -> errorText = strings.validationAmountError
                            catId.isNullOrBlank() -> errorText = strings.validationCategoryError
                            else -> {
                                onSave(
                                    existingTransaction?.id,
                                    selectedType,
                                    minor,
                                    catId,
                                    dateMillis,
                                    noteInput
                                )
                                onDismiss()
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("tx_save_btn"),
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = semantic.heroStart,
                        contentColor = PureWhite
                    )
                ) {
                    val saveLabel = when {
                        existingTransaction != null -> strings.save
                        selectedType == TransactionType.EXPENSE -> if (isBn) "খরচ সংরক্ষণ করুন" else "Save expense"
                        else -> if (isBn) "আয় সংরক্ষণ করুন" else "Save income"
                    }
                    Text(
                        text = saveLabel,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Text(
                    text = if (isBn) {
                        "প্রথমে ফোনে সংরক্ষিত হয়। পরে সিঙ্ক হবে।"
                    } else {
                        "Saved on this device first. Sync happens later."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                )
            }
        }
    }

    if (showDatePicker) {
        val initialUtc = remember(dateMillis) { localMillisToUtc(dateMillis) }
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialUtc)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { utcMillis ->
                            dateMillis = utcDateToLocalPreservingTime(utcMillis, dateMillis)
                        }
                        showDatePicker = false
                    }
                ) { Text(strings.save) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text(strings.cancel) }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
    if (showAllCategoriesPicker) {
        AllCategoriesPickerOverlay(
            title = strings.allCategoriesTitle,
            typeLabel = if (selectedType == TransactionType.EXPENSE) strings.expenseLabel else strings.incomeLabel,
            categories = filteredCategories,
            selectedCategoryId = selectedCategoryId,
            searchQuery = categorySearchQuery,
            onSearchQueryChange = { categorySearchQuery = it },
            onSelectCategory = { cat ->
                selectedCategoryId = cat.id
                errorText = null
                showAllCategoriesPicker = false
            },
            onDismiss = { showAllCategoriesPicker = false }
        )
    }
}

@Composable
private fun AllCategoriesPickerOverlay(
    title: String,
    typeLabel: String,
    categories: List<CategoryEntity>,
    selectedCategoryId: String?,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onSelectCategory: (CategoryEntity) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)
    val strings = LocalArthoStrings.current

    val matchingCategories = remember(categories, searchQuery, strings) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) {
            categories
        } else {
            categories.filter { cat ->
                resolveCategoryLabel(cat, strings).lowercase().contains(q)
            }
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxSize()
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    CircleIconButton(
                        icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = "Back",
                        onClick = onDismiss,
                        testTag = "all_categories_back_btn"
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "$typeLabel · ${categories.size}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    CircleIconButton(
                        icon = Icons.Rounded.Close,
                        contentDescription = "Close",
                        onClick = onDismiss,
                        testTag = "all_categories_close_btn"
                    )
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = {
                        Text(
                            text = strings.searchCategoriesHint,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { onSearchQueryChange("") },
                                modifier = Modifier.testTag("all_categories_clear_search_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear search",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = Color.Transparent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("all_categories_search_input")
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (matchingCategories.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = strings.noCategoriesMatch,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        matchingCategories.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                pair.forEach { cat ->
                                    val selected = cat.id == selectedCategoryId
                                    val borderColor = if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                    }
                                    Surface(
                                        onClick = { onSelectCategory(cat) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(68.dp)
                                            .testTag("all_category_item_${cat.id}"),
                                        shape = RoundedCornerShape(18.dp),
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surface
                                        },
                                        border = BorderStroke(
                                            width = if (selected) 1.5.dp else 1.dp,
                                            color = borderColor
                                        )
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(horizontal = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            CategoryIconBadge(
                                                category = cat,
                                                sizeDp = 40,
                                                iconSizeDp = 20
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Text(
                                                text = resolveCategoryLabel(cat, strings),
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                                color = if (selected) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                },
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (selected) {
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Box(
                                                    modifier = Modifier
                                                        .size(22.dp)
                                                        .clip(CircleShape)
                                                        .background(MaterialTheme.colorScheme.primary),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Check,
                                                        contentDescription = "Selected",
                                                        tint = MaterialTheme.colorScheme.onPrimary,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                if (pair.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun localMillisToUtc(localMillis: Long): Long {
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

private fun utcDateToLocalPreservingTime(utcMillis: Long, existingLocalMillis: Long): Long {
    val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = utcMillis }
    return Calendar.getInstance().apply {
        timeInMillis = existingLocalMillis
        set(Calendar.YEAR, utc.get(Calendar.YEAR))
        set(Calendar.MONTH, utc.get(Calendar.MONTH))
        set(Calendar.DAY_OF_MONTH, utc.get(Calendar.DAY_OF_MONTH))
    }.timeInMillis
}
