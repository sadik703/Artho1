package com.example.presentation.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.unit.dp
import com.example.core.localization.LocalArthoStrings
import com.example.core.localization.formatFullDate
import com.example.core.localization.formatMoneyMinor
import com.example.core.localization.iconForCategoryKey
import com.example.domain.FinanceCalculator
import com.example.presentation.ArthoUiState
import com.example.presentation.GoalUiItem
import com.example.presentation.components.EmptyStateCard
import com.example.ui.theme.LocalArthoColors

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
    val semantic = LocalArthoColors.current
    val currencyMode = uiState.preferences.currencyDisplayMode
    val language = uiState.preferences.language

    var showGoalEditor by remember { mutableStateOf(false) }
    var editingGoal by remember { mutableStateOf<GoalUiItem?>(null) }
    var contributingGoal by remember { mutableStateOf<GoalUiItem?>(null) }
    var confirmDeleteGoalId by remember { mutableStateOf<String?>(null) }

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
                        text = strings.savingsGoals,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.Bold
                    )
                    Button(
                        onClick = {
                            editingGoal = null
                            showGoalEditor = true
                        },
                        modifier = Modifier.testTag("add_goal_btn"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.addGoal)
                    }
                }
            }

            if (uiState.goals.isNotEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.Savings,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                            Spacer(Modifier.width(14.dp))
                            Column {
                                Text(
                                    text = strings.totalSavedLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = formatMoneyMinor(uiState.totalGoalSavedMinor, currencyMode),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            if (uiState.goals.isEmpty()) {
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
                items(uiState.goals, key = { it.entity.id }) { goalItem ->
                    val goal = goalItem.entity
                    val comp = goalItem.computation

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = iconForCategoryKey(goal.iconKey),
                                        contentDescription = goal.title,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = goal.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    goal.targetDateMillis?.let { targetDate ->
                                        Text(
                                            text = formatFullDate(targetDate, language),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        editingGoal = goalItem
                                        showGoalEditor = true
                                    }
                                ) {
                                    Icon(Icons.Rounded.Edit, contentDescription = strings.editGoal)
                                }
                                IconButton(
                                    onClick = { confirmDeleteGoalId = goal.id }
                                ) {
                                    Icon(
                                        Icons.Rounded.Delete,
                                        contentDescription = strings.delete,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }

                            if (comp.isCompleted) {
                                Spacer(Modifier.height(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = semantic.incomeBackground
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = semantic.incomeText,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = if (comp.isOverfunded) "${strings.goalOverfundedBadge} (${comp.actualPercent}%)" else strings.goalCompletedBadge,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = semantic.incomeText
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.height(10.dp))
                            LinearProgressIndicator(
                                progress = { comp.visualFraction },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(999.dp)),
                                color = if (comp.isCompleted) semantic.incomeText else MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = formatMoneyMinor(comp.savedMinor, currencyMode),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${formatMoneyMinor(comp.targetMinor, currencyMode)} (${comp.actualPercent.coerceAtMost(999)}%)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            if (goalItem.contributions.isNotEmpty()) {
                                Spacer(Modifier.height(10.dp))
                                HorizontalDivider()
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = strings.contributionHistory,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                goalItem.contributions.take(3).forEach { contrib ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = contrib.note.ifBlank { formatFullDate(contrib.contributionDateMillis, language) },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "+${formatMoneyMinor(contrib.amountMinor, currencyMode)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = semantic.incomeText,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.height(12.dp))
                            OutlinedButton(
                                onClick = { contributingGoal = goalItem },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("goal_contribute_btn_${goal.id}"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.contribute)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showGoalEditor) {
        var title by remember(editingGoal) { mutableStateOf(editingGoal?.entity?.title ?: "") }
        var targetInput by remember(editingGoal) {
            mutableStateOf(
                editingGoal?.let { FinanceCalculator.formatMinorForInput(it.entity.targetAmountMinor) } ?: ""
            )
        }
        var initialSavedInput by remember(editingGoal) { mutableStateOf("") }
        var targetDateMillis by remember(editingGoal) {
            mutableStateOf(editingGoal?.entity?.targetDateMillis)
        }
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
                    style = MaterialTheme.typography.titleLarge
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    OutlinedButton(onClick = { showDatePicker = true }) {
                        Icon(Icons.Rounded.CalendarMonth, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            targetDateMillis?.let { formatFullDate(it, language) } ?: strings.targetDateOptional
                        )
                    }
                    if (targetDateMillis != null) {
                        TextButton(onClick = { targetDateMillis = null }) {
                            Text(strings.clearDate)
                        }
                    }
                }
                if (errorText != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = errorText!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = {
                        val targetMinor = FinanceCalculator.parseMajorToMinor(targetInput)
                        val initialMinor = if (initialSavedInput.isBlank()) {
                            0L
                        } else {
                            FinanceCalculator.parseMajorToMinor(initialSavedInput) ?: 0L
                        }
                        when {
                            title.isBlank() -> errorText = strings.validationGoalTitleError
                            targetMinor == null -> errorText = strings.validationAmountError
                            else -> {
                                onSaveGoal(
                                    editingGoal?.entity?.id,
                                    title,
                                    targetMinor,
                                    initialMinor,
                                    targetDateMillis,
                                    "savings"
                                )
                                showGoalEditor = false
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("save_goal_btn"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(strings.save)
                }
                Spacer(Modifier.height(20.dp))
            }
        }

        if (showDatePicker) {
            val pickerState = rememberDatePickerState(
                initialSelectedDateMillis = targetDateMillis ?: System.currentTimeMillis()
            )
            DatePickerDialog(
                onDismissRequest = { showDatePicker = false },
                confirmButton = {
                    TextButton(
                        onClick = {
                            targetDateMillis = pickerState.selectedDateMillis
                            showDatePicker = false
                        }
                    ) { Text(strings.save) }
                },
                dismissButton = {
                    TextButton(onClick = { showDatePicker = false }) { Text(strings.cancel) }
                }
            ) {
                DatePicker(state = pickerState)
            }
        }
    }

    val targetGoalForContrib = contributingGoal
    if (targetGoalForContrib != null) {
        var amountInput by remember { mutableStateOf("") }
        var noteInput by remember { mutableStateOf("") }
        var errorText by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { contributingGoal = null },
            title = { Text("${strings.contribute} • ${targetGoalForContrib.entity.title}") },
            text = {
                Column {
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
                        supportingText = errorText?.let { msg -> { Text(msg) } },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("contribution_amount_input")
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = noteInput,
                        onValueChange = { noteInput = it },
                        label = { Text(strings.noteOptionalLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val minor = FinanceCalculator.parseMajorToMinor(amountInput)
                        if (minor == null) {
                            errorText = strings.validationAmountError
                        } else {
                            onContribute(targetGoalForContrib.entity.id, minor, noteInput)
                            contributingGoal = null
                        }
                    },
                    modifier = Modifier.testTag("save_contribution_btn")
                ) {
                    Text(strings.save)
                }
            },
            dismissButton = {
                TextButton(onClick = { contributingGoal = null }) {
                    Text(strings.cancel)
                }
            }
        )
    }

    val deleteGoalId = confirmDeleteGoalId
    if (deleteGoalId != null) {
        AlertDialog(
            onDismissRequest = { confirmDeleteGoalId = null },
            title = { Text(strings.confirmDeleteTitle) },
            text = { Text(strings.confirmDeleteGoalMsg) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteGoal(deleteGoalId)
                        confirmDeleteGoalId = null
                    }
                ) {
                    Text(strings.delete, color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteGoalId = null }) {
                    Text(strings.cancel)
                }
            }
        )
    }
}
