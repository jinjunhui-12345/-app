package com.example.data

import com.example.data.local.ChapterStatEntity
import com.example.data.local.QuizSessionEntity
import com.example.data.local.StudyDao
import com.example.data.local.WrongQuestionEntity
import com.example.data.model.ChoiceQuestion
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlin.math.max
import kotlin.math.roundToInt

class StudyRepository(private val studyDao: StudyDao) {

  val wrongQuestions: Flow<List<WrongQuestionEntity>> = studyDao.observeWrongQuestions()
  val quizSessions: Flow<List<QuizSessionEntity>> = studyDao.observeQuizSessions()
  val chapterStats: Flow<List<ChapterStatEntity>> = studyDao.observeChapterStats()

  suspend fun recordWrongAnswer(
    question: ChoiceQuestion,
    selectedIndex: Int,
  ): Result<Unit> {
    return try {
      val now = System.currentTimeMillis()
      val existing = studyDao.getWrongQuestionById(question.id)
      val updated = if (existing == null) {
        WrongQuestionEntity(
          questionId = question.id,
          chapterIndex = question.chapterIndex,
          chapterTitle = question.chapterTitle,
          questionIndex = question.questionIndex,
          stem = question.stem,
          lastSelectedIndex = selectedIndex,
          correctIndex = question.correctIndex,
          wrongCount = 1,
          mastered = false,
          createdAtMillis = now,
          updatedAtMillis = now,
        )
      } else {
        existing.copy(
          lastSelectedIndex = selectedIndex,
          wrongCount = existing.wrongCount + 1,
          mastered = false,
          updatedAtMillis = now,
        )
      }
      studyDao.upsertWrongQuestion(updated)
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun setWrongMastered(questionId: String, mastered: Boolean): Result<Unit> {
    return try {
      studyDao.updateWrongMastered(questionId, mastered, System.currentTimeMillis())
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun deleteWrongQuestion(questionId: String): Result<Unit> {
    return try {
      studyDao.deleteWrongQuestion(questionId)
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun saveCompletedSession(
    mode: String,
    chapterIndex: Int,
    chapterTitle: String,
    totalCount: Int,
    correctCount: Int,
    durationSeconds: Int,
    perChapterDelta: Map<Int, Triple<String, Int, Int>>,
  ): Result<Unit> {
    return try {
      if (totalCount <= 0) return Result.success(Unit)
      val now = System.currentTimeMillis()
      val accuracy = ((correctCount.toDouble() / totalCount.toDouble()) * 100.0)
        .roundToInt()
        .coerceIn(0, 100)

      studyDao.insertQuizSession(
        QuizSessionEntity(
          mode = mode,
          chapterIndex = chapterIndex,
          chapterTitle = chapterTitle,
          totalCount = totalCount,
          correctCount = correctCount,
          accuracyPercent = accuracy,
          durationSeconds = durationSeconds.coerceAtLeast(0),
          createdAtMillis = now,
        )
      )

      for ((chIdx, triple) in perChapterDelta) {
        val (chTitle, answeredDelta, correctDelta) = triple
        if (answeredDelta <= 0) continue
        val chAccuracy = ((correctDelta.toDouble() / answeredDelta.toDouble()) * 100.0)
          .roundToInt()
          .coerceIn(0, 100)
        val existing = studyDao.getChapterStat(chIdx)
        val updated = if (existing == null) {
          ChapterStatEntity(
            chapterIndex = chIdx,
            chapterTitle = chTitle,
            answeredTotal = answeredDelta,
            correctTotal = correctDelta,
            bestAccuracy = chAccuracy,
            lastAccuracy = chAccuracy,
            attemptCount = 1,
            updatedAtMillis = now,
          )
        } else {
          existing.copy(
            chapterTitle = chTitle,
            answeredTotal = existing.answeredTotal + answeredDelta,
            correctTotal = existing.correctTotal + correctDelta,
            bestAccuracy = max(existing.bestAccuracy, chAccuracy),
            lastAccuracy = chAccuracy,
            attemptCount = existing.attemptCount + 1,
            updatedAtMillis = now,
          )
        }
        studyDao.upsertChapterStat(updated)
      }

      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun deleteSession(sessionId: Long): Result<Unit> {
    return try {
      studyDao.deleteQuizSession(sessionId)
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }
}
