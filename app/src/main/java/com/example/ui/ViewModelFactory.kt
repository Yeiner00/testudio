package com.example.ui

import android.content.res.Resources
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.data.repository.QuizRepository
import com.example.ui.screens.DeckDetailsViewModel
import com.example.ui.screens.DeckPrepViewModel
import com.example.ui.screens.FlaggedQuestionsViewModel
import com.example.ui.screens.LibraryViewModel
import com.example.ui.screens.QuizSessionViewModel

class NoctisViewModelFactory(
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
