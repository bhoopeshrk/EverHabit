package dev.everhabit.data.security

import android.content.Context
import androidx.room.Room
import dev.everhabit.data.db.EverHabitDatabase
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Singleton
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory

/** Thrown when code requests the database while the key envelope cannot be opened. */
class DatabaseUnavailableException(reason: String) :
    IllegalStateException("encrypted database unavailable: $reason")

/**
 * Owns the single encrypted database instance.
 *
 * The decision to open happens exactly once per process. If the Keystore key or the envelope is
 * unusable, the app is told to show an explicit failure surface; it never falls back to a new key,
 * a deleted file, or an empty database.
 */
@Singleton
class EncryptedDatabaseProvider(
    @ApplicationContext private val context: Context,
) {

    sealed interface State {
        class Available(val database: EverHabitDatabase) : State
        data class Unavailable(val reason: PassphraseResult.Reason, val detail: String?) : State
    }

    @Volatile
    private var cached: State? = null

    fun state(): State {
        cached?.let { return it }
        return synchronized(this) {
            cached ?: open().also { cached = it }
        }
    }

    fun requireDatabase(): EverHabitDatabase = when (val state = state()) {
        is State.Available -> state.database
        is State.Unavailable -> throw DatabaseUnavailableException(
            "${state.reason}${state.detail?.let { ": $it" } ?: ""}",
        )
    }

    private fun open(): State {
        val keyManager = DatabaseKeyManager(
            envelopeFile = DatabaseKeyManager.envelopeFile(context.filesDir),
            databaseFile = databaseFile(),
        )
        return when (val result = keyManager.obtainPassphrase()) {
            is PassphraseResult.Available -> {
                val database = build(result.passphrase)
                // The passphrase cannot be wiped while SQLCipher keeps it for connection reuse.
                // This is a known residual risk recorded by the encryption spike.
                State.Available(database)
            }

            is PassphraseResult.Unavailable -> State.Unavailable(result.reason, result.detail)
        }
    }

    private fun build(passphrase: ByteArray): EverHabitDatabase {
        System.loadLibrary("sqlcipher")
        return Room.databaseBuilder(context, EverHabitDatabase::class.java, databaseFile().absolutePath)
            .openHelperFactory(SupportOpenHelperFactory(passphrase))
            .build()
    }

    private fun databaseFile(): File = context.getDatabasePath(EverHabitDatabase.NAME)
}
