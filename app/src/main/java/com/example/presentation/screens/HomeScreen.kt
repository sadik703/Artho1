package com.example.presentation.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.core.localization.LocalArthoStrings
import com.example.core.localization.formatMoneyMinor
import com.example.core.localization.formatMonthYear
import com.example.core.localization.formatShortMonth
import com.example.core.localization.resolveCategoryLabel
import com.example.data.local.TransactionEntity
import com.example.data.remote.GoogleAuthHelper
import com.example.domain.model.TransactionType
import com.example.presentation.ArthoUiState
import com.example.presentation.components.EmptyStateCard
import com.example.presentation.components.GoogleSignInButton
import com.example.presentation.components.TransactionRowCard
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.DeepEmerald
import com.example.ui.theme.LocalArthoColors
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftMint
import java.util.Calendar

@Composable
fun HomeScreen(
    uiState: ArthoUiState,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onOpenSettings: () -> Unit,
    onQuickAddTransaction: () -> Unit,
    onTransactionClick: (TransactionEntity) -> Unit,
    onViewAllTransactions: () -> Unit,
    onViewBudgets: () -> Unit,
    onViewInsights: () -> Unit = {},
    onAuthSuccess: () -> Unit = {},
    onAuthError: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalArthoStrings.current
    val semantic = LocalArthoColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var isSigningIn by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }
    var hideSignInPrompt by remember { mutableStateOf(false) }

    val currencyMode = uiState.preferences.currencyDisplayMode
    val language = uiState.preferences.language
    val recentTransactions = uiState.monthTransactions.take(4)
    val avatarInitial = (uiState.signedInDisplayName ?: uiState.signedInEmail ?: "A")
        .trim()
        .firstOrNull()
        ?.uppercaseChar()
        ?.toString() ?: "A"

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header: Brand title + tagline left, circular mint avatar right
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_artho_brand_logo),
                            contentDescription = strings.appTitle,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(13.dp))
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.appTitle,
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = strings.tagline,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Surface(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("open_settings_btn"),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = avatarInitial,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (!uiState.signedInPhotoUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = ImageRequest.Builder(context)
                                        .data(uiState.signedInPhotoUrl)
                                        .crossfade(true)
                                        .build(),
                                    contentDescription = strings.settingsButtonDesc,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                )
                            }
                        }
                    }
                }
            }

            // Compact mint month pill with discreet prev/next controls
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        ) {
                            IconButton(
                                onClick = onPrevMonth,
                                modifier = Modifier.testTag("prev_month_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                    contentDescription = "Previous month",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = formatMonthYear(uiState.selectedYear, uiState.selectedMonthZeroBased, language),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            IconButton(
                                onClick = onNextMonth,
                                modifier = Modifier.testTag("next_month_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = "Next month",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Dark emerald hero Net Cash Flow card matching ARTHO_Home_a272a66e.png
            item {
                val netFlow = uiState.monthlyTotals.netCashFlowMinor
                val income = uiState.monthlyTotals.incomeMinor
                val expense = uiState.monthlyTotals.expenseMinor
                val spendRatio = when {
                    income > 0L -> (expense.toFloat() / income.toFloat()).coerceIn(0f, 1f)
                    expense > 0L -> 1f
                    else -> 0f
                }
                val isHealthy = netFlow >= 0L
                val statusLabel = when {
                    income == 0L && expense == 0L -> if (language == com.example.domain.model.ArthoLanguage.BN) "কোনো তথ্য নেই" else "No entries yet"
                    isHealthy -> if (language == com.example.domain.model.ArthoLanguage.BN) "ঠিক আছে" else "On track"
                    else -> if (language == com.example.domain.model.ArthoLanguage.BN) "খরচ বেশি" else "Over income"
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

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = DeepEmerald
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(22.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.netCashFlow,
                                style = MaterialTheme.typography.bodyMedium,
                                color = SoftMint.copy(alpha = 0.85f)
                            )
                            Surface(
                                onClick = onViewInsights,
                                shape = RoundedCornerShape(999.dp),
                                color = PureWhite.copy(alpha = 0.14f),
                                modifier = Modifier.testTag("home_open_graph_btn")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ShowChart,
                                        contentDescription = strings.cashFlowTrendTitle,
                                        tint = ChampagneGold,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = strings.viewGraphCta,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = PureWhite
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = formatMoneyMinor(netFlow, currencyMode, explicitPlusMinus = netFlow < 0),
                            style = MaterialTheme.typography.displaySmall.copy(
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = PureWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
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
                            color = if (isHealthy) ChampagneGold else semantic.expenseText,
                            trackColor = PureWhite.copy(alpha = 0.16f)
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
                                color = ChampagneGold
                            )
                        }
                    }
                }
            }

            // Side-by-side white Income & Expenses cards
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Card(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = strings.incomeLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = formatMoneyMinor(
                                    amountMinor = uiState.monthlyTotals.incomeMinor,
                                    currencyMode = currencyMode,
                                    signedType = TransactionType.INCOME
                                ),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Card(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = strings.expenseLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = formatMoneyMinor(
                                    amountMinor = uiState.monthlyTotals.expenseMinor,
                                    currencyMode = currencyMode,
                                    signedType = TransactionType.EXPENSE
                                ),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Optional dismissible Google Sign-In prompt when offline
            if (uiState.signedInUid == null && !hideSignInPrompt) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = strings.googleBackupTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = strings.googleBackupDesc,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                TextButton(
                                    onClick = { hideSignInPrompt = true },
                                    modifier = Modifier.testTag("home_dismiss_signin_btn")
                                ) {
                                    Text(strings.dismissLabel)
                                }
                            }
                            GoogleSignInButton(
                                text = strings.signInWithGoogle,
                                isLoading = isSigningIn,
                                testTag = "home_google_sign_in_btn",
                                onClick = {
                                    authError = null
                                    isSigningIn = true
                                    GoogleAuthHelper.onGoogleSignInClicked(
                                        context = context,
                                        credentialManager = credentialManager,
                                        scope = scope,
                                        onAuthSuccess = {
                                            isSigningIn = false
                                            authError = null
                                            onAuthSuccess()
                                        },
                                        onAuthError = { msg ->
                                            isSigningIn = false
                                            authError = msg
                                            onAuthError(msg)
                                        },
                                        onAuthCancelled = {
                                            isSigningIn = false
                                        }
                                    )
                                }
                            )
                            if (!authError.isNullOrBlank()) {
                                Text(
                                    text = authError.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }

            // Budgets grouped card
            if (uiState.budgets.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.navBudgets,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            TextButton(onClick = onViewBudgets) {
                                Text(
                                    text = if (language == com.example.domain.model.ArthoLanguage.BN) "সব দেখুন" else "View all",
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                uiState.budgets.take(3).forEach { budget ->
                                    val isWeekly = budget.period == com.example.domain.BudgetPeriod.WEEKLY
                                    val periodTag = if (isWeekly) {
                                        if (language == com.example.domain.model.ArthoLanguage.BN) "সাপ্তাহিক" else "Weekly"
                                    } else {
                                        if (language == com.example.domain.model.ArthoLanguage.BN) "মাসিক" else "Monthly"
                                    }
                                    val title = if (budget.category == null) {
                                        if (isWeekly) {
                                            if (language == com.example.domain.model.ArthoLanguage.BN) "মোট সাপ্তাহিক বাজেট" else "Overall Weekly Budget"
                                        } else {
                                            strings.overallMonthlyBudget
                                        }
                                    } else {
                                        "${resolveCategoryLabel(budget.category, strings)} · $periodTag"
                                    }
                                    val barColor = when {
                                        budget.computation.isOverBudget -> semantic.expenseText
                                        budget.computation.isWarning -> ChampagneGold
                                        else -> MaterialTheme.colorScheme.primary
                                    }
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable(onClick = onViewBudgets)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = title,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "${formatMoneyMinor(budget.computation.usedMinor, currencyMode)} / ${formatMoneyMinor(budget.entity.amountMinor, currencyMode)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))
                                        LinearProgressIndicator(
                                            progress = { budget.computation.progressFraction },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(8.dp)
                                                .clip(RoundedCornerShape(999.dp)),
                                            color = barColor,
                                            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Recent transactions section
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (language == com.example.domain.model.ArthoLanguage.BN) "সাম্প্রতিক" else "Recent",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    TextButton(onClick = onViewAllTransactions) {
                        Text(
                            text = if (language == com.example.domain.model.ArthoLanguage.BN) "সব দেখুন" else "See all",
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            if (recentTransactions.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.ReceiptLong,
                        title = strings.noTransactionsYet,
                        tip = strings.noTransactionsTip,
                        actionLabel = strings.addFirstTransaction,
                        onActionClick = onQuickAddTransaction,
                        actionTestTag = "home_empty_add_btn"
                    )
                }
            } else {
                items(recentTransactions, key = { it.id }) { tx ->
                    TransactionRowCard(
                        transaction = tx,
                        category = uiState.categoriesById[tx.categoryId],
                        currencyMode = currencyMode,
                        language = language,
                        onClick = { onTransactionClick(tx) },
                        showCategoryLetter = true,
                        showTime = true
                    )
                }
            }
        }

        // Floating budget pill showing pending remaining limit when any budget is set
        val featuredBudget = remember(uiState.budgets) {
            pickFeaturedBudget(uiState.budgets)
        }
        AnimatedVisibility(
            visible = featuredBudget != null,
            enter = fadeIn() + scaleIn(initialScale = 0.88f),
            exit = fadeOut() + scaleOut(targetScale = 0.88f),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 18.dp, bottom = 16.dp)
        ) {
            featuredBudget?.let { budget ->
                FloatingBudgetLimitPill(
                    budget = budget,
                    currencyMode = currencyMode,
                    language = language,
                    onClick = onViewBudgets
                )
            }
        }
    }
}

private fun pickFeaturedBudget(budgets: List<com.example.presentation.BudgetUiItem>): com.example.presentation.BudgetUiItem? {
    if (budgets.isEmpty()) return null
    val overalls = budgets.filter { it.rawCategoryId == null }
    if (overalls.isNotEmpty()) {
        // Show whichever overall budget is closest to or over its limit; prefer weekly on tie
        return overalls.maxWithOrNull(
            compareBy<com.example.presentation.BudgetUiItem> { it.computation.rawPercentage }
                .thenBy { it.period == com.example.domain.BudgetPeriod.WEEKLY }
        )
    }
    return budgets.maxByOrNull { it.computation.rawPercentage }
}

@Composable
private fun FloatingBudgetLimitPill(
    budget: com.example.presentation.BudgetUiItem,
    currencyMode: com.example.domain.model.CurrencyDisplayMode,
    language: com.example.domain.model.ArthoLanguage,
    onClick: () -> Unit
) {
    val strings = LocalArthoStrings.current
    val semantic = LocalArthoColors.current
    val isBn = language == com.example.domain.model.ArthoLanguage.BN
    val comp = budget.computation

    val (containerColor, ringColor, borderColor, labelColor) = when {
        comp.isOverBudget -> listOf(
            semantic.expenseBackground,
            semantic.expenseText,
            semantic.expenseText.copy(alpha = 0.35f),
            semantic.expenseText
        )
        comp.isWarning -> listOf(
            semantic.warningBackground,
            ChampagneGold,
            ChampagneGold.copy(alpha = 0.5f),
            semantic.warningText
        )
        else -> listOf(
            MaterialTheme.colorScheme.surface,
            MaterialTheme.colorScheme.primary,
            MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
            MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    val isWeekly = budget.period == com.example.domain.BudgetPeriod.WEEKLY
    val label = when {
        comp.isOverBudget -> strings.overBudgetLabel
        budget.category != null -> {
            val catName = resolveCategoryLabel(budget.category, strings)
            if (isBn) "$catName বাকি" else "$catName left"
        }
        isWeekly -> if (isBn) "সাপ্তাহিক বাকি" else "Weekly left"
        else -> if (isBn) "মাসিক বাকি" else "Monthly left"
    }
    val remainingValue = formatMoneyMinor(
        amountMinor = comp.remainingMinor,
        currencyMode = currencyMode,
        explicitPlusMinus = comp.remainingMinor < 0L
    )

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = containerColor,
        shadowElevation = 6.dp,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .widthIn(max = 224.dp)
            .testTag("home_floating_budget_btn")
    ) {
        Row(
            modifier = Modifier.padding(start = 10.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier.size(36.dp),
                contentAlignment = Alignment.Center
            ) {
                val trackColor = ringColor.copy(alpha = 0.2f)
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeW = 3.2.dp.toPx()
                    drawArc(
                        color = trackColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = ringColor,
                        startAngle = -90f,
                        sweepAngle = (comp.progressFraction * 360f).coerceIn(0f, 360f),
                        useCenter = false,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.PieChart,
                    contentDescription = label,
                    tint = ringColor,
                    modifier = Modifier.size(16.dp)
                )
            }
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = labelColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = remainingValue,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (comp.isOverBudget) semantic.expenseText else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
