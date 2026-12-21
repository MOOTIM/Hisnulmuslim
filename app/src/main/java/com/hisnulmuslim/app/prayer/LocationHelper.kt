package com.hisnulmuslim.app.prayer

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import android.os.Looper
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume

/**
 * Approximate location via the platform LocationManager (no Google Play services dependency).
 * The fix is used on the device only: it is named from the built-in city list, never sent away.
 */
object LocationHelper {

    fun hasPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    suspend fun currentLocation(context: Context): Location? {
        if (!hasPermission(context)) return null
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val providers = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) add(LocationManager.FUSED_PROVIDER)
            add(LocationManager.NETWORK_PROVIDER)
            add(LocationManager.GPS_PROVIDER)
            add(LocationManager.PASSIVE_PROVIDER)
        }.filter { runCatching { lm.isProviderEnabled(it) }.getOrDefault(false) }

        // A recent cached fix is good enough for prayer times and is instant.
        val recent = providers
            .mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }
            .maxByOrNull { it.time }
        if (recent != null && System.currentTimeMillis() - recent.time < 30 * 60 * 1000L) return recent

        val provider = providers.firstOrNull { it != LocationManager.PASSIVE_PROVIDER } ?: return recent
        val fresh = withTimeoutOrNull(15_000) { requestOnce(lm, provider) }
        return fresh ?: recent
    }

    @SuppressLint("MissingPermission")
    @Suppress("DEPRECATION")
    private suspend fun requestOnce(lm: LocationManager, provider: String): Location? =
        suspendCancellableCoroutine { cont ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val signal = CancellationSignal()
                cont.invokeOnCancellation { signal.cancel() }
                lm.getCurrentLocation(provider, signal, { it.run() }) { loc ->
                    if (cont.isActive) cont.resume(loc)
                }
            } else {
                val listener = object : LocationListener {
                    override fun onLocationChanged(location: Location) {
                        if (cont.isActive) cont.resume(location)
                    }
                    @Deprecated("Deprecated in Java")
                    override fun onStatusChanged(provider: String?, status: Int, extras: android.os.Bundle?) = Unit
                    override fun onProviderEnabled(provider: String) = Unit
                    override fun onProviderDisabled(provider: String) = Unit
                }
                cont.invokeOnCancellation { lm.removeUpdates(listener) }
                lm.requestSingleUpdate(provider, listener, Looper.getMainLooper())
            }
        }

    /** Turns a GPS fix into a Place named after the nearest built-in city. */
    fun placeFromFix(context: Context, lat: Double, lng: Double): Place {
        val (city, km) = Cities.nearest(lat, lng)
        val near = km <= 60
        val country = if (km <= 400) city.country else deviceCountry(context)
        val coords = String.format(Locale.US, "%.2f, %.2f", lat, lng)
        return Place(
            lat = lat,
            lng = lng,
            nameEn = if (near) city.nameEn else coords,
            nameAr = if (near) city.nameAr else coords,
            country = country,
            source = PlaceSource.GPS,
        )
    }

    fun placeFromCity(city: City) = Place(city.lat, city.lng, city.nameEn, city.nameAr, city.country, PlaceSource.MANUAL)

    /**
     * Free-text search through the device's geocoder, used only when the user types a place that
     * is not in the built-in list. Only the typed text is looked up.
     */
    @Suppress("DEPRECATION")
    suspend fun geocode(context: Context, query: String): List<City> = withContext(Dispatchers.IO) {
        if (query.isBlank() || !Geocoder.isPresent()) return@withContext emptyList()
        runCatching {
            Geocoder(context, Locale.getDefault()).getFromLocationName(query, 5).orEmpty().map { a ->
                val name = listOfNotNull(a.locality ?: a.subAdminArea ?: a.featureName, a.countryName)
                    .distinct()
                    .joinToString(", ")
                City(name, name, a.countryCode.orEmpty(), a.latitude, a.longitude)
            }
        }.getOrDefault(emptyList())
    }

    private fun deviceCountry(context: Context): String {
        val tm = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
        return tm?.networkCountryIso?.takeIf { it.isNotBlank() }?.uppercase()
            ?: Locale.getDefault().country.uppercase()
    }
}
