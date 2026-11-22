package com.example.data.local

import androidx.compose.runtime.Immutable
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "decks")
data class DeckEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String,
    val createdAt: Long,
    val questionLimit: Int = 10
)

@Entity(
    tableName = "questions",
    foreignKeys = [
        ForeignKey(
            entity = DeckEntity::class,
            parentColumns = ["id"],
            childColumns = ["deckId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["deckId"]),
        Index(value = ["nextReviewAt"]),
        Index(value = ["isFlagged"])
    ]
)
data class QuestionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val deckId: Long,
    val type: String,
    val prompt: String,
    val payloadJson: String,
    val explanation: String,
    val nextReviewAt: Long,
    val intervalMinutes: Long = 0,
    val easeFactor: Float = 2.5f,
    val repetitions: Int = 0,
    val lapses: Int = 0,
    val lastReviewedAt: Long? = null,
    val lastResultCorrect: Boolean? = null,
    val isIncluded: Boolean = true,
    val isFlagged: Boolean = false,
    val totalAttempts: Int = 0,
    val wrongCount: Int = 0,
    val lastWrongAt: Long? = null
)

@Entity(
    tableName = "study_sessions",
    foreignKeys = [
        ForeignKey(
            entity = DeckEntity::class,
            parentColumns = ["id"],
            childColumns = ["deckId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["deckId"])]
)
data class StudySessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val deckId: Long,
    val deckTitle: String,
    val totalQuestions: Int,
    val correctCount: Int,
    val completedAt: Long
)

@Immutable
data class DeckWithStats(
    val id: Long,
    val title: String,
    val description: String,
    val createdAt: Long,
    val questionLimit: Int,
    val totalQuestions: Int,
    val activeQuestions: Int,
    val dueQuestions: Int,
    val masteredQuestions: Int,
    val flaggedQuestions: Int = 0,
    val lastCompletedAt: Long? = null
) {
    val effectiveQuestionLimit: Int
        get() = if (activeQuestions > 0) minOf(questionLimit, activeQuestions) else minOf(questionLimit, totalQuestions)
}
