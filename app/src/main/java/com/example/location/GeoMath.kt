package com.example.location

import com.example.data.model.LatLngPoint
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

object GeoMath {
    private const val EARTH_RADIUS_METERS = 6_371_000.0

    fun moveByMeters(
        lat: Double,
        lng: Double,
        distanceMeters: Double,
        bearingDegrees: Float
    ): LatLngPoint {
        if (distanceMeters <= 0.0) return LatLngPoint(lat, lng)
        val angularDist = distanceMeters / EARTH_RADIUS_METERS
        val bearingRad = Math.toRadians(bearingDegrees.toDouble())
        val lat1 = Math.toRadians(lat)
        val lng1 = Math.toRadians(lng)

        val sinLat1 = sin(lat1)
        val cosLat1 = cos(lat1)
        val sinAd = sin(angularDist)
        val cosAd = cos(angularDist)

        val lat2 = asin(
            (sinLat1 * cosAd + cosLat1 * sinAd * cos(bearingRad)).coerceIn(-1.0, 1.0)
        )
        val lng2 = lng1 + atan2(
            sin(bearingRad) * sinAd * cosLat1,
            cosAd - sinLat1 * sin(lat2)
        )

        val normLng = ((Math.toDegrees(lng2) + 540.0) % 360.0) - 180.0
        return LatLngPoint(
            latitude = Math.toDegrees(lat2).coerceIn(-85.05, 85.05),
            longitude = normLng
        )
    }

    fun distanceMetersBetween(a: LatLngPoint, b: LatLngPoint): Double {
        val dLat = Math.toRadians(b.latitude - a.latitude)
        val dLng = Math.toRadians(b.longitude - a.longitude)
        val lat1 = Math.toRadians(a.latitude)
        val lat2 = Math.toRadians(b.latitude)

        val h = sin(dLat / 2) * sin(dLat / 2) +
            cos(lat1) * cos(lat2) * sin(dLng / 2) * sin(dLng / 2)
        return 2.0 * EARTH_RADIUS_METERS * asin(sqrt(h.coerceIn(0.0, 1.0)))
    }

    fun bearingBetween(a: LatLngPoint, b: LatLngPoint): Float {
        val lat1 = Math.toRadians(a.latitude)
        val lat2 = Math.toRadians(b.latitude)
        val dLng = Math.toRadians(b.longitude - a.longitude)
        val y = sin(dLng) * cos(lat2)
        val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(dLng)
        val deg = (Math.toDegrees(atan2(y, x)) + 360.0) % 360.0
        return deg.toFloat()
    }

    /**
     * Converts joystick normalized vector (x right +, y down + in screen coords)
     * into compass bearing in degrees [0, 360) where 0 = North (up: y < 0).
     */
    fun joystickToBearing(jx: Float, jy: Float): Float {
        // Screen y is negative when pushing Up (North)
        val rad = atan2(jx.toDouble(), (-jy).toDouble())
        val deg = (rad * 180.0 / PI + 360.0) % 360.0
        return deg.toFloat()
    }

    fun formatCoord(value: Double): String = String.format(java.util.Locale.US, "%.6f", value)

    fun parseCoordinates(input: String): LatLngPoint? {
        val cleaned = input.trim().replace(";", ",").replace("\\s+".toRegex(), " ")
        val parts = if (cleaned.contains(",")) {
            cleaned.split(",").map { it.trim() }
        } else {
            cleaned.split(" ").map { it.trim() }
        }
        if (parts.size != 2) return null
        val lat = parts[0].toDoubleOrNull() ?: return null
        val lng = parts[1].toDoubleOrNull() ?: return null
        if (lat !in -90.0..90.0 || lng !in -180.0..180.0) return null
        return LatLngPoint(lat, lng)
    }
}
