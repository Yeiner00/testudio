package io.github.yeiner00.testudio.data.repository

import android.content.Context
import androidx.compose.runtime.Immutable
import io.github.yeiner00.testudio.data.local.DeckDao
import io.github.yeiner00.testudio.data.local.DeckEntity
import io.github.yeiner00.testudio.data.local.DeckWithStats
import io.github.yeiner00.testudio.data.local.QuestionDao
import io.github.yeiner00.testudio.data.local.QuestionEntity
import io.github.yeiner00.testudio.data.local.StudySessionDao
import io.github.yeiner00.testudio.data.local.StudySessionEntity
import io.github.yeiner00.testudio.data.model.DeckLaunchResult
import io.github.yeiner00.testudio.data.model.QuestionPayload
import io.github.yeiner00.testudio.data.model.QuestionType
import io.github.yeiner00.testudio.data.model.StudyQuestion
import io.github.yeiner00.testudio.domain.CourseMap
import io.github.yeiner00.testudio.domain.CourseMapState
import io.github.yeiner00.testudio.domain.JsonDeckImporter
import io.github.yeiner00.testudio.domain.SpacedRepetitionEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.roundToInt

@Immutable
data class DeckDetails(
    val deckTitle: String,
    val deckDescription: String,
    val attemptCount: Int,
    val averagePercent: Int?,
    val mostFailedQuestions: List<StudyQuestion>,
    val courseMap: CourseMapState = CourseMapState()
)

@Immutable
data class ExportedDeckFile(
    val deckId: Long,
    val fileName: String,
    val jsonContent: String
)

class QuizRepository(
    private val deckDao: DeckDao,
    private val questionDao: QuestionDao,
    private val studySessionDao: StudySessionDao,
    /** Group order and collapsed state for the library. */
    val groupLayout: GroupLayoutStore = GroupLayoutStore()
) {
    private val seedMutex = Mutex()
    private val _isSeeded = MutableStateFlow(false)
    val isSeeded: StateFlow<Boolean> = _isSeeded.asStateFlow()

    fun observeDecksWithStats(): Flow<List<DeckWithStats>> =
        deckDao.observeDecksWithStats()

    fun observeDeck(deckId: Long): Flow<DeckEntity?> =
        deckDao.observeDeck(deckId)

    fun observeQuestionsForDeck(deckId: Long): Flow<List<StudyQuestion>> =
        questionDao.observeQuestionsForDeck(deckId)
            .map { list -> list.map { it.toDomain() } }
            .flowOn(Dispatchers.Default)

    fun observeFlaggedQuestionsForDeck(deckId: Long): Flow<List<StudyQuestion>> =
        questionDao.observeFlaggedQuestionsForDeck(deckId)
            .map { list -> list.map { it.toDomain() } }
            .flowOn(Dispatchers.Default)

    fun observeDeckDetails(deckId: Long): Flow<DeckDetails> = combine(
        deckDao.observeDeck(deckId),
        questionDao.observeQuestionsForDeck(deckId),
        studySessionDao.observeSessionsForDeck(deckId)
    ) { deck, questionEntities, sessions ->
        // Only questions that can rank as "most failed" get their payload parsed.
        val domainQuestions = questionEntities
            .filter { it.totalAttempts >= SpacedRepetitionEngine.MIN_ATTEMPTS_FOR_RANKING && it.wrongCount > 0 }
            .map { it.toDomain() }
        val validSessions = sessions.filter { it.totalQuestions > 0 }
        val averagePercent = if (validSessions.isEmpty()) {
            null
        } else {
            val totalRatio = validSessions.sumOf { (it.correctCount * 100.0) / it.totalQuestions }
            (totalRatio / validSessions.size).roundToInt()
        }
        DeckDetails(
            deckTitle = deck?.title.orEmpty(),
            deckDescription = deck?.description.orEmpty(),
            attemptCount = validSessions.size,
            averagePercent = averagePercent,
            mostFailedQuestions = SpacedRepetitionEngine.rankMostFailedQuestions(domainQuestions),
            courseMap = CourseMap.build(
                questions = questionEntities,
                units = JsonDeckImporter.deserializeUnits(deck?.unitIntrosJson.orEmpty())
            )
        )
    }.flowOn(Dispatchers.Default)

    suspend fun ensurePreloadedDecksSeeded(context: Context) = seedMutex.withLock {
        if (_isSeeded.value) return@withLock
        val alreadySeeded = withContext(Dispatchers.IO) {
            val prefs = context.getSharedPreferences("testudio_prefs", Context.MODE_PRIVATE)
            prefs.getBoolean("preloaded_decks_seeded_v1", false)
        }
        if (alreadySeeded) {
            _isSeeded.value = true
            return@withLock
        }

        val now = System.currentTimeMillis()
        val parsedPairs = withContext(Dispatchers.Default) {
            listOf(
                JsonDeckImporter.parseDeck(JsonDeckImporter.SECOND_PRELOADED_DECK_JSON).getOrNull() to (now - 1_000L),
                JsonDeckImporter.parseDeck(JsonDeckImporter.SAMPLE_TEMPLATE_JSON).getOrNull() to now
            ).mapNotNull { (parsed, createdAt) ->
                parsed?.let { deckData ->
                    val deckEntity = DeckEntity(
                        title = deckData.title,
                        description = deckData.description,
                        createdAt = createdAt,
                        questionLimit = 10,
                        unitIntrosJson = JsonDeckImporter.serializeUnits(deckData.units)
                    )
                    deckEntity to { createdDeckId: Long ->
                        deckData.questions.map { q ->
                            QuestionEntity(
                                deckId = createdDeckId,
                                type = q.type.storageKey,
                                prompt = q.prompt,
                                payloadJson = q.payloadJson,
                                explanation = q.explanation,
                                nextReviewAt = createdAt,
                                unit = q.unit,
                                level = q.level
                            )
                        }
                    }
                }
            }
        }

        withContext(Dispatchers.IO) {
            if (parsedPairs.isNotEmpty()) {
                questionDao.insertMultipleDecksWithQuestions(deckDao, parsedPairs)
            }
            context.getSharedPreferences("testudio_prefs", Context.MODE_PRIVATE)
                .edit()
                .putBoolean("preloaded_decks_seeded_v1", true)
                .commit()
        }
        _isSeeded.value = true
    }

    suspend fun prepareDeckLaunch(
        deckId: Long,
        nowMillis: Long = System.currentTimeMillis()
    ): DeckLaunchResult {
        val (limit, allQuestions) = withContext(Dispatchers.IO) {
            val deck = deckDao.getDeckById(deckId)
            val questions = questionDao.getQuestionsForDeck(deckId)
            (deck?.questionLimit ?: 10) to questions
        }
        return withContext(Dispatchers.Default) {
            val activeQuestions = allQuestions.filter { it.isIncluded }
            if (activeQuestions.isEmpty()) {
                return@withContext DeckLaunchResult.NoActiveQuestions
            }
            val dueQuestions = activeQuestions.filter { it.nextReviewAt <= nowMillis }
            if (dueQuestions.isNotEmpty()) {
                val selected = SpacedRepetitionEngine.selectSmartQuestionsForQuiz(
                    candidates = activeQuestions,
                    limit = limit,
                    nowMillis = nowMillis
                )
                return@withContext DeckLaunchResult.Ready(selected.map { it.id })
            }
            val earliestNext = activeQuestions.minOf { it.nextReviewAt }
            val fallbackSelected = SpacedRepetitionEngine.selectSmartQuestionsForQuiz(
                candidates = activeQuestions,
                limit = limit,
                nowMillis = nowMillis
            )
            DeckLaunchResult.InCooldown(
                deckId = deckId,
                activeQuestionIds = fallbackSelected.map { it.id },
                nextAvailableInText = SpacedRepetitionEngine.formatCooldownRemaining(earliestNext, nowMillis)
            )
        }
    }

    suspend fun updateDeckQuestionLimit(deckId: Long, limit: Int) = withContext(Dispatchers.IO) {
        deckDao.updateQuestionLimit(deckId, limit.coerceAtLeast(1))
    }

    suspend fun getDeckTitle(deckId: Long): String = withContext(Dispatchers.IO) {
        if (deckId <= 0L) return@withContext ""
        deckDao.getDeckById(deckId)?.title.orEmpty()
    }

    /** Introduction text per unit name of a deck (only units that have one). */
    suspend fun getUnitIntros(deckId: Long): Map<String, String> = withContext(Dispatchers.IO) {
        if (deckId <= 0L) return@withContext emptyMap()
        val json = deckDao.getDeckById(deckId)?.unitIntrosJson.orEmpty()
        JsonDeckImporter.deserializeUnits(json).associate { it.name to it.intro }
    }

    /** Units of a deck with at least one answered question. */
    suspend fun getStartedUnits(deckId: Long): Set<String> = withContext(Dispatchers.IO) {
        if (deckId <= 0L) return@withContext emptySet()
        questionDao.getStartedUnits(deckId).map { it.trim() }.toSet()
    }

    suspend fun exportDeckToJson(deckId: Long): Result<ExportedDeckFile> = runCatching {
        val (deck, entities) = withContext(Dispatchers.IO) {
            val d = deckDao.getDeckById(deckId)
                ?: throw IllegalStateException("No se encontró el mazo.")
            val q = questionDao.getQuestionsForDeck(deckId)
            d to q
        }
        withContext(Dispatchers.Default) {
            val domainQuestions = entities.map { it.toDomain() }
            val json = JsonDeckImporter.exportDeckToJson(
                title = deck.title,
                description = deck.description,
                questions = domainQuestions,
                group = deck.groupName,
                units = JsonDeckImporter.deserializeUnits(deck.unitIntrosJson)
            )
            ExportedDeckFile(
                deckId = deckId,
                fileName = JsonDeckImporter.buildSuggestedFileName(deck.title),
                jsonContent = json
            )
        }
    }

    suspend fun importDeckFromJson(
        rawJson: String,
        nowMillis: Long = System.currentTimeMillis()
    ): Result<Pair<Long, Int>> = withContext(Dispatchers.Default) {
        val parsed = JsonDeckImporter.parseDeck(rawJson).getOrElse { return@withContext Result.failure(it) }
        val deck = DeckEntity(
            title = parsed.title,
            description = parsed.description,
            createdAt = nowMillis,
            questionLimit = 10,
            groupName = parsed.group,
            unitIntrosJson = JsonDeckImporter.serializeUnits(parsed.units)
        )
        val deckId = try {
            withContext(Dispatchers.IO) {
                questionDao.insertDeckWithQuestions(deckDao, deck) { createdDeckId ->
                    parsed.questions.map { q ->
                        QuestionEntity(
                            deckId = createdDeckId,
                            type = q.type.storageKey,
                            prompt = q.prompt,
                            payloadJson = q.payloadJson,
                            explanation = q.explanation,
                            nextReviewAt = nowMillis,
                            unit = q.unit,
                            level = q.level
                        )
                    }
                }
            }
        } catch (error: android.database.sqlite.SQLiteException) {
            return@withContext Result.failure(IllegalStateException(
                "No se pudo guardar el mazo. Revisa el espacio disponible y vuelve a intentarlo.", error
            ))
        }
        Result.success(deckId to parsed.questions.size)
    }

    /** Moves a deck into a group; a blank name removes it from any group. */
    suspend fun setDeckGroup(deckId: Long, groupName: String) = withContext(Dispatchers.IO) {
        deckDao.updateGroupName(deckId, normalizeGroupName(groupName))
    }

    /**
     * Renames a group (if the new name already exists the two groups merge). A blank name
     * deletes the group: its decks stay, without a group.
     */
    suspend fun renameGroup(oldName: String, newName: String) = withContext(Dispatchers.IO) {
        if (oldName.isBlank()) return@withContext
        val normalized = normalizeGroupName(newName)
        deckDao.renameGroup(oldName, normalized)
        groupLayout.rename(oldName, normalized)
    }

    private fun normalizeGroupName(name: String): String = name.trim().replace(Regex("\\s+"), " ")

    suspend fun deleteDeck(deckId: Long) = withContext(Dispatchers.IO) {
        deckDao.deleteDeckById(deckId)
    }

    suspend fun setQuestionIncluded(questionId: Long, included: Boolean) = withContext(Dispatchers.IO) {
        questionDao.setQuestionIncluded(questionId, included)
    }

    suspend fun setQuestionsIncluded(questionIds: List<Long>, included: Boolean) = withContext(Dispatchers.IO) {
        if (questionIds.isNotEmpty()) {
            questionDao.setIncludedInBatches(questionIds, included)
        }
    }

    suspend fun setQuestionFlagged(questionId: Long, flagged: Boolean) = withContext(Dispatchers.IO) {
        questionDao.setQuestionFlagged(questionId, flagged)
    }

    suspend fun getQuestionsByIds(ids: List<Long>): List<StudyQuestion> = withContext(Dispatchers.IO) {
        if (ids.isEmpty()) return@withContext emptyList()
        val byId = ids.chunked(900).flatMap { questionDao.getQuestionsByIds(it) }.associateBy { it.id }
        ids.mapNotNull { byId[it]?.toDomain() }
    }

    suspend fun recordAnswer(
        questionId: Long,
        isCorrect: Boolean,
        nowMillis: Long = System.currentTimeMillis()
    ) = withContext(Dispatchers.IO) {
        questionDao.recordReview(questionId) { existing ->
            SpacedRepetitionEngine.scheduleNext(existing, isCorrect, nowMillis)
        }
    }

    suspend fun resetDeckCooldowns(
        deckId: Long,
        nowMillis: Long = System.currentTimeMillis()
    ) = withContext(Dispatchers.IO) {
        questionDao.resetCooldownsForDeck(deckId, nowMillis)
    }

    suspend fun saveStudySession(
        deckId: Long,
        totalQuestions: Int,
        correctCount: Int,
        nowMillis: Long = System.currentTimeMillis()
    ) = withContext(Dispatchers.IO) {
        if (deckId <= 0L) return@withContext
        val deck = deckDao.getDeckById(deckId) ?: return@withContext
        studySessionDao.insertSession(
            StudySessionEntity(
                deckId = deckId,
                deckTitle = deck.title,
                totalQuestions = totalQuestions,
                correctCount = correctCount,
                completedAt = nowMillis
            )
        )
    }

    /**
     * Room re-emits the whole question list whenever any question changes (e.g. toggling a flag),
     * and parsing every payload JSON again each time is wasted work. A question's payload never
     * changes after import, so the parsed value is reused while its JSON is the same.
     */
    private val payloadCache = ConcurrentHashMap<Long, Pair<String, QuestionPayload>>()

    private fun parsePayloadCached(questionId: Long, type: QuestionType, payloadJson: String): QuestionPayload {
        payloadCache[questionId]?.let { (cachedJson, payload) ->
            if (cachedJson == payloadJson) return payload
        }
        return JsonDeckImporter.deserializePayload(type, payloadJson).also {
            payloadCache[questionId] = payloadJson to it
        }
    }

    private fun QuestionEntity.toDomain(): StudyQuestion {
        val qType = QuestionType.fromStorageKey(type)
        return StudyQuestion(
            id = id,
            deckId = deckId,
            type = qType,
            prompt = prompt,
            payload = parsePayloadCached(id, qType, payloadJson),
            explanation = JsonDeckImporter.cleanExplanation(explanation),
            nextReviewAt = nextReviewAt,
            intervalMinutes = intervalMinutes,
            easeFactor = easeFactor,
            repetitions = repetitions,
            lapses = lapses,
            lastReviewedAt = lastReviewedAt,
            lastResultCorrect = lastResultCorrect,
            isIncluded = isIncluded,
            isFlagged = isFlagged,
            totalAttempts = totalAttempts,
            wrongCount = wrongCount,
            lastWrongAt = lastWrongAt,
            unit = unit,
            level = level
        )
    }
}
