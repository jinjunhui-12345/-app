package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.WrongQuestionEntity
import com.example.data.model.ChoiceQuestion
import com.example.data.model.QuestionBank
import com.example.ui.UiState
import com.example.ui.theme.LocalQuizColors

private enum class WrongFilterTab(val label: String) {
  PENDING("待复习"),
  MASTERED("已掌握"),
  ALL("全部"),
}

@Composable
fun WrongBookScreen(
  questionBankState: UiState<QuestionBank>,
  wrongQuestionsState: UiState<List<WrongQuestionEntity>>,
  onStartWrongReview: (chapterIndex: Int?) -> Unit,
  onToggleMastered: (questionId: String, mastered: Boolean) -> Unit,
  onDeleteWrong: (questionId: String) -> Unit,
  modifier: Modifier = Modifier,
) {
  var selectedTab by remember { mutableStateOf(WrongFilterTab.PENDING) }
  var selectedChapterFilter by remember { mutableIntStateOf(-1) } // -1 = all

  val bank = (questionBankState as? UiState.Success)?.data

  when (wrongQuestionsState) {
    is UiState.Loading -> {
      Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
      }
    }

    is UiState.Error -> {
      Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(
          text = wrongQuestionsState.message,
          style = MaterialTheme.typography.bodyLarge,
          color = MaterialTheme.colorScheme.error,
          modifier = Modifier.padding(24.dp),
        )
      }
    }

    is UiState.Success -> {
      val allRecords = wrongQuestionsState.data
      val pendingCount = remember(allRecords) { allRecords.count { !it.mastered } }
      val masteredCount = remember(allRecords) { allRecords.count { it.mastered } }

      val chaptersPresent = remember(allRecords) {
        allRecords
          .map { it.chapterIndex to it.chapterTitle }
          .distinctBy { it.first }
          .sortedBy { it.first }
      }

      val filtered = remember(allRecords, selectedTab, selectedChapterFilter) {
        allRecords.filter { rec ->
          val tabMatch = when (selectedTab) {
            WrongFilterTab.PENDING -> !rec.mastered
            WrongFilterTab.MASTERED -> rec.mastered
            WrongFilterTab.ALL -> true
          }
          val chMatch = selectedChapterFilter == -1 || rec.chapterIndex == selectedChapterFilter
          tabMatch && chMatch
        }
      }

      LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxSize(),
      ) {
        item {
          Column {
            Text(
              text = "错题本",
              style = MaterialTheme.typography.headlineMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = "待复习 $pendingCount 题 · 已掌握 $masteredCount 题",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(14.dp))

            if (pendingCount > 0) {
              Button(
                onClick = {
                  onStartWrongReview(if (selectedChapterFilter == -1) null else selectedChapterFilter)
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                  .fillMaxWidth()
                  .height(50.dp)
                  .testTag("wrong_book_practice_button"),
              ) {
                Icon(
                  imageVector = Icons.Filled.PlayArrow,
                  contentDescription = null,
                  modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                val targetLabel = if (selectedChapterFilter == -1) {
                  "开始错题专项重练 ($pendingCount 题)"
                } else {
                  "重练本章待复习错题"
                }
                Text(targetLabel)
              }
              Spacer(modifier = Modifier.height(14.dp))
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              WrongFilterTab.entries.forEach { tab ->
                val countSuffix = when (tab) {
                  WrongFilterTab.PENDING -> " ($pendingCount)"
                  WrongFilterTab.MASTERED -> " ($masteredCount)"
                  WrongFilterTab.ALL -> " (${allRecords.size})"
                }
                FilterChip(
                  selected = selectedTab == tab,
                  onClick = { selectedTab = tab },
                  label = { Text(tab.label + countSuffix) },
                )
              }
            }

            if (chaptersPresent.size > 1) {
              Spacer(modifier = Modifier.height(6.dp))
              Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                FilterChip(
                  selected = selectedChapterFilter == -1,
                  onClick = { selectedChapterFilter = -1 },
                  label = { Text("全部章节") },
                )
                chaptersPresent.forEach { (chIdx, chTitle) ->
                  val short = chTitle.split(Regex("\\s+"), limit = 2).lastOrNull() ?: chTitle
                  FilterChip(
                    selected = selectedChapterFilter == chIdx,
                    onClick = { selectedChapterFilter = chIdx },
                    label = { Text(short, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                  )
                }
              }
            }
          }
        }

        if (filtered.isEmpty()) {
          item {
            Surface(
              shape = RoundedCornerShape(18.dp),
              color = MaterialTheme.colorScheme.surface,
              modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp)),
            ) {
              Column(
                modifier = Modifier.padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
              ) {
                Icon(
                  imageVector = Icons.Outlined.BookmarkBorder,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(44.dp),
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                  text = when (selectedTab) {
                    WrongFilterTab.PENDING -> "当前没有待复习的错题"
                    WrongFilterTab.MASTERED -> "还没有已掌握的错题记录"
                    WrongFilterTab.ALL -> "错题本还是空的"
                  },
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                  text = "在章节练习或随机测验中答错的题目会自动收录到这里。",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        } else {
          items(filtered, key = { it.questionId }) { record ->
            val fullQuestion = bank?.questionById?.get(record.questionId)
            WrongQuestionCard(
              record = record,
              question = fullQuestion,
              onToggleMastered = { onToggleMastered(record.questionId, !record.mastered) },
              onDelete = { onDeleteWrong(record.questionId) },
            )
          }
        }
      }
    }
  }
}

@Composable
private fun WrongQuestionCard(
  record: WrongQuestionEntity,
  question: ChoiceQuestion?,
  onToggleMastered: () -> Unit,
  onDelete: () -> Unit,
) {
  val quizColors = LocalQuizColors.current
  var expanded by remember { mutableStateOf(false) }

  val lastWrongIdx = record.lastSelectedIndex
  val correctIdx = record.correctIndex
  val letters = "ABCDEFGH"
  val wrongLetter = letters.getOrNull(lastWrongIdx)?.toString() ?: "?"
  val correctLetter = letters.getOrNull(correctIdx)?.toString() ?: "?"
  val wrongOptText = question?.options?.getOrNull(lastWrongIdx) ?: ""
  val correctOptText = question?.options?.getOrNull(correctIdx) ?: ""

  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
    modifier = Modifier
      .fillMaxWidth()
      .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp)),
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = MaterialTheme.colorScheme.surfaceVariant,
          modifier = Modifier.weight(1f, fill = false),
        ) {
          Text(
            text = record.chapterTitle,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = quizColors.wrongContainer,
          ) {
            Text(
              text = "错 ${record.wrongCount} 次",
              style = MaterialTheme.typography.labelSmall,
              color = quizColors.wrong,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
          }
          if (record.mastered) {
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = quizColors.correctContainer,
            ) {
              Text(
                text = "已掌握",
                style = MaterialTheme.typography.labelSmall,
                color = quizColors.correct,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      Text(
        text = record.stem,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )

      Spacer(modifier = Modifier.height(10.dp))

      Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(10.dp))
          .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
          .padding(10.dp),
      ) {
        Text(
          text = "上次误选：$wrongLetter" + if (wrongOptText.isNotEmpty()) ". $wrongOptText" else "",
          style = MaterialTheme.typography.bodyMedium,
          color = quizColors.wrong,
        )
        Text(
          text = "正确答案：$correctLetter" + if (correctOptText.isNotEmpty()) ". $correctOptText" else "",
          style = MaterialTheme.typography.bodyMedium,
          fontWeight = FontWeight.Medium,
          color = quizColors.correct,
        )
      }

      if (question != null) {
        AnimatedVisibility(visible = expanded) {
          Column(
            modifier = Modifier.padding(top = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            question.options.forEachIndexed { idx, opt ->
              val isRight = idx == correctIdx
              Text(
                text = "${question.optionLetter(idx)}. $opt",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isRight) FontWeight.SemiBold else FontWeight.Normal,
                color = if (isRight) quizColors.correct else MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(8.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (question != null) {
          Row(
            modifier = Modifier
              .clip(RoundedCornerShape(8.dp))
              .clickable { expanded = !expanded }
              .padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(2.dp))
            Text(
              text = if (expanded) "收起选项" else "全部选项",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        } else {
          Spacer(modifier = Modifier.width(1.dp))
        }

        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
          TextButton(
            onClick = onToggleMastered,
            modifier = Modifier.testTag("toggle_mastered_${record.questionId}"),
          ) {
            Icon(
              imageVector = Icons.Filled.CheckCircle,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(if (record.mastered) "移回待复习" else "标记掌握")
          }
          TextButton(
            onClick = onDelete,
            modifier = Modifier.testTag("delete_wrong_${record.questionId}"),
          ) {
            Icon(
              imageVector = Icons.Filled.DeleteOutline,
              contentDescription = "删除错题",
              tint = MaterialTheme.colorScheme.error,
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }
    }
  }
}
