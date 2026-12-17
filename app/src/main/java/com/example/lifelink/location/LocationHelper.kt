package com.example.lifelink.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.net.Uri
import android.provider.Settings
import android.util.Log
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.example.lifelink.utils.ErrorUtils
import com.google.android.gms.common.api.ResolvableApiException
import com.google.android.gms.location.CurrentLocationRequest
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.LocationSettingsRequest
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

object LocationHelper {

    val LOCATION_PERMISSIONS = arrayOf(
        Manifest.permission.ACCESS_COARSE_LOCATION,
        Manifest.permission.ACCESS_FINE_LOCATION
    )

    fun hasLocationPermission(context: Context): Boolean {
        val coarse = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val fine = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return coarse || fine
    }

    fun isLocationEnabled(context: Context): Boolean {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return false
        return lm.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
    }

    @SuppressLint("MissingPermission")
    suspend fun getCurrentLocation(context: Context): Result<Location> {
        if (!hasLocationPermission(context)) {
            return Result.failure(Exception("Location permission is required to detect your area."))
        }
        if (!isLocationEnabled(context)) {
            return Result.failure(LocationServicesDisabledException())
        }

        return try {
            val client = LocationServices.getFusedLocationProviderClient(context)
            val cts = CancellationTokenSource()
            val hasFine = ContextCompat.checkSelfPermission(
                context, Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
            val priority = if (hasFine) {
                Priority.PRIORITY_HIGH_ACCURACY
            } else {
                Priority.PRIORITY_BALANCED_POWER_ACCURACY
            }

            // Force a fresh real-time fix (maxUpdateAgeMillis = 0) instead of a stale city cache
            val currentReq = CurrentLocationRequest.Builder()
                .setPriority(priority)
                .setMaxUpdateAgeMillis(0L)
                .setDurationMillis(10_000L)
                .build()

            val freshLocation = withTimeoutOrNull(12_000L) {
                client.getCurrentLocation(currentReq, cts.token).await()
            }
            if (freshLocation != null) {
                return Result.success(freshLocation)
            }

            cts.cancel()
            val lastLocation = withTimeoutOrNull(4_000L) {
                client.lastLocation.await()
            }
            if (lastLocation != null) {
                Result.success(lastLocation)
            } else {
                Result.failure(Exception("Could not get your location right now. Please type your town instead."))
            }
        } catch (e: Exception) {
            Log.e(ErrorUtils.TAG, "getCurrentLocation failed: ${e.message}", e)
            Result.failure(Exception("Failed to get location: ${e.localizedMessage ?: "Unknown error"}"))
        }
    }

    /**
     * Checks if device location settings satisfy high accuracy.
     * Returns null if already satisfied, or a ResolvableApiException to show the native
     * Google "Turn on device location" in-app dialog.
     */
    suspend fun checkLocationSettings(context: Context): ResolvableApiException? {
        return try {
            val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 10_000L).build()
            val settingsRequest = LocationSettingsRequest.Builder()
                .addLocationRequest(request)
                .setAlwaysShow(true)
                .build()
            LocationServices.getSettingsClient(context)
                .checkLocationSettings(settingsRequest)
                .await()
            null
        } catch (e: ResolvableApiException) {
            e
        } catch (e: Exception) {
            Log.e(ErrorUtils.TAG, "checkLocationSettings failed: ${e.message}", e)
            null
        }
    }

    fun showEnableLocationDialog(context: Context) {
        MaterialAlertDialogBuilder(context)
            .setTitle("Turn On Location")
            .setMessage("GPS / Location services are turned off. Turn them on to detect your town automatically.")
            .setPositiveButton("Location Settings") { _, _ ->
                context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    fun openAppSettings(context: Context) {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null)
        )
        context.startActivity(intent)
    }
}

class LocationServicesDisabledException :
    Exception("Location services (GPS) are turned off. Please enable location or type your town.")

/**
 * Reusable permission requester for Fragments.
 * Must be created as a property on the Fragment before onCreate() finishes.
 */
class LocationPermissionRequester(
    private val fragment: Fragment,
    private val onGranted: () -> Unit,
    private val onDenied: () -> Unit
) {
    private val launcher = fragment.registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val coarseGranted = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        val fineGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true

        if (coarseGranted || fineGranted) {
            onGranted()
        } else {
            val canAskAgain =
                fragment.shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_COARSE_LOCATION) ||
                        fragment.shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_FINE_LOCATION)
            if (!canAskAgain) {
                MaterialAlertDialogBuilder(fragment.requireContext())
                    .setTitle("Location Permission Needed")
                    .setMessage("Location permission was denied. You can enable it in App Settings, or type your town manually.")
                    .setPositiveButton("Open Settings") { _, _ ->
                        LocationHelper.openAppSettings(fragment.requireContext())
                    }
                    .setNegativeButton("Cancel", null)
                    .show()
            }
            onDenied()
        }
    }

    fun request() {
        val ctx = fragment.requireContext()
        if (LocationHelper.hasLocationPermission(ctx)) {
            onGranted()
            return
        }

        val showRationale =
            fragment.shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_COARSE_LOCATION) ||
                    fragment.shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_FINE_LOCATION)

        if (showRationale) {
            MaterialAlertDialogBuilder(ctx)
                .setTitle("Why LifeLink Needs Location")
                .setMessage("LifeLink uses your location only to find donors and blood requests near you")
                .setPositiveButton("Continue") { _, _ ->
                    launcher.launch(LocationHelper.LOCATION_PERMISSIONS)
                }
                .setNegativeButton("Not now") { _, _ ->
                    onDenied()
                }
                .show()
        } else {
            launcher.launch(LocationHelper.LOCATION_PERMISSIONS)
        }
    }
}
