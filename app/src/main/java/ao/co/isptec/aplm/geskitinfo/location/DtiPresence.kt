package ao.co.isptec.aplm.geskitinfo.location

import ao.co.isptec.aplm.geskitinfo.core.OperationException
import ao.co.isptec.aplm.geskitinfo.data.model.DtiArea
import ao.co.isptec.aplm.geskitinfo.data.repository.ConfigRepository
import java.util.Locale
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

private const val EARTH_RADIUS_M = 6_371_000.0

data class DevicePosition(val latitude: Double, val longitude: Double)

sealed interface PositionResult {
    data class Found(val position: DevicePosition) : PositionResult
    data object NoPermission : PositionResult
    data object Disabled : PositionResult
    data object NotFound : PositionResult
}

fun interface PositionSource {
    suspend fun current(): PositionResult
}

class PresenceException(message: String) : OperationException(message)

/** RN06: o local do DTI vem do servidor e a verificação é feita na app. */
class DtiPresence(private val config: ConfigRepository, private val positions: PositionSource) {

    /** Termina sem erro se o telemóvel estiver dentro do raio do DTI; caso contrário explica porquê. */
    suspend fun requireAtDti() {
        val position = when (val result = positions.current()) {
            is PositionResult.Found -> result.position
            PositionResult.NoPermission -> throw PresenceException(
                "Sem acesso à localização exacta, não é possível confirmar que está no DTI. " +
                    "Autorize-a nas definições do Android.",
            )
            PositionResult.Disabled -> throw PresenceException("Ligue a localização do telemóvel e tente de novo.")
            PositionResult.NotFound -> throw PresenceException(
                "Não foi possível obter a sua localização. Aproxime-se de uma janela e tente de novo.",
            )
        }
        val area = config.dtiArea()
        val distance = distanceMeters(position, area)
        if (distance > area.radiusMeters) {
            throw PresenceException(
                "Está a ${formatDistance(distance)} do DTI. Esta operação só é possível até ${formatDistance(area.radiusMeters)}.",
            )
        }
    }
}

/** Distância à superfície da Terra (fórmula de haversine). */
fun distanceMeters(from: DevicePosition, to: DtiArea): Double {
    val lat1 = Math.toRadians(from.latitude)
    val lat2 = Math.toRadians(to.latitude)
    val dLat = lat2 - lat1
    val dLon = Math.toRadians(to.longitude - from.longitude)
    val h = sin(dLat / 2).pow(2) + cos(lat1) * cos(lat2) * sin(dLon / 2).pow(2)
    return 2 * EARTH_RADIUS_M * asin(sqrt(h.coerceAtMost(1.0)))
}

private fun formatDistance(meters: Double): String =
    if (meters < 1_000) "%.0f m".format(Locale.ROOT, meters)
    else "%.1f km".format(Locale.ROOT, meters / 1_000).replace('.', ',')
