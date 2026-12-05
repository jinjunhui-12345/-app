package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ChapterStatEntity
import com.example.data.local.WrongQuestionEntity
import com.example.data.model.ChapterBank
import com.example.data.model.QuestionBank
import com.example.ui.UiState
import com.example.ui.theme.LocalQuizColors
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PracticeHomeScreen(
  questionBankState: UiState<QuestionBank>,
  wrongQuestionsState: UiState<List<WrongQuestionEntity>>,
  chapterStatsState: UiState<List<ChapterStatEntity>>,
  onRetryLoadBank: () -> Unit,
  onStartChapterQuiz: (chapterIndex: Int, shuffle: Boolean, limit: Int?) -> Unit,
  onStartRandomQuiz: (count: Int) -> Unit,
  onStartWrongReview: (chapterIndex: Int?) -> Unit,
  modifier: Modifier = Modifier,
) {
  var selectedChapter by remember { mutableStateOf<ChapterBank?>(null) }

  val wrongRecords = (wrongQuestionsState as? UiState.Success)?.data ?: emptyList()
  val pendingWrongByChapter = remember(wrongRecords) {
    wrongRecords.filter { !it.mastered }.groupBy { it.chapterIndex }
  }
  val totalPendingWrong = remember(wrongRecords) {
    wrongRecords.count { !it.mastered }
  }

  val statsByChapter = remember(chapterStatsState) {
    val stats = (chapterStatsState as? UiState.Success)?.data ?: emptyList()
    stats.associateBy { it.chapterIndex }
  }

  when (questionBankState) {
    is UiState.Loading -> {
      Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
      }
    }

    is UiState.Error -> {
      Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
          Icon(
            imageVector = Icons.Outlined.ErrorOutline,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(40.dp),
          )
          Spacer(modifier = Modifier.height(12.dp))
          Text(
            text = questionBankState.message,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Spacer(modifier = Modifier.height(12.dp))
          TextButton(onClick = onRetryLoadBank) {
            Text("重新加载")
          }
        }
      }
    }

    is UiState.Success -> {
      val bank = questionBankState.data
      BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val columns = if (maxWidth >= 600.dp) 2 else 1

        LazyVerticalGrid(
          columns = GridCells.Fixed(columns),
          contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
          modifier = Modifier.fillMaxSize(),
        ) {
          item(span = { GridItemSpan(columns) }) {
            Column {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "医学细胞生物学",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                  )
                  Spacer(modifier = Modifier.height(4.dp))
                  Text(
                    text = "共 ${bank.chapters.size} 章 · ${bank.allQuestions.size} 道选择题",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }

              Spacer(modifier = Modifier.height(16.dp))

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                QuickActionCard(
                  title = "随机测验",
                  subtitle = "抽取 20 题检测",
                  icon = Icons.Filled.Shuffle,
                  containerColor = MaterialTheme.colorScheme.primaryContainer,
                  contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                  onClick = { onStartRandomQuiz(20) },
                  modifier = Modifier
                    .weight(1f)
                    .testTag("random_quiz_button"),
                )

                QuickActionCard(
                  title = "错题重练",
                  subtitle = if (totalPendingWrong > 0) "$totalPendingWrong 题待复习" else "暂无待复习错题",
                  icon = Icons.Filled.Bookmarks,
                  containerColor = if (totalPendingWrong > 0) {
                    MaterialTheme.colorScheme.tertiaryContainer
                  } else {
                    MaterialTheme.colorScheme.surfaceVariant
                  },
                  contentColor = if (totalPendingWrong > 0) {
                    MaterialTheme.colorScheme.onTertiaryContainer
                  } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                  },
                  onClick = { onStartWrongReview(null) },
                  modifier = Modifier
                    .weight(1f)
                    .testTag("wrong_review_button"),
                )
              }

              Spacer(modifier = Modifier.height(20.dp))

              Text(
                text = "按章节练习",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
              )
              Spacer(modifier = Modifier.height(4.dp))
            }
          }

          items(bank.chapters, key = { it.chapterIndex }) { chapter ->
            val stat = statsByChapter[chapter.chapterIndex]
            val wrongCount = pendingWrongByChapter[chapter.chapterIndex]?.size ?: 0
            ChapterCard(
              chapter = chapter,
              stat = stat,
              pendingWrongCount = wrongCount,
              onClick = { selectedChapter = chapter },
            )
          }
        }
      }

      val activeChapter = selectedChapter
      if (activeChapter != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val chWrongCount = pendingWrongByChapter[activeChapter.chapterIndex]?.size ?: 0

        ModalBottomSheet(
          onDismissRequest = { selectedChapter = null },
          sheetState = sheetState,
          containerColor = MaterialTheme.colorScheme.surface,
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 20.dp)
              .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Text(
              text = activeChapter.fullTitle,
              style = MaterialTheme.typography.titleLarge,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = "本章共 ${activeChapter.questions.size} 道选择题，请选择练习方式",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(4.dp))

            ModeOptionRow(
              icon = Icons.Filled.PlayArrow,
              title = "顺序练习（全部 ${activeChapter.questions.size} 题）",
              subtitle = "按教材原题顺序逐题作答",
              accentColor = MaterialTheme.colorScheme.primary,
              onClick = {
                val idx = activeChapter.chapterIndex
                selectedChapter = null
                onStartChapterQuiz(idx, false, null)
              },
              modifier = Modifier.testTag("start_sequential_button"),
            )

            val randomTarget = minOf(15, activeChapter.questions.size)
            ModeOptionRow(
              icon = Icons.Filled.Shuffle,
              title = if (activeChapter.questions.size > 15) "随机抽练（$randomTarget 题）" else "乱序练习（全部 ${activeChapter.questions.size} 题）",
              subtitle = "打乱题序进行强化巩固",
              accentColor = MaterialTheme.colorScheme.secondary,
              onClick = {
                val idx = activeChapter.chapterIndex
                selectedChapter = null
                onStartChapterQuiz(idx, true, if (activeChapter.questions.size > 15) 15 else null)
              },
              modifier = Modifier.testTag("start_shuffled_button"),
            )

            if (chWrongCount > 0) {
              ModeOptionRow(
                icon = Icons.Filled.Bookmarks,
                title = "仅练本章错题（$chWrongCount 题）",
                subtitle = "针对本章未掌握错题集中突破",
                accentColor = MaterialTheme.colorScheme.tertiary,
                onClick = {
                  val idx = activeChapter.chapterIndex
                  selectedChapter = null
                  onStartWrongReview(idx)
                },
                modifier = Modifier.testTag("start_chapter_wrong_button"),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun QuickActionCard(
  title: String,
  subtitle: String,
  icon: ImageVector,
  containerColor: Color,
  contentColor: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = containerColor,
    modifier = modifier
      .clip(RoundedCornerShape(18.dp))
      .clickable(onClick = onClick),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Box(
        modifier = Modifier
          .size(36.dp)
          .clip(RoundedCornerShape(10.dp))
          .background(contentColor.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = contentColor,
          modifier = Modifier.size(20.dp),
        )
      }
      Column {
        Text(
          text = title,
          style = MaterialTheme.typography.titleMedium,
          color = contentColor,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodyMedium,
          color = contentColor.copy(alpha = 0.8f),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
private fun ChapterCard(
  chapter: ChapterBank,
  stat: ChapterStatEntity?,
  pendingWrongCount: Int,
  onClick: () -> Unit,
) {
  val quizColors = LocalQuizColors.current
  val numText = (chapter.chapterIndex + 1).toString().padStart(2, '0')
  val avgAccuracy = if (stat != null && stat.answeredTotal > 0) {
    ((stat.correctTotal.toDouble() / stat.answeredTotal.toDouble()) * 100.0).roundToInt()
  } else {
    null
  }

  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(16.dp))
      .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
      .clickable(onClick = onClick)
      .testTag("chapter_card_${chapter.chapterIndex}"),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier = Modifier
          .size(44.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = numText,
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.primary,
        )
      }

      Spacer(modifier = Modifier.width(14.dp))

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = chapter.shortTitle,
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "${chapter.questions.size} 题",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          if (avgAccuracy != null) {
            val accColor = if (avgAccuracy >= 80) quizColors.correct else MaterialTheme.colorScheme.primary
            Text(
              text = "正确率 $avgAccuracy%",
              style = MaterialTheme.typography.labelMedium,
              color = accColor,
            )
          }
          if (pendingWrongCount > 0) {
            Surface(
              shape = RoundedCornerShape(6.dp),
              color = quizColors.wrongContainer,
            ) {
              Text(
                text = "错 $pendingWrongCount",
                style = MaterialTheme.typography.labelSmall,
                color = quizColors.wrong,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
              )
            }
          }
        }
      }

      Icon(
        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
        contentDescription = "进入${chapter.fullTitle}",
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun ModeOptionRow(
  icon: ImageVector,
  title: String,
  subtitle: String,
  accentColor: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(14.dp))
      .clickable(onClick = onClick),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier = Modifier
          .size(40.dp)
          .clip(RoundedCornerShape(10.dp))
          .background(accentColor.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = accentColor,
          modifier = Modifier.size(22.dp),
        )
      }
      Spacer(modifier = Modifier.width(14.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Icon(
        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
