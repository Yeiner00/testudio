package com.example

import android.app.Application
import com.example.data.local.NoctisDatabase
import com.example.data.repository.GroupLayoutStore
import com.example.data.repository.QuizRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Holds the app-wide singletons. The repository must outlive the Activity: ViewModels survive
 * configuration changes (e.g. rotation) and keep a reference to it, so creating a new one per
 * Activity left them observing a stale instance.
 */
class TestudioApplication : Application() {

    /** Scope for work that must not be cancelled when an Activity is destroyed. */
    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val repository: QuizRepository by lazy {
        val db = NoctisDatabase.getInstance(this)
        QuizRepository(
            deckDao = db.deckDao(),
            questionDao = db.questionDao(),
            studySessionDao = db.studySessionDao(),
            groupLayout = GroupLayoutStore(getSharedPreferences("testudio_prefs", MODE_PRIVATE))
        )
    }

    /** Seeds the sample decks once. Safe to call repeatedly (e.g. on every Activity creation). */
    fun ensureSeeded() {
        applicationScope.launch {
            repository.ensurePreloadedDecksSeeded(this@TestudioApplication)
        }
    }
}
