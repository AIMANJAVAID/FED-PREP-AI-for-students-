package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
            val observedUser by authStateFlow(appContainer.firebaseAuth)
                .collectAsStateWithLifecycle(initialValue = appContainer.firebaseAuth.currentUser)
            var authenticatedUser by remember { mutableStateOf(appContainer.firebaseAuth.currentUser) }

            LaunchedEffect(observedUser) {
                authenticatedUser = observedUser
            }

            FedPrepTheme(themePreference = themePreference) {
                val user = authenticatedUser
                if (user == null) {
                    AuthScreen(
                        auth = appContainer.firebaseAuth,
                        onAuthSuccess = { verifiedUser ->
                            authenticatedUser = verifiedUser
                        }
                    )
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
