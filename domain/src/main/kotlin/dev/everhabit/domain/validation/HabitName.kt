package dev.everhabit.domain.validation

/** Name rules for the slice: trimmed, non-blank, at most [MAX_LENGTH] characters. */
object HabitName {

    const val MAX_LENGTH = 120

    sealed interface Result {
        data class Valid(val value: String) : Result
        data class Invalid(val issue: Issue) : Result
    }

    enum class Issue {
        BLANK,
        TOO_LONG,
    }

    fun validate(raw: String): Result {
        val trimmed = raw.trim()
        return when {
            trimmed.isEmpty() -> Result.Invalid(Issue.BLANK)
            trimmed.length > MAX_LENGTH -> Result.Invalid(Issue.TOO_LONG)
            else -> Result.Valid(trimmed)
        }
    }
}
