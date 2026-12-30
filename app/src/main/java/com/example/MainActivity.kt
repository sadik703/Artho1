package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableIntStateOf
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.notifications.BudgetAlertNotifier
import com.example.core.notifications.DailyReminderScheduler
import com.example.data.local.ArthoDatabase
import com.example.data.local.UserPreferencesRepository
import com.example.data.remote.CloudSyncEngine
import com.example.data.repository.ArthoRepository
import com.example.presentation.ArthoApp
import com.example.presentation.ArthoViewModel

class MainActivity : ComponentActivity() {
    private val openBudgetsSignal = mutableIntStateOf(0)
    private val openQuickAddSignal = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleOpenTabIntent(intent)
        setContent {
            val viewModel: ArthoViewModel = viewModel(
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val localDb = ArthoDatabase.getInstance(app)
                        val prefsRepo = UserPreferencesRepository(app)
                        val syncEngine = CloudSyncEngine(app, localDb)
                        val repository = ArthoRepository(localDb, prefsRepo, syncEngine)
                        ArthoViewModel(repository, prefsRepo)
                    }
                }
            )
            ArthoApp(
                viewModel = viewModel,
                openBudgetsSignal = openBudgetsSignal.intValue,
                openQuickAddSignal = openQuickAddSignal.intValue
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleOpenTabIntent(intent)
    }

    private fun handleOpenTabIntent(intent: Intent?) {
        if (intent?.getStringExtra(BudgetAlertNotifier.EXTRA_OPEN_TAB) == BudgetAlertNotifier.TAB_BUDGETS) {
            openBudgetsSignal.intValue += 1
            intent.removeExtra(BudgetAlertNotifier.EXTRA_OPEN_TAB)
        }
        if (intent?.getBooleanExtra(DailyReminderScheduler.EXTRA_OPEN_QUICK_ADD, false) == true) {
            openQuickAddSignal.intValue += 1
            intent.removeExtra(DailyReminderScheduler.EXTRA_OPEN_QUICK_ADD)
        }
    }
}
