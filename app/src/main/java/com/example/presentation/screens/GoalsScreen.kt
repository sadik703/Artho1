package com.example.presentation.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.localization.LocalArthoStrings
import com.example.core.localization.formatFullDate
import com.example.core.localization.formatMoneyMinor
import com.example.domain.FinanceCalculator
import com.example.domain.model.ArthoLanguage
import com.example.presentation.ArthoUiState
import com.example.presentation.GoalUiItem
import com.example.presentation.components.EmptyStateCard
import com.example.ui.theme.LocalArthoColors
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftMint

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalsScreen(
    uiState: ArthoUiState,
    onSaveGoal: (existingId: String?, title: String, targetMinor: Long, initialSavedMinor: Long, targetDateMillis: Long?, iconKey: String) -> Unit,
    onContribute: (goalId: String, amountMinor: Long, note: String) -> Unit,
    onWithdraw: (goalId: String, amountMinor: Long, note: String) -> Unit = { _, _, _ -> },
    onDeleteGoal: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalArthoStrings.current
    val semantic = LocalArthoColors.current
    val currencyMode = uiState.preferences.currencyDisplayMode
    val language = uiState.preferences.language
    val isBn = language == ArthoLanguage.BN
    val currencyPrefix = if (currencyMode == com.example.domain.model.CurrencyDisplayMode.SYMBOL) "৳ " else "BDT "

    // 0 = Goals (target-based), 1 = Savings (multiple flexible pockets)
    var activeTab by rememberSaveable { mutableIntStateOf(0) }

    var showGoalEditor by remember { mutableStateOf(false) }
    var editingGoal by remember { mutableStateOf<GoalUiItem?>(null) }

    var showPocketEditor by remember { mutableStateOf(false) }
    var editingPocket by remember { mutableStateOf<GoalUiItem?>(null) }
    var initialPocketKind by remember { mutableStateOf<String?>(null) }
    var selectedPocketDetailId by remember { mutableStateOf<String?>(null) }

    var moveMoneyTarget by remember { mutableStateOf<Pair<GoalUiItem, Boolean>?>(null) } // (item, isWithdraw)
    var confirmDeleteGoalId by remember { mutableStateOf<String?>(null) }

    val targetGoals = remember(uiState.goals) {
        uiState.goals.filterNot { FinanceCalculator.isSavingsPocket(it.entity.iconKey) }
    }
    val savingsPockets = remember(uiState.goals) {
        uiState.goals.filter { FinanceCalculator.isSavingsPocket(it.entity.iconKey) }
    }

    val totalInGoalsMinor = remember(targetGoals) { targetGoals.sumOf { it.entity.savedAmountMinor } }
    val totalInPocketsMinor = remember(savingsPockets) { savingsPockets.sumOf { it.entity.savedAmountMinor } }
    val combinedTotalMinor = totalInGoalsMinor + totalInPocketsMinor

    val selectedPocketDetail = remember(savingsPockets, selectedPocketDetailId) {
        selectedPocketDetailId?.let { id -> savingsPockets.firstOrNull { it.entity.id == id } }
    }

    val featuredGoal = targetGoals.firstOrNull()
    val otherGoals = if (targetGoals.size > 1) targetGoals.drop(1) else emptyList()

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
            // Header: Goals & Savings + context-aware New Goal / New Pocket button
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isBn) "লক্ষ্য ও সঞ্চয়" else "Goals & Savings",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        onClick = {
                            if (activeTab == 0) {
                                editingGoal = null
                                showGoalEditor = true
                            } else {
                                editingPocket = null
                                initialPocketKind = null
                                showPocketEditor = true
                            }
                        },
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag(if (activeTab == 0) "add_goal_btn" else "add_pocket_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Add,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (activeTab == 0) {
                                    strings.addGoal
                                } else {
                                    if (isBn) "নতুন পকেট" else "New Pocket"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Segmented pill toggle matching Expense | Income in TransactionEditorSheet
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp)
                    ) {
                        val goalsLabel = if (targetGoals.isNotEmpty()) {
                            if (isBn) "লক্ষ্য (${targetGoals.size})" else "Goals (${targetGoals.size})"
                        } else {
                            if (isBn) "লক্ষ্য" else "Goals"
                        }
                        val savingsLabel = if (savingsPockets.isNotEmpty()) {
                            if (isBn) "সঞ্চয় (${savingsPockets.size})" else "Savings (${savingsPockets.size})"
                        } else {
                            if (isBn) "সঞ্চয়" else "Savings"
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (activeTab == 0) semantic.heroStart else Color.Transparent)
                                .clickable { activeTab = 0 }
                                .testTag("goals_tab_targets"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = goalsLabel,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (activeTab == 0) PureWhite else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (activeTab == 1) semantic.heroStart else Color.Transparent)
                                .clickable { activeTab = 1 }
                                .testTag("goals_tab_savings"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = savingsLabel,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (activeTab == 1) PureWhite else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            if (activeTab == 0) {
                // ---------------- GOALS TAB ----------------
                if (featuredGoal == null) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.Flag,
                            title = strings.noGoalsYet,
                            tip = strings.noGoalsTip,
                            actionLabel = strings.addGoal,
                            onActionClick = {
                                editingGoal = null
                                showGoalEditor = true
                            },
                            actionTestTag = "empty_add_goal_btn"
                        )
                    }
                } else {
                    item {
                        val goal = featuredGoal.entity
                        val comp = featuredGoal.computation
                        val targetSub = buildString {
                            append(if (isBn) "লক্ষ্য ${formatMoneyMinor(goal.targetAmountMinor, currencyMode)}" else "of ${formatMoneyMinor(goal.targetAmountMinor, currencyMode)}")
                            goal.targetDateMillis?.let { target ->
                                append(" · ")
                                append(formatFullDate(target, language))
                            }
                        }

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .clickable {
                                    editingGoal = featuredGoal
                                    showGoalEditor = true
                                },
                            shape = RoundedCornerShape(24.dp),
                            color = Color.Transparent
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Brush.linearGradient(listOf(semantic.heroStart, semantic.heroEnd)))
                                    .padding(22.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = goal.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = SoftMint.copy(alpha = 0.85f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (savingsPockets.isNotEmpty()) {
                                        Text(
                                            text = if (isBn) {
                                                "সর্বমোট ${formatMoneyMinor(combinedTotalMinor, currencyMode)}"
                                            } else {
                                                "All saved ${formatMoneyMinor(combinedTotalMinor, currencyMode)}"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = semantic.goldAccent,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = formatMoneyMinor(goal.savedAmountMinor, currencyMode),
                                    style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = PureWhite
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = targetSub,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SoftMint.copy(alpha = 0.78f)
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                LinearProgressIndicator(
                                    progress = { comp.visualFraction },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(7.dp)
                                        .clip(RoundedCornerShape(999.dp)),
                                    color = semantic.goldAccent,
                                    trackColor = PureWhite.copy(alpha = 0.18f),
                                    strokeCap = StrokeCap.Round
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Button(
                                        onClick = { moveMoneyTarget = featuredGoal to false },
                                        shape = RoundedCornerShape(999.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = PureWhite,
                                            contentColor = semantic.heroStart
                                        ),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("featured_goal_add_money_btn")
                                    ) {
                                        Text(
                                            text = if (isBn) "টাকা যোগ করুন" else "Add money",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp)
                                        )
                                    }
                                    Text(
                                        text = "${comp.actualPercent}% ${if (isBn) "সঞ্চিত" else "saved"}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = PureWhite
                                    )
                                }
                            }
                        }
                    }

                    if (otherGoals.isNotEmpty()) {
                        item {
                            Text(
                                text = if (isBn) "অন্যান্য লক্ষ্য" else "Other goals",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }

                        items(otherGoals, key = { it.entity.id }) { goalItem ->
                            val goal = goalItem.entity
                            val comp = goalItem.computation

                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(20.dp))
                                    .clickable {
                                        editingGoal = goalItem
                                        showGoalEditor = true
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
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = goal.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = "${formatMoneyMinor(goal.savedAmountMinor, currencyMode)} / ${formatMoneyMinor(goal.targetAmountMinor, currencyMode)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Surface(
                                            onClick = { moveMoneyTarget = goalItem to false },
                                            shape = RoundedCornerShape(999.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("goal_add_btn_${goal.id}")
                                        ) {
                                            Text(
                                                text = "+ ${if (isBn) "যোগ" else "Add"}",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(12.dp))
                                    LinearProgressIndicator(
                                        progress = { comp.visualFraction },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(999.dp)),
                                        color = MaterialTheme.colorScheme.primary,
                                        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        strokeCap = StrokeCap.Round
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Text(
                            text = if (isBn) {
                                "অগ্রগতি হলো সঞ্চিত অর্থ ÷ লক্ষ্যমাত্রা। লক্ষ্যের চেয়ে বেশি সঞ্চয়ও দেখানো হয়।"
                            } else {
                                "Progress is saved amount divided by target. Extra savings above a target are kept and shown."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp)
                        )
                    }
                }
            } else {
                // ---------------- SAVINGS POCKETS TAB ----------------
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        color = Color.Transparent
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Brush.linearGradient(listOf(semantic.heroStart, semantic.heroEnd)))
                                .padding(22.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isBn) "মোট সঞ্চয়" else "Total in savings",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SoftMint.copy(alpha = 0.85f)
                                )
                                if (savingsPockets.isNotEmpty()) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = PureWhite.copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            text = if (isBn) {
                                                "${savingsPockets.size}টি পকেট"
                                            } else {
                                                "${savingsPockets.size} ${if (savingsPockets.size == 1) "pocket" else "pockets"}"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = semantic.goldAccent,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = formatMoneyMinor(totalInPocketsMinor, currencyMode),
                                style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = PureWhite
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (targetGoals.isNotEmpty()) {
                                    if (isBn) {
                                        "লক্ষ্যসহ সর্বমোট: ${formatMoneyMinor(combinedTotalMinor, currencyMode)}"
                                    } else {
                                        "Combined with goals: ${formatMoneyMinor(combinedTotalMinor, currencyMode)}"
                                    }
                                } else {
                                    if (isBn) {
                                        "ব্যাংক, বিকাশ, নগদ বা জরুরি তহবিল আলাদা রাখুন"
                                    } else {
                                        "No targets needed — organize cash, bank, bKash, or DPS"
                                    }
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = SoftMint.copy(alpha = 0.80f)
                            )
                        }
                    }
                }

                if (savingsPockets.isEmpty()) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = if (isBn) "দ্রুত একটি পকেট যোগ করুন" else "Quick-start a pocket",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (isBn) {
                                        "কোনো লক্ষ্যমাত্রা ছাড়াই আপনার আলাদা সঞ্চয় হিসাব রাখুন।"
                                    } else {
                                        "Tap any preset below to start tracking where your savings live."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    SavingsPocketPresets.forEach { preset ->
                                        val tint = Color(preset.tintHex)
                                        Surface(
                                            onClick = {
                                                editingPocket = null
                                                initialPocketKind = preset.kind
                                                showPocketEditor = true
                                            },
                                            shape = RoundedCornerShape(999.dp),
                                            color = tint.copy(alpha = 0.12f),
                                            border = BorderStroke(1.dp, tint.copy(alpha = 0.25f)),
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("quick_add_pocket_${preset.kind}")
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                                            ) {
                                                Icon(
                                                    imageVector = preset.icon,
                                                    contentDescription = null,
                                                    tint = tint,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = preset.label(isBn),
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = tint
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    items(savingsPockets, key = { it.entity.id }) { pocket ->
                        val preset = presetForPocketIconKey(pocket.entity.iconKey)
                        val tint = Color(preset.tintHex)
                        val latestContrib = remember(pocket.contributions) {
                            pocket.contributions.maxByOrNull { it.contributionDateMillis }
                        }
                        val subText = if (latestContrib != null) {
                            val isW = FinanceCalculator.isWithdrawalContribution(latestContrib.note)
                            val sign = if (isW) "−" else "+"
                            "$sign${formatMoneyMinor(latestContrib.amountMinor, currencyMode)} · ${formatFullDate(latestContrib.contributionDateMillis, language)}"
                        } else {
                            preset.label(isBn)
                        }

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .clickable { selectedPocketDetailId = pocket.entity.id }
                                .testTag("pocket_card_${pocket.entity.id}"),
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(tint.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = preset.icon,
                                            contentDescription = null,
                                            tint = tint,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = pocket.entity.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = subText,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = formatMoneyMinor(pocket.entity.savedAmountMinor, currencyMode),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        onClick = { moveMoneyTarget = pocket to false },
                                        shape = RoundedCornerShape(999.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("pocket_add_btn_${pocket.entity.id}")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            Icon(
                                                Icons.Rounded.Add,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = if (isBn) "জমা" else "Add",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = { moveMoneyTarget = pocket to true },
                                        enabled = pocket.entity.savedAmountMinor > 0L,
                                        shape = RoundedCornerShape(999.dp),
                                        border = BorderStroke(
                                            1.dp,
                                            if (pocket.entity.savedAmountMinor > 0L) {
                                                MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                                            } else {
                                                MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                                            }
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("pocket_withdraw_btn_${pocket.entity.id}")
                                    ) {
                                        Icon(
                                            Icons.Rounded.Remove,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = if (isBn) "উত্তোলন" else "Withdraw",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Text(
                            text = if (isBn) {
                                "যেকোনো পকেটে ট্যাপ করে জমা-উত্তোলনের ইতিহাস দেখুন বা নাম পরিবর্তন করুন।"
                            } else {
                                "Tap any pocket to view deposit & withdrawal history or edit it."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp)
                        )
                    }
                }
            }
        }
    }

    // ---------------- GOAL CREATE / EDIT SHEET ----------------
    if (showGoalEditor) {
        var title by remember(editingGoal) { mutableStateOf(editingGoal?.entity?.title ?: "") }
        var targetInput by remember(editingGoal) {
            mutableStateOf(editingGoal?.let { FinanceCalculator.formatMinorForInput(it.entity.targetAmountMinor) } ?: "")
        }
        var initialSavedInput by remember(editingGoal) { mutableStateOf("") }
        var targetDateMillis by remember(editingGoal) { mutableStateOf(editingGoal?.entity?.targetDateMillis) }
        var showDatePicker by remember { mutableStateOf(false) }
        var errorText by remember { mutableStateOf<String?>(null) }

        val goalSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showGoalEditor = false },
            sheetState = goalSheetState,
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
                    text = if (editingGoal == null) strings.addGoal else strings.editGoal,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(14.dp))
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        errorText = null
                    },
                    label = { Text(strings.goalTitleLabel) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("goal_title_input"),
                    shape = RoundedCornerShape(14.dp)
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = targetInput,
                    onValueChange = {
                        targetInput = it
                        errorText = null
                    },
                    label = { Text(strings.targetAmountLabel) },
                    prefix = { Text(currencyPrefix) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("goal_target_input"),
                    shape = RoundedCornerShape(14.dp)
                )
                if (editingGoal == null) {
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = initialSavedInput,
                        onValueChange = { initialSavedInput = it },
                        label = { Text(strings.savedSoFarLabel) },
                        prefix = { Text(currencyPrefix) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )
                }
                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.CalendarMonth, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(targetDateMillis?.let { formatFullDate(it, language) } ?: strings.targetDateOptional)
                }
                errorText?.let {
                    Spacer(Modifier.height(6.dp))
                    Text(text = it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = {
                        val trimmedTitle = title.trim()
                        val targetMinor = FinanceCalculator.parseMajorToMinor(targetInput)
                        val initialMinor = if (initialSavedInput.isBlank()) 0L else {
                            FinanceCalculator.parseMajorToMinor(initialSavedInput) ?: 0L
                        }
                        when {
                            trimmedTitle.isEmpty() -> errorText = strings.goalTitleLabel
                            targetMinor == null -> errorText = strings.validationAmountError
                            else -> {
                                onSaveGoal(
                                    editingGoal?.entity?.id,
                                    trimmedTitle,
                                    targetMinor,
                                    initialMinor,
                                    targetDateMillis,
                                    editingGoal?.entity?.iconKey ?: "savings"
                                )
                                showGoalEditor = false
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = semantic.heroStart,
                        contentColor = PureWhite
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("goal_save_btn"),
                    shape = RoundedCornerShape(999.dp)
                ) { Text(strings.save, fontWeight = FontWeight.SemiBold) }
                if (editingGoal != null) {
                    Spacer(Modifier.height(6.dp))
                    TextButton(
                        onClick = {
                            confirmDeleteGoalId = editingGoal?.entity?.id
                            showGoalEditor = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(strings.delete, color = MaterialTheme.colorScheme.error)
                    }
                }
                Spacer(Modifier.height(18.dp))
            }
        }

        if (showDatePicker) {
            val pickerState = rememberDatePickerState(initialSelectedDateMillis = targetDateMillis)
            DatePickerDialog(
                onDismissRequest = { showDatePicker = false },
                confirmButton = {
                    TextButton(
                        onClick = {
                            pickerState.selectedDateMillis?.let { targetDateMillis = it }
                            showDatePicker = false
                        }
                    ) { Text(strings.save) }
                },
                dismissButton = {
                    TextButton(onClick = { showDatePicker = false }) { Text(strings.cancel) }
                }
            ) { DatePicker(state = pickerState) }
        }
    }

    // ---------------- POCKET CREATE / EDIT SHEET ----------------
    if (showPocketEditor) {
        SavingsPocketEditorSheet(
            editingPocket = editingPocket,
            initialPresetKind = initialPocketKind,
            currencyMode = currencyMode,
            language = language,
            onDismiss = {
                showPocketEditor = false
                editingPocket = null
                initialPocketKind = null
            },
            onSave = { existingId, title, initialSavedMinor, kind ->
                onSaveGoal(
                    existingId,
                    title,
                    FinanceCalculator.SAVINGS_POCKET_TARGET_SENTINEL,
                    initialSavedMinor,
                    null,
                    FinanceCalculator.encodePocketIconKey(kind)
                )
            },
            onRequestDelete = { id ->
                confirmDeleteGoalId = id
                selectedPocketDetailId = null
            }
        )
    }

    // ---------------- POCKET DETAIL / ACTIVITY SHEET ----------------
    if (selectedPocketDetail != null) {
        PocketDetailSheet(
            pocket = selectedPocketDetail,
            currencyMode = currencyMode,
            language = language,
            onDismiss = { selectedPocketDetailId = null },
            onAddClick = { moveMoneyTarget = selectedPocketDetail to false },
            onWithdrawClick = { moveMoneyTarget = selectedPocketDetail to true },
            onEditClick = {
                editingPocket = selectedPocketDetail
                initialPocketKind = null
                selectedPocketDetailId = null
                showPocketEditor = true
            }
        )
    }

    // ---------------- SHARED ADD / WITHDRAW DIALOG ----------------
    val activeMove = moveMoneyTarget
    if (activeMove != null) {
        SavingsMoveMoneyDialog(
            target = activeMove.first,
            isWithdraw = activeMove.second,
            currencyMode = currencyMode,
            language = language,
            onDismiss = { moveMoneyTarget = null },
            onConfirm = { minor, note ->
                if (activeMove.second) {
                    onWithdraw(activeMove.first.entity.id, minor, note)
                } else {
                    onContribute(activeMove.first.entity.id, minor, note)
                }
                moveMoneyTarget = null
            }
        )
    }

    // ---------------- DELETE CONFIRMATION ----------------
    val delId = confirmDeleteGoalId
    if (delId != null) {
        AlertDialog(
            onDismissRequest = { confirmDeleteGoalId = null },
            title = { Text(strings.confirmDeleteTitle) },
            text = { Text(strings.delete) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteGoal(delId)
                        confirmDeleteGoalId = null
                        selectedPocketDetailId = null
                    }
                ) { Text(strings.delete, color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteGoalId = null }) { Text(strings.cancel) }
            }
        )
    }
}
