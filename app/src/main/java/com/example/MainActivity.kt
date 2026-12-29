package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.authStateFlow
import com.example.core.configureAppCheck
import com.example.data.FxyAiEngine
import com.example.data.FxyRepository
import com.example.data.FxyViewModel
import com.example.ui.FxyAppShell
import com.example.ui.screens.AuthScreen
import com.example.ui.theme.FxyAiStudioTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Initialize Firebase App Check with launch intent BEFORE Compose UI or ViewModels
        configureAppCheck(this, intent)

        // STEP 2: Enable full-bleed edge-to-edge rendering
        enableEdgeToEdge()

        setContent {
            FxyAiStudioTheme {
                FxyRootApp()
            }
        }
    }
}

@Composable
private fun FxyRootApp() {
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        key(user.uid) {
            val vm: FxyViewModel = viewModel(
                key = user.uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        FxyViewModel(
                            repository = FxyRepository(db),
                            aiEngine = FxyAiEngine(),
                            currentUserId = user.uid
                        )
                    }
                }
            )
            FxyAppShell(
                viewModel = vm,
                ownerDisplayName = user.displayName ?: user.email?.substringBefore("@") ?: "Creator",
                ownerEmail = user.email.orEmpty()
            )
        }
    }
}
