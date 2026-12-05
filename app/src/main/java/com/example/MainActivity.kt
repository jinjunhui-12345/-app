package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.QuestionBankRepository
import com.example.data.StudyRepository
import com.example.data.local.AppDatabase
import com.example.data.local.ChapterStatEntity
import com.example.data.local.QuizSessionEntity
import com.example.data.local.WrongQuestionEntity
import com.example.data.model.QuestionBank
import com.example.ui.MainViewModel
import com.example.ui.UiState
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.PracticeHomeScreen
import com.example.ui.screens.QuizScreen
import com.example.ui.screens.WrongBookScreen
import com.example.ui.theme.CellBioQuizTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      CellBioQuizTheme {
        CellBioQuizApp()
      }
    }
  }
}

private enum class MainTab(
  val route: String,
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
) {
  PRACTICE("practice", "题库", Icons.AutoMirrored.Filled.MenuBook, Icons.AutoMirrored.Outlined.MenuBook),
  WRONG_BOOK("wrong_book", "错题本", Icons.Filled.Bookmarks, Icons.Outlined.Bookmarks),
  ANALYTICS("analytics", "成绩", Icons.Filled.Analytics, Icons.Outlined.Analytics),
}

@Composable
fun CellBioQuizApp() {
  val viewModel: MainViewModel = viewModel(
    factory = viewModelFactory {
      initializer {
        val app = checkNotNull(this[APPLICATION_KEY]) {
          "APPLICATION_KEY missing from CreationExtras"
        }
        val dao = AppDatabase.getInstance(app).studyDao()
        MainViewModel(
          questionBankRepository = QuestionBankRepository(app),
          studyRepository = StudyRepository(dao),
        )
      }
    },
  )

  val questionBankState by viewModel.questionBankState.collectAsStateWithLifecycle()
  val wrongQuestionsState by viewModel.wrongQuestionsState.collectAsStateWithLifecycle()
  val quizSessionsState by viewModel.quizSessionsState.collectAsStateWithLifecycle()
  val chapterStatsState by viewModel.chapterStatsState.collectAsStateWithLifecycle()
  val activeQuiz by viewModel.activeQuiz.collectAsStateWithLifecycle()
  val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()

  val snackbarHostState = remember { SnackbarHostState() }

  LaunchedEffect(actionMessage) {
    val msg = actionMessage ?: return@LaunchedEffect
    snackbarHostState.showSnackbar(msg)
    viewModel.clearActionMessage()
  }

  val active = activeQuiz
  if (active != null) {
    QuizScreen(
      quizState = active,
      onSelectOption = viewModel::selectOption,
      onPrevQuestion = viewModel::prevQuestion,
      onNextQuestion = viewModel::nextQuestion,
      onGoToQuestion = viewModel::goToQuestion,
      onFinishQuiz = viewModel::finishQuiz,
      onRetryMistakes = viewModel::retryCurrentQuizMistakes,
      onCloseQuiz = viewModel::closeQuiz,
    )
    return
  }

  val pendingWrongCount = remember(wrongQuestionsState) {
    val list = (wrongQuestionsState as? UiState.Success)?.data ?: emptyList()
    list.count { !it.mastered }
  }

  val navController = rememberNavController()
  val navBackStackEntry by navController.currentBackStackEntryAsState()
  val currentDestination = navBackStackEntry?.destination

  val navigateToTab: (MainTab) -> Unit = { tab ->
    navController.navigate(tab.route) {
      popUpTo(navController.graph.findStartDestination().id) {
        saveState = true
      }
      launchSingleTop = true
      restoreState = true
    }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useRail = maxWidth >= 600.dp

    if (useRail) {
      Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
      ) { innerPadding ->
        Row(
          modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding),
        ) {
          NavigationRail(
            containerColor = MaterialTheme.colorScheme.surface,
          ) {
            Spacer(modifier = Modifier.weight(0.1f))
            MainTab.entries.forEach { tab ->
              val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
              NavigationRailItem(
                selected = selected,
                onClick = { navigateToTab(tab) },
                icon = {
                  TabIcon(
                    tab = tab,
                    selected = selected,
                    pendingWrongCount = pendingWrongCount,
                  )
                },
                label = { Text(tab.label) },
                modifier = Modifier.testTag("nav_tab_${tab.route}"),
              )
            }
            Spacer(modifier = Modifier.weight(1f))
          }

          TabNavHost(
            navController = navController,
            questionBankState = questionBankState,
            wrongQuestionsState = wrongQuestionsState,
            quizSessionsState = quizSessionsState,
            chapterStatsState = chapterStatsState,
            viewModel = viewModel,
            modifier = Modifier.weight(1f),
          )
        }
      }
    } else {
      Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
          NavigationBar(
            containerColor = MaterialTheme.colorScheme.surface,
          ) {
            MainTab.entries.forEach { tab ->
              val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
              NavigationBarItem(
                selected = selected,
                onClick = { navigateToTab(tab) },
                icon = {
                  TabIcon(
                    tab = tab,
                    selected = selected,
                    pendingWrongCount = pendingWrongCount,
                  )
                },
                label = { Text(tab.label) },
                modifier = Modifier.testTag("nav_tab_${tab.route}"),
              )
            }
          }
        },
      ) { innerPadding ->
        TabNavHost(
          navController = navController,
          questionBankState = questionBankState,
          wrongQuestionsState = wrongQuestionsState,
          quizSessionsState = quizSessionsState,
          chapterStatsState = chapterStatsState,
          viewModel = viewModel,
          modifier = Modifier.padding(innerPadding),
        )
      }
    }
  }
}

@Composable
private fun TabIcon(
  tab: MainTab,
  selected: Boolean,
  pendingWrongCount: Int,
) {
  val icon = if (selected) tab.selectedIcon else tab.unselectedIcon
  if (tab == MainTab.WRONG_BOOK && pendingWrongCount > 0) {
    BadgedBox(
      badge = {
        Badge {
          Text(if (pendingWrongCount > 99) "99+" else "$pendingWrongCount")
        }
      },
    ) {
      Icon(imageVector = icon, contentDescription = tab.label)
    }
  } else {
    Icon(imageVector = icon, contentDescription = tab.label)
  }
}

@Composable
private fun TabNavHost(
  navController: NavHostController,
  questionBankState: UiState<QuestionBank>,
  wrongQuestionsState: UiState<List<WrongQuestionEntity>>,
  quizSessionsState: UiState<List<QuizSessionEntity>>,
  chapterStatsState: UiState<List<ChapterStatEntity>>,
  viewModel: MainViewModel,
  modifier: Modifier = Modifier,
) {
  NavHost(
    navController = navController,
    startDestination = MainTab.PRACTICE.route,
    modifier = modifier.fillMaxSize(),
  ) {
    composable(MainTab.PRACTICE.route) {
      PracticeHomeScreen(
        questionBankState = questionBankState,
        wrongQuestionsState = wrongQuestionsState,
        chapterStatsState = chapterStatsState,
        onRetryLoadBank = viewModel::loadBank,
        onStartChapterQuiz = viewModel::startChapterQuiz,
        onStartRandomQuiz = viewModel::startRandomQuiz,
        onStartWrongReview = viewModel::startWrongReviewQuiz,
      )
    }
    composable(MainTab.WRONG_BOOK.route) {
      WrongBookScreen(
        questionBankState = questionBankState,
        wrongQuestionsState = wrongQuestionsState,
        onStartWrongReview = viewModel::startWrongReviewQuiz,
        onToggleMastered = viewModel::toggleWrongMastered,
        onDeleteWrong = viewModel::deleteWrongQuestion,
      )
    }
    composable(MainTab.ANALYTICS.route) {
      AnalyticsScreen(
        questionBankState = questionBankState,
        quizSessionsState = quizSessionsState,
        chapterStatsState = chapterStatsState,
        wrongQuestionsState = wrongQuestionsState,
        onDeleteSession = viewModel::deleteSession,
      )
    }
  }
}
