package io.github.yeiner00.testudio

import com.example.MainActivity

import android.content.ComponentName
import android.content.pm.ActivityInfo
import androidx.activity.ComponentDialog
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowDialog

/** Going back must always lead somewhere sensible: never to a copy of the library or a blank app. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BackNavigationTest {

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

    /** Bottom sheets live in their own window, which receives the back press. */
    private fun pressBackInSheet() {
        composeRule.runOnUiThread {
            (ShadowDialog.getLatestDialog() as ComponentDialog).onBackPressedDispatcher.onBackPressed()
        }
        composeRule.waitForIdle()
    }

    private fun openWizardOnAiStep() {
        waitForTag("import_json_fab")
        composeRule.onNodeWithTag("import_json_fab").performClick()
        waitForTag("open_ai_wizard_button")
        composeRule.onNodeWithTag("open_ai_wizard_button").performClick()
        waitForTag("wizard_topic_input")
        composeRule.onNodeWithTag("wizard_topic_input").performTextInput(TOPIC)
        composeRule.onNodeWithTag("wizard_copy_button").performScrollTo().performClick()
        waitForTag("wizard_answer_input")
    }

    /**
     * Opened from the installer and then from its icon, the app used to stack a second copy of
     * itself: going back closed the copy and showed the same library again.
     */
    @Test
    fun onlyOneCopyOfTheAppCanBeOpen() {
        val activity = composeRule.activity
        val info = activity.packageManager.getActivityInfo(ComponentName(activity, MainActivity::class.java), 0)
        assertEquals("com.example.MainActivity", info.name)
        assertEquals(ActivityInfo.LAUNCH_SINGLE_TASK, info.launchMode)
    }

    /** The leaving screen still takes taps while it fades: a second one must not close the library. */
    @Test
    fun leavingAScreenTwiceKeepsTheLibrary() {
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithText("Biología Celular").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Biología Celular").performClick()
        waitForTag("quiz_back_button")
        composeRule.waitForIdle()

        val close = composeRule.onNodeWithTag("quiz_back_button")
            .fetchSemanticsNode().config[SemanticsActions.OnClick].action!!
        composeRule.runOnUiThread {
            close()
            close()
        }
        composeRule.waitForIdle()
        waitForTag("import_json_fab")
    }

    @Test
    fun backInTheWizardReturnsToThePreviousStep() {
        openWizardOnAiStep()
        pressBackInSheet()
        waitForTag("wizard_topic_input")
        composeRule.onNodeWithTag("wizard_topic_input").assertTextContains(TOPIC)

        pressBackInSheet()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithTag("wizard_topic_input").fetchSemanticsNodes().isEmpty()
        }
        waitForTag("import_json_fab")
    }

    /** Android may recreate the app while the user is in the AI app copying the answer. */
    @Test
    fun wizardSurvivesTheAppBeingRecreated() {
        openWizardOnAiStep()
        composeRule.activityRule.scenario.recreate()
        waitForTag("wizard_answer_input")
        pressBackInSheet()
        waitForTag("wizard_topic_input")
        composeRule.onNodeWithTag("wizard_topic_input").assertTextContains(TOPIC)
    }
}

private const val TOPIC = "Química orgánica"
