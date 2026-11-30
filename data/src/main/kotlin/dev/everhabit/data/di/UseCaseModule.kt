package dev.everhabit.data.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dev.everhabit.domain.port.CheckInRepository
import dev.everhabit.domain.port.HabitRepository
import dev.everhabit.domain.port.IdProvider
import dev.everhabit.domain.port.ScheduleRepository
import dev.everhabit.domain.port.TimeProvider
import dev.everhabit.domain.port.TransactionRunner
import dev.everhabit.domain.usecase.CompleteHabit
import dev.everhabit.domain.usecase.CreateBinaryHabit
import dev.everhabit.domain.usecase.ObserveHabitDetails
import dev.everhabit.domain.usecase.ObserveTodayHabits
import dev.everhabit.domain.usecase.UndoCheckIn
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
}
