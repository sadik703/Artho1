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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.localization.LocalArthoStrings
import com.example.core.localization.formatMoneyMinor
import com.example.core.localization.formatMonthYear
import com.example.core.localization.resolveCategoryLabel
import com.example.domain.FinanceCalculator
import com.example.domain.model.ArthoLanguage
import com.example.domain.model.TransactionType
import com.example.presentation.ArthoUiState
import com.example.presentation.BudgetUiItem
import com.example.presentation.components.CategoryIconBadge
import com.example.presentation.components.EmptyStateCard
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.DeepEmerald
import com.example.ui.theme.LocalArthoColors
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftMint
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
    val isBn = language == ArthoLanguage.BN

    var showEditor by remember { mutableStateOf(false) }
    var editingBudget by remember { mutableStateOf<BudgetUiItem?>(null) }
    var confirmDeleteId by remember { mutableStateOf<String?>(null) }

    val overallBudget = uiState.budgets.firstOrNull { it.category == null }
    val categoryBudgets = uiState.budgets.filter { it.category != null }
    val totalLimitMinor = overallBudget?.entity?.amountMinor
        ?: categoryBudgets.sumOf { it.entity.amountMinor }
    val totalUsedMinor = overallBudget?.computation?.usedMinor
        ?: uiState.monthlyTotals.expenseMinor
    val totalLeftMinor = (totalLimitMinor - totalUsedMinor).coerceAtLeast(0L)
    val heroProgress = if (totalLimitMinor > 0L) {
        (totalUsedMinor.toFloat() / totalLimitMinor.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Bold title + month subtitle with compact arrows
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = if (isBn) "বাজেট" else "Budgets",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = formatMonthYear(uiState.selectedYear, uiState.selectedMonthZeroBased, language),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onPrevMonth) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous month")
                        }
                        IconButton(onClick = onNextMonth) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next month")
                        }
                    }
                }
            }

            // Deep emerald hero Monthly limit card matching Budgets_27076ca2.png
            if (uiState.budgets.isNotEmpty()) {
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                editingBudget = overallBudget
                                showEditor = true
                            },
                        shape = RoundedCornerShape(24.dp),
                        color = DeepEmerald
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(22.dp)
                        ) {
                            Text(
                                text = if (isBn) "মাসিক সীমা" else "Monthly limit",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SoftMint.copy(alpha = 0.85f)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = formatMoneyMinor(totalLimitMinor, currencyMode),
                                style = MaterialTheme.typography.displaySmall.copy(
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = PureWhite
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            LinearProgressIndicator(
                                progress = { heroProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(999.dp)),
                                color = PureWhite,
                                trackColor = PureWhite.copy(alpha = 0.2f)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${strings.usedLabel} ${formatMoneyMinor(totalUsedMinor, currencyMode)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SoftMint.copy(alpha = 0.82f)
                                )
                                Text(
                                    text = "${strings.remainingLabel} ${formatMoneyMinor(totalLeftMinor, currencyMode)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SoftMint.copy(alpha = 0.92f),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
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
                item {
                    Text(
                        text = if (isBn) "ক্যাটাগরি অনুযায়ী" else "By category",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                items(categoryBudgets, key = { it.entity.id }) { item ->
                    val label = resolveCategoryLabel(item.category, strings)
                    val barColor = when {
                        item.computation.isOverBudget -> semantic.expenseText
                        item.computation.isWarning -> ChampagneGold
                        else -> MaterialTheme.colorScheme.primary
                    }
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .clickable {
                                editingBudget = item
                                showEditor = true
                            },
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    CategoryIconBadge(
                                        category = item.category,
                                        sizeDp = 30,
                                        iconSizeDp = 16
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Text(
                                    text = "${formatMoneyMinor(item.computation.usedMinor, currencyMode)} of ${formatMoneyMinor(item.entity.amountMinor, currencyMode)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (item.computation.isOverBudget) semantic.expenseText else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            LinearProgressIndicator(
                                progress = { item.computation.progressFraction },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(999.dp)),
                                color = barColor,
                                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                            )
                        }
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(2.dp))
                    Button(
                        onClick = {
                            editingBudget = null
                            showEditor = true
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("add_budget_btn"),
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isBn) "ক্যাটাগরি বাজেট যোগ করুন" else "Add a category budget",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = if (isBn) {
                            "বাজেটে শুধুমাত্র খরচ গণনা করা হয়।"
                        } else {
                            "Budgets count expenses only. Transfers are never counted."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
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
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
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
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "${strings.alertThresholdLabel}: $threshold%",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Slider(
                    value = threshold.toFloat(),
                    onValueChange = { threshold = it.roundToInt() },
                    valueRange = 50f..100f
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
                        .height(52.dp)
                        .testTag("budget_save_btn"),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(strings.save)
                }
                if (editingBudget != null) {
                    Spacer(Modifier.height(8.dp))
                    TextButton(
                        onClick = {
                            confirmDeleteId = editingBudget?.entity?.id
                            showEditor = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(strings.delete, color = MaterialTheme.colorScheme.error)
                    }
                }
                Spacer(Modifier.height(18.dp))
            }
        }
    }

    val deleteTarget = confirmDeleteId
    if (deleteTarget != null) {
        AlertDialog(
            onDismissRequest = { confirmDeleteId = null },
            title = { Text(strings.confirmDeleteTitle) },
            text = { Text(strings.delete) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteBudget(deleteTarget)
                        confirmDeleteId = null
                    }
                ) { Text(strings.delete, color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteId = null }) { Text(strings.cancel) }
            }
        )
    }
}
