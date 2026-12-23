package dev.everhabit.domain.engine

import dev.everhabit.domain.model.CheckIn
import dev.everhabit.domain.model.CheckInStatus
import dev.everhabit.domain.model.CompletionRate
import dev.everhabit.domain.model.ScheduledOccurrence
import dev.everhabit.domain.model.SkippedOccurrenceBehavior
import dev.everhabit.domain.model.StreakPolicy
import dev.everhabit.domain.model.StreakResult
import java.time.LocalDate

interface StreakEngine {
    fun calculate(
        occurrences: List<ScheduledOccurrence>,
        checkIns: List<CheckIn>,
        policy: StreakPolicy,
        asOfDate: LocalDate,
    ): StreakResult
}

/**
 * Approved streak semantics (2026-12-23):
 * - Only scheduled occurrences at or before [StreakResult]'s evaluation date matter.
 * - A past occurrence with no row is missed; the evaluation date's unrecorded occurrence is pending.
 * - The streak breaks when consecutive misses `M > T`; a completion resets `M`.
 * - Under the default neutral skip policy a skip is invisible to both `M` and the streak count.
 */
class DefaultStreakEngine : StreakEngine {

    override fun calculate(
        occurrences: List<ScheduledOccurrence>,
        checkIns: List<CheckIn>,
        policy: StreakPolicy,
        asOfDate: LocalDate,
    ): StreakResult {
        val orderedOccurrences = occurrences
            .asSequence()
            .filter { !it.date.isAfter(asOfDate) }
            .distinctBy { it.habitId to it.date }
            .sortedBy { it.date }
            .toList()
        val checkInByOccurrence = checkIns.associateBy { it.habitId to it.occurrenceDate }

        var currentCompleted = 0
        var longestCompleted = 0
        var consecutiveMisses = 0
        var isActive = false
        var lastCompletedDate: LocalDate? = null

        fun breakStreak() {
            if (currentCompleted > longestCompleted) {
                longestCompleted = currentCompleted
            }
            currentCompleted = 0
            consecutiveMisses = 0
            isActive = false
        }

        for (occurrence in orderedOccurrences) {
            val status = checkInByOccurrence[occurrence.habitId to occurrence.date]?.status
            when (status) {
                CheckInStatus.COMPLETED -> {
                    currentCompleted += 1
                    consecutiveMisses = 0
                    isActive = true
                    lastCompletedDate = occurrence.date
                }

                CheckInStatus.SKIPPED -> when (policy.skippedOccurrenceBehavior) {
                    SkippedOccurrenceBehavior.DOES_NOT_CONSUME_TOLERANCE -> Unit
                    SkippedOccurrenceBehavior.CONSUMES_TOLERANCE -> {
                        consecutiveMisses += 1
                        if (consecutiveMisses > policy.toleratedMissedOccurrences) {
                            breakStreak()
                        }
                    }

                    SkippedOccurrenceBehavior.BREAKS_STREAK -> breakStreak()
                }

                null -> {
                    // Today's own unrecorded occurrence is pending, not missed.
                    if (occurrence.date == asOfDate) continue
                    consecutiveMisses += 1
                    if (consecutiveMisses > policy.toleratedMissedOccurrences) {
                        breakStreak()
                    }
                }
            }
        }

        if (currentCompleted > longestCompleted) {
            longestCompleted = currentCompleted
        }

        val remaining = if (isActive) {
            (policy.toleratedMissedOccurrences - consecutiveMisses).coerceAtLeast(0)
        } else {
            0
        }

        return StreakResult(
            currentStreak = if (isActive) currentCompleted else 0,
            longestStreak = longestCompleted,
            toleratedMissesRemaining = remaining,
            lastCompletedDate = lastCompletedDate,
            isCurrentlyActive = isActive,
        )
    }
}

object CompletionRateCalculator {

    fun calculate(
        occurrences: List<ScheduledOccurrence>,
        checkIns: List<CheckIn>,
        asOfDate: LocalDate,
    ): CompletionRate {
        val checkInByOccurrence = checkIns.associateBy { it.habitId to it.occurrenceDate }
        var completed = 0
        var missed = 0
        var skipped = 0

        occurrences
            .asSequence()
            .filter { !it.date.isAfter(asOfDate) }
            .distinctBy { it.habitId to it.date }
            .forEach { occurrence ->
                when (checkInByOccurrence[occurrence.habitId to occurrence.date]?.status) {
                    CheckInStatus.COMPLETED -> completed += 1
                    CheckInStatus.SKIPPED -> skipped += 1
                    null -> if (occurrence.date.isBefore(asOfDate)) missed += 1
                }
            }

        val denominator = completed + missed
        return CompletionRate(
            completed = completed,
            missed = missed,
            skipped = skipped,
            rate = if (denominator == 0) null else completed.toDouble() / denominator,
        )
    }
}
