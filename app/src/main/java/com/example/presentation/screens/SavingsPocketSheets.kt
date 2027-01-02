package com.example.presentation.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.localization.LocalArthoStrings
import com.example.core.localization.formatFullDate
import com.example.core.localization.formatMoneyMinor
import com.example.domain.FinanceCalculator
import com.example.domain.model.ArthoLanguage
import com.example.domain.model.CurrencyDisplayMode
import com.example.presentation.GoalUiItem
import com.example.presentation.components.HairlineDivider
import com.example.ui.theme.LocalArthoColors
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftMint

internal data class PocketPreset(
    val kind: String,
    val labelEn: String,
    val labelBn: String,
    val icon: ImageVector,
    val tintHex: Long
) {
    fun label(isBn: Boolean): String = if (isBn) labelBn else labelEn
}

internal val SavingsPocketPresets = listOf(
    PocketPreset("bank", "Bank", "ব্যাংক", Icons.Rounded.AccountBalance, 0xFF1D4E89),
    PocketPreset("bkash", "bKash / MFS", "বিকাশ / এমএফএস", Icons.Rounded.PhoneAndroid, 0xFFD81B60),
    PocketPreset("cash", "Cash", "নগদ", Icons.Rounded.Payments, 0xFF2E7D32),
    PocketPreset("dps", "DPS / FDR", "ডিপিএস / এফডিআর", Icons.AutoMirrored.Rounded.TrendingUp, 0xFF5C4B99),
    PocketPreset("emergency", "Emergency", "জরুরি তহবিল", Icons.Rounded.HealthAndSafety, 0xFFC25934),
    PocketPreset("general", "General", "সাধারণ সঞ্চয়", Icons.Rounded.AccountBalanceWallet, 0xFF113D31)
)

internal fun presetForPocketIconKey(iconKey: String): PocketPreset {
    val kind = FinanceCalculator.decodePocketKind(iconKey)
    return SavingsPocketPresets.firstOrNull { it.kind == kind } ?: SavingsPocketPresets.last()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SavingsPocketEditorSheet(
    editingPocket: GoalUiItem?,
    initialPresetKind: String?,
    currencyMode: CurrencyDisplayMode,
    language: ArthoLanguage,
    onDismiss: () -> Unit,
    onSave: (existingId: String?, title: String, initialSavedMinor: Long, kind: String) -> Unit,
    onRequestDelete: (String) -> Unit
) {
    val strings = LocalArthoStrings.current
    val semantic = LocalArthoColors.current
    val isBn = language == ArthoLanguage.BN
    val currencyPrefix = if (currencyMode == CurrencyDisplayMode.SYMBOL) "৳ " else "BDT "

    val defaultKind = editingPocket?.let { FinanceCalculator.decodePocketKind(it.entity.iconKey) }
        ?: initialPresetKind
        ?: "bank"
    var selectedKind by remember(editingPocket, initialPresetKind) { mutableStateOf(defaultKind) }
    var title by remember(editingPocket, initialPresetKind) {
        mutableStateOf(
            editingPocket?.entity?.title
                ?: initialPresetKind?.let { k ->
                    SavingsPocketPresets.firstOrNull { it.kind == k }?.label(isBn)
                }
                ?: ""
        )
    }
    var startingBalanceInput by remember(editingPocket) { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        modifier = Modifier.statusBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (editingPocket == null) {
                    if (isBn) "নতুন সঞ্চয় পকেট" else "New savings pocket"
                } else {
                    if (isBn) "পকেট সম্পাদনা" else "Edit pocket"
                },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = if (isBn) "ধরন বাছাই করুন" else "Choose a type",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SavingsPocketPresets.forEach { preset ->
                    val selected = selectedKind == preset.kind
                    val tint = Color(preset.tintHex)
                    Surface(
                        onClick = {
                            val previousPresetLabel = SavingsPocketPresets
                                .firstOrNull { it.kind == selectedKind }
                                ?.label(isBn)
                            selectedKind = preset.kind
                            if (title.isBlank() || title == previousPresetLabel) {
                                title = preset.label(isBn)
                            }
                            errorText = null
                        },
                        shape = RoundedCornerShape(999.dp),
                        color = if (selected) semantic.heroStart else MaterialTheme.colorScheme.surfaceContainerLow,
                        border = if (selected) null else BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("pocket_preset_${preset.kind}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                        ) {
                            Icon(
                                imageVector = preset.icon,
                                contentDescription = null,
                                tint = if (selected) PureWhite else tint,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = preset.label(isBn),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selected) PureWhite else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = {
                    if (it.length <= 80) title = it
                    errorText = null
                },
                label = { Text(if (isBn) "পকেটের নাম" else "Pocket name") },
                placeholder = { Text(if (isBn) "যেমন: ব্র্যাক ব্যাংক, বিকাশ সেভিংস" else "e.g., City Bank, bKash Savings") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pocket_title_input")
            )

            if (editingPocket == null) {
                OutlinedTextField(
                    value = startingBalanceInput,
                    onValueChange = {
                        startingBalanceInput = it
                        errorText = null
                    },
                    label = { Text(if (isBn) "শুরুর ব্যালেন্স (ঐচ্ছিক)" else "Starting balance (optional)") },
                    prefix = { Text(currencyPrefix) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pocket_initial_input")
                )
            }

            errorText?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Spacer(Modifier.height(4.dp))

            Button(
                onClick = {
                    val trimmed = title.trim()
                    val initialMinor = if (startingBalanceInput.isBlank()) {
                        0L
                    } else {
                        FinanceCalculator.parseMajorToMinor(startingBalanceInput)
                    }
                    when {
                        trimmed.isEmpty() -> errorText = if (isBn) "পকেটের নাম লিখুন" else "Enter a pocket name"
                        initialMinor == null -> errorText = strings.validationAmountError
                        else -> {
                            onSave(editingPocket?.entity?.id, trimmed, initialMinor, selectedKind)
                            onDismiss()
                        }
                    }
                },
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = semantic.heroStart,
                    contentColor = PureWhite
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("pocket_save_btn")
            ) {
                Text(strings.save, fontWeight = FontWeight.SemiBold)
            }

            if (editingPocket != null) {
                TextButton(
                    onClick = {
                        onRequestDelete(editingPocket.entity.id)
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(strings.delete, color = MaterialTheme.colorScheme.error)
                }
            }

            Spacer(Modifier.height(10.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PocketDetailSheet(
    pocket: GoalUiItem,
    currencyMode: CurrencyDisplayMode,
    language: ArthoLanguage,
    onDismiss: () -> Unit,
    onAddClick: () -> Unit,
    onWithdrawClick: () -> Unit,
    onEditClick: () -> Unit
) {
    val semantic = LocalArthoColors.current
    val isBn = language == ArthoLanguage.BN
    val preset = presetForPocketIconKey(pocket.entity.iconKey)
    val sortedContribs = remember(pocket.contributions) {
        pocket.contributions.sortedByDescending { it.contributionDateMillis }
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        modifier = Modifier.statusBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(preset.tintHex).copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = preset.icon,
                            contentDescription = null,
                            tint = Color(preset.tintHex),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = pocket.entity.title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = preset.label(isBn),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = onEditClick,
                    modifier = Modifier.testTag("pocket_edit_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = if (isBn) "সম্পাদনা" else "Edit",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Pocket balance banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Brush.linearGradient(listOf(semantic.heroStart, semantic.heroEnd)))
                    .padding(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Column {
                        Text(
                            text = if (isBn) "বর্তমান ব্যালেন্স" else "Current balance",
                            style = MaterialTheme.typography.bodySmall,
                            color = SoftMint.copy(alpha = 0.82f)
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = formatMoneyMinor(pocket.entity.savedAmountMinor, currencyMode),
                            style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = PureWhite
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onAddClick,
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PureWhite,
                                contentColor = semantic.heroStart
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("pocket_detail_add_btn")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isBn) "জমা" else "Add", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = onWithdrawClick,
                            enabled = pocket.entity.savedAmountMinor > 0L,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(
                                1.2.dp,
                                PureWhite.copy(alpha = if (pocket.entity.savedAmountMinor > 0L) 0.55f else 0.22f)
                            ),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = PureWhite,
                                disabledContentColor = PureWhite.copy(alpha = 0.4f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("pocket_detail_withdraw_btn")
                        ) {
                            Icon(Icons.Rounded.Remove, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isBn) "উত্তোলন" else "Withdraw", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Text(
                text = if (isBn) "সাম্প্রতিক লেনদেন" else "Recent activity",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            if (sortedContribs.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isBn) {
                            "এখনো কোনো জমা বা উত্তোলনের হিসাব নেই।"
                        } else {
                            "No deposits or withdrawals logged yet."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        sortedContribs.forEachIndexed { idx, contrib ->
                            val isWithdraw = FinanceCalculator.isWithdrawalContribution(contrib.note)
                            val displayNote = FinanceCalculator.decodeContributionNote(contrib.note)
                            val iconTint = if (isWithdraw) semantic.expenseText else MaterialTheme.colorScheme.primary
                            val badgeBg = if (isWithdraw) {
                                semantic.expenseText.copy(alpha = 0.14f)
                            } else {
                                MaterialTheme.colorScheme.primaryContainer
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(badgeBg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isWithdraw) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward,
                                        contentDescription = null,
                                        tint = iconTint,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = displayNote.ifBlank {
                                            if (isWithdraw) {
                                                if (isBn) "উত্তোলন" else "Withdrawn"
                                            } else {
                                                if (isBn) "জমা" else "Added"
                                            }
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = formatFullDate(contrib.contributionDateMillis, language),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "${if (isWithdraw) "−" else "+"}${formatMoneyMinor(contrib.amountMinor, currencyMode)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = iconTint
                                )
                            }
                            if (idx < sortedContribs.lastIndex) {
                                HairlineDivider(modifier = Modifier.padding(horizontal = 14.dp))
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
internal fun SavingsMoveMoneyDialog(
    target: GoalUiItem,
    isWithdraw: Boolean,
    currencyMode: CurrencyDisplayMode,
    language: ArthoLanguage,
    onDismiss: () -> Unit,
    onConfirm: (amountMinor: Long, note: String) -> Unit
) {
    val strings = LocalArthoStrings.current
    val semantic = LocalArthoColors.current
    val isBn = language == ArthoLanguage.BN
    val currencyPrefix = if (currencyMode == CurrencyDisplayMode.SYMBOL) "৳ " else "BDT "

    var amountInput by remember(target.entity.id, isWithdraw) { mutableStateOf("") }
    var note by remember(target.entity.id, isWithdraw) { mutableStateOf("") }
    var errorText by remember(target.entity.id, isWithdraw) { mutableStateOf<String?>(null) }

    val quickAmounts = if (isWithdraw) listOf(500L, 1000L) else listOf(500L, 1000L, 5000L)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isWithdraw) {
                    if (isBn) "উত্তোলন: ${target.entity.title}" else "Withdraw from ${target.entity.title}"
                } else {
                    "${strings.contribute}: ${target.entity.title}"
                }
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (isBn) {
                        "বর্তমান ব্যালেন্স: ${formatMoneyMinor(target.entity.savedAmountMinor, currencyMode)}"
                    } else {
                        "Current balance: ${formatMoneyMinor(target.entity.savedAmountMinor, currencyMode)}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickAmounts.forEach { major ->
                        val minor = major * 100L
                        val enabled = !isWithdraw || minor <= target.entity.savedAmountMinor
                        Surface(
                            onClick = {
                                if (enabled) {
                                    amountInput = major.toString()
                                    errorText = null
                                }
                            },
                            enabled = enabled,
                            shape = RoundedCornerShape(999.dp),
                            color = if (enabled) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text(
                                text = formatMoneyMinor(minor, currencyMode),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (enabled) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                },
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                    if (isWithdraw && target.entity.savedAmountMinor > 0L) {
                        Surface(
                            onClick = {
                                amountInput = FinanceCalculator.formatMinorForInput(target.entity.savedAmountMinor)
                                errorText = null
                            },
                            shape = RoundedCornerShape(999.dp),
                            color = semantic.expenseText.copy(alpha = 0.14f),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text(
                                text = if (isBn) "সব" else "All",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = semantic.expenseText,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = amountInput,
                    onValueChange = {
                        amountInput = it
                        errorText = null
                    },
                    label = { Text(strings.contributionAmountLabel) },
                    prefix = { Text(currencyPrefix) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    isError = errorText != null,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("goal_contrib_amount_input")
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { if (it.length <= 180) note = it },
                    label = { Text(strings.noteOptionalLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )
                errorText?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val minor = FinanceCalculator.parseMajorToMinor(amountInput)
                    when {
                        minor == null -> errorText = strings.validationAmountError
                        isWithdraw && minor > target.entity.savedAmountMinor -> {
                            errorText = if (isBn) {
                                "ব্যালেন্সের চেয়ে বেশি উত্তোলন করা যাবে না।"
                            } else {
                                "Cannot withdraw more than the pocket balance."
                            }
                        }
                        else -> onConfirm(minor, note)
                    }
                },
                modifier = Modifier.testTag("goal_contrib_save_btn")
            ) {
                Text(
                    text = if (isWithdraw) {
                        if (isBn) "উত্তোলন" else "Withdraw"
                    } else {
                        strings.save
                    },
                    color = if (isWithdraw) semantic.expenseText else MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}
