package ao.co.isptec.aplm.geskitinfo.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import kotlin.coroutines.resume
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull

private const val TIMEOUT_MS = 15_000L
private const val GOOD_ACCURACY_M = 30f

/** Posição actual pelo LocationManager do Android. */
class LocationManagerSource(private val context: Context) : PositionSource {
    private val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager

    override suspend fun current(): PositionResult {
        // A localização aproximada erra por quilómetros: não serve para o raio do DTI
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
        if (granted != PackageManager.PERMISSION_GRANTED) return PositionResult.NoPermission
        if (!LocationManagerCompat.isLocationEnabled(manager)) return PositionResult.Disabled

        val fix = bestFix() ?: return PositionResult.NotFound
        return PositionResult.Found(DevicePosition(fix.latitude, fix.longitude))
    }

    /** Dentro de edifícios o GPS pode não responder: pergunta a todos e fica com a posição mais precisa. */
    private suspend fun bestFix(): Location? {
        var best: Location? = null
        withTimeoutOrNull(TIMEOUT_MS) {
            channelFlow {
                manager.getProviders(true).filter { it != LocationManager.PASSIVE_PROVIDER }.forEach { provider ->
                    launch { currentLocation(provider)?.let { send(it) } }
                }
            }.firstOrNull { fix ->
                if (fix.accuracy < (best?.accuracy ?: Float.MAX_VALUE)) best = fix
                fix.accuracy <= GOOD_ACCURACY_M
            }
        }
        return best
    }

    @SuppressLint("MissingPermission") // verificada em current()
    private suspend fun currentLocation(provider: String): Location? = suspendCancellableCoroutine { continuation ->
        val signal = CancellationSignal()
        continuation.invokeOnCancellation { signal.cancel() }
        LocationManagerCompat.getCurrentLocation(
            manager, provider, signal, ContextCompat.getMainExecutor(context),
        ) { location: Location? -> if (continuation.isActive) continuation.resume(location) }
    }
}
