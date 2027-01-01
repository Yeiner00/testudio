package io.github.yeiner00.testudio

import com.example.MainActivity

import android.content.Context
import io.github.yeiner00.testudio.data.local.TestudioDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext

/**
 * Empties the app's shared database after a test that launched [MainActivity].
 *
 * Robolectric gives each test a fresh Application and fresh preferences, but the database is a
 * process-wide singleton that survives. Without this, the next test finds the old rows and,
 * since its "seeded" flag is new, adds the sample decks a second time.
 */
fun clearSharedDatabase(context: Context) = runBlocking {
    withContext(Dispatchers.IO) {
        TestudioDatabase.getInstance(context).clearAllTables()
    }
}
