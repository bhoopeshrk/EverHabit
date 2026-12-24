package dev.everhabit.domain.model

import java.time.LocalDate
import java.time.YearMonth

/** Per-habit insights for the insights screen (EH-090/EH-091/EH-092). All values are computed by
 * the shared streak/completion engines; periods are explicit local-date ranges. */
data class HabitInsight(
    val habit: Habit,
    val streak: StreakResult,
    /** All-time completion rate through the evaluation date. */
    val completionRate: CompletionRate,
    /** Current ISO week (Monday..Sunday containing the evaluation date), through today. */
    val weekly: CompletionRate,
    /** Current calendar month, from the 1st through the evaluation date. */
    val monthly: CompletionRate,
)

data class InsightsOverview(
    val asOfDate: LocalDate,
    val weekStart: LocalDate,
    val weekEnd: LocalDate,
    val month: YearMonth,
    val habits: List<HabitInsight>,
)
