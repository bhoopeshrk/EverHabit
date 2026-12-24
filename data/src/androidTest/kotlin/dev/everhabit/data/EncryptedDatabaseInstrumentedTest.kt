package dev.everhabit.data

import android.content.Context
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.everhabit.data.db.CheckInRow
import dev.everhabit.data.db.EverHabitDatabase
import dev.everhabit.data.db.HabitRow
import dev.everhabit.data.db.HabitScheduleRow
import dev.everhabit.data.db.toRow
import dev.everhabit.data.repository.RoomCheckInRepository
import dev.everhabit.data.security.DatabaseKeyManager
import dev.everhabit.data.security.PassphraseResult
import dev.everhabit.domain.model.CheckInStatus
import dev.everhabit.domain.model.HabitId
import dev.everhabit.domain.model.HabitSchedule
import dev.everhabit.domain.model.Recurrence
import dev.everhabit.domain.model.ScheduleId
import dev.everhabit.domain.port.IdProvider
import java.io.File
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Production-path persistence checks for the vertical slice.
 *
 * These tests exercise the same [DatabaseKeyManager] and SQLCipher open path the app uses, but with
 * per-test file names so they never touch a real installation database.
 *
 * The Keystore alias is shared with the app on purpose; the key is therefore never deleted here.
 * Key-deletion fail-closed behaviour is covered by the Phase 0 spike (`spikes/encryption`).
 */
@RunWith(AndroidJUnit4::class)
class EncryptedDatabaseInstrumentedTest {

    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private val opened = mutableListOf<EverHabitDatabase>()

    @Before
    fun setUp() {
        System.loadLibrary("sqlcipher")
    }

    @After
    fun tearDown() {
        opened.forEach { runCatching { it.close() } }
        opened.clear()
    }

    @Test
    fun habitScheduleAndCheckInSurviveReopen() {
        val name = "slice_roundtrip"
        val passphrase = requirePassphrase(name)

        val first = open(name, passphrase)
        runBlocking {
            first.habits().insert(habitRow("h1", "Drink water"))
            first.schedules().insert(scheduleRow("s1", "h1"))
            first.checkIns().insert(checkInRow("c1", "h1", "s1", LocalDate.now().toString()))
        }
        first.close()
        opened.remove(first)

        val second = open(name, passphrase)
        runBlocking {
            assertEquals("Drink water", second.habits().findById("h1")?.name)
            assertEquals(1, second.checkIns().findByOccurrence("h1", LocalDate.now().toString())?.let { 1 } ?: 0)
        }
    }

    @Test
    fun databaseFileHasNoPlaintextHeaderOrHabitName() {
        val name = "slice_plaintext"
        val passphrase = requirePassphrase(name)
        val secret = "Take the evening walk"

        val database = open(name, passphrase)
        runBlocking { database.habits().insert(habitRow("h1", secret)) }
        database.close()
        opened.remove(database)

        val bytes = databaseFile(name).readBytes()
        assertFalse("encrypted file must not start with the SQLite header", bytes.startsWith("SQLite format 3".toByteArray()))
        assertFalse(
            "habit name must not appear in plaintext",
            String(bytes, Charsets.ISO_8859_1).contains(secret),
        )
    }

    @Test
    fun duplicateCheckInForSameOccurrenceIsRejected() {
        val name = "slice_duplicate"
        val passphrase = requirePassphrase(name)
        val database = open(name, passphrase)
        val date = LocalDate.now().toString()

        runBlocking {
            database.habits().insert(habitRow("h1", "Read"))
            database.schedules().insert(scheduleRow("s1", "h1"))
            database.checkIns().insert(checkInRow("c1", "h1", "s1", date))
            try {
                database.checkIns().insert(checkInRow("c2", "h1", "s1", date))
                fail("a second check-in for the same occurrence must violate the unique index")
            } catch (expected: Exception) {
                assertTrue(expected.message?.contains("UNIQUE", ignoreCase = true) == true)
            }
            assertEquals(1, database.checkIns().countForDate(date))
        }
    }

    @Test
    fun skippedCheckInUsesOneRowAndCanBecomeCompleted() {
        val name = "slice_skip"
        val passphrase = requirePassphrase(name)
        val database = open(name, passphrase)
        val date = LocalDate.now()
        val habitId = HabitId("h1")
        val repository = RoomCheckInRepository(
            database = database,
            idProvider = object : IdProvider {
                private var counter = 0
                override fun newId(): String = "c-${++counter}"
            },
        )

        runBlocking {
            database.habits().insert(habitRow("h1", "Read"))
            database.schedules().insert(scheduleRow("s1", "h1"))
            repository.upsertSkipped(habitId, date, Instant.parse("2026-12-23T09:00:00Z"))
            repository.upsertSkipped(habitId, date, Instant.parse("2026-12-23T09:05:00Z"))
            val skipped = database.checkIns().findByOccurrence("h1", date.toString())
            assertEquals("SKIPPED", skipped?.status)
            assertEquals(1, database.checkIns().countForDate(date.toString()))

            repository.upsertCompleted(habitId, date, Instant.parse("2026-12-23T09:10:00Z"))
            val completed = database.checkIns().findByOccurrence("h1", date.toString())
            assertEquals("COMPLETED", completed?.status)
            assertEquals(skipped?.id, completed?.id)
            assertEquals(CheckInStatus.COMPLETED.name, completed?.status)
            assertEquals(1, database.checkIns().countForDate(date.toString()))
        }
    }

    @Test
    fun wrongPassphraseCannotReadHabitName() {
        val name = "slice_wrongkey"
        val passphrase = requirePassphrase(name)
        val database = open(name, passphrase)
        runBlocking { database.habits().insert(habitRow("h1", "Journal")) }
        database.close()
        opened.remove(database)

        val wrong = ByteArray(32) { 7 }
        val reopened = open(name, wrong)
        val read = runCatching { runBlocking { reopened.habits().findById("h1") } }
        assertTrue("wrong key must not decrypt the database", read.isFailure)
    }

    @Test
    fun missingEnvelopeWithExistingDatabaseFailsClosed() {
        val name = "slice_missing_envelope"
        val passphrase = requirePassphrase(name)
        val database = open(name, passphrase)
        runBlocking { database.habits().insert(habitRow("h1", "Stretch")) }
        database.close()
        opened.remove(database)

        val sizeBefore = databaseFile(name).length()
        val envelope = envelopeFile(name)
        assertTrue(envelope.delete())

        val result = DatabaseKeyManager(envelope, databaseFile(name)).obtainPassphrase()
        assertTrue(result is PassphraseResult.Unavailable)
        assertEquals(PassphraseResult.Reason.ENVELOPE_MISSING, (result as PassphraseResult.Unavailable).reason)
        assertEquals("database bytes must be untouched", sizeBefore, databaseFile(name).length())
        assertFalse("no replacement envelope may be written", envelope.exists())
    }

    @Test
    fun tamperedEnvelopeFailsClosed() {
        val name = "slice_tampered"
        requirePassphrase(name)
        val envelope = envelopeFile(name)
        val bytes = envelope.readBytes()
        bytes[bytes.lastIndex] = (bytes.last().toInt() xor 0xFF).toByte()
        envelope.writeBytes(bytes)

        val result = DatabaseKeyManager(envelope, databaseFile(name)).obtainPassphrase()
        assertTrue(result is PassphraseResult.Unavailable)
        assertEquals(PassphraseResult.Reason.UNWRAP_FAILED, (result as PassphraseResult.Unavailable).reason)
    }

    @Test
    fun habitEditAndScheduleVersioningPersistWithoutOverlap() {
        val name = "slice_edit_versioning"
        val passphrase = requirePassphrase(name)
        val database = open(name, passphrase)

        runBlocking {
            database.habits().insert(habitRow("h1", "Drink water"))
            database.schedules().insert(
                scheduleRow("s1", "h1").copy(effectiveFrom = "2026-01-01"),
            )

            database.habits().updateFields(
                id = "h1",
                name = "Hydrate",
                description = "morning glass",
                trackingType = "BINARY",
                unit = null,
                categoryId = null,
                isArchived = false,
                updatedAt = 2L,
            )
            database.schedules().closeVersion("s1", "2026-02-01")
            database.schedules().insert(
                HabitSchedule(
                    id = ScheduleId("s2"),
                    habitId = HabitId("h1"),
                    recurrence = Recurrence.Weekdays(setOf(DayOfWeek.MONDAY)),
                    effectiveFrom = LocalDate.of(2026, 2, 1),
                ).toRow(createdAt = Instant.EPOCH),
            )

            val habit = database.habits().findById("h1")
            assertEquals("Hydrate", habit?.name)
            assertEquals("morning glass", habit?.description)

            val versions = database.schedules().observeForHabit("h1").first()
            assertEquals(2, versions.size)
            assertEquals("2026-02-01", versions.first { it.id == "s1" }.effectiveUntilExclusive)

            assertEquals("s1", database.schedules().findCoveringForHabit("h1", "2026-01-15")?.id)
            assertEquals("s2", database.schedules().findCoveringForHabit("h1", "2026-02-02")?.id)
            val decoded = database.schedules().findCoveringForHabit("h1", "2026-02-02")!!
                .let { row ->
                    dev.everhabit.data.db.RecurrenceCodec.decode(row.scheduleType, row.scheduleConfig)
                }
            assertEquals(Recurrence.Weekdays(setOf(DayOfWeek.MONDAY)), decoded)
        }
    }

    @Test
    fun archivedHabitsAreSeparatedFromActive() {
        val name = "slice_archived"
        val passphrase = requirePassphrase(name)
        val database = open(name, passphrase)

        runBlocking {
            database.habits().insert(habitRow("h1", "Active"))
            database.habits().insert(habitRow("h2", "Archived").copy(isArchived = true))

            assertEquals(listOf("h1"), database.habits().observeActive().first().map { it.id })
            assertEquals(listOf("h2"), database.habits().observeArchived().first().map { it.id })

            database.habits().updateFields(
                id = "h2",
                name = "Archived",
                description = null,
                trackingType = "BINARY",
                unit = null,
                categoryId = null,
                isArchived = false,
                updatedAt = 2L,
            )
            assertEquals(2, database.habits().observeActive().first().size)
            assertTrue(database.habits().observeArchived().first().isEmpty())
        }
    }

    @Test
    fun allSchedulesAndCheckInsBetweenQueriesReturnMonthData() {
        val name = "slice_calendar_queries"
        val passphrase = requirePassphrase(name)
        val database = open(name, passphrase)

        runBlocking {
            database.habits().insert(habitRow("h1", "One"))
            database.habits().insert(habitRow("h2", "Two"))
            database.schedules().insert(scheduleRow("s1", "h1"))
            database.schedules().insert(scheduleRow("s2", "h2"))
            database.checkIns().insert(checkInRow("c1", "h1", "s1", "2026-01-05"))
            database.checkIns().insert(checkInRow("c2", "h1", "s1", "2026-01-31"))
            database.checkIns().insert(checkInRow("c3", "h1", "s1", "2026-02-01"))

            assertEquals(2, database.schedules().observeAll().first().size)

            val january = database.checkIns().observeBetween("2026-01-01", "2026-02-01").first()
            assertEquals(listOf("2026-01-05", "2026-01-31"), january.map { it.occurrenceDate })
        }
    }

    private fun requirePassphrase(name: String): ByteArray {
        val result = DatabaseKeyManager(envelopeFile(name), databaseFile(name)).obtainPassphrase()
        assertTrue("key setup failed: $result", result is PassphraseResult.Available)
        return (result as PassphraseResult.Available).passphrase
    }

    private fun open(name: String, passphrase: ByteArray): EverHabitDatabase {
        val database = Room.databaseBuilder(
            context,
            EverHabitDatabase::class.java,
            databaseFile(name).absolutePath,
        )
            .openHelperFactory(SupportOpenHelperFactory(passphrase))
            .build()
        opened += database
        return database
    }

    private fun databaseFile(name: String): File = context.getDatabasePath("$name.db")

    private fun envelopeFile(name: String): File = File(context.filesDir, "$name.key")

    private fun habitRow(id: String, name: String) = HabitRow(
        id = id,
        name = name,
        description = null,
        trackingType = "BINARY",
        unit = null,
        categoryId = null,
        isArchived = false,
        createdAt = 1L,
        updatedAt = 1L,
        deletedAt = null,
    )

    private fun scheduleRow(id: String, habitId: String) = HabitScheduleRow(
        id = id,
        habitId = habitId,
        scheduleType = "DAILY",
        scheduleConfig = """{"version":1}""",
        effectiveFrom = "2000-01-01",
        effectiveUntilExclusive = null,
        createdAt = 1L,
    )

    private fun checkInRow(id: String, habitId: String, scheduleId: String, date: String) = CheckInRow(
        id = id,
        habitId = habitId,
        scheduleId = scheduleId,
        occurrenceDate = date,
        status = "COMPLETED",
        numericValue = null,
        countValue = null,
        durationSeconds = null,
        note = null,
        createdAt = 1L,
        updatedAt = 1L,
    )
}

private fun ByteArray.startsWith(prefix: ByteArray): Boolean =
    size >= prefix.size && prefix.indices.all { this[it] == prefix[it] }
