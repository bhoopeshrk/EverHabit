package dev.everhabit.domain.usecase

import dev.everhabit.domain.model.Habit
import dev.everhabit.domain.model.HabitId
import dev.everhabit.domain.port.HabitRepository
import dev.everhabit.domain.port.TimeProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

/** Archived habits, for restore management surfaces. */
class ObserveArchivedHabits(
    private val habitRepository: HabitRepository,
) {
    operator fun invoke(): Flow<List<Habit>> = habitRepository.observeArchivedHabits()
}

/**
 * Archives a habit (EH-042): hidden from active lists and dashboard queries, while schedule and
 * check-in history rows are preserved untouched. Idempotent.
 */
class ArchiveHabit(
    private val habitRepository: HabitRepository,
    private val timeProvider: TimeProvider,
) {
    suspend operator fun invoke(habitId: HabitId): Result<Unit> {
        val existing = habitRepository.observeHabit(habitId).first()
            ?: return Result.failure(HabitUpdateException("habit not found: ${habitId.value}"))
        if (existing.archived) return Result.success(Unit)
        return runCatching {
            habitRepository.update(
                existing.copy(archived = true, updatedAt = timeProvider.now()),
            )
        }
    }
}

/** Restores an archived habit to active lists. Idempotent. */
class RestoreHabit(
    private val habitRepository: HabitRepository,
    private val timeProvider: TimeProvider,
) {
    suspend operator fun invoke(habitId: HabitId): Result<Unit> {
        val existing = habitRepository.observeHabit(habitId).first()
            ?: return Result.failure(HabitUpdateException("habit not found: ${habitId.value}"))
        if (!existing.archived) return Result.success(Unit)
        return runCatching {
            habitRepository.update(
                existing.copy(archived = false, updatedAt = timeProvider.now()),
            )
        }
    }
}
