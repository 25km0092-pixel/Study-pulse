package com.example.data.ai

import com.example.data.local.StudyTopicEntity
import com.example.data.model.GeneratedQuiz
import com.example.data.model.QuizDifficulty
import com.example.data.model.QuizQuestion
import kotlinx.coroutines.delay
import java.util.UUID

/**
 * Single AI boundary for StudyPulse.
 *
 * Currently backed by [PlaceholderAiRepository] because Firebase AI Logic setup
 * has not been enabled yet. Once Firebase is provisioned, swap in a
 * `FirebaseAiRepository` implementation without changing ViewModels or UI.
 */
interface AiRepository {
    val isSampleMode: Boolean

    suspend fun askDoubt(
        question: String,
        subject: String,
        hasImageAttachment: Boolean,
        relatedNotes: String?
    ): String

    suspend fun generateDailyTest(
        title: String,
        topics: List<StudyTopicEntity>,
        customTopic: String?,
        questionCount: Int,
        difficulty: QuizDifficulty
    ): GeneratedQuiz
}

/**
 * Clearly labeled offline sample implementation used while Firebase AI Logic is
 * not yet connected. Never calls external APIs or embeds API keys.
 */
class PlaceholderAiRepository : AiRepository {
    override val isSampleMode: Boolean = true

    override suspend fun askDoubt(
        question: String,
        subject: String,
        hasImageAttachment: Boolean,
        relatedNotes: String?
    ): String {
        delay(550L)
        val cleanSubject = subject.ifBlank { "General Study" }
        val topicSnippet = question.trim().take(90)
        val imageNote = if (hasImageAttachment) {
            "\n• Note: Photo attached. Live image reading activates when Firebase AI Logic is connected."
        } else ""
        val notesContext = if (!relatedNotes.isNullOrBlank()) {
            "\n\nFrom your saved notes:\n\"${relatedNotes.trim().take(160)}\""
        } else ""

        return buildString {
            append("[Sample AI Response — Connect Firebase for live Gemini tutoring]\n\n")
            append("Subject focus: $cleanSubject\n")
            append("Question reviewed: \"$topicSnippet\"\n\n")
            append("Step-by-step study approach:\n")
            append("1. Identify the core concept or formula behind the question.\n")
            append("2. Break down the given information and what needs to be solved.\n")
            append("3. Write one worked example, then check units, logic, or edge cases.\n")
            append("4. Summarize the key takeaway in one sentence to lock it into memory.")
            append(imageNote)
            append(notesContext)
            append("\n\nTip: Try tapping \"Quiz Me\" on this topic to turn it into active recall.")
        }
    }

    override suspend fun generateDailyTest(
        title: String,
        topics: List<StudyTopicEntity>,
        customTopic: String?,
        questionCount: Int,
        difficulty: QuizDifficulty
    ): GeneratedQuiz {
        delay(650L)
        val safeCount = questionCount.coerceIn(3, 8)
        val sourceTopics = when {
            topics.isNotEmpty() -> topics
            !customTopic.isNullOrBlank() -> listOf(
                StudyTopicEntity(
                    subject = customTopic.trim().take(24),
                    title = customTopic.trim(),
                    notes = "",
                    mastery = "LEARNING",
                    studiedEpochDay = 0L,
                    createdAtMillis = 0L,
                    updatedAtMillis = 0L
                )
            )
            else -> listOf(
                StudyTopicEntity(
                    subject = "Study Skills",
                    title = "Active Recall & Spaced Repetition",
                    notes = "Testing yourself strengthens memory far more than passive rereading.",
                    mastery = "LEARNING",
                    studiedEpochDay = 0L,
                    createdAtMillis = 0L,
                    updatedAtMillis = 0L
                )
            )
        }

        val subjectSummary = sourceTopics.map { it.subject }.distinct().take(2).joinToString(" • ")
        val questions = (0 until safeCount).map { idx ->
            val topic = sourceTopics[idx % sourceTopics.size]
            buildSampleQuestion(index = idx, topic = topic, difficulty = difficulty)
        }

        return GeneratedQuiz(
            title = title,
            subjectSummary = subjectSummary.ifBlank { "Mixed Study" },
            difficulty = difficulty,
            questions = questions,
            isSample = true
        )
    }

    private fun buildSampleQuestion(
        index: Int,
        topic: StudyTopicEntity,
        difficulty: QuizDifficulty
    ): QuizQuestion {
        val id = UUID.randomUUID().toString()
        val label = topic.title.ifBlank { topic.subject }
        val diffTag = when (difficulty) {
            QuizDifficulty.FOUNDATIONS -> "foundational"
            QuizDifficulty.PRACTICE -> "applied"
            QuizDifficulty.CHALLENGE -> "deeper"
        }
        val snippet = topic.notes.trim().take(70)
        return when (index % 5) {
            0 -> QuizQuestion(
                id = id,
                subject = topic.subject,
                topic = label,
                prompt = "[Sample] Which habit helps build the strongest $diffTag recall for \"$label\"?",
                options = listOf(
                    "Explaining the idea in your own words without looking at notes",
                    "Highlighting every line while rereading once",
                    "Skipping straight to the final summary before practicing",
                    "Copying definitions verbatim without examples"
                ),
                correctIndex = 0,
                explanation = "Active retrieval—explaining \"$label\" from memory—strengthens neural pathways much better than passive rereading."
            )
            1 -> QuizQuestion(
                id = id,
                subject = topic.subject,
                topic = label,
                prompt = "[Sample] When revising \"$label\" in ${topic.subject}, what should you review first?",
                options = listOf(
                    "Only the easiest examples you already memorized",
                    "Core principles and the exact step where you hesitated",
                    "Unrelated chapters to stay busy",
                    "Formatted headings without checking details"
                ),
                correctIndex = 1,
                explanation = "Focusing on core principles and weak spots turns short study sessions into measurable mastery."
            )
            2 -> QuizQuestion(
                id = id,
                subject = topic.subject,
                topic = label,
                prompt = if (snippet.isNotEmpty()) {
                    "[Sample] Your notes for \"$label\" mention: \"$snippet\". What is the best next check?"
                } else {
                    "[Sample] After finishing a first pass on \"$label\", what confirms true understanding?"
                },
                options = listOf(
                    "Recognizing the topic title when you see it",
                    "Reading faster on the second attempt",
                    "Solving a fresh problem or example without hints",
                    "Closing your notebook immediately after reading"
                ),
                correctIndex = 2,
                explanation = "Solving an unseen problem without hints proves you can transfer \"$label\" instead of only recognizing keywords."
            )
            3 -> QuizQuestion(
                id = id,
                subject = topic.subject,
                topic = label,
                prompt = "[Sample] Which spacing schedule best locks \"$label\" into long-term memory?",
                options = listOf(
                    "Cramming it five times in one night, then never again",
                    "Reviewing after 1 day, 3 days, and 1 week with quick tests",
                    "Waiting until exam morning to open it",
                    "Reading notes passively with music on every hour"
                ),
                correctIndex = 1,
                explanation = "Spaced repetition with daily self-checks interrupts forgetting right when memory begins to fade."
            )
            else -> QuizQuestion(
                id = id,
                subject = topic.subject,
                topic = label,
                prompt = "[Sample] If you get a $diffTag question wrong on \"$label\", what is the highest-value response?",
                options = listOf(
                    "Ignore it and move to a different subject",
                    "Memorize only the answer letter",
                    "Ask why the right choice works and re-test yourself tomorrow",
                    "Restart the entire textbook from page one"
                ),
                correctIndex = 2,
                explanation = "Turning each mistake into a quick explanation and re-testing the next day closes knowledge gaps permanently."
            )
        }
    }
}
