package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "wrong_questions")
data class WrongQuestionEntity(
  @PrimaryKey val questionId: String,
  val chapterIndex: Int,
  val chapterTitle: String,
  val questionIndex: Int,
  val stem: String,
  val lastSelectedIndex: Int,
  val correctIndex: Int,
  val wrongCount: Int = 1,
  val mastered: Boolean = false,
  val createdAtMillis: Long = System.currentTimeMillis(),
  val updatedAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "quiz_sessions")
data class QuizSessionEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val mode: String,
  val chapterIndex: Int,
  val chapterTitle: String,
  val totalCount: Int,
  val correctCount: Int,
  val accuracyPercent: Int,
  val durationSeconds: Int,
  val createdAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "chapter_stats")
data class ChapterStatEntity(
  @PrimaryKey val chapterIndex: Int,
  val chapterTitle: String,
  val answeredTotal: Int,
  val correctTotal: Int,
  val bestAccuracy: Int,
  val lastAccuracy: Int,
  val attemptCount: Int,
  val updatedAtMillis: Long = System.currentTimeMillis(),
)
