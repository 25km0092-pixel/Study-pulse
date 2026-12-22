package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.QuestionAnswer
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.QuizAttemptEntity
import com.example.data.model.GeneratedQuiz
import com.example.data.model.QuizAnswerRecord
import com.example.data.model.QuizDifficulty
import com.example.data.model.QuizSourceType
import com.example.ui.QuizPhase
import com.example.ui.components.SampleAiNoticeBanner
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DailyTestScreen(
    phase: QuizPhase,
    availableSubjects: List<String>,
    history: List<QuizAttemptEntity>,
    isSampleAiMode: Boolean,
    onGenerateTest: (QuizSourceType, String?, String?, Int, QuizDifficulty) -> Unit,
    onSelectAnswer: (Int) -> Unit,
    onNextQuestion: () -> Unit,
    onRetryMissed: (List<QuizAnswerRecord>, GeneratedQuiz) -> Unit,
    onBackToSetup: () -> Unit,
    onAskDoubt: (String, String) -> Unit
) {
    if (phase !is QuizPhase.Setup) {
        BackHandler { onBackToSetup() }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        when (phase) {
            is QuizPhase.Setup -> TestSetupContent(
                availableSubjects = availableSubjects,
                history = history,
                isSampleAiMode = isSampleAiMode,
                onGenerateTest = onGenerateTest
            )
            is QuizPhase.Generating -> GeneratingQuizContent()
            is QuizPhase.Active -> ActiveQuizContent(
                phase = phase,
                onSelectAnswer = onSelectAnswer,
                onNextQuestion = onNextQuestion,
                onExit = onBackToSetup,
                onAskDoubt = onAskDoubt
            )
            is QuizPhase.Completed -> CompletedQuizContent(
                quiz = phase.quiz,
                records = phase.records,
                onRetryMissed = { onRetryMissed(phase.records, phase.quiz) },
                onDone = onBackToSetup,
                onAskDoubt = onAskDoubt
            )
            is QuizPhase.Error -> ErrorQuizContent(
                message = phase.message,
                onBack = onBackToSetup
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TestSetupContent(
    availableSubjects: List<String>,
    history: List<QuizAttemptEntity>,
    isSampleAiMode: Boolean,
    onGenerateTest: (QuizSourceType, String?, String?, Int, QuizDifficulty) -> Unit
) {
    var sourceType by rememberSaveable { mutableStateOf(QuizSourceType.TODAY) }
    var selectedSubject by rememberSaveable { mutableStateOf(availableSubjects.firstOrNull().orEmpty()) }
    var customTopic by rememberSaveable { mutableStateOf("") }
    var questionCount by rememberSaveable { mutableIntStateOf(5) }
    var difficulty by rememberSaveable { mutableStateOf(QuizDifficulty.PRACTICE) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 680.dp),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.tests_title),
                    style = MaterialTheme.typography.headlineLarge
                )
                Text(
                    text = stringResource(R.string.tests_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (isSampleAiMode) {
            item { SampleAiNoticeBanner() }
        }

        // Builder card
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("What should we test?", style = MaterialTheme.typography.titleSmall)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            QuizSourceType.entries.forEach { type ->
                                FilterChip(
                                    selected = sourceType == type,
                                    onClick = { sourceType = type },
                                    label = { Text(type.label) },
                                    modifier = Modifier.testTag("quiz_source_${type.name.lowercase()}")
                                )
                            }
                        }
                    }

                    if (sourceType == QuizSourceType.SUBJECT && availableSubjects.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Choose Subject", style = MaterialTheme.typography.titleSmall)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                availableSubjects.forEach { subject ->
                                    FilterChip(
                                        selected = selectedSubject == subject,
                                        onClick = { selectedSubject = subject },
                                        label = { Text(subject) }
                                    )
                                }
                            }
                        }
                    } else if (sourceType == QuizSourceType.CUSTOM) {
                        OutlinedTextField(
                            value = customTopic,
                            onValueChange = { customTopic = it },
                            label = { Text("Enter topic to practice") },
                            placeholder = { Text("e.g., Newton's Second Law, World War II") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("quiz_custom_topic_input")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Questions", style = MaterialTheme.typography.titleSmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(3, 5, 8).forEach { count ->
                                    FilterChip(
                                        selected = questionCount == count,
                                        onClick = { questionCount = count },
                                        label = { Text("$count") }
                                    )
                                }
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Difficulty", style = MaterialTheme.typography.titleSmall)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            QuizDifficulty.entries.forEach { level ->
                                FilterChip(
                                    selected = difficulty == level,
                                    onClick = { difficulty = level },
                                    label = { Text(level.label) }
                                )
                            }
                        }
                    }

                    Button(
                        onClick = {
                            onGenerateTest(
                                sourceType,
                                selectedSubject.ifBlank { availableSubjects.firstOrNull() },
                                customTopic,
                                questionCount,
                                difficulty
                            )
                        },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("generate_test_button")
                    ) {
                        Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.tests_generate_button))
                    }
                }
            }
        }

        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    Icons.Outlined.History,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = stringResource(R.string.tests_history_title),
                    style = MaterialTheme.typography.headlineSmall
                )
            }
        }

        if (history.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.tests_history_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }
        } else {
            items(history.take(10), key = { it.id }) { attempt ->
                val pct = if (attempt.totalQuestions > 0) {
                    ((attempt.correctCount * 100.0) / attempt.totalQuestions).toInt()
                } else 0
                val formattedDate = SimpleDateFormat("MMM d • h:mm a", Locale.getDefault())
                    .format(Date(attempt.createdAtMillis))

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(attempt.title, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "${attempt.subjectSummary} • ${attempt.difficulty} • $formattedDate",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (pct >= 70) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = "${attempt.correctCount}/${attempt.totalQuestions}",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (pct >= 70) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun GeneratingQuizContent() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        CircularProgressIndicator(modifier = Modifier.size(44.dp))
        Spacer(Modifier.height(20.dp))
        Text(
            text = "Building your daily test…",
            style = MaterialTheme.typography.headlineSmall
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Crafting recall questions from your selected topics.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun ActiveQuizContent(
    phase: QuizPhase.Active,
    onSelectAnswer: (Int) -> Unit,
    onNextQuestion: () -> Unit,
    onExit: () -> Unit,
    onAskDoubt: (String, String) -> Unit
) {
    val question = phase.quiz.questions[phase.currentIndex]
    val total = phase.quiz.questions.size
    val progress = (phase.currentIndex + 1).toFloat() / total.coerceAtLeast(1)
    val answered = phase.selectedOptionIndex != null

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 680.dp),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(onClick = onExit) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Exit test")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(phase.quiz.title, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Question ${phase.currentIndex + 1} of $total • ${question.subject}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp))
            )
        }

        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = question.prompt,
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.padding(20.dp)
                )
            }
        }

        items(question.options.size) { index ->
            val letter = ('A' + index).toString()
            val isSelected = phase.selectedOptionIndex == index
            val isCorrect = index == question.correctIndex

            val containerColor = when {
                !answered -> MaterialTheme.colorScheme.surfaceContainerLowest
                isCorrect -> MaterialTheme.colorScheme.primaryContainer
                isSelected && !isCorrect -> MaterialTheme.colorScheme.errorContainer
                else -> MaterialTheme.colorScheme.surfaceContainerLowest
            }
            val borderColor = when {
                !answered -> MaterialTheme.colorScheme.outline
                isCorrect -> MaterialTheme.colorScheme.primary
                isSelected && !isCorrect -> MaterialTheme.colorScheme.error
                else -> MaterialTheme.colorScheme.outlineVariant
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = containerColor,
                border = BorderStroke(if (answered && (isCorrect || isSelected)) 2.dp else 1.dp, borderColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = !answered) { onSelectAnswer(index) }
                    .testTag("quiz_option_$index")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(letter, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    Text(
                        text = question.options[index],
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    if (answered && isCorrect) {
                        Icon(
                            Icons.Outlined.CheckCircle,
                            contentDescription = "Correct answer",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    } else if (answered && isSelected && !isCorrect) {
                        Icon(
                            Icons.Outlined.ErrorOutline,
                            contentDescription = "Incorrect answer",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }

        item {
            AnimatedVisibility(visible = answered) {
                val gotItRight = phase.selectedOptionIndex == question.correctIndex
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (gotItRight) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (gotItRight) "Great recall!" else "Key takeaway",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = question.explanation,
                            style = MaterialTheme.typography.bodySmall
                        )
                        if (!gotItRight) {
                            TextButton(
                                onClick = {
                                    onAskDoubt(question.subject, "Can you explain this question: ${question.prompt}")
                                },
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Icon(Icons.Outlined.QuestionAnswer, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Ask Doubt Solver")
                            }
                        }
                    }
                }
            }
        }

        item {
            if (answered) {
                Button(
                    onClick = onNextQuestion,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("quiz_next_button")
                ) {
                    Text(
                        stringResource(
                            if (phase.currentIndex == total - 1) R.string.tests_finish_test
                            else R.string.tests_next_question
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun CompletedQuizContent(
    quiz: GeneratedQuiz,
    records: List<QuizAnswerRecord>,
    onRetryMissed: () -> Unit,
    onDone: () -> Unit,
    onAskDoubt: (String, String) -> Unit
) {
    val total = records.size
    val correct = records.count { it.isCorrect }
    val missed = records.filter { !it.isCorrect }
    val accuracy = if (total > 0) ((correct * 100.0) / total).toInt() else 0

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 680.dp),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Image(
                painter = painterResource(id = R.drawable.img_quiz_celebration),
                contentDescription = "Quiz completion celebration artwork",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .clip(RoundedCornerShape(24.dp))
            )
        }

        item {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "$correct / $total",
                    style = MaterialTheme.typography.displayLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "$accuracy% accuracy • ${quiz.title}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (missed.isNotEmpty()) {
                    OutlinedButton(
                        onClick = onRetryMissed,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("retry_missed_button")
                    ) {
                        Text(stringResource(R.string.tests_retry_weak))
                    }
                }
                Button(
                    onClick = onDone,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("quiz_done_button")
                ) {
                    Text(stringResource(R.string.tests_done))
                }
            }
        }

        if (missed.isNotEmpty()) {
            item {
                Text(
                    text = "Review Missed (${missed.size})",
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            items(missed, key = { it.question.id }) { record ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(record.question.prompt, style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Correct: ${record.question.options[record.question.correctIndex]}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = record.question.explanation,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TextButton(
                            onClick = {
                                onAskDoubt(record.question.subject, "Help me understand: ${record.question.prompt}")
                            },
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text("Ask Doubt Solver")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ErrorQuizContent(
    message: String,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            Icons.Outlined.ErrorOutline,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(44.dp)
        )
        Spacer(Modifier.height(12.dp))
        Text(message, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
        Spacer(Modifier.height(16.dp))
        Button(onClick = onBack, shape = RoundedCornerShape(14.dp)) {
            Text(stringResource(R.string.tests_done))
        }
    }
}
