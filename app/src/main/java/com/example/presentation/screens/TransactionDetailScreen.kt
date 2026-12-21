package com.example.presentation.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.localization.LocalArthoStrings
import com.example.core.localization.formatFullDate
import com.example.core.localization.formatMoneyMinor
import com.example.core.localization.formatTimeShort
import com.example.core.localization.iconForCategoryKey
import com.example.core.localization.resolveCategoryLabel
import com.example.data.local.CategoryEntity
import com.example.data.local.TransactionEntity
import com.example.domain.model.ArthoLanguage
import com.example.domain.model.CurrencyDisplayMode
import com.example.domain.model.RecordSyncStatus
import com.example.domain.model.TransactionType
import com.example.presentation.components.CircleIconButton
import com.example.presentation.components.HairlineDivider
import com.example.ui.theme.DeepEmerald
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftMint

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionDetailScreen(
    transaction: TransactionEntity,
    category: CategoryEntity?,
    currencyMode: CurrencyDisplayMode,
    language: ArthoLanguage,
    onBack: () -> Unit,
    onEdit: (TransactionEntity) -> Unit,
    onDuplicate: (TransactionEntity) -> Unit,
    onExportMonthCsv: () -> Unit,
    onDelete: (String) -> Unit
) {
    BackHandler(onBack = onBack)

    val strings = LocalArthoStrings.current
    val txType = TransactionType.fromRaw(transaction.type)
    val categoryLabel = resolveCategoryLabel(category, strings)
    val titleText = if (transaction.note.isNotBlank()) transaction.note else categoryLabel
    val isBn = language == ArthoLanguage.BN

    var showOptionsSheet by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val syncLabel = when (RecordSyncStatus.fromRaw(transaction.syncStatus)) {
        RecordSyncStatus.SYNCED -> strings.syncSynced
        RecordSyncStatus.LOCAL_ONLY, RecordSyncStatus.PENDING -> if (isBn) "ফোনে সংরক্ষিত" else "Saved on device"
        RecordSyncStatus.ERROR -> strings.syncNeedsAttention
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 12.dp)
            ) {
                // Header: circular back, centered title, circular overflow menu
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    CircleIconButton(
                        icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = "Back",
                        onClick = onBack,
                        testTag = "detail_back_btn"
                    )
                    Text(
                        text = if (isBn) "লেনদেন" else "Transaction",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    CircleIconButton(
                        icon = Icons.Rounded.MoreHoriz,
                        contentDescription = "More options",
                        onClick = { showOptionsSheet = true },
                        testTag = "detail_options_btn"
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Deep emerald hero card matching Transaction_details_9f1c5250.png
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
                        Text(
                            text = titleText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = SoftMint.copy(alpha = 0.85f)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = formatMoneyMinor(
                                amountMinor = transaction.amountMinor,
                                currencyMode = currencyMode,
                                signedType = txType
                            ),
                            style = MaterialTheme.typography.displaySmall.copy(
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = PureWhite
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = PureWhite.copy(alpha = 0.14f)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Icon(
                                        imageVector = iconForCategoryKey(category?.iconKey ?: "category"),
                                        contentDescription = null,
                                        tint = PureWhite,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = categoryLabel,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = PureWhite
                                    )
                                }
                            }
                            Text(
                                text = "${formatFullDate(transaction.transactionDateMillis, language)} · ${formatTimeShort(transaction.transactionDateMillis)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = SoftMint.copy(alpha = 0.82f)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Grouped white detail rows card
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
                        DetailInfoRow(
                            label = if (isBn) "ধরন" else "Type",
                            value = if (txType == TransactionType.INCOME) strings.incomeLabel else strings.expenseLabel
                        )
                        HairlineDivider()
                        DetailInfoRow(
                            label = strings.categoryLabel,
                            value = categoryLabel
                        )
                        HairlineDivider()
                        DetailInfoRow(
                            label = strings.dateLabel,
                            value = formatFullDate(transaction.transactionDateMillis, language)
                        )
                        HairlineDivider()
                        DetailInfoRow(
                            label = if (isBn) "সময়" else "Time",
                            value = formatTimeShort(transaction.transactionDateMillis)
                        )
                        if (transaction.note.isNotBlank()) {
                            HairlineDivider()
                            DetailInfoRow(
                                label = if (isBn) "নোট" else "Note",
                                value = transaction.note
                            )
                        }
                        HairlineDivider()
                        DetailInfoRow(
                            label = if (isBn) "সিঙ্ক অবস্থা" else "Sync status",
                            value = syncLabel,
                            valueColor = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                // Full-width white pill Edit button
                Button(
                    onClick = { onEdit(transaction) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("detail_edit_btn"),
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Text(
                        text = strings.editTransaction,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Full-width soft rose pill Delete button
                Button(
                    onClick = { showDeleteConfirm = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("detail_delete_btn"),
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text(
                        text = if (isBn) "লেনদেন মুছুন" else "Delete transaction",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = if (isBn) {
                        "মুছে ফেললে আপনার দৈনিক, বাজেট এবং রিপোর্টের মোট হিসাব হালনাগাদ হবে।"
                    } else {
                        "Deleting updates your daily, budget and report totals."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    // Options menu bottom sheet matching Options_menu_148be719.png
    if (showOptionsSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showOptionsSheet = false },
            sheetState = sheetState,
            contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
            containerColor = MaterialTheme.colorScheme.surface,
            modifier = Modifier.statusBarsPadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 6.dp)
            ) {
                Text(
                    text = titleText,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${formatMoneyMinor(transaction.amountMinor, currencyMode, signedType = txType)} · $categoryLabel · ${formatFullDate(transaction.transactionDateMillis, language)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(14.dp))

                OptionSheetRow(
                    label = strings.editTransaction,
                    onClick = {
                        showOptionsSheet = false
                        onEdit(transaction)
                    },
                    testTag = "opt_edit_btn"
                )
                HairlineDivider()
                OptionSheetRow(
                    label = if (isBn) "কপি করুন" else "Duplicate",
                    onClick = {
                        showOptionsSheet = false
                        onDuplicate(transaction)
                    },
                    testTag = "opt_duplicate_btn"
                )
                HairlineDivider()
                OptionSheetRow(
                    label = if (isBn) "এই মাসের CSV এক্সপোর্ট করুন" else "Export this month as CSV",
                    onClick = {
                        showOptionsSheet = false
                        onExportMonthCsv()
                    },
                    testTag = "opt_export_csv_btn"
                )
                HairlineDivider()
                OptionSheetRow(
                    label = if (isBn) "লেনদেন মুছুন" else "Delete transaction",
                    textColor = MaterialTheme.colorScheme.error,
                    onClick = {
                        showOptionsSheet = false
                        showDeleteConfirm = true
                    },
                    testTag = "opt_delete_btn"
                )
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(strings.confirmDeleteTitle) },
            text = { Text(strings.confirmDeleteTransactionMsg) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete(transaction.id)
                    }
                ) {
                    Text(strings.delete, color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(strings.cancel)
                }
            }
        )
    }
}

@Composable
private fun DetailInfoRow(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface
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
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = valueColor,
            textAlign = TextAlign.End
        )
    }
}

@Composable
private fun OptionSheetRow(
    label: String,
    onClick: () -> Unit,
    textColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
    testTag: String
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 16.dp)
            .testTag(testTag)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = textColor
        )
    }
}
