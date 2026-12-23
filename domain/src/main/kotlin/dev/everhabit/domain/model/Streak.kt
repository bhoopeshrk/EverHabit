package dev.everhabit.domain.model

import java.time.LocalDate

/** A scheduled opportunity for one habit on one local date. */
data class ScheduledOccurrence(
    val habitId: HabitId,
    val scheduleId: ScheduleId,
    val date: LocalDate,
)

enum class SkippedOccurrenceBehavior {
    CONSUMES_TOLERANCE,
    DOES_NOT_CONSUME_TOLERANCE,
    BREAKS_STREAK,
}

/** Validated boundaries for the global missed-occurrence tolerance preference. */
object StreakTolerance {
    const val MIN = 0
    const val MAX = 5
    const val DEFAULT = 1

    fun isValid(value: Int): Boolean = value in MIN..MAX
}

data class StreakPolicy(
    val toleratedMissedOccurrences: Int,
    val skippedOccurrenceBehavior: SkippedOccurrenceBehavior =
        SkippedOccurrenceBehavior.DOES_NOT_CONSUME_TOLERANCE,
) {
    init {
        require(StreakTolerance.isValid(toleratedMissedOccurrences)) {
            "toleratedMissedOccurrences must be between ${StreakTolerance.MIN} and ${StreakTolerance.MAX}"
        }
    }
}

data class StreakResult(
    val currentStreak: Int,
    val longestStreak: Int,
    val toleratedMissesRemaining: Int,
    val lastCompletedDate: LocalDate?,
    val isCurrentlyActive: Boolean,
)

data class CompletionRate(
    val completed: Int,
    val missed: Int,
    val skipped: Int,
    /** `completed / (completed + missed)`, or null when the denominator is 0. */
    val rate: Double?,
)

/** Shared read model so every screen shows the same streak and completion numbers. */
data class HabitProgress(
    val streak: StreakResult,
    val completionRate: CompletionRate,
    val policy: StreakPolicy,
)
