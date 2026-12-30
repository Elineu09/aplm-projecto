package ao.co.isptec.aplm.geskitinfo.core

import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Test

class DatesTest {
    // 08/01/2027 00:00 UTC, como o DatePicker o devolve.
    private val pickerDay = 1_799_366_400_000L
    private val hour = 3_600_000L

    @Test
    fun `junta o dia escolhido a hora local`() {
        // Luanda é UTC+1: 16:00 locais são 15:00 UTC.
        assertEquals(pickerDay + 15 * hour, Dates.fromPicker(pickerDay, 16, 0, TimeZone.getTimeZone("Africa/Luanda")))
    }

    @Test
    fun `nao muda de dia em fusos a oeste de UTC`() {
        val newYork = TimeZone.getTimeZone("America/New_York")
        assertEquals(pickerDay + 21 * hour, Dates.fromPicker(pickerDay, 16, 0, newYork))
    }

    @Test
    fun `toPicker desfaz fromPicker mesmo perto da meia-noite`() {
        listOf("Africa/Luanda", "America/New_York", "Asia/Tokyo").map(TimeZone::getTimeZone).forEach { zone ->
            assertEquals(pickerDay, Dates.toPicker(Dates.fromPicker(pickerDay, 0, 5, zone), zone))
            assertEquals(pickerDay, Dates.toPicker(Dates.fromPicker(pickerDay, 23, 55, zone), zone))
        }
    }
}
