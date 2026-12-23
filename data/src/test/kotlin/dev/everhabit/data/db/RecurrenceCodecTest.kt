package dev.everhabit.data.db

import dev.everhabit.domain.model.Recurrence
import java.time.DayOfWeek
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class RecurrenceCodecTest {

    @Test
    fun `daily round trips`() {
        val (type, config) = RecurrenceCodec.encode(Recurrence.Daily)

        assertEquals(Recurrence.Daily, RecurrenceCodec.decode(type, config))
    }

    @Test
    fun `weekdays round trip in deterministic order`() {
        val weekdays = Recurrence.Weekdays(
            setOf(DayOfWeek.FRIDAY, DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY),
        )

        val (type, config) = RecurrenceCodec.encode(weekdays)

        assertEquals(RecurrenceCodec.TYPE_WEEKDAYS, type)
        assertEquals("""{"version":1,"days":["MONDAY","WEDNESDAY","FRIDAY"]}""", config)
        assertEquals(weekdays, RecurrenceCodec.decode(type, config))
    }

    @Test
    fun `weekday config with no days is rejected`() {
        assertThrows(IllegalStateException::class.java) {
            RecurrenceCodec.decode(RecurrenceCodec.TYPE_WEEKDAYS, """{"version":1,"days":[]}""")
        }
    }

    @Test
    fun `unknown weekday name is rejected`() {
        assertThrows(IllegalStateException::class.java) {
            RecurrenceCodec.decode(RecurrenceCodec.TYPE_WEEKDAYS, """{"version":1,"days":["FUNDAY"]}""")
        }
    }

    @Test
    fun `unsupported schedule type is rejected`() {
        assertThrows(IllegalStateException::class.java) {
            RecurrenceCodec.decode("CUSTOM", """{"version":1}""")
        }
    }
}
