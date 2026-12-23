package dev.everhabit.domain

import dev.everhabit.domain.model.Habit
import dev.everhabit.domain.model.HabitId
import dev.everhabit.domain.model.TrackingType
import dev.everhabit.domain.usecase.ArchiveHabit
import dev.everhabit.domain.usecase.HabitUpdateException
import dev.everhabit.domain.usecase.ObserveArchivedHabits
import dev.everhabit.domain.usecase.RestoreHabit
import java.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ArchiveRestoreHabitTest {

    private val habits = FakeHabitRepository()
    private val time = FixedTimeProvider()
    private val archive = ArchiveHabit(habits, time)
    private val restore = RestoreHabit(habits, time)
    private val observeArchived = ObserveArchivedHabits(habits)

    private val habitId = HabitId("h1")

    private suspend fun seed(archived: Boolean = false) {
        habits.insert(
            Habit(
                id = habitId,
                name = "Drink water",
                trackingType = TrackingType.BINARY,
                archived = archived,
                createdAt = Instant.EPOCH,
                updatedAt = Instant.EPOCH,
            ),
        )
    }

    @Test
    fun `archive hides habit from active list and shows in archived list`() = runTest {
        seed()

        val result = archive(habitId)

        assertTrue(result.isSuccess)
        val habit = habits.stored.value.single()
        assertTrue(habit.archived)
        assertEquals(time.now(), habit.updatedAt)
        assertTrue(habits.observeActiveHabits().first().isEmpty())
        assertEquals(listOf(habitId), observeArchived().first().map { it.id })
    }

    @Test
    fun `restore returns habit to active list`() = runTest {
        seed(archived = true)

        val result = restore(habitId)

        assertTrue(result.isSuccess)
        assertFalse(habits.stored.value.single().archived)
        assertEquals(listOf(habitId), habits.observeActiveHabits().first().map { it.id })
        assertTrue(observeArchived().first().isEmpty())
    }

    @Test
    fun `archive and restore are idempotent`() = runTest {
        seed(archived = true)
        assertTrue(archive(habitId).isSuccess)
        assertTrue(habits.stored.value.single().archived)

        assertTrue(restore(habitId).isSuccess)
        assertTrue(restore(habitId).isSuccess)
        assertFalse(habits.stored.value.single().archived)
    }

    @Test
    fun `missing habit fails for archive and restore`() = runTest {
        assertTrue(archive(HabitId("nope")).exceptionOrNull() is HabitUpdateException)
        assertTrue(restore(HabitId("nope")).exceptionOrNull() is HabitUpdateException)
    }
}
