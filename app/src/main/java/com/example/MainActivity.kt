package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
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

/**
 * Runs [navigate] only while [from] is the screen on top. A screen still takes taps while it
 * fades out, so a quick second tap on "back" would also close the library and leave the app
 * blank, and one on a deck could open two screens.
 */
private inline fun NavController.ifOnTop(from: NavBackStackEntry, navigate: NavController.() -> Unit) {
    if (currentBackStackEntry?.id == from.id) navigate()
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

        val app = application as TestudioApplication
        val repository = app.repository
        app.ensureSeeded()

        setContent {
            NoctisQuizTheme {
                val navController = rememberNavController()
                // Springs from the theme's expressive motion scheme: movement settles with a
                // slight bounce, fades stay non-bouncy (effects specs never overshoot).
                val motion = MaterialTheme.motionScheme

                NavHost(
                    navController = navController,
                    startDestination = NoctisRoutes.LIBRARY,
                    // Fast specs keep navigation feeling instant while still giving a sense of
                    // direction.
                    enterTransition = {
                        fadeIn(motion.fastEffectsSpec()) +
                            slideInHorizontally(motion.fastSpatialSpec()) { it / 16 }
                    },
                    exitTransition = {
                        fadeOut(motion.fastEffectsSpec()) +
                            slideOutHorizontally(motion.fastSpatialSpec()) { -it / 24 }
                    },
                    popEnterTransition = {
                        fadeIn(motion.fastEffectsSpec()) +
                            slideInHorizontally(motion.fastSpatialSpec()) { -it / 24 }
                    },
                    popExitTransition = {
                        fadeOut(motion.fastEffectsSpec()) +
                            slideOutHorizontally(motion.fastSpatialSpec()) { it / 16 }
                    }
                ) {
                    composable(NoctisRoutes.LIBRARY) { backStackEntry ->
                        val factory = remember { NoctisViewModelFactory(repository, resources = applicationContext.resources) }
                        val viewModel: LibraryViewModel = viewModel(factory = factory)
                        LibraryScreen(
                            viewModel = viewModel,
                            onStartQuiz = { deckId, questionIds ->
                                if (questionIds.isNotEmpty()) {
                                    navController.ifOnTop(backStackEntry) {
                                        navigate(NoctisRoutes.quizSession(deckId, questionIds))
                                    }
                                }
                            },
                            onEditDeck = { deckId ->
                                navController.ifOnTop(backStackEntry) { navigate(NoctisRoutes.deckEdit(deckId)) }
                            },
                            onOpenDetails = { deckId ->
                                navController.ifOnTop(backStackEntry) { navigate(NoctisRoutes.deckDetails(deckId)) }
                            },
                            onOpenDeckFlagged = { deckId ->
                                navController.ifOnTop(backStackEntry) { navigate(NoctisRoutes.deckFlagged(deckId)) }
                            }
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
                            NoctisViewModelFactory(
                                repository = repository,
                                resources = applicationContext.resources,
                                deckId = deckId
                            )
                        }
                        val viewModel: FlaggedQuestionsViewModel = viewModel(factory = factory)
                        FlaggedQuestionsScreen(
                            viewModel = viewModel,
                            onBack = { navController.ifOnTop(backStackEntry) { popBackStack() } },
                            onStartPractice = { targetDeckId, questionIds ->
                                if (questionIds.isNotEmpty()) {
                                    navController.ifOnTop(backStackEntry) {
                                        navigate(NoctisRoutes.quizSession(targetDeckId, questionIds))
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
                            NoctisViewModelFactory(
                                repository = repository,
                                resources = applicationContext.resources,
                                deckId = deckId
                            )
                        }
                        val viewModel: DeckPrepViewModel = viewModel(factory = factory)
                        DeckPrepScreen(
                            viewModel = viewModel,
                            onBack = { navController.ifOnTop(backStackEntry) { popBackStack() } }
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
                            NoctisViewModelFactory(
                                repository = repository,
                                resources = applicationContext.resources,
                                deckId = deckId
                            )
                        }
                        val viewModel: DeckDetailsViewModel = viewModel(factory = factory)
                        DeckDetailsScreen(
                            viewModel = viewModel,
                            onBack = { navController.ifOnTop(backStackEntry) { popBackStack() } }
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
                                resources = applicationContext.resources,
                                deckId = deckId,
                                questionIds = questionIds
                            )
                        }
                        val viewModel: QuizSessionViewModel = viewModel(factory = factory)
                        QuizSessionScreen(
                            viewModel = viewModel,
                            onExitToHome = {
                                navController.ifOnTop(backStackEntry) {
                                    popBackStack(route = NoctisRoutes.LIBRARY, inclusive = false)
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}
