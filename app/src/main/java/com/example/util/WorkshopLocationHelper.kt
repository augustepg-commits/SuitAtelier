package com.example.util

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.os.Build
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.coroutines.resume

data class CoordenadasTaller(
    val latitud: Double,
    val longitud: Double
)

object WorkshopLocationHelper {

    private val PATRON_ENLACE_O_PAR = listOf(
        Regex("@(-?\\d{1,3}(?:\\.\\d+)?)\\s*,\\s*(-?\\d{1,3}(?:\\.\\d+)?)"),
        Regex("[?&](?:q|query|ll)=(-?\\d{1,3}(?:\\.\\d+)?)\\s*,\\s*(-?\\d{1,3}(?:\\.\\d+)?)"),
        Regex("!3d(-?\\d{1,3}(?:\\.\\d+)?)!4d(-?\\d{1,3}(?:\\.\\d+)?)"),
        Regex("^\\s*(-?\\d{1,3}(?:\\.\\d+)?)\\s*,\\s*(-?\\d{1,3}(?:\\.\\d+)?)\\s*$")
    )

    fun coordenadasValidas(lat: Double?, lng: Double?): Boolean {
        if (lat == null || lng == null) return false
        if (!lat.isFinite() || !lng.isFinite()) return false
        if (lat < -90.0 || lat > 90.0 || lng < -180.0 || lng > 180.0) return false
        if (lat == 0.0 && lng == 0.0) return false
        return true
    }

    fun parsearCoordenadas(texto: String): CoordenadasTaller? {
        val limpio = texto.trim()
        if (limpio.isEmpty()) return null
        for (regex in PATRON_ENLACE_O_PAR) {
            val match = regex.find(limpio) ?: continue
            val lat = match.groupValues.getOrNull(1)?.toDoubleOrNull() ?: continue
            val lng = match.groupValues.getOrNull(2)?.toDoubleOrNull() ?: continue
            if (coordenadasValidas(lat, lng)) {
                return CoordenadasTaller(latitud = lat, longitud = lng)
            }
        }
        return null
    }

    fun formatearCoordenadas(lat: Double?, lng: Double?): String {
        if (!coordenadasValidas(lat, lng)) return ""
        return String.format(Locale.US, "%.6f, %.6f", lat, lng)
    }

    fun tienePermisoUbicacion(context: Context): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    @SuppressLint("MissingPermission")
    suspend fun obtenerUbicacionActual(context: Context): Result<CoordenadasTaller> = runCatching {
        check(tienePermisoUbicacion(context)) { "Permiso de ubicación no concedido." }
        val client = LocationServices.getFusedLocationProviderClient(context)
        val tokenSource = CancellationTokenSource()
        val actual = runCatching {
            client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, tokenSource.token).await()
        }.getOrNull() ?: client.lastLocation.await()

        val loc = actual ?: throw IllegalStateException(
            "No se pudo obtener la ubicación GPS actual. Activa el GPS o pega un enlace de OpenStreetMap."
        )
        check(coordenadasValidas(loc.latitude, loc.longitude)) {
            "Las coordenadas obtenidas no son válidas."
        }
        CoordenadasTaller(latitud = loc.latitude, longitud = loc.longitude)
    }

    suspend fun resolverDireccionDesdeCoordenadas(
        context: Context,
        lat: Double,
        lng: Double
    ): String = withContext(Dispatchers.IO) {
        if (!Geocoder.isPresent() || !coordenadasValidas(lat, lng)) return@withContext ""
        val geocoder = Geocoder(context, Locale("es", "VE"))
        val addresses = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            suspendCancellableCoroutine<List<Address>> { cont ->
                runCatching {
                    geocoder.getFromLocation(lat, lng, 1) { result ->
                        if (cont.isActive) cont.resume(result)
                    }
                }.onFailure {
                    if (cont.isActive) cont.resume(emptyList())
                }
            }
        } else {
            @Suppress("DEPRECATION")
            runCatching { geocoder.getFromLocation(lat, lng, 1).orEmpty() }.getOrDefault(emptyList())
        }
        val first = addresses.firstOrNull() ?: return@withContext ""
        first.getAddressLine(0)?.trim().orEmpty().take(240)
    }

    suspend fun geocodificarDireccion(
        context: Context,
        direccion: String
    ): CoordenadasTaller? = withContext(Dispatchers.IO) {
        val limpia = direccion.trim()
        if (limpia.length < 4 || !Geocoder.isPresent()) return@withContext null
        val geocoder = Geocoder(context, Locale("es", "VE"))
        val addresses = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            suspendCancellableCoroutine<List<Address>> { cont ->
                runCatching {
                    geocoder.getFromLocationName(limpia, 1) { result ->
                        if (cont.isActive) cont.resume(result)
                    }
                }.onFailure {
                    if (cont.isActive) cont.resume(emptyList())
                }
            }
        } else {
            @Suppress("DEPRECATION")
            runCatching { geocoder.getFromLocationName(limpia, 1).orEmpty() }.getOrDefault(emptyList())
        }
        val first = addresses.firstOrNull() ?: return@withContext null
        if (coordenadasValidas(first.latitude, first.longitude)) {
            CoordenadasTaller(latitud = first.latitude, longitud = first.longitude)
        } else {
            null
        }
    }
}
