package io.github.yeiner00.testudio.domain

import io.github.yeiner00.testudio.data.model.EvaluationResult
import io.github.yeiner00.testudio.data.model.QuestionPayload
import io.github.yeiner00.testudio.data.model.StudyQuestion
import io.github.yeiner00.testudio.data.model.UserAnswer

object QuizEvaluator {

    fun correctSummary(question: StudyQuestion): String = when (val payload = question.payload) {
        is QuestionPayload.SingleChoice ->
            payload.options.getOrNull(payload.correctIndex).orEmpty()
        is QuestionPayload.MultipleChoice ->
            payload.correctIndices.mapNotNull { payload.options.getOrNull(it) }.joinToString(", ")
        is QuestionPayload.TrueFalse ->
            if (payload.correctAnswer) "Verdadero" else "Falso"
        is QuestionPayload.Matching ->
            payload.pairs.joinToString(" · ") { "${it.left} → ${it.right}" }
    }

    fun evaluate(question: StudyQuestion, answer: UserAnswer): EvaluationResult {
        val explanation = question.explanation
        val summary = correctSummary(question)
        val isCorrect = if (answer is UserAnswer.DontKnow) false else when (val payload = question.payload) {
            is QuestionPayload.SingleChoice -> {
                val chosen = (answer as? UserAnswer.SingleChoice)?.selectedIndex ?: -1
                chosen == payload.correctIndex
            }
            is QuestionPayload.MultipleChoice -> {
                val chosen = (answer as? UserAnswer.MultipleChoice)?.selectedIndices ?: emptySet()
                val expected = payload.correctIndices.toSet()
                chosen == expected && expected.isNotEmpty()
            }
            is QuestionPayload.TrueFalse -> {
                val chosen = (answer as? UserAnswer.TrueFalse)?.selectedAnswer
                chosen == payload.correctAnswer
            }
            is QuestionPayload.Matching -> {
                val chosenMap = (answer as? UserAnswer.Matching)?.leftToRightIndex ?: emptyMap()
                payload.pairs.indices.all { idx -> chosenMap[idx] == idx }
            }
        }
        return EvaluationResult(
            isCorrect = isCorrect,
            correctSummary = summary,
            explanation = explanation
        )
    }
}
