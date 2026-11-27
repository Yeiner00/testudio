package com.example.domain

import com.example.data.local.QuestionEntity
import com.example.data.model.StudyQuestion
import com.example.data.model.needsReinforcement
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
     * Selects up to [limit] questions randomly while prioritizing:
     * 1. Previously failed questions needing reinforcement (due first, then remaining failed)
     * 2. Unseen questions (0 attempts)
     * 3. Previously passed questions that are due again
     * 4. Remaining active questions still in cooldown (to guarantee full quiz length when due < limit)
     */
    fun selectSmartQuestionsForQuiz(
        candidates: List<QuestionEntity>,
        limit: Int,
        nowMillis: Long = System.currentTimeMillis(),
        random: Random = Random.Default
    ): List<QuestionEntity> {
        if (candidates.isEmpty() || limit <= 0) return emptyList()

        val failedDueTier = mutableListOf<QuestionEntity>()
        val unseenTier = mutableListOf<QuestionEntity>()
        val dueReviewTier = mutableListOf<QuestionEntity>()
        val failedCooldownTier = mutableListOf<QuestionEntity>()
        val cooldownTier = mutableListOf<QuestionEntity>()

        for (q in candidates) {
            val isFailed = needsReinforcement(q.lastResultCorrect, q.lapses, q.repetitions)
            val isDue = q.nextReviewAt <= nowMillis
            when {
                isFailed && isDue -> failedDueTier += q
                q.totalAttempts == 0 -> unseenTier += q
                isDue -> dueReviewTier += q
                isFailed -> failedCooldownTier += q
                else -> cooldownTier += q
            }
        }

        val ordered = buildList(candidates.size) {
            addAll(failedDueTier.shuffled(random))
            addAll(unseenTier.shuffled(random))
            addAll(dueReviewTier.shuffled(random))
            addAll(failedCooldownTier.shuffled(random))
            addAll(cooldownTier.shuffled(random))
        }
        return ordered.take(limit)
    }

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
