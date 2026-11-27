package com.example

import android.content.Context
import android.os.Looper
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.NoctisDatabase
import com.example.data.repository.QuizRepository
import com.example.domain.JsonDeckImporter
import com.example.ui.screens.JsonFileContent
import com.example.ui.screens.JsonFileError
import com.example.ui.screens.LibraryViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LibraryImportRobolectricTest {

    private lateinit var database: NoctisDatabase
    private lateinit var repository: QuizRepository
    private lateinit var viewModel: LibraryViewModel
    private lateinit var collectJob: Job

    @Before
    fun setUp() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, NoctisDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = QuizRepository(
            deckDao = database.deckDao(),
            questionDao = database.questionDao(),
            studySessionDao = database.studySessionDao()
        )
        // Mark the sample decks as already seeded so the library starts empty.
        context.getSharedPreferences("testudio_prefs", Context.MODE_PRIVATE)
            .edit()
            .putBoolean("preloaded_decks_seeded_v1", true)
            .commit()
        repository.ensurePreloadedDecksSeeded(context)

        viewModel = LibraryViewModel(repository)
        // uiState is shared WhileSubscribed, so keep a collector active like the screen does.
        collectJob = CoroutineScope(Dispatchers.Main).launch { viewModel.uiState.collect {} }
        waitUntil { !viewModel.uiState.value.isLoading }
    }

    @After
    fun tearDown() {
        collectJob.cancel()
        database.close()
    }

    private fun waitUntil(timeoutMs: Long = 5_000L, predicate: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idle()
            if (predicate()) return
            Thread.sleep(15)
        }
        shadowOf(Looper.getMainLooper()).idle()
        assertTrue("Condition timed out", predicate())
    }

    private fun deckJson(title: String): String =
        JsonDeckImporter.SAMPLE_TEMPLATE_JSON.replace("\"Biología Celular\"", "\"$title\"")

    private fun deckTitles(): List<String> = runBlocking {
        repository.observeDecksWithStats().first().map { it.title }
    }

    @Test
    fun importsEveryValidFileAndClosesTheSheet() {
        var closed = false

        viewModel.importJsonFiles(
            files = listOf(
                JsonFileContent("a.json", deckJson("Mazo A")),
                JsonFileContent("b.json", deckJson("Mazo B")),
                JsonFileContent("c.json", deckJson("Mazo C"))
            )
        ) { closed = true }

        waitUntil { closed }
        waitUntil { viewModel.uiState.value.snackbarMessage != null }
        assertEquals(setOf("Mazo A", "Mazo B", "Mazo C"), deckTitles().toSet())
        assertEquals("3 mazos importados (12 preguntas)", viewModel.uiState.value.snackbarMessage)
        assertNull(viewModel.uiState.value.importError)
    }

    @Test
    fun invalidFileDoesNotBlockTheOthersAndIsReported() {
        var closed = false

        viewModel.importJsonFiles(
            files = listOf(
                JsonFileContent("bueno.json", deckJson("Mazo Bueno")),
                JsonFileContent("roto.json", "{ esto no es json")
            ),
            readErrors = listOf(JsonFileError("perdido.json", "No se pudo abrir el archivo."))
        ) { closed = true }

        waitUntil { viewModel.uiState.value.importError != null }

        assertFalse(closed)
        assertEquals(listOf("Mazo Bueno"), deckTitles())
        val error = viewModel.uiState.value.importError
        assertNotNull(error)
        assertTrue(error!!.contains("Se importaron 1 de 3 archivos"))
        assertTrue(error.contains("roto.json"))
        assertTrue(error.contains("perdido.json"))
    }
}
