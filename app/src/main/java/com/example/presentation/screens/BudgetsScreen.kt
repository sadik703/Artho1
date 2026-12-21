package com.example.presentation.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.localization.LocalArthoStrings
import com.example.core.localization.formatMoneyMinor
import com.example.core.localization.iconForCategoryKey
import com.example.core.localization.resolveCategoryLabel
import com.example.domain.FinanceCalculator
import com.example.domain.model.TransactionType
import com.example.presentation.ArthoUiState
import com.example.presentation.BudgetUiItem
import com.example.presentation.components.EmptyStateCard
import com.example.presentation.components.MonthSelectorBar
import com.example.ui.theme.LocalArthoColors
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetsScreen(
    uiState: ArthoUiState,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSaveBudget: (existingId: String?, categoryId: String?, amountMinor: Long, threshold: Int) -> Unit,
    onDeleteBudget: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalArthoStrings.current
    val semantic = LocalArthoColors.current
    val currencyMode = uiState.preferences.currencyDisplayMode
    val language = uiState.preferences.language

    var showEditor by remember { mutableStateOf(false) }
    var editingBudget by remember { mutableStateOf<BudgetUiItem?>(null) }
    var confirmDeleteId by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.monthlyBudgets,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.Bold
                    )
                    Button(
                        onClick = {
                            editingBudget = null
                            showEditor = true
                        },
                        modifier = Modifier.testTag("add_budget_btn"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.addBudget)
                    }
                }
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

            if (uiState.budgets.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.PieChart,
                        title = strings.noBudgetsYet,
                        tip = strings.noBudgetsTip,
                        actionLabel = strings.addBudget,
                        onActionClick = {
                            editingBudget = null
                            showEditor = true
                        },
                        actionTestTag = "empty_add_budget_btn"
                    )
                }
            } else {
                items(uiState.budgets, key = { it.entity.id }) { item ->
                    val label = if (item.category == null) {
                        strings.overallMonthlyBudget
                    } else {
                        resolveCategoryLabel(item.category, strings)
                    }
                    val catColor = Color(item.category?.colorHex ?: 0xFF123D30L)
                    val barColor = when {
                        item.computation.isOverBudget -> semantic.expenseText
                        item.computation.isWarning -> semantic.warningText
                        else -> MaterialTheme.colorScheme.primary
                    }

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(catColor.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (item.category == null) Icons.Rounded.PieChart else iconForCategoryKey(item.category.iconKey),
                                        contentDescription = label,
                                        tint = catColor,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${item.computation.rawPercentage}%",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = barColor,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        editingBudget = item
                                        showEditor = true
                                    }
                                ) {
                                    Icon(Icons.Rounded.Edit, contentDescription = strings.editBudget)
                                }
                                IconButton(
                                    onClick = { confirmDeleteId = item.entity.id }
                                ) {
                                    Icon(
                                        Icons.Rounded.Delete,
                                        contentDescription = strings.delete,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }

                            if (item.computation.isOverBudget || item.computation.isWarning) {
                                Spacer(Modifier.height(8.dp))
                                val badgeBg = if (item.computation.isOverBudget) semantic.expenseBackground else semantic.warningBackground
                                val badgeText = if (item.computation.isOverBudget) semantic.expenseText else semantic.warningText
                                val badgeLabel = if (item.computation.isOverBudget) strings.overBudgetLabel else strings.nearLimitLabel
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = badgeBg
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.WarningAmber,
                                            contentDescription = null,
                                            tint = badgeText,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = badgeLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = badgeText
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.height(10.dp))
                            LinearProgressIndicator(
                                progress = { item.computation.progressFraction },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(999.dp)),
                                color = barColor,
                                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${strings.usedLabel}: ${formatMoneyMinor(item.computation.usedMinor, currencyMode)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${strings.remainingLabel}: ${formatMoneyMinor(item.computation.remainingMinor, currencyMode)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (item.computation.remainingMinor < 0) semantic.expenseText else MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        val expenseCategories = remember(uiState.categories) {
            uiState.categories.filter { it.type == TransactionType.EXPENSE.name && !it.isArchived }
        }
        var selectedCategoryId by remember(editingBudget) {
            mutableStateOf(editingBudget?.entity?.categoryId)
        }
        var amountInput by remember(editingBudget) {
            mutableStateOf(
                editingBudget?.let { FinanceCalculator.formatMinorForInput(it.entity.amountMinor) } ?: ""
            )
        }
        var threshold by remember(editingBudget) {
            mutableIntStateOf(editingBudget?.entity?.alertThresholdPercent ?: 80)
        }
        var errorText by remember { mutableStateOf<String?>(null) }

        val editorSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showEditor = false },
            sheetState = editorSheetState,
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
                    text = if (editingBudget == null) strings.addBudget else strings.editBudget,
                    style = MaterialTheme.typography.titleLarge
                )
                Spacer(Modifier.height(14.dp))

                Text(
                    text = strings.categoryLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedCategoryId == null,
                        onClick = { selectedCategoryId = null },
                        label = { Text(strings.overallMonthlyBudget) }
                    )
                    expenseCategories.forEach { cat ->
                        FilterChip(
                            selected = selectedCategoryId == cat.id,
                            onClick = { selectedCategoryId = cat.id },
                            label = { Text(resolveCategoryLabel(cat, strings)) }
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))
                OutlinedTextField(
                    value = amountInput,
                    onValueChange = {
                        amountInput = it
                        errorText = null
                    },
                    label = { Text(strings.budgetLimitLabel) },
                    prefix = { Text("৳ ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    isError = errorText != null,
                    supportingText = errorText?.let { msg -> { Text(msg) } },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("budget_amount_input"),
                    shape = RoundedCornerShape(14.dp)
                )

                Spacer(Modifier.height(12.dp))
                Text(
                    text = "${strings.alertThresholdLabel}: $threshold%",
                    style = MaterialTheme.typography.labelLarge
                )
                Slider(
                    value = threshold.toFloat(),
                    onValueChange = { threshold = it.roundToInt().coerceIn(50, 95) },
                    valueRange = 50f..95f
                )

                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = {
                        val minor = FinanceCalculator.parseMajorToMinor(amountInput)
                        if (minor == null) {
                            errorText = strings.validationAmountError
                        } else {
                            onSaveBudget(editingBudget?.entity?.id, selectedCategoryId, minor, threshold)
                            showEditor = false
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("save_budget_btn"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(strings.save)
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }

    val deleteTarget = confirmDeleteId
    if (deleteTarget != null) {
        AlertDialog(
            onDismissRequest = { confirmDeleteId = null },
            title = { Text(strings.confirmDeleteTitle) },
            text = { Text(strings.confirmDeleteBudgetMsg) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteBudget(deleteTarget)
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
