package com.example.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.model.AgeTier
import com.example.model.GameSession
import com.example.model.UiState
import com.example.ui.theme.SparkGold

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryBottomSheet(
  sessionsState: UiState<List<GameSession>>,
  onDismiss: () -> Unit,
) {
  ModalBottomSheet(onDismissRequest = onDismiss) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp)
        .padding(bottom = 28.dp),
    ) {
      Text(
        text = "Recent 60s Sprints",
        style = MaterialTheme.typography.headlineMedium,
      )
      Spacer(Modifier.height(12.dp))

      when (sessionsState) {
        is UiState.Loading -> {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(24.dp),
            horizontalArrangement = Arrangement.Center,
          ) {
            CircularProgressIndicator()
          }
        }
        is UiState.Error -> {
          Text(
            text = sessionsState.message,
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodyMedium,
          )
        }
        is UiState.Success -> {
          val sessions = sessionsState.data
          if (sessions.isEmpty()) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 28.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.Timer,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(40.dp),
              )
              Spacer(Modifier.height(8.dp))
              Text(
                text = "No rounds played yet. Start a 60-second sprint!",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          } else {
            LazyColumn(
              contentPadding = PaddingValues(vertical = 4.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
              modifier = Modifier.height(340.dp),
            ) {
              items(sessions, key = { it.id.ifBlank { "${it.tierId}_${it.level}_${it.score}" } }) { session ->
                val tier = AgeTier.fromId(session.tierId)
                Card(
                  shape = MaterialTheme.shapes.medium,
                  colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                      Surface(
                        color = tier.primaryColor,
                        shape = RoundedCornerShape(50),
                      ) {
                        Text(
                          text = "${tier.ageLabel} • Lv ${session.level}",
                          style = MaterialTheme.typography.labelMedium,
                          color = Color.White,
                          modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                      }
                      Text(
                        text = "${session.correctCount}/${session.totalAnswered} correct • Streak ${session.bestStreak}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }

                    Column(horizontalAlignment = Alignment.End) {
                      Text(
                        text = "${session.score} pts",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                      )
                      Row {
                        repeat(session.starsEarned.toInt()) {
                          Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = SparkGold,
                            modifier = Modifier.size(16.dp),
                          )
                        }
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}
