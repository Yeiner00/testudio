package io.github.yeiner00.testudio.domain

import io.github.yeiner00.testudio.data.local.QuestionEntity
import io.github.yeiner00.testudio.data.model.StudyQuestion
import io.github.yeiner00.testudio.data.model.needsReinforcement
import kotlin.math.roundToLong
import kotlin.random.Random

object SpacedRepetitionEngine {

    private const val MINUTE_MILLIS = 60_000L
    private const val FIRST_CORRECT_MINUTES = 12L * 60L // 12 hours
    private const val SECOND_CORRECT_MINUTES = 48L * 60L // 2 days
    private const val WRONG_COOLDOWN_MINUTES = 15L // 15 minutes
    private const val MAX_INTERVAL_MINUTES = 180L * 24L * 60L // 180 days
    const val MIN_ATTEMPTS_FOR_RANKING = 3
    const val MAX_TOP_FAILED_QUESTIONS = 5
    private val STANDARD_QUIZ_PRESETS = listOf(10, 20, 30)

    fun scheduleNext(
        question: QuestionEntity,
        isCorrect: Boolean,
        nowMillis: Long = System.currentTimeMillis()
    ): QuestionEntity {
        val updatedAttempts = question.totalAttempts + 1
        if (isCorrect && question.repetitions >= 1 && nowMillis < question.nextReviewAt) {
            // Early review ("practicar igual" once everything is learned): a correct answer
            // before the question is due proves little, so its schedule stays as it was
            // instead of stretching the interval as if the full wait had passed.
            return question.copy(
                lastReviewedAt = nowMillis,
                lastResultCorrect = true,
                totalAttempts = updatedAttempts
            )
        }
        if (isCorrect) {
            val newRepetitions = question.repetitions + 1
            val newEase = (question.easeFactor + 0.10f).coerceIn(1.3f, 2.8f)
            val newIntervalMinutes = when (question.repetitions) {
                0 -> FIRST_CORRECT_MINUTES
                1 -> SECOND_CORRECT_MINUTES
                else -> {
                    val base = question.intervalMinutes.coerceAtLeast(SECOND_CORRECT_MINUTES)
                    (base * newEase).roundToLong().coerceAtMost(MAX_INTERVAL_MINUTES)
                }
            }
            return question.copy(
                nextReviewAt = nowMillis + newIntervalMinutes * MINUTE_MILLIS,
                intervalMinutes = newIntervalMinutes,
                easeFactor = newEase,
                repetitions = newRepetitions,
                lastReviewedAt = nowMillis,
                lastResultCorrect = true,
                totalAttempts = updatedAttempts
            )
        } else {
            val newEase = (question.easeFactor - 0.20f).coerceAtLeast(1.3f)
            return question.copy(
                nextReviewAt = nowMillis + WRONG_COOLDOWN_MINUTES * MINUTE_MILLIS,
                intervalMinutes = WRONG_COOLDOWN_MINUTES,
                easeFactor = newEase,
                repetitions = 0,
                lapses = question.lapses + 1,
                lastReviewedAt = nowMillis,
                lastResultCorrect = false,
                totalAttempts = updatedAttempts,
                wrongCount = question.wrongCount + 1,
                lastWrongAt = nowMillis
            )
        }
    }

    /**
     * Builds one session of up to [limit] questions as a mix, so progress never stalls and
     * failed questions never take over a whole session:
     *
     * - **New**: never-seen questions in course order (unit as it first appears in the deck,
     *   then level 1 → 3, then file order). About 40% of the session; 20% when too many
     *   failed and due questions have piled up (more than twice the session size).
     * - **Reinforcement**: failed questions whose short wait is over, oldest failure first.
     *   Capped at about 30% while new questions remain, 50% once the whole deck has been seen.
     * - **Review**: questions answered right whose interval has come due, most overdue first.
     *
     * Slots a group cannot fill go, in order, to: more new questions, more reviews, early
     * practice of learned questions (weakest first), more due reinforcement, and last the
     * failed questions still in their wait (with a backlog, due reviews and reinforcement
     * come before more new questions). So once every question has been seen the deck
     * keeps working as pure spaced repetition, and "practicar igual" with nothing due
     * practices the weakest learned questions instead of repeating the ones just failed.
     *
     * New questions keep their course order in the session; the rest are mixed in among them.
     */
    fun selectSmartQuestionsForQuiz(
        candidates: List<QuestionEntity>,
        limit: Int,
        nowMillis: Long = System.currentTimeMillis(),
        random: Random = Random.Default
    ): List<QuestionEntity> {
        if (candidates.isEmpty() || limit <= 0) return emptyList()

        val unitRank = HashMap<String, Int>()
        candidates.sortedBy { it.id }.forEach { q -> unitRank.getOrPut(q.unit.trim()) { unitRank.size } }

        val newTier = mutableListOf<QuestionEntity>()
        val reinforceDueTier = mutableListOf<QuestionEntity>()
        val reviewDueTier = mutableListOf<QuestionEntity>()
        val practiceTier = mutableListOf<QuestionEntity>()
        val reinforceWaitingTier = mutableListOf<QuestionEntity>()

        for (q in candidates) {
            val isFailed = needsReinforcement(q.lastResultCorrect, q.lapses, q.repetitions)
            val isDue = q.nextReviewAt <= nowMillis
            when {
                q.totalAttempts == 0 -> newTier += q
                isFailed && isDue -> reinforceDueTier += q
                isFailed -> reinforceWaitingTier += q
                isDue -> reviewDueTier += q
                else -> practiceTier += q
            }
        }

        // New questions follow the deck's course order. The other groups are shuffled first so
        // ties are broken randomly, then stable-sorted by priority.
        val newQueue = ArrayDeque(
            newTier.sortedWith(compareBy<QuestionEntity>({ unitRank[it.unit.trim()] ?: 0 }, { it.level }, { it.id }))
        )
        val reinforceDue = ArrayDeque(
            reinforceDueTier.shuffled(random).sortedBy { it.lastWrongAt ?: it.lastReviewedAt ?: 0L }
        )
        val reviewDue = ArrayDeque(reviewDueTier.shuffled(random).sortedBy { it.nextReviewAt })
        val practice = ArrayDeque(
            practiceTier.shuffled(random).sortedWith(compareBy<QuestionEntity>({ it.easeFactor }, { it.nextReviewAt }))
        )
        val reinforceWaiting = ArrayDeque(reinforceWaitingTier.shuffled(random).sortedBy { it.nextReviewAt })

        val courseInProgress = newQueue.isNotEmpty()
        val backlog = courseInProgress && reinforceDue.size + reviewDue.size > 2 * limit
        val newQuota: Int
        val reinforceQuota: Int
        if (courseInProgress) {
            newQuota = ceilShare(limit, if (backlog) 0.2 else 0.4)
            reinforceQuota = ceilShare(limit - newQuota, 0.5)
        } else {
            newQuota = 0
            reinforceQuota = ceilShare(limit, 0.5)
        }
        val reviewQuota = (limit - newQuota - reinforceQuota).coerceAtLeast(0)

        val pickedNew = mutableListOf<QuestionEntity>()
        val pickedOthers = mutableListOf<QuestionEntity>()
        fun take(source: ArrayDeque<QuestionEntity>, count: Int, into: MutableList<QuestionEntity>) {
            repeat(minOf(count, source.size, limit - pickedNew.size - pickedOthers.size)) {
                into += source.removeFirst()
            }
        }
        fun fill(source: ArrayDeque<QuestionEntity>, into: MutableList<QuestionEntity>) =
            take(source, Int.MAX_VALUE, into)

        take(newQueue, newQuota, pickedNew)
        take(reinforceDue, reinforceQuota, pickedOthers)
        take(reviewDue, reviewQuota, pickedOthers)

        if (backlog) {
            // Catching up comes before new material until the pile is back under control.
            fill(reviewDue, pickedOthers)
            fill(reinforceDue, pickedOthers)
            fill(newQueue, pickedNew)
        } else {
            fill(newQueue, pickedNew)
            fill(reviewDue, pickedOthers)
        }
        fill(practice, pickedOthers)
        fill(reinforceDue, pickedOthers)
        fill(reinforceWaiting, pickedOthers)

        // New questions stay in course order; reinforcement and review are spread among them.
        val session = pickedNew.toMutableList()
        for (q in pickedOthers.shuffled(random)) {
            session.add(random.nextInt(session.size + 1), q)
        }
        return session
    }

    private fun ceilShare(total: Int, share: Double): Int =
        if (total <= 0) 0 else kotlin.math.ceil(total * share).toInt().coerceIn(1, total)

    /**
     * Returns selectable question count presets (10, 20, 30) bounded by [maxQuestions].
     * Never shows options exceeding the deck's available count.
     */
    fun availableQuestionCountOptions(maxQuestions: Int): List<Int> {
        if (maxQuestions <= 0) return emptyList()
        if (maxQuestions < 10) return listOf(maxQuestions)
        val presets = STANDARD_QUIZ_PRESETS.filter { it <= maxQuestions }
        return if (maxQuestions < 30 && maxQuestions !in presets) {
            presets + maxQuestions
        } else {
            presets
        }
    }

    /**
     * Returns up to 5 most-failed questions with at least 3 recorded attempts.
     * Ranked by failure rate descending, then raw failure count descending,
     * then most recently failed descending.
     */
    fun rankMostFailedQuestions(questions: List<StudyQuestion>): List<StudyQuestion> {
        return questions
            .filter { it.totalAttempts >= MIN_ATTEMPTS_FOR_RANKING && it.wrongCount > 0 }
            .sortedWith(
                compareByDescending<StudyQuestion> { it.failureRate }
                    .thenByDescending { it.wrongCount }
                    .thenByDescending { it.lastWrongAt ?: 0L }
            )
            .take(MAX_TOP_FAILED_QUESTIONS)
    }

    fun formatCooldownRemaining(
        nextReviewAt: Long,
        nowMillis: Long = System.currentTimeMillis()
    ): String {
        val diffMillis = nextReviewAt - nowMillis
        if (diffMillis <= 0L) return "Lista ahora"
        val totalMinutes = (diffMillis / MINUTE_MILLIS).coerceAtLeast(1L)
        return when {
            totalMinutes < 60L -> "$totalMinutes min"
            totalMinutes < 24L * 60L -> "${totalMinutes / 60L} h"
            else -> "${totalMinutes / (24L * 60L)} d"
        }
    }
}
