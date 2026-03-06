package com.scentsafe.android.viewmodel

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.os.Looper
import androidx.core.content.ContextCompat
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.google.android.gms.location.*

class DrivingMonitor(private val context: Context) {

    private val _isMonitoring = MutableLiveData(false)
    val isMonitoring: LiveData<Boolean> = _isMonitoring

    private val _isDriving = MutableLiveData(false)
    val isDriving: LiveData<Boolean> = _isDriving

    private var fusedLocationClient: FusedLocationProviderClient? = null
    private var locationCallback: LocationCallback? = null
    private var lastLocation: Location? = null
    private var lastMoveTime = System.currentTimeMillis()
    private var checkRunnable: Runnable? = null

    private val timeoutIntervalMs = 10 * 60 * 1000L
    private val movementThresholdMeters = 30f

    var onStopRecording: (() -> Unit)? = null

    private val handler = android.os.Handler(Looper.getMainLooper())

    fun startMonitoring() {
        if (_isMonitoring.value == true) return

        if (!hasLocationPermission()) return

        _isMonitoring.postValue(true)
        lastMoveTime = System.currentTimeMillis()

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)

        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 5000L)
            .setMinUpdateDistanceMeters(10f)
            .build()

        locationCallback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                result.lastLocation?.let { handleLocationUpdate(it) }
            }
        }

        try {
            fusedLocationClient?.requestLocationUpdates(request, locationCallback!!, Looper.getMainLooper())
        } catch (e: SecurityException) {
            e.printStackTrace()
        }

        startTimeoutCheck()
    }

    fun stopMonitoring() {
        if (_isMonitoring.value != true) return
        locationCallback?.let { fusedLocationClient?.removeLocationUpdates(it) }
        checkRunnable?.let { handler.removeCallbacks(it) }
        lastLocation = null
        _isMonitoring.postValue(false)
    }

    private fun startTimeoutCheck() {
        checkRunnable = object : Runnable {
            override fun run() {
                val elapsed = System.currentTimeMillis() - lastMoveTime
                if (elapsed >= timeoutIntervalMs) {
                    _isDriving.postValue(false)
                    onStopRecording?.invoke()
                    stopMonitoring()
                } else {
                    handler.postDelayed(this, 30_000L)
                }
            }
        }
        handler.postDelayed(checkRunnable!!, 30_000L)
    }

    private fun handleLocationUpdate(location: Location) {
        val previous = lastLocation
        if (previous == null) {
            lastLocation = location
            lastMoveTime = System.currentTimeMillis()
            _isDriving.postValue(true)
            return
        }

        val distance = location.distanceTo(previous)
        if (distance > movementThresholdMeters) {
            lastMoveTime = System.currentTimeMillis()
            lastLocation = location
            _isDriving.postValue(true)
        }
    }

    private fun hasLocationPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
}
