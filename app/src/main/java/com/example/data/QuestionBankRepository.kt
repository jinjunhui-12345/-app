package com.example.data

import android.content.Context
import com.example.data.model.ChapterBank
import com.example.data.model.ChoiceQuestion
import com.example.data.model.QuestionBank
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

class QuestionBankRepository(private val appContext: Context) {

  @Volatile
  private var cachedBank: QuestionBank? = null

  suspend fun loadChoiceQuestionBank(): QuestionBank {
    cachedBank?.let { return it }
    return withContext(Dispatchers.IO) {
      cachedBank?.let { return@withContext it }
      val jsonString = appContext.assets.open("question_bank.json")
        .bufferedReader(Charsets.UTF_8)
        .use { it.readText() }
      val root = JSONObject(jsonString)
      val title = root.optString("t", "医学细胞生物学习题集")
      val chsArray = root.getJSONArray("chs")

      val chapters = mutableListOf<ChapterBank>()
      val allQuestions = mutableListOf<ChoiceQuestion>()
      val questionMap = LinkedHashMap<String, ChoiceQuestion>()

      for (chIdx in 0 until chsArray.length()) {
        val chObj = chsArray.getJSONObject(chIdx)
        val fullTitle = chObj.getString("t").trim()
        val parts = fullTitle.split(Regex("\\s+"), limit = 2)
        val numberLabel = parts.getOrElse(0) { "第${chIdx + 1}章" }
        val shortTitle = parts.getOrElse(1) { fullTitle }

        val sections = chObj.getJSONArray("s")
        val chapterQuestions = mutableListOf<ChoiceQuestion>()

        for (sIdx in 0 until sections.length()) {
          val secObj = sections.getJSONObject(sIdx)
          // Only import multiple-choice questions ("c")
          if (secObj.optString("k") != "c") continue

          val qArray = secObj.getJSONArray("q")
          for (qIdx in 0 until qArray.length()) {
            val item = qArray.getJSONArray(qIdx)
            val stem = item.getString(0).trim()
            val optsArray = item.getJSONArray(1)
            val options = buildList(optsArray.length()) {
              for (oIdx in 0 until optsArray.length()) {
                add(optsArray.getString(oIdx).trim())
              }
            }
            val correctIndex = if (item.isNull(2)) -1 else item.getInt(2)
            val id = "ch${chIdx}_q${chapterQuestions.size}"
            val question = ChoiceQuestion(
              id = id,
              chapterIndex = chIdx,
              numberLabel = numberLabel,
              shortChapterTitle = shortTitle,
              chapterTitle = fullTitle,
              questionIndex = chapterQuestions.size,
              stem = stem,
              options = options,
              correctIndex = correctIndex,
            )
            chapterQuestions.add(question)
            allQuestions.add(question)
            questionMap[id] = question
          }
        }

        if (chapterQuestions.isNotEmpty()) {
          chapters.add(
            ChapterBank(
              chapterIndex = chIdx,
              numberLabel = numberLabel,
              shortTitle = shortTitle,
              fullTitle = fullTitle,
              questions = chapterQuestions,
            )
          )
        }
      }

      val bank = QuestionBank(
        title = title,
        chapters = chapters,
        allQuestions = allQuestions,
        questionById = questionMap,
      )
      cachedBank = bank
      bank
    }
  }
}
