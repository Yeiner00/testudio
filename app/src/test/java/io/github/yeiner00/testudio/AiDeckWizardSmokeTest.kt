package io.github.yeiner00.testudio

import com.example.MainActivity

import android.content.ClipData
import android.content.ClipboardManager
import android.view.View
import android.view.inspector.WindowInspector
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import io.github.yeiner00.testudio.domain.JsonDeckImporter
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadow.api.Shadow
import org.robolectric.shadows.ShadowViewRootImpl
import org.robolectric.util.ReflectionHelpers

/**
 * Walks the AI deck wizard in the real app: topic -> copy the prompt -> paste the AI answer
 * (with chat text around the JSON) -> review -> import, ending with the deck in the library.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AiDeckWizardSmokeTest {

    @org.junit.Before
    fun finishWelcome() {
        composeRule.onNodeWithText("Ir a mis mazos").performScrollTo().performClick()
    }

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @After
    fun cleanUp() = clearSharedDatabase(composeRule.activity)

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
    fun pastedJsonIsReviewedBeforeImport() {
        waitForTag("import_json_fab")
        composeRule.onNodeWithTag("import_json_fab").performClick()
        // The + sheet offers the three ways to make a deck.
        waitForTag("open_paste_button")
        composeRule.onNodeWithTag("open_ai_wizard_button").assertExists()
        composeRule.onNodeWithTag("pick_json_file_button").assertExists()
        composeRule.onNodeWithTag("open_paste_button").performClick()

        waitForTag("wizard_answer_input")
        val deckJson = JsonDeckImporter.SAMPLE_TEMPLATE_JSON.replace("\"Biología Celular\"", "\"$IMPORTED_TITLE\"")
        composeRule.onNodeWithTag("wizard_answer_input").performTextInput(deckJson)
        composeRule.onNodeWithTag("wizard_review_button").performScrollTo().performClick()

        waitForTag("wizard_summary_card")
        composeRule.onNodeWithTag("wizard_import_button").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithTag("wizard_summary_card").fetchSemanticsNodes().isEmpty()
        }
        waitForText(IMPORTED_TITLE)
    }

    // Change window focus at the root so hasWindowFocus() and the Compose callback agree.
    private fun View.setTestWindowFocus(focused: Boolean) {
        val root = ReflectionHelpers.callInstanceMethod<Any>(this, "getViewRootImpl")
        Shadow.extract<ShadowViewRootImpl>(root).callWindowFocusChanged(focused)
    }

    @Test
    fun sheetFocusDetectsANewDeckOnlyOnceWithoutImporting() {
        waitForTag("import_json_fab")
        composeRule.onNodeWithTag("import_json_fab").performClick()
        waitForTag("open_ai_wizard_button")
        composeRule.onNodeWithTag("open_ai_wizard_button").performClick()
        waitForTag("wizard_topic_input")
        composeRule.onNodeWithTag("wizard_topic_input").performTextInput("Química")
        composeRule.onNodeWithTag("wizard_copy_button").performScrollTo().performClick()
        waitForTag("wizard_answer_input")

        // Returning from another app focuses the modal window, not the activity behind it.
        val sheet = composeRule.runOnIdle {
            val activity = composeRule.activity
            activity.window.decorView.setTestWindowFocus(false)
            WindowInspector.getGlobalWindowViews().last { it !== activity.window.decorView }
                .also { it.setTestWindowFocus(false) }
        }
        composeRule.runOnIdle {
            val manager = checkNotNull(composeRule.activity.getSystemService(ClipboardManager::class.java))
            val json = JsonDeckImporter.SAMPLE_TEMPLATE_JSON.replace("Biología Celular", IMPORTED_TITLE)
            manager.setPrimaryClip(ClipData.newPlainText("Respuesta", json))
        }
        composeRule.onNodeWithTag("wizard_summary_card").assertDoesNotExist()
        composeRule.runOnIdle { sheet.setTestWindowFocus(true) }
        waitForTag("wizard_summary_card")
        waitForText(IMPORTED_TITLE)
        composeRule.onNodeWithTag("wizard_paste_again_button").performScrollTo().performClick()
        waitForTag("wizard_answer_input")
        composeRule.mainClock.advanceTimeBy(100)
        composeRule.onNodeWithTag("wizard_summary_card").assertDoesNotExist()
        composeRule.onNodeWithTag("wizard_review_button").assertIsNotEnabled()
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
