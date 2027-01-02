package com.example.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.BudgetEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.GoalContributionEntity
import com.example.data.local.SavingsGoalEntity
import com.example.data.local.TransactionEntity
import com.example.data.local.UserPreferences
import com.example.data.local.UserPreferencesRepository
import com.example.data.remote.AppUpdateChecker
import com.example.data.remote.AppUpdateInfo
import com.example.data.remote.UpdateCheckResult
import com.example.data.repository.ArthoRepository
import com.example.domain.BudgetComputation
import com.example.domain.CategoryBreakdownItem
import com.example.domain.FinanceCalculator
import com.example.domain.GoalProgressComputation
import com.example.domain.LedgerTransaction
import com.example.domain.MonthlyTotals
import com.example.domain.model.AccentPalette
import com.example.domain.model.ArthoLanguage
import com.example.domain.model.CurrencyDisplayMode
import com.example.domain.model.SyncBannerState
import com.example.domain.model.ThemePreference
import com.example.domain.model.TransactionType
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

data class BudgetUiItem(
    val entity: BudgetEntity,
    val category: CategoryEntity?,
    val computation: BudgetComputation,
    val period: com.example.domain.BudgetPeriod = com.example.domain.BudgetPeriod.MONTHLY,
    val rawCategoryId: String? = entity.categoryId
)

data class GoalUiItem(
    val entity: SavingsGoalEntity,
    val computation: GoalProgressComputation,
    val contributions: List<GoalContributionEntity>
)

data class MonthlySeriesPoint(
    val year: Int,
    val monthZeroBased: Int,
    val incomeMinor: Long,
    val expenseMinor: Long
)

data class ArthoUiState(
    val isReady: Boolean = false,
    val preferences: UserPreferences = UserPreferences(),
    val selectedYear: Int = Calendar.getInstance().get(Calendar.YEAR),
    val selectedMonthZeroBased: Int = Calendar.getInstance().get(Calendar.MONTH),
    val allTransactions: List<TransactionEntity> = emptyList(),
    val monthTransactions: List<TransactionEntity> = emptyList(),
    val monthlyTotals: MonthlyTotals = MonthlyTotals(0L, 0L, 0L),
    val categories: List<CategoryEntity> = emptyList(),
    val categoriesById: Map<String, CategoryEntity> = emptyMap(),
    val budgets: List<BudgetUiItem> = emptyList(),
    val goals: List<GoalUiItem> = emptyList(),
    val totalGoalSavedMinor: Long = 0L,
    val expenseBreakdown: List<CategoryBreakdownItem> = emptyList(),
    val incomeBreakdown: List<CategoryBreakdownItem> = emptyList(),
    val sixMonthSeries: List<MonthlySeriesPoint> = emptyList(),
    val syncBannerState: SyncBannerState = SyncBannerState.LOCAL_ONLY,
    val signedInUid: String? = null,
    val signedInEmail: String? = null,
    val signedInDisplayName: String? = null,
    val signedInPhotoUrl: String? = null,
    val isSyncing: Boolean = false,
    val lastSyncError: String? = null
)

private data class MonthAndAuthState(
    val year: Int,
    val monthZeroBased: Int,
    val uid: String?,
    val email: String?,
    val displayName: String?,
    val photoUrl: String? = null,
    val isSyncing: Boolean,
    val lastSyncError: String?
)

class ArthoViewModel(
    private val repository: ArthoRepository,
    private val prefsRepo: UserPreferencesRepository
) : ViewModel() {

    private val nowCal = Calendar.getInstance()
    private val selectedYearFlow = MutableStateFlow(nowCal.get(Calendar.YEAR))
    private val selectedMonthFlow = MutableStateFlow(nowCal.get(Calendar.MONTH))

    private val authUidFlow = MutableStateFlow<String?>(null)
    private val authEmailFlow = MutableStateFlow<String?>(null)
    private val authDisplayNameFlow = MutableStateFlow<String?>(null)
    private val authPhotoUrlFlow = MutableStateFlow<String?>(null)
    private val isSyncingFlow = MutableStateFlow(false)
    private val syncErrorFlow = MutableStateFlow<String?>(null)

    private val _snackbarFlow = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarFlow

    private val _availableUpdateFlow = MutableStateFlow<AppUpdateInfo?>(null)
    val availableUpdate: StateFlow<AppUpdateInfo?> = _availableUpdateFlow

    private val _isCheckingUpdateFlow = MutableStateFlow(false)
    val isCheckingUpdate: StateFlow<Boolean> = _isCheckingUpdateFlow

    init {
        viewModelScope.launch(Dispatchers.IO) {
            repository.ensureDefaultCategories()
        }
    }

    private val monthAndAuthFlow = combine(
        selectedYearFlow,
        selectedMonthFlow,
        authUidFlow,
        authEmailFlow,
        authDisplayNameFlow
    ) { year, month, uid, email, name ->
        MonthAndAuthState(
            year = year,
            monthZeroBased = month,
            uid = uid,
            email = email,
            displayName = name,
            isSyncing = false,
            lastSyncError = null
        )
    }.combine(authPhotoUrlFlow) { base, photo ->
        base.copy(photoUrl = photo)
    }.combine(isSyncingFlow) { base, syncing ->
        base.copy(isSyncing = syncing)
    }.combine(syncErrorFlow) { base, err ->
        base.copy(lastSyncError = err)
    }

    private val syncMetaFlow = combine(
        repository.pendingSyncCountFlow,
        repository.errorSyncCountFlow
    ) { pending, errors ->
        pending to errors
    }

    private val ledgerCoreFlow = combine(
        repository.transactionsFlow,
        repository.categoriesFlow,
        repository.budgetsFlow,
        repository.goalsFlow,
        repository.contributionsFlow
    ) { txs, cats, budgets, goals, contribs ->
        LedgerBundle(txs, cats, budgets, goals, contribs)
    }

    val uiState: StateFlow<ArthoUiState> = combine(
        repository.preferencesFlow,
        monthAndAuthFlow,
        ledgerCoreFlow,
        syncMetaFlow
    ) { prefs, meta, bundle, syncMeta ->
        val year = meta.year
        val monthZero = meta.monthZeroBased
        val yearMonthKey = FinanceCalculator.toYearMonthKey(year, monthZero)
        val (monthStart, monthEnd) = FinanceCalculator.monthBounds(year, monthZero)

        val ledgerTxs = bundle.transactions.map {
            LedgerTransaction(
                id = it.id,
                type = TransactionType.fromRaw(it.type),
                amountMinor = it.amountMinor,
                currencyCode = it.currencyCode,
                categoryId = it.categoryId,
                transactionDateMillis = it.transactionDateMillis,
                note = it.note,
                updatedAtMillis = it.updatedAtMillis
            )
        }

        val monthTxs = bundle.transactions.filter {
            it.transactionDateMillis in monthStart until monthEnd
        }

        val totals = FinanceCalculator.calculateTotals(ledgerTxs, monthStart, monthEnd)
        val catMap = bundle.categories.associateBy { it.id }

        val currentWeekBounds = FinanceCalculator.weekBounds(System.currentTimeMillis())
        val budgetItems = bundle.budgets
            .filter { it.yearMonth == yearMonthKey }
            .sortedWith(
                compareBy<BudgetEntity> { FinanceCalculator.decodeBudgetPeriod(it.categoryId) == com.example.domain.BudgetPeriod.MONTHLY }
                    .thenBy { FinanceCalculator.decodeBudgetCategoryId(it.categoryId) != null }
                    .thenBy { it.createdAtMillis }
            )
            .map { b ->
                val period = FinanceCalculator.decodeBudgetPeriod(b.categoryId)
                val rawCatId = FinanceCalculator.decodeBudgetCategoryId(b.categoryId)
                val (rangeStart, rangeEnd) = if (period == com.example.domain.BudgetPeriod.WEEKLY) {
                    currentWeekBounds
                } else {
                    monthStart to monthEnd
                }
                val comp = FinanceCalculator.calculateBudgetUsage(
                    budgetId = b.id,
                    categoryId = rawCatId,
                    limitMinor = b.amountMinor,
                    alertThresholdPercent = b.alertThresholdPercent,
                    transactions = ledgerTxs,
                    monthStartMillis = rangeStart,
                    monthEndMillisExclusive = rangeEnd
                )
                BudgetUiItem(
                    entity = b,
                    category = rawCatId?.let { catMap[it] },
                    computation = comp,
                    period = period,
                    rawCategoryId = rawCatId
                )
            }

        val contribsByGoal = bundle.contributions.groupBy { it.goalId }
        val goalItems = bundle.goals.map { g ->
            val comp = FinanceCalculator.calculateGoalProgress(
                savedMinor = g.savedAmountMinor,
                targetMinor = g.targetAmountMinor
            )
            GoalUiItem(
                entity = g,
                computation = comp,
                contributions = contribsByGoal[g.id].orEmpty()
            )
        }

        val expenseBreakdown = FinanceCalculator.calculateCategoryBreakdown(
            transactions = ledgerTxs,
            type = TransactionType.EXPENSE,
            startMillis = monthStart,
            endMillisExclusive = monthEnd
        )
        val incomeBreakdown = FinanceCalculator.calculateCategoryBreakdown(
            transactions = ledgerTxs,
            type = TransactionType.INCOME,
            startMillis = monthStart,
            endMillisExclusive = monthEnd
        )

        val sixMonthPoints = (5 downTo 0).map { offset ->
            val c = Calendar.getInstance().apply {
                set(Calendar.YEAR, year)
                set(Calendar.MONTH, monthZero)
                set(Calendar.DAY_OF_MONTH, 1)
                add(Calendar.MONTH, -offset)
            }
            val ptYear = c.get(Calendar.YEAR)
            val ptMonth = c.get(Calendar.MONTH)
            val (s, e) = FinanceCalculator.monthBounds(ptYear, ptMonth)
            val ptTotals = FinanceCalculator.calculateTotals(ledgerTxs, s, e)
            MonthlySeriesPoint(
                year = ptYear,
                monthZeroBased = ptMonth,
                incomeMinor = ptTotals.incomeMinor,
                expenseMinor = ptTotals.expenseMinor
            )
        }

        val (pendingCount, errorCount) = syncMeta
        val syncBanner = when {
            meta.uid.isNullOrBlank() || !prefs.cloudSyncEnabled -> SyncBannerState.LOCAL_ONLY
            meta.isSyncing -> SyncBannerState.SYNCING
            errorCount > 0 || !meta.lastSyncError.isNullOrBlank() -> SyncBannerState.NEEDS_ATTENTION
            pendingCount > 0 -> SyncBannerState.WAITING_TO_SYNC
            else -> SyncBannerState.SYNCED
        }

        ArthoUiState(
            isReady = true,
            preferences = prefs,
            selectedYear = year,
            selectedMonthZeroBased = monthZero,
            allTransactions = bundle.transactions,
            monthTransactions = monthTxs,
            monthlyTotals = totals,
            categories = bundle.categories,
            categoriesById = catMap,
            budgets = budgetItems,
            goals = goalItems,
            totalGoalSavedMinor = bundle.goals.sumOf { it.savedAmountMinor },
            expenseBreakdown = expenseBreakdown,
            incomeBreakdown = incomeBreakdown,
            sixMonthSeries = sixMonthPoints,
            syncBannerState = syncBanner,
            signedInUid = meta.uid,
            signedInEmail = meta.email,
            signedInDisplayName = meta.displayName,
            signedInPhotoUrl = meta.photoUrl,
            isSyncing = meta.isSyncing,
            lastSyncError = meta.lastSyncError
        )
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = ArthoUiState()
    )

    private data class LedgerBundle(
        val transactions: List<TransactionEntity>,
        val categories: List<CategoryEntity>,
        val budgets: List<BudgetEntity>,
        val goals: List<SavingsGoalEntity>,
        val contributions: List<GoalContributionEntity>
    )

    fun clearSnackbar() {
        _snackbarFlow.value = null
    }

    fun showMessage(msg: String) {
        _snackbarFlow.value = msg
    }

    fun prevMonth() {
        val c = Calendar.getInstance().apply {
            set(Calendar.YEAR, selectedYearFlow.value)
            set(Calendar.MONTH, selectedMonthFlow.value)
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, -1)
        }
        selectedYearFlow.value = c.get(Calendar.YEAR)
        selectedMonthFlow.value = c.get(Calendar.MONTH)
    }

    fun nextMonth() {
        val c = Calendar.getInstance().apply {
            set(Calendar.YEAR, selectedYearFlow.value)
            set(Calendar.MONTH, selectedMonthFlow.value)
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, 1)
        }
        selectedYearFlow.value = c.get(Calendar.YEAR)
        selectedMonthFlow.value = c.get(Calendar.MONTH)
    }

    fun setMonthYear(year: Int, monthZeroBased: Int) {
        selectedYearFlow.value = year.coerceIn(2000, 2100)
        selectedMonthFlow.value = monthZeroBased.coerceIn(0, 11)
    }

    fun setLanguage(language: ArthoLanguage) {
        viewModelScope.launch {
            prefsRepo.setLanguage(language)
            triggerSyncIfSignedIn()
        }
    }

    fun setCurrencyMode(mode: CurrencyDisplayMode) {
        viewModelScope.launch {
            prefsRepo.setCurrencyDisplayMode(mode)
            triggerSyncIfSignedIn()
        }
    }

    fun setThemePreference(theme: ThemePreference) {
        viewModelScope.launch {
            prefsRepo.setThemePreference(theme)
            triggerSyncIfSignedIn()
        }
    }

    fun setAccentPalette(palette: AccentPalette) {
        viewModelScope.launch {
            prefsRepo.setAccentPalette(palette)
        }
    }

    fun setOnboardingCompleted(completed: Boolean) {
        viewModelScope.launch {
            prefsRepo.setOnboardingCompleted(completed)
        }
    }

    fun setHomeHeroTab(tab: Int) {
        viewModelScope.launch {
            prefsRepo.setHomeHeroTab(tab)
        }
    }

    fun setBudgetAlertsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setBudgetAlertsEnabled(enabled)
        }
    }

    fun setNotifiedBudgetAlertKeys(keys: Set<String>) {
        viewModelScope.launch {
            prefsRepo.setNotifiedBudgetAlertKeys(keys)
        }
    }

    fun setHideAmounts(hidden: Boolean) {
        viewModelScope.launch {
            prefsRepo.setHideAmounts(hidden)
        }
    }

    fun setAppLockEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setAppLockEnabled(enabled)
        }
    }

    fun setDailyReminderEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setDailyReminderEnabled(enabled)
        }
    }

    fun setDailyReminderTime(hour: Int, minute: Int) {
        viewModelScope.launch {
            prefsRepo.setDailyReminderTime(hour, minute)
        }
    }

    fun setNotificationPermissionPrompted(prompted: Boolean) {
        viewModelScope.launch {
            prefsRepo.setNotificationPermissionPrompted(prompted)
        }
    }

    fun onAuthStateChanged(user: FirebaseUser?) {
        val previousUid = authUidFlow.value
        authUidFlow.value = user?.uid
        authEmailFlow.value = user?.email
        authDisplayNameFlow.value = user?.displayName
        authPhotoUrlFlow.value = user?.photoUrl?.toString()
        syncErrorFlow.value = null
        if (user != null && user.uid != previousUid) {
            syncNow()
        }
    }

    fun saveTransaction(
        existingId: String?,
        type: TransactionType,
        amountMinor: Long,
        categoryId: String,
        dateMillis: Long,
        note: String
    ) {
        viewModelScope.launch {
            val res = if (existingId == null) {
                repository.addTransaction(type, amountMinor, categoryId, dateMillis, note)
            } else {
                repository.updateTransaction(existingId, type, amountMinor, categoryId, dateMillis, note)
            }
            if (res.isFailure) {
                _snackbarFlow.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to save"
            } else {
                triggerSyncIfSignedIn()
            }
        }
    }

    fun deleteTransaction(id: String) {
        viewModelScope.launch {
            repository.softDeleteTransaction(id)
            triggerSyncIfSignedIn()
        }
    }

    fun restoreTransaction(id: String) {
        viewModelScope.launch {
            val res = repository.restoreTransaction(id)
            if (res.isSuccess) {
                triggerSyncIfSignedIn()
            } else {
                _snackbarFlow.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to restore"
            }
        }
    }

    fun saveBudget(
        existingId: String?,
        categoryId: String?,
        amountMinor: Long,
        alertThresholdPercent: Int,
        period: com.example.domain.BudgetPeriod = com.example.domain.BudgetPeriod.MONTHLY
    ) {
        viewModelScope.launch {
            val yearMonth = FinanceCalculator.toYearMonthKey(
                selectedYearFlow.value,
                selectedMonthFlow.value
            )
            val encodedCategoryId = FinanceCalculator.encodeBudgetCategoryId(categoryId, period)
            val res = repository.saveBudget(
                existingId = existingId,
                categoryId = encodedCategoryId,
                amountMinor = amountMinor,
                yearMonth = yearMonth,
                alertThresholdPercent = alertThresholdPercent
            )
            if (res.isFailure) {
                _snackbarFlow.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to save budget"
            } else {
                triggerSyncIfSignedIn()
            }
        }
    }

    fun deleteBudget(id: String) {
        viewModelScope.launch {
            repository.softDeleteBudget(id)
            triggerSyncIfSignedIn()
        }
    }

    fun copyLastMonthBudgets(
        copiedMsg: (Int) -> String,
        emptyMsg: String
    ) {
        viewModelScope.launch {
            val targetYear = selectedYearFlow.value
            val targetMonth = selectedMonthFlow.value
            val prevCal = Calendar.getInstance().apply {
                set(Calendar.YEAR, targetYear)
                set(Calendar.MONTH, targetMonth)
                set(Calendar.DAY_OF_MONTH, 1)
                add(Calendar.MONTH, -1)
            }
            val sourceYm = FinanceCalculator.toYearMonthKey(
                prevCal.get(Calendar.YEAR),
                prevCal.get(Calendar.MONTH)
            )
            val targetYm = FinanceCalculator.toYearMonthKey(targetYear, targetMonth)
            val res = repository.copyBudgetsFromMonth(sourceYm, targetYm)
            if (res.isSuccess) {
                val count = res.getOrDefault(0)
                if (count > 0) {
                    _snackbarFlow.value = copiedMsg(count)
                    triggerSyncIfSignedIn()
                } else {
                    _snackbarFlow.value = emptyMsg
                }
            } else {
                _snackbarFlow.value = res.exceptionOrNull()?.localizedMessage ?: emptyMsg
            }
        }
    }

    fun saveGoal(
        existingId: String?,
        title: String,
        targetAmountMinor: Long,
        initialSavedMinor: Long,
        targetDateMillis: Long?,
        iconKey: String
    ) {
        viewModelScope.launch {
            val res = repository.saveSavingsGoal(
                existingId = existingId,
                title = title,
                targetAmountMinor = targetAmountMinor,
                initialSavedMinor = initialSavedMinor,
                targetDateMillis = targetDateMillis,
                iconKey = iconKey
            )
            if (res.isFailure) {
                _snackbarFlow.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to save goal"
            } else {
                triggerSyncIfSignedIn()
            }
        }
    }

    fun addGoalContribution(goalId: String, amountMinor: Long, note: String) {
        viewModelScope.launch {
            val res = repository.addGoalContribution(goalId, amountMinor, note)
            if (res.isFailure) {
                _snackbarFlow.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to add savings"
            } else {
                triggerSyncIfSignedIn()
            }
        }
    }

    fun withdrawFromGoal(goalId: String, amountMinor: Long, note: String) {
        viewModelScope.launch {
            val res = repository.withdrawFromGoal(goalId, amountMinor, note)
            if (res.isFailure) {
                _snackbarFlow.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to withdraw savings"
            } else {
                triggerSyncIfSignedIn()
            }
        }
    }

    fun deleteGoal(goalId: String) {
        viewModelScope.launch {
            repository.softDeleteGoal(goalId)
            triggerSyncIfSignedIn()
        }
    }

    fun addCustomCategory(name: String, type: TransactionType, iconKey: String, colorHex: Long) {
        viewModelScope.launch {
            val res = repository.addCustomCategory(name, type, iconKey, colorHex)
            if (res.isFailure) {
                _snackbarFlow.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to add category"
            } else {
                triggerSyncIfSignedIn()
            }
        }
    }

    fun updateCustomCategory(
        categoryId: String,
        name: String,
        type: TransactionType,
        iconKey: String,
        colorHex: Long
    ) {
        viewModelScope.launch {
            val res = repository.updateCustomCategory(categoryId, name, type, iconKey, colorHex)
            if (res.isFailure) {
                _snackbarFlow.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to update category"
            } else {
                triggerSyncIfSignedIn()
            }
        }
    }

    fun toggleCategoryArchived(categoryId: String) {
        viewModelScope.launch {
            repository.toggleCategoryArchived(categoryId)
            triggerSyncIfSignedIn()
        }
    }

    fun deleteCustomCategory(categoryId: String) {
        viewModelScope.launch {
            val res = repository.deleteCustomCategory(categoryId)
            if (res.isFailure) {
                _snackbarFlow.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to delete category"
            } else {
                triggerSyncIfSignedIn()
            }
        }
    }

    private fun triggerSyncIfSignedIn() {
        if (!authUidFlow.value.isNullOrBlank()) {
            syncNow()
        }
    }

    fun syncNow() {
        if (authUidFlow.value.isNullOrBlank() || isSyncingFlow.value) return
        viewModelScope.launch {
            isSyncingFlow.value = true
            syncErrorFlow.value = null
            try {
                val result = repository.syncNow()
                if (result.isFailure) {
                    syncErrorFlow.value = result.exceptionOrNull()?.localizedMessage ?: "Sync error"
                } else {
                    val report = result.getOrNull()
                    if (report != null && report.failedCount > 0) {
                        syncErrorFlow.value = "${report.failedCount} item(s) waiting to retry"
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                syncErrorFlow.value = e.localizedMessage ?: "Sync failed"
            } finally {
                isSyncingFlow.value = false
            }
        }
    }

    fun deleteCloudData(onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            val res = repository.deleteCloudData()
            if (res.isSuccess) {
                syncErrorFlow.value = null
                onDone(true)
            } else {
                _snackbarFlow.value = res.exceptionOrNull()?.localizedMessage ?: "Could not delete cloud data"
                onDone(false)
            }
        }
    }

    fun clearLocalData() {
        viewModelScope.launch {
            repository.clearAllLocalData()
        }
    }

    suspend fun buildCsvReport(
        yearMonth: String?,
        categoryNameResolver: (CategoryEntity?) -> String
    ): String = repository.exportTransactionsCsv(yearMonth, categoryNameResolver)

    suspend fun buildJsonBackup(): String = repository.exportBackupJson()

    fun restoreFromBackupJson(json: String, successMsg: String, errorMsg: String) {
        viewModelScope.launch {
            val res = repository.restoreBackupJson(json)
            if (res.isSuccess) {
                _snackbarFlow.value = "$successMsg (${res.getOrDefault(0)})"
                triggerSyncIfSignedIn()
            } else {
                _snackbarFlow.value = errorMsg
            }
        }
    }

    fun checkForUpdates(
        manual: Boolean = false,
        upToDateMsg: String = "",
        errorMsg: String = "",
        notConfiguredMsg: String = ""
    ) {
        if (_isCheckingUpdateFlow.value) return
        val prefs = uiState.value.preferences
        val now = System.currentTimeMillis()
        if (!manual && (now - prefs.lastUpdateCheckMillis) < AppUpdateChecker.AUTO_CHECK_INTERVAL_MS) {
            return
        }

        viewModelScope.launch {
            _isCheckingUpdateFlow.value = true
            try {
                when (val result = AppUpdateChecker.checkLatestRelease()) {
                    is UpdateCheckResult.UpdateAvailable -> {
                        _availableUpdateFlow.value = result.info
                        prefsRepo.setLastUpdateCheckMillis(now)
                    }
                    UpdateCheckResult.UpToDate -> {
                        _availableUpdateFlow.value = null
                        prefsRepo.setLastUpdateCheckMillis(now)
                        if (manual && upToDateMsg.isNotBlank()) {
                            _snackbarFlow.value = upToDateMsg
                        }
                    }
                    UpdateCheckResult.NotConfigured -> {
                        if (manual && notConfiguredMsg.isNotBlank()) {
                            _snackbarFlow.value = notConfiguredMsg
                        }
                    }
                    is UpdateCheckResult.Error -> {
                        if (manual && errorMsg.isNotBlank()) {
                            _snackbarFlow.value = errorMsg
                        }
                    }
                }
            } finally {
                _isCheckingUpdateFlow.value = false
            }
        }
    }

    fun dismissUpdateBanner(versionTag: String) {
        viewModelScope.launch {
            prefsRepo.setDismissedUpdateVersion(versionTag)
        }
    }
}
