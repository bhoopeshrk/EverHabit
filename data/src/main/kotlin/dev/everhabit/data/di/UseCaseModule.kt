package dev.everhabit.data.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dev.everhabit.domain.engine.DefaultScheduleEngine
import dev.everhabit.domain.engine.DefaultStreakEngine
import dev.everhabit.domain.engine.ScheduleEngine
import dev.everhabit.domain.engine.StreakEngine
import dev.everhabit.domain.port.CheckInRepository
import dev.everhabit.domain.port.HabitRepository
import dev.everhabit.domain.port.IdProvider
import dev.everhabit.domain.port.ScheduleRepository
import dev.everhabit.domain.port.SettingsRepository
import dev.everhabit.domain.port.TimeProvider
import dev.everhabit.domain.port.TransactionRunner
import dev.everhabit.domain.usecase.ArchiveHabit
import dev.everhabit.domain.usecase.CompleteHabit
import dev.everhabit.domain.usecase.CreateBinaryHabit
import dev.everhabit.domain.usecase.EditHistoricalCheckIn
import dev.everhabit.domain.usecase.ObserveArchivedHabits
import dev.everhabit.domain.usecase.ObserveHabitDetails
import dev.everhabit.domain.usecase.ObserveInsightsOverview
import dev.everhabit.domain.usecase.ObserveMonthOverview
import dev.everhabit.domain.usecase.ObserveHabitProgress
import dev.everhabit.domain.usecase.ObserveStreakPolicy
import dev.everhabit.domain.usecase.ObserveTodayHabits
import dev.everhabit.domain.usecase.RestoreHabit
import dev.everhabit.domain.usecase.SetStreakTolerance
import dev.everhabit.domain.usecase.SkipHabit
import dev.everhabit.domain.usecase.UndoCheckIn
import dev.everhabit.domain.usecase.UpdateHabit
import javax.inject.Singleton

/**
 * Use cases live in a framework-free :domain module, so Hilt wiring stays here in :data.
 * They are stateless; [Singleton] only avoids rebuilding one object per injection.
 */
@Module
@InstallIn(SingletonComponent::class)
object UseCaseModule {

    @Provides
    @Singleton
    fun createBinaryHabit(
        habitRepository: HabitRepository,
        scheduleRepository: ScheduleRepository,
        transactionRunner: TransactionRunner,
        idProvider: IdProvider,
        timeProvider: TimeProvider,
    ): CreateBinaryHabit = CreateBinaryHabit(
        habitRepository = habitRepository,
        scheduleRepository = scheduleRepository,
        transactionRunner = transactionRunner,
        idProvider = idProvider,
        timeProvider = timeProvider,
    )

    @Provides
    @Singleton
    fun updateHabit(
        habitRepository: HabitRepository,
        scheduleRepository: ScheduleRepository,
        transactionRunner: TransactionRunner,
        idProvider: IdProvider,
        timeProvider: TimeProvider,
    ): UpdateHabit = UpdateHabit(
        habitRepository = habitRepository,
        scheduleRepository = scheduleRepository,
        transactionRunner = transactionRunner,
        idProvider = idProvider,
        timeProvider = timeProvider,
    )

    @Provides
    @Singleton
    fun observeTodayHabits(
        habitRepository: HabitRepository,
        scheduleRepository: ScheduleRepository,
        checkInRepository: CheckInRepository,
    ): ObserveTodayHabits = ObserveTodayHabits(
        habitRepository = habitRepository,
        scheduleRepository = scheduleRepository,
        checkInRepository = checkInRepository,
    )

    @Provides
    @Singleton
    fun observeHabitDetails(
        habitRepository: HabitRepository,
        scheduleRepository: ScheduleRepository,
        checkInRepository: CheckInRepository,
    ): ObserveHabitDetails = ObserveHabitDetails(
        habitRepository = habitRepository,
        scheduleRepository = scheduleRepository,
        checkInRepository = checkInRepository,
    )

    @Provides
    @Singleton
    fun observeMonthOverview(
        habitRepository: HabitRepository,
        scheduleRepository: ScheduleRepository,
        checkInRepository: CheckInRepository,
        scheduleEngine: ScheduleEngine,
    ): ObserveMonthOverview = ObserveMonthOverview(
        habitRepository = habitRepository,
        scheduleRepository = scheduleRepository,
        checkInRepository = checkInRepository,
        scheduleEngine = scheduleEngine,
    )

    @Provides
    @Singleton
    fun editHistoricalCheckIn(
        habitRepository: HabitRepository,
        scheduleRepository: ScheduleRepository,
        checkInRepository: CheckInRepository,
        scheduleEngine: ScheduleEngine,
        timeProvider: TimeProvider,
    ): EditHistoricalCheckIn = EditHistoricalCheckIn(
        habitRepository = habitRepository,
        scheduleRepository = scheduleRepository,
        checkInRepository = checkInRepository,
        scheduleEngine = scheduleEngine,
        timeProvider = timeProvider,
    )

    @Provides
    @Singleton
    fun observeInsightsOverview(
        habitRepository: HabitRepository,
        scheduleRepository: ScheduleRepository,
        checkInRepository: CheckInRepository,
        settingsRepository: SettingsRepository,
        scheduleEngine: ScheduleEngine,
        streakEngine: StreakEngine,
    ): ObserveInsightsOverview = ObserveInsightsOverview(
        habitRepository = habitRepository,
        scheduleRepository = scheduleRepository,
        checkInRepository = checkInRepository,
        settingsRepository = settingsRepository,
        scheduleEngine = scheduleEngine,
        streakEngine = streakEngine,
    )

    @Provides
    @Singleton
    fun completeHabit(
        checkInRepository: CheckInRepository,
        timeProvider: TimeProvider,
    ): CompleteHabit = CompleteHabit(
        checkInRepository = checkInRepository,
        timeProvider = timeProvider,
    )

    @Provides
    @Singleton
    fun undoCheckIn(checkInRepository: CheckInRepository): UndoCheckIn =
        UndoCheckIn(checkInRepository)

    @Provides
    @Singleton
    fun skipHabit(
        checkInRepository: CheckInRepository,
        timeProvider: TimeProvider,
    ): SkipHabit = SkipHabit(
        checkInRepository = checkInRepository,
        timeProvider = timeProvider,
    )

    @Provides
    @Singleton
    fun scheduleEngine(): ScheduleEngine = DefaultScheduleEngine()

    @Provides
    @Singleton
    fun streakEngine(): StreakEngine = DefaultStreakEngine()

    @Provides
    @Singleton
    fun observeHabitProgress(
        scheduleRepository: ScheduleRepository,
        checkInRepository: CheckInRepository,
        settingsRepository: SettingsRepository,
        scheduleEngine: ScheduleEngine,
        streakEngine: StreakEngine,
    ): ObserveHabitProgress = ObserveHabitProgress(
        scheduleRepository = scheduleRepository,
        checkInRepository = checkInRepository,
        settingsRepository = settingsRepository,
        scheduleEngine = scheduleEngine,
        streakEngine = streakEngine,
    )

    @Provides
    @Singleton
    fun observeStreakPolicy(settingsRepository: SettingsRepository): ObserveStreakPolicy =
        ObserveStreakPolicy(settingsRepository)

    @Provides
    @Singleton
    fun setStreakTolerance(settingsRepository: SettingsRepository): SetStreakTolerance =
        SetStreakTolerance(settingsRepository)

    @Provides
    @Singleton
    fun observeArchivedHabits(habitRepository: HabitRepository): ObserveArchivedHabits =
        ObserveArchivedHabits(habitRepository)

    @Provides
    @Singleton
    fun archiveHabit(
        habitRepository: HabitRepository,
        timeProvider: TimeProvider,
    ): ArchiveHabit = ArchiveHabit(habitRepository, timeProvider)

    @Provides
    @Singleton
    fun restoreHabit(
        habitRepository: HabitRepository,
        timeProvider: TimeProvider,
    ): RestoreHabit = RestoreHabit(habitRepository, timeProvider)
}
