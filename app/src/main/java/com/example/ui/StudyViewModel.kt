package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.StudyRepository
import com.example.data.ai.AiRepository
import com.example.data.local.DoubtMessageEntity
import com.example.data.local.QuizAttemptEntity
import com.example.data.local.StudyPreferences
import com.example.data.local.StudyTopicEntity
import com.example.data.model.GeneratedQuiz
import com.example.data.model.MasteryLevel
import com.example.data.model.QuizAnswerRecord
import com.example.data.model.QuizDifficulty
import com.example.data.model.QuizQuestion
import com.example.data.model.QuizSourceType
import com.example.data.model.StudyDateUtil
import com.example.data.model.StudyStats
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppTab {
    TODAY,
    SUBJECTS,
    DOUBTS,
    TESTS
}

sealed interface QuizPhase {
    data object Setup : QuizPhase
    data object Generating : QuizPhase
    data class Active(
        val quiz: GeneratedQuiz,
        val currentIndex: Int,
        val selectedOptionIndex: Int?,
        val records: List<QuizAnswerRecord>
    ) : QuizPhase
    data class Completed(
        val quiz: GeneratedQuiz,
        val records: List<QuizAnswerRecord>
    ) : QuizPhase
    data class Error(val message: String) : QuizPhase
}

data class LockUiState(
    val isUnlocked: Boolean = false,
    val isChecking: Boolean = false,
    val errorMessage: String? = null
)

class StudyViewModel(
    private val studyRepository: StudyRepository,
    private val aiRepository: AiRepository,
    private val preferences: StudyPreferences
) : ViewModel() {

    val isSampleAiMode: Boolean = aiRepository.isSampleMode

    private val _lockState = MutableStateFlow(LockUiState())
    val lockState: StateFlow<LockUiState> = _lockState.asStateFlow()

    private val _activeTab = MutableStateFlow(AppTab.TODAY)
    val activeTab: StateFlow<AppTab> = _activeTab.asStateFlow()

    private val _showSettings = MutableStateFlow(false)
    val showSettings: StateFlow<Boolean> = _showSettings.asStateFlow()

    private val _selectedDoubtSubject = MutableStateFlow("General")
    val selectedDoubtSubject: StateFlow<String> = _selectedDoubtSubject.asStateFlow()

    private val _isDoubtLoading = MutableStateFlow(false)
    val isDoubtLoading: StateFlow<Boolean> = _isDoubtLoading.asStateFlow()

    private val _doubtError = MutableStateFlow<String?>(null)
    val doubtError: StateFlow<String?> = _doubtError.asStateFlow()

    private val _quizPhase = MutableStateFlow<QuizPhase>(QuizPhase.Setup)
    val quizPhase: StateFlow<QuizPhase> = _quizPhase.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _draftDoubtPrompt = MutableStateFlow("")
    val draftDoubtPrompt: StateFlow<String> = _draftDoubtPrompt.asStateFlow()

    val topics: StateFlow<List<StudyTopicEntity>> = studyRepository.observeTopics()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val doubts: StateFlow<List<DoubtMessageEntity>> = studyRepository.observeDoubts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val quizAttempts: StateFlow<List<QuizAttemptEntity>> = studyRepository.observeQuizAttempts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val dailyGoal: StateFlow<Int> = preferences.dailyGoalFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), StudyPreferences.DEFAULT_DAILY_GOAL)

    val stats: StateFlow<StudyStats> = combine(topics, doubts, quizAttempts) { topicList, doubtList, attemptList ->
        val today = StudyDateUtil.currentEpochDay()
        val activeDays = buildSet {
            topicList.forEach { add(it.studiedEpochDay) }
            attemptList.forEach { add(it.epochDay) }
        }
        val todayAttempts = attemptList.filter { it.epochDay == today }
        val totalQ = attemptList.sumOf { it.totalQuestions }
        val totalCorrect = attemptList.sumOf { it.correctCount }
        val avgPct = if (totalQ > 0) ((totalCorrect * 100.0) / totalQ).toInt() else 0

        StudyStats(
            streakDays = StudyDateUtil.calculateStreakDays(activeDays, today),
            topicsCount = topicList.size,
            doubtsCount = doubtList.count { it.isUser },
            testsTaken = attemptList.size,
            averageAccuracyPercent = avgPct,
            todayQuestionsAnswered = todayAttempts.sumOf { it.totalQuestions },
            completedToday = todayAttempts.isNotEmpty()
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), StudyStats())

    init {
        viewModelScope.launch {
            preferences.ensurePasswordInitialized()
        }
    }

    // --- Lock & Settings ---

    fun unlockWithPassword(password: String) {
        if (password.isBlank()) {
            _lockState.value = _lockState.value.copy(errorMessage = "Please enter your password.")
            return
        }
        viewModelScope.launch {
            _lockState.value = _lockState.value.copy(isChecking = true, errorMessage = null)
            val valid = try {
                preferences.verifyPassword(password)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                false
            }
            _lockState.value = if (valid) {
                LockUiState(isUnlocked = true, isChecking = false, errorMessage = null)
            } else {
                LockUiState(isUnlocked = false, isChecking = false, errorMessage = "Incorrect password. Please try again.")
            }
        }
    }

    fun clearLockError() {
        _lockState.value = _lockState.value.copy(errorMessage = null)
    }

    fun lockApp() {
        _showSettings.value = false
        _lockState.value = LockUiState(isUnlocked = false, isChecking = false, errorMessage = null)
    }

    fun openSettings() {
        _showSettings.value = true
    }

    fun closeSettings() {
        _showSettings.value = false
    }

    fun updateDailyGoal(goal: Int) {
        viewModelScope.launch {
            preferences.setDailyGoal(goal)
            _toastMessage.value = "Daily goal updated to $goal questions"
        }
    }

    fun changePassword(
        currentPassword: String,
        newPassword: String,
        onResult: (Result<Unit>) -> Unit
    ) {
        viewModelScope.launch {
            val result = preferences.updatePassword(currentPassword, newPassword)
            if (result.isSuccess) {
                _toastMessage.value = "Study password updated"
            }
            onResult(result)
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            studyRepository.clearAllStudyData()
            _quizPhase.value = QuizPhase.Setup
            _showSettings.value = false
            _toastMessage.value = "All study data cleared"
        }
    }

    // --- Navigation ---

    fun selectTab(tab: AppTab) {
        _activeTab.value = tab
    }

    fun consumeToast() {
        _toastMessage.value = null
    }

    fun setDraftDoubtPrompt(prompt: String) {
        _draftDoubtPrompt.value = prompt
    }

    fun jumpToDoubtForTopic(subject: String, question: String) {
        _selectedDoubtSubject.value = subject.ifBlank { "General" }
        _draftDoubtPrompt.value = question
        _activeTab.value = AppTab.DOUBTS
    }

    // --- Topics ---

    fun saveTopic(
        existing: StudyTopicEntity?,
        subject: String,
        title: String,
        notes: String,
        mastery: MasteryLevel
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            if (existing == null) {
                studyRepository.addTopic(subject, title, notes, mastery)
                _toastMessage.value = "Logged \"$title\""
            } else {
                studyRepository.updateTopic(existing, subject, title, notes, mastery)
                _toastMessage.value = "Updated \"$title\""
            }
        }
    }

    fun setTopicMastery(topic: StudyTopicEntity, mastery: MasteryLevel) {
        viewModelScope.launch {
            studyRepository.updateMastery(topic, mastery)
        }
    }

    fun deleteTopic(topic: StudyTopicEntity) {
        viewModelScope.launch {
            studyRepository.deleteTopic(topic)
            _toastMessage.value = "Removed \"${topic.title}\""
        }
    }

    // --- Doubt Solver ---

    fun selectDoubtSubject(subject: String) {
        _selectedDoubtSubject.value = subject
    }

    fun sendDoubt(question: String, attachmentUri: String?) {
        val cleaned = question.trim()
        if (cleaned.isEmpty() && attachmentUri == null) return
        val effectiveQuestion = cleaned.ifEmpty { "Please help explain the attached study photo." }
        val subject = _selectedDoubtSubject.value
        _doubtError.value = null
        _draftDoubtPrompt.value = ""

        viewModelScope.launch {
            _isDoubtLoading.value = true
            try {
                studyRepository.addDoubtMessage(
                    subject = subject,
                    isUser = true,
                    text = effectiveQuestion,
                    attachmentUri = attachmentUri,
                    isSampleAi = false
                )

                val relatedNotes = topics.value
                    .firstOrNull {
                        it.subject.equals(subject, ignoreCase = true) ||
                            effectiveQuestion.contains(it.title, ignoreCase = true)
                    }?.notes

                val reply = aiRepository.askDoubt(
                    question = effectiveQuestion,
                    subject = subject,
                    hasImageAttachment = attachmentUri != null,
                    relatedNotes = relatedNotes
                )

                studyRepository.addDoubtMessage(
                    subject = subject,
                    isUser = false,
                    text = reply,
                    attachmentUri = null,
                    isSampleAi = aiRepository.isSampleMode
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _doubtError.value = e.localizedMessage ?: "Couldn't generate a response. Please try again."
            } finally {
                _isDoubtLoading.value = false
            }
        }
    }

    fun clearDoubts() {
        viewModelScope.launch {
            studyRepository.clearDoubts()
            _toastMessage.value = "Doubt history cleared"
        }
    }

    // --- Daily Tests ---

    fun startQuiz(
        sourceType: QuizSourceType,
        selectedSubject: String?,
        customTopic: String?,
        questionCount: Int,
        difficulty: QuizDifficulty
    ) {
        val allTopics = topics.value
        val today = StudyDateUtil.currentEpochDay()
        val chosenTopics = when (sourceType) {
            QuizSourceType.TODAY -> {
                val todays = allTopics.filter { it.studiedEpochDay == today }
                if (todays.isNotEmpty()) todays else allTopics.take(5)
            }
            QuizSourceType.SUBJECT -> {
                if (!selectedSubject.isNullOrBlank()) {
                    allTopics.filter { it.subject.equals(selectedSubject, ignoreCase = true) }
                } else allTopics.take(5)
            }
            QuizSourceType.CUSTOM -> emptyList()
        }

        val quizTitle = when (sourceType) {
            QuizSourceType.TODAY -> "Today's Recall Check"
            QuizSourceType.SUBJECT -> "${selectedSubject ?: "Subject"} Practice"
            QuizSourceType.CUSTOM -> customTopic?.trim()?.ifBlank { "Custom Practice" } ?: "Custom Practice"
        }

        _activeTab.value = AppTab.TESTS
        _quizPhase.value = QuizPhase.Generating

        viewModelScope.launch {
            try {
                val quiz = aiRepository.generateDailyTest(
                    title = quizTitle,
                    topics = chosenTopics,
                    customTopic = customTopic,
                    questionCount = questionCount,
                    difficulty = difficulty
                )
                _quizPhase.value = QuizPhase.Active(
                    quiz = quiz,
                    currentIndex = 0,
                    selectedOptionIndex = null,
                    records = emptyList()
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _quizPhase.value = QuizPhase.Error(
                    e.localizedMessage ?: "Failed to build test. Please try again."
                )
            }
        }
    }

    fun startQuickQuizForTopic(topic: StudyTopicEntity) {
        _activeTab.value = AppTab.TESTS
        _quizPhase.value = QuizPhase.Generating
        viewModelScope.launch {
            try {
                val quiz = aiRepository.generateDailyTest(
                    title = "Quick Check: ${topic.title}",
                    topics = listOf(topic),
                    customTopic = null,
                    questionCount = 3,
                    difficulty = QuizDifficulty.PRACTICE
                )
                _quizPhase.value = QuizPhase.Active(
                    quiz = quiz,
                    currentIndex = 0,
                    selectedOptionIndex = null,
                    records = emptyList()
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _quizPhase.value = QuizPhase.Error(e.localizedMessage ?: "Failed to generate quiz.")
            }
        }
    }

    fun selectAnswerOption(optionIndex: Int) {
        val current = _quizPhase.value as? QuizPhase.Active ?: return
        if (current.selectedOptionIndex != null) return
        val question = current.quiz.questions[current.currentIndex]
        val updatedRecords = current.records + QuizAnswerRecord(question, optionIndex)
        _quizPhase.value = current.copy(
            selectedOptionIndex = optionIndex,
            records = updatedRecords
        )
    }

    fun advanceQuizQuestion() {
        val current = _quizPhase.value as? QuizPhase.Active ?: return
        if (current.selectedOptionIndex == null) return
        val nextIndex = current.currentIndex + 1
        if (nextIndex < current.quiz.questions.size) {
            _quizPhase.value = current.copy(
                currentIndex = nextIndex,
                selectedOptionIndex = null
            )
        } else {
            val correctCount = current.records.count { it.isCorrect }
            _quizPhase.value = QuizPhase.Completed(
                quiz = current.quiz,
                records = current.records
            )
            viewModelScope.launch {
                studyRepository.recordQuizAttempt(
                    title = current.quiz.title,
                    subjectSummary = current.quiz.subjectSummary,
                    difficulty = current.quiz.difficulty.label,
                    totalQuestions = current.records.size,
                    correctCount = correctCount
                )
            }
        }
    }

    fun retryMissedQuestions(records: List<QuizAnswerRecord>, originalQuiz: GeneratedQuiz) {
        val missed: List<QuizQuestion> = records.filter { !it.isCorrect }.map { it.question }
        if (missed.isEmpty()) {
            _quizPhase.value = QuizPhase.Setup
            return
        }
        val retryQuiz = originalQuiz.copy(
            title = "Retry: ${originalQuiz.title}",
            questions = missed
        )
        _quizPhase.value = QuizPhase.Active(
            quiz = retryQuiz,
            currentIndex = 0,
            selectedOptionIndex = null,
            records = emptyList()
        )
    }

    fun resetQuizToSetup() {
        _quizPhase.value = QuizPhase.Setup
    }
}
