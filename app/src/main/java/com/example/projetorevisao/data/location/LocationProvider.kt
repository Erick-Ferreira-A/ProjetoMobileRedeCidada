package com.example.projetorevisao.data.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine

/** Permissões de localização pedidas juntas: no Android 12+ o usuário pode liberar só a aproximada. */
val LOCATION_PERMISSIONS = arrayOf(
    Manifest.permission.ACCESS_COARSE_LOCATION,
    Manifest.permission.ACCESS_FINE_LOCATION
)

/** Verdadeiro se o usuário liberou a localização aproximada OU a precisa. */
fun Context.hasLocationPermission(): Boolean = LOCATION_PERMISSIONS.any {
    ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
}

/**
 * Lê a posição atual uma única vez (sem rastreamento contínuo).
 * Retorna null se não houver permissão, se o GPS estiver desligado ou se o sistema não conseguir a posição.
 */
class LocationProvider(private val context: Context) {
    private val client = LocationServices.getFusedLocationProviderClient(context)

    suspend fun currentLocation(): Location? {
        if (!context.hasLocationPermission()) return null
        return requestFreshLocation() ?: requestLastKnownLocation()
    }

    /**
     * Posição rápida (meta: ≤ 1 s). Usa a última posição conhecida do sistema, que responde na hora;
     * se não houver nenhuma, espera a leitura nova por até [maxWaitMs].
     */
    suspend fun fastLocation(maxWaitMs: Long = 1_000): Location? {
        if (!context.hasLocationPermission()) return null
        return requestLastKnownLocation()
            ?: kotlinx.coroutines.withTimeoutOrNull(maxWaitMs) { requestFreshLocation() }
    }

    /** Última posição conhecida do sistema (sem ligar o GPS). */
    suspend fun lastKnownLocation(): Location? =
        if (context.hasLocationPermission()) requestLastKnownLocation() else null

    @SuppressLint("MissingPermission") // a permissão é verificada em currentLocation()
    private suspend fun requestFreshLocation(): Location? = suspendCancellableCoroutine { cont ->
        val cancellation = CancellationTokenSource()
        cont.invokeOnCancellation { cancellation.cancel() }
        client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, cancellation.token)
            .addOnSuccessListener { cont.resume(it) }
            .addOnFailureListener { cont.resume(null) }
    }

    @SuppressLint("MissingPermission")
    private suspend fun requestLastKnownLocation(): Location? = suspendCancellableCoroutine { cont ->
        client.lastLocation
            .addOnSuccessListener { cont.resume(it) }
            .addOnFailureListener { cont.resume(null) }
    }
}
