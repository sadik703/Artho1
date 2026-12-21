package com.example.presentation.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.localization.LocalArthoStrings
import com.example.core.localization.formatMoneyMinor
import com.example.core.localization.formatMonthYear
import com.example.core.localization.resolveCategoryLabel
import com.example.domain.FinanceCalculator
import com.example.domain.model.ArthoLanguage
import com.example.domain.model.TransactionType
import com.example.presentation.ArthoUiState
import com.example.presentation.components.CircleIconButton
import com.example.presentation.components.EmptyStateCard
import com.example.presentation.components.HairlineDivider
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.DeepEmerald
import com.example.ui.theme.LocalArthoColors
import com.example.ui.theme.SoftMint
import java.util.Calendar
import kotlin.math.roundToInt

@Composable
fun InsightsScreen(
    uiState: ArthoUiState,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onCategorySelected: (String) -> Unit,
    onExportMonthCsv: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalArthoStrings.current
    val semantic = LocalArthoColors.current
    val currencyMode = uiState.preferences.currencyDisplayMode
    val language = uiState.preferences.language
    val isBn = language == ArthoLanguage.BN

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
                        contentDescription = "Export CSV",
                        onClick = onExportMonthCsv,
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
                        Text(
                            text = formatMonthYear(uiState.selectedYear, uiState.selectedMonthZeroBased, language),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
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

            // Spending by category horizontal bar chart card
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
                    val topItems = uiState.expenseBreakdown.take(6)
                    val maxMinor = (topItems.maxOfOrNull { it.totalMinor } ?: 1L).coerceAtLeast(1L)
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        color = DeepEmerald
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            topItems.forEachIndexed { idx, item ->
                                val cat = uiState.categoriesById[item.categoryId]
                                val label = resolveCategoryLabel(cat, strings)
                                val ratio = (item.totalMinor.toFloat() / maxMinor.toFloat()).coerceIn(0.04f, 1f)
                                val barColor = if (idx == 0) ChampagneGold else SoftMint.copy(alpha = 0.85f)

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onCategorySelected(item.categoryId) }
                                        .padding(vertical = 2.dp)
                                        .testTag("insight_category_${item.categoryId}"),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SoftMint.copy(alpha = 0.88f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.width(86.dp)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(18.dp)
                                    ) {
                                        Canvas(modifier = Modifier.fillMaxSize()) {
                                            drawRoundRect(
                                                color = barColor,
                                                topLeft = Offset.Zero,
                                                size = Size(size.width * ratio, size.height),
                                                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = formatMoneyMinor(item.totalMinor, currencyMode),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = SoftMint,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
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
