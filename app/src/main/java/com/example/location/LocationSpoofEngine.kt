package com.example.location

import android.annotation.SuppressLint
import android.content.Context
import android.location.Criteria
import android.location.Location
import android.location.LocationManager
import android.location.provider.ProviderProperties
import android.os.Build
import android.os.SystemClock
import com.example.data.model.LatLngPoint
import com.example.data.model.MockSystemStatus
import com.example.data.model.SpoofState
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.hypot
import kotlin.random.Random

object LocationSpoofEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val _state = MutableStateFlow(SpoofState())
    val state: StateFlow<SpoofState> = _state.asStateFlow()

    private var tickJob: Job? = null
    private var locationManager: LocationManager? = null
    private var fusedClient: FusedLocationProviderClient? = null
    private var providersRegistered = false
    private var fusedMockModeActive = false
    private var lastAppOpsCheckMs = 0L

    fun initializePosition(lat: Double, lng: Double, speedKmh: Float, naturalDrift: Boolean) {
        if (_state.value.isRunning) return
        _state.update {
            it.copy(
                latitude = lat,
                longitude = lng,
                speedKmh = speedKmh,
                naturalDriftEnabled = naturalDrift
            )
        }
    }

    fun teleportTo(lat: Double, lng: Double) {
        _state.update {
            it.copy(
                latitude = lat.coerceIn(-85.05, 85.05),
                longitude = lng.coerceIn(-180.0, 180.0)
            )
        }
    }

    fun setJoystickVector(x: Float, y: Float) {
        val mag = hypot(x, y)
        val clampedX = if (mag > 1f) x / mag else x
        val clampedY = if (mag > 1f) y / mag else y
        val newBearing = if (mag > 0.08f) {
            GeoMath.joystickToBearing(clampedX, clampedY)
        } else {
            _state.value.bearingDegrees
        }
        _state.update {
            it.copy(
                joystickX = clampedX,
                joystickY = clampedY,
                bearingDegrees = newBearing
            )
        }
    }

    fun setSpeedKmh(speedKmh: Float) {
        _state.update { it.copy(speedKmh = speedKmh.coerceIn(1f, 180f)) }
    }

    fun setLockHeading(locked: Boolean) {
        _state.update { it.copy(lockHeading = locked) }
    }

    fun setNaturalDrift(enabled: Boolean) {
        _state.update { it.copy(naturalDriftEnabled = enabled) }
    }

    fun setFloatingOverlayRequested(requested: Boolean) {
        _state.update { it.copy(floatingOverlayRequested = requested) }
    }

    fun addRouteWaypoint(point: LatLngPoint) {
        _state.update { current ->
            val updated = if (current.routePoints.isEmpty()) {
                listOf(LatLngPoint(current.latitude, current.longitude), point)
            } else {
                current.routePoints + point
            }
            current.copy(routePoints = updated)
        }
    }

    fun clearRoute() {
        _state.update {
            it.copy(
                isRoutePlaying = false,
                routePoints = emptyList(),
                routeTargetIndex = 1
            )
        }
    }

    fun setRouteLoop(loop: Boolean) {
        _state.update { it.copy(routeLoop = loop) }
    }

    fun toggleRoutePlayback() {
        _state.update { current ->
            if (current.routePoints.size < 2) {
                current.copy(isRoutePlaying = false)
            } else {
                val nextPlaying = !current.isRoutePlaying
                val startPoint = if (nextPlaying && current.routeTargetIndex == 0) {
                    current.routePoints.first()
                } else {
                    LatLngPoint(current.latitude, current.longitude)
                }
                current.copy(
                    isRoutePlaying = nextPlaying,
                    latitude = startPoint.latitude,
                    longitude = startPoint.longitude,
                    routeTargetIndex = if (nextPlaying && current.routeTargetIndex >= current.routePoints.size) 1 else current.routeTargetIndex
                )
            }
        }
    }

    fun togglePaused() {
        _state.update { it.copy(isPaused = !it.isPaused) }
    }

    fun startEngine(context: Context) {
        val appContext = context.applicationContext
        if (locationManager == null) {
            locationManager = appContext.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        }
        if (fusedClient == null) {
            fusedClient = LocationServices.getFusedLocationProviderClient(appContext)
        }

        val systemAuthorized = setupMockProviders(appContext)
        _state.update {
            it.copy(
                isRunning = true,
                isPaused = false,
                systemStatus = if (systemAuthorized) MockSystemStatus.SYSTEM_ACTIVE else MockSystemStatus.LOCAL_SIMULATION,
                statusNote = if (systemAuthorized) {
                    null
                } else {
                    "Mode Simulasi Lokal aktif. Aktifkan Mock Location di Opsi Pengembang atau via ADB agar terdeteksi oleh aplikasi lain."
                }
            )
        }

        if (tickJob?.isActive == true) return
        tickJob = scope.launch {
            var lastTickNs = SystemClock.elapsedRealtimeNanos()
            while (isActive && _state.value.isRunning) {
                val nowNs = SystemClock.elapsedRealtimeNanos()
                val dtSec = ((nowNs - lastTickNs) / 1_000_000_000.0).coerceIn(0.02, 0.5)
                lastTickNs = nowNs

                val current = _state.value
                if (!current.isPaused) {
                    advancePosition(current, dtSec)
                }

                // Periodically re-check if Mock Location AppOps authorization changed while running
                val nowMs = System.currentTimeMillis()
                if (nowMs - lastAppOpsCheckMs > 2000L) {
                    lastAppOpsCheckMs = nowMs
                    val permitted = MockPermissionHelper.hasMockLocationPermission(appContext)
                    if (permitted && _state.value.systemStatus != MockSystemStatus.SYSTEM_ACTIVE) {
                        val ok = setupMockProviders(appContext)
                        if (ok) {
                            _state.update {
                                it.copy(
                                    systemStatus = MockSystemStatus.SYSTEM_ACTIVE,
                                    statusNote = null
                                )
                            }
                        }
                    } else if (!permitted && _state.value.systemStatus == MockSystemStatus.SYSTEM_ACTIVE) {
                        providersRegistered = false
                        fusedMockModeActive = false
                        _state.update {
                            it.copy(systemStatus = MockSystemStatus.LOCAL_SIMULATION)
                        }
                    }
                }

                if (_state.value.systemStatus == MockSystemStatus.SYSTEM_ACTIVE) {
                    pushMockLocationToOs(appContext, _state.value)
                }

                delay(100L)
            }
        }
    }

    fun stopEngine(context: Context) {
        tickJob?.cancel()
        tickJob = null
        teardownMockProviders()
        _state.update {
            it.copy(
                isRunning = false,
                isPaused = false,
                isRoutePlaying = false,
                joystickX = 0f,
                joystickY = 0f,
                lockHeading = false,
                floatingOverlayRequested = false,
                systemStatus = MockSystemStatus.IDLE,
                statusNote = null
            )
        }
    }

    private fun advancePosition(current: SpoofState, dtSec: Double) {
        val joyMag = hypot(current.joystickX, current.joystickY).coerceIn(0f, 1f)
        val speedMps = (current.speedKmh / 3.6)

        if (joyMag > 0.08f) {
            val bearing = GeoMath.joystickToBearing(current.joystickX, current.joystickY)
            val dist = speedMps * dtSec * joyMag
            val next = GeoMath.moveByMeters(current.latitude, current.longitude, dist, bearing)
            _state.update {
                it.copy(
                    latitude = next.latitude,
                    longitude = next.longitude,
                    bearingDegrees = bearing
                )
            }
        } else if (current.lockHeading) {
            val dist = speedMps * dtSec
            val next = GeoMath.moveByMeters(
                current.latitude,
                current.longitude,
                dist,
                current.bearingDegrees
            )
            _state.update {
                it.copy(
                    latitude = next.latitude,
                    longitude = next.longitude
                )
            }
        } else if (current.isRoutePlaying && current.routePoints.size >= 2) {
            val idx = current.routeTargetIndex.coerceIn(0, current.routePoints.lastIndex)
            val here = LatLngPoint(current.latitude, current.longitude)
            val target = current.routePoints[idx]
            val distToTarget = GeoMath.distanceMetersBetween(here, target)
            val stepDist = speedMps * dtSec
            val bearing = GeoMath.bearingBetween(here, target)

            if (distToTarget <= stepDist) {
                val nextIdx = idx + 1
                if (nextIdx >= current.routePoints.size) {
                    if (current.routeLoop) {
                        _state.update {
                            it.copy(
                                latitude = target.latitude,
                                longitude = target.longitude,
                                bearingDegrees = bearing,
                                routeTargetIndex = 0
                            )
                        }
                    } else {
                        _state.update {
                            it.copy(
                                latitude = target.latitude,
                                longitude = target.longitude,
                                bearingDegrees = bearing,
                                isRoutePlaying = false
                            )
                        }
                    }
                } else {
                    _state.update {
                        it.copy(
                            latitude = target.latitude,
                            longitude = target.longitude,
                            bearingDegrees = bearing,
                            routeTargetIndex = nextIdx
                        )
                    }
                }
            } else {
                val next = GeoMath.moveByMeters(here.latitude, here.longitude, stepDist, bearing)
                _state.update {
                    it.copy(
                        latitude = next.latitude,
                        longitude = next.longitude,
                        bearingDegrees = bearing
                    )
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun setupMockProviders(context: Context): Boolean {
        if (!MockPermissionHelper.hasMockLocationPermission(context)) {
            return false
        }
        val lm = locationManager ?: return false
        return try {
            registerProvider(lm, LocationManager.GPS_PROVIDER)
            registerProvider(lm, LocationManager.NETWORK_PROVIDER)
            providersRegistered = true

            try {
                fusedClient?.setMockMode(true)?.addOnSuccessListener {
                    fusedMockModeActive = true
                }?.addOnFailureListener {
                    fusedMockModeActive = false
                }
            } catch (_: SecurityException) {
                fusedMockModeActive = false
            }
            true
        } catch (_: SecurityException) {
            providersRegistered = false
            false
        } catch (_: Exception) {
            providersRegistered = false
            false
        }
    }

    @Suppress("DEPRECATION")
    private fun registerProvider(lm: LocationManager, providerName: String) {
        try {
            lm.removeTestProvider(providerName)
        } catch (_: Exception) {
            // Provider was not registered yet
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val properties = ProviderProperties.Builder()
                .setHasAltitudeSupport(true)
                .setHasBearingSupport(true)
                .setHasSpeedSupport(true)
                .setPowerUsage(ProviderProperties.POWER_USAGE_LOW)
                .setAccuracy(ProviderProperties.ACCURACY_FINE)
                .build()
            lm.addTestProvider(providerName, properties)
        } else {
            lm.addTestProvider(
                providerName,
                false,
                false,
                false,
                false,
                true,
                true,
                true,
                Criteria.POWER_LOW,
                Criteria.ACCURACY_FINE
            )
        }
        lm.setTestProviderEnabled(providerName, true)
    }

    @SuppressLint("MissingPermission")
    private fun pushMockLocationToOs(context: Context, spoof: SpoofState) {
        val lm = locationManager ?: return
        if (!providersRegistered) {
            if (!setupMockProviders(context)) return
        }

        val jitterLat = if (spoof.naturalDriftEnabled) {
            (Random.nextDouble(-0.35, 0.35)) / 111_111.0
        } else 0.0
        val jitterLng = if (spoof.naturalDriftEnabled) {
            (Random.nextDouble(-0.35, 0.35)) / 111_111.0
        } else 0.0

        val isMoving = hypot(spoof.joystickX, spoof.joystickY) > 0.08f ||
            spoof.lockHeading ||
            spoof.isRoutePlaying
        val speedMps = if (isMoving && !spoof.isPaused) spoof.speedKmh / 3.6f else 0f

        listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER).forEach { provider ->
            val loc = Location(provider).apply {
                latitude = spoof.latitude + jitterLat
                longitude = spoof.longitude + jitterLng
                altitude = spoof.altitudeMeters
                accuracy = spoof.accuracyMeters
                bearing = spoof.bearingDegrees
                speed = speedMps
                time = System.currentTimeMillis()
                elapsedRealtimeNanos = SystemClock.elapsedRealtimeNanos()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    bearingAccuracyDegrees = 3.0f
                    speedAccuracyMetersPerSecond = 0.5f
                    verticalAccuracyMeters = 2.0f
                }
            }
            try {
                lm.setTestProviderLocation(provider, loc)
            } catch (_: SecurityException) {
                providersRegistered = false
                _state.update { it.copy(systemStatus = MockSystemStatus.LOCAL_SIMULATION) }
            } catch (_: Exception) {
                // Ignore transient provider state errors
            }

            if (provider == LocationManager.GPS_PROVIDER && fusedMockModeActive) {
                try {
                    fusedClient?.setMockLocation(loc)
                } catch (_: SecurityException) {
                    fusedMockModeActive = false
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun teardownMockProviders() {
        val lm = locationManager
        if (lm != null && providersRegistered) {
            listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER).forEach { provider ->
                try {
                    lm.setTestProviderEnabled(provider, false)
                    lm.removeTestProvider(provider)
                } catch (_: Exception) {
                }
            }
        }
        providersRegistered = false

        if (fusedMockModeActive) {
            try {
                fusedClient?.setMockMode(false)
            } catch (_: Exception) {
            }
            fusedMockModeActive = false
        }
    }
}
