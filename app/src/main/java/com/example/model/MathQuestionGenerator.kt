package com.example.model

import java.util.UUID
import kotlin.math.abs
import kotlin.random.Random

object MathQuestionGenerator {

  fun generate(
    tier: AgeTier,
    level: Int,
    streak: Int = 0,
    random: Random = Random.Default,
  ): MathQuestion {
    // Progressive within-round boost: high streaks slightly step up challenge within the level
    val intensityBoost = when {
      streak >= 8 -> 2
      streak >= 4 -> 1
      else -> 0
    }
    return when (tier) {
      AgeTier.AGES_3_5 -> generateEarly(level, intensityBoost, random)
      AgeTier.AGES_6_13 -> generateJunior(level, intensityBoost, random)
      AgeTier.AGES_13_18 -> generateTeen(level, intensityBoost, random)
    }
  }

  private fun generateEarly(level: Int, boost: Int, rng: Random): MathQuestion {
    val kind = VisualObjectKind.entries[rng.nextInt(VisualObjectKind.entries.size)]
    val kindLabel = when (kind) {
      VisualObjectKind.STARS -> "stars"
      VisualObjectKind.APPLES -> "apples"
      VisualObjectKind.BLOCKS -> "blocks"
      VisualObjectKind.HEARTS -> "hearts"
      VisualObjectKind.GEMS -> "gems"
    }
    return when (level.coerceIn(1, 5)) {
      1 -> {
        val count = rng.nextInt(1, 6)
        buildIntQuestion(
          topic = "Count & Spot",
          prompt = "How many $kindLabel do you see?",
          equation = "Count them!",
          answer = count,
          minDistractor = 1,
          maxDistractor = 6,
          explanation = "There are $count $kindLabel!",
          basePoints = 10,
          visualCue = VisualCountingCue(groupACount = count, objectKind = kind),
          rng = rng,
        )
      }
      2 -> {
        val maxVal = if (boost > 0) 11 else 10
        val count = rng.nextInt(4, maxVal)
        buildIntQuestion(
          topic = "Big Count",
          prompt = "Count all the $kindLabel!",
          equation = "How many?",
          answer = count,
          minDistractor = 2,
          maxDistractor = 11,
          explanation = "Counted $count $kindLabel!",
          basePoints = 12,
          visualCue = VisualCountingCue(groupACount = count, objectKind = kind),
          rng = rng,
        )
      }
      3 -> {
        val a = rng.nextInt(1, 4)
        val b = rng.nextInt(1, (5 - a).coerceAtLeast(2))
        val ans = a + b
        buildIntQuestion(
          topic = "Tiny Sums",
          prompt = "Put the $kindLabel together!",
          equation = "$a + $b = ?",
          answer = ans,
          minDistractor = 1,
          maxDistractor = 7,
          explanation = "$a + $b = $ans",
          basePoints = 15,
          visualCue = VisualCountingCue(groupACount = a, groupBCount = b, operatorSymbol = "+", objectKind = kind),
          rng = rng,
        )
      }
      4 -> {
        val maxSum = if (boost > 0) 10 else 9
        val a = rng.nextInt(1, maxSum)
        val b = rng.nextInt(1, (maxSum + 1 - a).coerceAtLeast(2))
        val ans = a + b
        buildIntQuestion(
          topic = "Sunny Addition",
          prompt = "Add the two groups!",
          equation = "$a + $b = ?",
          answer = ans,
          minDistractor = 2,
          maxDistractor = 12,
          explanation = "$a + $b = $ans",
          basePoints = 18,
          visualCue = VisualCountingCue(groupACount = a, groupBCount = b, operatorSymbol = "+", objectKind = kind),
          rng = rng,
        )
      }
      else -> {
        if (rng.nextBoolean()) {
          val a = rng.nextInt(2, 7)
          val b = rng.nextInt(1, 5)
          val ans = a + b
          buildIntQuestion(
            topic = "Sprout Mix",
            prompt = "Add them up!",
            equation = "$a + $b = ?",
            answer = ans,
            minDistractor = 2,
            maxDistractor = 12,
            explanation = "$a + $b = $ans",
            basePoints = 20,
            visualCue = VisualCountingCue(groupACount = a, groupBCount = b, operatorSymbol = "+", objectKind = kind),
            rng = rng,
          )
        } else {
          val a = rng.nextInt(4, 10)
          val b = rng.nextInt(1, a)
          val ans = a - b
          buildIntQuestion(
            topic = "Sprout Mix",
            prompt = "Take away $b $kindLabel!",
            equation = "$a − $b = ?",
            answer = ans,
            minDistractor = 0,
            maxDistractor = 9,
            explanation = "$a − $b = $ans",
            basePoints = 20,
            visualCue = VisualCountingCue(groupACount = a, groupBCount = b, operatorSymbol = "−", objectKind = kind),
            rng = rng,
          )
        }
      }
    }
  }

  private fun generateJunior(level: Int, boost: Int, rng: Random): MathQuestion {
    return when (level.coerceIn(1, 5)) {
      1 -> {
        val cap = 20 + boost * 5
        if (rng.nextBoolean()) {
          val a = rng.nextInt(3, cap - 3)
          val b = rng.nextInt(2, (cap - a + 1).coerceAtLeast(3))
          buildIntQuestion(
            topic = "Fast Add & Sub",
            prompt = "Solve quickly!",
            equation = "$a + $b = ?",
            answer = a + b,
            minDistractor = 4,
            maxDistractor = cap + 5,
            explanation = "$a + $b = ${a + b}",
            basePoints = 15,
            rng = rng,
          )
        } else {
          val a = rng.nextInt(8, cap + 1)
          val b = rng.nextInt(2, a)
          buildIntQuestion(
            topic = "Fast Add & Sub",
            prompt = "Solve quickly!",
            equation = "$a − $b = ?",
            answer = a - b,
            minDistractor = 1,
            maxDistractor = a,
            explanation = "$a − $b = ${a - b}",
            basePoints = 15,
            rng = rng,
          )
        }
      }
      2 -> {
        val maxNum = 65 + boost * 15
        if (rng.nextBoolean()) {
          val a = rng.nextInt(12, maxNum)
          val b = rng.nextInt(11, maxNum)
          val ans = a + b
          buildSmartArithmeticQuestion(
            topic = "Two-Digit Dash",
            prompt = "Mental addition",
            equation = "$a + $b = ?",
            answer = ans,
            explanation = "$a + $b = $ans",
            basePoints = 20,
            rng = rng,
          )
        } else {
          val a = rng.nextInt(35, maxNum + 20)
          val b = rng.nextInt(12, a - 5)
          val ans = a - b
          buildSmartArithmeticQuestion(
            topic = "Two-Digit Dash",
            prompt = "Mental subtraction",
            equation = "$a − $b = ?",
            answer = ans,
            explanation = "$a − $b = $ans",
            basePoints = 20,
            rng = rng,
          )
        }
      }
      3 -> {
        val maxFactor = if (boost >= 2) 13 else 12
        val a = rng.nextInt(2, maxFactor + 1)
        val b = rng.nextInt(2, maxFactor + 1)
        if (rng.nextInt(3) != 0) {
          buildSmartArithmeticQuestion(
            topic = "Times Table Blitz",
            prompt = "Multiply!",
            equation = "$a × $b = ?",
            answer = a * b,
            explanation = "$a × $b = ${a * b}",
            basePoints = 25,
            rng = rng,
          )
        } else {
          val product = a * b
          buildIntQuestion(
            topic = "Times Table Blitz",
            prompt = "Divide evenly!",
            equation = "$product ÷ $a = ?",
            answer = b,
            minDistractor = 2,
            maxDistractor = maxFactor + 4,
            explanation = "$product ÷ $a = $b",
            basePoints = 25,
            rng = rng,
          )
        }
      }
      4 -> {
        when (rng.nextInt(3)) {
          0 -> {
            val missing = rng.nextInt(4, 22 + boost * 4)
            val b = rng.nextInt(5, 25)
            val total = missing + b
            buildSmartArithmeticQuestion(
              topic = "Missing Link",
              prompt = "Find the missing number",
              equation = "? + $b = $total",
              answer = missing,
              explanation = "$missing + $b = $total",
              basePoints = 28,
              rng = rng,
            )
          }
          1 -> {
            val a = rng.nextInt(3, 12)
            val missing = rng.nextInt(3, 12)
            val product = a * missing
            buildIntQuestion(
              topic = "Missing Link",
              prompt = "Find the missing factor",
              equation = "$a × ? = $product",
              answer = missing,
              minDistractor = 2,
              maxDistractor = 15,
              explanation = "$a × $missing = $product",
              basePoints = 28,
              rng = rng,
            )
          }
          else -> {
            val a = rng.nextInt(2, 12)
            val b = rng.nextInt(2, 9)
            val c = rng.nextInt(2, 9)
            val ans = a + b * c
            buildSmartArithmeticQuestion(
              topic = "Order of Ops",
              prompt = "Multiply before adding!",
              equation = "$a + $b × $c = ?",
              answer = ans,
              explanation = "$b × $c = ${b * c}, then + $a = $ans",
              basePoints = 30,
              rng = rng,
            )
          }
        }
      }
      else -> {
        when (rng.nextInt(3)) {
          0 -> {
            val pctOptions = listOf(10, 20, 25, 50, 75)
            val pct = pctOptions[rng.nextInt(pctOptions.size)]
            val base = listOf(20, 40, 60, 80, 100, 120, 160, 200)[rng.nextInt(8)]
            val ans = (pct * base) / 100
            buildSmartArithmeticQuestion(
              topic = "Champion Arena",
              prompt = "Percent power!",
              equation = "$pct% of $base = ?",
              answer = ans,
              explanation = "$pct% of $base = $ans",
              basePoints = 35,
              rng = rng,
            )
          }
          1 -> {
            val n = rng.nextInt(4, 15 + boost)
            val ans = n * n
            buildSmartArithmeticQuestion(
              topic = "Champion Arena",
              prompt = "Square number",
              equation = "$n² = ?",
              answer = ans,
              explanation = "$n × $n = $ans",
              basePoints = 32,
              rng = rng,
            )
          }
          else -> {
            val denom = listOf(2, 3, 4, 5)[rng.nextInt(4)]
            val num = rng.nextInt(1, denom)
            val mult = rng.nextInt(3, 12)
            val whole = denom * mult
            val ans = num * mult
            buildSmartArithmeticQuestion(
              topic = "Champion Arena",
              prompt = "Fraction of a number",
              equation = "$num/$denom of $whole = ?",
              answer = ans,
              explanation = "$whole ÷ $denom × $num = $ans",
              basePoints = 35,
              rng = rng,
            )
          }
        }
      }
    }
  }

  private fun generateTeen(level: Int, boost: Int, rng: Random): MathQuestion {
    return when (level.coerceIn(1, 5)) {
      1 -> {
        val x = rng.nextInt(-6, 15).let { if (it == 0) 4 else it }
        val a = rng.nextInt(2, 8 + boost)
        val b = rng.nextInt(1, 15)
        if (rng.nextBoolean()) {
          val c = a * x + b
          buildIntQuestion(
            topic = "Linear Algebra",
            prompt = "Solve for x",
            equation = "${a}x + $b = $c",
            answer = x,
            minDistractor = x - 6,
            maxDistractor = x + 6,
            explanation = "${a}x = ${c - b}, so x = $x",
            basePoints = 25,
            rng = rng,
          )
        } else {
          val k = rng.nextInt(2, 6)
          val m = rng.nextInt(1, 7)
          val rhs = k * (x + m)
          buildIntQuestion(
            topic = "Linear Algebra",
            prompt = "Solve for x",
            equation = "$k(x + $m) = $rhs",
            answer = x,
            minDistractor = x - 5,
            maxDistractor = x + 5,
            explanation = "x + $m = ${rhs / k}, so x = $x",
            basePoints = 28,
            rng = rng,
          )
        }
      }
      2 -> {
        when (rng.nextInt(3)) {
          0 -> {
            val base = rng.nextInt(2, 5)
            val exp = if (base == 2) rng.nextInt(3, 8) else rng.nextInt(2, 5)
            var ans = 1
            repeat(exp) { ans *= base }
            val sup = toSuperscript(exp)
            buildSmartArithmeticQuestion(
              topic = "Powers & Roots",
              prompt = "Evaluate the power",
              equation = "$base$sup = ?",
              answer = ans,
              explanation = "$base^$exp = $ans",
              basePoints = 30,
              rng = rng,
            )
          }
          1 -> {
            val r1 = rng.nextInt(4, 15)
            val r2 = rng.nextInt(2, 10)
            val ans = r1 + r2
            buildIntQuestion(
              topic = "Powers & Roots",
              prompt = "Simplify the radical sum",
              equation = "√${r1 * r1} + √${r2 * r2} = ?",
              answer = ans,
              minDistractor = ans - 6,
              maxDistractor = ans + 8,
              explanation = "$r1 + $r2 = $ans",
              basePoints = 30,
              rng = rng,
            )
          }
          else -> {
            val mod = rng.nextInt(4, 11)
            val n = rng.nextInt(17, 65 + boost * 10)
            val ans = n % mod
            buildIntQuestion(
              topic = "Powers & Roots",
              prompt = "Find the remainder",
              equation = "$n mod $mod = ?",
              answer = ans,
              minDistractor = 0,
              maxDistractor = mod,
              explanation = "$n = ${n / mod}×$mod + $ans",
              basePoints = 30,
              rng = rng,
            )
          }
        }
      }
      3 -> {
        when (rng.nextInt(3)) {
          0 -> {
            val x1 = rng.nextInt(1, 6)
            val y1 = rng.nextInt(1, 8)
            val slope = rng.nextInt(-4, 6).let { if (it == 0) 3 else it }
            val dx = rng.nextInt(2, 6)
            val x2 = x1 + dx
            val y2 = y1 + slope * dx
            buildIntQuestion(
              topic = "Coordinate Slope",
              prompt = "Find the slope m",
              equation = "($x1, $y1) to ($x2, $y2)",
              answer = slope,
              minDistractor = slope - 4,
              maxDistractor = slope + 4,
              explanation = "(${y2} − $y1) / ($x2 − $x1) = $slope",
              basePoints = 32,
              rng = rng,
            )
          }
          1 -> {
            val pct = listOf(15, 20, 25, 30, 35, 40)[rng.nextInt(6)]
            val orig = listOf(40, 60, 80, 120, 200)[rng.nextInt(5)]
            val ans = orig + (orig * pct) / 100
            buildSmartArithmeticQuestion(
              topic = "Percent Growth",
              prompt = "Increase by $pct%",
              equation = "$orig + $pct% = ?",
              answer = ans,
              explanation = "$orig + ${(orig * pct) / 100} = $ans",
              basePoints = 32,
              rng = rng,
            )
          }
          else -> {
            val k = rng.nextInt(3, 12)
            val a = rng.nextInt(2, 6)
            val b = rng.nextInt(3, 8)
            val ans = b * k
            buildSmartArithmeticQuestion(
              topic = "Ratios",
              prompt = "Solve the proportion",
              equation = "$a : $b = ${a * k} : ?",
              answer = ans,
              explanation = "Scale factor is ×$k, so $b × $k = $ans",
              basePoints = 32,
              rng = rng,
            )
          }
        }
      }
      4 -> {
        when (rng.nextInt(3)) {
          0 -> {
            val r1 = rng.nextInt(1, 8)
            val r2 = rng.nextInt(r1 + 1, 11)
            val b = -(r1 + r2)
            val c = r1 * r2
            val askLarger = rng.nextBoolean()
            val ans = if (askLarger) r2 else r1
            val which = if (askLarger) "Larger" else "Smaller"
            buildIntQuestion(
              topic = "Quadratics",
              prompt = "$which root of the quadratic?",
              equation = "x² − ${abs(b)}x + $c = 0",
              answer = ans,
              minDistractor = 1,
              maxDistractor = r2 + 4,
              explanation = "(x − $r1)(x − $r2) = 0 → roots $r1, $r2",
              basePoints = 38,
              rng = rng,
            )
          }
          1 -> {
            val a = rng.nextInt(2, 6)
            val c = rng.nextInt(-5, 10)
            val x = rng.nextInt(2, 7)
            val ans = a * x * x + c
            val sign = if (c >= 0) "+ $c" else "− ${abs(c)}"
            buildSmartArithmeticQuestion(
              topic = "Functions",
              prompt = "Evaluate f($x)",
              equation = "f(x) = ${a}x² $sign",
              answer = ans,
              explanation = "$a(${x * x}) $sign = $ans",
              basePoints = 35,
              rng = rng,
            )
          }
          else -> {
            val start = rng.nextInt(2, 6)
            val ratio = rng.nextInt(2, 4)
            val t1 = start
            val t2 = t1 * ratio
            val t3 = t2 * ratio
            val t4 = t3 * ratio
            buildSmartArithmeticQuestion(
              topic = "Geometric Series",
              prompt = "Next term in sequence",
              equation = "$t1, $t2, $t3, $t4, ?",
              answer = t4 * ratio,
              explanation = "Multiply by $ratio → ${t4 * ratio}",
              basePoints = 35,
              rng = rng,
            )
          }
        }
      }
      else -> {
        when (rng.nextInt(3)) {
          0 -> {
            val base = listOf(2, 3, 5, 10)[rng.nextInt(4)]
            val ans = when (base) {
              2 -> rng.nextInt(3, 8)
              3 -> rng.nextInt(2, 5)
              5 -> rng.nextInt(2, 4)
              else -> rng.nextInt(2, 5)
            }
            var value = 1
            repeat(ans) { value *= base }
            buildIntQuestion(
              topic = "Logarithms",
              prompt = "Evaluate the logarithm",
              equation = "log${toSubscript(base)}($value) = ?",
              answer = ans,
              minDistractor = 1,
              maxDistractor = 9,
              explanation = "$base^$ans = $value",
              basePoints = 42,
              rng = rng,
            )
          }
          1 -> {
            val k = rng.nextInt(2, 6)
            val n = rng.nextInt(2, 5)
            val x = rng.nextInt(1, 5)
            var xp = 1
            repeat(n - 1) { xp *= x }
            val ans = k * n * xp
            buildSmartArithmeticQuestion(
              topic = "Calculus",
              prompt = "Derivative at x = $x",
              equation = "d/dx(${k}x${toSuperscript(n)}) at x=$x",
              answer = ans,
              explanation = "${k * n}x${toSuperscript(n - 1)} at x=$x → $ans",
              basePoints = 45,
              rng = rng,
            )
          }
          else -> {
            data class TrigItem(val expr: String, val ans: Int, val note: String)
            val mult = listOf(4, 6, 8, 10, 12)[rng.nextInt(5)]
            val items = listOf(
              TrigItem("sin(30°) × $mult", mult / 2, "sin(30°) = 0.5 → ${mult / 2}"),
              TrigItem("cos(60°) × $mult", mult / 2, "cos(60°) = 0.5 → ${mult / 2}"),
              TrigItem("tan(45°) × $mult", mult, "tan(45°) = 1 → $mult"),
              TrigItem("sin(90°) × $mult + cos(0°)", mult + 1, "1 × $mult + 1 = ${mult + 1}"),
            )
            val pick = items[rng.nextInt(items.size)]
            buildIntQuestion(
              topic = "Exact Trig",
              prompt = "Evaluate exact value",
              equation = pick.expr,
              answer = pick.ans,
              minDistractor = 1,
              maxDistractor = pick.ans + 8,
              explanation = pick.note,
              basePoints = 42,
              rng = rng,
            )
          }
        }
      }
    }
  }

  private fun buildIntQuestion(
    topic: String,
    prompt: String,
    equation: String,
    answer: Int,
    minDistractor: Int,
    maxDistractor: Int,
    explanation: String,
    basePoints: Int,
    visualCue: VisualCountingCue? = null,
    rng: Random,
  ): MathQuestion {
    val distractors = linkedSetOf<Int>()
    val low = minOf(minDistractor, answer - 3)
    val high = maxOf(maxDistractor, answer + 4)
    val candidates = listOf(answer - 1, answer + 1, answer - 2, answer + 2, answer + 3, answer - 3)
      .filter { it >= minDistractor }
      .shuffled(rng)
    for (c in candidates) {
      if (distractors.size < 3 && c != answer) distractors.add(c)
    }
    var guard = 0
    while (distractors.size < 3 && guard < 100) {
      val v = rng.nextInt(low, high + 1)
      if (v != answer) distractors.add(v)
      guard++
    }
    val all = (distractors.take(3) + answer).map { it.toString() }.shuffled(rng)
    return MathQuestion(
      id = UUID.randomUUID().toString(),
      topicLabel = topic,
      promptText = prompt,
      equationText = equation,
      options = all,
      correctOption = answer.toString(),
      explanation = explanation,
      basePoints = basePoints,
      visualCue = visualCue,
    )
  }

  private fun buildSmartArithmeticQuestion(
    topic: String,
    prompt: String,
    equation: String,
    answer: Int,
    explanation: String,
    basePoints: Int,
    rng: Random,
  ): MathQuestion {
    val distractors = linkedSetOf<Int>()
    val offsets = listOf(-10, 10, -2, 2, -1, 1, -4, 4, -5, 5).shuffled(rng)
    for (d in offsets) {
      val candidate = answer + d
      if (candidate > 0 && candidate != answer && distractors.size < 3) {
        distractors.add(candidate)
      }
    }
    var guard = 0
    while (distractors.size < 3 && guard < 100) {
      val candidate = (answer + rng.nextInt(-12, 13)).coerceAtLeast(1)
      if (candidate != answer) distractors.add(candidate)
      guard++
    }
    val all = (distractors.take(3) + answer).map { it.toString() }.shuffled(rng)
    return MathQuestion(
      id = UUID.randomUUID().toString(),
      topicLabel = topic,
      promptText = prompt,
      equationText = equation,
      options = all,
      correctOption = answer.toString(),
      explanation = explanation,
      basePoints = basePoints,
    )
  }

  private fun toSuperscript(n: Int): String = n.toString().map {
    when (it) {
      '0' -> '⁰'
      '1' -> '¹'
      '2' -> '²'
      '3' -> '³'
      '4' -> '⁴'
      '5' -> '⁵'
      '6' -> '⁶'
      '7' -> '⁷'
      '8' -> '⁸'
      '9' -> '⁹'
      else -> it
    }
  }.joinToString("")

  private fun toSubscript(n: Int): String = n.toString().map {
    when (it) {
      '0' -> '₀'
      '1' -> '₁'
      '2' -> '₂'
      '3' -> '₃'
      '4' -> '₄'
      '5' -> '₅'
      '6' -> '₆'
      '7' -> '₇'
      '8' -> '₈'
      '9' -> '₉'
      else -> it
    }
  }.joinToString("")
}
