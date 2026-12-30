package com.example.presentation.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.localization.LocalArthoStrings
import com.example.core.localization.formatMoneyMinor
import com.example.core.localization.formatMonthYear
import com.example.core.localization.resolveCategoryLabel
import com.example.data.local.CategoryEntity
import com.example.domain.CategoryBreakdownItem
import com.example.domain.FinanceCalculator
import com.example.domain.model.ArthoLanguage
import com.example.domain.model.CurrencyDisplayMode
import com.example.domain.model.TransactionType
import com.example.presentation.ArthoUiState
import com.example.presentation.components.CashFlowGraphCard
import com.example.presentation.components.CircleIconButton
import com.example.presentation.components.EmptyStateCard
import com.example.presentation.components.HairlineDivider
import com.example.presentation.components.MonthYearPickerDialog
import com.example.ui.theme.LocalArthoColors
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InsightsScreen(
    uiState: ArthoUiState,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectMonthYear: (year: Int, monthZeroBased: Int) -> Unit = { _, _ -> },
    onCategorySelected: (String) -> Unit,
    onExportMonthCsv: () -> Unit,
    onExportMonthPdf: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalArthoStrings.current
    val semantic = LocalArthoColors.current
    val currencyMode = uiState.preferences.currencyDisplayMode
    val language = uiState.preferences.language
    val isBn = language == ArthoLanguage.BN
    var showMonthYearPicker by remember { mutableStateOf(false) }
    var showExportSheet by remember { mutableStateOf(false) }

    // Compute previous month totals for delta comparison card
    val prevTotals = remember(uiState.allTransactions, uiState.selectedYear, uiState.selectedMonthZeroBased) {
        val c = Calendar.getInstance().apply {
            set(Calendar.YEAR, uiState.selectedYear)
            set(Calendar.MONTH, uiState.selectedMonthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, -1)
        }
        val prevYear = c.get(Calendar.YEAR)
        val prevMonth = c.get(Calendar.MONTH)
        val (s, e) = FinanceCalculator.monthBounds(prevYear, prevMonth)
        val income = uiState.allTransactions.filter {
            it.type == TransactionType.INCOME.name && it.transactionDateMillis in s until e
        }.sumOf { it.amountMinor }
        val expense = uiState.allTransactions.filter {
            it.type == TransactionType.EXPENSE.name && it.transactionDateMillis in s until e
        }.sumOf { it.amountMinor }
        Triple(prevMonth, income, expense)
    }
    val prevMonthName = formatMonthYear(
        year = if (uiState.selectedMonthZeroBased == 0) uiState.selectedYear - 1 else uiState.selectedYear,
        monthZeroBased = prevTotals.first,
        language = language
    ).substringBefore(" ")

    val unitSuffix = if (currencyMode == com.example.domain.model.CurrencyDisplayMode.SYMBOL) "৳" else "BDT"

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
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.insightsTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.ExtraBold
                    )
                    CircleIconButton(
                        icon = Icons.Rounded.Download,
                        contentDescription = if (isBn) "রিপোর্ট এক্সপোর্ট" else "Export report",
                        onClick = { showExportSheet = true },
                        testTag = "insights_export_csv_btn"
                    )
                }
            }

            // White pill month selector matching Insights_d27b9822.png
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onPrevMonth) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous month")
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { showMonthYearPicker = true }
                                .padding(horizontal = 8.dp, vertical = 10.dp)
                                .testTag("insights_month_label_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = formatMonthYear(uiState.selectedYear, uiState.selectedMonthZeroBased, language),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(onClick = onNextMonth) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next month")
                        }
                    }
                }
            }

            // 3 compact white metric cards (Income, Expenses, Net)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricPillCard(
                        label = "${strings.incomeLabel} ($unitSuffix)",
                        value = formatMoneyMinor(uiState.monthlyTotals.incomeMinor, currencyMode).removePrefix("৳").removePrefix("BDT ").trim(),
                        valueColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    MetricPillCard(
                        label = "${strings.expenseLabel} ($unitSuffix)",
                        value = formatMoneyMinor(uiState.monthlyTotals.expenseMinor, currencyMode).removePrefix("৳").removePrefix("BDT ").trim(),
                        valueColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    MetricPillCard(
                        label = "${if (isBn) "নিট" else "Net"} ($unitSuffix)",
                        value = formatMoneyMinor(uiState.monthlyTotals.netCashFlowMinor, currencyMode, explicitPlusMinus = uiState.monthlyTotals.netCashFlowMinor < 0).removePrefix("৳").removePrefix("BDT ").trim(),
                        valueColor = if (uiState.monthlyTotals.netCashFlowMinor >= 0) MaterialTheme.colorScheme.primary else semantic.expenseText,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Interactive Daily / Weekly / Monthly signed cash flow graph (can go negative!)
            item {
                CashFlowGraphCard(
                    allTransactions = uiState.allTransactions,
                    selectedYear = uiState.selectedYear,
                    selectedMonthZeroBased = uiState.selectedMonthZeroBased,
                    currencyMode = currencyMode,
                    language = language
                )
            }

            // Spending by category interactive circular donut chart card
            if (uiState.expenseBreakdown.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.Assessment,
                        title = strings.categoryBreakdown,
                        tip = strings.noInsightsData
                    )
                }
            } else {
                item {
                    Text(
                        text = if (isBn) "ক্যাটাগরি অনুযায়ী খরচ" else "Spending by category",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                item {
                    InteractiveCategoryDonutCard(
                        items = uiState.expenseBreakdown,
                        categoriesById = uiState.categoriesById,
                        totalExpenseMinor = uiState.monthlyTotals.expenseMinor,
                        currencyMode = currencyMode,
                        isBn = isBn,
                        resetKey = "${uiState.selectedYear}-${uiState.selectedMonthZeroBased}",
                        onViewCategoryTransactions = onCategorySelected
                    )
                }

                // Compared with previous month card
                item {
                    Text(
                        text = if (isBn) "$prevMonthName-এর সাথে তুলনা" else "Compared with $prevMonthName",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                item {
                    val expenseDelta = computeDeltaPercent(prevTotals.third, uiState.monthlyTotals.expenseMinor)
                    val incomeDelta = computeDeltaPercent(prevTotals.second, uiState.monthlyTotals.incomeMinor)
                    val topCat = uiState.expenseBreakdown.firstOrNull()

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 6.dp)
                        ) {
                            ComparisonRow(
                                label = strings.expenseLabel,
                                value = expenseDelta,
                                valueColor = if (expenseDelta.startsWith("+")) semantic.expenseText else MaterialTheme.colorScheme.onSurface
                            )
                            HairlineDivider()
                            ComparisonRow(
                                label = strings.incomeLabel,
                                value = incomeDelta,
                                valueColor = if (incomeDelta.startsWith("+")) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                            if (topCat != null) {
                                HairlineDivider()
                                ComparisonRow(
                                    label = resolveCategoryLabel(uiState.categoriesById[topCat.categoryId], strings),
                                    value = "${(topCat.percentage * 100f).roundToInt()}%",
                                    valueColor = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = if (isBn) {
                            "আপনার রেকর্ড করা লেনদেনের ভিত্তিতে।"
                        } else {
                            "Based on the transactions you recorded."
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

    if (showExportSheet) {
        val exportSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showExportSheet = false },
            sheetState = exportSheetState,
            contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
            modifier = Modifier.statusBarsPadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (isBn) "মাসিক রিপোর্ট এক্সপোর্ট" else "Export monthly report",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = formatMonthYear(uiState.selectedYear, uiState.selectedMonthZeroBased, language),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    onClick = {
                        showExportSheet = false
                        onExportMonthPdf()
                    },
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("insights_export_pdf_option")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PictureAsPdf,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isBn) "PDF মাসিক বিবরণী" else "PDF Monthly Statement",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (isBn) {
                                    "সারাংশ, ক্যাটাগরি বার ও সব লেনদেনের পরিচ্ছন্ন রিপোর্ট"
                                } else {
                                    "Clean printable summary with breakdown & ledger"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Surface(
                    onClick = {
                        showExportSheet = false
                        onExportMonthCsv()
                    },
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("insights_export_csv_option")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.TableChart,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isBn) "CSV স্প্রেডশিট" else "CSV Spreadsheet",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (isBn) {
                                    "Excel বা Google Sheets এ খোলার উপযোগী"
                                } else {
                                    "Raw entries ready for Excel or Google Sheets"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun MetricPillCard(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ComparisonRow(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = valueColor
        )
    }
}

private fun computeDeltaPercent(previousMinor: Long, currentMinor: Long): String {
    if (previousMinor <= 0L) {
        return if (currentMinor > 0L) "New" else "0%"
    }
    val pct = (((currentMinor - previousMinor).toFloat() / previousMinor.toFloat()) * 100f).roundToInt()
    return when {
        pct > 0 -> "+$pct%"
        else -> "$pct%"
    }
}

@Composable
private fun InteractiveCategoryDonutCard(
    items: List<CategoryBreakdownItem>,
    categoriesById: Map<String, CategoryEntity>,
    totalExpenseMinor: Long,
    currencyMode: CurrencyDisplayMode,
    isBn: Boolean,
    resetKey: String,
    onViewCategoryTransactions: (String) -> Unit
) {
    val strings = LocalArthoStrings.current
    var selectedCategoryId by remember(resetKey) { mutableStateOf<String?>(null) }

    val fallbackPalette = listOf(
        Color(0xFF113D31),
        Color(0xFFD4B46A),
        Color(0xFF0369A1),
        Color(0xFFA6402F),
        Color(0xFF6D28D9),
        Color(0xFF0F766E)
    )

    val slices = remember(items, categoriesById, totalExpenseMinor) {
        val total = items.sumOf { it.totalMinor }.coerceAtLeast(1L).toFloat()
        var startDeg = -90f
        items.mapIndexed { index, item ->
            val sweep = (item.totalMinor.toFloat() / total) * 360f
            val color = categoriesById[item.categoryId]?.let { Color(it.colorHex) }
                ?: fallbackPalette[index % fallbackPalette.size]
            val start = startDeg
            startDeg += sweep
            Triple(item, color, start to sweep)
        }
    }

    val selectedItem = remember(selectedCategoryId, items) {
        items.find { it.categoryId == selectedCategoryId }
    }

    // Animate stroke weights smoothly when user taps a slice or legend item
    val animatedStrokeMultipliers = slices.map { (item, _, _) ->
        val isSelected = selectedCategoryId == item.categoryId
        val target = when {
            selectedCategoryId == null -> 1f
            isSelected -> 1.28f
            else -> 0.88f
        }
        animateFloatAsState(
            targetValue = target,
            animationSpec = tween(durationMillis = 220),
            label = "sliceStroke_${item.categoryId}"
        ).value
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(220.dp)
                    .pointerInput(slices) {
                        detectTapGestures { offset ->
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val dx = offset.x - center.x
                            val dy = offset.y - center.y
                            val dist = hypot(dx, dy)
                            val outerRadius = minOf(size.width, size.height) / 2f
                            val innerRadius = outerRadius * 0.56f
                            if (dist < innerRadius) {
                                // Tap center hole to clear selection
                                selectedCategoryId = null
                            } else if (dist <= outerRadius + 16f) {
                                var angleDeg = (atan2(dy, dx) * (180.0 / PI)).toFloat()
                                if (angleDeg < -90f) angleDeg += 360f
                                val hit = slices.find { (_, _, span) ->
                                    val (start, sweep) = span
                                    angleDeg >= start && angleDeg <= start + sweep
                                }?.first
                                if (hit != null) {
                                    selectedCategoryId = if (selectedCategoryId == hit.categoryId) {
                                        null
                                    } else {
                                        hit.categoryId
                                    }
                                }
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val baseStroke = 26.dp.toPx()
                    val diameter = minOf(size.width, size.height) - baseStroke * 1.4f
                    val topLeft = Offset(
                        (size.width - diameter) / 2f,
                        (size.height - diameter) / 2f
                    )
                    val arcSize = Size(diameter, diameter)
                    val gapDegrees = if (slices.size > 1) 2.2f else 0f

                    slices.forEachIndexed { idx, (item, color, span) ->
                        val (startAngle, sweepAngle) = span
                        val isSelected = selectedCategoryId == item.categoryId
                        val alpha = when {
                            selectedCategoryId == null -> 1f
                            isSelected -> 1f
                            else -> 0.36f
                        }
                        val adjustedSweep = (sweepAngle - gapDegrees).coerceAtLeast(1.5f)
                        drawArc(
                            color = color.copy(alpha = alpha),
                            startAngle = startAngle + gapDegrees / 2f,
                            sweepAngle = adjustedSweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(
                                width = baseStroke * animatedStrokeMultipliers[idx],
                                cap = StrokeCap.Butt
                            )
                        )
                    }
                }

                // Center readout updates live when user taps any slice
                Column(
                    modifier = Modifier.padding(horizontal = 36.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (selectedItem != null) {
                        val cat = categoriesById[selectedItem.categoryId]
                        val pct = (selectedItem.percentage * 100f).roundToInt()
                        Text(
                            text = resolveCategoryLabel(cat, strings),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = formatMoneyMinor(selectedItem.totalMinor, currencyMode),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "$pct%",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = cat?.let { Color(it.colorHex) } ?: MaterialTheme.colorScheme.primary
                        )
                    } else {
                        Text(
                            text = if (isBn) "মোট খরচ" else "Total spent",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = formatMoneyMinor(totalExpenseMinor, currencyMode),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = if (isBn) "${items.size}টি ক্যাটাগরি" else "${items.size} categories",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (selectedItem != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    onClick = { onViewCategoryTransactions(selectedItem.categoryId) },
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.testTag("donut_view_tx_btn")
                ) {
                    Text(
                        text = if (isBn) "লেনদেন দেখুন" else "View transactions",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            } else {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (isBn) "বিস্তারিত দেখতে বৃত্তে ট্যাপ করুন" else "Tap a slice to explore",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            HairlineDivider()
            Spacer(modifier = Modifier.height(6.dp))

            // Interactive legend list synced with the circle chart
            slices.forEach { (item, color, _) ->
                val cat = categoriesById[item.categoryId]
                val label = resolveCategoryLabel(cat, strings)
                val pct = (item.percentage * 100f).roundToInt()
                val isSelected = selectedCategoryId == item.categoryId

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (isSelected) color.copy(alpha = 0.10f)
                            else Color.Transparent
                        )
                        .clickable {
                            if (isSelected) {
                                onViewCategoryTransactions(item.categoryId)
                            } else {
                                selectedCategoryId = item.categoryId
                            }
                        }
                        .padding(horizontal = 10.dp, vertical = 10.dp)
                        .testTag("insight_category_${item.categoryId}"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(color)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "$pct%",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(end = 10.dp)
                    )
                    Text(
                        text = formatMoneyMinor(item.totalMinor, currencyMode),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                }
            }
        }
    }
}


