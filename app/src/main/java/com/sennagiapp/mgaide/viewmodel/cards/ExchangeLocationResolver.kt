package com.sennagiapp.mgaide.viewmodel.cards

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.sennagiapp.mgaide.viewmodel.MvUiGeoInfo
import java.util.Locale
import kotlin.coroutines.resume
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

/** A coarse fix can supply a city, while sharing coordinates requires a more precise fix. */
internal fun isRecentExchangeLocation(fixTime: Long, now: Long): Boolean =
    (now - fixTime).coerceAtLeast(0L) <= 6 * 60 * 60 * 1000L

internal fun canShareExchangeCoordinates(accuracyMeters: Float?): Boolean =
    accuracyMeters == null || accuracyMeters <= 1000f

internal class ExchangeLocationResolver(private val context: Context) {
    private fun hasFineLocationPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    @android.annotation.SuppressLint("MissingPermission")
    private suspend fun latestKnownLocationOrNull(): Location? {
        if (!hasFineLocationPermission()) return null

        // 1. Try FusedLocationProviderClient (Google Play Services) for fresh location
        try {
            val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)
            val location = suspendCancellableCoroutine<Location?> { cont ->
                val priority = Priority.PRIORITY_HIGH_ACCURACY

                val cancellationTokenSource = CancellationTokenSource()

                fusedLocationClient.getCurrentLocation(priority, cancellationTokenSource.token)
                    .addOnSuccessListener { loc ->
                        cont.resume(loc)
                    }
                    .addOnFailureListener {
                        cont.resume(null)
                    }

                cont.invokeOnCancellation {
                    cancellationTokenSource.cancel()
                }
            }
            if (location != null) return location
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // 2. Fallback to legacy LocationManager
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val candidates = listOf(
            LocationManager.NETWORK_PROVIDER,
            LocationManager.GPS_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        )
        var best: Location? = null
        for (provider in candidates) {
            if (!hasFineLocationPermission()) return best
            val loc = try {
                lm.getLastKnownLocation(provider)
            } catch (_: SecurityException) {
                null
            } ?: continue
            if (best == null || loc.time > (best?.time ?: 0L)) {
                best = loc
            }
        }
        return best
    }

    suspend fun resolve(): MvUiGeoInfo? {
        val location = latestKnownLocationOrNull() ?: return null
        val now = System.currentTimeMillis()
        if (!isRecentExchangeLocation(location.time, now)) return null

        val accuracy = if (location.hasAccuracy()) location.accuracy else null
        val coordsAllowed = canShareExchangeCoordinates(accuracy)
        val lat = if (coordsAllowed) location.latitude else null
        val lon = if (coordsAllowed) location.longitude else null
        val address = if (Geocoder.isPresent()) {
            val geocoder = Geocoder(context, Locale.getDefault())
            reverseGeocodeCityOrNull(geocoder, location)
        } else {
            null
        }
        return MvUiGeoInfo(
            address = address,
            latitude = lat,
            longitude = lon
        )
    }

    private suspend fun reverseGeocodeCityOrNull(
        geocoder: Geocoder,
        location: Location
    ): String? {
        val lat = location.latitude
        val lon = location.longitude
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                suspendCancellableCoroutine { cont ->
                    geocoder.getFromLocation(lat, lon, 1, object : Geocoder.GeocodeListener {
                        override fun onGeocode(addresses: MutableList<android.location.Address>) {
                            cont.resume(addresses.firstOrNull()?.let { extractExchangeAddress(it) })
                        }

                        override fun onError(errorMessage: String?) {
                            cont.resume(null)
                        }
                    })
                }
            } else {
                withContext(Dispatchers.IO) {
                    geocoder.getFromLocation(lat, lon, 1)
                        .orEmpty()
                        .firstOrNull()
                        ?.let { extractExchangeAddress(it) }
                }
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null
        }
    }

    private fun extractExchangeAddress(address: android.location.Address): String? {
        fun String?.clean() = this?.trim()?.takeIf { it.isNotEmpty() }
        fun String.normalizeForCompare(): String {
            return buildString(length) {
                for (ch in this@normalizeForCompare) {
                    if (!ch.isWhitespace() && ch != '·' && ch != '-' && ch != '_' && ch != ',') append(ch)
                }
            }
        }

        val city = address.locality.clean()
            ?: address.subAdminArea.clean()
            ?: address.adminArea.clean()
        val district = address.subLocality.clean()
        val street = buildString {
            val thoroughfare = address.thoroughfare.clean()
            val subThoroughfare = address.subThoroughfare.clean()
            if (thoroughfare != null) append(thoroughfare)
            if (subThoroughfare != null) {
                if (isNotEmpty()) append(address.subThoroughfare)
                else append(subThoroughfare)
            }
        }.takeIf { it.isNotEmpty() }
        val poi = address.featureName.clean()

        val rawParts = listOfNotNull(city, district, street, poi)
        if (rawParts.isEmpty()) return null

        val result = mutableListOf<String>()
        val resultNorm = mutableListOf<String>()
        for (part in rawParts) {
            val norm = part.normalizeForCompare()
            if (norm.isEmpty()) continue

            var shouldAdd = true
            var replaceIndex: Int? = null

            for (i in resultNorm.indices) {
                val existingNorm = resultNorm[i]
                if (existingNorm == norm) {
                    shouldAdd = false
                    break
                }
                if (existingNorm.contains(norm) && existingNorm.length >= norm.length) {
                    shouldAdd = false
                    break
                }
                if (norm.contains(existingNorm) && norm.length > existingNorm.length) {
                    replaceIndex = i
                }
            }

            if (replaceIndex != null) {
                result[replaceIndex] = part
                resultNorm[replaceIndex] = norm
                continue
            }

            if (shouldAdd) {
                result += part
                resultNorm += norm
            }
        }

        return result.joinToString(separator = " ").takeIf { it.isNotEmpty() }
    }
}
