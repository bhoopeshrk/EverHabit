package dev.everhabit.domain.usecase

import dev.everhabit.domain.model.HabitId
import dev.everhabit.domain.model.HabitSchedule
import dev.everhabit.domain.model.Recurrence
import dev.everhabit.domain.model.ScheduleId
import dev.everhabit.domain.port.HabitRepository
import dev.everhabit.domain.port.IdProvider
import dev.everhabit.domain.port.ScheduleRepository
import dev.everhabit.domain.port.TimeProvider
import dev.everhabit.domain.port.TransactionRunner
import dev.everhabit.domain.validation.HabitName
import java.time.LocalDate
import kotlinx.coroutines.flow.first

/** Raised when a habit edit cannot be applied (missing habit or invalid schedule change). */
class HabitUpdateException(message: String) : IllegalArgumentException(message)

/**
 * Edits habit fields and, when [recurrence] differs from the latest schedule version, appends a
 * new schedule version effective from [effectiveFrom] (EH-041, EH-052).
 *
 * Rules:
 * - Tracking type and archived state are preserved; historical check-ins are never touched.
 * - The latest schedule version is closed at [effectiveFrom] (exclusive) and the new version
 *   starts there, so intervals do not overlap and past dates keep their original schedule.
 * - [effectiveFrom] must be strictly after the latest version's start; rewriting the current
 *   version's start is rejected.
 * - All writes run in one transaction.
 */
class UpdateHabit(
    private val habitRepository: HabitRepository,
    private val scheduleRepository: ScheduleRepository,
    private val transactionRunner: TransactionRunner,
    private val idProvider: IdProvider,
    private val timeProvider: TimeProvider,
) {

    suspend operator fun invoke(
        habitId: HabitId,
        name: String,
        description: String?,
        recurrence: Recurrence?,
        effectiveFrom: LocalDate,
    ): Result<HabitId> {
        val validated = HabitName.validate(name)
        if (validated is HabitName.Result.Invalid) {
            return Result.failure(HabitValidationException(validated.issue))
        }
        val cleanName = (validated as HabitName.Result.Valid).value
        val cleanDescription = description?.trim()?.takeIf { it.isNotEmpty() }

        val existing = habitRepository.observeHabit(habitId).first()
            ?: return Result.failure(HabitUpdateException("habit not found: ${habitId.value}"))

        val schedules = scheduleRepository.observeSchedulesForHabit(habitId).first()
        val latest = schedules.maxByOrNull { it.effectiveFrom }

        val scheduleChange = recurrence?.takeIf { it != latest?.recurrence }
        if (scheduleChange != null && latest != null && !effectiveFrom.isAfter(latest.effectiveFrom)) {
            return Result.failure(
                HabitUpdateException(
                    "schedule change must take effect after ${latest.effectiveFrom}",
                ),
            )
        }

        val now = timeProvider.now()
        return runCatching {
            transactionRunner.inTransaction {
                habitRepository.update(
                    existing.copy(
                        name = cleanName,
                        description = cleanDescription,
                        updatedAt = now,
                    ),
                )
                if (scheduleChange != null) {
                    if (latest != null) {
                        scheduleRepository.closeVersion(latest.id, effectiveFrom)
                    }
                    scheduleRepository.insert(
                        HabitSchedule(
                            id = ScheduleId(idProvider.newId()),
                            habitId = habitId,
                            recurrence = scheduleChange,
                            effectiveFrom = effectiveFrom,
                            effectiveUntilExclusive = null,
                        ),
                    )
                }
            }
            habitId
        }
    }
}
