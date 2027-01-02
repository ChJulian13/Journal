package com.chjulian.journal.data.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.os.Build
import androidx.core.content.ContextCompat
import com.chjulian.journal.core.coroutines.DispatcherProvider
import com.chjulian.journal.core.result.AppError
import com.chjulian.journal.core.result.Try
import com.chjulian.journal.data.i18n.LocalizedContextHelper
import com.chjulian.journal.domain.model.LocationSnapshot
import com.chjulian.journal.domain.repository.LocationRepository
import com.chjulian.journal.resources.R as StringsR
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

@Singleton
class FusedLocationRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dispatcherProvider: DispatcherProvider,
) : LocationRepository {

    private fun localized(): Context = LocalizedContextHelper.wrap(context)

    override suspend fun getCurrentLocation(): Try<LocationSnapshot> {
        if (!hasLocationPermission()) {
            return Try.Failure(AppError.Security(localized().getString(StringsR.string.data_location_err_no_permission)))
        }

        val location = try {
            awaitCurrentLocation()
        } catch (_: SecurityException) {
            return Try.Failure(AppError.Security(localized().getString(StringsR.string.data_location_err_revoked)))
        } catch (_: Exception) {
            return Try.Failure(AppError.Unknown(localized().getString(StringsR.string.data_location_err_unavailable)))
        } ?: return Try.Failure(AppError.NotFound(localized().getString(StringsR.string.data_location_err_not_found)))

        val placeName = reverseGeocodeOrFallback(location.latitude, location.longitude)
        return Try.Success(
            LocationSnapshot(
                latitude = location.latitude,
                longitude = location.longitude,
                placeName = placeName,
            ),
        )
    }

    private fun hasLocationPermission(): Boolean {
        val hasFine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        return hasFine || hasCoarse
    }

    @SuppressLint("MissingPermission")
    private suspend fun awaitCurrentLocation(): Location? {
        val fusedClient = LocationServices.getFusedLocationProviderClient(context)
        return suspendCancellableCoroutine { continuation ->
            val cancellationTokenSource = CancellationTokenSource()
            continuation.invokeOnCancellation { cancellationTokenSource.cancel() }

            fusedClient.getCurrentLocation(
                Priority.PRIORITY_BALANCED_POWER_ACCURACY,
                cancellationTokenSource.token,
            )
                .addOnSuccessListener { location ->
                    if (continuation.isActive) continuation.resume(location)
                }
                .addOnFailureListener { error ->
                    if (continuation.isActive) continuation.resumeWithException(error)
                }
                .addOnCanceledListener {
                    if (continuation.isActive) continuation.cancel()
                }
        }
    }

    private suspend fun reverseGeocodeOrFallback(latitude: Double, longitude: Double): String {
        val fallback = formatCoordinates(latitude, longitude)
        if (!Geocoder.isPresent()) return fallback

        val address = withTimeoutOrNull(GEOCODER_TIMEOUT_MS) {
            runCatching {
                val geocoder = Geocoder(context, LocalizedContextHelper.activeLocale(context))
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    suspendCancellableCoroutine<Address?> { continuation ->
                        geocoder.getFromLocation(
                            latitude,
                            longitude,
                            1,
                            object : Geocoder.GeocodeListener {
                                override fun onGeocode(addresses: MutableList<Address>) {
                                    if (continuation.isActive) {
                                        continuation.resume(addresses.firstOrNull())
                                    }
                                }

                                override fun onError(errorMessage: String?) {
                                    if (continuation.isActive) continuation.resume(null)
                                }
                            },
                        )
                    }
                } else {
                    withContext(dispatcherProvider.io) {
                        @Suppress("DEPRECATION")
                        geocoder.getFromLocation(latitude, longitude, 1)?.firstOrNull()
                    }
                }
            }.getOrNull()
        } ?: return fallback

        return formatAddress(address) ?: fallback
    }

    private fun formatAddress(address: Address): String? {
        val parts = listOfNotNull(
            address.subLocality ?: address.thoroughfare,
            address.locality ?: address.subAdminArea,
            address.adminArea,
        )
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .take(2)

        return when {
            parts.isNotEmpty() -> parts.joinToString(", ")
            !address.featureName.isNullOrBlank() -> address.featureName.trim()
            else -> null
        }
    }

    private fun formatCoordinates(latitude: Double, longitude: Double): String =
        String.format(Locale.US, "%.4f, %.4f", latitude, longitude)

    private companion object {
        const val GEOCODER_TIMEOUT_MS = 5_000L
    }
}
