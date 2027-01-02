package com.example.presentation.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.localization.LocalArthoStrings
import com.example.core.localization.formatMoneyMinor
import com.example.core.localization.formatShortMonth
import com.example.core.localization.resolveCategoryLabel
import com.example.domain.BudgetPeriod
import com.example.domain.FinanceCalculator
import com.example.domain.model.ArthoLanguage
import com.example.presentation.ArthoUiState
import com.example.presentation.BudgetUiItem
import com.example.ui.theme.LocalArthoColors
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftMint
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import java.util.Calendar
import kotlin.math.abs

@Composable
fun HomeHeroSliderCard(
    uiState: ArthoUiState,
    preferredHeroTab: Int,
    onSelectHeroTab: (Int) -> Unit,
    onActivePageChanged: (Int) -> Unit,
    onViewInsights: () -> Unit,
    onViewBudgets: () -> Unit,
    hideAmounts: Boolean = false,
    onToggleHideAmounts: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalArthoStrings.current
    val semantic = LocalArthoColors.current
    val scope = rememberCoroutineScope()
    val hasBudgets = uiState.budgets.isNotEmpty()

    val initialPage = remember {
        when {
            preferredHeroTab == 1 && hasBudgets -> 1
            preferredHeroTab == 0 -> 0
            else -> 0
        }
    }
    val pagerState = rememberPagerState(initialPage = initialPage, pageCount = { 2 })
    var hasAutoSlidOnce by rememberSaveable { mutableStateOf(false) }
    var isProgrammaticScroll by remember { mutableStateOf(false) }

    // Notify parent of current page (used to show/hide the floating budget pill)
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }
            .distinctUntilChanged()
            .collect { page -> onActivePageChanged(page) }
    }

    // One-time gentle slide from Cash Flow -> Budget Left when a budget is set and user has no saved tab yet
    LaunchedEffect(hasBudgets, preferredHeroTab) {
        if (hasBudgets && preferredHeroTab == -1 && !hasAutoSlidOnce && pagerState.currentPage == 0) {
            delay(1400L)
            if (pagerState.currentPage == 0 && !pagerState.isScrollInProgress) {
                hasAutoSlidOnce = true
                isProgrammaticScroll = true
                try {
                    pagerState.animateScrollToPage(
                        page = 1,
                        animationSpec = spring(
                            dampingRatio = 0.86f,
                            stiffness = Spring.StiffnessLow
                        )
                    )
                } finally {
                    isProgrammaticScroll = false
                }
            }
        }
    }

    // Remember whichever slide the user manually chooses
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }
            .distinctUntilChanged()
            .drop(1)
            .collect { page ->
                if (!isProgrammaticScroll) {
                    hasAutoSlidOnce = true
                    onSelectHeroTab(page)
                }
            }
    }

    fun selectPage(page: Int) {
        hasAutoSlidOnce = true
        onSelectHeroTab(page)
        scope.launch {
            isProgrammaticScroll = true
            try {
                pagerState.animateScrollToPage(
                    page = page,
                    animationSpec = spring(
                        dampingRatio = 0.86f,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            } finally {
                isProgrammaticScroll = false
            }
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_hero_slider_card"),
        shape = RoundedCornerShape(24.dp),
        color = semantic.heroStart
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(semantic.heroStart, semantic.heroEnd)
                    )
                )
                .padding(top = 14.dp, bottom = 14.dp)
        ) {
            // Fixed top row: compact segmented switcher + contextual action pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(PureWhite.copy(alpha = 0.12f))
                        .padding(3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HeroTabPill(
                        label = strings.heroTabCashFlow,
                        selected = pagerState.currentPage == 0,
                        onClick = { selectPage(0) },
                        testTag = "home_hero_tab_cash_flow"
                    )
                    HeroTabPill(
                        label = strings.heroTabBudgetLeft,
                        selected = pagerState.currentPage == 1,
                        onClick = { selectPage(1) },
                        testTag = "home_hero_tab_budget_left"
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                val isOnCashFlow = pagerState.currentPage == 0
                Surface(
                    onClick = if (isOnCashFlow) onViewInsights else onViewBudgets,
                    shape = RoundedCornerShape(999.dp),
                    color = PureWhite.copy(alpha = 0.14f),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag(if (isOnCashFlow) "home_open_graph_btn" else "home_open_budgets_btn")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Icon(
                            imageVector = if (isOnCashFlow) Icons.AutoMirrored.Rounded.ShowChart else Icons.Rounded.PieChart,
                            contentDescription = if (isOnCashFlow) strings.cashFlowTrendTitle else strings.navBudgets,
                            tint = semantic.goldAccent,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = if (isOnCashFlow) strings.viewGraphCta else strings.navBudgets,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = PureWhite,
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxWidth()
            ) { page ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 152.dp)
                        .padding(horizontal = 22.dp, vertical = 6.dp),
                    contentAlignment = Alignment.TopStart
                ) {
                    if (page == 0) {
                        CashFlowHeroContent(
                            uiState = uiState,
                            hideAmounts = hideAmounts,
                            onToggleHideAmounts = onToggleHideAmounts
                        )
                    } else {
                        BudgetRemainingHeroContent(
                            uiState = uiState,
                            hideAmounts = hideAmounts,
                            onToggleHideAmounts = onToggleHideAmounts,
                            onViewBudgets = onViewBudgets
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Subtle 2-dot pager indicator
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(2) { index ->
                    val selected = pagerState.currentPage == index
                    val dotWidth by animateDpAsState(
                        targetValue = if (selected) 20.dp else 6.dp,
                        label = "heroDotWidth"
                    )
                    val dotColor by animateColorAsState(
                        targetValue = if (selected) semantic.goldAccent else PureWhite.copy(alpha = 0.28f),
                        label = "heroDotColor"
                    )
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 3.dp)
                            .height(5.dp)
                            .width(dotWidth)
                            .clip(RoundedCornerShape(999.dp))
                            .background(dotColor)
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroTabPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val semantic = LocalArthoColors.current
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) PureWhite.copy(alpha = 0.94f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) semantic.heroStart else SoftMint.copy(alpha = 0.88f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CashFlowHeroContent(
    uiState: ArthoUiState,
    hideAmounts: Boolean,
    onToggleHideAmounts: () -> Unit
) {
    val strings = LocalArthoStrings.current
    val semantic = LocalArthoColors.current
    val language = uiState.preferences.language
    val currencyMode = uiState.preferences.currencyDisplayMode
    val isBn = language == ArthoLanguage.BN
    val maskedPrefix = if (currencyMode == com.example.domain.model.CurrencyDisplayMode.SYMBOL) "৳ •••••" else "BDT •••••"

    val netFlow = uiState.monthlyTotals.netCashFlowMinor
    val income = uiState.monthlyTotals.incomeMinor
    val expense = uiState.monthlyTotals.expenseMinor
    val spendRatio = when {
        income > 0L -> (expense.toFloat() / income.toFloat()).coerceIn(0f, 1f)
        expense > 0L -> 1f
        else -> 0f
    }
    val isHealthy = netFlow >= 0L
    val overCoral = lerp(semantic.expenseText, PureWhite, 0.35f)
    val statusLabel = when {
        income == 0L && expense == 0L -> if (isBn) "কোনো তথ্য নেই" else "No entries yet"
        isHealthy -> if (isBn) "ঠিক আছে" else "On track"
        else -> if (isBn) "খরচ বেশি" else "Over income"
    }

    val cal = Calendar.getInstance()
    val isCurrentMonth = cal.get(Calendar.YEAR) == uiState.selectedYear &&
        cal.get(Calendar.MONTH) == uiState.selectedMonthZeroBased
    val shortM = formatShortMonth(uiState.selectedMonthZeroBased, language)
    val maxDay = Calendar.getInstance().apply {
        set(Calendar.YEAR, uiState.selectedYear)
        set(Calendar.MONTH, uiState.selectedMonthZeroBased)
        set(Calendar.DAY_OF_MONTH, 1)
    }.getActualMaximum(Calendar.DAY_OF_MONTH)
    val dateRangeLabel = "$shortM 1 – ${if (isCurrentMonth) cal.get(Calendar.DAY_OF_MONTH) else maxDay}"

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = strings.netCashFlow,
            style = MaterialTheme.typography.bodyMedium,
            color = SoftMint.copy(alpha = 0.85f)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (hideAmounts) maskedPrefix else formatMoneyMinor(netFlow, currencyMode, explicitPlusMinus = netFlow < 0),
                style = MaterialTheme.typography.displaySmall.copy(
                    fontWeight = FontWeight.ExtraBold
                ),
                color = PureWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onToggleHideAmounts,
                modifier = Modifier.testTag("home_toggle_privacy_btn")
            ) {
                Icon(
                    imageVector = if (hideAmounts) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                    contentDescription = if (hideAmounts) {
                        if (isBn) "পরিমাণ দেখান" else "Show amounts"
                    } else {
                        if (isBn) "পরিমাণ লুকান" else "Hide amounts"
                    },
                    tint = SoftMint.copy(alpha = 0.85f),
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = strings.cashFlowHelper,
            style = MaterialTheme.typography.bodySmall,
            color = SoftMint.copy(alpha = 0.72f)
        )
        Spacer(modifier = Modifier.height(16.dp))
        LinearProgressIndicator(
            progress = { spendRatio },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(999.dp)),
            color = if (isHealthy) semantic.goldAccent else overCoral,
            trackColor = PureWhite.copy(alpha = 0.16f),
            strokeCap = StrokeCap.Round
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = dateRangeLabel,
                style = MaterialTheme.typography.bodySmall,
                color = SoftMint.copy(alpha = 0.78f)
            )
            Text(
                text = statusLabel,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = if (isHealthy) semantic.goldAccent else overCoral
            )
        }
    }
}

@Composable
private fun BudgetRemainingHeroContent(
    uiState: ArthoUiState,
    hideAmounts: Boolean,
    onToggleHideAmounts: () -> Unit,
    onViewBudgets: () -> Unit
) {
    val strings = LocalArthoStrings.current
    val semantic = LocalArthoColors.current
    val language = uiState.preferences.language
    val currencyMode = uiState.preferences.currencyDisplayMode
    val isBn = language == ArthoLanguage.BN
    val maskedPrefix = if (currencyMode == com.example.domain.model.CurrencyDisplayMode.SYMBOL) "৳ •••••" else "BDT •••••"

    if (uiState.budgets.isEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = strings.heroNoBudgetTitle,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = PureWhite
            )
            Text(
                text = strings.heroNoBudgetDesc,
                style = MaterialTheme.typography.bodySmall,
                color = SoftMint.copy(alpha = 0.8f)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onViewBudgets,
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = semantic.goldAccent,
                    contentColor = semantic.heroStart
                ),
                modifier = Modifier.testTag("home_hero_create_budget_btn")
            ) {
                Icon(
                    imageVector = Icons.Rounded.PieChart,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = strings.createBudgetCta,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        return
    }

    val overallWeekly = remember(uiState.budgets) {
        uiState.budgets.firstOrNull { it.rawCategoryId == null && it.period == BudgetPeriod.WEEKLY }
    }
    val overallMonthly = remember(uiState.budgets) {
        uiState.budgets.firstOrNull { it.rawCategoryId == null && it.period == BudgetPeriod.MONTHLY }
    }
    val hasBothOveralls = overallWeekly != null && overallMonthly != null

    var selectedPeriod by rememberSaveable {
        mutableStateOf(
            if (overallMonthly != null) BudgetPeriod.MONTHLY.name else BudgetPeriod.WEEKLY.name
        )
    }

    val activeBudget: BudgetUiItem = remember(uiState.budgets, selectedPeriod, overallWeekly, overallMonthly) {
        when {
            overallWeekly != null && overallMonthly != null && selectedPeriod == BudgetPeriod.WEEKLY.name -> overallWeekly
            overallWeekly != null && overallMonthly != null -> overallMonthly
            overallWeekly != null -> overallWeekly
            overallMonthly != null -> overallMonthly
            else -> uiState.budgets.maxByOrNull { it.computation.rawPercentage } ?: uiState.budgets.first()
        }
    }

    val comp = activeBudget.computation
    val isWeekly = activeBudget.period == BudgetPeriod.WEEKLY
    val otherBudgetCount = (uiState.budgets.size - 1).coerceAtLeast(0)
    val overCoral = lerp(semantic.expenseText, PureWhite, 0.35f)

    val titleLabel = when {
        activeBudget.category != null -> {
            val catName = resolveCategoryLabel(activeBudget.category, strings)
            val periodTag = if (isWeekly) {
                if (isBn) "সাপ্তাহিক" else "Weekly"
            } else {
                if (isBn) "মাসিক" else "Monthly"
            }
            "$catName · $periodTag"
        }
        isWeekly -> if (isBn) "সাপ্তাহিক বাজেট বাকি" else "Weekly budget left"
        else -> if (isBn) "মাসিক বাজেট বাকি" else "Monthly budget left"
    }

    val daysLeft = remember(isWeekly, uiState.selectedYear, uiState.selectedMonthZeroBased) {
        computeDaysRemaining(isWeekly, uiState.selectedYear, uiState.selectedMonthZeroBased)
    }

    val helperText = when {
        hideAmounts -> if (isBn) "পরিমাণ লুকানো আছে" else "Amounts hidden"
        comp.isOverBudget -> "${strings.heroOverByLabel} ${formatMoneyMinor(abs(comp.remainingMinor), currencyMode)}"
        daysLeft != null && daysLeft > 0 -> {
            val perDayMinor = comp.remainingMinor / daysLeft
            val perDayText = "${formatMoneyMinor(perDayMinor, currencyMode)}${strings.heroSafePerDayLabel}"
            "$perDayText · $daysLeft ${strings.heroDaysLeftLabel}"
        }
        else -> "${strings.usedLabel} ${formatMoneyMinor(comp.usedMinor, currencyMode)} / ${formatMoneyMinor(comp.limitMinor, currencyMode)}"
    }

    val statusText = when {
        comp.isOverBudget -> strings.overBudgetLabel
        comp.isWarning -> strings.nearLimitLabel
        else -> if (isBn) "ঠিক আছে" else "On track"
    }

    val accentColor = when {
        comp.isOverBudget -> overCoral
        else -> semantic.goldAccent
    }

    val amountColor = when {
        comp.isOverBudget -> overCoral
        comp.isWarning -> semantic.goldAccent
        else -> PureWhite
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = titleLabel,
                style = MaterialTheme.typography.bodyMedium,
                color = SoftMint.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (hasBothOveralls) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(PureWhite.copy(alpha = 0.12f))
                        .padding(2.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    PeriodMiniChip(
                        label = if (isBn) "সপ্তাহ" else "Wk",
                        selected = selectedPeriod == BudgetPeriod.WEEKLY.name,
                        onClick = { selectedPeriod = BudgetPeriod.WEEKLY.name },
                        testTag = "home_hero_budget_wk_btn"
                    )
                    PeriodMiniChip(
                        label = if (isBn) "মাস" else "Mo",
                        selected = selectedPeriod == BudgetPeriod.MONTHLY.name,
                        onClick = { selectedPeriod = BudgetPeriod.MONTHLY.name },
                        testTag = "home_hero_budget_mo_btn"
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(2.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (hideAmounts) maskedPrefix else formatMoneyMinor(comp.remainingMinor, currencyMode, explicitPlusMinus = comp.remainingMinor < 0),
                style = MaterialTheme.typography.displaySmall.copy(
                    fontWeight = FontWeight.ExtraBold
                ),
                color = amountColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onToggleHideAmounts,
                modifier = Modifier.testTag("home_budget_toggle_privacy_btn")
            ) {
                Icon(
                    imageVector = if (hideAmounts) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                    contentDescription = if (hideAmounts) {
                        if (isBn) "পরিমাণ দেখান" else "Show amounts"
                    } else {
                        if (isBn) "পরিমাণ লুকান" else "Hide amounts"
                    },
                    tint = SoftMint.copy(alpha = 0.85f),
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = helperText,
            style = MaterialTheme.typography.bodySmall,
            color = if (comp.isOverBudget) overCoral else SoftMint.copy(alpha = 0.78f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(16.dp))
        LinearProgressIndicator(
            progress = { comp.progressFraction },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(999.dp)),
            color = accentColor,
            trackColor = PureWhite.copy(alpha = 0.16f),
            strokeCap = StrokeCap.Round
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val leftMeta = buildString {
                append("${formatMoneyMinor(comp.usedMinor, currencyMode)} / ${formatMoneyMinor(comp.limitMinor, currencyMode)}")
                if (otherBudgetCount > 0) {
                    append(if (isBn) " · +$otherBudgetCount টি আরও" else " · +$otherBudgetCount more")
                }
            }
            Text(
                text = leftMeta,
                style = MaterialTheme.typography.bodySmall,
                color = SoftMint.copy(alpha = 0.78f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = statusText,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = accentColor
            )
        }
    }
}

@Composable
private fun PeriodMiniChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val semantic = LocalArthoColors.current
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) semantic.goldAccent else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 3.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = if (selected) semantic.heroStart else SoftMint.copy(alpha = 0.85f),
            maxLines = 1
        )
    }
}

private fun computeDaysRemaining(
    isWeekly: Boolean,
    selectedYear: Int,
    selectedMonthZeroBased: Int
): Int? {
    val now = System.currentTimeMillis()
    val todayCal = Calendar.getInstance().apply {
        timeInMillis = now
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    if (isWeekly) {
        val (_, weekEndExclusive) = FinanceCalculator.weekBounds(now)
        val diffDays = ((weekEndExclusive - todayCal.timeInMillis) / 86_400_000L).toInt()
        return diffDays.coerceIn(1, 7)
    }
    val isCurrentMonth = todayCal.get(Calendar.YEAR) == selectedYear &&
        todayCal.get(Calendar.MONTH) == selectedMonthZeroBased
    val maxDay = Calendar.getInstance().apply {
        set(Calendar.YEAR, selectedYear)
        set(Calendar.MONTH, selectedMonthZeroBased)
        set(Calendar.DAY_OF_MONTH, 1)
    }.getActualMaximum(Calendar.DAY_OF_MONTH)
    return if (isCurrentMonth) {
        (maxDay - todayCal.get(Calendar.DAY_OF_MONTH) + 1).coerceAtLeast(1)
    } else {
        null
    }
}
