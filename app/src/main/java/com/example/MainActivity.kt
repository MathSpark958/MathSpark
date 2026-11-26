package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.attemptAutoSignIn
import com.example.auth.authStateFlow
import com.example.auth.signOut
import com.example.data.FirestoreProgressRepository
import com.example.data.GuestProgressRepository
import com.example.ui.AuthScreen
import com.example.ui.GameplayScreen
import com.example.ui.HistoryBottomSheet
import com.example.ui.HomeScreen
import com.example.ui.ResultsScreen
import com.example.ui.theme.MathSparkTheme
import com.example.viewmodel.GamePhase
import com.example.viewmodel.GameViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      MathSparkTheme {
        MathSparkRoot()
      }
    }
  }
}

@Composable
fun MathSparkRoot(auth: FirebaseAuth = Firebase.auth) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }

  val currentUser by auth.authStateFlow()
    .collectAsStateWithLifecycle(initialValue = auth.currentUser)

  var isGuestMode by remember { mutableStateOf(false) }

  LaunchedEffect(Unit) {
    if (auth.currentUser == null) {
      attemptAutoSignIn(
        context = context,
        credentialManager = credentialManager,
        onAuthSuccess = { isGuestMode = false },
        onUnauthenticated = {},
        scope = scope,
      )
    }
  }

  val user = currentUser
  when {
    user != null -> {
      val uid = user.uid
      key(uid) {
        val gameViewModel: GameViewModel = viewModel(
          key = uid,
          factory = viewModelFactory {
            initializer {
              val app = checkNotNull(this[APPLICATION_KEY]) {
                "APPLICATION_KEY missing from CreationExtras"
              }
              val databaseId = app.getString(R.string.firestore_database_id)
              val db = FirebaseFirestore.getInstance(databaseId)
              GameViewModel(FirestoreProgressRepository(db = db, currentUserId = uid))
            }
          },
        )
        MathSparkAppContent(
          viewModel = gameViewModel,
          userDisplayName = user.displayName ?: user.email,
          onSignOutOrSignInClick = {
            signOut(credentialManager = credentialManager, scope = scope) {
              isGuestMode = false
            }
          },
        )
      }
    }
    isGuestMode -> {
      key("guest") {
        val guestViewModel: GameViewModel = viewModel(
          key = "guest",
          factory = viewModelFactory {
            initializer {
              GameViewModel(GuestProgressRepository())
            }
          },
        )
        MathSparkAppContent(
          viewModel = guestViewModel,
          userDisplayName = null,
          onSignOutOrSignInClick = { isGuestMode = false },
        )
      }
    }
    else -> {
      AuthScreen(
        onAuthSuccess = { isGuestMode = false },
        onPlayAsGuest = { isGuestMode = true },
      )
    }
  }
}

@Composable
private fun MathSparkAppContent(
  viewModel: GameViewModel,
  userDisplayName: String?,
  onSignOutOrSignInClick: () -> Unit,
) {
  val tierProgressState by viewModel.tierProgressState.collectAsStateWithLifecycle()
  val recentSessionsState by viewModel.recentSessionsState.collectAsStateWithLifecycle()
  val selectedTier by viewModel.selectedTier.collectAsStateWithLifecycle()
  val gamePhase by viewModel.gamePhase.collectAsStateWithLifecycle()
  val roundState by viewModel.roundState.collectAsStateWithLifecycle()
  val lastSummary by viewModel.lastSummary.collectAsStateWithLifecycle()

  var showHistorySheet by remember { mutableStateOf(false) }

  when (gamePhase) {
    GamePhase.HOME -> {
      HomeScreen(
        userDisplayName = userDisplayName,
        isCloudSynced = viewModel.isCloudSynced,
        selectedTier = selectedTier,
        tierProgressState = tierProgressState,
        onSelectTier = viewModel::selectTier,
        onStartLevel = viewModel::startRound,
        onOpenHistory = { showHistorySheet = true },
        onSignOutOrSignInClick = onSignOutOrSignInClick,
      )
    }
    GamePhase.PLAYING -> {
      GameplayScreen(
        roundState = roundState,
        onSelectAnswer = viewModel::submitAnswer,
        onExitRound = viewModel::exitRoundToHome,
      )
    }
    GamePhase.RESULTS -> {
      val summary = lastSummary
      if (summary != null) {
        ResultsScreen(
          summary = summary,
          isCloudSynced = viewModel.isCloudSynced,
          onPlayAgain = viewModel::startRound,
          onPlayNextLevel = viewModel::startRound,
          onBackToHome = viewModel::returnHomeFromResults,
          onPromptSignIn = onSignOutOrSignInClick,
        )
      }
    }
  }

  if (showHistorySheet) {
    HistoryBottomSheet(
      sessionsState = recentSessionsState,
      onDismiss = { showHistorySheet = false },
    )
  }
}
