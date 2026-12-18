package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.local.ArthoDatabase
import com.example.data.local.UserPreferencesRepository
import com.example.data.remote.CloudSyncEngine
import com.example.data.repository.ArthoRepository
import com.example.presentation.ArthoApp
import com.example.presentation.ArthoViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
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
            ArthoApp(viewModel = viewModel)
        }
    }
}
