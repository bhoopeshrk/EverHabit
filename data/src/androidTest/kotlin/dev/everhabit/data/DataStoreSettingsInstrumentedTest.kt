package dev.everhabit.data

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.everhabit.data.repository.DataStoreSettingsRepository
import dev.everhabit.domain.model.SkippedOccurrenceBehavior
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DataStoreSettingsInstrumentedTest {

    @Test
    fun defaultToleranceIsOneAndUpdatesPersistAcrossInstances() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val file = File(context.cacheDir, "settings-${System.nanoTime()}.preferences_pb")
        val firstScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        try {
            val repository = DataStoreSettingsRepository(
                PreferenceDataStoreFactory.create(scope = firstScope) { file },
            )

            val initial = repository.observeStreakPolicy().first()
            assertEquals(1, initial.toleratedMissedOccurrences)
            assertEquals(
                SkippedOccurrenceBehavior.DOES_NOT_CONSUME_TOLERANCE,
                initial.skippedOccurrenceBehavior,
            )

            repository.setToleratedMissedOccurrences(4)
            assertEquals(4, repository.observeStreakPolicy().first().toleratedMissedOccurrences)
            firstScope.cancel()
            // Ensure the first DataStore releases the file before reopening it.
            firstScope.coroutineContext[kotlinx.coroutines.Job]?.join()

            val secondScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
            try {
                val reopened = DataStoreSettingsRepository(
                    PreferenceDataStoreFactory.create(scope = secondScope) { file },
                )
                assertEquals(
                    4,
                    reopened.observeStreakPolicy().first().toleratedMissedOccurrences,
                )
            } finally {
                secondScope.cancel()
            }
        } finally {
            file.delete()
        }
    }

    @Test
    fun corruptedOutOfRangeToleranceFallsBackToDefault() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val file = File(context.cacheDir, "settings-corrupt-${System.nanoTime()}.preferences_pb")
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        try {
            val store = PreferenceDataStoreFactory.create(scope = scope) { file }
            store.edit { preferences ->
                preferences[DataStoreSettingsRepository.TOLERANCE_KEY] = 99
            }
            val repository = DataStoreSettingsRepository(store)
            assertEquals(1, repository.observeStreakPolicy().first().toleratedMissedOccurrences)
        } finally {
            scope.cancel()
            file.delete()
        }
    }
}
