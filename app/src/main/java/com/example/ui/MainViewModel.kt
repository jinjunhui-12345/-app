package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.QuestionBankRepository
import com.example.data.StudyRepository
import com.example.data.local.ChapterStatEntity
import com.example.data.local.QuizSessionEntity
import com.example.data.local.WrongQuestionEntity
import com.example.data.model.ChoiceQuestion
import com.example.data.model.QuestionBank
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>
  data class Success<T>(val data: T) : UiState<T>
  data class Error(val message: String) : UiState<Nothing>
}

data class ActiveQuizState(
  val title: String,
  val mode: String, // "chapter" | "random" | "wrong_review"
  val chapterIndex: Int,
  val questions: List<ChoiceQuestion>,
  val currentIndex: Int = 0,
  val selectedAnswers: Map<Int, Int> = emptyMap(),
  val elapsedSeconds: Int = 0,
  val finished: Boolean = false,
  val saving: Boolean = false,
  val saveError: String? = null,
) {
  val currentQuestion: ChoiceQuestion?
    get() = questions.getOrNull(currentIndex)

  val answeredCount: Int
    get() = selectedAnswers.size

  val correctCount: Int
    get() = questions.indices.count { idx ->
      val chosen = selectedAnswers[idx]
      chosen != null && chosen == questions[idx].correctIndex
    }

  val wrongIndices: List<Int>
    get() = questions.indices.filter { idx ->
      val chosen = selectedAnswers[idx]
      chosen != null && questions[idx].correctIndex >= 0 && chosen != questions[idx].correctIndex
    }

  val accuracyPercent: Int
    get() {
      val answered = answeredCount
      if (answered == 0) return 0
      return ((correctCount.toDouble() / answered.toDouble()) * 100.0)
        .roundToInt()
        .coerceIn(0, 100)
    }
}

class MainViewModel(
  private val questionBankRepository: QuestionBankRepository,
  private val studyRepository: StudyRepository,
) : ViewModel() {

  private val _questionBankState = MutableStateFlow<UiState<QuestionBank>>(UiState.Loading)
  val questionBankState: StateFlow<UiState<QuestionBank>> = _questionBankState.asStateFlow()

  val wrongQuestionsState: StateFlow<UiState<List<WrongQuestionEntity>>> =
    studyRepository.wrongQuestions
      .map<List<WrongQuestionEntity>, UiState<List<WrongQuestionEntity>>> { UiState.Success(it) }
      .catch { error ->
        if (error is CancellationException) throw error
        emit(UiState.Error(error.message ?: "无法加载本地错题记录"))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = UiState.Loading,
      )

  val quizSessionsState: StateFlow<UiState<List<QuizSessionEntity>>> =
    studyRepository.quizSessions
      .map<List<QuizSessionEntity>, UiState<List<QuizSessionEntity>>> { UiState.Success(it) }
      .catch { error ->
        if (error is CancellationException) throw error
        emit(UiState.Error(error.message ?: "无法加载本地成绩记录"))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = UiState.Loading,
      )

  val chapterStatsState: StateFlow<UiState<List<ChapterStatEntity>>> =
    studyRepository.chapterStats
      .map<List<ChapterStatEntity>, UiState<List<ChapterStatEntity>>> { UiState.Success(it) }
      .catch { error ->
        if (error is CancellationException) throw error
        emit(UiState.Error(error.message ?: "无法加载章节统计"))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = UiState.Loading,
      )

  private val _activeQuiz = MutableStateFlow<ActiveQuizState?>(null)
  val activeQuiz: StateFlow<ActiveQuizState?> = _activeQuiz.asStateFlow()

  private val _actionMessage = MutableStateFlow<String?>(null)
  val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

  private var timerJob: Job? = null

  init {
    loadBank()
  }

  fun loadBank() {
    viewModelScope.launch {
      _questionBankState.value = UiState.Loading
      try {
        val bank = questionBankRepository.loadChoiceQuestionBank()
        _questionBankState.value = UiState.Success(bank)
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        _questionBankState.value = UiState.Error(e.localizedMessage ?: "题库加载失败")
      }
    }
  }

  fun clearActionMessage() {
    _actionMessage.value = null
  }

  fun startChapterQuiz(chapterIndex: Int, shuffle: Boolean, limit: Int? = null) {
    val bank = (_questionBankState.value as? UiState.Success)?.data ?: return
    val chapter = bank.chapters.firstOrNull { it.chapterIndex == chapterIndex } ?: return
    val pool = if (shuffle) chapter.questions.shuffled() else chapter.questions
    val selected = if (limit != null && limit < pool.size) pool.take(limit) else pool
    if (selected.isEmpty()) return

    val label = if (shuffle) "${chapter.fullTitle} · 随机" else chapter.fullTitle
    launchQuiz(
      title = label,
      mode = "chapter",
      chapterIndex = chapterIndex,
      questions = selected,
    )
  }

  fun startRandomQuiz(count: Int = 20) {
    val bank = (_questionBankState.value as? UiState.Success)?.data ?: return
    val selected = bank.allQuestions.shuffled().take(count)
    if (selected.isEmpty()) return
    launchQuiz(
      title = "全书随机 ${selected.size} 题",
      mode = "random",
      chapterIndex = -1,
      questions = selected,
    )
  }

  fun startWrongReviewQuiz(chapterIndex: Int? = null) {
    val bank = (_questionBankState.value as? UiState.Success)?.data ?: return
    val wrongRecords = (wrongQuestionsState.value as? UiState.Success)?.data ?: emptyList()
    val pending = wrongRecords.filter { record ->
      !record.mastered && (chapterIndex == null || record.chapterIndex == chapterIndex)
    }
    val questions = pending.mapNotNull { bank.questionById[it.questionId] }
    if (questions.isEmpty()) {
      _actionMessage.value = "暂无待复习错题"
      return
    }
    val title = if (chapterIndex == null) {
      "错题专项重练"
    } else {
      val ch = bank.chapters.firstOrNull { it.chapterIndex == chapterIndex }
      "${ch?.shortTitle ?: "本章节"} · 错题重练"
    }
    launchQuiz(
      title = title,
      mode = "wrong_review",
      chapterIndex = chapterIndex ?: -1,
      questions = questions,
    )
  }

  fun retryCurrentQuizMistakes() {
    val current = _activeQuiz.value ?: return
    val mistakeQuestions = current.wrongIndices.mapNotNull { current.questions.getOrNull(it) }
    if (mistakeQuestions.isEmpty()) return
    launchQuiz(
      title = "${current.title} · 错题巩固",
      mode = "wrong_review",
      chapterIndex = current.chapterIndex,
      questions = mistakeQuestions,
    )
  }

  private fun launchQuiz(
    title: String,
    mode: String,
    chapterIndex: Int,
    questions: List<ChoiceQuestion>,
  ) {
    timerJob?.cancel()
    _activeQuiz.value = ActiveQuizState(
      title = title,
      mode = mode,
      chapterIndex = chapterIndex,
      questions = questions,
    )
    timerJob = viewModelScope.launch {
      while (true) {
        delay(1000L)
        _activeQuiz.update { state ->
          if (state != null && !state.finished) {
            state.copy(elapsedSeconds = state.elapsedSeconds + 1)
          } else {
            state
          }
        }
      }
    }
  }

  fun selectOption(optionIndex: Int) {
    val current = _activeQuiz.value ?: return
    if (current.finished) return
    val qIndex = current.currentIndex
    if (current.selectedAnswers.containsKey(qIndex)) return
    val question = current.questions.getOrNull(qIndex) ?: return

    _activeQuiz.update { state ->
      state?.copy(selectedAnswers = state.selectedAnswers + (qIndex to optionIndex))
    }

    if (question.correctIndex >= 0 && optionIndex != question.correctIndex) {
      viewModelScope.launch {
        val result = studyRepository.recordWrongAnswer(question, optionIndex)
        if (result.isFailure) {
          _actionMessage.value = "错题保存失败"
        }
      }
    } else if (current.mode == "wrong_review" && optionIndex == question.correctIndex) {
      viewModelScope.launch {
        studyRepository.setWrongMastered(question.id, true)
      }
    }
  }

  fun goToQuestion(index: Int) {
    _activeQuiz.update { state ->
      if (state == null || index !in state.questions.indices) state
      else state.copy(currentIndex = index)
    }
  }

  fun nextQuestion() {
    val current = _activeQuiz.value ?: return
    if (current.currentIndex < current.questions.lastIndex) {
      goToQuestion(current.currentIndex + 1)
    }
  }

  fun prevQuestion() {
    val current = _activeQuiz.value ?: return
    if (current.currentIndex > 0) {
      goToQuestion(current.currentIndex - 1)
    }
  }

  fun finishQuiz() {
    val current = _activeQuiz.value ?: return
    if (current.finished) return
    timerJob?.cancel()

    val answeredIndices = current.selectedAnswers.keys.sorted()
    val totalAnswered = answeredIndices.size
    if (totalAnswered == 0) {
      _activeQuiz.value = null
      return
    }

    val correctCount = answeredIndices.count { idx ->
      val chosen = current.selectedAnswers[idx]
      chosen != null && chosen == current.questions[idx].correctIndex
    }

    val perChapterDelta = mutableMapOf<Int, Triple<String, Int, Int>>()
    for (idx in answeredIndices) {
      val q = current.questions[idx]
      val isRight = current.selectedAnswers[idx] == q.correctIndex
      val prev = perChapterDelta[q.chapterIndex]
      if (prev == null) {
        perChapterDelta[q.chapterIndex] = Triple(q.chapterTitle, 1, if (isRight) 1 else 0)
      } else {
        perChapterDelta[q.chapterIndex] = Triple(
          prev.first,
          prev.second + 1,
          prev.third + (if (isRight) 1 else 0),
        )
      }
    }

    _activeQuiz.update { it?.copy(finished = true, saving = true, saveError = null) }

    viewModelScope.launch {
      val res = studyRepository.saveCompletedSession(
        mode = current.mode,
        chapterIndex = current.chapterIndex,
        chapterTitle = current.title,
        totalCount = totalAnswered,
        correctCount = correctCount,
        durationSeconds = current.elapsedSeconds,
        perChapterDelta = perChapterDelta,
      )
      _activeQuiz.update { state ->
        state?.copy(
          saving = false,
          saveError = if (res.isFailure) "本地成绩保存失败" else null,
        )
      }
    }
  }

  fun closeQuiz() {
    timerJob?.cancel()
    _activeQuiz.value = null
  }

  fun toggleWrongMastered(questionId: String, mastered: Boolean) {
    viewModelScope.launch {
      val res = studyRepository.setWrongMastered(questionId, mastered)
      if (res.isFailure) {
        _actionMessage.value = "更新状态失败"
      }
    }
  }

  fun deleteWrongQuestion(questionId: String) {
    viewModelScope.launch {
      val res = studyRepository.deleteWrongQuestion(questionId)
      if (res.isFailure) {
        _actionMessage.value = "删除错题失败"
      }
    }
  }

  fun deleteSession(sessionId: Long) {
    viewModelScope.launch {
      val res = studyRepository.deleteSession(sessionId)
      if (res.isFailure) {
        _actionMessage.value = "删除记录失败"
      }
    }
  }

  override fun onCleared() {
    super.onCleared()
    timerJob?.cancel()
  }
}
