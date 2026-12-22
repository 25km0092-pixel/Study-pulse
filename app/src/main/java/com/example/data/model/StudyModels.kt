package com.example.data.model

import java.util.Calendar
import java.util.TimeZone

enum class MasteryLevel(val label: String, val sortOrder: Int) {
    LEARNING("Learning", 0),
    REVIEWING("Reviewing", 1),
    MASTERED("Mastered", 2);

    companion object {
        fun fromStored(value: String): MasteryLevel =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: LEARNING
    }
}

enum class QuizDifficulty(val label: String) {
    FOUNDATIONS("Foundations"),
    PRACTICE("Practice"),
    CHALLENGE("Challenge")
}

enum class QuizSourceType(val label: String) {
    TODAY("Today's Topics"),
    SUBJECT("By Subject"),
    CUSTOM("Custom Topic")
}

data class QuizQuestion(
    val id: String,
    val subject: String,
    val topic: String,
    val prompt: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String,
    val isSample: Boolean = true
)

data class QuizAnswerRecord(
    val question: QuizQuestion,
    val selectedIndex: Int
) {
    val isCorrect: Boolean get() = selectedIndex == question.correctIndex
}

data class GeneratedQuiz(
    val title: String,
    val subjectSummary: String,
    val difficulty: QuizDifficulty,
    val questions: List<QuizQuestion>,
    val isSample: Boolean = true
)

data class StudyStats(
    val streakDays: Int = 0,
    val topicsCount: Int = 0,
    val doubtsCount: Int = 0,
    val testsTaken: Int = 0,
    val averageAccuracyPercent: Int = 0,
    val todayQuestionsAnswered: Int = 0,
    val completedToday: Boolean = false
)

object StarterSubjects {
    val suggestions: List<String> = listOf(
        "Mathematics",
        "Physics",
        "Chemistry",
        "Biology",
        "History",
        "Literature",
        "Computer Science",
        "Economics"
    )
}

object StudyDateUtil {
    private const val MILLIS_PER_DAY = 86_400_000L

    fun currentEpochDay(timeMillis: Long = System.currentTimeMillis()): Long {
        val offset = TimeZone.getDefault().getOffset(timeMillis)
        return (timeMillis + offset) / MILLIS_PER_DAY
    }

    fun greetingResourceHint(): GreetingSlot {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when {
            hour < 12 -> GreetingSlot.MORNING
            hour < 17 -> GreetingSlot.AFTERNOON
            else -> GreetingSlot.EVENING
        }
    }

    fun calculateStreakDays(activeEpochDays: Set<Long>, today: Long = currentEpochDay()): Int {
        if (activeEpochDays.isEmpty()) return 0
        val startDay = when {
            activeEpochDays.contains(today) -> today
            activeEpochDays.contains(today - 1) -> today - 1
            else -> return 0
        }
        var streak = 0
        var day = startDay
        while (activeEpochDays.contains(day)) {
            streak++
            day--
        }
        return streak
    }

    enum class GreetingSlot { MORNING, AFTERNOON, EVENING }
}
