package com.example.presentation.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.Savings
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
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.core.localization.formatFullDate
import com.example.core.localization.formatMoneyMinor
import com.example.domain.FinanceCalculator
import com.example.domain.model.ArthoLanguage
import com.example.presentation.ArthoUiState
import com.example.presentation.GoalUiItem
import com.example.presentation.components.EmptyStateCard
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.DeepEmerald
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftMint

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalsScreen(
    uiState: ArthoUiState,
    onSaveGoal: (existingId: String?, title: String, targetMinor: Long, initialSavedMinor: Long, targetDateMillis: Long?, iconKey: String) -> Unit,
    onContribute: (goalId: String, amountMinor: Long, note: String) -> Unit,
    onDeleteGoal: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalArthoStrings.current
    val currencyMode = uiState.preferences.currencyDisplayMode
    val language = uiState.preferences.language
    val isBn = language == ArthoLanguage.BN

    var showGoalEditor by remember { mutableStateOf(false) }
    var editingGoal by remember { mutableStateOf<GoalUiItem?>(null) }
    var contributingGoal by remember { mutableStateOf<GoalUiItem?>(null) }
    var confirmDeleteGoalId by remember { mutableStateOf<String?>(null) }

    val featuredGoal = uiState.goals.firstOrNull()
    val otherGoals = if (uiState.goals.size > 1) uiState.goals.drop(1) else emptyList()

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
                        text = if (isBn) "লক্ষ্য" else "Goals",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Surface(
                        onClick = {
                            editingGoal = null
                            showGoalEditor = true
                        },
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.testTag("add_goal_btn")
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
                                text = strings.addGoal,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            if (featuredGoal == null) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.Savings,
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
                // Dark emerald featured goal card matching Goals_b795397f.png
                item {
                    val goal = featuredGoal.entity
                    val comp = featuredGoal.computation
                    val targetSub = buildString {
                        append("of ${formatMoneyMinor(goal.targetAmountMinor, currencyMode)}")
                        goal.targetDateMillis?.let { target ->
                            append(" · ")
                            append(formatFullDate(target, language))
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                editingGoal = featuredGoal
                                showGoalEditor = true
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
                                text = goal.title,
                                style = MaterialTheme.typography.bodyMedium,
                                color = SoftMint.copy(alpha = 0.85f)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = formatMoneyMinor(goal.savedAmountMinor, currencyMode),
                                style = MaterialTheme.typography.displaySmall.copy(
                                    fontWeight = FontWeight.ExtraBold
                                ),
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
                                color = ChampagneGold,
                                trackColor = PureWhite.copy(alpha = 0.18f)
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = { contributingGoal = featuredGoal },
                                    shape = RoundedCornerShape(999.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = PureWhite,
                                        contentColor = DeepEmerald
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
                                            text = "${formatMoneyMinor(goal.savedAmountMinor, currencyMode)} of ${formatMoneyMinor(goal.targetAmountMinor, currencyMode)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Surface(
                                        onClick = { contributingGoal = goalItem },
                                        shape = RoundedCornerShape(999.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier.testTag("goal_add_btn_${goal.id}")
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
                                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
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
        }
    }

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
                    prefix = { Text("৳ ") },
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
                        prefix = { Text("৳ ") },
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("goal_save_btn"),
                    shape = RoundedCornerShape(999.dp)
                ) { Text(strings.save) }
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

    val contribTarget = contributingGoal
    if (contribTarget != null) {
        var amountInput by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("") }
        var errorText by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { contributingGoal = null },
            title = { Text("${strings.contribute}: ${contribTarget.entity.title}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = amountInput,
                        onValueChange = {
                            amountInput = it
                            errorText = null
                        },
                        label = { Text(strings.contributionAmountLabel) },
                        prefix = { Text("৳ ") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        isError = errorText != null,
                        modifier = Modifier.testTag("goal_contrib_amount_input")
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text(strings.noteOptionalLabel) },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val minor = FinanceCalculator.parseMajorToMinor(amountInput)
                        if (minor == null) {
                            errorText = strings.validationAmountError
                        } else {
                            onContribute(contribTarget.entity.id, minor, note)
                            contributingGoal = null
                        }
                    },
                    modifier = Modifier.testTag("goal_contrib_save_btn")
                ) { Text(strings.save) }
            },
            dismissButton = {
                TextButton(onClick = { contributingGoal = null }) { Text(strings.cancel) }
            }
        )
    }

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
                    }
                ) { Text(strings.delete, color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteGoalId = null }) { Text(strings.cancel) }
            }
        )
    }
}
