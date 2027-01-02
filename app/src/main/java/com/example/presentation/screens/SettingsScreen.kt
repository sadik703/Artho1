package com.example.presentation.screens

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.BuildConfig
import com.example.R
import com.example.core.localization.LocalArthoStrings
import com.example.core.localization.syncStateLabel
import com.example.core.notifications.DailyReminderScheduler
import com.example.data.remote.AppUpdateInfo
import com.example.data.remote.GoogleAuthHelper
import com.example.domain.model.AccentPalette
import com.example.domain.model.ArthoLanguage
import com.example.domain.model.CurrencyDisplayMode
import com.example.domain.model.ThemePreference
import com.example.presentation.ArthoUiState
import com.example.presentation.components.CircleIconButton
import com.example.presentation.components.HairlineDivider
import com.example.presentation.components.SyncStatusChip
import com.example.ui.theme.AccentPaletteSpecs
import com.example.ui.theme.LocalArthoColors
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftMint
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    uiState: ArthoUiState,
    onBack: () -> Unit,
    onSelectLanguage: (ArthoLanguage) -> Unit,
    onSelectCurrencyMode: (CurrencyDisplayMode) -> Unit,
    onSelectTheme: (ThemePreference) -> Unit,
    onSelectAccentPalette: (AccentPalette) -> Unit = {},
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
    availableUpdate: AppUpdateInfo? = null,
    isCheckingUpdate: Boolean = false,
    onCheckForUpdates: () -> Unit = {},
    onDownloadUpdate: (String) -> Unit = {},
    onToggleBudgetAlerts: (Boolean) -> Unit = {},
    onToggleDailyReminder: (Boolean) -> Unit = {},
    onSelectDailyReminderTime: (hour: Int, minute: Int) -> Unit = { _, _ -> },
    onToggleAppLock: (Boolean) -> Unit = {},
    notificationsBlockedInSystem: Boolean = false,
    onOpenSystemNotificationSettings: () -> Unit = {},
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() }
) {
    BackHandler(onBack = onBack)

    val strings = LocalArthoStrings.current
    val semantic = LocalArthoColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val isBn = uiState.preferences.language == ArthoLanguage.BN

    var isSigningIn by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showUpdateDialog by remember { mutableStateOf(false) }
    var showReminderTimeDialog by remember { mutableStateOf(false) }
    var confirmDeleteCloud by remember { mutableStateOf(false) }
    var confirmClearLocal by remember { mutableStateOf(false) }

    val displayName = uiState.signedInDisplayName?.takeIf { it.isNotBlank() }
        ?: uiState.signedInEmail?.substringBefore("@")?.takeIf { it.isNotBlank() }
        ?: if (isBn) "লোকাল অ্যাকাউন্ট" else "Local account"
    val avatarLetter = displayName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "A"
    val activeCategoryCount = remember(uiState.categories) {
        uiState.categories.count { !it.isArchived }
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
                // Header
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

                // Emerald Account & Cloud Backup Hero Card
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(26.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(semantic.heroStart, semantic.heroEnd)
                                )
                            )
                            .padding(20.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (uiState.signedInUid != null) {
                                    Box(
                                        modifier = Modifier
                                            .size(54.dp)
                                            .clip(CircleShape)
                                            .background(semantic.goldAccent.copy(alpha = 0.22f))
                                            .border(
                                                width = 1.5.dp,
                                                color = semantic.goldAccent.copy(alpha = 0.6f),
                                                shape = CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = avatarLetter,
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = PureWhite
                                        )
                                        if (!uiState.signedInPhotoUrl.isNullOrBlank()) {
                                            AsyncImage(
                                                model = ImageRequest.Builder(context)
                                                    .data(uiState.signedInPhotoUrl)
                                                    .crossfade(true)
                                                    .build(),
                                                contentDescription = displayName,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .clip(CircleShape)
                                            )
                                        }
                                    }
                                } else {
                                    Image(
                                        painter = painterResource(id = R.drawable.ic_artho_brand_logo),
                                        contentDescription = strings.appTitle,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(54.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .border(
                                                width = 1.5.dp,
                                                color = PureWhite.copy(alpha = 0.25f),
                                                shape = RoundedCornerShape(16.dp)
                                            )
                                    )
                                }
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = displayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = PureWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = if (uiState.signedInUid == null) {
                                            if (isBn) "ফোনে সংরক্ষিত · ব্যাকআপের জন্য সাইন ইন করুন"
                                            else "Saved on device · Sign in to back up"
                                        } else {
                                            uiState.signedInEmail ?: syncStateLabel(uiState.syncBannerState, strings)
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SoftMint.copy(alpha = 0.82f),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            if (uiState.signedInUid == null) {
                                Button(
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
                                    },
                                    enabled = !isSigningIn,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("google_sign_in_btn"),
                                    shape = RoundedCornerShape(999.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = PureWhite,
                                        contentColor = semantic.heroStart
                                    )
                                ) {
                                    if (isSigningIn) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            strokeWidth = 2.dp,
                                            color = semantic.heroStart
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .background(SoftMint),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "G",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = semantic.heroStart
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = strings.signInWithGoogle,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                if (!authError.isNullOrBlank()) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.errorContainer
                                    ) {
                                        Text(
                                            text = authError.orEmpty(),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            } else {
                                SyncStatusChip(
                                    syncState = uiState.syncBannerState,
                                    onClick = onSyncNow
                                )
                                if (!uiState.lastSyncError.isNullOrBlank()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.errorContainer
                                    ) {
                                        Text(
                                            text = uiState.lastSyncError,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(14.dp))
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
                                        shape = RoundedCornerShape(999.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = PureWhite,
                                            contentColor = semantic.heroStart
                                        )
                                    ) {
                                        Icon(Icons.Rounded.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(strings.syncNow, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                                        shape = RoundedCornerShape(999.dp),
                                        border = BorderStroke(1.dp, PureWhite.copy(alpha = 0.35f)),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            contentColor = PureWhite
                                        )
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(strings.signOut, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }
                }

                // Inline Quick Preferences (Language, Currency, Appearance) — zero modal popups needed!
                item {
                    SettingsSectionHeader(strings.preferencesSection)
                    Spacer(modifier = Modifier.height(8.dp))
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column(modifier = Modifier.weight(1.25f)) {
                                    Text(
                                        text = strings.languageSetting,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(start = 2.dp, bottom = 6.dp)
                                    )
                                    SettingsDualPill(
                                        leftLabel = "English",
                                        rightLabel = "বাংলা",
                                        leftSelected = uiState.preferences.language == ArthoLanguage.EN,
                                        onSelectLeft = { onSelectLanguage(ArthoLanguage.EN) },
                                        onSelectRight = { onSelectLanguage(ArthoLanguage.BN) },
                                        leftTestTag = "settings_lang_en",
                                        rightTestTag = "settings_lang_bn"
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = strings.currencyDisplaySetting,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(start = 2.dp, bottom = 6.dp)
                                    )
                                    SettingsDualPill(
                                        leftLabel = "৳",
                                        rightLabel = "BDT",
                                        leftSelected = uiState.preferences.currencyDisplayMode == CurrencyDisplayMode.SYMBOL,
                                        onSelectLeft = { onSelectCurrencyMode(CurrencyDisplayMode.SYMBOL) },
                                        onSelectRight = { onSelectCurrencyMode(CurrencyDisplayMode.CODE) },
                                        leftTestTag = "settings_curr_symbol",
                                        rightTestTag = "settings_curr_code"
                                    )
                                }
                            }

                            Column {
                                Text(
                                    text = strings.themeSetting,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(start = 2.dp, bottom = 6.dp)
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(MaterialTheme.colorScheme.background)
                                        .padding(4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    ThemeSegmentButton(
                                        icon = Icons.Rounded.BrightnessAuto,
                                        label = strings.themeSystem,
                                        selected = uiState.preferences.themePreference == ThemePreference.SYSTEM,
                                        onClick = { onSelectTheme(ThemePreference.SYSTEM) },
                                        modifier = Modifier.weight(1f)
                                    )
                                    ThemeSegmentButton(
                                        icon = Icons.Rounded.LightMode,
                                        label = strings.themeLight,
                                        selected = uiState.preferences.themePreference == ThemePreference.LIGHT,
                                        onClick = { onSelectTheme(ThemePreference.LIGHT) },
                                        modifier = Modifier.weight(1f)
                                    )
                                    ThemeSegmentButton(
                                        icon = Icons.Rounded.DarkMode,
                                        label = strings.themeDark,
                                        selected = uiState.preferences.themePreference == ThemePreference.DARK,
                                        onClick = { onSelectTheme(ThemePreference.DARK) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            Column {
                                Text(
                                    text = strings.accentColorSetting,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(start = 2.dp, bottom = 8.dp)
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AccentPaletteSpecs.forEach { spec ->
                                        val selected = uiState.preferences.accentPalette == spec.palette
                                        val paletteLabel = when (spec.palette) {
                                            AccentPalette.EMERALD -> if (isBn) "পান্না" else "Emerald"
                                            AccentPalette.OCEAN -> if (isBn) "সাগর" else "Ocean"
                                            AccentPalette.INDIGO -> if (isBn) "নীল" else "Indigo"
                                            AccentPalette.TERRACOTTA -> if (isBn) "টেরাকোটা" else "Rust"
                                            AccentPalette.SLATE -> if (isBn) "স্লেট" else "Slate"
                                        }
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(14.dp))
                                                .clickable { onSelectAccentPalette(spec.palette) }
                                                .padding(horizontal = 6.dp, vertical = 4.dp)
                                                .testTag("settings_accent_${spec.palette.code}")
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(40.dp)
                                                    .clip(CircleShape)
                                                    .background(spec.swatchColor)
                                                    .then(
                                                        if (selected) {
                                                            Modifier.border(
                                                                width = 2.5.dp,
                                                                color = spec.lightGoldAccent,
                                                                shape = CircleShape
                                                            )
                                                        } else Modifier
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (selected) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Check,
                                                        contentDescription = "$paletteLabel selected",
                                                        tint = PureWhite,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = paletteLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (selected) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }

                            HairlineDivider()

                            if (notificationsBlockedInSystem) {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("settings_notifications_blocked_banner"),
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.errorContainer
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.NotificationsOff,
                                            contentDescription = if (isBn) "নোটিফিকেশন বন্ধ" else "Notifications off",
                                            tint = MaterialTheme.colorScheme.onErrorContainer,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = if (isBn) {
                                                "ফোনের সেটিংসে নোটিফিকেশন বন্ধ আছে। সতর্কবার্তা ও রিমাইন্ডার পেতে চালু করুন।"
                                            } else {
                                                "Notifications are off in phone settings. Turn them on to receive alerts and reminders."
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                            modifier = Modifier.weight(1f)
                                        )
                                        TextButton(
                                            onClick = onOpenSystemNotificationSettings,
                                            modifier = Modifier.testTag("settings_open_notification_settings_btn")
                                        ) {
                                            Text(
                                                text = if (isBn) "চালু করুন" else "Settings",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onToggleBudgetAlerts(!uiState.preferences.budgetAlertsEnabled)
                                    }
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.NotificationsActive,
                                        contentDescription = strings.budgetAlertsTitle,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = strings.budgetAlertsTitle,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = strings.budgetAlertsSubtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Switch(
                                    checked = uiState.preferences.budgetAlertsEnabled,
                                    onCheckedChange = onToggleBudgetAlerts,
                                    modifier = Modifier.testTag("settings_budget_alerts_switch")
                                )
                            }

                            HairlineDivider()

                            val reminderTimeLabel = remember(
                                uiState.preferences.dailyReminderHour,
                                uiState.preferences.dailyReminderMinute,
                                uiState.preferences.language
                            ) {
                                DailyReminderScheduler.formatReminderTime(
                                    uiState.preferences.dailyReminderHour,
                                    uiState.preferences.dailyReminderMinute,
                                    uiState.preferences.language
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (uiState.preferences.dailyReminderEnabled) {
                                            showReminderTimeDialog = true
                                        } else {
                                            onToggleDailyReminder(true)
                                        }
                                    }
                                    .padding(vertical = 2.dp)
                                    .testTag("settings_daily_reminder_row"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Alarm,
                                        contentDescription = if (isBn) "দৈনিক রিমাইন্ডার" else "Daily reminder",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isBn) "দৈনিক রিমাইন্ডার" else "Daily reminder",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (uiState.preferences.dailyReminderEnabled) {
                                            if (isBn) "প্রতিদিন $reminderTimeLabel · সময় বদলাতে ট্যাপ করুন"
                                            else "Every day at $reminderTimeLabel · Tap to change"
                                        } else {
                                            if (isBn) "$reminderTimeLabel এ খরচ লেখার কথা মনে করিয়ে দেবে"
                                            else "Gentle nudge at $reminderTimeLabel to log today's spending"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Switch(
                                    checked = uiState.preferences.dailyReminderEnabled,
                                    onCheckedChange = onToggleDailyReminder,
                                    modifier = Modifier.testTag("settings_daily_reminder_switch")
                                )
                            }

                            HairlineDivider()

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onToggleAppLock(!uiState.preferences.appLockEnabled)
                                    }
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = if (isBn) "অ্যাপ লক" else "App lock",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isBn) "অ্যাপ লক" else "App lock",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (isBn) {
                                            "ফোনের ফিঙ্গারপ্রিন্ট, ফেস বা পিন দিয়ে নিরাপদ রাখুন"
                                        } else {
                                            "Protect with fingerprint, face, or phone PIN"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Switch(
                                    checked = uiState.preferences.appLockEnabled,
                                    onCheckedChange = onToggleAppLock,
                                    modifier = Modifier.testTag("settings_app_lock_switch")
                                )
                            }
                        }
                    }
                }

                // Categories shortcut card
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .clickable(onClick = onOpenCategories)
                            .testTag("settings_categories_row"),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        SettingsActionRow(
                            icon = Icons.Rounded.Category,
                            iconBg = MaterialTheme.colorScheme.primaryContainer,
                            iconTint = MaterialTheme.colorScheme.primary,
                            title = strings.categoriesSection,
                            subtitle = if (isBn) "$activeCategoryCount টি সক্রিয় ক্যাটাগরি" else "$activeCategoryCount active categories",
                            trailingBadge = "$activeCategoryCount",
                            showChevron = true,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                        )
                    }
                }

                // Data & Backup section — direct 1-tap actions!
                item {
                    SettingsSectionHeader(if (isBn) "ডেটা ও ব্যাকআপ" else "Data & backup")
                    Spacer(modifier = Modifier.height(8.dp))
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp)
                        ) {
                            SettingsActionRow(
                                icon = Icons.Rounded.Download,
                                iconBg = MaterialTheme.colorScheme.primaryContainer,
                                iconTint = MaterialTheme.colorScheme.primary,
                                title = strings.exportCsv,
                                subtitle = if (isBn) "সব লেনদেন স্প্রেডশিট ফাইল হিসেবে" else "Share all transactions as CSV",
                                showChevron = true,
                                modifier = Modifier
                                    .clickable(onClick = onExportAllCsv)
                                    .padding(vertical = 13.dp)
                                    .testTag("settings_export_csv_btn")
                            )
                            HairlineDivider()
                            SettingsActionRow(
                                icon = Icons.Rounded.Backup,
                                iconBg = MaterialTheme.colorScheme.primaryContainer,
                                iconTint = MaterialTheme.colorScheme.primary,
                                title = strings.exportJsonBackup,
                                subtitle = if (isBn) "সম্পূর্ণ ব্যাকআপ ফাইল সংরক্ষণ করুন" else "Save a full JSON backup file",
                                showChevron = true,
                                modifier = Modifier
                                    .clickable(onClick = onExportJsonBackup)
                                    .padding(vertical = 13.dp)
                                    .testTag("settings_export_json_btn")
                            )
                            HairlineDivider()
                            SettingsActionRow(
                                icon = Icons.Rounded.Restore,
                                iconBg = MaterialTheme.colorScheme.tertiaryContainer,
                                iconTint = MaterialTheme.colorScheme.onTertiaryContainer,
                                title = strings.restoreJsonBackup,
                                subtitle = if (isBn) "আগের ব্যাকআপ থেকে ফিরিয়ে আনুন" else "Import from a saved JSON backup",
                                showChevron = true,
                                modifier = Modifier
                                    .clickable(onClick = onRestoreJsonBackup)
                                    .padding(vertical = 13.dp)
                                    .testTag("settings_restore_json_btn")
                            )
                            HairlineDivider()
                            SettingsActionRow(
                                icon = Icons.Rounded.CloudDone,
                                iconBg = MaterialTheme.colorScheme.surfaceVariant,
                                iconTint = MaterialTheme.colorScheme.primary,
                                title = if (isBn) "সিঙ্ক অবস্থা" else "Sync status",
                                subtitle = syncStateLabel(uiState.syncBannerState, strings),
                                modifier = Modifier
                                    .clickable(enabled = uiState.signedInUid != null, onClick = onSyncNow)
                                    .padding(vertical = 13.dp)
                                    .testTag("settings_sync_row")
                            )
                        }
                    }
                }

                // About section
                item {
                    SettingsSectionHeader(if (isBn) "অ্যাপ সম্পর্কে" else "About")
                    Spacer(modifier = Modifier.height(8.dp))
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp)
                        ) {
                            SettingsActionRow(
                                icon = Icons.Rounded.SystemUpdate,
                                iconBg = if (availableUpdate != null) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                                iconTint = if (availableUpdate != null) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                title = strings.checkForUpdates,
                                subtitle = when {
                                    isCheckingUpdate -> strings.checkingForUpdates
                                    availableUpdate != null -> "${strings.updateAvailableTitle} · ${availableUpdate.versionTag}"
                                    else -> if (isBn) "সংস্করণ ${BuildConfig.VERSION_NAME}" else "Version ${BuildConfig.VERSION_NAME}"
                                },
                                trailingBadge = if (availableUpdate != null && !isCheckingUpdate) {
                                    strings.updateNowCta
                                } else null,
                                showChevron = !isCheckingUpdate,
                                modifier = Modifier
                                    .clickable(enabled = !isCheckingUpdate) {
                                        if (availableUpdate != null) {
                                            showUpdateDialog = true
                                        } else {
                                            onCheckForUpdates()
                                        }
                                    }
                                    .padding(vertical = 13.dp)
                                    .testTag("settings_check_updates_row")
                            )
                            HairlineDivider()
                            SettingsActionRow(
                                icon = Icons.AutoMirrored.Rounded.HelpOutline,
                                iconBg = MaterialTheme.colorScheme.surfaceVariant,
                                iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                                title = strings.replayOnboarding,
                                showChevron = true,
                                modifier = Modifier
                                    .clickable(onClick = onReplayOnboarding)
                                    .padding(vertical = 13.dp)
                                    .testTag("settings_replay_intro_row")
                            )
                            HairlineDivider()
                            SettingsActionRow(
                                icon = Icons.Rounded.PrivacyTip,
                                iconBg = MaterialTheme.colorScheme.surfaceVariant,
                                iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                                title = strings.privacyNoticeTitle,
                                showChevron = true,
                                modifier = Modifier
                                    .clickable { showPrivacyDialog = true }
                                    .padding(vertical = 13.dp)
                                    .testTag("settings_privacy_row")
                            )
                            HairlineDivider()
                            val feedbackEmail = "pressplay773@gmail.com"
                            val copyFeedbackEmail: (String) -> Unit = { message ->
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                clipboard?.setPrimaryClip(ClipData.newPlainText("Artho Support Email", feedbackEmail))
                                scope.launch {
                                    snackbarHostState.showSnackbar(message)
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        val subject = Uri.encode("Artho Feedback (v${BuildConfig.VERSION_NAME})")
                                        val mailIntent = Intent(Intent.ACTION_SENDTO).apply {
                                            data = Uri.parse("mailto:$feedbackEmail?subject=$subject")
                                        }
                                        try {
                                            context.startActivity(mailIntent)
                                        } catch (_: ActivityNotFoundException) {
                                            copyFeedbackEmail(
                                                if (isBn) "ইমেইল কপি হয়েছে: $feedbackEmail"
                                                else "Email copied: $feedbackEmail"
                                            )
                                        }
                                    }
                                    .padding(vertical = 8.dp)
                                    .testTag("settings_feedback_row"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Email,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isBn) "মতামত ও পরামর্শ" else "Feedback & suggestions",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(1.dp))
                                    Text(
                                        text = feedbackEmail,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        copyFeedbackEmail(
                                            if (isBn) "ইমেইল কপি হয়েছে: $feedbackEmail"
                                            else "Email copied: $feedbackEmail"
                                        )
                                    },
                                    modifier = Modifier.testTag("settings_copy_feedback_email_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = if (isBn) "ইমেইল কপি করুন" else "Copy email",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Danger zone card
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp)
                        ) {
                            if (uiState.signedInUid != null) {
                                SettingsActionRow(
                                    icon = Icons.Rounded.DeleteForever,
                                    iconBg = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                                    iconTint = MaterialTheme.colorScheme.error,
                                    title = strings.deleteCloudData,
                                    titleColor = MaterialTheme.colorScheme.error,
                                    modifier = Modifier
                                        .clickable { confirmDeleteCloud = true }
                                        .padding(vertical = 13.dp)
                                        .testTag("settings_delete_cloud_row")
                                )
                                HairlineDivider()
                            }
                            SettingsActionRow(
                                icon = Icons.Rounded.DeleteForever,
                                iconBg = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                                iconTint = MaterialTheme.colorScheme.error,
                                title = if (isBn) "আমার সব লোকাল ডেটা মুছুন" else "Delete all local data",
                                titleColor = MaterialTheme.colorScheme.error,
                                modifier = Modifier
                                    .clickable { confirmClearLocal = true }
                                    .padding(vertical = 13.dp)
                                    .testTag("settings_clear_local_row")
                            )
                        }
                    }
                }

                // Branded footer
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 22.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_artho_brand_logo),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(22.dp)
                                .clip(RoundedCornerShape(6.dp))
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isBn) {
                                "${strings.appTitle} ${BuildConfig.VERSION_NAME} · আপনার অর্থ বুঝুন।"
                            } else {
                                "${strings.appTitle} ${BuildConfig.VERSION_NAME} · Understand your money."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    if (showReminderTimeDialog) {
        val timePickerState = rememberTimePickerState(
            initialHour = uiState.preferences.dailyReminderHour,
            initialMinute = uiState.preferences.dailyReminderMinute,
            is24Hour = false
        )
        AlertDialog(
            onDismissRequest = { showReminderTimeDialog = false },
            title = {
                Text(if (isBn) "রিমাইন্ডারের সময় বাছাই করুন" else "Choose reminder time")
            },
            text = {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    TimePicker(state = timePickerState)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onSelectDailyReminderTime(timePickerState.hour, timePickerState.minute)
                        showReminderTimeDialog = false
                    },
                    modifier = Modifier.testTag("reminder_time_save_btn")
                ) {
                    Text(strings.save, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showReminderTimeDialog = false }) {
                    Text(strings.cancel)
                }
            }
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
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
                TextButton(onClick = { showPrivacyDialog = false }) {
                    Text(strings.save)
                }
            }
        )
    }

    if (showUpdateDialog && availableUpdate != null) {
        AlertDialog(
            onDismissRequest = { showUpdateDialog = false },
            title = { Text("${strings.updateAvailableTitle} (${availableUpdate.versionTag})") },
            text = {
                Text(
                    text = availableUpdate.releaseNotes.ifBlank { strings.updateAvailableDesc },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showUpdateDialog = false
                        onDownloadUpdate(availableUpdate.downloadUrl)
                    },
                    modifier = Modifier.testTag("settings_update_download_btn")
                ) {
                    Text(strings.updateNowCta)
                }
            },
            dismissButton = {
                TextButton(onClick = { showUpdateDialog = false }) {
                    Text(strings.updateLaterCta)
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
private fun SettingsSectionHeader(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 6.dp, top = 2.dp)
    )
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
    trailingBadge: String? = null,
    showChevron: Boolean = false
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(iconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(1.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (trailingBadge != null) {
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    text = trailingBadge,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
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
private fun SettingsDualPill(
    leftLabel: String,
    rightLabel: String,
    leftSelected: Boolean,
    onSelectLeft: () -> Unit,
    onSelectRight: () -> Unit,
    leftTestTag: String,
    rightTestTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(999.dp))
            .background(MaterialTheme.colorScheme.background)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(if (leftSelected) MaterialTheme.colorScheme.primary else Color.Transparent)
                .clickable(onClick = onSelectLeft)
                .testTag(leftTestTag),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = leftLabel,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (leftSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
            )
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(if (!leftSelected) MaterialTheme.colorScheme.primary else Color.Transparent)
                .clickable(onClick = onSelectRight)
                .testTag(rightTestTag),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = rightLabel,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (!leftSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun ThemeSegmentButton(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
