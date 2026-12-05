package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ChoiceQuestion
import com.example.ui.ActiveQuizState
import com.example.ui.theme.LocalQuizColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuizScreen(
  quizState: ActiveQuizState,
  onSelectOption: (Int) -> Unit,
  onPrevQuestion: () -> Unit,
  onNextQuestion: () -> Unit,
  onGoToQuestion: (Int) -> Unit,
  onFinishQuiz: () -> Unit,
  onRetryMistakes: () -> Unit,
  onCloseQuiz: () -> Unit,
) {
  var showExitDialog by remember { mutableStateOf(false) }
  var showQuestionGrid by remember { mutableStateOf(false) }

  val handleBack: () -> Unit = {
    if (quizState.finished || quizState.answeredCount == 0) {
      onCloseQuiz()
    } else {
      showExitDialog = true
    }
  }

  BackHandler(onBack = handleBack)

  if (quizState.finished) {
    QuizResultView(
      quizState = quizState,
      onRetryMistakes = onRetryMistakes,
      onClose = onCloseQuiz,
    )
    return
  }

  val question = quizState.currentQuestion ?: return
  val selectedIdx = quizState.selectedAnswers[quizState.currentIndex]
  val isAnswered = selectedIdx != null
  val quizColors = LocalQuizColors.current

  Scaffold(
    containerColor = MaterialTheme.colorScheme.background,
    topBar = {
      Column {
        TopAppBar(
          colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface,
          ),
          navigationIcon = {
            IconButton(
              onClick = handleBack,
              modifier = Modifier.testTag("quiz_exit_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = "退出练习",
              )
            }
          },
          title = {
            Text(
              text = quizState.title,
              style = MaterialTheme.typography.titleMedium,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          },
          actions = {
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = MaterialTheme.colorScheme.surfaceVariant,
              modifier = Modifier.padding(end = 8.dp),
            ) {
              Text(
                text = formatDuration(quizState.elapsedSeconds),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              )
            }
            if (quizState.answeredCount > 0) {
              TextButton(
                onClick = onFinishQuiz,
                modifier = Modifier.testTag("top_finish_quiz_button"),
              ) {
                Text("交卷")
              }
            }
          },
        )
        LinearProgressIndicator(
          progress = {
            (quizState.currentIndex + 1).toFloat() / quizState.questions.size.coerceAtLeast(1)
          },
          modifier = Modifier
            .fillMaxWidth()
            .height(3.dp),
          color = MaterialTheme.colorScheme.primary,
          trackColor = MaterialTheme.colorScheme.surfaceVariant,
        )
      }
    },
    bottomBar = {
      Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          OutlinedButton(
            onClick = onPrevQuestion,
            enabled = quizState.currentIndex > 0,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .height(48.dp)
              .testTag("prev_question_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text("上一题")
          }

          TextButton(
            onClick = { showQuestionGrid = true },
            modifier = Modifier
              .height(48.dp)
              .testTag("question_sheet_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.GridView,
              contentDescription = "题卡",
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "${quizState.currentIndex + 1}/${quizState.questions.size}",
              style = MaterialTheme.typography.labelLarge,
            )
          }

          val isLast = quizState.currentIndex == quizState.questions.lastIndex
          Button(
            onClick = {
              if (isLast) onFinishQuiz() else onNextQuestion()
            },
            enabled = if (isLast) quizState.answeredCount > 0 else true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .height(48.dp)
              .testTag("next_or_finish_button"),
          ) {
            Text(if (isLast) "完成交卷" else "下一题")
            if (!isLast) {
              Spacer(modifier = Modifier.width(4.dp))
              Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
            }
          }
        }
      }
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 640.dp)
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 16.dp, vertical = 18.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
          ) {
            Text(
              text = question.numberLabel,
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
          }
          Text(
            text = "第 ${quizState.currentIndex + 1} 题",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
          text = question.stem,
          style = MaterialTheme.typography.titleLarge.copy(
            fontSize = 18.sp,
            lineHeight = 28.sp,
            fontWeight = FontWeight.SemiBold,
          ),
          color = MaterialTheme.colorScheme.onBackground,
        )

        Spacer(modifier = Modifier.height(22.dp))

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          question.options.forEachIndexed { idx, optionText ->
            OptionCard(
              letter = question.optionLetter(idx),
              text = optionText,
              isAnswered = isAnswered,
              isSelected = selectedIdx == idx,
              isCorrectOption = question.correctIndex == idx,
              onClick = { onSelectOption(idx) },
              modifier = Modifier.testTag("option_button_$idx"),
            )
          }
        }

        AnimatedVisibility(
          visible = isAnswered,
          enter = fadeIn(),
        ) {
          val isRight = selectedIdx == question.correctIndex
          val bannerBg = if (isRight) quizColors.correctContainer else quizColors.wrongContainer
          val bannerFg = if (isRight) quizColors.correct else quizColors.wrong
          val message = when {
            question.correctIndex < 0 -> "已作答（本题暂无标准答案）"
            isRight -> if (quizState.mode == "wrong_review") {
              "回答正确！已自动标记为掌握"
            } else {
              "回答正确"
            }
            else -> "回答错误 · 正确答案：${question.optionLetter(question.correctIndex)}（已收录至错题本）"
          }

          Surface(
            shape = RoundedCornerShape(14.dp),
            color = bannerBg,
            modifier = Modifier
              .fillMaxWidth()
              .padding(top = 18.dp),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = if (isRight) Icons.Filled.CheckCircle else Icons.Filled.Cancel,
                contentDescription = null,
                tint = bannerFg,
                modifier = Modifier.size(20.dp),
              )
              Spacer(modifier = Modifier.width(10.dp))
              Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = bannerFg,
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(20.dp))
      }
    }
  }

  if (showExitDialog) {
    AlertDialog(
      onDismissRequest = { showExitDialog = false },
      title = { Text("结束本次练习？") },
      text = {
        Text("您已作答 ${quizState.answeredCount} 题，可以直接保存并查看成绩，或直接退出不保存本次成绩。")
      },
      confirmButton = {
        Button(
          onClick = {
            showExitDialog = false
            onFinishQuiz()
          },
        ) {
          Text("交卷看成绩")
        }
      },
      dismissButton = {
        TextButton(
          onClick = {
            showExitDialog = false
            onCloseQuiz()
          },
        ) {
          Text("直接退出")
        }
      },
    )
  }

  if (showQuestionGrid) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
      onDismissRequest = { showQuestionGrid = false },
      sheetState = sheetState,
      containerColor = MaterialTheme.colorScheme.surface,
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp)
          .padding(bottom = 24.dp),
      ) {
        Text(
          text = "答题卡（已答 ${quizState.answeredCount}/${quizState.questions.size}）",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(14.dp))
        LazyVerticalGrid(
          columns = GridCells.Adaptive(minSize = 48.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.height(280.dp),
        ) {
          itemsIndexed(quizState.questions) { idx, q ->
            val ans = quizState.selectedAnswers[idx]
            val isCurrent = idx == quizState.currentIndex
            val bg = when {
              ans == null -> MaterialTheme.colorScheme.surfaceVariant
              ans == q.correctIndex -> quizColors.correctContainer
              else -> quizColors.wrongContainer
            }
            val fg = when {
              ans == null -> MaterialTheme.colorScheme.onSurfaceVariant
              ans == q.correctIndex -> quizColors.correct
              else -> quizColors.wrong
            }
            Box(
              modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(bg)
                .then(
                  if (isCurrent) {
                    Modifier.border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
                  } else {
                    Modifier
                  }
                )
                .clickable {
                  showQuestionGrid = false
                  onGoToQuestion(idx)
                },
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = "${idx + 1}",
                style = MaterialTheme.typography.labelMedium,
                color = fg,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun OptionCard(
  letter: String,
  text: String,
  isAnswered: Boolean,
  isSelected: Boolean,
  isCorrectOption: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val quizColors = LocalQuizColors.current

  val bgColor = when {
    !isAnswered -> MaterialTheme.colorScheme.surface
    isCorrectOption -> quizColors.correctContainer
    isSelected -> quizColors.wrongContainer
    else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.65f)
  }

  val borderColor = when {
    !isAnswered -> MaterialTheme.colorScheme.outlineVariant
    isCorrectOption -> quizColors.correct
    isSelected -> quizColors.wrong
    else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
  }

  val borderWidth = if (isAnswered && (isCorrectOption || isSelected)) 1.5.dp else 1.dp

  val badgeBg = when {
    !isAnswered -> MaterialTheme.colorScheme.surfaceVariant
    isCorrectOption -> quizColors.correct
    isSelected -> quizColors.wrong
    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
  }

  val badgeFg = when {
    !isAnswered -> MaterialTheme.colorScheme.onSurfaceVariant
    isCorrectOption || isSelected -> MaterialTheme.colorScheme.onPrimary
    else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
  }

  Surface(
    shape = RoundedCornerShape(14.dp),
    color = bgColor,
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(14.dp))
      .border(borderWidth, borderColor, RoundedCornerShape(14.dp))
      .clickable(enabled = !isAnswered, onClick = onClick),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier = Modifier
          .size(30.dp)
          .clip(CircleShape)
          .background(badgeBg),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = letter,
          style = MaterialTheme.typography.labelLarge,
          color = badgeFg,
        )
      }

      Spacer(modifier = Modifier.width(12.dp))

      Text(
        text = text,
        style = MaterialTheme.typography.bodyLarge,
        color = if (isAnswered && !isCorrectOption && !isSelected) {
          MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
        } else {
          MaterialTheme.colorScheme.onSurface
        },
        modifier = Modifier.weight(1f),
      )

      if (isAnswered && isCorrectOption) {
        Spacer(modifier = Modifier.width(8.dp))
        Icon(
          imageVector = Icons.Filled.CheckCircle,
          contentDescription = "正确选项",
          tint = quizColors.correct,
          modifier = Modifier.size(20.dp),
        )
      } else if (isAnswered && isSelected) {
        Spacer(modifier = Modifier.width(8.dp))
        Icon(
          imageVector = Icons.Filled.Cancel,
          contentDescription = "误选选项",
          tint = quizColors.wrong,
          modifier = Modifier.size(20.dp),
        )
      }
    }
  }
}

@Composable
private fun QuizResultView(
  quizState: ActiveQuizState,
  onRetryMistakes: () -> Unit,
  onClose: () -> Unit,
) {
  val quizColors = LocalQuizColors.current
  val wrongQuestions = remember(quizState) {
    quizState.wrongIndices.mapNotNull { idx ->
      val q = quizState.questions.getOrNull(idx) ?: return@mapNotNull null
      val chosen = quizState.selectedAnswers[idx] ?: return@mapNotNull null
      q to chosen
    }
  }

  val accuracy = quizState.accuracyPercent
  val ringColor = when {
    accuracy >= 80 -> quizColors.correct
    accuracy >= 60 -> MaterialTheme.colorScheme.primary
    else -> quizColors.wrong
  }
  val trackColor = MaterialTheme.colorScheme.surfaceVariant

  Scaffold(
    containerColor = MaterialTheme.colorScheme.background,
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      LazyColumn(
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 640.dp),
      ) {
        item {
          Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
              .fillMaxWidth()
              .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp)),
          ) {
            Column(
              modifier = Modifier.padding(24.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Text(
                text = quizState.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )

              Spacer(modifier = Modifier.height(20.dp))

              Box(
                modifier = Modifier.size(144.dp),
                contentAlignment = Alignment.Center,
              ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                  val stroke = 12.dp.toPx()
                  drawArc(
                    color = trackColor,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                  )
                  drawArc(
                    color = ringColor,
                    startAngle = -90f,
                    sweepAngle = 360f * (accuracy / 100f),
                    useCenter = false,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                  )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                  Text(
                    text = "$accuracy%",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = ringColor,
                  )
                  Text(
                    text = "正确率",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }

              Spacer(modifier = Modifier.height(22.dp))

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
              ) {
                ResultMetric("答对/已答", "${quizState.correctCount}/${quizState.answeredCount}")
                ResultMetric("错题数", "${wrongQuestions.size}")
                ResultMetric("用时", formatDuration(quizState.elapsedSeconds))
              }

              if (quizState.saveError != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                  text = quizState.saveError,
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.error,
                )
              }

              Spacer(modifier = Modifier.height(22.dp))

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                if (wrongQuestions.isNotEmpty()) {
                  Button(
                    onClick = onRetryMistakes,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                      .weight(1f)
                      .height(48.dp)
                      .testTag("retry_mistakes_button"),
                  ) {
                    Icon(
                      imageVector = Icons.Filled.Replay,
                      contentDescription = null,
                      modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("重练错题")
                  }
                }
                OutlinedButton(
                  onClick = onClose,
                  shape = RoundedCornerShape(14.dp),
                  modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("back_to_bank_button"),
                ) {
                  Text("返回题库")
                }
              }
            }
          }
        }

        if (wrongQuestions.isNotEmpty()) {
          item {
            Text(
              text = "本轮错题速览 (${wrongQuestions.size})",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onBackground,
            )
          }

          items(wrongQuestions, key = { it.first.id }) { (question, chosen) ->
            MistakeSummaryCard(question = question, chosenIndex = chosen)
          }
        }
      }
    }
  }
}

@Composable
private fun ResultMetric(label: String, value: String) {
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Text(
      text = value,
      style = MaterialTheme.typography.titleLarge,
      fontWeight = FontWeight.Bold,
      color = MaterialTheme.colorScheme.onSurface,
    )
    Spacer(modifier = Modifier.height(2.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

@Composable
private fun MistakeSummaryCard(question: ChoiceQuestion, chosenIndex: Int) {
  val quizColors = LocalQuizColors.current
  val wrongText = question.options.getOrNull(chosenIndex) ?: ""
  val correctText = question.options.getOrNull(question.correctIndex) ?: ""

  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
    modifier = Modifier
      .fillMaxWidth()
      .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp)),
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Text(
        text = question.stem,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Spacer(modifier = Modifier.height(10.dp))
      Text(
        text = "误选：${question.optionLetter(chosenIndex)}. $wrongText",
        style = MaterialTheme.typography.bodyMedium,
        color = quizColors.wrong,
      )
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = "正解：${question.optionLetter(question.correctIndex)}. $correctText",
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.Medium,
        color = quizColors.correct,
      )
    }
  }
}

fun formatDuration(totalSeconds: Int): String {
  val mins = totalSeconds / 60
  val secs = totalSeconds % 60
  return "%02d:%02d".format(mins, secs)
}
