package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.AppContainer
import com.example.core.RepositoryViewModelFactory
import com.example.core.configureAppCheck
import com.example.ui.navigation.FedPrepRoot
import com.example.ui.screens.auth.AuthScreen
import com.example.ui.screens.auth.authStateFlow
import com.example.ui.screens.main.MainViewModel
import com.example.ui.theme.FedPrepTheme
import com.example.ui.theme.ThemePreference

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent BEFORE Compose UI, ViewModels, or Firebase calls
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        val appContainer = AppContainer(applicationContext)

        setContent {
            val themePreference by appContainer.repository.themePreference
                .collectAsStateWithLifecycle(initialValue = ThemePreference.DARK)
            val currentUser by authStateFlow(appContainer.firebaseAuth)
                .collectAsStateWithLifecycle(initialValue = appContainer.firebaseAuth.currentUser)

            FedPrepTheme(themePreference = themePreference) {
                val user = currentUser
                if (user == null) {
                    AuthScreen(auth = appContainer.firebaseAuth)
                } else {
                    key(user.uid) {
                        val mainViewModel: MainViewModel = viewModel(
                            key = "main_${user.uid}",
                            factory = RepositoryViewModelFactory {
                                MainViewModel(uid = user.uid, repository = appContainer.repository)
                            }
                        )
                        FedPrepRoot(
                            uid = user.uid,
                            userEmail = user.email,
                            initialName = user.displayName.orEmpty(),
                            appContainer = appContainer,
                            mainViewModel = mainViewModel
                        )
                    }
                }
            }
        }
    }
}
