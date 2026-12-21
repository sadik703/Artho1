package com.example.presentation.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.core.localization.LocalArthoStrings
import com.example.core.localization.syncStateLabel
import com.example.data.remote.GoogleAuthHelper
import com.example.domain.model.ArthoLanguage
import com.example.domain.model.CurrencyDisplayMode
import com.example.domain.model.ThemePreference
import com.example.presentation.ArthoUiState
import com.example.presentation.components.CircleIconButton
import com.example.presentation.components.GoogleSignInButton
import com.example.presentation.components.HairlineDivider
import com.example.presentation.components.SyncStatusChip

private enum class SettingsPickerDialog {
    LANGUAGE,
    CURRENCY,
    APPEARANCE,
    BACKUP_EXPORT,
    PRIVACY
}

@Composable
fun SettingsScreen(
    uiState: ArthoUiState,
    onBack: () -> Unit,
    onSelectLanguage: (ArthoLanguage) -> Unit,
    onSelectCurrencyMode: (CurrencyDisplayMode) -> Unit,
    onSelectTheme: (ThemePreference) -> Unit,
    onSyncNow: () -> Unit,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    onSignedOut: () -> Unit,
    onDeleteCloudData: () -> Unit,
    onOpenCategories: () -> Unit,
    onExportAllCsv: () -> Unit,
    onExportJsonBackup: () -> Unit,
    onRestoreJsonBackup: () -> Unit,
    onClearLocalData: () -> Unit,
    onReplayOnboarding: () -> Unit,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() }
) {
    BackHandler(onBack = onBack)

    val strings = LocalArthoStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val isBn = uiState.preferences.language == ArthoLanguage.BN

    var isSigningIn by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }
    var activePicker by remember { mutableStateOf<SettingsPickerDialog?>(null) }
    var confirmDeleteCloud by remember { mutableStateOf(false) }
    var confirmClearLocal by remember { mutableStateOf(false) }

    val displayName = uiState.signedInDisplayName?.takeIf { it.isNotBlank() }
        ?: uiState.signedInEmail?.substringBefore("@")?.takeIf { it.isNotBlank() }
        ?: if (isBn) "লোকাল অ্যাকাউন্ট" else "Local account"
    val avatarLetter = if (uiState.signedInUid != null) {
        displayName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "A"
    } else {
        "A"
    }

    val themeLabel = when (uiState.preferences.themePreference) {
        ThemePreference.SYSTEM -> strings.themeSystem
        ThemePreference.LIGHT -> strings.themeLight
        ThemePreference.DARK -> strings.themeDark
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header: circular back + centered Settings title
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        CircleIconButton(
                            icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = "Back",
                            onClick = onBack,
                            testTag = "settings_back_btn"
                        )
                        Text(
                            text = strings.settingsTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.size(48.dp))
                    }
                }

                // Profile & Google Sign-In Card matching Settings_7d7a4b0a.png
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = avatarLetter,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = displayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = if (uiState.signedInUid == null) {
                                            if (isBn) "শুধু এই ফোনে। ব্যাকআপের জন্য সাইন ইন করুন।"
                                            else "Local only. Sign in to back up."
                                        } else {
                                            uiState.signedInEmail ?: syncStateLabel(uiState.syncBannerState, strings)
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            if (uiState.signedInUid == null) {
                                GoogleSignInButton(
                                    text = strings.signInWithGoogle,
                                    isLoading = isSigningIn,
                                    testTag = "google_sign_in_btn",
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
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = authError.orEmpty(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            } else {
                                SyncStatusChip(
                                    syncState = uiState.syncBannerState,
                                    onClick = onSyncNow
                                )
                                if (!uiState.lastSyncError.isNullOrBlank()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = uiState.lastSyncError,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Button(
                                        onClick = onSyncNow,
                                        enabled = !uiState.isSyncing,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("sync_now_btn"),
                                        shape = RoundedCornerShape(999.dp)
                                    ) {
                                        Icon(Icons.Rounded.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(strings.syncNow, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            GoogleAuthHelper.signOut(credentialManager, scope) {
                                                onSignedOut()
                                            }
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("sign_out_btn"),
                                        shape = RoundedCornerShape(999.dp)
                                    ) {
                                        Icon(Icons.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(strings.signOut, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }
                }

                // PREFERENCES section
                item {
                    SectionLabel(strings.preferencesSection.uppercase())
                    Spacer(modifier = Modifier.height(8.dp))
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 4.dp)
                        ) {
                            SettingsRow(
                                label = strings.languageSetting,
                                value = if (uiState.preferences.language == ArthoLanguage.BN) "বাংলা" else "English",
                                onClick = { activePicker = SettingsPickerDialog.LANGUAGE },
                                testTag = "settings_lang_row"
                            )
                            HairlineDivider()
                            SettingsRow(
                                label = strings.currencyDisplaySetting,
                                value = if (uiState.preferences.currencyDisplayMode == CurrencyDisplayMode.SYMBOL) "৳" else "BDT",
                                onClick = { activePicker = SettingsPickerDialog.CURRENCY },
                                testTag = "settings_curr_row"
                            )
                            HairlineDivider()
                            SettingsRow(
                                label = strings.themeSetting,
                                value = themeLabel,
                                onClick = { activePicker = SettingsPickerDialog.APPEARANCE },
                                testTag = "settings_theme_row"
                            )
                            HairlineDivider()
                            SettingsRow(
                                label = strings.categoriesSection,
                                value = "${uiState.categories.count { !it.isArchived }}",
                                showChevron = true,
                                onClick = onOpenCategories,
                                testTag = "settings_categories_row"
                            )
                        }
                    }
                }

                // DATA & PRIVACY section
                item {
                    SectionLabel(if (isBn) "ডেটা ও গোপনীয়তা" else "DATA & PRIVACY")
                    Spacer(modifier = Modifier.height(8.dp))
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 4.dp)
                        ) {
                            SettingsRow(
                                label = strings.backupExportSection,
                                value = "CSV · JSON",
                                valueColor = MaterialTheme.colorScheme.primary,
                                onClick = { activePicker = SettingsPickerDialog.BACKUP_EXPORT },
                                testTag = "settings_backup_row"
                            )
                            HairlineDivider()
                            SettingsRow(
                                label = if (isBn) "সিঙ্ক অবস্থা" else "Sync status",
                                value = syncStateLabel(uiState.syncBannerState, strings),
                                onClick = {
                                    if (uiState.signedInUid != null) onSyncNow()
                                },
                                testTag = "settings_sync_row"
                            )
                            HairlineDivider()
                            SettingsRow(
                                label = strings.replayOnboarding,
                                value = "",
                                showChevron = true,
                                onClick = onReplayOnboarding,
                                testTag = "settings_replay_intro_row"
                            )
                            HairlineDivider()
                            SettingsRow(
                                label = strings.privacyNoticeTitle,
                                value = if (isBn) "পড়ুন" else "Read",
                                onClick = { activePicker = SettingsPickerDialog.PRIVACY },
                                testTag = "settings_privacy_row"
                            )
                            if (uiState.signedInUid != null) {
                                HairlineDivider()
                                SettingsRow(
                                    label = strings.deleteCloudData,
                                    labelColor = MaterialTheme.colorScheme.error,
                                    value = "",
                                    onClick = { confirmDeleteCloud = true },
                                    testTag = "settings_delete_cloud_row"
                                )
                            }
                            HairlineDivider()
                            SettingsRow(
                                label = if (isBn) "আমার সব ডেটা মুছুন" else "Delete my data",
                                labelColor = MaterialTheme.colorScheme.error,
                                value = "",
                                onClick = { confirmClearLocal = true },
                                testTag = "settings_clear_local_row"
                            )
                        }
                    }
                }

                // Footer matching Settings_7d7a4b0a.png
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (isBn) {
                            "${strings.appTitle} 1.0 · আপনার অর্থ বুঝুন।"
                        } else {
                            "${strings.appTitle} 1.0 · Understand your money."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 20.dp)
                    )
                }
            }
        }
    }

    when (activePicker) {
        SettingsPickerDialog.LANGUAGE -> {
            OptionPickerDialog(
                title = strings.languageSetting,
                options = listOf(
                    "English" to (uiState.preferences.language == ArthoLanguage.EN),
                    "বাংলা" to (uiState.preferences.language == ArthoLanguage.BN)
                ),
                onSelect = { idx ->
                    onSelectLanguage(if (idx == 0) ArthoLanguage.EN else ArthoLanguage.BN)
                    activePicker = null
                },
                onDismiss = { activePicker = null }
            )
        }
        SettingsPickerDialog.CURRENCY -> {
            OptionPickerDialog(
                title = strings.currencyDisplaySetting,
                options = listOf(
                    "BDT" to (uiState.preferences.currencyDisplayMode == CurrencyDisplayMode.CODE),
                    "৳" to (uiState.preferences.currencyDisplayMode == CurrencyDisplayMode.SYMBOL)
                ),
                onSelect = { idx ->
                    onSelectCurrencyMode(if (idx == 0) CurrencyDisplayMode.CODE else CurrencyDisplayMode.SYMBOL)
                    activePicker = null
                },
                onDismiss = { activePicker = null }
            )
        }
        SettingsPickerDialog.APPEARANCE -> {
            OptionPickerDialog(
                title = strings.themeSetting,
                options = listOf(
                    strings.themeSystem to (uiState.preferences.themePreference == ThemePreference.SYSTEM),
                    strings.themeLight to (uiState.preferences.themePreference == ThemePreference.LIGHT),
                    strings.themeDark to (uiState.preferences.themePreference == ThemePreference.DARK)
                ),
                onSelect = { idx ->
                    val chosen = when (idx) {
                        1 -> ThemePreference.LIGHT
                        2 -> ThemePreference.DARK
                        else -> ThemePreference.SYSTEM
                    }
                    onSelectTheme(chosen)
                    activePicker = null
                },
                onDismiss = { activePicker = null }
            )
        }
        SettingsPickerDialog.BACKUP_EXPORT -> {
            AlertDialog(
                onDismissRequest = { activePicker = null },
                title = { Text(strings.backupExportSection) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = {
                                activePicker = null
                                onExportAllCsv()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("settings_export_csv_btn"),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(strings.exportCsv)
                        }
                        OutlinedButton(
                            onClick = {
                                activePicker = null
                                onExportJsonBackup()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("settings_export_json_btn"),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Icon(Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(strings.exportJsonBackup)
                        }
                        OutlinedButton(
                            onClick = {
                                activePicker = null
                                onRestoreJsonBackup()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("settings_restore_json_btn"),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(strings.restoreJsonBackup)
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { activePicker = null }) {
                        Text(strings.cancel)
                    }
                }
            )
        }
        SettingsPickerDialog.PRIVACY -> {
            AlertDialog(
                onDismissRequest = { activePicker = null },
                title = { Text(strings.privacyNoticeTitle) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = strings.privacyNoticeBody,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = strings.disclaimerFooter,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = { activePicker = null }) {
                        Text(strings.save)
                    }
                }
            )
        }
        null -> Unit
    }

    if (confirmDeleteCloud) {
        AlertDialog(
            onDismissRequest = { confirmDeleteCloud = false },
            title = { Text(strings.deleteCloudData) },
            text = { Text(strings.deleteCloudDataConfirm) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDeleteCloud = false
                        onDeleteCloudData()
                    }
                ) {
                    Text(strings.delete, color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteCloud = false }) { Text(strings.cancel) }
            }
        )
    }

    if (confirmClearLocal) {
        AlertDialog(
            onDismissRequest = { confirmClearLocal = false },
            title = { Text(strings.clearLocalData) },
            text = { Text(strings.clearLocalDataConfirm) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmClearLocal = false
                        onClearLocalData()
                    }
                ) {
                    Text(strings.delete, color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearLocal = false }) { Text(strings.cancel) }
            }
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 6.dp, top = 4.dp)
    )
}

@Composable
private fun SettingsRow(
    label: String,
    value: String,
    onClick: () -> Unit,
    labelColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    showChevron: Boolean = false,
    testTag: String
) {
    val effectiveLabelColor = if (labelColor == MaterialTheme.colorScheme.onSurfaceVariant) {
        MaterialTheme.colorScheme.onSurfaceVariant
    } else {
        labelColor
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 15.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (labelColor == MaterialTheme.colorScheme.error) FontWeight.SemiBold else FontWeight.Medium,
            color = effectiveLabelColor,
            modifier = Modifier.weight(1f)
        )
        if (value.isNotEmpty()) {
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (showChevron) {
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun OptionPickerDialog(
    title: String,
    options: List<Pair<String, Boolean>>,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalArthoStrings.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                options.forEachIndexed { index, (label, isSelected) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelect(index) }
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = isSelected,
                            onClick = { onSelect(index) }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}
