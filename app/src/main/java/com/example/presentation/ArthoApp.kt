package com.example.presentation

import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.localization.LocalArthoStrings
import com.example.core.localization.resolveCategoryLabel
import com.example.core.localization.stringsForLanguage
import com.example.data.local.TransactionEntity
import com.example.data.remote.GoogleAuthHelper
import com.example.data.remote.authStateFlow
import com.example.domain.FinanceCalculator
import com.example.presentation.screens.BudgetsScreen
import com.example.presentation.screens.GoalsScreen
import com.example.presentation.screens.HomeScreen
import com.example.presentation.screens.InsightsScreen
import com.example.presentation.screens.OnboardingScreen
import com.example.presentation.screens.SettingsScreen
import com.example.presentation.screens.TransactionsScreen
import com.example.presentation.sheets.TransactionEditorSheet
import com.example.ui.theme.ArthoTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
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
fun ArthoApp(viewModel: ArthoViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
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
    var showQuickAddSheet by remember { mutableStateOf(false) }
    var editingTransaction by remember { mutableStateOf<TransactionEntity?>(null) }
    var txCategoryFilterId by remember { mutableStateOf<String?>(null) }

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

    CompositionLocalProvider(LocalArthoStrings provides strings) {
        ArthoTheme(
            themePreference = uiState.preferences.themePreference,
            language = uiState.preferences.language
        ) {
            if (!uiState.isReady) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {}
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

            if (showSettings) {
                SettingsScreen(
                    uiState = uiState,
                    onBack = { showSettings = false },
                    onSelectLanguage = viewModel::setLanguage,
                    onSelectCurrencyMode = viewModel::setCurrencyMode,
                    onSelectTheme = viewModel::setThemePreference,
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
                    onAddCustomCategory = viewModel::addCustomCategory,
                    onToggleArchiveCategory = viewModel::toggleCategoryArchived,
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
                    snackbarHostState = snackbarHostState
                )
                return@ArthoTheme
            }

            val tabs = listOf(
                NavTabMeta(ArthoTab.HOME, Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
                NavTabMeta(ArthoTab.TRANSACTIONS, Icons.Filled.ReceiptLong, Icons.Outlined.ReceiptLong, "nav_transactions"),
                NavTabMeta(ArthoTab.BUDGETS, Icons.Filled.PieChart, Icons.Outlined.PieChart, "nav_budgets"),
                NavTabMeta(ArthoTab.GOALS, Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, "nav_goals"),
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
                        FloatingActionButton(
                            onClick = {
                                editingTransaction = null
                                showQuickAddSheet = true
                            },
                            modifier = Modifier.testTag("quick_add_fab"),
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = strings.quickAddDescription
                            )
                        }
                    },
                    bottomBar = {
                        if (!useNavRail) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface
                            ) {
                                tabs.forEach { item ->
                                    val selected = activeTab == item.tab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { activeTab = item.tab },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                contentDescription = tabLabel(item.tab)
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = tabLabel(item.tab),
                                                maxLines = 1
                                            )
                                        },
                                        modifier = Modifier.testTag(item.testTag)
                                    )
                                }
                            }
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
                                    onOpenSettings = { showSettings = true },
                                    onQuickAddTransaction = {
                                        editingTransaction = null
                                        showQuickAddSheet = true
                                    },
                                    onTransactionClick = { tx ->
                                        editingTransaction = tx
                                        showQuickAddSheet = true
                                    },
                                    onViewAllTransactions = { activeTab = ArthoTab.TRANSACTIONS },
                                    onViewBudgets = { activeTab = ArthoTab.BUDGETS },
                                    onAuthSuccess = {
                                        viewModel.onAuthStateChanged(Firebase.auth.currentUser)
                                    },
                                    onAuthError = { msg -> viewModel.showMessage(msg) }
                                )

                                ArthoTab.TRANSACTIONS -> TransactionsScreen(
                                    uiState = uiState,
                                    initialCategoryFilterId = txCategoryFilterId,
                                    onClearInitialCategoryFilter = { txCategoryFilterId = null },
                                    onPrevMonth = viewModel::prevMonth,
                                    onNextMonth = viewModel::nextMonth,
                                    onEditTransaction = { tx ->
                                        editingTransaction = tx
                                        showQuickAddSheet = true
                                    },
                                    onDeleteTransaction = viewModel::deleteTransaction,
                                    onQuickAdd = {
                                        editingTransaction = null
                                        showQuickAddSheet = true
                                    }
                                )

                                ArthoTab.BUDGETS -> BudgetsScreen(
                                    uiState = uiState,
                                    onPrevMonth = viewModel::prevMonth,
                                    onNextMonth = viewModel::nextMonth,
                                    onSaveBudget = viewModel::saveBudget,
                                    onDeleteBudget = viewModel::deleteBudget
                                )

                                ArthoTab.GOALS -> GoalsScreen(
                                    uiState = uiState,
                                    onSaveGoal = viewModel::saveGoal,
                                    onContribute = viewModel::addGoalContribution,
                                    onDeleteGoal = viewModel::deleteGoal
                                )

                                ArthoTab.INSIGHTS -> InsightsScreen(
                                    uiState = uiState,
                                    onPrevMonth = viewModel::prevMonth,
                                    onNextMonth = viewModel::nextMonth,
                                    onCategorySelected = { catId ->
                                        txCategoryFilterId = catId
                                        activeTab = ArthoTab.TRANSACTIONS
                                    },
                                    onExportMonthCsv = {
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
                                )
                            }
                        }
                    }
                }
            }

            if (showQuickAddSheet) {
                TransactionEditorSheet(
                    existingTransaction = editingTransaction,
                    categories = uiState.categories,
                    language = uiState.preferences.language,
                    onDismiss = {
                        showQuickAddSheet = false
                        editingTransaction = null
                    },
                    onSave = viewModel::saveTransaction
                )
            }
        }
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
