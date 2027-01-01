package io.github.yeiner00.testudio.ui

import android.content.res.Resources
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import io.github.yeiner00.testudio.data.repository.QuizRepository
import io.github.yeiner00.testudio.ui.screens.DeckDetailsViewModel
import io.github.yeiner00.testudio.ui.screens.DeckPrepViewModel
import io.github.yeiner00.testudio.ui.screens.FlaggedQuestionsViewModel
import io.github.yeiner00.testudio.ui.screens.LibraryViewModel
import io.github.yeiner00.testudio.ui.screens.QuizSessionViewModel

class TestudioViewModelFactory(
    private val repository: QuizRepository,
    private val resources: Resources,
    private val deckId: Long = -1L,
    private val questionIds: List<Long> = emptyList()
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(LibraryViewModel::class.java) ->
                LibraryViewModel(repository, resources) as T
            modelClass.isAssignableFrom(DeckPrepViewModel::class.java) ->
                DeckPrepViewModel(deckId, repository) as T
            modelClass.isAssignableFrom(DeckDetailsViewModel::class.java) ->
                DeckDetailsViewModel(deckId, repository) as T
            modelClass.isAssignableFrom(FlaggedQuestionsViewModel::class.java) ->
                FlaggedQuestionsViewModel(deckId, repository) as T
            modelClass.isAssignableFrom(QuizSessionViewModel::class.java) ->
                QuizSessionViewModel(deckId, questionIds, repository) as T
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
