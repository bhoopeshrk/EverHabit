package dev.everhabit.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import dev.everhabit.domain.model.SkippedOccurrenceBehavior
import dev.everhabit.domain.model.StreakPolicy
import dev.everhabit.domain.model.StreakTolerance
import dev.everhabit.domain.port.SettingsRepository
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

/**
 * Global streak policy preference. Only the tolerance value is stored; the approved neutral skip
 * behavior is the application default unless a caller explicitly builds another policy in tests.
 */
class DataStoreSettingsRepository(
    private val dataStore: DataStore<Preferences>,
) : SettingsRepository {

    override fun observeStreakPolicy(): Flow<StreakPolicy> =
        dataStore.data
            .catch { error ->
                if (error is IOException) emit(emptyPreferences()) else throw error
            }
            .map { preferences ->
                val stored = preferences[TOLERANCE_KEY] ?: StreakTolerance.DEFAULT
                val tolerance = if (StreakTolerance.isValid(stored)) {
                    stored
                } else {
                    StreakTolerance.DEFAULT
                }
                StreakPolicy(
                    toleratedMissedOccurrences = tolerance,
                    skippedOccurrenceBehavior =
                        SkippedOccurrenceBehavior.DOES_NOT_CONSUME_TOLERANCE,
                )
            }

    override suspend fun setToleratedMissedOccurrences(value: Int) {
        dataStore.edit { preferences ->
            preferences[TOLERANCE_KEY] = value
        }
    }

    companion object {
        val TOLERANCE_KEY = intPreferencesKey("streak_tolerance")
    }
}
