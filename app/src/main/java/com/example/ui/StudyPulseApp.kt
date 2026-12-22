package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.QuestionAnswer
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.QuestionAnswer
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.StudyTopicEntity
import com.example.data.model.QuizDifficulty
import com.example.data.model.QuizSourceType
import com.example.ui.screens.DailyTestScreen
import com.example.ui.screens.DoubtSolverScreen
import com.example.ui.screens.LockScreen
import com.example.ui.screens.SettingsSheet
import com.example.ui.screens.SubjectsScreen
import com.example.ui.screens.TodayScreen
import com.example.ui.screens.TopicEditorSheet
import com.example.ui.screens.WebPreviewScreen

private data class NavDestination(
    val tab: AppTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val Destinations = listOf(
    NavDestination(AppTab.TODAY, R.string.nav_today, Icons.Rounded.Today, Icons.Outlined.Today, "nav_today"),
    NavDestination(AppTab.SUBJECTS, R.string.nav_subjects, Icons.Rounded.MenuBook, Icons.Outlined.MenuBook, "nav_subjects"),
    NavDestination(AppTab.DOUBTS, R.string.nav_doubts, Icons.Rounded.QuestionAnswer, Icons.Outlined.QuestionAnswer, "nav_doubts"),
    NavDestination(AppTab.TESTS, R.string.nav_tests, Icons.Rounded.Quiz, Icons.Outlined.Quiz, "nav_tests")
)

@Composable
fun StudyPulseApp(viewModel: StudyViewModel) {
    val lockState by viewModel.lockState.collectAsStateWithLifecycle()

    Crossfade(
        targetState = lockState.isUnlocked,
        label = "lock_transition"
    ) { unlocked ->
        if (!unlocked) {
            LockScreen(
                lockState = lockState,
                onUnlock = viewModel::unlockWithPassword,
                onClearError = viewModel::clearLockError
            )
        } else {
            StudyPulseShell(viewModel = viewModel)
        }
    }
}

@Composable
private fun StudyPulseShell(viewModel: StudyViewModel) {
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val topics by viewModel.topics.collectAsStateWithLifecycle()
    val doubts by viewModel.doubts.collectAsStateWithLifecycle()
    val quizAttempts by viewModel.quizAttempts.collectAsStateWithLifecycle()
    val stats by viewModel.stats.collectAsStateWithLifecycle()
    val dailyGoal by viewModel.dailyGoal.collectAsStateWithLifecycle()
    val showSettings by viewModel.showSettings.collectAsStateWithLifecycle()
    val selectedDoubtSubject by viewModel.selectedDoubtSubject.collectAsStateWithLifecycle()
    val draftDoubtPrompt by viewModel.draftDoubtPrompt.collectAsStateWithLifecycle()
    val isDoubtLoading by viewModel.isDoubtLoading.collectAsStateWithLifecycle()
    val doubtError by viewModel.doubtError.collectAsStateWithLifecycle()
    val quizPhase by viewModel.quizPhase.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    var showTopicEditor by remember { mutableStateOf(false) }
    var editingTopic by remember { mutableStateOf<StudyTopicEntity?>(null) }
    var editorInitialSubject by remember { mutableStateOf("") }
    var showWebPreview by remember { mutableStateOf(false) }

    val availableSubjects = remember(topics) {
        topics.map { it.subject }.distinct().sorted()
    }

    LaunchedEffect(toastMessage) {
        val msg = toastMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeToast()
        }
    }

    if (activeTab != AppTab.TODAY && quizPhase is QuizPhase.Setup && !showSettings && !showTopicEditor) {
        BackHandler { viewModel.selectTab(AppTab.TODAY) }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                    ) {
                        Destinations.forEach { dest ->
                            val selected = activeTab == dest.tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(dest.labelRes),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                },
                                modifier = Modifier.testTag(dest.testTag)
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
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        Destinations.forEach { dest ->
                            val selected = activeTab == dest.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    Crossfade(targetState = activeTab, label = "tab_crossfade") { tab ->
                        when (tab) {
                            AppTab.TODAY -> TodayScreen(
                                stats = stats,
                                dailyGoal = dailyGoal,
                                recentTopics = topics,
                                onStartDailyTest = {
                                    viewModel.startQuiz(
                                        sourceType = QuizSourceType.TODAY,
                                        selectedSubject = null,
                                        customTopic = null,
                                        questionCount = dailyGoal.coerceIn(3, 8),
                                        difficulty = QuizDifficulty.PRACTICE
                                    )
                                },
                                onAddTopic = { prefillSubject ->
                                    editingTopic = null
                                    editorInitialSubject = prefillSubject
                                    showTopicEditor = true
                                },
                                onEditTopic = { topic ->
                                    editingTopic = topic
                                    editorInitialSubject = topic.subject
                                    showTopicEditor = true
                                },
                                onQuizTopic = viewModel::startQuickQuizForTopic,
                                onAskDoubtForTopic = { topic ->
                                    viewModel.jumpToDoubtForTopic(
                                        subject = topic.subject,
                                        question = "Help me understand ${topic.title} step by step."
                                    )
                                },
                                onOpenSettings = viewModel::openSettings
                            )

                            AppTab.SUBJECTS -> SubjectsScreen(
                                topics = topics,
                                onAddTopic = { prefill ->
                                    editingTopic = null
                                    editorInitialSubject = prefill
                                    showTopicEditor = true
                                },
                                onEditTopic = { topic ->
                                    editingTopic = topic
                                    editorInitialSubject = topic.subject
                                    showTopicEditor = true
                                },
                                onChangeMastery = viewModel::setTopicMastery,
                                onDeleteTopic = viewModel::deleteTopic,
                                onQuizTopic = viewModel::startQuickQuizForTopic,
                                onAskDoubt = { topic ->
                                    viewModel.jumpToDoubtForTopic(
                                        subject = topic.subject,
                                        question = "Explain ${topic.title} with a clear example."
                                    )
                                }
                            )

                            AppTab.DOUBTS -> DoubtSolverScreen(
                                messages = doubts,
                                selectedSubject = selectedDoubtSubject,
                                draftPrompt = draftDoubtPrompt,
                                availableSubjects = availableSubjects,
                                isLoading = isDoubtLoading,
                                errorMessage = doubtError,
                                isSampleAiMode = viewModel.isSampleAiMode,
                                onSelectSubject = viewModel::selectDoubtSubject,
                                onDraftChange = viewModel::setDraftDoubtPrompt,
                                onSendDoubt = viewModel::sendDoubt,
                                onClearDoubts = viewModel::clearDoubts,
                                onQuizFromSubject = { subject ->
                                    viewModel.startQuiz(
                                        sourceType = if (availableSubjects.contains(subject)) {
                                            QuizSourceType.SUBJECT
                                        } else {
                                            QuizSourceType.CUSTOM
                                        },
                                        selectedSubject = subject,
                                        customTopic = subject,
                                        questionCount = 5,
                                        difficulty = QuizDifficulty.PRACTICE
                                    )
                                }
                            )

                            AppTab.TESTS -> DailyTestScreen(
                                phase = quizPhase,
                                availableSubjects = availableSubjects,
                                history = quizAttempts,
                                isSampleAiMode = viewModel.isSampleAiMode,
                                onGenerateTest = viewModel::startQuiz,
                                onSelectAnswer = viewModel::selectAnswerOption,
                                onNextQuestion = viewModel::advanceQuizQuestion,
                                onRetryMissed = viewModel::retryMissedQuestions,
                                onBackToSetup = viewModel::resetQuizToSetup,
                                onAskDoubt = viewModel::jumpToDoubtForTopic
                            )
                        }
                    }
                }
            }
        }
    }

    if (showTopicEditor) {
        TopicEditorSheet(
            initialTopic = editingTopic,
            initialSubject = editorInitialSubject,
            onSave = { subject, title, notes, mastery ->
                viewModel.saveTopic(editingTopic, subject, title, notes, mastery)
                showTopicEditor = false
                editingTopic = null
            },
            onDismiss = {
                showTopicEditor = false
                editingTopic = null
            }
        )
    }

    if (showSettings) {
        SettingsSheet(
            dailyGoal = dailyGoal,
            onUpdateDailyGoal = viewModel::updateDailyGoal,
            onChangePassword = viewModel::changePassword,
            onOpenWebPreview = {
                viewModel.closeSettings()
                showWebPreview = true
            },
            onLockNow = viewModel::lockApp,
            onResetData = viewModel::clearAllData,
            onDismiss = viewModel::closeSettings
        )
    }

    if (showWebPreview) {
        WebPreviewScreen(onClose = { showWebPreview = false })
    }
}
