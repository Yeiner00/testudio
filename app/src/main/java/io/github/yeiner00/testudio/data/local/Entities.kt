package io.github.yeiner00.testudio.data.local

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
    val questionLimit: Int = 10,
    /** Optional folder-like group shown in the library (e.g. "Redes"). Blank = no group. */
    val groupName: String = "",
    /** Unit introductions from the deck file, as a JSON array of { name, intro }. Blank = none. */
    val unitIntrosJson: String = ""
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
    val lastWrongAt: Long? = null,
    /**
     * Course unit the question belongs to (e.g. "Modelo OSI"). Blank = no unit. Units are
     * taught in the order they first appear in the deck file, which is the question id order.
     */
    val unit: String = "",
    /** Difficulty step inside its unit: 1 concept, 2 relation, 3 application. */
    val level: Int = 1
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
    val flaggedQuestions: Int = 0,
    val lastCompletedAt: Long? = null,
    val groupName: String = ""
) {
    val effectiveQuestionLimit: Int
        get() = if (activeQuestions > 0) minOf(questionLimit, activeQuestions) else minOf(questionLimit, totalQuestions)
}
