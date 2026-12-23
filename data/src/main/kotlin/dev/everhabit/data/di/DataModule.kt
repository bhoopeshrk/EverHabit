package dev.everhabit.data.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dev.everhabit.data.db.EverHabitDatabase
import dev.everhabit.data.repository.DataStoreSettingsRepository
import dev.everhabit.data.repository.RoomCheckInRepository
import dev.everhabit.data.repository.RoomHabitRepository
import dev.everhabit.data.repository.RoomScheduleRepository
import dev.everhabit.data.repository.RoomTransactionRunner
import dev.everhabit.data.security.EncryptedDatabaseProvider
import dev.everhabit.domain.port.CheckInRepository
import dev.everhabit.domain.port.HabitRepository
import dev.everhabit.domain.port.IdProvider
import dev.everhabit.domain.port.ScheduleRepository
import dev.everhabit.domain.port.SettingsRepository
import dev.everhabit.domain.port.TimeProvider
import dev.everhabit.domain.port.TransactionRunner
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.util.UUID
import javax.inject.Singleton

class UuidIdProvider : IdProvider {
    override fun newId(): String = UUID.randomUUID().toString()
}

/** Device-local time. The timezone policy is still an open product decision. */
class SystemTimeProvider(private val clock: Clock = Clock.systemDefaultZone()) : TimeProvider {
    override fun now(): Instant = Instant.now(clock)
    override fun today(): LocalDate = LocalDate.now(clock)
}

@Module
@InstallIn(SingletonComponent::class)
object DataModule {

    @Provides
    @Singleton
    fun idProvider(): IdProvider = UuidIdProvider()

    @Provides
    @Singleton
    fun timeProvider(): TimeProvider = SystemTimeProvider()

    @Provides
    @Singleton
    fun encryptedDatabaseProvider(@ApplicationContext context: Context): EncryptedDatabaseProvider =
        EncryptedDatabaseProvider(context)

    @Provides
    @Singleton
    fun database(provider: EncryptedDatabaseProvider): EverHabitDatabase = provider.requireDatabase()

    @Provides
    @Singleton
    fun habitRepository(database: EverHabitDatabase): HabitRepository = RoomHabitRepository(database)

    @Provides
    @Singleton
    fun scheduleRepository(
        database: EverHabitDatabase,
        timeProvider: TimeProvider,
    ): ScheduleRepository = RoomScheduleRepository(database, timeProvider)

    @Provides
    @Singleton
    fun checkInRepository(
        database: EverHabitDatabase,
        idProvider: IdProvider,
    ): CheckInRepository = RoomCheckInRepository(database, idProvider)

    @Provides
    @Singleton
    fun transactionRunner(database: EverHabitDatabase): TransactionRunner =
        RoomTransactionRunner(database)

    @Provides
    @Singleton
    fun settingsDataStore(@ApplicationContext context: Context): DataStore<Preferences> =
        PreferenceDataStoreFactory.create(
            produceFile = { context.preferencesDataStoreFile("everhabit_settings") },
        )

    @Provides
    @Singleton
    fun settingsRepository(dataStore: DataStore<Preferences>): SettingsRepository =
        DataStoreSettingsRepository(dataStore)
}
