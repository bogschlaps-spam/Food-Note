package com.foodnote.app.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat
import com.foodnote.app.util.LatLng
import kotlinx.coroutines.flow.MutableStateFlow
import java.util.concurrent.atomic.AtomicBoolean

/** Dernière position connue de l'utilisateur (null tant qu'elle n'est pas disponible). */
object LocationHolder {
    val current = MutableStateFlow<LatLng?>(null)
}

/** Position via le service Android standard : aucune dépendance Google ni clé d'API. */
object LocationHelper {

    private fun isGranted(context: Context, permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    fun hasPermission(context: Context): Boolean =
        isGranted(context, Manifest.permission.ACCESS_FINE_LOCATION) ||
            isGranted(context, Manifest.permission.ACCESS_COARSE_LOCATION)

    /** Met à jour la position en silence si la permission est déjà accordée. */
    fun refreshIfPermitted(context: Context) {
        if (hasPermission(context)) fetch(context) { }
    }

    /**
     * Récupère la position. [onResult] est appelé une seule fois : `true` si une position
     * est disponible dans [LocationHolder], `false` sinon (permission, localisation éteinte, délai).
     */
    @SuppressLint("MissingPermission")
    fun fetch(context: Context, onResult: (Boolean) -> Unit) {
        val answered = AtomicBoolean(false)
        fun answer(ok: Boolean) {
            if (answered.compareAndSet(false, true)) onResult(ok)
        }

        if (!hasPermission(context)) {
            answer(false)
            return
        }
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        if (manager == null) {
            answer(false)
            return
        }

        try {
            val fine = isGranted(context, Manifest.permission.ACCESS_FINE_LOCATION)
            val candidates = if (fine) {
                listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER)
            } else {
                listOf(LocationManager.NETWORK_PROVIDER)
            }
            val enabled = candidates.filter { manager.isProviderEnabled(it) }
            val lookup = if (fine) enabled + LocationManager.PASSIVE_PROVIDER else enabled
            val last = lookup.mapNotNull { manager.getLastKnownLocation(it) }.maxByOrNull { it.time }
            if (last != null) {
                LocationHolder.current.value = LatLng(last.latitude, last.longitude)
                answer(true)
            }
            if (enabled.isEmpty()) {
                answer(false)
                return
            }

            fun onFix(location: Location?) {
                if (location != null) {
                    LocationHolder.current.value = LatLng(location.latitude, location.longitude)
                    answer(true)
                } else {
                    answer(last != null)
                }
            }

            Handler(Looper.getMainLooper()).postDelayed({ answer(false) }, 15_000)

            val provider = enabled.first()
            if (Build.VERSION.SDK_INT >= 30) {
                manager.getCurrentLocation(provider, null, ContextCompat.getMainExecutor(context)) { location ->
                    onFix(location)
                }
            } else {
                @Suppress("DEPRECATION")
                manager.requestSingleUpdate(
                    provider,
                    object : LocationListener {
                        override fun onLocationChanged(location: Location) = onFix(location)

                        @Deprecated("Deprecated in Java")
                        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {
                        }

                        override fun onProviderEnabled(provider: String) {}

                        override fun onProviderDisabled(provider: String) {}
                    },
                    Looper.getMainLooper(),
                )
            }
        } catch (e: SecurityException) {
            answer(false)
        } catch (e: IllegalArgumentException) {
            answer(false)
        }
    }
}
