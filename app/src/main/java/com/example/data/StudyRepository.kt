package com.example.data

import com.example.data.local.DoubtMessageEntity
import com.example.data.local.QuizAttemptEntity
import com.example.data.local.StudyDao
import com.example.data.local.StudyTopicEntity
import com.example.data.model.MasteryLevel
import com.example.data.model.StudyDateUtil
import kotlinx.coroutines.flow.Flow

class StudyRepository(private val dao: StudyDao) {

    fun observeTopics(): Flow<List<StudyTopicEntity>> = dao.observeTopics()
    fun observeDoubts(): Flow<List<DoubtMessageEntity>> = dao.observeDoubts()
    fun observeQuizAttempts(): Flow<List<QuizAttemptEntity>> = dao.observeQuizAttempts()

    suspend fun addTopic(
        subject: String,
        title: String,
        notes: String,
        mastery: MasteryLevel = MasteryLevel.LEARNING
    ): Long {
        val now = System.currentTimeMillis()
        val entity = StudyTopicEntity(
            subject = subject.trim().ifBlank { "General" },
            title = title.trim(),
            notes = notes.trim(),
            mastery = mastery.name,
            studiedEpochDay = StudyDateUtil.currentEpochDay(now),
            createdAtMillis = now,
            updatedAtMillis = now
        )
        return dao.insertTopic(entity)
    }

    suspend fun updateTopic(
        existing: StudyTopicEntity,
        subject: String,
        title: String,
        notes: String,
        mastery: MasteryLevel
    ) {
        val now = System.currentTimeMillis()
        dao.updateTopic(
            existing.copy(
                subject = subject.trim().ifBlank { "General" },
                title = title.trim(),
                notes = notes.trim(),
                mastery = mastery.name,
                studiedEpochDay = StudyDateUtil.currentEpochDay(now),
                updatedAtMillis = now
            )
        )
    }

    suspend fun updateMastery(existing: StudyTopicEntity, mastery: MasteryLevel) {
        val now = System.currentTimeMillis()
        dao.updateTopic(
            existing.copy(
                mastery = mastery.name,
                updatedAtMillis = now
            )
        )
    }

    suspend fun deleteTopic(topic: StudyTopicEntity) {
        dao.deleteTopic(topic)
    }

    suspend fun addDoubtMessage(
        subject: String,
        isUser: Boolean,
        text: String,
        attachmentUri: String? = null,
        isSampleAi: Boolean = false
    ): Long {
        val entity = DoubtMessageEntity(
            subject = subject.trim().ifBlank { "General" },
            isUser = isUser,
            text = text.trim(),
            attachmentUri = attachmentUri,
            isSampleAi = isSampleAi,
            createdAtMillis = System.currentTimeMillis()
        )
        return dao.insertDoubt(entity)
    }

    suspend fun clearDoubts() = dao.clearDoubts()

    suspend fun recordQuizAttempt(
        title: String,
        subjectSummary: String,
        difficulty: String,
        totalQuestions: Int,
        correctCount: Int
    ): Long {
        val now = System.currentTimeMillis()
        return dao.insertQuizAttempt(
            QuizAttemptEntity(
                title = title,
                subjectSummary = subjectSummary,
                difficulty = difficulty,
                totalQuestions = totalQuestions,
                correctCount = correctCount,
                epochDay = StudyDateUtil.currentEpochDay(now),
                createdAtMillis = now
            )
        )
    }

    suspend fun clearAllStudyData() {
        dao.clearTopics()
        dao.clearDoubts()
        dao.clearQuizAttempts()
    }
}
