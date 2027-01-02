package com.example.presentation

import android.Manifest
import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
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
import androidx.core.content.FileProvider
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.export.PdfStatementExporter
import com.example.core.localization.LocalArthoStrings
import com.example.core.localization.resolveCategoryLabel
import com.example.core.localization.stringsForLanguage
import com.example.core.notifications.BudgetAlertNotifier
import com.example.core.notifications.DailyReminderScheduler
import com.example.data.local.TransactionEntity
import com.example.data.remote.AppUpdateChecker
import com.example.data.remote.GoogleAuthHelper
import com.example.data.remote.authStateFlow
import com.example.domain.FinanceCalculator
import com.example.domain.model.TransactionType
import com.example.presentation.components.ArthoLockScreen
import com.example.presentation.screens.BudgetsScreen
import com.example.presentation.screens.CategoriesScreen
import com.example.presentation.screens.GoalsScreen
import com.example.presentation.screens.HomeScreen
import com.example.presentation.screens.InsightsScreen
import com.example.presentation.screens.OnboardingScreen
import com.example.presentation.screens.SettingsScreen
import com.example.presentation.screens.TransactionDetailScreen
import com.example.presentation.screens.TransactionsScreen
import com.example.presentation.sheets.TransactionEditorSheet
import com.example.ui.theme.ArthoTheme
import com.example.ui.theme.DeepEmerald
import com.example.ui.theme.DeepEmeraldDarker
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

private enum class ArthoTab {
    HOME,
    TRANSACTIONS,
    BUDGETS,
    GOALS,
    INSIGHTS
}

private data class NavTabMeta(
    val tab: ArthoTab,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

@Composable
fun ArthoApp(
    viewModel: ArthoViewModel,
    openBudgetsSignal: Int = 0,
    openQuickAddSignal: Int = 0
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val availableUpdate by viewModel.availableUpdate.collectAsStateWithLifecycle()
    val isCheckingUpdate by viewModel.isCheckingUpdate.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings = stringsForLanguage(uiState.preferences.language)

    // Defer Firebase Auth & Credential Manager until after the first frame commits
    // so SurfaceSyncGroup never stalls during cold start.
    var authReadyToStart by remember { mutableStateOf(false) }
    var autoSignInAttempted by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.isReady) {
        if (uiState.isReady && !authReadyToStart) {
            withFrameNanos { }
            delay(300L)
            authReadyToStart = true
        }
    }

    LaunchedEffect(authReadyToStart) {
        if (authReadyToStart) {
            Firebase.auth.authStateFlow().collect { user ->
                viewModel.onAuthStateChanged(user)
            }
        }
    }

    LaunchedEffect(authReadyToStart, autoSignInAttempted) {
        if (authReadyToStart && !autoSignInAttempted) {
            autoSignInAttempted = true
            val credentialManager = CredentialManager.create(context)
            GoogleAuthHelper.attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                scope = scope,
                onAuthSuccess = { viewModel.onAuthStateChanged(Firebase.auth.currentUser) },
                onUnauthenticated = { /* Stay in local-only mode seamlessly */ }
            )
            viewModel.checkForUpdates(manual = false)
        }
    }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    var activeTab by remember { mutableStateOf(ArthoTab.HOME) }
    var showSettings by remember { mutableStateOf(false) }
    var showCategories by remember { mutableStateOf(false) }
    var selectedDetailTx by remember { mutableStateOf<TransactionEntity?>(null) }
    var showQuickAddSheet by remember { mutableStateOf(false) }
    var editingTransaction by remember { mutableStateOf<TransactionEntity?>(null) }
    var txCategoryFilterId by remember { mutableStateOf<String?>(null) }
    var addBudgetSignal by remember { mutableIntStateOf(0) }
    var addGoalOrPocketSignal by remember { mutableIntStateOf(0) }

    // Optional App Lock using device screen lock (PIN, pattern, password, fingerprint, or face)
    val lifecycleOwner = LocalLifecycleOwner.current
    val keyguardManager = remember(context) {
        context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
    }
    var isAppLocked by remember { mutableStateOf(false) }
    var hasCheckedInitialLock by remember { mutableStateOf(false) }
    var awaitingLockResult by remember { mutableStateOf(false) }
    var pendingLockAction by remember { mutableStateOf<String?>(null) } // "unlock", "enable", "disable"

    val lockPromptLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val action = pendingLockAction
        pendingLockAction = null
        awaitingLockResult = false
        if (result.resultCode == Activity.RESULT_OK) {
            when (action) {
                "unlock" -> isAppLocked = false
                "enable" -> {
                    viewModel.setAppLockEnabled(true)
                    isAppLocked = false
                    val isBn = uiState.preferences.language.name == "BN"
                    viewModel.showMessage(if (isBn) "অ্যাপ লক চালু হয়েছে" else "App lock enabled")
                }
                "disable" -> {
                    viewModel.setAppLockEnabled(false)
                    isAppLocked = false
                    val isBn = uiState.preferences.language.name == "BN"
                    viewModel.showMessage(if (isBn) "অ্যাপ লক বন্ধ হয়েছে" else "App lock disabled")
                }
            }
        }
    }

    @Suppress("DEPRECATION")
    fun launchDeviceAuthPrompt(action: String) {
        val isBn = uiState.preferences.language.name == "BN"
        val title = if (isBn) "অর্থ আনলক করুন" else "Unlock Artho"
        val desc = when (action) {
            "enable" -> if (isBn) "অ্যাপ লক চালু করতে নিশ্চিত করুন" else "Confirm to enable App Lock"
            "disable" -> if (isBn) "অ্যাপ লক বন্ধ করতে নিশ্চিত করুন" else "Confirm to disable App Lock"
            else -> if (isBn) "আপনার হিসাব দেখতে আনলক করুন" else "Verify to view your finances"
        }
        val intent = keyguardManager?.createConfirmDeviceCredentialIntent(title, desc)
        if (intent == null) {
            if (action == "unlock") {
                isAppLocked = false
            } else {
                viewModel.showMessage(
                    if (isBn) "প্রথমে ফোনের সেটিংস থেকে পিন, প্যাটার্ন বা ফিঙ্গারপ্রিন্ট সেট করুন।"
                    else "Set a phone PIN, pattern, or fingerprint first to enable App Lock."
                )
            }
            return
        }
        pendingLockAction = action
        awaitingLockResult = true
        lockPromptLauncher.launch(intent)
    }

    LaunchedEffect(uiState.isReady, uiState.preferences.appLockEnabled) {
        if (uiState.isReady && !hasCheckedInitialLock) {
            hasCheckedInitialLock = true
            if (uiState.preferences.appLockEnabled && keyguardManager?.isDeviceSecure == true) {
                isAppLocked = true
            }
        }
    }

    DisposableEffect(lifecycleOwner, uiState.preferences.appLockEnabled) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP &&
                uiState.preferences.appLockEnabled &&
                !awaitingLockResult &&
                keyguardManager?.isDeviceSecure == true
            ) {
                isAppLocked = true
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun toggleAppLock(enable: Boolean) {
        val isBn = uiState.preferences.language.name == "BN"
        if (enable) {
            if (keyguardManager?.isDeviceSecure != true) {
                viewModel.showMessage(
                    if (isBn) "প্রথমে ফোনের সেটিংস থেকে পিন, প্যাটার্ন বা ফিঙ্গারপ্রিন্ট সেট করুন।"
                    else "Set a phone PIN, pattern, or fingerprint first to enable App Lock."
                )
                return
            }
            launchDeviceAuthPrompt("enable")
        } else {
            if (keyguardManager?.isDeviceSecure == true) {
                launchDeviceAuthPrompt("disable")
            } else {
                viewModel.setAppLockEnabled(false)
            }
        }
    }

    // Jump straight to Budgets when a budget alert notification is tapped
    LaunchedEffect(openBudgetsSignal) {
        if (openBudgetsSignal > 0) {
            showSettings = false
            showCategories = false
            selectedDetailTx = null
            activeTab = ArthoTab.BUDGETS
        }
    }

    // Jump straight to Quick Add sheet when the daily reminder notification is tapped
    LaunchedEffect(openQuickAddSignal) {
        if (openQuickAddSignal > 0) {
            showSettings = false
            showCategories = false
            selectedDetailTx = null
            editingTransaction = null
            showQuickAddSheet = true
        }
    }

    // Track OS-level notification state (refreshed when returning from system Settings)
    var systemNotificationsEnabled by remember {
        mutableStateOf(BudgetAlertNotifier.hasNotificationPermission(context))
    }

    DisposableEffect(lifecycleOwner, uiState.preferences.dailyReminderEnabled, uiState.preferences.dailyReminderHour, uiState.preferences.dailyReminderMinute, uiState.preferences.language) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val allowed = BudgetAlertNotifier.hasNotificationPermission(context)
                systemNotificationsEnabled = allowed
                if (allowed && uiState.isReady && uiState.preferences.dailyReminderEnabled) {
                    DailyReminderScheduler.scheduleDaily(
                        context = context,
                        hour = uiState.preferences.dailyReminderHour,
                        minute = uiState.preferences.dailyReminderMinute,
                        language = uiState.preferences.language
                    )
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun openSystemNotificationSettings() {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
        } else {
            Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", context.packageName, null)
            )
        }
        runCatching { context.startActivity(intent) }.onFailure {
            runCatching {
                context.startActivity(
                    Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", context.packageName, null)
                    )
                )
            }
        }
    }

    // Runtime notification permission flow for Android 13+ Budget Alerts & Daily Reminder
    var pendingNotificationTarget by remember { mutableStateOf("budget_alerts") }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val isBn = uiState.preferences.language.name == "BN"
        val target = pendingNotificationTarget
        systemNotificationsEnabled = granted && BudgetAlertNotifier.hasNotificationPermission(context)
        if (granted) {
            when (target) {
                "auto_setup" -> {
                    BudgetAlertNotifier.ensureChannel(context, strings)
                    DailyReminderScheduler.scheduleDaily(
                        context = context,
                        hour = uiState.preferences.dailyReminderHour,
                        minute = uiState.preferences.dailyReminderMinute,
                        language = uiState.preferences.language
                    )
                    viewModel.setBudgetAlertsEnabled(true)
                    viewModel.setDailyReminderEnabled(true)
                }
                "daily_reminder" -> {
                    DailyReminderScheduler.scheduleDaily(
                        context = context,
                        hour = uiState.preferences.dailyReminderHour,
                        minute = uiState.preferences.dailyReminderMinute,
                        language = uiState.preferences.language
                    )
                    viewModel.setDailyReminderEnabled(true)
                    val t = DailyReminderScheduler.formatReminderTime(
                        uiState.preferences.dailyReminderHour,
                        uiState.preferences.dailyReminderMinute,
                        uiState.preferences.language
                    )
                    viewModel.showMessage(
                        if (isBn) "দৈনিক রিমাইন্ডার চালু: $t" else "Daily reminder set for $t"
                    )
                }
                else -> {
                    BudgetAlertNotifier.ensureChannel(context, strings)
                    viewModel.setBudgetAlertsEnabled(true)
                    viewModel.showMessage(strings.budgetAlertsEnabledMsg)
                }
            }
        } else {
            when (target) {
                "auto_setup" -> {
                    viewModel.setBudgetAlertsEnabled(false)
                    viewModel.setDailyReminderEnabled(false)
                    viewModel.showMessage(strings.budgetAlertsDeniedMsg)
                }
                "daily_reminder" -> {
                    viewModel.setDailyReminderEnabled(false)
                    viewModel.showMessage(strings.budgetAlertsDeniedMsg)
                }
                else -> {
                    viewModel.setBudgetAlertsEnabled(false)
                    viewModel.showMessage(strings.budgetAlertsDeniedMsg)
                }
            }
        }
    }

    // Automatically prompt once after onboarding (or first launch) and schedule defaults when allowed
    LaunchedEffect(
        uiState.isReady,
        uiState.preferences.onboardingCompleted,
        isAppLocked,
        uiState.preferences.notificationPermissionPrompted
    ) {
        if (!uiState.isReady || !uiState.preferences.onboardingCompleted || isAppLocked) {
            return@LaunchedEffect
        }
        val allowed = BudgetAlertNotifier.hasNotificationPermission(context)
        systemNotificationsEnabled = allowed
        if (allowed) {
            BudgetAlertNotifier.ensureChannel(context, strings)
            if (uiState.preferences.dailyReminderEnabled) {
                DailyReminderScheduler.scheduleDaily(
                    context = context,
                    hour = uiState.preferences.dailyReminderHour,
                    minute = uiState.preferences.dailyReminderMinute,
                    language = uiState.preferences.language
                )
            }
        } else if (!uiState.preferences.notificationPermissionPrompted &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
        ) {
            delay(350L)
            if (!BudgetAlertNotifier.hasNotificationPermission(context)) {
                viewModel.setNotificationPermissionPrompted(true)
                pendingNotificationTarget = "auto_setup"
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    fun toggleBudgetAlerts(enabled: Boolean) {
        if (!enabled) {
            viewModel.setBudgetAlertsEnabled(false)
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !BudgetAlertNotifier.hasNotificationPermission(context)
        ) {
            pendingNotificationTarget = "budget_alerts"
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            BudgetAlertNotifier.ensureChannel(context, strings)
            viewModel.setBudgetAlertsEnabled(true)
            viewModel.showMessage(strings.budgetAlertsEnabledMsg)
        }
    }

    fun toggleDailyReminder(enabled: Boolean) {
        val isBn = uiState.preferences.language.name == "BN"
        if (!enabled) {
            DailyReminderScheduler.cancelDaily(context)
            viewModel.setDailyReminderEnabled(false)
            viewModel.showMessage(if (isBn) "দৈনিক রিমাইন্ডার বন্ধ" else "Daily reminder turned off")
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !BudgetAlertNotifier.hasNotificationPermission(context)
        ) {
            pendingNotificationTarget = "daily_reminder"
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            DailyReminderScheduler.scheduleDaily(
                context = context,
                hour = uiState.preferences.dailyReminderHour,
                minute = uiState.preferences.dailyReminderMinute,
                language = uiState.preferences.language
            )
            viewModel.setDailyReminderEnabled(true)
            val t = DailyReminderScheduler.formatReminderTime(
                uiState.preferences.dailyReminderHour,
                uiState.preferences.dailyReminderMinute,
                uiState.preferences.language
            )
            viewModel.showMessage(
                if (isBn) "দৈনিক রিমাইন্ডার চালু: $t" else "Daily reminder set for $t"
            )
        }
    }

    fun selectDailyReminderTime(hour: Int, minute: Int) {
        val isBn = uiState.preferences.language.name == "BN"
        viewModel.setDailyReminderTime(hour, minute)
        if (uiState.preferences.dailyReminderEnabled) {
            DailyReminderScheduler.scheduleDaily(
                context = context,
                hour = hour,
                minute = minute,
                language = uiState.preferences.language
            )
        }
        val t = DailyReminderScheduler.formatReminderTime(hour, minute, uiState.preferences.language)
        viewModel.showMessage(
            if (isBn) "রিমাইন্ডারের সময় আপডেট: $t" else "Reminder time set to $t"
        )
    }

    // Evaluate budget thresholds gently whenever budgets or spending change
    LaunchedEffect(
        uiState.isReady,
        uiState.preferences.budgetAlertsEnabled,
        uiState.budgets,
        uiState.preferences.language,
        uiState.preferences.currencyDisplayMode
    ) {
        if (uiState.isReady && uiState.preferences.budgetAlertsEnabled) {
            val currentKeys = uiState.preferences.notifiedBudgetAlertKeys
            val updatedKeys = BudgetAlertNotifier.evaluateAndNotify(
                context = context,
                budgets = uiState.budgets,
                alreadyNotifiedKeys = currentKeys,
                currencyMode = uiState.preferences.currencyDisplayMode,
                language = uiState.preferences.language,
                strings = strings
            )
            if (updatedKeys != currentKeys) {
                viewModel.setNotifiedBudgetAlertKeys(updatedKeys)
            }
        }
    }

    // SAF document picker for restoring JSON backup (zero storage permissions!)
    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val jsonText = runCatching {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                }.getOrNull()
                if (!jsonText.isNullOrBlank()) {
                    viewModel.restoreFromBackupJson(
                        json = jsonText,
                        successMsg = strings.restoreSuccessMsg,
                        errorMsg = strings.restoreErrorMsg
                    )
                } else {
                    viewModel.showMessage(strings.restoreErrorMsg)
                }
            }
        }
    }

    fun exportMonthCsv() {
        scope.launch {
            val ym = FinanceCalculator.toYearMonthKey(
                uiState.selectedYear,
                uiState.selectedMonthZeroBased
            )
            val csv = viewModel.buildCsvReport(ym) { cat ->
                resolveCategoryLabel(cat, strings)
            }
            shareExportFile(
                context = context,
                fileName = "artho_$ym.csv",
                mimeType = "text/csv",
                content = csv
            )
        }
    }

    fun exportMonthPdf() {
        scope.launch {
            val isBn = uiState.preferences.language.name == "BN"
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    PdfStatementExporter.generateMonthlyStatementPdf(
                        context = context,
                        year = uiState.selectedYear,
                        monthZeroBased = uiState.selectedMonthZeroBased,
                        incomeMinor = uiState.monthlyTotals.incomeMinor,
                        expenseMinor = uiState.monthlyTotals.expenseMinor,
                        expenseBreakdown = uiState.expenseBreakdown,
                        transactions = uiState.monthTransactions,
                        categoriesById = uiState.categoriesById,
                        categoryLabelResolver = { cat -> resolveCategoryLabel(cat, strings) }
                    )
                }
            }
            result.onSuccess { pdfFile ->
                shareBinaryExportFile(
                    context = context,
                    file = pdfFile,
                    mimeType = "application/pdf"
                )
            }.onFailure {
                viewModel.showMessage(
                    if (isBn) "PDF তৈরি করা যায়নি" else "Could not generate PDF statement"
                )
            }
        }
    }

    CompositionLocalProvider(LocalArthoStrings provides strings) {
        ArthoTheme(
            themePreference = uiState.preferences.themePreference,
            accentPalette = uiState.preferences.accentPalette,
            language = uiState.preferences.language
        ) {
            if (!uiState.isReady) {
                ArthoLaunchPlaceholder(appTitle = strings.appTitle)
                return@ArthoTheme
            }

            if (isAppLocked) {
                ArthoLockScreen(
                    language = uiState.preferences.language,
                    onUnlockClick = { launchDeviceAuthPrompt("unlock") }
                )
                return@ArthoTheme
            }

            if (!uiState.preferences.onboardingCompleted) {
                OnboardingScreen(
                    currentLanguage = uiState.preferences.language,
                    currentCurrencyMode = uiState.preferences.currencyDisplayMode,
                    onSelectLanguage = viewModel::setLanguage,
                    onSelectCurrencyMode = viewModel::setCurrencyMode,
                    onAuthSuccess = {
                        viewModel.onAuthStateChanged(Firebase.auth.currentUser)
                    },
                    onComplete = { viewModel.setOnboardingCompleted(true) }
                )
                return@ArthoTheme
            }

            // Full-screen steady transaction editor (replaces vibrating ModalBottomSheet)
            if (showQuickAddSheet) {
                TransactionEditorSheet(
                    existingTransaction = editingTransaction,
                    categories = uiState.categories,
                    transactions = uiState.allTransactions,
                    language = uiState.preferences.language,
                    currencyMode = uiState.preferences.currencyDisplayMode,
                    onDismiss = {
                        showQuickAddSheet = false
                        editingTransaction = null
                    },
                    onSave = viewModel::saveTransaction
                )
                return@ArthoTheme
            }

            if (showCategories) {
                CategoriesScreen(
                    uiState = uiState,
                    onBack = { showCategories = false },
                    onAddCustomCategory = viewModel::addCustomCategory,
                    onUpdateCustomCategory = viewModel::updateCustomCategory,
                    onToggleArchiveCategory = viewModel::toggleCategoryArchived,
                    onDeleteCustomCategory = viewModel::deleteCustomCategory,
                    onOpenBudgets = {
                        showCategories = false
                        showSettings = false
                        activeTab = ArthoTab.BUDGETS
                    }
                )
                return@ArthoTheme
            }

            if (showSettings) {
                SettingsScreen(
                    uiState = uiState,
                    onBack = { showSettings = false },
                    onSelectLanguage = viewModel::setLanguage,
                    onSelectCurrencyMode = viewModel::setCurrencyMode,
                    onSelectTheme = viewModel::setThemePreference,
                    onSelectAccentPalette = viewModel::setAccentPalette,
                    onSyncNow = viewModel::syncNow,
                    onAuthSuccess = {
                        viewModel.onAuthStateChanged(Firebase.auth.currentUser)
                    },
                    onAuthError = { msg -> viewModel.showMessage(msg) },
                    onSignedOut = { viewModel.onAuthStateChanged(null) },
                    onDeleteCloudData = {
                        viewModel.deleteCloudData { ok ->
                            if (ok) viewModel.showMessage(strings.deleteCloudData)
                        }
                    },
                    onOpenCategories = { showCategories = true },
                    onExportAllCsv = {
                        scope.launch {
                            val csv = viewModel.buildCsvReport(yearMonth = null) { cat ->
                                resolveCategoryLabel(cat, strings)
                            }
                            shareExportFile(
                                context = context,
                                fileName = "artho_transactions_all.csv",
                                mimeType = "text/csv",
                                content = csv
                            )
                        }
                    },
                    onExportJsonBackup = {
                        scope.launch {
                            val json = viewModel.buildJsonBackup()
                            shareExportFile(
                                context = context,
                                fileName = "artho_backup.json",
                                mimeType = "application/json",
                                content = json
                            )
                        }
                    },
                    onRestoreJsonBackup = {
                        restoreLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                    },
                    onClearLocalData = { viewModel.clearLocalData() },
                    onReplayOnboarding = {
                        showSettings = false
                        viewModel.setOnboardingCompleted(false)
                    },
                    availableUpdate = availableUpdate,
                    isCheckingUpdate = isCheckingUpdate,
                    onCheckForUpdates = {
                        viewModel.checkForUpdates(
                            manual = true,
                            upToDateMsg = strings.upToDateMsg,
                            errorMsg = strings.updateCheckErrorMsg,
                            notConfiguredMsg = strings.updateNotConfiguredMsg
                        )
                    },
                    onDownloadUpdate = { url ->
                        AppUpdateChecker.openDownloadUrl(context, url)
                    },
                    onToggleBudgetAlerts = ::toggleBudgetAlerts,
                    onToggleDailyReminder = ::toggleDailyReminder,
                    onSelectDailyReminderTime = ::selectDailyReminderTime,
                    onToggleAppLock = ::toggleAppLock,
                    notificationsBlockedInSystem = !systemNotificationsEnabled,
                    onOpenSystemNotificationSettings = ::openSystemNotificationSettings,
                    snackbarHostState = snackbarHostState
                )
                return@ArthoTheme
            }

            selectedDetailTx?.let { detailSnapshot ->
                val liveTx = uiState.allTransactions.find { it.id == detailSnapshot.id } ?: detailSnapshot
                TransactionDetailScreen(
                    transaction = liveTx,
                    category = uiState.categoriesById[liveTx.categoryId],
                    currencyMode = uiState.preferences.currencyDisplayMode,
                    language = uiState.preferences.language,
                    onBack = { selectedDetailTx = null },
                    onEdit = { tx ->
                        editingTransaction = tx
                        showQuickAddSheet = true
                    },
                    onDuplicate = { tx ->
                        viewModel.saveTransaction(
                            existingId = null,
                            type = TransactionType.fromRaw(tx.type),
                            amountMinor = tx.amountMinor,
                            categoryId = tx.categoryId,
                            dateMillis = System.currentTimeMillis(),
                            note = tx.note
                        )
                        selectedDetailTx = null
                        viewModel.showMessage(
                            if (uiState.preferences.language.name == "BN") "লেনদেন কপি করা হয়েছে"
                            else "Transaction duplicated"
                        )
                    },
                    onExportMonthCsv = { exportMonthCsv() },
                    onDelete = { id ->
                        viewModel.deleteTransaction(id)
                        selectedDetailTx = null
                        val isBn = uiState.preferences.language.name == "BN"
                        val deletedMsg = if (isBn) "লেনদেন মুছে ফেলা হয়েছে" else "Transaction deleted"
                        val undoLabel = if (isBn) "ফিরিয়ে আনুন" else "Undo"
                        scope.launch {
                            snackbarHostState.currentSnackbarData?.dismiss()
                            val result = snackbarHostState.showSnackbar(
                                message = deletedMsg,
                                actionLabel = undoLabel,
                                duration = androidx.compose.material3.SnackbarDuration.Short
                            )
                            if (result == androidx.compose.material3.SnackbarResult.ActionPerformed) {
                                viewModel.restoreTransaction(id)
                            }
                        }
                    }
                )
                return@ArthoTheme
            }

            val tabs = listOf(
                NavTabMeta(ArthoTab.HOME, Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
                NavTabMeta(ArthoTab.TRANSACTIONS, Icons.AutoMirrored.Filled.ReceiptLong, Icons.AutoMirrored.Outlined.ReceiptLong, "nav_transactions"),
                NavTabMeta(ArthoTab.BUDGETS, Icons.Filled.PieChart, Icons.Outlined.PieChart, "nav_budgets"),
                NavTabMeta(ArthoTab.GOALS, Icons.Filled.AccountBalance, Icons.Outlined.AccountBalance, "nav_goals"),
                NavTabMeta(ArthoTab.INSIGHTS, Icons.Filled.Assessment, Icons.Outlined.Assessment, "nav_insights")
            )

            fun tabLabel(tab: ArthoTab): String = when (tab) {
                ArthoTab.HOME -> strings.navHome
                ArthoTab.TRANSACTIONS -> strings.navTransactions
                ArthoTab.BUDGETS -> strings.navBudgets
                ArthoTab.GOALS -> strings.navGoals
                ArthoTab.INSIGHTS -> strings.navInsights
            }

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useNavRail = maxWidth >= 600.dp

                Scaffold(
                    contentWindowInsets = WindowInsets.safeDrawing,
                    containerColor = MaterialTheme.colorScheme.background,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    floatingActionButton = {
                        if (activeTab != ArthoTab.INSIGHTS) {
                            val isBn = uiState.preferences.language.name == "BN"
                            val fabContentDesc = when (activeTab) {
                                ArthoTab.BUDGETS -> if (isBn) "বাজেট যোগ করুন" else "Add budget"
                                ArthoTab.GOALS -> if (isBn) "লক্ষ্য বা সঞ্চয় যোগ করুন" else "Add goal or savings pocket"
                                else -> strings.quickAddDescription
                            }
                            FloatingActionButton(
                                onClick = {
                                    when (activeTab) {
                                        ArthoTab.HOME, ArthoTab.TRANSACTIONS -> {
                                            editingTransaction = null
                                            showQuickAddSheet = true
                                        }
                                        ArthoTab.BUDGETS -> addBudgetSignal++
                                        ArthoTab.GOALS -> addGoalOrPocketSignal++
                                        ArthoTab.INSIGHTS -> Unit
                                    }
                                },
                                modifier = Modifier.testTag("quick_add_fab"),
                                shape = CircleShape,
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = fabContentDesc
                                )
                            }
                        }
                    },
                    bottomBar = {
                        if (!useNavRail) {
                            ArthoBottomBar(
                                tabs = tabs,
                                activeTab = activeTab,
                                labelFor = ::tabLabel,
                                onSelectTab = { activeTab = it }
                            )
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (useNavRail) {
                            NavigationRail(
                                modifier = Modifier.fillMaxHeight(),
                                containerColor = MaterialTheme.colorScheme.surface
                            ) {
                                tabs.forEach { item ->
                                    val selected = activeTab == item.tab
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { activeTab = item.tab },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                contentDescription = tabLabel(item.tab)
                                            )
                                        },
                                        label = { Text(tabLabel(item.tab)) },
                                        modifier = Modifier.testTag(item.testTag)
                                    )
                                }
                            }
                        }

                        Box(modifier = Modifier.weight(1f)) {
                            when (activeTab) {
                                ArthoTab.HOME -> HomeScreen(
                                    uiState = uiState,
                                    onPrevMonth = viewModel::prevMonth,
                                    onNextMonth = viewModel::nextMonth,
                                    onSelectMonthYear = viewModel::setMonthYear,
                                    onOpenSettings = { showSettings = true },
                                    onQuickAddTransaction = {
                                        editingTransaction = null
                                        showQuickAddSheet = true
                                    },
                                    onTransactionClick = { tx ->
                                        selectedDetailTx = tx
                                    },
                                    onViewAllTransactions = { activeTab = ArthoTab.TRANSACTIONS },
                                    onViewBudgets = { activeTab = ArthoTab.BUDGETS },
                                    onViewInsights = { activeTab = ArthoTab.INSIGHTS },
                                    onAuthSuccess = {
                                        viewModel.onAuthStateChanged(Firebase.auth.currentUser)
                                    },
                                    onAuthError = { msg -> viewModel.showMessage(msg) },
                                    availableUpdate = availableUpdate?.takeIf {
                                        it.versionTag != uiState.preferences.dismissedUpdateVersion
                                    },
                                    onDownloadUpdate = { url ->
                                        AppUpdateChecker.openDownloadUrl(context, url)
                                    },
                                    onDismissUpdate = { tag ->
                                        viewModel.dismissUpdateBanner(tag)
                                    },
                                    onSelectHomeHeroTab = viewModel::setHomeHeroTab,
                                    onToggleHideAmounts = {
                                        viewModel.setHideAmounts(!uiState.preferences.hideAmounts)
                                    }
                                )

                                ArthoTab.TRANSACTIONS -> TransactionsScreen(
                                    uiState = uiState,
                                    initialCategoryFilterId = txCategoryFilterId,
                                    onClearInitialCategoryFilter = { txCategoryFilterId = null },
                                    onPrevMonth = viewModel::prevMonth,
                                    onNextMonth = viewModel::nextMonth,
                                    onSelectMonthYear = viewModel::setMonthYear,
                                    onTransactionClick = { tx ->
                                        selectedDetailTx = tx
                                    },
                                    onQuickAdd = {
                                        editingTransaction = null
                                        showQuickAddSheet = true
                                    }
                                )

                                ArthoTab.BUDGETS -> BudgetsScreen(
                                    uiState = uiState,
                                    onPrevMonth = viewModel::prevMonth,
                                    onNextMonth = viewModel::nextMonth,
                                    onSelectMonthYear = viewModel::setMonthYear,
                                    onSaveBudget = viewModel::saveBudget,
                                    onDeleteBudget = viewModel::deleteBudget,
                                    onCopyLastMonthBudgets = {
                                        val isBn = uiState.preferences.language.name == "BN"
                                        viewModel.copyLastMonthBudgets(
                                            copiedMsg = { n ->
                                                if (isBn) "গত মাস থেকে $n টি বাজেট কপি হয়েছে"
                                                else "Copied $n ${if (n == 1) "budget" else "budgets"} from last month"
                                            },
                                            emptyMsg = if (isBn) "গত মাসে কপি করার মতো নতুন বাজেট নেই"
                                            else "No new budgets to copy from last month"
                                        )
                                    },
                                    onEnableBudgetAlerts = { toggleBudgetAlerts(true) },
                                    addBudgetSignal = addBudgetSignal,
                                    onAddBudgetSignalConsumed = { addBudgetSignal = 0 }
                                )

                                ArthoTab.GOALS -> GoalsScreen(
                                    uiState = uiState,
                                    onSaveGoal = viewModel::saveGoal,
                                    onContribute = viewModel::addGoalContribution,
                                    onWithdraw = viewModel::withdrawFromGoal,
                                    onDeleteGoal = viewModel::deleteGoal,
                                    addGoalOrPocketSignal = addGoalOrPocketSignal,
                                    onAddSignalConsumed = { addGoalOrPocketSignal = 0 }
                                )

                                ArthoTab.INSIGHTS -> InsightsScreen(
                                    uiState = uiState,
                                    onPrevMonth = viewModel::prevMonth,
                                    onNextMonth = viewModel::nextMonth,
                                    onSelectMonthYear = viewModel::setMonthYear,
                                    onCategorySelected = { catId ->
                                        txCategoryFilterId = catId
                                        activeTab = ArthoTab.TRANSACTIONS
                                    },
                                    onExportMonthCsv = { exportMonthCsv() },
                                    onExportMonthPdf = { exportMonthPdf() }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ArthoBottomBar(
    tabs: List<NavTabMeta>,
    activeTab: ArthoTab,
    labelFor: (ArthoTab) -> String,
    onSelectTab: (ArthoTab) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp
    ) {
        Column(modifier = Modifier.navigationBarsPadding()) {
            HorizontalDivider(
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                tabs.forEach { item ->
                    val selected = activeTab == item.tab
                    val label = labelFor(item.tab)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable { onSelectTab(item.tab) }
                            .padding(vertical = 8.dp)
                            .testTag(item.testTag),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .width(52.dp)
                                .height(30.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primaryContainer
                                    else Color.Transparent
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                contentDescription = label,
                                tint = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.width(22.dp).height(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ArthoLaunchPlaceholder(appTitle: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(DeepEmerald, DeepEmeraldDarker)
                )
            )
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_splash_emblem),
            contentDescription = appTitle,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(bottom = 56.dp)
                .size(240.dp)
        )
        Image(
            painter = painterResource(id = R.drawable.ic_splash_branding),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 36.dp)
                .width(200.dp)
                .height(80.dp)
        )
    }
}

private fun shareExportFile(
    context: Context,
    fileName: String,
    mimeType: String,
    content: String
) {
    val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
    val outFile = File(exportsDir, fileName)
    outFile.writeText(content)

    val uri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        outFile
    )
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = mimeType
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, fileName)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(shareIntent, fileName))
}

private fun shareBinaryExportFile(
    context: Context,
    file: File,
    mimeType: String
) {
    val uri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        file
    )
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = mimeType
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, file.name)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(shareIntent, file.name))
}
