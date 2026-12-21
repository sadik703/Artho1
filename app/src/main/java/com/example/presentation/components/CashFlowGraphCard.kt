package com.example.presentation.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.localization.LocalArthoStrings
import com.example.core.localization.formatMoneyMinor
import com.example.core.localization.formatShortMonth
import com.example.data.local.TransactionEntity
import com.example.domain.CashFlowGranularity
import com.example.domain.CashFlowPoint
import com.example.domain.FinanceCalculator
import com.example.domain.LedgerTransaction
import com.example.domain.model.ArthoLanguage
import com.example.domain.model.CurrencyDisplayMode
import com.example.domain.model.TransactionType
import com.example.ui.theme.LocalArthoColors
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun CashFlowGraphCard(
    allTransactions: List<TransactionEntity>,
    selectedYear: Int,
    selectedMonthZeroBased: Int,
    currencyMode: CurrencyDisplayMode,
    language: ArthoLanguage,
    modifier: Modifier = Modifier
) {
    val strings = LocalArthoStrings.current
    val semantic = LocalArthoColors.current
    val isBn = language == ArthoLanguage.BN

    var granularity by remember { mutableStateOf(CashFlowGranularity.DAILY) }
    var cumulativeMode by remember { mutableStateOf(false) }

    val ledgerTransactions = remember(allTransactions) {
        allTransactions.map {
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

    val series = remember(
        ledgerTransactions,
        granularity,
        selectedYear,
        selectedMonthZeroBased
    ) {
        FinanceCalculator.calculateCashFlowSeries(
            transactions = ledgerTransactions,
            granularity = granularity,
            anchorYear = selectedYear,
            anchorMonthZeroBased = selectedMonthZeroBased
        )
    }

    var selectedIndex by remember(granularity, selectedYear, selectedMonthZeroBased) {
        mutableStateOf<Int?>(null)
    }

    val values = remember(series, cumulativeMode) {
        series.map { pt -> if (cumulativeMode) pt.cumulativeNetMinor else pt.netMinor }
    }

    val hasAnyActivity = remember(series) {
        series.any { it.incomeMinor != 0L || it.expenseMinor != 0L }
    }

    val activePoint = selectedIndex?.let { series.getOrNull(it) }
    val headlineAmountMinor = when {
        activePoint != null -> if (cumulativeMode) activePoint.cumulativeNetMinor else activePoint.netMinor
        cumulativeMode -> series.lastOrNull()?.cumulativeNetMinor ?: 0L
        else -> series.sumOf { it.netMinor }
    }
    val headlineIncomeMinor = activePoint?.incomeMinor ?: series.sumOf { it.incomeMinor }
    val headlineExpenseMinor = activePoint?.expenseMinor ?: series.sumOf { it.expenseMinor }
    val headlineCaption = when {
        activePoint != null -> formatPointRangeLabel(activePoint, granularity, language)
        else -> when (granularity) {
            CashFlowGranularity.DAILY -> if (isBn) "গত ১৪ দিন" else "Last 14 days"
            CashFlowGranularity.WEEKLY -> if (isBn) "গত ৮ সপ্তাহ" else "Last 8 weeks"
            CashFlowGranularity.MONTHLY -> if (isBn) "গত ৬ মাস" else "Last 6 months"
        }
    }

    val positiveColor = semantic.incomeText
    val negativeColor = semantic.expenseText
    val neutralColor = MaterialTheme.colorScheme.onSurfaceVariant

    val (statusText, statusColor, statusBg) = when {
        headlineAmountMinor > 0L -> Triple(strings.positiveLabel, positiveColor, semantic.incomeBackground)
        headlineAmountMinor < 0L -> Triple(strings.negativeLabel, negativeColor, semantic.expenseBackground)
        else -> Triple(strings.evenLabel, neutralColor, MaterialTheme.colorScheme.surfaceContainerHigh)
    }

    // Smooth entry/update animation when switching granularity or Net/Running mode
    val revealProgress by animateFloatAsState(
        targetValue = if (hasAnyActivity) 1f else 0.99f,
        animationSpec = tween(durationMillis = 360),
        label = "cashflow_reveal"
    )

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header row: Title + Net / Running toggle pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.cashFlowTrendTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Row(
                        modifier = Modifier.padding(3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ModeChip(
                            label = strings.modePeriod,
                            selected = !cumulativeMode,
                            onClick = { cumulativeMode = false },
                            testTag = "cashflow_mode_net"
                        )
                        ModeChip(
                            label = strings.modeCumulative,
                            selected = cumulativeMode,
                            onClick = { cumulativeMode = true },
                            testTag = "cashflow_mode_running"
                        )
                    }
                }
            }

            // Segmented timeframe selector: Daily | Weekly | Monthly (48dp touch height)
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
                    options.forEach { (item, label) ->
                        val isSelected = granularity == item
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .height(42.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primary
                                    else Color.Transparent
                                )
                                .clickable {
                                    granularity = item
                                    selectedIndex = null
                                }
                                .testTag("cashflow_granularity_${item.name.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) {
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

            // Live readout header (shows selected point or timeframe total)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = headlineCaption,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = statusBg
                    ) {
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = statusColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                Text(
                    text = formatMoneyMinor(
                        amountMinor = headlineAmountMinor,
                        currencyMode = currencyMode,
                        explicitPlusMinus = headlineAmountMinor != 0L
                    ),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = when {
                        headlineAmountMinor > 0L -> positiveColor
                        headlineAmountMinor < 0L -> negativeColor
                        else -> MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("cashflow_headline_value")
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(positiveColor)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "${strings.incomeLabel}: ${
                                formatMoneyMinor(
                                    headlineIncomeMinor,
                                    currencyMode,
                                    signedType = TransactionType.INCOME
                                )
                            }",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(negativeColor)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "${strings.expenseLabel}: ${
                                formatMoneyMinor(
                                    headlineExpenseMinor,
                                    currencyMode,
                                    signedType = TransactionType.EXPENSE
                                )
                            }",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Variable Signed Graph (above zero = emerald, below zero = coral)
            val maxVal = values.maxOrNull()?.coerceAtLeast(0L) ?: 0L
            val minVal = values.minOrNull()?.coerceAtMost(0L) ?: 0L
            val rawSpan = (maxVal - minVal).coerceAtLeast(1L)
            // Add comfortable headroom so peaks and valleys never touch the edge
            val axisMax = if (maxVal == 0L && minVal == 0L) 100_00L else maxVal + (rawSpan * 0.14).toLong()
            val axisMin = if (maxVal == 0L && minVal == 0L) -100_00L else minVal - (rawSpan * 0.14).toLong()
            val axisSpan = (axisMax - axisMin).coerceAtLeast(1L)
            val zeroFractionFromTop = (axisMax.toFloat() / axisSpan.toFloat()).coerceIn(0f, 1f)

            val outlineColor = MaterialTheme.colorScheme.outline
            val surfaceColor = MaterialTheme.colorScheme.surface

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(196.dp),
                verticalAlignment = Alignment.Top
            ) {
                // Compact left Y-axis scale labels (+max, 0, -min)
                Column(
                    modifier = Modifier
                        .width(46.dp)
                        .height(172.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = if (hasAnyActivity) formatCompactSigned(maxVal, currencyMode) else "+",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (maxVal > 0L) positiveColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                    Text(
                        text = "0",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (hasAnyActivity) formatCompactSigned(minVal, currencyMode) else "-",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (minVal < 0L) negativeColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(172.dp)
                            .pointerInput(series) {
                                detectTapGestures { offset ->
                                    if (series.isEmpty()) return@detectTapGestures
                                    val idx = nearestIndex(offset.x, size.width.toFloat(), series.size)
                                    selectedIndex = if (selectedIndex == idx) null else idx
                                }
                            }
                            .pointerInput(series) {
                                detectHorizontalDragGestures { change, _ ->
                                    if (series.isEmpty()) return@detectHorizontalDragGestures
                                    change.consume()
                                    val idx = nearestIndex(change.position.x, size.width.toFloat(), series.size)
                                    selectedIndex = idx
                                }
                            }
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val w = size.width
                            val h = size.height
                            val topPad = 10.dp.toPx()
                            val bottomPad = 10.dp.toPx()
                            val plotH = (h - topPad - bottomPad).coerceAtLeast(1f)
                            val horizPad = 6.dp.toPx()
                            val plotW = (w - horizPad * 2f).coerceAtLeast(1f)

                            fun yFor(value: Long): Float {
                                val normalized = (axisMax - value).toFloat() / axisSpan.toFloat()
                                return topPad + normalized * plotH
                            }

                            val zeroY = topPad + zeroFractionFromTop * plotH

                            // Subtle horizontal guide lines
                            drawLine(
                                color = outlineColor.copy(alpha = 0.25f),
                                start = Offset(0f, topPad),
                                end = Offset(w, topPad),
                                strokeWidth = 1.dp.toPx()
                            )
                            drawLine(
                                color = outlineColor.copy(alpha = 0.25f),
                                start = Offset(0f, h - bottomPad),
                                end = Offset(w, h - bottomPad),
                                strokeWidth = 1.dp.toPx()
                            )

                            // Prominent dashed ZERO baseline
                            drawLine(
                                color = outlineColor.copy(alpha = 0.9f),
                                start = Offset(0f, zeroY),
                                end = Offset(w, zeroY),
                                strokeWidth = 1.5.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                            )

                            if (values.isNotEmpty()) {
                                val stepX = if (values.size > 1) plotW / (values.size - 1) else 0f
                                val pts = values.mapIndexed { i, v ->
                                    val px = if (values.size > 1) horizPad + i * stepX else w / 2f
                                    val py = yFor(v)
                                    Offset(px, py)
                                }

                                // Smooth cubic curve path + closed fill path back to zeroY
                                val linePath = Path().apply {
                                    moveTo(pts.first().x, pts.first().y)
                                    for (i in 0 until pts.size - 1) {
                                        val curr = pts[i]
                                        val next = pts[i + 1]
                                        val midX = (curr.x + next.x) / 2f
                                        cubicTo(midX, curr.y, midX, next.y, next.x, next.y)
                                    }
                                }
                                val fillPath = Path().apply {
                                    addPath(linePath)
                                    lineTo(pts.last().x, zeroY)
                                    lineTo(pts.first().x, zeroY)
                                    close()
                                }

                                val revealW = w * revealProgress

                                // Positive half (above zeroY) — Emerald gradient fill & stroke
                                clipRect(left = 0f, top = 0f, right = revealW, bottom = zeroY) {
                                    drawPath(
                                        path = fillPath,
                                        brush = Brush.verticalGradient(
                                            colors = listOf(
                                                positiveColor.copy(alpha = 0.30f),
                                                positiveColor.copy(alpha = 0.04f)
                                            ),
                                            startY = topPad,
                                            endY = zeroY
                                        )
                                    )
                                    drawPath(
                                        path = linePath,
                                        color = positiveColor,
                                        style = Stroke(
                                            width = 2.6.dp.toPx(),
                                            cap = StrokeCap.Round,
                                            join = StrokeJoin.Round
                                        )
                                    )
                                }

                                // Negative half (below zeroY) — Coral gradient fill & stroke
                                clipRect(left = 0f, top = zeroY, right = revealW, bottom = h) {
                                    drawPath(
                                        path = fillPath,
                                        brush = Brush.verticalGradient(
                                            colors = listOf(
                                                negativeColor.copy(alpha = 0.04f),
                                                negativeColor.copy(alpha = 0.32f)
                                            ),
                                            startY = zeroY,
                                            endY = h - bottomPad
                                        )
                                    )
                                    drawPath(
                                        path = linePath,
                                        color = negativeColor,
                                        style = Stroke(
                                            width = 2.6.dp.toPx(),
                                            cap = StrokeCap.Round,
                                            join = StrokeJoin.Round
                                        )
                                    )
                                }

                                // Vertical guide for tapped/dragged point
                                val selIdx = selectedIndex
                                if (selIdx != null && selIdx in pts.indices) {
                                    val selPt = pts[selIdx]
                                    drawLine(
                                        color = outlineColor.copy(alpha = 0.8f),
                                        start = Offset(selPt.x, topPad),
                                        end = Offset(selPt.x, h - bottomPad),
                                        strokeWidth = 1.2.dp.toPx(),
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                                    )
                                }

                                // Data point dots
                                pts.forEachIndexed { idx, pt ->
                                    val valMinor = values[idx]
                                    val dotColor = when {
                                        valMinor > 0L -> positiveColor
                                        valMinor < 0L -> negativeColor
                                        else -> outlineColor
                                    }
                                    val isSel = selectedIndex == idx
                                    if (isSel) {
                                        drawCircle(
                                            color = dotColor.copy(alpha = 0.22f),
                                            radius = 10.dp.toPx(),
                                            center = pt
                                        )
                                        drawCircle(
                                            color = surfaceColor,
                                            radius = 6.dp.toPx(),
                                            center = pt
                                        )
                                        drawCircle(
                                            color = dotColor,
                                            radius = 4.dp.toPx(),
                                            center = pt
                                        )
                                    } else if (hasAnyActivity || idx == pts.lastIndex) {
                                        drawCircle(
                                            color = surfaceColor,
                                            radius = 3.8.dp.toPx(),
                                            center = pt
                                        )
                                        drawCircle(
                                            color = dotColor,
                                            radius = 2.6.dp.toPx(),
                                            center = pt
                                        )
                                    }
                                }
                            }
                        }

                        if (!hasAnyActivity) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.background.copy(alpha = 0.88f)
                                ) {
                                    Text(
                                        text = strings.noCashFlowDataTip,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }

                    // X-axis labels row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val labelIndices = when {
                            series.size <= 6 -> series.indices.toList()
                            series.size <= 8 -> listOf(0, 2, 5, series.lastIndex)
                            else -> listOf(0, 4, 9, series.lastIndex)
                        }
                        labelIndices.forEach { idx ->
                            val pt = series[idx]
                            Text(
                                text = formatAxisLabel(pt, granularity, language),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selectedIndex == idx) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                fontWeight = if (selectedIndex == idx) FontWeight.Bold else FontWeight.Normal,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Subtle interactive hint
            Text(
                text = strings.tapGraphHint,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun ModeChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) MaterialTheme.colorScheme.surface else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 6.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
        )
    }
}

private fun nearestIndex(xPx: Float, widthPx: Float, count: Int): Int {
    if (count <= 1 || widthPx <= 0f) return 0
    val frac = (xPx / widthPx).coerceIn(0f, 1f)
    return (frac * (count - 1)).roundToInt().coerceIn(0, count - 1)
}

private fun formatCompactSigned(amountMinor: Long, currencyMode: CurrencyDisplayMode): String {
    if (amountMinor == 0L) return "0"
    val sign = if (amountMinor < 0L) "-" else "+"
    val major = abs(amountMinor) / 100.0
    val prefix = if (currencyMode == CurrencyDisplayMode.SYMBOL) "৳" else ""
    val body = when {
        major >= 1_000_000 -> String.format(Locale.US, "%.1fM", major / 1_000_000.0)
        major >= 1_000 -> {
            val k = major / 1_000.0
            if (k >= 10) String.format(Locale.US, "%.0fk", k)
            else String.format(Locale.US, "%.1fk", k)
        }
        else -> String.format(Locale.US, "%.0f", major)
    }
    return "$sign$prefix$body"
}

private fun formatAxisLabel(
    point: CashFlowPoint,
    granularity: CashFlowGranularity,
    language: ArthoLanguage
): String {
    val c = Calendar.getInstance().apply { timeInMillis = point.startMillis }
    return when (granularity) {
        CashFlowGranularity.DAILY -> {
            "${formatShortMonth(c.get(Calendar.MONTH), language)} ${c.get(Calendar.DAY_OF_MONTH)}"
        }
        CashFlowGranularity.WEEKLY -> {
            "${formatShortMonth(c.get(Calendar.MONTH), language)} ${c.get(Calendar.DAY_OF_MONTH)}"
        }
        CashFlowGranularity.MONTHLY -> {
            formatShortMonth(c.get(Calendar.MONTH), language)
        }
    }
}

private fun formatPointRangeLabel(
    point: CashFlowPoint,
    granularity: CashFlowGranularity,
    language: ArthoLanguage
): String {
    val startCal = Calendar.getInstance().apply { timeInMillis = point.startMillis }
    return when (granularity) {
        CashFlowGranularity.DAILY -> {
            "${formatShortMonth(startCal.get(Calendar.MONTH), language)} ${startCal.get(Calendar.DAY_OF_MONTH)}, ${startCal.get(Calendar.YEAR)}"
        }
        CashFlowGranularity.WEEKLY -> {
            val endCal = Calendar.getInstance().apply { timeInMillis = point.endMillisExclusive - 1L }
            val sLabel = "${formatShortMonth(startCal.get(Calendar.MONTH), language)} ${startCal.get(Calendar.DAY_OF_MONTH)}"
            val eLabel = "${formatShortMonth(endCal.get(Calendar.MONTH), language)} ${endCal.get(Calendar.DAY_OF_MONTH)}"
            "$sLabel – $eLabel"
        }
        CashFlowGranularity.MONTHLY -> {
            "${formatShortMonth(startCal.get(Calendar.MONTH), language)} ${startCal.get(Calendar.YEAR)}"
        }
    }
}
