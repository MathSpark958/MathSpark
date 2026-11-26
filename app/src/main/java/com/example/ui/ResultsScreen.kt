package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.AgeTier
import com.example.model.LevelCatalog
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CoralContainer
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.SparkGold
import com.example.ui.theme.SparkGoldLight
import com.example.viewmodel.RoundSummary

@Composable
fun ResultsScreen(
  summary: RoundSummary,
  isCloudSynced: Boolean,
  onPlayAgain: (AgeTier, Int) -> Unit,
  onPlayNextLevel: (AgeTier, Int) -> Unit,
  onBackToHome: () -> Unit,
  onPromptSignIn: () -> Unit,
) {
  BackHandler { onBackToHome() }

  val accuracy = if (summary.totalAnswered > 0) {
    ((summary.correctCount * 100f) / summary.totalAnswered).toInt()
  } else {
    0
  }
  val levelSpec = LevelCatalog.specFor(summary.tier, summary.level)

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .statusBarsPadding()
      .navigationBarsPadding(),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier = Modifier
        .widthIn(max = 520.dp)
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      Surface(
        color = summary.tier.badgeBackground,
        shape = RoundedCornerShape(50),
      ) {
        Text(
          text = "${summary.tier.ageLabel} • Level ${summary.level}: ${levelSpec.title}",
          style = MaterialTheme.typography.labelLarge,
          color = if (summary.tier.isDarkCard) Color.White else summary.tier.primaryColor,
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
        )
      }

      Spacer(Modifier.height(18.dp))

      Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        for (i in 1..3) {
          Icon(
            imageVector = if (i <= summary.starsEarned) Icons.Filled.Star else Icons.Outlined.StarOutline,
            contentDescription = null,
            tint = if (i <= summary.starsEarned) SparkGold else MaterialTheme.colorScheme.outline,
            modifier = Modifier.size(if (i == 2) 56.dp else 44.dp),
          )
        }
      }

      Spacer(Modifier.height(12.dp))

      Text(
        text = when (summary.starsEarned) {
          3 -> "Unstoppable!"
          2 -> "Great Sprint!"
          1 -> "Level Cleared!"
          else -> "Time's Up! Keep Going!"
        },
        style = MaterialTheme.typography.displayMedium,
        textAlign = TextAlign.Center,
      )

      Spacer(Modifier.height(12.dp))

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (summary.isNewHighScore) {
          Surface(color = SparkGoldLight, shape = RoundedCornerShape(50)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.EmojiEvents,
                contentDescription = null,
                tint = SparkGold,
                modifier = Modifier.size(16.dp),
              )
              Spacer(Modifier.width(4.dp))
              Text(
                text = "New High Score!",
                style = MaterialTheme.typography.labelLarge,
                color = Color(0xFF92400E),
              )
            }
          }
        }
        if (summary.unlockedNextLevel && summary.nextLevelNumber != null) {
          Surface(color = EmeraldContainer, shape = RoundedCornerShape(50)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.LockOpen,
                contentDescription = null,
                tint = EmeraldSuccess,
                modifier = Modifier.size(16.dp),
              )
              Spacer(Modifier.width(4.dp))
              Text(
                text = "Level ${summary.nextLevelNumber} Unlocked!",
                style = MaterialTheme.typography.labelLarge,
                color = EmeraldSuccess,
              )
            }
          }
        }
      }

      Spacer(Modifier.height(20.dp))

      Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(20.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Text(
            text = "${summary.score}",
            style = MaterialTheme.typography.displayLarge,
            color = summary.tier.primaryColor,
            modifier = Modifier.testTag("final_score_text"),
          )
          Text(
            text = "TOTAL SCORE",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(Modifier.height(16.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
          ) {
            ResultMetric(label = "Correct", value = "${summary.correctCount}/${summary.totalAnswered}")
            ResultMetric(label = "Accuracy", value = "$accuracy%")
            ResultMetric(label = "Best Streak", value = "${summary.bestStreak}")
          }
        }
      }

      if (summary.saveErrorMessage != null) {
        Spacer(Modifier.height(12.dp))
        Surface(color = CoralContainer, shape = MaterialTheme.shapes.small, modifier = Modifier.fillMaxWidth()) {
          Text(
            text = summary.saveErrorMessage,
            color = CoralAlert,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(12.dp),
          )
        }
      }

      if (!isCloudSynced) {
        Spacer(Modifier.height(14.dp))
        OutlinedButton(
          onClick = onPromptSignIn,
          shape = MaterialTheme.shapes.medium,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text("Sign in with Google to save scores permanently")
        }
      }

      Spacer(Modifier.height(24.dp))

      val nextLevel = summary.nextLevelNumber
      if (nextLevel != null) {
        Button(
          onClick = { onPlayNextLevel(summary.tier, nextLevel) },
          shape = MaterialTheme.shapes.medium,
          colors = ButtonDefaults.buttonColors(containerColor = summary.tier.primaryColor),
          modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .testTag("play_next_level_button"),
        ) {
          Icon(imageVector = Icons.Filled.PlayArrow, contentDescription = null)
          Spacer(Modifier.width(8.dp))
          Text(
            text = "Play Level $nextLevel (60s)",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
        }
        Spacer(Modifier.height(10.dp))
      }

      Button(
        onClick = { onPlayAgain(summary.tier, summary.level) },
        shape = MaterialTheme.shapes.medium,
        colors = if (nextLevel == null) {
          ButtonDefaults.buttonColors(containerColor = summary.tier.primaryColor)
        } else {
          ButtonDefaults.filledTonalButtonColors()
        },
        modifier = Modifier
          .fillMaxWidth()
          .height(52.dp)
          .testTag("play_again_button"),
      ) {
        Icon(imageVector = Icons.Filled.Refresh, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text(
          text = "Play Level ${summary.level} Again",
          style = MaterialTheme.typography.titleMedium,
        )
      }

      Spacer(Modifier.height(10.dp))

      OutlinedButton(
        onClick = onBackToHome,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
          .fillMaxWidth()
          .height(52.dp)
          .testTag("back_to_home_button"),
      ) {
        Icon(imageVector = Icons.Filled.Home, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text(
          text = "Back to Levels",
          style = MaterialTheme.typography.titleMedium,
        )
      }
    }
  }
}

@Composable
private fun ResultMetric(label: String, value: String) {
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Text(
      text = value,
      style = MaterialTheme.typography.headlineMedium,
      color = MaterialTheme.colorScheme.onSurface,
    )
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}
