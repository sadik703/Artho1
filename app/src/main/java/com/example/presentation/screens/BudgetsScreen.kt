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
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.NotificationsActive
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.localization.LocalArthoStrings
import com.example.core.localization.formatMoneyMinor
import com.example.core.localization.formatMonthYear
import com.example.core.localization.formatShortMonth
import com.example.core.localization.resolveCategoryLabel
import com.example.domain.BudgetPeriod
import com.example.domain.FinanceCalculator
import com.example.domain.LedgerTransaction
import com.example.domain.model.ArthoLanguage
import com.example.domain.model.TransactionType
import com.example.presentation.ArthoUiState
import com.example.presentation.BudgetUiItem
import com.example.presentation.components.CategoryIconBadge
import com.example.presentation.components.EmptyStateCard
import com.example.presentation.components.MonthYearPickerDialog
import com.example.ui.theme.LocalArthoColors
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftMint
import java.util.Calendar
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetsScreen(
    uiState: ArthoUiState,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectMonthYear: (year: Int, monthZeroBased: Int) -> Unit = { _, _ -> },
    onSaveBudget: (
        existingId: String?,
        categoryId: String?,
        amountMinor: Long,
        threshold: Int,
        period: BudgetPeriod
    ) -> Unit,
    onDeleteBudget: (String) -> Unit,
    onCopyLastMonthBudgets: () -> Unit = {},
    onEnableBudgetAlerts: () -> Unit = {},
    addBudgetSignal: Int = 0,
    onAddBudgetSignalConsumed: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalArthoStrings.current
    val semantic = LocalArthoColors.current
    val currencyMode = uiState.preferences.currencyDisplayMode
    val language = uiState.preferences.language
    val isBn = language == ArthoLanguage.BN

    var activePeriod by remember { mutableStateOf(BudgetPeriod.MONTHLY) }
    var selectedWeekAnchorMillis by remember { mutableLongStateOf(FinanceCalculator.weekBounds(System.currentTimeMillis()).first) }
    var showEditor by remember { mutableStateOf(false) }
    var showMonthYearPicker by remember { mutableStateOf(false) }
    var editingBudget by remember { mutableStateOf<BudgetUiItem?>(null) }
    var confirmDeleteId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(addBudgetSignal) {
        if (addBudgetSignal > 0) {
            editingBudget = null
            showEditor = true
            onAddBudgetSignalConsumed()
        }
    }

    val weeklyBudgetsRaw = remember(uiState.budgets) {
        uiState.budgets.filter { it.period == BudgetPeriod.WEEKLY }
    }
    val monthlyBudgets = remember(uiState.budgets) {
        uiState.budgets.filter { it.period == BudgetPeriod.MONTHLY }
    }

    // Recompute weekly budgets against whichever week the user is viewing (defaults to this week)
    val ledgerTransactions = remember(uiState.allTransactions) {
        uiState.allTransactions.map {
            LedgerTransaction(
                id = it.id,
                type = TransactionType.fromRaw(it.type),
                amountMinor = it.amountMinor,
                currencyCode = it.currencyCode,
                categoryId = it.categoryId,
                transactionDateMillis = it.transactionDateMillis,
                note = it.note,
                updatedAtMillis = it.updatedAtMillis
            )
        }
    }
    val selectedWeekBounds = remember(selectedWeekAnchorMillis) { FinanceCalculator.weekBounds(selectedWeekAnchorMillis) }
    val selectedWeekExpenseMinor = remember(ledgerTransactions, selectedWeekBounds) {
        ledgerTransactions.filter {
            it.type == TransactionType.EXPENSE &&
                it.transactionDateMillis in selectedWeekBounds.first until selectedWeekBounds.second
        }.sumOf { it.amountMinor }
    }
    val weeklyBudgets = remember(weeklyBudgetsRaw, ledgerTransactions, selectedWeekBounds) {
        weeklyBudgetsRaw.map { item ->
            val comp = FinanceCalculator.calculateBudgetUsage(
                budgetId = item.entity.id,
                categoryId = item.rawCategoryId,
                limitMinor = item.entity.amountMinor,
                alertThresholdPercent = item.entity.alertThresholdPercent,
                transactions = ledgerTransactions,
                monthStartMillis = selectedWeekBounds.first,
                monthEndMillisExclusive = selectedWeekBounds.second
            )
            item.copy(computation = comp)
        }
    }

    val activeBudgets = if (activePeriod == BudgetPeriod.WEEKLY) weeklyBudgets else monthlyBudgets
    val overallBudget = activeBudgets.firstOrNull { it.rawCategoryId == null }
    val categoryBudgets = activeBudgets.filter { it.rawCategoryId != null }

    val otherOverallBudget = if (activePeriod == BudgetPeriod.WEEKLY) {
        monthlyBudgets.firstOrNull { it.rawCategoryId == null }
    } else {
        weeklyBudgets.firstOrNull { it.rawCategoryId == null }
    }

    val totalLimitMinor = overallBudget?.entity?.amountMinor
        ?: categoryBudgets.sumOf { it.entity.amountMinor }
    val totalUsedMinor = overallBudget?.computation?.usedMinor
        ?: if (activePeriod == BudgetPeriod.WEEKLY) selectedWeekExpenseMinor else uiState.monthlyTotals.expenseMinor
    val totalLeftMinor = (totalLimitMinor - totalUsedMinor).coerceAtLeast(0L)
    val isHeroOver = totalLimitMinor > 0L && totalUsedMinor > totalLimitMinor
    val heroProgress = if (totalLimitMinor > 0L) {
        (totalUsedMinor.toFloat() / totalLimitMinor.toFloat()).coerceIn(0f, 1f)
    } else 0f

    val daysInMonth = remember(uiState.selectedYear, uiState.selectedMonthZeroBased) {
        Calendar.getInstance().apply {
            set(Calendar.YEAR, uiState.selectedYear)
            set(Calendar.MONTH, uiState.selectedMonthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
        }.getActualMaximum(Calendar.DAY_OF_MONTH)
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Bold title + period subtitle with prev/next arrows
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
                        if (activePeriod == BudgetPeriod.WEEKLY) {
                            Text(
                                text = formatBudgetWeekRange(selectedWeekBounds.first, selectedWeekBounds.second - 1L, language),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Row(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { showMonthYearPicker = true }
                                    .padding(vertical = 4.dp, horizontal = 2.dp)
                                    .testTag("budget_month_label_btn"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = formatMonthYear(uiState.selectedYear, uiState.selectedMonthZeroBased, language),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = if (isBn) "মাস বাছাই করুন" else "Choose month",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                if (activePeriod == BudgetPeriod.WEEKLY) {
                                    selectedWeekAnchorMillis = shiftBudgetWeek(selectedWeekAnchorMillis, -1)
                                } else {
                                    onPrevMonth()
                                }
                            },
                            modifier = Modifier.testTag("budget_prev_period_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous period")
                        }
                        IconButton(
                            onClick = {
                                if (activePeriod == BudgetPeriod.WEEKLY) {
                                    selectedWeekAnchorMillis = shiftBudgetWeek(selectedWeekAnchorMillis, 1)
                                } else {
                                    onNextMonth()
                                }
                            },
                            modifier = Modifier.testTag("budget_next_period_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next period")
                        }
                    }
                }
            }

            // Segmented toggle: Weekly | Monthly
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
                        listOf(
                            BudgetPeriod.WEEKLY to strings.granularityWeekly,
                            BudgetPeriod.MONTHLY to strings.granularityMonthly
                        ).forEach { (period, label) ->
                            val selected = activePeriod == period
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
                                    .clickable { activePeriod = period }
                                    .testTag("budget_period_${period.name.lowercase()}"),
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
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Deep emerald hero limit card (Daily or Monthly)
            if (activeBudgets.isNotEmpty()) {
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .clickable {
                                editingBudget = overallBudget
                                showEditor = true
                            },
                        shape = RoundedCornerShape(24.dp),
                        color = Color.Transparent
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.linearGradient(
                                        listOf(semantic.heroStart, semantic.heroEnd)
                                    )
                                )
                                .padding(22.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (activePeriod == BudgetPeriod.WEEKLY) {
                                        if (isBn) "সাপ্তাহিক সীমা" else "Weekly limit"
                                    } else {
                                        if (isBn) "মাসিক সীমা" else "Monthly limit"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SoftMint.copy(alpha = 0.85f)
                                )
                                if (otherOverallBudget != null) {
                                    Surface(
                                        onClick = {
                                            activePeriod = if (activePeriod == BudgetPeriod.WEEKLY) {
                                                BudgetPeriod.MONTHLY
                                            } else {
                                                BudgetPeriod.WEEKLY
                                            }
                                        },
                                        shape = RoundedCornerShape(999.dp),
                                        color = PureWhite.copy(alpha = 0.14f)
                                    ) {
                                        val hint = if (activePeriod == BudgetPeriod.WEEKLY) {
                                            "${strings.granularityMonthly}: ${formatMoneyMinor(otherOverallBudget.entity.amountMinor, currencyMode)}"
                                        } else {
                                            "${strings.granularityWeekly}: ${formatMoneyMinor(otherOverallBudget.entity.amountMinor, currencyMode)}"
                                        }
                                        Text(
                                            text = hint,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = semantic.goldAccent,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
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
                                color = if (isHeroOver) semantic.expenseText else PureWhite,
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
                                    text = if (isHeroOver) {
                                        "${strings.overBudgetLabel} ${formatMoneyMinor(totalUsedMinor - totalLimitMinor, currencyMode)}"
                                    } else {
                                        "${strings.remainingLabel} ${formatMoneyMinor(totalLeftMinor, currencyMode)}"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isHeroOver) semantic.goldAccent else SoftMint.copy(alpha = 0.92f),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            if (activeBudgets.isNotEmpty() && !uiState.preferences.budgetAlertsEnabled) {
                item(key = "budget_alerts_prompt") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = strings.budgetAlertsTitle,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = strings.budgetAlertsBannerTitle,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = onEnableBudgetAlerts,
                                modifier = Modifier.testTag("budgets_enable_alerts_btn")
                            ) {
                                Text(
                                    text = strings.budgetAlertsEnableCta,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            if (activeBudgets.isEmpty()) {
                item {
                    val monthlyOverall = monthlyBudgets.firstOrNull { it.rawCategoryId == null }
                    val paceTip = if (activePeriod == BudgetPeriod.WEEKLY && monthlyOverall != null) {
                        val weeklyPaceMinor = (monthlyOverall.entity.amountMinor * 7L) / daysInMonth.coerceAtLeast(1)
                        val paceStr = formatMoneyMinor(weeklyPaceMinor, currencyMode)
                        if (isBn) {
                            "আপনার মাসিক বাজেট অনুযায়ী প্রস্তাবিত সাপ্তাহিক সীমা প্রায় $paceStr/সপ্তাহ।"
                        } else {
                            "Suggested from your monthly budget: about $paceStr/week."
                        }
                    } else {
                        if (activePeriod == BudgetPeriod.WEEKLY) {
                            if (isBn) "প্রতি সপ্তাহের খরচের একটি সীমা নির্ধারণ করুন, যেমন খাবার বা যাতায়াত।"
                            else "Set a weekly spending cap overall or for categories like Food and Transport."
                        } else {
                            strings.noBudgetsTip
                        }
                    }
                    EmptyStateCard(
                        icon = Icons.Rounded.PieChart,
                        title = if (activePeriod == BudgetPeriod.WEEKLY) {
                            if (isBn) "কোনো সাপ্তাহিক বাজেট নেই" else "No weekly budgets set"
                        } else {
                            strings.noBudgetsYet
                        },
                        tip = paceTip,
                        actionLabel = if (activePeriod == BudgetPeriod.WEEKLY) {
                            if (isBn) "সাপ্তাহিক বাজেট যোগ করুন" else "Add weekly budget"
                        } else {
                            if (isBn) "মাসিক বাজেট যোগ করুন" else "Add monthly budget"
                        },
                        onActionClick = {
                            editingBudget = null
                            showEditor = true
                        },
                        actionTestTag = "empty_add_budget_btn"
                    )
                    if (activePeriod == BudgetPeriod.MONTHLY) {
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onCopyLastMonthBudgets,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("budget_copy_last_month_btn"),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isBn) "গত মাসের বাজেট কপি করুন" else "Copy from last month",
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            } else {
                if (categoryBudgets.isNotEmpty()) {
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
                            item.computation.isWarning -> semantic.goldAccent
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
                            text = if (activePeriod == BudgetPeriod.WEEKLY) {
                                if (isBn) "সাপ্তাহিক বাজেট যোগ করুন" else "Add a weekly budget"
                            } else {
                                if (isBn) "ক্যাটাগরি বাজেট যোগ করুন" else "Add a category budget"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    if (activePeriod == BudgetPeriod.MONTHLY) {
                        Spacer(modifier = Modifier.height(8.dp))
                        TextButton(
                            onClick = onCopyLastMonthBudgets,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("budget_copy_last_month_footer_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isBn) "গত মাসের বাকি বাজেট কপি করুন" else "Copy missing budgets from last month",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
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

    if (showMonthYearPicker) {
        MonthYearPickerDialog(
            selectedYear = uiState.selectedYear,
            selectedMonthZeroBased = uiState.selectedMonthZeroBased,
            language = language,
            onDismiss = { showMonthYearPicker = false },
            onSelect = onSelectMonthYear
        )
    }

    if (showEditor) {
        val expenseCategories = remember(uiState.categories) {
            uiState.categories.filter { it.type == TransactionType.EXPENSE.name && !it.isArchived }
        }
        var editorPeriod by remember(editingBudget, activePeriod) {
            mutableStateOf(editingBudget?.period ?: activePeriod)
        }
        var selectedCategoryId by remember(editingBudget) {
            mutableStateOf(editingBudget?.rawCategoryId)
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

                // Weekly / Monthly period selector inside editor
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
                        listOf(
                            BudgetPeriod.WEEKLY to strings.granularityWeekly,
                            BudgetPeriod.MONTHLY to strings.granularityMonthly
                        ).forEach { (period, label) ->
                            val selected = editorPeriod == period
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
                                    .clickable { editorPeriod = period }
                                    .testTag("budget_editor_period_${period.name.lowercase()}"),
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
                                    }
                                )
                            }
                        }
                    }
                }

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
                        label = {
                            Text(
                                if (editorPeriod == BudgetPeriod.WEEKLY) {
                                    if (isBn) "মোট সাপ্তাহিক বাজেট" else "Overall Weekly"
                                } else {
                                    strings.overallMonthlyBudget
                                }
                            )
                        }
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
                    label = {
                        Text(
                            if (editorPeriod == BudgetPeriod.WEEKLY) {
                                if (isBn) "সাপ্তাহিক সীমা" else "Weekly limit"
                            } else {
                                strings.budgetLimitLabel
                            }
                        )
                    },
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
                            onSaveBudget(
                                editingBudget?.entity?.id,
                                selectedCategoryId,
                                minor,
                                threshold,
                                editorPeriod
                            )
                            activePeriod = editorPeriod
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
            text = { Text(strings.confirmDeleteBudgetMsg) },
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

private fun shiftBudgetWeek(weekAnchorMillis: Long, deltaWeeks: Int): Long =
    Calendar.getInstance().apply {
        timeInMillis = weekAnchorMillis
        add(Calendar.DAY_OF_YEAR, deltaWeeks * 7)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

private fun formatBudgetWeekRange(startMillis: Long, endInclusiveMillis: Long, language: ArthoLanguage): String {
    val sCal = Calendar.getInstance().apply { timeInMillis = startMillis }
    val eCal = Calendar.getInstance().apply { timeInMillis = endInclusiveMillis }
    val sText = "${formatShortMonth(sCal.get(Calendar.MONTH), language)} ${sCal.get(Calendar.DAY_OF_MONTH)}"
    val eText = "${formatShortMonth(eCal.get(Calendar.MONTH), language)} ${eCal.get(Calendar.DAY_OF_MONTH)}"
    return "$sText – $eText"
}
