package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.MathProgressRepository
import com.example.model.AgeTier
import com.example.model.GameSession
import com.example.model.LevelCatalog
import com.example.model.MathQuestion
import com.example.model.MathQuestionGenerator
import com.example.model.TierProgress
import com.example.model.UiState
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class GamePhase {
  HOME,
  PLAYING,
  RESULTS,
}

data class AnswerFeedback(
  val selectedOption: String,
  val isCorrect: Boolean,
  val pointsAwarded: Int,
  val explanation: String,
)

data class ActiveRoundState(
  val tier: AgeTier = AgeTier.AGES_6_13,
  val level: Int = 1,
  val remainingSeconds: Int = 60,
  val progressFraction: Float = 1f,
  val score: Int = 0,
  val streak: Int = 0,
  val bestStreak: Int = 0,
  val correctCount: Int = 0,
  val totalAnswered: Int = 0,
  val currentQuestion: MathQuestion? = null,
  val feedback: AnswerFeedback? = null,
) {
  val multiplier: Int
    get() = when {
      streak >= 10 -> 4
      streak >= 6 -> 3
      streak >= 3 -> 2
      else -> 1
    }
}

data class RoundSummary(
  val tier: AgeTier,
  val level: Int,
  val score: Int,
  val correctCount: Int,
  val totalAnswered: Int,
  val bestStreak: Int,
  val starsEarned: Int,
  val isNewHighScore: Boolean,
  val unlockedNextLevel: Boolean,
  val nextLevelNumber: Int?,
  val saveErrorMessage: String? = null,
)

class GameViewModel(
  private val repository: MathProgressRepository,
) : ViewModel() {

  val isCloudSynced: Boolean = repository.isCloudSynced

  val tierProgressState: StateFlow<UiState<Map<AgeTier, TierProgress>>> =
    repository.observeTierProgress()
      .map<Map<AgeTier, TierProgress>, UiState<Map<AgeTier, TierProgress>>> { UiState.Success(it) }
      .catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Error observing tier progress", rootError)
        emit(UiState.Error(rootError.message ?: "Failed to load progress"))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading,
      )

  val recentSessionsState: StateFlow<UiState<List<GameSession>>> =
    repository.observeRecentSessions()
      .map<List<GameSession>, UiState<List<GameSession>>> { UiState.Success(it) }
      .catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Error observing sessions", rootError)
        emit(UiState.Error(rootError.message ?: "Failed to load session history"))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading,
      )

  private val _selectedTier = MutableStateFlow(AgeTier.AGES_6_13)
  val selectedTier: StateFlow<AgeTier> = _selectedTier.asStateFlow()

  private val _gamePhase = MutableStateFlow(GamePhase.HOME)
  val gamePhase: StateFlow<GamePhase> = _gamePhase.asStateFlow()

  private val _roundState = MutableStateFlow(ActiveRoundState())
  val roundState: StateFlow<ActiveRoundState> = _roundState.asStateFlow()

  private val _lastSummary = MutableStateFlow<RoundSummary?>(null)
  val lastSummary: StateFlow<RoundSummary?> = _lastSummary.asStateFlow()

  private var timerJob: Job? = null
  private var feedbackJob: Job? = null

  fun selectTier(tier: AgeTier) {
    _selectedTier.value = tier
  }

  fun startRound(tier: AgeTier, level: Int) {
    timerJob?.cancel()
    feedbackJob?.cancel()
    _selectedTier.value = tier
    val safeLevel = level.coerceIn(1, 5)
    val firstQuestion = MathQuestionGenerator.generate(tier = tier, level = safeLevel, streak = 0)
    _roundState.value = ActiveRoundState(
      tier = tier,
      level = safeLevel,
      remainingSeconds = ROUND_DURATION_SECONDS,
      progressFraction = 1f,
      score = 0,
      streak = 0,
      bestStreak = 0,
      correctCount = 0,
      totalAnswered = 0,
      currentQuestion = firstQuestion,
      feedback = null,
    )
    _lastSummary.value = null
    _gamePhase.value = GamePhase.PLAYING

    timerJob = viewModelScope.launch {
      val totalMillis = ROUND_DURATION_SECONDS * 1000L
      val startTime = System.currentTimeMillis()
      while (true) {
        val elapsed = System.currentTimeMillis() - startTime
        val remainingMillis = (totalMillis - elapsed).coerceAtLeast(0L)
        val secondsLeft = ((remainingMillis + 999L) / 1000L).toInt().coerceIn(0, ROUND_DURATION_SECONDS)
        val fraction = (remainingMillis.toFloat() / totalMillis.toFloat()).coerceIn(0f, 1f)
        _roundState.update {
          it.copy(
            remainingSeconds = secondsLeft,
            progressFraction = fraction,
          )
        }
        if (remainingMillis <= 0L) {
          finishRound()
          break
        }
        delay(50L)
      }
    }
  }

  fun submitAnswer(option: String) {
    val state = _roundState.value
    val question = state.currentQuestion ?: return
    if (state.feedback != null || _gamePhase.value != GamePhase.PLAYING) return

    val isCorrect = option == question.correctOption
    val newStreak = if (isCorrect) state.streak + 1 else 0
    val nextMultiplier = when {
      newStreak >= 10 -> 4
      newStreak >= 6 -> 3
      newStreak >= 3 -> 2
      else -> 1
    }
    val pointsAwarded = if (isCorrect) question.basePoints * nextMultiplier else 0
    val updatedState = state.copy(
      score = state.score + pointsAwarded,
      streak = newStreak,
      bestStreak = maxOf(state.bestStreak, newStreak),
      correctCount = state.correctCount + if (isCorrect) 1 else 0,
      totalAnswered = state.totalAnswered + 1,
      feedback = AnswerFeedback(
        selectedOption = option,
        isCorrect = isCorrect,
        pointsAwarded = pointsAwarded,
        explanation = question.explanation,
      ),
    )
    _roundState.value = updatedState

    feedbackJob?.cancel()
    feedbackJob = viewModelScope.launch {
      delay(if (isCorrect) 420L else 800L)
      if (_gamePhase.value == GamePhase.PLAYING) {
        val nextQ = MathQuestionGenerator.generate(
          tier = updatedState.tier,
          level = updatedState.level,
          streak = updatedState.streak,
        )
        _roundState.update { current ->
          current.copy(
            currentQuestion = nextQ,
            feedback = null,
          )
        }
      }
    }
  }

  fun exitRoundToHome() {
    timerJob?.cancel()
    feedbackJob?.cancel()
    _gamePhase.value = GamePhase.HOME
  }

  fun returnHomeFromResults() {
    _gamePhase.value = GamePhase.HOME
  }

  private fun finishRound() {
    timerJob?.cancel()
    feedbackJob?.cancel()
    if (_gamePhase.value != GamePhase.PLAYING) return

    val state = _roundState.value
    val spec = LevelCatalog.specFor(state.tier, state.level)
    val starsEarned = LevelCatalog.starsForScore(spec, state.score)

    val currentProgress = (tierProgressState.value as? UiState.Success)?.data?.get(state.tier)
    val prevHigh = currentProgress?.highScore?.toInt() ?: 0
    val prevUnlocked = currentProgress?.unlockedLevel?.toInt() ?: 1
    val isNewHigh = state.score > prevHigh && state.score > 0
    val unlockedNext = starsEarned >= 1 && state.level < 5 && prevUnlocked <= state.level
    val nextLevelNum = if (starsEarned >= 1 && state.level < 5) state.level + 1 else null

    _lastSummary.value = RoundSummary(
      tier = state.tier,
      level = state.level,
      score = state.score,
      correctCount = state.correctCount,
      totalAnswered = state.totalAnswered,
      bestStreak = state.bestStreak,
      starsEarned = starsEarned,
      isNewHighScore = isNewHigh,
      unlockedNextLevel = unlockedNext,
      nextLevelNumber = nextLevelNum,
    )
    _gamePhase.value = GamePhase.RESULTS

    viewModelScope.launch {
      val result = repository.recordRoundResult(
        tier = state.tier,
        level = state.level,
        score = state.score,
        correctCount = state.correctCount,
        totalAnswered = state.totalAnswered,
        bestStreak = state.bestStreak,
        starsEarned = starsEarned,
      )
      if (result.isFailure) {
        _lastSummary.update { summary ->
          summary?.copy(saveErrorMessage = result.exceptionOrNull()?.localizedMessage ?: "Could not sync score to cloud")
        }
      }
    }
  }

  override fun onCleared() {
    super.onCleared()
    timerJob?.cancel()
    feedbackJob?.cancel()
  }

  companion object {
    const val ROUND_DURATION_SECONDS = 60
    private const val TAG = "GameViewModel"
    private const val STOP_TIMEOUT_MILLIS = 5000L
  }
}
