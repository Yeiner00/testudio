package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface DeckDao {
    @Query("SELECT COUNT(*) FROM decks")
    fun observeDecksCount(): Flow<Int>

    @Query(
        """
        SELECT 
            d.id,
            d.title,
            d.description,
            d.createdAt,
            d.questionLimit,
            COUNT(q.id) AS totalQuestions,
            SUM(CASE WHEN q.isIncluded = 1 THEN 1 ELSE 0 END) AS activeQuestions,
            SUM(CASE WHEN q.isIncluded = 1 AND q.nextReviewAt <= :nowMillis THEN 1 ELSE 0 END) AS dueQuestions,
            SUM(CASE WHEN q.repetitions >= 2 THEN 1 ELSE 0 END) AS masteredQuestions,
            SUM(CASE WHEN q.isFlagged = 1 THEN 1 ELSE 0 END) AS flaggedQuestions,
            (SELECT MAX(s.completedAt) FROM study_sessions s WHERE s.deckId = d.id) AS lastCompletedAt
        FROM decks d
        LEFT JOIN questions q ON d.id = q.deckId
        GROUP BY d.id
        ORDER BY d.createdAt DESC
        LIMIT :limit
        """
    )
    fun observeDecksWithStatsPaged(nowMillis: Long, limit: Int): Flow<List<DeckWithStats>>

    @Query(
        """
        SELECT 
            d.id,
            d.title,
            d.description,
            d.createdAt,
            d.questionLimit,
            COUNT(q.id) AS totalQuestions,
            SUM(CASE WHEN q.isIncluded = 1 THEN 1 ELSE 0 END) AS activeQuestions,
            SUM(CASE WHEN q.isIncluded = 1 AND q.nextReviewAt <= :nowMillis THEN 1 ELSE 0 END) AS dueQuestions,
            SUM(CASE WHEN q.repetitions >= 2 THEN 1 ELSE 0 END) AS masteredQuestions,
            SUM(CASE WHEN q.isFlagged = 1 THEN 1 ELSE 0 END) AS flaggedQuestions,
            (SELECT MAX(s.completedAt) FROM study_sessions s WHERE s.deckId = d.id) AS lastCompletedAt
        FROM decks d
        LEFT JOIN questions q ON d.id = q.deckId
        GROUP BY d.id
        ORDER BY d.createdAt DESC
        """
    )
    fun observeDecksWithStats(nowMillis: Long): Flow<List<DeckWithStats>>

    @Query("SELECT * FROM decks WHERE id = :deckId")
    fun observeDeck(deckId: Long): Flow<DeckEntity?>

    @Query("SELECT * FROM decks WHERE id = :deckId")
    suspend fun getDeckById(deckId: Long): DeckEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDeck(deck: DeckEntity): Long

    @Query("UPDATE decks SET questionLimit = :limit WHERE id = :deckId")
    suspend fun updateQuestionLimit(deckId: Long, limit: Int)

    @Query("DELETE FROM decks WHERE id = :deckId")
    suspend fun deleteDeckById(deckId: Long)
}

@Dao
interface QuestionDao {
    @Query("SELECT * FROM questions WHERE deckId = :deckId ORDER BY id ASC")
    fun observeQuestionsForDeck(deckId: Long): Flow<List<QuestionEntity>>

    @Query("SELECT * FROM questions WHERE deckId = :deckId ORDER BY id ASC")
    suspend fun getQuestionsForDeck(deckId: Long): List<QuestionEntity>

    @Query("SELECT * FROM questions WHERE id IN (:ids)")
    suspend fun getQuestionsByIds(ids: List<Long>): List<QuestionEntity>

    @Query("SELECT * FROM questions WHERE id = :questionId")
    suspend fun getQuestionById(questionId: Long): QuestionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuestions(questions: List<QuestionEntity>)

    @Update
    suspend fun updateQuestion(question: QuestionEntity)

    @Query("UPDATE questions SET isIncluded = :included WHERE id = :questionId")
    suspend fun setQuestionIncluded(questionId: Long, included: Boolean)

    @Query("UPDATE questions SET isIncluded = :included WHERE id IN (:questionIds)")
    suspend fun setQuestionsIncluded(questionIds: List<Long>, included: Boolean)

    @Query("UPDATE questions SET isFlagged = :flagged WHERE id = :questionId")
    suspend fun setQuestionFlagged(questionId: Long, flagged: Boolean)

    @Query("SELECT * FROM questions WHERE deckId = :deckId AND isFlagged = 1 ORDER BY id ASC")
    fun observeFlaggedQuestionsForDeck(deckId: Long): Flow<List<QuestionEntity>>

    @Query(
        """
        UPDATE questions 
        SET nextReviewAt = :nowMillis 
        WHERE deckId = :deckId
        """
    )
    suspend fun resetCooldownsForDeck(deckId: Long, nowMillis: Long)

    @Transaction
    suspend fun insertDeckWithQuestions(
        deckDao: DeckDao,
        deck: DeckEntity,
        questionsBuilder: (Long) -> List<QuestionEntity>
    ): Long {
        val deckId = deckDao.insertDeck(deck)
        insertQuestions(questionsBuilder(deckId))
        return deckId
    }

    @Transaction
    suspend fun insertMultipleDecksWithQuestions(
        deckDao: DeckDao,
        entries: List<Pair<DeckEntity, (Long) -> List<QuestionEntity>>>
    ) {
        for ((deck, questionsBuilder) in entries) {
            val deckId = deckDao.insertDeck(deck)
            insertQuestions(questionsBuilder(deckId))
        }
    }
}

@Dao
interface StudySessionDao {
    @Query("SELECT * FROM study_sessions WHERE deckId = :deckId ORDER BY completedAt DESC")
    fun observeSessionsForDeck(deckId: Long): Flow<List<StudySessionEntity>>

    @Insert
    suspend fun insertSession(session: StudySessionEntity)
}
