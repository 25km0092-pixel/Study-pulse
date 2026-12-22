package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "study_topics")
data class StudyTopicEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val subject: String,
    val title: String,
    val notes: String,
    val mastery: String,
    val studiedEpochDay: Long,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

@Entity(tableName = "doubt_messages")
data class DoubtMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val subject: String,
    val isUser: Boolean,
    val text: String,
    val attachmentUri: String? = null,
    val isSampleAi: Boolean = false,
    val createdAtMillis: Long
)

@Entity(tableName = "quiz_attempts")
data class QuizAttemptEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val subjectSummary: String,
    val difficulty: String,
    val totalQuestions: Int,
    val correctCount: Int,
    val epochDay: Long,
    val createdAtMillis: Long
)
