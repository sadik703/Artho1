package com.example.presentation.sheets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.localization.LocalArthoStrings
import com.example.core.localization.formatFullDate
import com.example.core.localization.iconForCategoryKey
import com.example.core.localization.resolveCategoryLabel
import com.example.data.local.CategoryEntity
import com.example.data.local.TransactionEntity
import com.example.domain.FinanceCalculator
import com.example.domain.model.ArthoLanguage
import com.example.domain.model.TransactionType
import com.example.ui.theme.LocalArthoColors
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TransactionEditorSheet(
    existingTransaction: TransactionEntity?,
    categories: List<CategoryEntity>,
    language: ArthoLanguage,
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
    val strings = LocalArthoStrings.current
    val semantic = LocalArthoColors.current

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
    val filteredCategories = remember(categories, selectedType) {
        categories.filter { it.type == selectedType.name && !it.isArchived }
    }
    var selectedCategoryId by remember(existingTransaction, selectedType) {
        val initialId = existingTransaction?.categoryId
        val valid = filteredCategories.any { it.id == initialId }
        mutableStateOf(
            if (valid) initialId else filteredCategories.firstOrNull()?.id
        )
    }
    var dateMillis by remember(existingTransaction) {
        mutableLongStateOf(existingTransaction?.transactionDateMillis ?: System.currentTimeMillis())
    }
    var noteInput by remember(existingTransaction) {
        mutableStateOf(existingTransaction?.note ?: "")
    }
    var errorText by remember { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        modifier = Modifier.statusBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Text(
                text = if (existingTransaction == null) strings.addTransaction else strings.editTransaction,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(14.dp))

            // Type Toggle (Color + Icon + Label)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilterChip(
                    selected = selectedType == TransactionType.EXPENSE,
                    onClick = { selectedType = TransactionType.EXPENSE },
                    label = { Text(strings.expenseLabel) },
                    leadingIcon = {
                        Icon(Icons.Rounded.ArrowUpward, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = semantic.expenseBackground,
                        selectedLabelColor = semantic.expenseText,
                        selectedLeadingIconColor = semantic.expenseText
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tx_type_expense")
                )
                FilterChip(
                    selected = selectedType == TransactionType.INCOME,
                    onClick = { selectedType = TransactionType.INCOME },
                    label = { Text(strings.incomeLabel) },
                    leadingIcon = {
                        Icon(Icons.Rounded.ArrowDownward, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = semantic.incomeBackground,
                        selectedLabelColor = semantic.incomeText,
                        selectedLeadingIconColor = semantic.incomeText
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tx_type_income")
                )
            }

            Spacer(Modifier.height(14.dp))

            // Amount Input + Quick BDT presets
            OutlinedTextField(
                value = amountInput,
                onValueChange = {
                    amountInput = it
                    errorText = null
                },
                label = { Text(strings.amountLabel) },
                prefix = { Text("৳ ") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                isError = errorText != null,
                supportingText = errorText?.let { msg -> { Text(msg) } },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tx_amount_input"),
                shape = RoundedCornerShape(14.dp)
            )

            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("50", "100", "500", "1000").forEach { preset ->
                    FilterChip(
                        selected = amountInput == preset,
                        onClick = {
                            amountInput = preset
                            errorText = null
                        },
                        label = { Text("৳$preset") }
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            Text(
                text = strings.categoryLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                filteredCategories.forEach { cat ->
                    val label = resolveCategoryLabel(cat, strings)
                    FilterChip(
                        selected = selectedCategoryId == cat.id,
                        onClick = {
                            selectedCategoryId = cat.id
                            errorText = null
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = iconForCategoryKey(cat.iconKey),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text(label) },
                        modifier = Modifier.testTag("tx_category_chip_${cat.id}")
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            OutlinedButton(
                onClick = { showDatePicker = true },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Rounded.CalendarMonth, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("${strings.dateLabel}: ${formatFullDate(dateMillis, language)}")
            }

            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = noteInput,
                onValueChange = { if (it.length <= 300) noteInput = it },
                label = { Text(strings.noteOptionalLabel) },
                placeholder = { Text(strings.noteHint) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tx_note_input"),
                shape = RoundedCornerShape(14.dp)
            )

            Spacer(Modifier.height(18.dp))

            Button(
                onClick = {
                    val minor = FinanceCalculator.parseMajorToMinor(amountInput)
                    val catId = selectedCategoryId
                    when {
                        minor == null -> errorText = strings.validationAmountError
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
                            scope.launch {
                                sheetState.hide()
                            }.invokeOnCompletion {
                                if (!sheetState.isVisible) onDismiss()
                            }
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("tx_save_btn"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(strings.save, style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(22.dp))
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = dateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { dateMillis = it }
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
}
