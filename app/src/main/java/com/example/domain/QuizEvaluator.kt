package com.example.domain

import com.example.data.model.EvaluationResult
import com.example.data.model.QuestionPayload
import com.example.data.model.StudyQuestion
import com.example.data.model.UserAnswer

object QuizEvaluator {

    fun evaluate(question: StudyQuestion, answer: UserAnswer): EvaluationResult {
        val explanation = question.explanation
        return when (val payload = question.payload) {
            is QuestionPayload.SingleChoice -> {
                val chosen = (answer as? UserAnswer.SingleChoice)?.selectedIndex ?: -1
                val isCorrect = chosen == payload.correctIndex
                val correctText = payload.options.getOrNull(payload.correctIndex).orEmpty()
                EvaluationResult(
                    isCorrect = isCorrect,
                    correctSummary = correctText,
                    explanation = explanation
                )
            }

            is QuestionPayload.MultipleChoice -> {
                val chosen = (answer as? UserAnswer.MultipleChoice)?.selectedIndices ?: emptySet()
                val expected = payload.correctIndices.toSet()
                val isCorrect = chosen == expected && expected.isNotEmpty()
                val correctSummary = payload.correctIndices
                    .mapNotNull { payload.options.getOrNull(it) }
                    .joinToString(", ")
                EvaluationResult(
                    isCorrect = isCorrect,
                    correctSummary = correctSummary,
                    explanation = explanation
                )
            }

            is QuestionPayload.TrueFalse -> {
                val chosen = (answer as? UserAnswer.TrueFalse)?.selectedAnswer
                val isCorrect = chosen == payload.correctAnswer
                val correctText = if (payload.correctAnswer) "Verdadero" else "Falso"
                EvaluationResult(
                    isCorrect = isCorrect,
                    correctSummary = correctText,
                    explanation = explanation
                )
            }

            is QuestionPayload.Matching -> {
                val chosenMap = (answer as? UserAnswer.Matching)?.leftToRightIndex ?: emptyMap()
                val isCorrect = payload.pairs.indices.all { idx -> chosenMap[idx] == idx }
                val correctSummary = payload.pairs.joinToString(" · ") { "${it.left} → ${it.right}" }
                EvaluationResult(
                    isCorrect = isCorrect,
                    correctSummary = correctSummary,
                    explanation = explanation
                )
            }
        }
    }
}
