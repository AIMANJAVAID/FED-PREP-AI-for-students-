package com.example.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.core.AppContainer
import com.example.core.RepositoryViewModelFactory
import com.example.ui.screens.analyzer.AnalyzerScreen
import com.example.ui.screens.analyzer.AnalyzerViewModel
import com.example.ui.screens.analyzer.ResultDetailScreen
import com.example.ui.screens.analyzer.ResultDetailViewModel
import com.example.ui.screens.home.HomeScreen
import com.example.ui.screens.home.HomeViewModel
import com.example.ui.screens.main.MainViewModel
import com.example.ui.screens.onboarding.OnboardingScreen
import com.example.ui.screens.practice.PracticeScreen
import com.example.ui.screens.practice.PracticeViewModel
import com.example.ui.screens.profile.ProfileScreen
import com.example.ui.screens.profile.ProfileViewModel
import com.example.ui.screens.quiz.QuizRunnerScreen
import com.example.ui.screens.quiz.QuizRunnerViewModel
import com.example.ui.screens.research.ResearchScreen
import com.example.ui.screens.research.ResearchViewModel
import com.example.ui.theme.SkyBlue
import kotlinx.coroutines.launch

object Routes {
    const val HOME = "home"
    const val PRACTICE = "practice"
    const val RESEARCH = "research"
    const val ANALYZER = "analyzer"
    const val PROFILE = "profile"
    const val QUIZ_RUNNER = "quiz_runner/{attemptId}"
    const val RESULT_DETAIL = "result_detail/{attemptId}"

    fun quizRunner(attemptId: String) = "quiz_runner/$attemptId"
    fun resultDetail(attemptId: String) = "result_detail/$attemptId"
}

private data class TopTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val topTabs = listOf(
    TopTab(Routes.HOME, "Home", Icons.Filled.Home, Icons.Outlined.Home),
    TopTab(Routes.PRACTICE, "Practice", Icons.Filled.Quiz, Icons.Outlined.Quiz),
    TopTab(Routes.RESEARCH, "Research", Icons.Filled.Search, Icons.Outlined.Search),
    TopTab(Routes.ANALYZER, "Analyzer", Icons.Filled.Analytics, Icons.Outlined.Analytics),
    TopTab(Routes.PROFILE, "Profile", Icons.Filled.Person, Icons.Outlined.Person)
)

@Composable
fun FedPrepRoot(
    uid: String,
    userEmail: String?,
    initialName: String,
    appContainer: AppContainer,
    mainViewModel: MainViewModel
) {
    val mainState by mainViewModel.appState.collectAsStateWithLifecycle()

    if (mainState.isLoading || mainState.isRestoringFromCloud) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(24.dp)
            ) {
                CircularProgressIndicator()
                Text(
                    text = if (mainState.isRestoringFromCloud) {
                        "Restoring your FBISE profile & progress..."
                    } else {
                        "Loading FedPrep AI..."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        return
    }

    if (mainState.shouldShowOnboarding) {
        Column(modifier = Modifier.fillMaxSize()) {
            val warning = mainState.cloudRestoreWarning
            if (!warning.isNullOrBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth().statusBarsPadding()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = warning,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f)
                        )
                        Row {
                            TextButton(onClick = mainViewModel::retryCloudRestore) {
                                Text("Retry Sync")
                            }
                            TextButton(onClick = mainViewModel::dismissCloudRestoreWarning) {
                                Text("Dismiss")
                            }
                        }
                    }
                }
            }
            Box(modifier = Modifier.weight(1f)) {
                OnboardingScreen(
                    initialName = initialName,
                    submissionState = mainState.onboardingState,
                    onClearError = mainViewModel::clearOnboardingError,
                    onComplete = { name, classLevel, stream, academicSession, preferredLanguage, board, curriculumTrack, selectedSubjectIds ->
                        mainViewModel.completeOnboarding(
                            name = name,
                            classLevel = classLevel,
                            stream = stream,
                            academicSession = academicSession,
                            preferredLanguage = preferredLanguage,
                            board = board,
                            curriculumTrack = curriculumTrack,
                            selectedSubjectIds = selectedSubjectIds
                        )
                    }
                )
            }
        }
        return
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showPrimaryNav = currentRoute in topTabs.map { it.route }
    val coroutineScope = rememberCoroutineScope()

    var practiceInitialTab by rememberSaveable { mutableIntStateOf(0) }
    var practiceTabRequestKey by rememberSaveable { mutableIntStateOf(0) }
    var researchInitialTab by rememberSaveable { mutableIntStateOf(0) }
    var analyzerInitialTab by rememberSaveable { mutableIntStateOf(0) }
    var analyzerTabRequestKey by rememberSaveable { mutableIntStateOf(0) }

    val researchViewModel: ResearchViewModel = viewModel(
        key = "research_$uid",
        factory = RepositoryViewModelFactory { ResearchViewModel(appContainer.repository) }
    )
    val practiceViewModel: PracticeViewModel = viewModel(
        key = "practice_$uid",
        factory = RepositoryViewModelFactory { PracticeViewModel(appContainer.repository) }
    )

    fun switchTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun goHome() {
        switchTab(Routes.HOME)
    }

    // Prevent accidental app exit when pressing System Back from secondary primary tabs
    if (showPrimaryNav && currentRoute != null && currentRoute != Routes.HOME) {
        BackHandler {
            goHome()
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            topBar = {
                if (showPrimaryNav) {
                    FedPrepTopSectionBar(
                        currentRoute = currentRoute ?: Routes.HOME,
                        onBack = { goHome() },
                        onGoHome = { goHome() },
                        onGoQuiz = {
                            practiceInitialTab = 0
                            practiceTabRequestKey++
                            switchTab(Routes.PRACTICE)
                        },
                        onGoResearch = {
                            researchInitialTab = 0
                            switchTab(Routes.RESEARCH)
                        },
                        onGoResult = {
                            analyzerInitialTab = 0
                            analyzerTabRequestKey++
                            switchTab(Routes.ANALYZER)
                        },
                        onGoProfile = { switchTab(Routes.PROFILE) }
                    )
                }
            },
            bottomBar = {
                if (showPrimaryNav && !useRail) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                        topTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { switchTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                modifier = Modifier.testTag("nav_${tab.route}")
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
                if (showPrimaryNav && useRail) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                        topTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { switchTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("rail_${tab.route}")
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = Routes.HOME,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(Routes.HOME) {
                        val homeVm: HomeViewModel = viewModel(
                            key = "home_$uid",
                            factory = RepositoryViewModelFactory { HomeViewModel(appContainer.repository) }
                        )
                        val homeState by homeVm.uiState.collectAsStateWithLifecycle()
                        HomeScreen(
                            uiState = homeState,
                            onSelectSubject = homeVm::selectSubjectContext,
                            onNavigateToResearch = { sessionId ->
                                researchInitialTab = 0
                                if (sessionId != null) researchViewModel.openSessionById(sessionId)
                                switchTab(Routes.RESEARCH)
                            },
                            onNavigateToPractice = { tabIdx ->
                                practiceInitialTab = tabIdx
                                practiceTabRequestKey++
                                switchTab(Routes.PRACTICE)
                            },
                            onNavigateToAnalyzer = { tabIdx ->
                                analyzerInitialTab = tabIdx
                                analyzerTabRequestKey++
                                switchTab(Routes.ANALYZER)
                            },
                            onResumeQuiz = { attemptId ->
                                navController.navigate(Routes.quizRunner(attemptId))
                            },
                            onOpenResultDetail = { attemptId ->
                                navController.navigate(Routes.resultDetail(attemptId))
                            },
                            onQuickQuizReady = { attemptId ->
                                navController.navigate(Routes.quizRunner(attemptId))
                            },
                            viewModel = homeVm
                        )
                    }

                    composable(Routes.PRACTICE) {
                        val practiceState by practiceViewModel.uiState.collectAsStateWithLifecycle()
                        PracticeScreen(
                            uiState = practiceState,
                            viewModel = practiceViewModel,
                            initialTab = practiceInitialTab,
                            tabRequestKey = practiceTabRequestKey,
                            onOpenResearch = { sessionId ->
                                researchInitialTab = 0
                                if (sessionId != null) researchViewModel.openSessionById(sessionId)
                                switchTab(Routes.RESEARCH)
                            },
                            onOpenAttempt = { attemptId ->
                                navController.navigate(Routes.quizRunner(attemptId))
                            }
                        )
                    }

                    composable(Routes.RESEARCH) {
                        val researchState by researchViewModel.uiState.collectAsStateWithLifecycle()
                        ResearchScreen(
                            uiState = researchState,
                            viewModel = researchViewModel,
                            initialTab = researchInitialTab,
                            onGenerateMcqsFromResearch = { sessionId ->
                                practiceViewModel.preselectResearchSession(sessionId)
                                practiceInitialTab = 0
                                practiceTabRequestKey++
                                switchTab(Routes.PRACTICE)
                            }
                        )
                    }

                    composable(Routes.ANALYZER) {
                        val analyzerVm: AnalyzerViewModel = viewModel(
                            key = "analyzer_$uid",
                            factory = RepositoryViewModelFactory { AnalyzerViewModel(appContainer.repository) }
                        )
                        val analyzerState by analyzerVm.uiState.collectAsStateWithLifecycle()
                        AnalyzerScreen(
                            uiState = analyzerState,
                            viewModel = analyzerVm,
                            initialTab = analyzerInitialTab,
                            tabRequestKey = analyzerTabRequestKey,
                            onOpenPractice = {
                                practiceInitialTab = 0
                                practiceTabRequestKey++
                                switchTab(Routes.PRACTICE)
                            },
                            onPracticeWeakTopics = {
                                practiceInitialTab = 0
                                practiceTabRequestKey++
                                switchTab(Routes.PRACTICE)
                            },
                            onOpenResearch = { sessionId ->
                                researchInitialTab = 0
                                researchViewModel.openSessionById(sessionId)
                                switchTab(Routes.RESEARCH)
                            },
                            onOpenResultDetail = { attemptId ->
                                navController.navigate(Routes.resultDetail(attemptId))
                            }
                        )
                    }

                    composable(Routes.PROFILE) {
                        val profileVm: ProfileViewModel = viewModel(
                            key = "profile_$uid",
                            factory = RepositoryViewModelFactory { ProfileViewModel(appContainer.repository) }
                        )
                        val profileState by profileVm.uiState.collectAsStateWithLifecycle()
                        ProfileScreen(
                            uiState = profileState,
                            userEmail = userEmail,
                            onEnterEditMode = profileVm::enterEditMode,
                            onCancelEditMode = profileVm::cancelEditMode,
                            onUpdateTheme = profileVm::updateTheme,
                            onSaveProfile = profileVm::updateProfile,
                            onSignOut = { mainViewModel.signOut() },
                            onDismissSavedMessage = profileVm::clearSavedMessage,
                            onClearError = profileVm::clearErrorMessage
                        )
                    }

                    composable(
                        route = Routes.QUIZ_RUNNER,
                        arguments = listOf(navArgument("attemptId") { type = NavType.StringType })
                    ) { entry ->
                        val attemptId = entry.arguments?.getString("attemptId").orEmpty()
                        val quizVm: QuizRunnerViewModel = viewModel(
                            key = "quiz_$attemptId",
                            factory = RepositoryViewModelFactory {
                                QuizRunnerViewModel(attemptId, appContainer.repository)
                            }
                        )
                        val quizState by quizVm.uiState.collectAsStateWithLifecycle()
                        QuizRunnerScreen(
                            uiState = quizState,
                            viewModel = quizVm,
                            onExitToPractice = { navController.popBackStack() },
                            onNavigateHome = {
                                navController.popBackStack(Routes.HOME, inclusive = false)
                            },
                            onSubmitted = { submittedId ->
                                navController.navigate(Routes.resultDetail(submittedId)) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        inclusive = false
                                    }
                                }
                            }
                        )
                    }

                    composable(
                        route = Routes.RESULT_DETAIL,
                        arguments = listOf(navArgument("attemptId") { type = NavType.StringType })
                    ) { entry ->
                        val attemptId = entry.arguments?.getString("attemptId").orEmpty()
                        val detailVm: ResultDetailViewModel = viewModel(
                            key = "detail_$attemptId",
                            factory = RepositoryViewModelFactory {
                                ResultDetailViewModel(attemptId, appContainer.repository)
                            }
                        )
                        val detailState by detailVm.uiState.collectAsStateWithLifecycle()
                        ResultDetailScreen(
                            uiState = detailState,
                            onBack = { navController.popBackStack() },
                            onHome = {
                                navController.popBackStack(Routes.HOME, inclusive = false)
                            },
                            onOpenAnalyzer = {
                                analyzerInitialTab = 0
                                analyzerTabRequestKey++
                                navController.navigate(Routes.ANALYZER) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                }
                            },
                            onRetryAiFeedback = detailVm::retryAiFeedback,
                            onOpenResearch = { sessionId ->
                                researchInitialTab = 0
                                researchViewModel.openSessionById(sessionId)
                                switchTab(Routes.RESEARCH)
                            },
                            onRetakeSameQuiz = { quizId ->
                                coroutineScope.launch {
                                    val newAttempt = appContainer.repository.startOrResumeAttempt(
                                        quizId = quizId,
                                        forceNewRetake = true
                                    )
                                    navController.navigate(Routes.quizRunner(newAttempt.attemptId))
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FedPrepTopSectionBar(
    currentRoute: String,
    onBack: () -> Unit,
    onGoHome: () -> Unit,
    onGoQuiz: () -> Unit,
    onGoResearch: () -> Unit,
    onGoResult: () -> Unit,
    onGoProfile: () -> Unit
) {
    val isHome = currentRoute == Routes.HOME
    val screenTitle = when (currentRoute) {
        Routes.HOME -> "FedPrep AI"
        Routes.PRACTICE -> "Quiz & Practice"
        Routes.RESEARCH -> "Syllabus Research"
        Routes.ANALYZER -> "Result & Progress"
        Routes.PROFILE -> "Student Profile"
        else -> "FedPrep AI"
    }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    if (!isHome) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("topbar_back_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                    Text(
                        text = screenTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(start = if (isHome) 6.dp else 0.dp)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!isHome) {
                        IconButton(
                            onClick = onGoHome,
                            modifier = Modifier.testTag("topbar_home_button")
                        ) {
                            Icon(Icons.Filled.Home, contentDescription = "Go to Home", tint = SkyBlue)
                        }
                    }
                    IconButton(
                        onClick = onGoProfile,
                        modifier = Modifier.testTag("topbar_profile_button")
                    ) {
                        Icon(
                            imageVector = if (currentRoute == Routes.PROFILE) Icons.Filled.Person else Icons.Outlined.Person,
                            contentDescription = "Profile",
                            tint = if (currentRoute == Routes.PROFILE) SkyBlue else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Quick Section Strip: Home | Quiz | Research | Result
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TopSectionChip(
                    label = "Home",
                    icon = Icons.Filled.Home,
                    selected = currentRoute == Routes.HOME,
                    onClick = onGoHome,
                    testTag = "top_section_home"
                )
                TopSectionChip(
                    label = "Quiz",
                    icon = Icons.Filled.Quiz,
                    selected = currentRoute == Routes.PRACTICE,
                    onClick = onGoQuiz,
                    testTag = "top_section_quiz"
                )
                TopSectionChip(
                    label = "Research",
                    icon = Icons.Filled.Search,
                    selected = currentRoute == Routes.RESEARCH,
                    onClick = onGoResearch,
                    testTag = "top_section_research"
                )
                TopSectionChip(
                    label = "Result",
                    icon = Icons.Filled.Analytics,
                    selected = currentRoute == Routes.ANALYZER,
                    onClick = onGoResult,
                    testTag = "top_section_result"
                )
            }
        }
    }
}

@Composable
private fun TopSectionChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) SkyBlue.copy(alpha = 0.20f) else MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, if (selected) SkyBlue else MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) SkyBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) SkyBlue else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
