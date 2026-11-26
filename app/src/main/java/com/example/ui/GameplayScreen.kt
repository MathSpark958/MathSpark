package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AgeTier
import com.example.model.LevelCatalog
import com.example.model.VisualCountingCue
import com.example.model.VisualObjectKind
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CoralContainer
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SparkGold
import com.example.viewmodel.ActiveRoundState
import com.example.viewmodel.AnswerFeedback
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun GameplayScreen(
  roundState: ActiveRoundState,
  onSelectAnswer: (String) -> Unit,
  onExitRound: () -> Unit,
) {
  BackHandler { onExitRound() }

  val tier = roundState.tier
  val isDarkArena = tier == AgeTier.AGES_13_18
  val bgColors = when (tier) {
    AgeTier.AGES_3_5 -> listOf(Color(0xFFFFF7ED), Color(0xFFFEF3C7))
    AgeTier.AGES_6_13 -> listOf(Color(0xFFEFF6FF), Color(0xFFE0E7FF))
    AgeTier.AGES_13_18 -> listOf(Color(0xFF0F172A), Color(0xFF1E1B4B))
  }
  val primaryTextColor = if (isDarkArena) Color.White else MaterialTheme.colorScheme.onBackground
  val mutedTextColor = if (isDarkArena) Color(0xFFCBD5E1) else MaterialTheme.colorScheme.onSurfaceVariant

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(Brush.verticalGradient(bgColors))
      .statusBarsPadding()
      .navigationBarsPadding(),
    contentAlignment = Alignment.TopCenter,
  ) {
    Column(
      modifier = Modifier
        .widthIn(max = 640.dp)
        .fillMaxSize()
        .padding(horizontal = 18.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      // Top HUD: Exit, 60s Countdown Timer, Score + Multiplier
      GameplayHud(
        roundState = roundState,
        primaryTextColor = primaryTextColor,
        isDarkArena = isDarkArena,
        onExitRound = onExitRound,
      )

      // Question Stage
      val question = roundState.currentQuestion
      if (question != null) {
        AnimatedContent(
          targetState = question,
          transitionSpec = {
            (fadeIn() + scaleIn(initialScale = 0.94f)) togetherWith fadeOut()
          },
          label = "questionTransition",
          modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        ) { q ->
          val levelSpec = LevelCatalog.specFor(tier, roundState.level)
          Card(
            shape = MaterialTheme.shapes.extraLarge,
            colors = CardDefaults.cardColors(
              containerColor = if (isDarkArena) Color(0xFF1E293B) else Color.White,
            ),
            border = if (isDarkArena) BorderStroke(1.dp, tier.secondaryColor.copy(alpha = 0.35f)) else null,
            elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
            modifier = Modifier.fillMaxSize(),
          ) {
            Column(
              modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.Center,
            ) {
              Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Surface(
                  color = tier.primaryColor.copy(alpha = 0.16f),
                  shape = RoundedCornerShape(50),
                ) {
                  Text(
                    text = "Level ${roundState.level} • ${levelSpec.title}",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isDarkArena) tier.secondaryColor else tier.primaryColor,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                  )
                }
                if (roundState.streak >= 4) {
                  Surface(
                    color = SparkGold.copy(alpha = 0.22f),
                    shape = RoundedCornerShape(50),
                  ) {
                    Text(
                      text = "Streak Boost!",
                      style = MaterialTheme.typography.labelLarge,
                      color = SparkGold,
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                  }
                }
              }

              Spacer(Modifier.height(14.dp))

              Text(
                text = q.promptText,
                style = MaterialTheme.typography.titleMedium,
                color = mutedTextColor,
                textAlign = TextAlign.Center,
              )

              if (q.visualCue != null) {
                Spacer(Modifier.height(16.dp))
                VisualCountingBoard(cue = q.visualCue)
              }

              Spacer(Modifier.height(16.dp))

              Text(
                text = q.equationText,
                style = MaterialTheme.typography.displayLarge.copy(
                  fontSize = if (q.equationText.length > 14) 32.sp else 44.sp,
                ),
                color = primaryTextColor,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("question_equation"),
              )

              Spacer(Modifier.height(16.dp))

              AnimatedVisibility(visible = roundState.feedback != null) {
                roundState.feedback?.let { fb ->
                  FeedbackBanner(feedback = fb)
                }
              }
            }
          }
        }
      }

      // 2x2 Tactile Answer Grid
      if (question != null) {
        AnswerGrid(
          options = question.options,
          correctOption = question.correctOption,
          feedback = roundState.feedback,
          tier = tier,
          isDarkArena = isDarkArena,
          onSelect = onSelectAnswer,
        )
      }
    }
  }
}

@Composable
private fun GameplayHud(
  roundState: ActiveRoundState,
  primaryTextColor: Color,
  isDarkArena: Boolean,
  onExitRound: () -> Unit,
) {
  val timerColor by animateColorAsState(
    targetValue = when {
      roundState.remainingSeconds <= 5 -> CoralAlert
      roundState.remainingSeconds <= 15 -> SparkGold
      else -> roundState.tier.primaryColor
    },
    label = "timerColor",
  )

  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    IconButton(
      onClick = onExitRound,
      modifier = Modifier
        .size(48.dp)
        .clip(CircleShape)
        .background(if (isDarkArena) Color.White.copy(alpha = 0.1f) else Color.Black.copy(alpha = 0.06f))
        .testTag("exit_game_button"),
    ) {
      Icon(
        imageVector = Icons.Filled.Close,
        contentDescription = "Exit game",
        tint = primaryTextColor,
      )
    }

    // 60-Second Countdown Ring
    Box(
      contentAlignment = Alignment.Center,
      modifier = Modifier.size(72.dp),
    ) {
      CircularProgressIndicator(
        progress = { roundState.progressFraction },
        color = timerColor,
        trackColor = timerColor.copy(alpha = 0.2f),
        strokeWidth = 6.dp,
        modifier = Modifier.fillMaxSize(),
      )
      Text(
        text = "${roundState.remainingSeconds}s",
        fontFamily = JetBrainsMonoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        color = timerColor,
        modifier = Modifier.testTag("countdown_timer"),
      )
    }

    // Score & Streak Pill
    Column(horizontalAlignment = Alignment.End) {
      Surface(
        color = if (isDarkArena) Color(0xFF312E81) else Color.White,
        shape = RoundedCornerShape(16.dp),
        shadowElevation = 2.dp,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
        ) {
          Text(
            text = "${roundState.score}",
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            color = primaryTextColor,
            modifier = Modifier.testTag("score_value"),
          )
          Text(
            text = " pts",
            style = MaterialTheme.typography.bodyMedium,
            color = if (isDarkArena) Color(0xFFCBD5E1) else MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      if (roundState.streak >= 2) {
        Spacer(Modifier.height(4.dp))
        Surface(
          color = SparkGold.copy(alpha = 0.22f),
          shape = RoundedCornerShape(50),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.LocalFireDepartment,
              contentDescription = null,
              tint = SparkGold,
              modifier = Modifier.size(14.dp),
            )
            Spacer(Modifier.width(3.dp))
            Text(
              text = "${roundState.streak} • ×${roundState.multiplier}",
              style = MaterialTheme.typography.labelMedium,
              color = SparkGold,
            )
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VisualCountingBoard(cue: VisualCountingCue) {
  val isSubtraction = cue.operatorSymbol == "−"
  Surface(
    color = Color(0xFFFFFBEB),
    shape = MaterialTheme.shapes.large,
    border = BorderStroke(1.5.dp, Color(0xFFFDE68A)),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
    ) {
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        maxItemsInEachRow = 5,
      ) {
        for (i in 0 until cue.groupACount) {
          val crossedOut = isSubtraction && i >= (cue.groupACount - cue.groupBCount)
          CountingToken(
            kind = cue.objectKind,
            dimmed = crossedOut,
          )
        }
      }

      if (cue.groupBCount > 0 && cue.operatorSymbol == "+") {
        Text(
          text = "+",
          style = MaterialTheme.typography.headlineLarge,
          color = Color(0xFFEA580C),
          modifier = Modifier.padding(horizontal = 12.dp),
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
          verticalArrangement = Arrangement.spacedBy(8.dp),
          maxItemsInEachRow = 5,
        ) {
          repeat(cue.groupBCount) {
            CountingToken(kind = cue.objectKind, dimmed = false)
          }
        }
      }
    }
  }
}

@Composable
private fun CountingToken(
  kind: VisualObjectKind,
  dimmed: Boolean,
) {
  val alpha = if (dimmed) 0.25f else 1f
  when (kind) {
    VisualObjectKind.STARS -> Icon(
      imageVector = Icons.Filled.Star,
      contentDescription = null,
      tint = Color(0xFFF59E0B).copy(alpha = alpha),
      modifier = Modifier.size(34.dp),
    )
    VisualObjectKind.HEARTS -> Icon(
      imageVector = Icons.Filled.Favorite,
      contentDescription = null,
      tint = Color(0xFFF43F5E).copy(alpha = alpha),
      modifier = Modifier.size(32.dp),
    )
    VisualObjectKind.APPLES -> Canvas(modifier = Modifier.size(30.dp)) {
      drawCircle(color = Color(0xFFEF4444).copy(alpha = alpha), radius = size.minDimension * 0.42f)
      drawLine(
        color = Color(0xFF78350F).copy(alpha = alpha),
        start = Offset(size.width * 0.5f, size.height * 0.14f),
        end = Offset(size.width * 0.56f, 0f),
        strokeWidth = 4f,
      )
      drawCircle(
        color = Color(0xFF22C55E).copy(alpha = alpha),
        radius = size.minDimension * 0.14f,
        center = Offset(size.width * 0.66f, size.height * 0.14f),
      )
    }
    VisualObjectKind.BLOCKS -> Canvas(modifier = Modifier.size(30.dp)) {
      drawRoundRect(
        color = Color(0xFF3B82F6).copy(alpha = alpha),
        size = Size(size.width * 0.86f, size.height * 0.86f),
        topLeft = Offset(size.width * 0.07f, size.height * 0.07f),
        cornerRadius = CornerRadius(10f, 10f),
      )
    }
    VisualObjectKind.GEMS -> Canvas(modifier = Modifier.size(30.dp)) {
      val path = Path().apply {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = size.minDimension * 0.45f
        for (i in 0 until 6) {
          val angle = Math.toRadians((60 * i - 30).toDouble())
          val x = cx + (r * cos(angle)).toFloat()
          val y = cy + (r * sin(angle)).toFloat()
          if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
      }
      drawPath(path = path, color = Color(0xFF14B8A6).copy(alpha = alpha))
    }
  }
}

@Composable
private fun FeedbackBanner(feedback: AnswerFeedback) {
  Surface(
    color = if (feedback.isCorrect) EmeraldContainer else CoralContainer,
    shape = RoundedCornerShape(50),
  ) {
    Text(
      text = if (feedback.isCorrect) {
        "Awesome! +${feedback.pointsAwarded} pts"
      } else {
        "Answer: ${feedback.explanation}"
      },
      style = MaterialTheme.typography.titleMedium,
      color = if (feedback.isCorrect) EmeraldSuccess else CoralAlert,
      fontWeight = FontWeight.Bold,
      modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
    )
  }
}

@Composable
private fun AnswerGrid(
  options: List<String>,
  correctOption: String,
  feedback: AnswerFeedback?,
  tier: AgeTier,
  isDarkArena: Boolean,
  onSelect: (String) -> Unit,
) {
  Column(
    verticalArrangement = Arrangement.spacedBy(12.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    val rows = options.chunked(2)
    rows.forEachIndexed { rowIndex, rowOptions ->
      Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        rowOptions.forEachIndexed { colIndex, option ->
          val flatIndex = rowIndex * 2 + colIndex
          val isSelected = feedback?.selectedOption == option
          val isCorrectAnswer = option == correctOption
          val buttonColor = when {
            feedback == null -> if (isDarkArena) Color(0xFF312E81) else Color.White
            isCorrectAnswer -> EmeraldSuccess
            isSelected -> CoralAlert
            else -> if (isDarkArena) Color(0xFF1E293B) else Color(0xFFF1F5F9)
          }
          val textColor = when {
            feedback != null && (isCorrectAnswer || isSelected) -> Color.White
            isDarkArena -> Color.White
            else -> MaterialTheme.colorScheme.onSurface
          }
          val scale by animateFloatAsState(
            targetValue = if (isSelected) 0.96f else 1f,
            animationSpec = spring(stiffness = Spring.StiffnessMedium),
            label = "btnScale",
          )

          Button(
            onClick = { onSelect(option) },
            enabled = feedback == null,
            shape = MaterialTheme.shapes.large,
            colors = ButtonDefaults.buttonColors(
              containerColor = buttonColor,
              contentColor = textColor,
              disabledContainerColor = buttonColor,
              disabledContentColor = textColor,
            ),
            border = if (feedback == null) {
              BorderStroke(2.dp, tier.primaryColor.copy(alpha = if (isDarkArena) 0.65f else 0.25f))
            } else null,
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 3.dp),
            modifier = Modifier
              .weight(1f)
              .height(82.dp)
              .scale(scale)
              .testTag("answer_option_$flatIndex"),
          ) {
            Text(
              text = option,
              style = MaterialTheme.typography.headlineLarge,
              color = textColor,
            )
          }
        }
      }
    }
  }
}
