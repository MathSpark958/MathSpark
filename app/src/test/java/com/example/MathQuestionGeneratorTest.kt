package com.example

import com.example.model.AgeTier
import com.example.model.LevelCatalog
import com.example.model.MathQuestionGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class MathQuestionGeneratorTest {

  @Test
  fun allTiersAndLevelsGenerateValidFourDistinctOptions() {
    val rng = Random(42)
    for (tier in AgeTier.entries) {
      for (level in 1..5) {
        repeat(30) { streakStep ->
          val q = MathQuestionGenerator.generate(
            tier = tier,
            level = level,
            streak = streakStep % 12,
            random = rng,
          )
          assertEquals("Expected 4 options for $tier level $level", 4, q.options.size)
          assertEquals("Expected 4 distinct options for $tier level $level", 4, q.options.toSet().size)
          assertTrue("Correct option missing from options for $tier level $level", q.options.contains(q.correctOption))
          if (tier == AgeTier.AGES_3_5) {
            assertNotNull("Expected visual cue for ages 3-5", q.visualCue)
            assertTrue("Ages 3-5 answers must be non-negative", q.correctOption.toInt() >= 0)
          }
        }
      }
    }
  }

  @Test
  fun levelCatalogHasFiveProgressiveLevelsPerTier() {
    for (tier in AgeTier.entries) {
      val levels = LevelCatalog.levelsFor(tier)
      assertEquals(5, levels.size)
      assertEquals(listOf(1, 2, 3, 4, 5), levels.map { it.level })
      assertTrue(levels.zipWithNext().all { (a, b) -> a.oneStarScore <= b.oneStarScore })
    }
  }
}
