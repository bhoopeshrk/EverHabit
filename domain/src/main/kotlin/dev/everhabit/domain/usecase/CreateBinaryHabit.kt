package dev.everhabit.domain.usecase

import dev.everhabit.domain.model.Habit
import dev.everhabit.domain.model.HabitId
import dev.everhabit.domain.model.HabitSchedule
import dev.everhabit.domain.model.Recurrence
import dev.everhabit.domain.model.ScheduleId
import dev.everhabit.domain.model.TrackingType
import dev.everhabit.domain.port.HabitRepository
import dev.everhabit.domain.port.IdProvider
import dev.everhabit.domain.port.ScheduleRepository
import dev.everhabit.domain.port.TimeProvider
import dev.everhabit.domain.port.TransactionRunner
import dev.everhabit.domain.validation.HabitName
import java.time.LocalDate

/** Raised when the requested habit cannot be created because its name is invalid. */
class HabitValidationException(val issue: HabitName.Issue) :
    IllegalArgumentException("invalid habit name: $issue")

/**
 * Creates a BINARY habit with [recurrence] (default [Recurrence.Daily]) starting on [startDate].
 *
 * The habit row and its first schedule version are written in one transaction so a partially
 * created habit can never appear on the dashboard.
 */
class CreateBinaryHabit(
    private val habitRepository: HabitRepository,
    private val scheduleRepository: ScheduleRepository,
    private val transactionRunner: TransactionRunner,
    private val idProvider: IdProvider,
    private val timeProvider: TimeProvider,
) {

    suspend operator fun invoke(
        name: String,
        startDate: LocalDate,
        recurrence: Recurrence = Recurrence.Daily,
    ): Result<HabitId> {
        val validated = HabitName.validate(name)
        if (validated is HabitName.Result.Invalid) {
            return Result.failure(HabitValidationException(validated.issue))
        }
        val cleanName = (validated as HabitName.Result.Valid).value
        val now = timeProvider.now()
        val habitId = HabitId(idProvider.newId())

        return runCatching {
            transactionRunner.inTransaction {
                habitRepository.insert(
                    Habit(
                        id = habitId,
                        name = cleanName,
                        trackingType = TrackingType.BINARY,
                        createdAt = now,
                        updatedAt = now,
                    ),
                )
                scheduleRepository.insert(
                    HabitSchedule(
                        id = ScheduleId(idProvider.newId()),
                        habitId = habitId,
                        recurrence = recurrence,
                        effectiveFrom = startDate,
                        effectiveUntilExclusive = null,
                    ),
                )
            }
            habitId
        }
    }
}
