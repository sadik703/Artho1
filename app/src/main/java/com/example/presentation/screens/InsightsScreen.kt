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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.localization.LocalArthoStrings
import com.example.core.localization.formatMoneyMinor
import com.example.core.localization.formatShortMonth
import com.example.core.localization.iconForCategoryKey
import com.example.core.localization.resolveCategoryLabel
import com.example.domain.CategoryBreakdownItem
import com.example.domain.model.TransactionType
import com.example.presentation.ArthoUiState
import com.example.presentation.MonthlySeriesPoint
import com.example.presentation.components.EmptyStateCard
import com.example.presentation.components.MonthSelectorBar
import com.example.ui.theme.LocalArthoColors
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
                        text = strings.insightsTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedButton(
                        onClick = onExportMonthCsv,
                        modifier = Modifier.testTag("insights_export_csv_btn"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("CSV")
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

            // Monthly Income vs Expense Summary Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = strings.monthlyComparison,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = strings.incomeLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = semantic.incomeText
                                )
                                Text(
                                    text = formatMoneyMinor(uiState.monthlyTotals.incomeMinor, currencyMode, TransactionType.INCOME),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = semantic.incomeText,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = strings.expenseLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = semantic.expenseText
                                )
                                Text(
                                    text = formatMoneyMinor(uiState.monthlyTotals.expenseMinor, currencyMode, TransactionType.EXPENSE),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = semantic.expenseText,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "${strings.netCashFlow}: ${formatMoneyMinor(uiState.monthlyTotals.netCashFlowMinor, currencyMode, explicitPlusMinus = true)}",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // 6-Month Cash Flow Bar Chart
            item {
                SixMonthChartCard(
                    series = uiState.sixMonthSeries,
                    title = strings.sixMonthTrend,
                    incomeLabel = strings.incomeLabel,
                    expenseLabel = strings.expenseLabel,
                    language = language
                )
            }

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
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = strings.categoryBreakdown,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = strings.tapCategoryTip,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(14.dp))
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                SpendingDonutChart(
                                    breakdown = uiState.expenseBreakdown,
                                    categoryColorProvider = { catId ->
                                        Color(uiState.categoriesById[catId]?.colorHex ?: 0xFF123D30L)
                                    },
                                    centerLabel = formatMoneyMinor(uiState.monthlyTotals.expenseMinor, currencyMode)
                                )
                            }
                        }
                    }
                }

                items(uiState.expenseBreakdown, key = { it.categoryId }) { item ->
                    val cat = uiState.categoriesById[item.categoryId]
                    val catColor = Color(cat?.colorHex ?: 0xFF123D30L)
                    val pct = (item.percentage * 100f).roundToInt()

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onCategorySelected(item.categoryId) }
                            .testTag("insight_category_${item.categoryId}"),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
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
                                    imageVector = iconForCategoryKey(cat?.iconKey ?: "category"),
                                    contentDescription = resolveCategoryLabel(cat, strings),
                                    tint = catColor,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = resolveCategoryLabel(cat, strings),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "$pct% • ${item.transactionCount} ${strings.transactionsCountLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = formatMoneyMinor(item.totalMinor, currencyMode),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpendingDonutChart(
    breakdown: List<CategoryBreakdownItem>,
    categoryColorProvider: (String) -> Color,
    centerLabel: String
) {
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
    Box(
        modifier = Modifier.size(168.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 24.dp.toPx()
            val inset = strokeWidth / 2f
            val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
            val topLeft = Offset(inset, inset)

            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth)
            )

            var startAngle = -90f
            val gapDegrees = if (breakdown.size > 1) 2.5f else 0f
            breakdown.forEach { item ->
                val sweep = (item.percentage * 360f - gapDegrees).coerceAtLeast(1f)
                drawArc(
                    color = categoryColorProvider(item.categoryId),
                    startAngle = startAngle,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                )
                startAngle += item.percentage * 360f
            }
        }
        Text(
            text = centerLabel,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun SixMonthChartCard(
    series: List<MonthlySeriesPoint>,
    title: String,
    incomeLabel: String,
    expenseLabel: String,
    language: com.example.domain.model.ArthoLanguage
) {
    val semantic = LocalArthoColors.current
    val maxVal = series.maxOfOrNull { maxOf(it.incomeMinor, it.expenseMinor) }?.coerceAtLeast(1L) ?: 1L

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LegendDot(color = semantic.incomeText, label = incomeLabel)
                    LegendDot(color = semantic.expenseText, label = expenseLabel)
                }
            }
            Spacer(Modifier.height(14.dp))
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
            ) {
                val count = series.size.coerceAtLeast(1)
                val groupWidth = size.width / count
                val barWidth = (groupWidth * 0.28f).coerceAtMost(18.dp.toPx())
                val gap = 4.dp.toPx()
                val corner = CornerRadius(4.dp.toPx(), 4.dp.toPx())

                series.forEachIndexed { index, point ->
                    val centerX = groupWidth * index + groupWidth / 2f
                    val incRatio = point.incomeMinor.toFloat() / maxVal.toFloat()
                    val expRatio = point.expenseMinor.toFloat() / maxVal.toFloat()
                    val incHeight = (size.height * incRatio).coerceAtLeast(if (point.incomeMinor > 0) 4.dp.toPx() else 2.dp.toPx())
                    val expHeight = (size.height * expRatio).coerceAtLeast(if (point.expenseMinor > 0) 4.dp.toPx() else 2.dp.toPx())

                    drawRoundRect(
                        color = semantic.incomeText,
                        topLeft = Offset(centerX - barWidth - gap / 2f, size.height - incHeight),
                        size = Size(barWidth, incHeight),
                        cornerRadius = corner
                    )
                    drawRoundRect(
                        color = semantic.expenseText,
                        topLeft = Offset(centerX + gap / 2f, size.height - expHeight),
                        size = Size(barWidth, expHeight),
                        cornerRadius = corner
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                series.forEach { point ->
                    Text(
                        text = formatShortMonth(point.monthZeroBased, language),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
