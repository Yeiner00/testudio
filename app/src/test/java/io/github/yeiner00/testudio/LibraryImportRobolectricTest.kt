package io.github.yeiner00.testudio

import android.content.Context
import android.os.Looper
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.yeiner00.testudio.data.local.TestudioDatabase
import io.github.yeiner00.testudio.data.repository.GroupLayoutStore
import io.github.yeiner00.testudio.data.repository.QuizRepository
import io.github.yeiner00.testudio.domain.JsonDeckImporter
import io.github.yeiner00.testudio.ui.screens.JsonFileContent
import io.github.yeiner00.testudio.ui.screens.JsonFileError
import io.github.yeiner00.testudio.ui.screens.LibraryViewModel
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

    private lateinit var database: TestudioDatabase
    private lateinit var repository: QuizRepository
    private lateinit var viewModel: LibraryViewModel
    private lateinit var collectJob: Job

    @Before
    fun setUp() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, TestudioDatabase::class.java)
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

        viewModel = LibraryViewModel(repository, context.resources)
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
    fun decksCanBeGrouped() {
        viewModel.importJsonFiles(
            files = listOf(
                JsonFileContent("a.json", deckJson("Mazo A")),
                JsonFileContent("b.json", deckJson("Mazo B")),
                JsonFileContent("c.json", deckJson("Mazo C"))
            )
        )
        waitUntil { viewModel.uiState.value.decks.size == 3 }
        val byTitle = viewModel.uiState.value.decks.associateBy { it.title }
        assertTrue(viewModel.uiState.value.groups.isEmpty())

        viewModel.setDeckGroup(byTitle.getValue("Mazo A").id, "  Redes ")
        viewModel.setDeckGroup(byTitle.getValue("Mazo B").id, "Redes")
        // The group appears as soon as the first deck moves; wait for both updates to land.
        waitUntil {
            viewModel.uiState.value.groups == listOf("Redes") &&
                viewModel.uiState.value.decks.count { it.groupName == "Redes" } == 2
        }
        assertTrue(viewModel.uiState.value.hasUngroupedDecks)

        assertEquals(
            setOf("Mazo A", "Mazo B"),
            viewModel.uiState.value.decks.filter { it.groupName == "Redes" }.map { it.title }.toSet()
        )

        // Moving the last decks out of "Redes" removes the group.
        viewModel.setDeckGroup(byTitle.getValue("Mazo A").id, "")
        viewModel.setDeckGroup(byTitle.getValue("Mazo B").id, "")
        waitUntil { viewModel.uiState.value.groups.isEmpty() && viewModel.uiState.value.decks.size == 3 }

        // Export keeps the group so it survives a re-import.
        viewModel.setDeckGroup(byTitle.getValue("Mazo C").id, "Seguridad")
        waitUntil { viewModel.uiState.value.groups == listOf("Seguridad") }
        val exported = runBlocking { repository.exportDeckToJson(byTitle.getValue("Mazo C").id).getOrThrow() }
        assertEquals("Seguridad", JsonDeckImporter.parseDeck(exported.jsonContent).getOrThrow().group)
    }

    @Test
    fun groupsCanBeRenamedAndDeletedWithoutLosingDecks() {
        viewModel.importJsonFiles(
            files = listOf(
                JsonFileContent("a.json", deckJson("Mazo A")),
                JsonFileContent("b.json", deckJson("Mazo B"))
            )
        )
        waitUntil { viewModel.uiState.value.decks.size == 2 }
        val ids = viewModel.uiState.value.decks.map { it.id }
        ids.forEach { viewModel.setDeckGroup(it, "Redez") }
        waitUntil { viewModel.uiState.value.decks.all { it.groupName == "Redez" } }

        // Renaming a collapsed group keeps it collapsed.
        viewModel.toggleGroupCollapsed("Redez")
        viewModel.renameGroup("Redez", " Redes ")
        waitUntil { viewModel.uiState.value.groups == listOf("Redes") }
        assertEquals(setOf("Redes"), viewModel.uiState.value.collapsedGroups)
        assertEquals(2, viewModel.uiState.value.decks.size)

        // Deleting the group keeps every deck, now without a group.
        viewModel.renameGroup("Redes", "")
        waitUntil { viewModel.uiState.value.groups.isEmpty() }
        assertEquals(2, viewModel.uiState.value.allDecks.size)
        assertTrue(viewModel.uiState.value.allDecks.all { it.groupName.isEmpty() })
    }

    @Test
    fun groupsCanBeReorderedAndCollapsed() {
        viewModel.importJsonFiles(
            files = listOf(
                JsonFileContent("a.json", deckJson("Mazo A")),
                JsonFileContent("b.json", deckJson("Mazo B")),
                JsonFileContent("c.json", deckJson("Mazo C"))
            )
        )
        waitUntil { viewModel.uiState.value.decks.size == 3 }
        val byTitle = viewModel.uiState.value.decks.associateBy { it.title }
        viewModel.setDeckGroup(byTitle.getValue("Mazo A").id, "Redes")
        viewModel.setDeckGroup(byTitle.getValue("Mazo B").id, "Seguridad")
        viewModel.setDeckGroup(byTitle.getValue("Mazo C").id, "Bases")
        // Groups the user hasn't placed yet are sorted alphabetically.
        waitUntil { viewModel.uiState.value.groups == listOf("Bases", "Redes", "Seguridad") }

        viewModel.moveGroup("Seguridad", -1)
        waitUntil { viewModel.uiState.value.groups == listOf("Bases", "Seguridad", "Redes") }
        viewModel.moveGroup("Bases", 1)
        waitUntil { viewModel.uiState.value.groups == listOf("Seguridad", "Bases", "Redes") }
        // Moving past either end does nothing.
        viewModel.moveGroup("Seguridad", -1)
        viewModel.moveGroup("Redes", 1)
        assertEquals(listOf("Seguridad", "Bases", "Redes"), viewModel.uiState.value.groups)

        viewModel.toggleGroupCollapsed("Bases")
        viewModel.toggleGroupCollapsed(GroupLayoutStore.UNGROUPED_KEY)
        waitUntil { viewModel.uiState.value.collapsedGroups == setOf("Bases", GroupLayoutStore.UNGROUPED_KEY) }
        viewModel.toggleGroupCollapsed("Bases")
        waitUntil { viewModel.uiState.value.collapsedGroups == setOf(GroupLayoutStore.UNGROUPED_KEY) }
        // Collapsing only hides decks on screen; they are all still listed.
        assertEquals(3, viewModel.uiState.value.decks.size)
    }

    @Test
    fun groupLayoutSurvivesARestart() {
        val prefs = ApplicationProvider.getApplicationContext<Context>()
            .getSharedPreferences("group_layout_test", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        GroupLayoutStore(prefs).apply {
            setOrder(listOf("Seguridad", "Redes"))
            toggleCollapsed("Redes")
            toggleCollapsed(GroupLayoutStore.UNGROUPED_KEY)
        }
        val reloaded = GroupLayoutStore(prefs)
        assertEquals(listOf("Seguridad", "Redes"), reloaded.order.value)
        assertEquals(setOf("Redes", GroupLayoutStore.UNGROUPED_KEY), reloaded.collapsed.value)
        assertEquals(
            listOf("Seguridad", "Redes", "Bases"),
            GroupLayoutStore.applyOrder(listOf("Bases", "Redes", "Seguridad"), reloaded.order.value)
        )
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

    @Test
    fun tappingImportTwiceAddsTheDeckOnce() {
        var finished = 0
        viewModel.importJson(JsonDeckImporter.SAMPLE_TEMPLATE_JSON) { finished++ }
        viewModel.importJson(JsonDeckImporter.SAMPLE_TEMPLATE_JSON) { finished++ }
        waitUntil { finished > 0 }
        Thread.sleep(200)
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(1, runBlocking { repository.observeDecksWithStats().first() }.size)
    }
}
