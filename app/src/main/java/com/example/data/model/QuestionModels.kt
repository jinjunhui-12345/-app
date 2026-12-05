package com.example.data.model

data class ChoiceQuestion(
  val id: String,
  val chapterIndex: Int,
  val numberLabel: String,
  val shortChapterTitle: String,
  val chapterTitle: String,
  val questionIndex: Int,
  val stem: String,
  val options: List<String>,
  val correctIndex: Int,
) {
  fun optionLetter(index: Int): String {
    val letters = "ABCDEFGH"
    return if (index in letters.indices) letters[index].toString() else "?"
  }
}

data class ChapterBank(
  val chapterIndex: Int,
  val numberLabel: String,
  val shortTitle: String,
  val fullTitle: String,
  val questions: List<ChoiceQuestion>,
)

data class QuestionBank(
  val title: String,
  val chapters: List<ChapterBank>,
  val allQuestions: List<ChoiceQuestion>,
  val questionById: Map<String, ChoiceQuestion>,
)
