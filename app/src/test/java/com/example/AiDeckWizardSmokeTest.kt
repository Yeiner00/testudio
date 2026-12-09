package com.example

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.example.domain.JsonDeckImporter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Walks the AI deck wizard in the real app: topic -> copy the prompt -> paste the AI answer
 * (with chat text around the JSON) -> review -> import, ending with the deck in the library.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AiDeckWizardSmokeTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    /**
     * The app database is a process-wide singleton that outlives this test, so the imported
     * deck is removed again: other smoke tests expect only the two sample decks.
     */
    @After
    fun deleteImportedDeck() = runBlocking {
        val repository = (composeRule.activity.application as TestudioApplication).repository
        repository.observeDecksWithStats().first()
            .filter { it.title == IMPORTED_TITLE }
            .forEach { repository.deleteDeck(it.id) }
    }

    private fun waitForTag(tag: String) {
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun waitForText(text: String) {
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun wizardTurnsAnAiAnswerIntoADeck() {
        waitForTag("import_json_fab")
        composeRule.onNodeWithTag("import_json_fab").performClick()
        waitForTag("open_ai_wizard_button")
        composeRule.onNodeWithTag("open_ai_wizard_button").performClick()

        // Step 1: nothing can be sent without a topic.
        waitForTag("wizard_topic_input")
        composeRule.onNodeWithTag("wizard_copy_button").assertIsNotEnabled()
        composeRule.onNodeWithTag("wizard_topic_input").performTextInput("Química orgánica")
        composeRule.onNodeWithTag("wizard_count_60").performClick()
        composeRule.onNodeWithTag("wizard_copy_button").performScrollTo().assertIsEnabled().performClick()

        // Step 2: paste the AI's answer, chat text included.
        waitForTag("wizard_answer_input")
        val title = IMPORTED_TITLE
        val deckJson = JsonDeckImporter.SAMPLE_TEMPLATE_JSON.replace("\"Biología Celular\"", "\"$title\"")
        composeRule.onNodeWithTag("wizard_answer_input").performTextInput("Aquí tienes:\n```json\n$deckJson\n```")
        composeRule.onNodeWithTag("wizard_review_button").performScrollTo().performClick()

        // Step 3: the summary shows the deck before it is saved.
        waitForTag("wizard_summary_card")
        waitForText(title)
        composeRule.onNodeWithTag("wizard_import_button").performScrollTo().performClick()

        // The sheet closes and the deck is in the library.
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithTag("wizard_summary_card").fetchSemanticsNodes().isEmpty()
        }
        waitForText(title)
    }
}

private const val IMPORTED_TITLE = "Química orgánica desde IA"
