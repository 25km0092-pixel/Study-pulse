package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface StudyDao {
    // Topics
    @Query("SELECT * FROM study_topics ORDER BY updatedAtMillis DESC")
    fun observeTopics(): Flow<List<StudyTopicEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTopic(topic: StudyTopicEntity): Long

    @Update
    suspend fun updateTopic(topic: StudyTopicEntity)

    @Delete
    suspend fun deleteTopic(topic: StudyTopicEntity)

    // Doubts
    @Query("SELECT * FROM doubt_messages ORDER BY createdAtMillis ASC, id ASC")
    fun observeDoubts(): Flow<List<DoubtMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDoubt(message: DoubtMessageEntity): Long

    @Query("DELETE FROM doubt_messages")
    suspend fun clearDoubts()

    // Quizzes
    @Query("SELECT * FROM quiz_attempts ORDER BY createdAtMillis DESC")
    fun observeQuizAttempts(): Flow<List<QuizAttemptEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuizAttempt(attempt: QuizAttemptEntity): Long

    // Reset all
    @Query("DELETE FROM study_topics")
    suspend fun clearTopics()

    @Query("DELETE FROM quiz_attempts")
    suspend fun clearQuizAttempts()
}
