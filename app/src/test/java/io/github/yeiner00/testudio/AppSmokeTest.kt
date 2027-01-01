package io.github.yeiner00.testudio

import com.example.MainActivity
import androidx.compose.ui.test.performScrollTo

import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Launches the real app (Application, database, navigation, Compose screens) and walks the main
 * flow: library -> quiz -> back -> import sheet. Catches crashes and broken screens after
 * dependency updates without needing a device.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppSmokeTest {

    @org.junit.Before
    fun finishWelcome() {
        composeRule.onNodeWithText("Ir a mis mazos").performScrollTo().performClick()
    }

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun waitForText(text: String) {
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun waitForTag(tag: String) {
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
        }
    }

    @After
    fun cleanUp() = clearSharedDatabase(composeRule.activity)

    @Test
    fun libraryQuizAndImportSheetWork() {
        // Sample decks are seeded on first launch. The second card can fall below Robolectric's
        // small screen (and then is not composed), so it is checked in the database instead.
        waitForText("Biología Celular")
        val titles = runBlocking {
            (composeRule.activity.application as TestudioApplication).repository
                .observeDecksWithStats().first().map { it.title }
        }
        assertTrue(titles.toString(), "Fundamentos de Programación" in titles)

        // Opening a deck starts a quiz with its 4 questions, after the first unit's intro. The
        // intro is not a question, so the counter names it instead of showing "1/4".
        composeRule.onNodeWithText("Biología Celular").performClick()
        waitForTag("session_interstitial")
        composeRule.onNodeWithTag("quiz_progress_counter")
            .assertTextEquals(composeRule.activity.getString(R.string.quiz_counter_intro))
        composeRule.onNodeWithTag("start_interstitial_button").performClick()
        waitForTag("show_answer_button")
        composeRule.onNodeWithTag("quiz_progress_counter").assertTextEquals("1/4")

        // Nothing answered yet, so closing goes straight back to the library.
        composeRule.onNodeWithTag("quiz_back_button").performClick()
        waitForTag("import_json_fab")

        // The import bottom sheet opens.
        composeRule.onNodeWithTag("import_json_fab").performClick()
        waitForText(composeRule.activity.getString(R.string.import_sheet_title))
    }
}
