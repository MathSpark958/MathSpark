package com.example.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AgeTier
import com.example.model.LevelCatalog
import com.example.model.LevelSpec
import com.example.model.TierProgress
import com.example.model.UiState
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CoralContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.SparkGold

@Composable
fun HomeScreen(
  userDisplayName: String?,
  isCloudSynced: Boolean,
  selectedTier: AgeTier,
  tierProgressState: UiState<Map<AgeTier, TierProgress>>,
  onSelectTier: (AgeTier) -> Unit,
  onStartLevel: (AgeTier, Int) -> Unit,
  onOpenHistory: () -> Unit,
  onSignOutOrSignInClick: () -> Unit,
) {
  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .statusBarsPadding()
      .navigationBarsPadding()
  ) {
    HomeTopBar(
      userDisplayName = userDisplayName,
      isCloudSynced = isCloudSynced,
      onOpenHistory = onOpenHistory,
      onSignOutOrSignInClick = onSignOutOrSignInClick,
    )

    when (tierProgressState) {
      is UiState.Loading -> {
        Box(
          modifier = Modifier.fillMaxSize(),
          contentAlignment = Alignment.Center,
        ) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator()
            Spacer(Modifier.height(12.dp))
            Text(
              text = "Loading your math levels...",
              style = MaterialTheme.typography.bodyLarge,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
      is UiState.Error -> {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
          contentAlignment = Alignment.Center,
        ) {
          Surface(
            color = CoralContainer,
            shape = MaterialTheme.shapes.large,
          ) {
            Text(
              text = tierProgressState.message,
              color = CoralAlert,
              style = MaterialTheme.typography.bodyLarge,
              modifier = Modifier.padding(20.dp),
            )
          }
        }
      }
      is UiState.Success -> {
        val progressMap = tierProgressState.data
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
          val isExpanded = maxWidth >= 720.dp
          if (isExpanded) {
            Row(
              modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
              horizontalArrangement = Arrangement.spacedBy(20.dp),
            ) {
              LazyColumn(
                modifier = Modifier.weight(0.95f),
                contentPadding = PaddingValues(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
              ) {
                item {
                  OverallStatsBanner(progressMap = progressMap)
                }
                item {
                  Text(
                    text = "Choose Age Group",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(top = 4.dp),
                  )
                }
                items(AgeTier.entries, key = { it.id }) { tier ->
                  val prog = progressMap[tier] ?: TierProgress(tierId = tier.id)
                  AgeTierHeroCard(
                    tier = tier,
                    progress = prog,
                    isSelected = tier == selectedTier,
                    onClick = { onSelectTier(tier) },
                    modifier = Modifier.fillMaxWidth(),
                  )
                }
              }

              LevelRoadmapList(
                tier = selectedTier,
                progress = progressMap[selectedTier] ?: TierProgress(tierId = selectedTier.id),
                onStartLevel = { level -> onStartLevel(selectedTier, level) },
                modifier = Modifier.weight(1.25f),
              )
            }
          } else {
            LazyColumn(
              modifier = Modifier.fillMaxSize(),
              contentPadding = PaddingValues(bottom = 24.dp),
              verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
              item {
                Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                  OverallStatsBanner(progressMap = progressMap)
                }
              }
              item {
                Text(
                  text = "Pick Your Age Tier",
                  style = MaterialTheme.typography.titleLarge,
                  modifier = Modifier.padding(horizontal = 16.dp),
                )
                Spacer(Modifier.height(10.dp))
                LazyRow(
                  contentPadding = PaddingValues(horizontal = 16.dp),
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  items(AgeTier.entries, key = { it.id }) { tier ->
                    val prog = progressMap[tier] ?: TierProgress(tierId = tier.id)
                    AgeTierHeroCard(
                      tier = tier,
                      progress = prog,
                      isSelected = tier == selectedTier,
                      onClick = { onSelectTier(tier) },
                      modifier = Modifier.width(268.dp),
                    )
                  }
                }
              }

              val activeProgress = progressMap[selectedTier] ?: TierProgress(tierId = selectedTier.id)
              val levels = LevelCatalog.levelsFor(selectedTier)
              item {
                LevelRoadmapHeader(
                  tier = selectedTier,
                  progress = activeProgress,
                  modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
              }
              items(levels, key = { "${selectedTier.id}_${it.level}" }) { spec ->
                val unlocked = spec.level <= activeProgress.unlockedLevel.toInt()
                val stars = activeProgress.starsForLevel(spec.level)
                LevelCard(
                  tier = selectedTier,
                  spec = spec,
                  isUnlocked = unlocked,
                  starsEarned = stars,
                  onStartClick = { onStartLevel(selectedTier, spec.level) },
                  modifier = Modifier.padding(horizontal = 16.dp),
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun HomeTopBar(
  userDisplayName: String?,
  isCloudSynced: Boolean,
  onOpenHistory: () -> Unit,
  onSignOutOrSignInClick: () -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 16.dp, vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Image(
        painter = painterResource(id = R.drawable.ic_launcher_art),
        contentDescription = "MathSpark logo",
        contentScale = ContentScale.Crop,
        modifier = Modifier
          .size(40.dp)
          .clip(RoundedCornerShape(12.dp)),
      )
      Column {
        Text(
          text = "MathSpark",
          style = MaterialTheme.typography.headlineMedium,
          color = MaterialTheme.colorScheme.onBackground,
        )
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Icon(
            imageVector = if (isCloudSynced) Icons.Filled.CloudDone else Icons.Filled.CloudOff,
            contentDescription = null,
            tint = if (isCloudSynced) EmeraldSuccess else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(14.dp),
          )
          Text(
            text = if (isCloudSynced) {
              userDisplayName?.takeIf { it.isNotBlank() } ?: "Cloud Synced"
            } else {
              "Guest Session"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }

    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      FilledTonalIconButton(
        onClick = onOpenHistory,
        modifier = Modifier
          .size(48.dp)
          .testTag("history_button"),
      ) {
        Icon(
          imageVector = Icons.Filled.History,
          contentDescription = "Recent round history",
        )
      }

      if (isCloudSynced) {
        IconButton(
          onClick = onSignOutOrSignInClick,
          modifier = Modifier
            .size(48.dp)
            .testTag("sign_out_button"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.Logout,
            contentDescription = "Sign out",
          )
        }
      } else {
        TextButton(
          onClick = onSignOutOrSignInClick,
          modifier = Modifier.testTag("guest_sign_in_prompt"),
        ) {
          Text("Sign In", fontWeight = FontWeight.Bold)
        }
      }
    }
  }
}

@Composable
private fun OverallStatsBanner(progressMap: Map<AgeTier, TierProgress>) {
  val totalStars = progressMap.values.sumOf { it.totalStars }
  val topScore = progressMap.values.maxOfOrNull { it.highScore.toInt() } ?: 0
  val topStreak = progressMap.values.maxOfOrNull { it.bestStreak.toInt() } ?: 0

  Surface(
    shape = MaterialTheme.shapes.large,
    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 14.dp),
      horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
      StatCell(label = "Stars", value = "$totalStars / 45", accent = SparkGold)
      StatCell(label = "Best Score", value = topScore.toString(), accent = MaterialTheme.colorScheme.primary)
      StatCell(label = "Best Streak", value = "${topStreak}x", accent = EmeraldSuccess)
    }
  }
}

@Composable
private fun StatCell(label: String, value: String, accent: Color) {
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Text(
      text = value,
      style = MaterialTheme.typography.headlineMedium,
      color = accent,
    )
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

@Composable
private fun AgeTierHeroCard(
  tier: AgeTier,
  progress: TierProgress,
  isSelected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val borderColor by animateColorAsState(
    targetValue = if (isSelected) tier.primaryColor else Color.Transparent,
    label = "tierBorder",
  )
  val titleColor = if (tier.isDarkCard) Color.White else MaterialTheme.colorScheme.onSurface
  val subColor = if (tier.isDarkCard) Color(0xFFCBD5E1) else MaterialTheme.colorScheme.onSurfaceVariant

  Card(
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = tier.cardBackground),
    border = if (isSelected) BorderStroke(3.dp, borderColor) else BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
    elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 6.dp else 2.dp),
    modifier = modifier
      .testTag("tier_card_${tier.id}")
      .clickable(onClick = onClick),
  ) {
    Column {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(112.dp)
      ) {
        Image(
          painter = painterResource(id = tier.heroRes),
          contentDescription = "${tier.ageLabel} ${tier.title} illustration",
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(
              Brush.verticalGradient(
                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.28f))
              )
            )
        )
        Surface(
          color = tier.primaryColor,
          shape = RoundedCornerShape(50),
          modifier = Modifier
            .padding(10.dp)
            .align(Alignment.TopStart),
        ) {
          Text(
            text = tier.ageLabel,
            style = MaterialTheme.typography.labelLarge,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
          )
        }
        Surface(
          color = Color.Black.copy(alpha = 0.55f),
          shape = RoundedCornerShape(50),
          modifier = Modifier
            .padding(10.dp)
            .align(Alignment.BottomEnd),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.Star,
              contentDescription = null,
              tint = SparkGold,
              modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text(
              text = "${progress.totalStars}/15",
              style = MaterialTheme.typography.labelMedium,
              color = Color.White,
            )
          }
        }
      }

      Column(modifier = Modifier.padding(14.dp)) {
        Text(
          text = tier.title,
          style = MaterialTheme.typography.titleLarge,
          color = titleColor,
        )
        Spacer(Modifier.height(2.dp))
        Text(
          text = tier.subtitle,
          style = MaterialTheme.typography.bodyMedium,
          color = subColor,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(10.dp))
        LinearProgressIndicator(
          progress = { (progress.unlockedLevel.toFloat() / 5f).coerceIn(0.2f, 1f) },
          color = tier.primaryColor,
          trackColor = tier.primaryColor.copy(alpha = 0.18f),
          modifier = Modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(RoundedCornerShape(50)),
        )
        Spacer(Modifier.height(6.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = "Level ${progress.unlockedLevel}/5 unlocked",
            style = MaterialTheme.typography.labelLarge,
            color = if (tier.isDarkCard) tier.secondaryColor else tier.primaryColor,
          )
          Text(
            text = "Best: ${progress.highScore}",
            style = MaterialTheme.typography.labelMedium,
            color = subColor,
          )
        }
      }
    }
  }
}

@Composable
private fun LevelRoadmapList(
  tier: AgeTier,
  progress: TierProgress,
  onStartLevel: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  val levels = LevelCatalog.levelsFor(tier)
  LazyColumn(
    modifier = modifier,
    contentPadding = PaddingValues(vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      LevelRoadmapHeader(tier = tier, progress = progress)
    }
    items(levels, key = { "${tier.id}_${it.level}" }) { spec ->
      LevelCard(
        tier = tier,
        spec = spec,
        isUnlocked = spec.level <= progress.unlockedLevel.toInt(),
        starsEarned = progress.starsForLevel(spec.level),
        onStartClick = { onStartLevel(spec.level) },
      )
    }
  }
}

@Composable
private fun LevelRoadmapHeader(
  tier: AgeTier,
  progress: TierProgress,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column {
      Text(
        text = "${tier.title} • Levels",
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onBackground,
      )
      Text(
        text = "60s countdown per round • Earn 1+ star to unlock next",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Surface(
      color = tier.badgeBackground,
      shape = RoundedCornerShape(50),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
      ) {
        Icon(
          imageVector = Icons.Filled.Timer,
          contentDescription = null,
          tint = if (tier.isDarkCard) Color.White else tier.primaryColor,
          modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(4.dp))
        Text(
          text = "60s",
          style = MaterialTheme.typography.labelLarge,
          color = if (tier.isDarkCard) Color.White else tier.primaryColor,
        )
      }
    }
  }
}

@Composable
private fun LevelCard(
  tier: AgeTier,
  spec: LevelSpec,
  isUnlocked: Boolean,
  starsEarned: Int,
  onStartClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Card(
    shape = MaterialTheme.shapes.medium,
    colors = CardDefaults.cardColors(
      containerColor = if (isUnlocked) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    ),
    elevation = CardDefaults.cardElevation(defaultElevation = if (isUnlocked) 2.dp else 0.dp),
    modifier = modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Box(
        modifier = Modifier
          .size(48.dp)
          .clip(CircleShape)
          .background(
            if (isUnlocked) tier.primaryColor.copy(alpha = 0.14f)
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
          ),
        contentAlignment = Alignment.Center,
      ) {
        if (isUnlocked) {
          Text(
            text = "${spec.level}",
            style = MaterialTheme.typography.headlineMedium,
            color = tier.primaryColor,
          )
        } else {
          Icon(
            imageVector = Icons.Filled.Lock,
            contentDescription = "Locked",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp),
          )
        }
      }

      Column(modifier = Modifier.weight(1f)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = spec.title,
            style = MaterialTheme.typography.titleMedium,
            color = if (isUnlocked) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Text(
          text = spec.skillSummary,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(6.dp))
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          for (i in 1..3) {
            Icon(
              imageVector = if (i <= starsEarned) Icons.Filled.Star else Icons.Outlined.StarOutline,
              contentDescription = null,
              tint = if (i <= starsEarned) SparkGold else MaterialTheme.colorScheme.outline,
              modifier = Modifier.size(18.dp),
            )
          }
          Spacer(Modifier.width(6.dp))
          Text(
            text = "Goal: ${spec.oneStarScore}+ pts",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Button(
        onClick = onStartClick,
        enabled = isUnlocked,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = tier.primaryColor,
          contentColor = Color.White,
        ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        modifier = Modifier
          .height(48.dp)
          .testTag("play_level_${spec.level}"),
      ) {
        Icon(
          imageVector = Icons.Filled.PlayArrow,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(4.dp))
        Text(
          text = if (isUnlocked) "Play" else "Locked",
          style = MaterialTheme.typography.labelLarge,
        )
      }
    }
  }
}
