package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.geoDriftDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "geodrift_prefs"
)

data class UserSettings(
    val lastLatitude: Double = -6.175392,
    val lastLongitude: Double = 106.827153,
    val speedKmh: Float = 12f,
    val altitudeMeters: Double = 14.0,
    val naturalDriftEnabled: Boolean = true,
    val darkThemeEnabled: Boolean = true
)

class PreferencesManager(private val context: Context) {
    private object Keys {
        val LAST_LAT = doublePreferencesKey("last_lat")
        val LAST_LNG = doublePreferencesKey("last_lng")
        val SPEED_KMH = floatPreferencesKey("speed_kmh")
        val ALTITUDE_M = doublePreferencesKey("altitude_m")
        val NATURAL_DRIFT = booleanPreferencesKey("natural_drift")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
    }

    val settingsFlow: Flow<UserSettings> = context.geoDriftDataStore.data.map { prefs ->
        UserSettings(
            lastLatitude = prefs[Keys.LAST_LAT] ?: -6.175392,
            lastLongitude = prefs[Keys.LAST_LNG] ?: 106.827153,
            speedKmh = prefs[Keys.SPEED_KMH] ?: 12f,
            altitudeMeters = prefs[Keys.ALTITUDE_M] ?: 14.0,
            naturalDriftEnabled = prefs[Keys.NATURAL_DRIFT] ?: true,
            darkThemeEnabled = prefs[Keys.DARK_THEME] ?: true
        )
    }

    suspend fun saveLastCoordinates(lat: Double, lng: Double) {
        context.geoDriftDataStore.edit { prefs ->
            prefs[Keys.LAST_LAT] = lat
            prefs[Keys.LAST_LNG] = lng
        }
    }

    suspend fun saveSpeed(speedKmh: Float) {
        context.geoDriftDataStore.edit { prefs ->
            prefs[Keys.SPEED_KMH] = speedKmh
        }
    }

    suspend fun saveNaturalDrift(enabled: Boolean) {
        context.geoDriftDataStore.edit { prefs ->
            prefs[Keys.NATURAL_DRIFT] = enabled
        }
    }

    suspend fun saveDarkTheme(enabled: Boolean) {
        context.geoDriftDataStore.edit { prefs ->
            prefs[Keys.DARK_THEME] = enabled
        }
    }
}
