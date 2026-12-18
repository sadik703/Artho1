package com.example.presentation.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.core.localization.LocalArthoStrings
import com.example.core.localization.iconForCategoryKey
import com.example.core.localization.resolveCategoryLabel
import com.example.data.remote.GoogleAuthHelper
import com.example.domain.model.ArthoLanguage
import com.example.domain.model.CurrencyDisplayMode
import com.example.domain.model.ThemePreference
import com.example.domain.model.TransactionType
import com.example.presentation.ArthoUiState
import com.example.presentation.components.GoogleSignInButton
import com.example.presentation.components.SyncStatusChip

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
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
    onAddCustomCategory: (name: String, type: TransactionType, iconKey: String, colorHex: Long) -> Unit,
    onToggleArchiveCategory: (String) -> Unit,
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

    var isSigningIn by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }
    var showAddCategoryDialog by remember { mutableStateOf(false) }
    var showManageCategoriesDialog by remember { mutableStateOf(false) }
    var confirmDeleteCloud by remember { mutableStateOf(false) }
    var confirmClearLocal by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.settingsTitle) },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("settings_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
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
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Preferences Section
                item {
                    SectionCard(title = strings.preferencesSection) {
                        Text(
                            text = strings.languageSetting,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = uiState.preferences.language == ArthoLanguage.EN,
                                onClick = { onSelectLanguage(ArthoLanguage.EN) },
                                label = { Text("English") },
                                modifier = Modifier.testTag("settings_lang_en")
                            )
                            FilterChip(
                                selected = uiState.preferences.language == ArthoLanguage.BN,
                                onClick = { onSelectLanguage(ArthoLanguage.BN) },
                                label = { Text("বাংলা") },
                                modifier = Modifier.testTag("settings_lang_bn")
                            )
                        }

                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = strings.currencyDisplaySetting,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = uiState.preferences.currencyDisplayMode == CurrencyDisplayMode.SYMBOL,
                                onClick = { onSelectCurrencyMode(CurrencyDisplayMode.SYMBOL) },
                                label = { Text("৳") },
                                modifier = Modifier.testTag("settings_curr_symbol")
                            )
                            FilterChip(
                                selected = uiState.preferences.currencyDisplayMode == CurrencyDisplayMode.CODE,
                                onClick = { onSelectCurrencyMode(CurrencyDisplayMode.CODE) },
                                label = { Text("BDT") },
                                modifier = Modifier.testTag("settings_curr_code")
                            )
                        }

                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = strings.themeSetting,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = uiState.preferences.themePreference == ThemePreference.SYSTEM,
                                onClick = { onSelectTheme(ThemePreference.SYSTEM) },
                                label = { Text(strings.themeSystem) }
                            )
                            FilterChip(
                                selected = uiState.preferences.themePreference == ThemePreference.LIGHT,
                                onClick = { onSelectTheme(ThemePreference.LIGHT) },
                                label = { Text(strings.themeLight) }
                            )
                            FilterChip(
                                selected = uiState.preferences.themePreference == ThemePreference.DARK,
                                onClick = { onSelectTheme(ThemePreference.DARK) },
                                label = { Text(strings.themeDark) }
                            )
                        }

                        Spacer(Modifier.height(8.dp))
                        TextButton(onClick = onReplayOnboarding) {
                            Icon(Icons.Rounded.HelpOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.replayOnboarding)
                        }
                    }
                }

                // Optional Cloud Sync Section
                item {
                    SectionCard(title = strings.cloudSyncSection) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SyncStatusChip(
                                syncState = uiState.syncBannerState,
                                onClick = onSyncNow
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = strings.cloudSyncExplain,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(14.dp))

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
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = authError.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        } else {
                            Text(
                                text = "${strings.signedInAs}: ${uiState.signedInEmail ?: uiState.signedInDisplayName ?: uiState.signedInUid}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Medium
                            )
                            if (!uiState.lastSyncError.isNullOrBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = uiState.lastSyncError,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = onSyncNow,
                                    enabled = !uiState.isSyncing,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("sync_now_btn"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Rounded.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(strings.syncNow)
                                }
                                OutlinedButton(
                                    onClick = {
                                        GoogleAuthHelper.signOut(credentialManager, scope) {
                                            onSignedOut()
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("sign_out_btn"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(strings.signOut)
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            TextButton(
                                onClick = { confirmDeleteCloud = true },
                                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                            ) {
                                Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.deleteCloudData)
                            }
                        }
                    }
                }

                // Categories Section
                item {
                    SectionCard(title = strings.categoriesSection) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { showAddCategoryDialog = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("add_custom_category_btn"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(strings.addCustomCategory)
                            }
                            OutlinedButton(
                                onClick = { showManageCategoriesDialog = true },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(strings.manageCategories)
                            }
                        }
                    }
                }

                // Backup & Export Section
                item {
                    SectionCard(title = strings.backupExportSection) {
                        OutlinedButton(
                            onClick = onExportAllCsv,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_export_csv_btn"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(strings.exportCsv)
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = onExportJsonBackup,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_export_json_btn"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(strings.exportJsonBackup)
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = onRestoreJsonBackup,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_restore_json_btn"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(strings.restoreJsonBackup)
                        }
                        Spacer(Modifier.height(8.dp))
                        TextButton(
                            onClick = { confirmClearLocal = true },
                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                        ) {
                            Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.clearLocalData)
                        }
                    }
                }

                // Privacy & Disclaimer Section
                item {
                    SectionCard(title = strings.privacyNoticeTitle) {
                        Row(verticalAlignment = Alignment.Top) {
                            Icon(
                                Icons.Rounded.PrivacyTip,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = strings.privacyNoticeBody,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = strings.disclaimerFooter,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddCategoryDialog) {
        var catName by remember { mutableStateOf("") }
        var catType by remember { mutableStateOf(TransactionType.EXPENSE) }
        var selectedIcon by remember { mutableStateOf("category") }
        var selectedColor by remember { mutableLongStateOf(0xFF123D30L) }
        val iconChoices = listOf("restaurant", "shopping_basket", "directions_bus", "school", "work", "laptop", "savings", "favorite")
        val colorChoices = listOf(0xFF123D30L, 0xFFD97706L, 0xFF0369A1L, 0xFF6D28D9L, 0xFFBE123CL, 0xFF15803DL)

        AlertDialog(
            onDismissRequest = { showAddCategoryDialog = false },
            title = { Text(strings.addCustomCategory) },
            text = {
                Column {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = catType == TransactionType.EXPENSE,
                            onClick = { catType = TransactionType.EXPENSE },
                            label = { Text(strings.expenseLabel) }
                        )
                        FilterChip(
                            selected = catType == TransactionType.INCOME,
                            onClick = { catType = TransactionType.INCOME },
                            label = { Text(strings.incomeLabel) }
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = catName,
                        onValueChange = { if (it.length <= 40) catName = it },
                        label = { Text(strings.customCategoryName) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        iconChoices.forEach { iconKey ->
                            FilterChip(
                                selected = selectedIcon == iconKey,
                                onClick = { selectedIcon = iconKey },
                                label = {
                                    Icon(
                                        iconForCategoryKey(iconKey),
                                        contentDescription = iconKey,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        colorChoices.forEach { cHex ->
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(Color(cHex))
                            ) {
                                IconButton(
                                    onClick = { selectedColor = cHex },
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    if (selectedColor == cHex) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(Color.White)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (catName.isNotBlank()) {
                            onAddCustomCategory(catName, catType, selectedIcon, selectedColor)
                            showAddCategoryDialog = false
                        }
                    }
                ) { Text(strings.save) }
            },
            dismissButton = {
                TextButton(onClick = { showAddCategoryDialog = false }) { Text(strings.cancel) }
            }
        )
    }

    if (showManageCategoriesDialog) {
        AlertDialog(
            onDismissRequest = { showManageCategoriesDialog = false },
            title = { Text(strings.manageCategories) },
            text = {
                LazyColumn(
                    modifier = Modifier.height(300.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(uiState.categories.size) { idx ->
                        val cat = uiState.categories[idx]
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = iconForCategoryKey(cat.iconKey),
                                contentDescription = null,
                                tint = Color(cat.colorHex),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = resolveCategoryLabel(cat, strings),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                if (cat.isArchived) {
                                    Text(
                                        text = strings.archivedBadge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (!cat.isDefault) {
                                IconButton(onClick = { onToggleArchiveCategory(cat.id) }) {
                                    Icon(
                                        imageVector = if (cat.isArchived) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                                        contentDescription = strings.archivedBadge
                                    )
                                }
                            }
                        }
                        HorizontalDivider(modifier = Modifier.padding(top = 6.dp))
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showManageCategoriesDialog = false }) {
                    Text(strings.save)
                }
            }
        )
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
private fun SectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}
