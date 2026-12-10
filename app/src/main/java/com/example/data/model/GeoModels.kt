package com.example.data.model

enum class SpeedPreset(val id: String, val speedKmh: Float) {
    WALK("walk", 5f),
    JOG("jog", 12f),
    BIKE("bike", 25f),
    CAR("car", 60f)
}

enum class MockSystemStatus {
    IDLE,
    SYSTEM_ACTIVE,
    LOCAL_SIMULATION
}

data class LatLngPoint(
    val latitude: Double,
    val longitude: Double
)

data class PermissionSnapshot(
    val hasFineLocation: Boolean = false,
    val hasNotification: Boolean = false,
    val hasMockAppOps: Boolean = false,
    val hasOverlay: Boolean = false
)

data class SpoofState(
    val isRunning: Boolean = false,
    val isPaused: Boolean = false,
    val systemStatus: MockSystemStatus = MockSystemStatus.IDLE,
    val latitude: Double = -6.175392,
    val longitude: Double = 106.827153,
    val altitudeMeters: Double = 14.0,
    val bearingDegrees: Float = 0f,
    val speedKmh: Float = 12f,
    val accuracyMeters: Float = 3.5f,
    val joystickX: Float = 0f,
    val joystickY: Float = 0f,
    val lockHeading: Boolean = false,
    val naturalDriftEnabled: Boolean = true,
    val isRoutePlaying: Boolean = false,
    val routePoints: List<LatLngPoint> = emptyList(),
    val routeTargetIndex: Int = 1,
    val routeLoop: Boolean = true,
    val floatingOverlayRequested: Boolean = false,
    val statusNote: String? = null
)

data class SearchPlaceResult(
    val displayName: String,
    val latitude: Double,
    val longitude: Double,
    val category: String
)
