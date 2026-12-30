package ao.co.isptec.aplm.geskitinfo.core

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object Dates {
    const val DAY_MS = 24L * 60 * 60 * 1000
    private val UTC: TimeZone = TimeZone.getTimeZone("UTC")

    fun date(millis: Long): String = SimpleDateFormat("dd/MM/yyyy", Locale.ROOT).format(Date(millis))
    fun time(millis: Long): String = SimpleDateFormat("HH:mm", Locale.ROOT).format(Date(millis))

    /** O DatePicker devolve a meia-noite UTC do dia escolhido; aqui esse dia passa à hora local indicada. */
    fun fromPicker(pickerDay: Long, hour: Int, minute: Int, zone: TimeZone = TimeZone.getDefault()): Long =
        moveDay(pickerDay, from = UTC, to = zone, hour = hour, minute = minute)

    /** O inverso de [fromPicker]: a meia-noite UTC do dia local em que [millis] cai. */
    fun toPicker(millis: Long, zone: TimeZone = TimeZone.getDefault()): Long =
        moveDay(millis, from = zone, to = UTC, hour = 0, minute = 0)

    private fun moveDay(millis: Long, from: TimeZone, to: TimeZone, hour: Int, minute: Int): Long {
        val source = Calendar.getInstance(from).apply { timeInMillis = millis }
        return Calendar.getInstance(to).apply {
            clear()
            set(
                source.get(Calendar.YEAR), source.get(Calendar.MONTH), source.get(Calendar.DAY_OF_MONTH),
                hour, minute,
            )
        }.timeInMillis
    }
}
