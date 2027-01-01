package io.github.yeiner00.testudio.domain

import androidx.compose.runtime.Immutable
import io.github.yeiner00.testudio.data.local.QuestionEntity
import io.github.yeiner00.testudio.data.model.needsReinforcement

@Immutable
data class LevelProgress(
    val level: Int,
    val total: Int,
    val learned: Int
)

/**
 * Progress of one course unit. A question is "learned" when it has been answered and its last
 * answer was right; "to reinforce" when it was answered and still needs another success.
 */
@Immutable
data class UnitProgress(
    /** 1-based position in the course. */
    val position: Int,
    /** Unit name; blank for questions without a unit in a deck that has units. */
    val name: String,
    val intro: String,
    val total: Int,
    val seen: Int,
    val learned: Int,
    val toReinforce: Int,
    val levels: List<LevelProgress>
) {
    val isStarted: Boolean get() = seen > 0
    val isFullySeen: Boolean get() = seen >= total
}

@Immutable
data class CourseMapState(
    val units: List<UnitProgress> = emptyList(),
    /** Position of the unit new questions come from next; null once the whole course was seen. */
    val currentPosition: Int? = null
) {
    val isEmpty: Boolean get() = units.isEmpty()
    val hasIntros: Boolean get() = units.any { it.intro.isNotBlank() }
}

object CourseMap {

    /**
     * Builds the course map of a deck from its included questions. Units keep the order in
     * which they first appear (question id order), the same order the session builder teaches
     * them in. A deck without unit names has no map.
     */
    fun build(questions: List<QuestionEntity>, units: List<DeckUnit>): CourseMapState {
        val included = questions.filter { it.isIncluded }
        if (included.none { it.unit.isNotBlank() }) return CourseMapState()
        val introByName = units.associate { it.name.trim() to it.intro }

        val byUnit = LinkedHashMap<String, MutableList<QuestionEntity>>()
        included.sortedBy { it.id }.forEach { q -> byUnit.getOrPut(q.unit.trim()) { mutableListOf() } += q }

        val progress = byUnit.entries.mapIndexed { index, (name, unitQuestions) ->
            val learned = unitQuestions.count { it.isLearned() }
            UnitProgress(
                position = index + 1,
                name = name,
                intro = introByName[name].orEmpty(),
                total = unitQuestions.size,
                seen = unitQuestions.count { it.totalAttempts > 0 },
                learned = learned,
                toReinforce = unitQuestions.count {
                    it.totalAttempts > 0 && needsReinforcement(it.lastResultCorrect, it.lapses, it.repetitions)
                },
                levels = unitQuestions.groupBy { it.level }.toSortedMap().map { (level, atLevel) ->
                    LevelProgress(level = level, total = atLevel.size, learned = atLevel.count { it.isLearned() })
                }
            )
        }
        return CourseMapState(
            units = progress,
            currentPosition = progress.firstOrNull { !it.isFullySeen }?.position
        )
    }

    private fun QuestionEntity.isLearned(): Boolean =
        totalAttempts > 0 && !needsReinforcement(lastResultCorrect, lapses, repetitions)
}
