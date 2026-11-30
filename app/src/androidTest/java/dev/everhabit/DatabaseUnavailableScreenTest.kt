package dev.everhabit

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.everhabit.data.db.EverHabitDatabase
import dev.everhabit.data.security.DatabaseKeyManager
import dev.everhabit.data.security.EncryptedDatabaseProvider
import java.io.File
import java.security.KeyStore
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * A10: losing the AndroidKeyStore wrapping key must surface an explicit unavailable screen,
 * never an empty dashboard and never a silently recreated database.
 *
 * The envelope and Keystore key are created through a throwaway [EncryptedDatabaseProvider] so the
 * Hilt singleton is still uninitialised when the activity starts. The Keystore alias is then
 * deleted, which is the process-level failure this test models.
 */
@RunWith(AndroidJUnit4::class)
class DatabaseUnavailableScreenTest {

    @get:Rule
    val compose = createEmptyComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val databaseFile: File
        get() = context.getDatabasePath(EverHabitDatabase.NAME)
    private val envelopeFile: File
        get() = DatabaseKeyManager.envelopeFile(context.filesDir)

    @After
    fun tearDown() {
        databaseFile.delete()
        envelopeFile.delete()
    }

    @Test
    fun deletingKeystoreKeyShowsUnavailableSurface() {
        resetStorage()

        val provider = EncryptedDatabaseProvider(context)
        assertTrue(provider.state() is EncryptedDatabaseProvider.State.Available)
        // The key check runs before SQLCipher opens the file, so any existing file is enough to
        // represent an installation that already holds user data.
        databaseFile.writeBytes(byteArrayOf(1, 2, 3))

        deleteKeystoreKey()

        ActivityScenario.launch(MainActivity::class.java).use {
            compose.waitUntil(timeoutMillis = 15_000) {
                compose.onAllNodesWithText("Your habits can't be opened on this device")
                    .fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithText("Your habits can't be opened on this device").assertIsDisplayed()
            compose.onNodeWithText("The device key that protects your database is missing.")
                .assertIsDisplayed()
            compose.onNodeWithText("reason: keystore_key_missing").assertIsDisplayed()
        }
    }

    private fun resetStorage() {
        databaseFile.delete()
        envelopeFile.delete()
        deleteKeystoreKey()
    }

    private fun deleteKeystoreKey() {
        KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
            .takeIf { it.containsAlias(DatabaseKeyManager.KEY_ALIAS) }
            ?.deleteEntry(DatabaseKeyManager.KEY_ALIAS)
    }
}
