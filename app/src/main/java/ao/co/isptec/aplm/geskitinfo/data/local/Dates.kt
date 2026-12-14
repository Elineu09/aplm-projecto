package ao.co.isptec.aplm.geskitinfo.core

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object Dates {
    const val DAY_MS = 24L * 60 * 60 * 1000
    fun date(millis: Long): String = SimpleDateFormat("dd/MM/yyyy", Locale.ROOT).format(Date(millis))
    fun time(millis: Long): String = SimpleDateFormat("HH:mm", Locale.ROOT).format(Date(millis))
}