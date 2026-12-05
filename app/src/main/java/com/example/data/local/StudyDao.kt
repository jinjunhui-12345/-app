package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface StudyDao {
  @Query("SELECT * FROM wrong_questions ORDER BY updatedAtMillis DESC")
  fun observeWrongQuestions(): Flow<List<WrongQuestionEntity>>

  @Query("SELECT * FROM wrong_questions WHERE questionId = :questionId LIMIT 1")
  suspend fun getWrongQuestionById(questionId: String): WrongQuestionEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertWrongQuestion(entity: WrongQuestionEntity)

  @Query("UPDATE wrong_questions SET mastered = :mastered, updatedAtMillis = :updatedAtMillis WHERE questionId = :questionId")
  suspend fun updateWrongMastered(questionId: String, mastered: Boolean, updatedAtMillis: Long)

  @Query("DELETE FROM wrong_questions WHERE questionId = :questionId")
  suspend fun deleteWrongQuestion(questionId: String)

  @Query("SELECT * FROM quiz_sessions ORDER BY createdAtMillis DESC")
  fun observeQuizSessions(): Flow<List<QuizSessionEntity>>

  @Insert
  suspend fun insertQuizSession(entity: QuizSessionEntity)

  @Query("DELETE FROM quiz_sessions WHERE id = :sessionId")
  suspend fun deleteQuizSession(sessionId: Long)

  @Query("SELECT * FROM chapter_stats ORDER BY chapterIndex ASC")
  fun observeChapterStats(): Flow<List<ChapterStatEntity>>

  @Query("SELECT * FROM chapter_stats WHERE chapterIndex = :chapterIndex LIMIT 1")
  suspend fun getChapterStat(chapterIndex: Int): ChapterStatEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertChapterStat(entity: ChapterStatEntity)
}
