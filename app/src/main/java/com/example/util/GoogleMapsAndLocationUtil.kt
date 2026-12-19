package com.example.util

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.net.Uri
import android.os.Bundle
import android.os.Looper
import android.widget.Toast
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

sealed class GpsLocationResult {
    data class Success(val location: Location) : GpsLocationResult()
    data object PermissionDenied : GpsLocationResult()
    data object GpsDisabled : GpsLocationResult()
    data object Timeout : GpsLocationResult()
}

fun hasLocationPermission(context: Context): Boolean {
    val fine = ContextCompat.checkSelfPermission(
        context,
        android.Manifest.permission.ACCESS_FINE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED
    val coarse = ContextCompat.checkSelfPermission(
        context,
        android.Manifest.permission.ACCESS_COARSE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED
    return fine || coarse
}

fun isLocationEnabled(context: Context): Boolean {
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return false
    val gpsOn = runCatching { lm.isProviderEnabled(LocationManager.GPS_PROVIDER) }.getOrDefault(false)
    val netOn = runCatching { lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) }.getOrDefault(false)
    return gpsOn || netOn
}

@SuppressLint("MissingPermission")
fun getBestLastKnownLocation(context: Context): Location? {
    if (!hasLocationPermission(context)) return null
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
    val providers = lm.getProviders(true)
    var bestLocation: Location? = null
    for (provider in providers) {
        val l = runCatching { lm.getLastKnownLocation(provider) }.getOrNull() ?: continue
        if (bestLocation == null || l.accuracy < bestLocation.accuracy) {
            bestLocation = l
        }
    }
    return bestLocation
}

/**
 * Actively requests a fresh high-accuracy GPS fix using Android LocationManager.
 * Handles permission denied, disabled GPS providers, and falls back to the best
 * cached location only if a fresh fix times out.
 */
@SuppressLint("MissingPermission")
suspend fun requestFreshCurrentLocation(
    context: Context,
    timeoutMs: Long = 15_000L
): GpsLocationResult {
    if (!hasLocationPermission(context)) return GpsLocationResult.PermissionDenied
    if (!isLocationEnabled(context)) return GpsLocationResult.GpsDisabled

    val appContext = context.applicationContext
    val lm = appContext.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        ?: return GpsLocationResult.GpsDisabled

    val enabledProviders = buildList {
        if (runCatching { lm.isProviderEnabled(LocationManager.GPS_PROVIDER) }.getOrDefault(false)) {
            add(LocationManager.GPS_PROVIDER)
        }
        if (runCatching { lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) }.getOrDefault(false)) {
            add(LocationManager.NETWORK_PROVIDER)
        }
    }
    if (enabledProviders.isEmpty()) return GpsLocationResult.GpsDisabled

    val freshLocation = withContext(Dispatchers.Main) {
        withTimeoutOrNull(timeoutMs) {
            suspendCancellableCoroutine<Location?> { cont ->
                var completed = false
                val listener = object : LocationListener {
                    override fun onLocationChanged(location: Location) {
                        if (!completed) {
                            completed = true
                            runCatching { lm.removeUpdates(this) }
                            if (cont.isActive) cont.resume(location)
                        }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
                    override fun onProviderEnabled(provider: String) = Unit
                    override fun onProviderDisabled(provider: String) = Unit
                }

                enabledProviders.forEach { provider ->
                    runCatching {
                        lm.requestLocationUpdates(
                            provider,
                            0L,
                            0f,
                            listener,
                            Looper.getMainLooper()
                        )
                    }
                }

                cont.invokeOnCancellation {
                    completed = true
                    runCatching { lm.removeUpdates(listener) }
                }
            }
        }
    }

    if (freshLocation != null) {
        return GpsLocationResult.Success(freshLocation)
    }

    val fallback = getBestLastKnownLocation(appContext)
    return if (fallback != null) {
        GpsLocationResult.Success(fallback)
    } else {
        GpsLocationResult.Timeout
    }
}

/**
 * Emits continuous live GPS updates for active ride tracking and Online Captain proximity dispatch.
 */
@SuppressLint("MissingPermission")
fun observeLiveLocationUpdates(
    context: Context,
    minTimeMs: Long = 3_000L,
    minDistanceM: Float = 5f
): Flow<Location> = callbackFlow {
    val appContext = context.applicationContext
    if (!hasLocationPermission(appContext)) {
        close()
        return@callbackFlow
    }
    val lm = appContext.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
    if (lm == null) {
        close()
        return@callbackFlow
    }

    // Emit last known position right away for instant marker feedback
    getBestLastKnownLocation(appContext)?.let { trySend(it) }

    val listener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            trySend(location)
        }

        @Deprecated("Deprecated in Java")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
        override fun onProviderEnabled(provider: String) = Unit
        override fun onProviderDisabled(provider: String) = Unit
    }

    val providers = buildList {
        if (runCatching { lm.isProviderEnabled(LocationManager.GPS_PROVIDER) }.getOrDefault(false)) {
            add(LocationManager.GPS_PROVIDER)
        }
        if (runCatching { lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) }.getOrDefault(false)) {
            add(LocationManager.NETWORK_PROVIDER)
        }
    }

    providers.forEach { provider ->
        runCatching {
            lm.requestLocationUpdates(
                provider,
                minTimeMs,
                minDistanceM,
                listener,
                Looper.getMainLooper()
            )
        }
    }

    awaitClose {
        runCatching { lm.removeUpdates(listener) }
    }
}

fun openGoogleMapsNavigation(
    context: Context,
    destLat: Double,
    destLng: Double,
    originLat: Double? = null,
    originLng: Double? = null
) {
    val url = if (originLat != null && originLng != null) {
        "https://www.google.com/maps/dir/?api=1&origin=$originLat,$originLng&destination=$destLat,$destLng&travelmode=driving"
    } else {
        "https://www.google.com/maps/dir/?api=1&destination=$destLat,$destLng&travelmode=driving"
    }
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, "No maps or browser app found on device", Toast.LENGTH_SHORT).show()
    }
}
