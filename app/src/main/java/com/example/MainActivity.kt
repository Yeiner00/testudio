package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.remember
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.local.NoctisDatabase
import com.example.data.repository.QuizRepository
import com.example.ui.NoctisViewModelFactory
import com.example.ui.screens.DeckDetailsScreen
import com.example.ui.screens.DeckDetailsViewModel
import com.example.ui.screens.DeckPrepScreen
import com.example.ui.screens.DeckPrepViewModel
import com.example.ui.screens.FlaggedQuestionsScreen
import com.example.ui.screens.FlaggedQuestionsViewModel
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.LibraryViewModel
import com.example.ui.screens.QuizSessionScreen
import com.example.ui.screens.QuizSessionViewModel
import com.example.ui.theme.NoctisQuizTheme

object NoctisRoutes {
    const val LIBRARY = "library"
    const val FLAGGED_QUESTIONS = "deck_flagged/{deckId}"
    const val DECK_EDIT = "deck_edit/{deckId}"
    const val DECK_DETAILS = "deck_details/{deckId}"
    const val QUIZ_SESSION = "quiz_session/{deckId}/{questionIds}"

    fun deckFlagged(deckId: Long): String = "deck_flagged/$deckId"
    fun deckEdit(deckId: Long): String = "deck_edit/$deckId"
    fun deckDetails(deckId: Long): String = "deck_details/$deckId"
    fun quizSession(deckId: Long, questionIds: List<Long>): String =
        "quiz_session/$deckId/${questionIds.joinToString(",")}"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.dark(
                android.graphics.Color.TRANSPARENT
            )
        )

        val db = NoctisDatabase.getInstance(applicationContext)
        val repository = QuizRepository(
            deckDao = db.deckDao(),
            questionDao = db.questionDao(),
            studySessionDao = db.studySessionDao()
        )

        lifecycleScope.launch {
            repository.ensurePreloadedDecksSeeded(applicationContext)
        }

        setContent {
            NoctisQuizTheme {
                val navController = rememberNavController()

                NavHost(
                    navController = navController,
                    startDestination = NoctisRoutes.LIBRARY,
                    enterTransition = {
                        fadeIn(tween(280, easing = FastOutSlowInEasing)) +
                            slideInHorizontally(tween(300, easing = FastOutSlowInEasing)) { it / 12 }
                    },
                    exitTransition = {
                        fadeOut(tween(220, easing = FastOutSlowInEasing)) +
                            slideOutHorizontally(tween(280, easing = FastOutSlowInEasing)) { -it / 20 }
                    },
                    popEnterTransition = {
                        fadeIn(tween(280, easing = FastOutSlowInEasing)) +
                            slideInHorizontally(tween(280, easing = FastOutSlowInEasing)) { -it / 20 }
                    },
                    popExitTransition = {
                        fadeOut(tween(240, easing = FastOutSlowInEasing)) +
                            slideOutHorizontally(tween(280, easing = FastOutSlowInEasing)) { it / 12 }
                    }
                ) {
                    composable(NoctisRoutes.LIBRARY) {
                        val factory = remember { NoctisViewModelFactory(repository) }
                        val viewModel: LibraryViewModel = viewModel(factory = factory)
                        LibraryScreen(
                            viewModel = viewModel,
                            onStartQuiz = { deckId, questionIds ->
                                if (questionIds.isNotEmpty()) {
                                    navController.navigate(NoctisRoutes.quizSession(deckId, questionIds)) {
                                        launchSingleTop = true
                                    }
                                }
                            },
                            onEditDeck = { deckId ->
                                navController.navigate(NoctisRoutes.deckEdit(deckId)) {
                                    launchSingleTop = true
                                }
                            },
                            onOpenDetails = { deckId ->
                                navController.navigate(NoctisRoutes.deckDetails(deckId)) {
                                    launchSingleTop = true
                                }
                            },
                            onOpenDeckFlagged = { deckId ->
                                navController.navigate(NoctisRoutes.deckFlagged(deckId)) {
                                    launchSingleTop = true
                                }
                            },
                            onExitApp = { finish() }
                        )
                    }

                    composable(
                        route = NoctisRoutes.FLAGGED_QUESTIONS,
                        arguments = listOf(
                            navArgument("deckId") { type = NavType.LongType }
                        )
                    ) { backStackEntry ->
                        val deckId = backStackEntry.arguments?.getLong("deckId") ?: -1L
                        val factory = remember(deckId) {
                            NoctisViewModelFactory(repository = repository, deckId = deckId)
                        }
                        val viewModel: FlaggedQuestionsViewModel = viewModel(factory = factory)
                        FlaggedQuestionsScreen(
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() },
                            onStartPractice = { targetDeckId, questionIds ->
                                if (questionIds.isNotEmpty()) {
                                    navController.navigate(NoctisRoutes.quizSession(targetDeckId, questionIds)) {
                                        launchSingleTop = true
                                    }
                                }
                            }
                        )
                    }

                    composable(
                        route = NoctisRoutes.DECK_EDIT,
                        arguments = listOf(
                            navArgument("deckId") { type = NavType.LongType }
                        )
                    ) { backStackEntry ->
                        val deckId = backStackEntry.arguments?.getLong("deckId") ?: -1L
                        val factory = remember(deckId) {
                            NoctisViewModelFactory(repository = repository, deckId = deckId)
                        }
                        val viewModel: DeckPrepViewModel = viewModel(factory = factory)
                        DeckPrepScreen(
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(
                        route = NoctisRoutes.DECK_DETAILS,
                        arguments = listOf(
                            navArgument("deckId") { type = NavType.LongType }
                        )
                    ) { backStackEntry ->
                        val deckId = backStackEntry.arguments?.getLong("deckId") ?: -1L
                        val factory = remember(deckId) {
                            NoctisViewModelFactory(repository = repository, deckId = deckId)
                        }
                        val viewModel: DeckDetailsViewModel = viewModel(factory = factory)
                        DeckDetailsScreen(
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(
                        route = NoctisRoutes.QUIZ_SESSION,
                        arguments = listOf(
                            navArgument("deckId") { type = NavType.LongType },
                            navArgument("questionIds") { type = NavType.StringType }
                        )
                    ) { backStackEntry ->
                        val deckId = backStackEntry.arguments?.getLong("deckId") ?: -1L
                        val rawIds = backStackEntry.arguments?.getString("questionIds").orEmpty()
                        val questionIds = remember(rawIds) {
                            rawIds.split(",").mapNotNull { it.trim().toLongOrNull() }
                        }
                        val factory = remember(deckId, questionIds) {
                            NoctisViewModelFactory(
                                repository = repository,
                                deckId = deckId,
                                questionIds = questionIds
                            )
                        }
                        val viewModel: QuizSessionViewModel = viewModel(factory = factory)
                        QuizSessionScreen(
                            viewModel = viewModel,
                            onExitToHome = {
                                val poppedToLibrary = navController.popBackStack(
                                    route = NoctisRoutes.LIBRARY,
                                    inclusive = false
                                )
                                if (!poppedToLibrary) {
                                    navController.popBackStack()
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}
