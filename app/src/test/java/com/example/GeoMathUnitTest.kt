package com.example

import com.example.data.model.LatLngPoint
import com.example.location.GeoMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GeoMathUnitTest {

    @Test
    fun joystickUp_mapsToNorthZeroDegrees() {
        val bearing = GeoMath.joystickToBearing(0f, -1f)
        assertEquals(0f, bearing, 0.5f)
    }

    @Test
    fun joystickRight_mapsToEastNinetyDegrees() {
        val bearing = GeoMath.joystickToBearing(1f, 0f)
        assertEquals(90f, bearing, 0.5f)
    }

    @Test
    fun moveByMeters_northIncreasesLatitude() {
        val startLat = -6.175392
        val startLng = 106.827153
        val moved = GeoMath.moveByMeters(startLat, startLng, 100.0, 0f)
        assertTrue(moved.latitude > startLat)
        assertEquals(startLng, moved.longitude, 0.0001)
        val dist = GeoMath.distanceMetersBetween(
            LatLngPoint(startLat, startLng),
            moved
        )
        assertEquals(100.0, dist, 1.0)
    }

    @Test
    fun parseCoordinates_handlesCommaAndSpace() {
        val commaParsed = GeoMath.parseCoordinates("-6.175392, 106.827153")
        assertNotNull(commaParsed)
        assertEquals(-6.175392, commaParsed!!.latitude, 1e-6)
        assertEquals(106.827153, commaParsed.longitude, 1e-6)

        val spaceParsed = GeoMath.parseCoordinates("35.659494 139.700553")
        assertNotNull(spaceParsed)

        assertNull(GeoMath.parseCoordinates("95.0, 106.8"))
        assertNull(GeoMath.parseCoordinates("Monas Jakarta"))
    }
}
