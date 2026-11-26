package com.example.model

import androidx.annotation.DrawableRes
import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import com.example.R
import com.example.ui.theme.BuilderBackground
import com.example.ui.theme.BuilderContainer
import com.example.ui.theme.BuilderPrimary
import com.example.ui.theme.BuilderSecondary
import com.example.ui.theme.MasterBackground
import com.example.ui.theme.MasterContainer
import com.example.ui.theme.MasterPrimary
import com.example.ui.theme.MasterSecondary
import com.example.ui.theme.SproutBackground
import com.example.ui.theme.SproutContainer
import com.example.ui.theme.SproutPrimary
import com.example.ui.theme.SproutSecondary
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AgeTier(
  val id: String,
  val ageLabel: String,
  val title: String,
  val subtitle: String,
  @DrawableRes val heroRes: Int,
  val primaryColor: Color,
  val secondaryColor: Color,
  val cardBackground: Color,
  val badgeBackground: Color,
  val isDarkCard: Boolean = false,
) {
  AGES_3_5(
    id = "AGES_3_5",
    ageLabel = "Ages 3–5",
    title = "Little Sprouts",
    subtitle = "Visual counting, comparisons & tiny sums",
    heroRes = R.drawable.img_tier_early,
    primaryColor = SproutPrimary,
    secondaryColor = SproutSecondary,
    cardBackground = SproutBackground,
    badgeBackground = SproutContainer,
    isDarkCard = false,
  ),
  AGES_6_13(
    id = "AGES_6_13",
    ageLabel = "Ages 6–13",
    title = "Brain Builders",
    subtitle = "Speed arithmetic, times tables & missing links",
    heroRes = R.drawable.img_tier_junior,
    primaryColor = BuilderPrimary,
    secondaryColor = BuilderSecondary,
    cardBackground = BuilderBackground,
    badgeBackground = BuilderContainer,
    isDarkCard = false,
  ),
  AGES_13_18(
    id = "AGES_13_18",
    ageLabel = "Ages 13–18",
    title = "Math Masters",
    subtitle = "Algebra, roots, quadratics & grandmaster sprints",
    heroRes = R.drawable.img_tier_teen,
    primaryColor = MasterPrimary,
    secondaryColor = MasterSecondary,
    cardBackground = MasterBackground,
    badgeBackground = MasterContainer,
    isDarkCard = true,
  );

  companion object {
    fun fromId(raw: String): AgeTier =
      entries.firstOrNull { it.id == raw } ?: AGES_6_13
  }
}

data class LevelSpec(
  val level: Int,
  val title: String,
  val skillSummary: String,
  val oneStarScore: Int,
  val twoStarScore: Int,
  val threeStarScore: Int,
)

object LevelCatalog {
  fun levelsFor(tier: AgeTier): List<LevelSpec> = when (tier) {
    AgeTier.AGES_3_5 -> listOf(
      LevelSpec(1, "Count & Spot", "Count 1 to 5 bright objects", 40, 80, 120),
      LevelSpec(2, "Big Count", "Count 1 to 10 playful objects", 50, 100, 150),
      LevelSpec(3, "Tiny Sums", "Visual addition up to 5", 60, 120, 180),
      LevelSpec(4, "Sunny Addition", "Add numbers up to 10", 70, 140, 210),
      LevelSpec(5, "Sprout Mix", "Plus & minus up to 10", 80, 160, 240),
    )
    AgeTier.AGES_6_13 -> listOf(
      LevelSpec(1, "Fast Add & Sub", "Mental sums & diffs up to 20", 80, 150, 240),
      LevelSpec(2, "Two-Digit Dash", "Two-digit addition & subtraction", 100, 180, 280),
      LevelSpec(3, "Times Table Blitz", "Multiply & divide up to 12×12", 120, 220, 340),
      LevelSpec(4, "Missing Link", "Missing numbers & order of ops", 140, 250, 380),
      LevelSpec(5, "Champion Arena", "Fractions, percents & squares", 150, 280, 420),
    )
    AgeTier.AGES_13_18 -> listOf(
      LevelSpec(1, "Linear Algebra", "Solve 1-step & 2-step equations", 100, 200, 320),
      LevelSpec(2, "Powers & Roots", "Exponents, square roots & modulo", 120, 230, 360),
      LevelSpec(3, "Ratios & Slopes", "Percents, slopes & proportions", 130, 250, 400),
      LevelSpec(4, "Quadratics & Series", "Quadratics, functions & sequences", 150, 280, 440),
      LevelSpec(5, "Grandmaster Sprint", "Logs, trig values & derivatives", 160, 300, 480),
    )
  }

  fun specFor(tier: AgeTier, level: Int): LevelSpec =
    levelsFor(tier).firstOrNull { it.level == level } ?: levelsFor(tier).first()

  fun starsForScore(spec: LevelSpec, score: Int): Int = when {
    score >= spec.threeStarScore -> 3
    score >= spec.twoStarScore -> 2
    score >= spec.oneStarScore -> 1
    else -> 0
  }
}

enum class VisualObjectKind {
  STARS, APPLES, BLOCKS, HEARTS, GEMS
}

data class VisualCountingCue(
  val groupACount: Int,
  val groupBCount: Int = 0,
  val operatorSymbol: String = "",
  val objectKind: VisualObjectKind = VisualObjectKind.STARS,
)

data class MathQuestion(
  val id: String,
  val topicLabel: String,
  val promptText: String,
  val equationText: String,
  val options: List<String>,
  val correctOption: String,
  val explanation: String,
  val basePoints: Int,
  val visualCue: VisualCountingCue? = null,
)

@Keep
@IgnoreExtraProperties
data class TierProgress(
  @DocumentId val id: String = "",
  val userId: String = "",
  val tierId: String = AgeTier.AGES_6_13.id,
  val unlockedLevel: Long = 1L,
  val highScore: Long = 0L,
  val bestStreak: Long = 0L,
  val l1Stars: Long = 0L,
  val l2Stars: Long = 0L,
  val l3Stars: Long = 0L,
  val l4Stars: Long = 0L,
  val l5Stars: Long = 0L,
  val gamesPlayed: Long = 0L,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun starsForLevel(level: Int): Int = when (level) {
    1 -> l1Stars.toInt()
    2 -> l2Stars.toInt()
    3 -> l3Stars.toInt()
    4 -> l4Stars.toInt()
    5 -> l5Stars.toInt()
    else -> 0
  }

  val totalStars: Int
    get() = (l1Stars + l2Stars + l3Stars + l4Stars + l5Stars).toInt()
}

@Keep
@IgnoreExtraProperties
data class GameSession(
  @DocumentId val id: String = "",
  val userId: String = "",
  val tierId: String = AgeTier.AGES_6_13.id,
  val level: Long = 1L,
  val score: Long = 0L,
  val correctCount: Long = 0L,
  val totalAnswered: Long = 0L,
  val bestStreak: Long = 0L,
  val starsEarned: Long = 0L,
  @ServerTimestamp val createdAt: Timestamp? = null,
)

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>
  data class Success<T>(val data: T) : UiState<T>
  data class Error(val message: String) : UiState<Nothing>
}
