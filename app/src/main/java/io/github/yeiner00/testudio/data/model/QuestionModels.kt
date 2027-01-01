package io.github.yeiner00.testudio.data.model

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import io.github.yeiner00.testudio.R

enum class QuestionType(
    val storageKey: String,
    @StringRes val labelRes: Int
) {
    SINGLE_CHOICE("single_choice", R.string.type_single),
    MULTIPLE_CHOICE("multiple_choice", R.string.type_multiple),
    TRUE_FALSE("true_false", R.string.type_true_false),
    MATCHING("matching", R.string.type_matching);

    companion object {
        fun fromStorageKey(key: String): QuestionType {
            return entries.firstOrNull { it.storageKey == key } ?: SINGLE_CHOICE
        }
    }
}

@Immutable
data class MatchingPair(
    val left: String,
    val right: String
)

@Immutable
sealed interface QuestionPayload {
    @Immutable
    data class SingleChoice(
        val options: List<String>,
        val correctIndex: Int
    ) : QuestionPayload

    @Immutable
    data class MultipleChoice(
        val options: List<String>,
        val correctIndices: List<Int>
    ) : QuestionPayload

    @Immutable
    data class TrueFalse(
        val correctAnswer: Boolean
    ) : QuestionPayload

    @Immutable
    data class Matching(
        val pairs: List<MatchingPair>
    ) : QuestionPayload
}

@Immutable
sealed interface UserAnswer {
    @Immutable
    data class SingleChoice(val selectedIndex: Int) : UserAnswer
    @Immutable
    data class MultipleChoice(val selectedIndices: Set<Int>) : UserAnswer
    @Immutable
    data class TrueFalse(val selectedAnswer: Boolean) : UserAnswer
    /**
     * Maps left pair index -> original right pair index chosen by the user.
     */
    @Immutable
    data class Matching(val leftToRightIndex: Map<Int, Int>) : UserAnswer
    /** The user admitted not knowing the answer instead of guessing. Always counts as a miss. */
    @Immutable
    data object DontKnow : UserAnswer
}

@Immutable
data class EvaluationResult(
    val isCorrect: Boolean,
    val correctSummary: String,
    val explanation: String
)

/** A question was failed last time, or has lapsed and not been answered correctly since. */
fun needsReinforcement(lastResultCorrect: Boolean?, lapses: Int, repetitions: Int): Boolean =
    lastResultCorrect == false || (lapses > 0 && repetitions == 0)

@Immutable
data class StudyQuestion(
    val id: Long,
    val deckId: Long,
    val type: QuestionType,
    val prompt: String,
    val payload: QuestionPayload,
    val explanation: String,
    val nextReviewAt: Long,
    val intervalMinutes: Long,
    val easeFactor: Float,
    val repetitions: Int,
    val lapses: Int,
    val lastReviewedAt: Long?,
    val lastResultCorrect: Boolean?,
    val isIncluded: Boolean = true,
    val isFlagged: Boolean = false,
    val totalAttempts: Int = 0,
    val wrongCount: Int = 0,
    val lastWrongAt: Long? = null,
    val unit: String = "",
    val level: Int = 1
) {
    fun isDue(nowMillis: Long): Boolean = nextReviewAt <= nowMillis
    fun needsReinforcement(): Boolean = needsReinforcement(lastResultCorrect, lapses, repetitions)
    val failureRate: Double
        get() = if (totalAttempts <= 0) 0.0 else wrongCount.toDouble() / totalAttempts.toDouble()
}

sealed interface DeckLaunchResult {
    data class Ready(val questionIds: List<Long>) : DeckLaunchResult
    data class InCooldown(
        val deckId: Long,
        val activeQuestionIds: List<Long>,
        val nextAvailableInText: String
    ) : DeckLaunchResult
    data object NoActiveQuestions : DeckLaunchResult
}
