package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ChapterStatEntity
import com.example.data.local.QuizSessionEntity
import com.example.data.local.WrongQuestionEntity
import com.example.data.model.QuestionBank
import com.example.ui.UiState
import com.example.ui.theme.LocalQuizColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun AnalyticsScreen(
  questionBankState: UiState<QuestionBank>,
  quizSessionsState: UiState<List<QuizSessionEntity>>,
  chapterStatsState: UiState<List<ChapterStatEntity>>,
  wrongQuestionsState: UiState<List<WrongQuestionEntity>>,
  onDeleteSession: (Long) -> Unit,
  modifier: Modifier = Modifier,
) {
  val sessions = (quizSessionsState as? UiState.Success)?.data ?: emptyList()
  val chapterStats = (chapterStatsState as? UiState.Success)?.data ?: emptyList()
  val wrongRecords = (wrongQuestionsState as? UiState.Success)?.data ?: emptyList()
  val bank = (questionBankState as? UiState.Success)?.data

  val isLoading = quizSessionsState is UiState.Loading && chapterStatsState is UiState.Loading

  val totalAnswered = remember(sessions) { sessions.sumOf { it.totalCount } }
  val totalCorrect = remember(sessions) { sessions.sumOf { it.correctCount } }
  val avgAccuracy = remember(totalAnswered, totalCorrect) {
    if (totalAnswered == 0) 0 else ((totalCorrect.toDouble() / totalAnswered.toDouble()) * 100.0).roundToInt()
  }
  val pendingWrong = remember(wrongRecords) { wrongRecords.count { !it.mastered } }

  if (isLoading) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
      CircularProgressIndicator()
    }
    return
  }

  val errorMsg = (quizSessionsState as? UiState.Error)?.message
    ?: (chapterStatsState as? UiState.Error)?.message

  LazyColumn(
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
    modifier = modifier.fillMaxSize(),
  ) {
    item {
      Column {
        Text(
          text = "成绩分析",
          style = MaterialTheme.typography.headlineMedium,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = "已完成 ${sessions.size} 次练习 · 数据已保存至本地",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    if (errorMsg != null) {
      item {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.errorContainer,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = errorMsg,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.padding(14.dp),
          )
        }
      }
    }

    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        KpiCard(
          label = "累计刷题",
          value = "$totalAnswered",
          unit = "题",
          modifier = Modifier.weight(1f),
        )
        KpiCard(
          label = "平均正确率",
          value = if (totalAnswered > 0) "$avgAccuracy" else "--",
          unit = if (totalAnswered > 0) "%" else "",
          modifier = Modifier.weight(1f),
        )
        KpiCard(
          label = "待消灭错题",
          value = "$pendingWrong",
          unit = "题",
          modifier = Modifier.weight(1f),
        )
      }
    }

    if (sessions.isEmpty()) {
      item {
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = MaterialTheme.colorScheme.surface,
          modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp)),
        ) {
          Column(
            modifier = Modifier.padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Icon(
              imageVector = Icons.Outlined.Analytics,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(44.dp),
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
              text = "暂无成绩分析数据",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = "完成一次章节练习或随机测验后，这里将展示正确率趋势与各章节掌握分布。",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    } else {
      item {
        val recentAscending = remember(sessions) {
          sessions.take(10).reversed()
        }
        AccuracyTrendCard(sessions = recentAscending)
      }

      if (chapterStats.isNotEmpty()) {
        item {
          ChapterBreakdownCard(
            chapterStats = chapterStats,
            bank = bank,
          )
        }
      }

      item {
        Text(
          text = "最近练习记录",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onBackground,
          modifier = Modifier.padding(top = 4.dp),
        )
      }

      items(sessions.take(20), key = { it.id }) { session ->
        SessionHistoryCard(
          session = session,
          onDelete = { onDeleteSession(session.id) },
        )
      }
    }
  }
}

@Composable
private fun KpiCard(
  label: String,
  value: String,
  unit: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
    modifier = modifier
      .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp)),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Row(verticalAlignment = Alignment.Bottom) {
        Text(
          text = value,
          style = MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
        )
        if (unit.isNotEmpty()) {
          Spacer(modifier = Modifier.width(2.dp))
          Text(
            text = unit,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 3.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun AccuracyTrendCard(sessions: List<QuizSessionEntity>) {
  val lineColor = MaterialTheme.colorScheme.primary
  val gridColor = MaterialTheme.colorScheme.outlineVariant
  val surfaceColor = MaterialTheme.colorScheme.surface

  Surface(
    shape = RoundedCornerShape(18.dp),
    color = surfaceColor,
    modifier = Modifier
      .fillMaxWidth()
      .border(1.dp, gridColor, RoundedCornerShape(18.dp)),
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "近期正确率趋势",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = "最近 ${sessions.size} 次",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Spacer(modifier = Modifier.height(16.dp))

      Canvas(
        modifier = Modifier
          .fillMaxWidth()
          .height(140.dp),
      ) {
        val padH = 12.dp.toPx()
        val padV = 12.dp.toPx()
        val plotW = (size.width - padH * 2).coerceAtLeast(1f)
        val plotH = (size.height - padV * 2).coerceAtLeast(1f)

        listOf(0.6f, 0.8f).forEach { pct ->
          val y = padV + plotH * (1f - pct)
          drawLine(
            color = gridColor,
            start = Offset(padH, y),
            end = Offset(padH + plotW, y),
            strokeWidth = 1.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f)),
          )
        }

        val points = sessions.mapIndexed { idx, rec ->
          val x = if (sessions.size == 1) {
            padH + plotW / 2f
          } else {
            padH + plotW * (idx.toFloat() / (sessions.size - 1).toFloat())
          }
          val ratio = rec.accuracyPercent.coerceIn(0, 100).toFloat() / 100f
          val y = padV + plotH * (1f - ratio)
          Offset(x, y)
        }

        if (points.size >= 2) {
          val linePath = Path().apply {
            moveTo(points.first().x, points.first().y)
            for (i in 1 until points.size) {
              lineTo(points[i].x, points[i].y)
            }
          }
          val fillPath = Path().apply {
            addPath(linePath)
            lineTo(points.last().x, padV + plotH)
            lineTo(points.first().x, padV + plotH)
            close()
          }
          drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
              colors = listOf(lineColor.copy(alpha = 0.22f), lineColor.copy(alpha = 0.0f)),
              startY = padV,
              endY = padV + plotH,
            ),
          )
          drawPath(
            path = linePath,
            color = lineColor,
            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
          )
        }

        points.forEach { pt ->
          drawCircle(color = surfaceColor, radius = 5.dp.toPx(), center = pt)
          drawCircle(color = lineColor, radius = 3.5.dp.toPx(), center = pt)
        }
      }

      Spacer(modifier = Modifier.height(6.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = "虚线参考：60% / 80%",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = "最新：${sessions.last().accuracyPercent}%",
          style = MaterialTheme.typography.labelSmall,
          color = lineColor,
        )
      }
    }
  }
}

@Composable
private fun ChapterBreakdownCard(
  chapterStats: List<ChapterStatEntity>,
  bank: QuestionBank?,
) {
  val quizColors = LocalQuizColors.current

  Surface(
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surface,
    modifier = Modifier
      .fillMaxWidth()
      .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp)),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = "各章节掌握情况",
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )

      chapterStats.forEach { stat ->
        val acc = if (stat.answeredTotal > 0) {
          ((stat.correctTotal.toDouble() / stat.answeredTotal.toDouble()) * 100.0).roundToInt().coerceIn(0, 100)
        } else {
          0
        }
        val chBank = bank?.chapters?.firstOrNull { it.chapterIndex == stat.chapterIndex }
        val displayTitle = chBank?.shortTitle ?: stat.chapterTitle
        val barColor = when {
          acc >= 85 -> quizColors.correct
          acc >= 65 -> MaterialTheme.colorScheme.primary
          else -> quizColors.wrong
        }

        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "${stat.chapterIndex + 1}. $displayTitle",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "$acc% (${stat.correctTotal}/${stat.answeredTotal})",
              style = MaterialTheme.typography.labelMedium,
              color = barColor,
            )
          }
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(8.dp)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.surfaceVariant),
          ) {
            Box(
              modifier = Modifier
                .fillMaxWidth(fraction = (acc / 100f).coerceAtLeast(0.03f))
                .fillMaxHeight()
                .clip(CircleShape)
                .background(barColor),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun SessionHistoryCard(
  session: QuizSessionEntity,
  onDelete: () -> Unit,
) {
  val quizColors = LocalQuizColors.current
  val acc = session.accuracyPercent
  val accColor = when {
    acc >= 80 -> quizColors.correct
    acc >= 60 -> MaterialTheme.colorScheme.primary
    else -> quizColors.wrong
  }
  val modeLabel = when (session.mode) {
    "random" -> "随机测验"
    "wrong_review" -> "错题重练"
    else -> "章节练习"
  }
  val dateText = remember(session.createdAtMillis) {
    SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date(session.createdAtMillis))
  }

  Surface(
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surface,
    modifier = Modifier
      .fillMaxWidth()
      .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp)),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier = Modifier
          .size(46.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(accColor.copy(alpha = 0.12f)),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = "$acc%",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
          color = accColor,
        )
      }

      Spacer(modifier = Modifier.width(12.dp))

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = session.chapterTitle,
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
          text = "$modeLabel · ${session.correctCount}/${session.totalCount} 题 · ${formatDuration(session.durationSeconds)} · $dateText",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      IconButton(
        onClick = onDelete,
        modifier = Modifier.testTag("delete_session_${session.id}"),
      ) {
        Icon(
          imageVector = Icons.Filled.DeleteOutline,
          contentDescription = "删除记录",
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(20.dp),
        )
      }
    }
  }
}
