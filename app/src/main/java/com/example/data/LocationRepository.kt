package com.example.data

import com.example.data.local.GeoDriftDatabase
import com.example.data.local.LocationSpotDao
import com.example.data.local.LocationSpotEntity
import com.example.data.local.PreferencesManager
import com.example.data.local.UserSettings
import com.example.data.model.SearchPlaceResult
import com.example.data.remote.NominatimService
import com.example.location.GeoMath
import kotlinx.coroutines.flow.Flow

class LocationRepository(
    private val spotDao: LocationSpotDao,
    private val preferencesManager: PreferencesManager,
    private val nominatimService: NominatimService
) {
    val allSpots: Flow<List<LocationSpotEntity>> = spotDao.observeAllSpots()
    val userSettings: Flow<UserSettings> = preferencesManager.settingsFlow

    suspend fun ensureSeededPresets() {
        if (spotDao.countSpots() == 0) {
            spotDao.insertAll(GeoDriftDatabase.defaultPresets)
        }
    }

    suspend fun saveCustomSpot(name: String, lat: Double, lng: Double, isFavorite: Boolean = true) {
        val subtitle = "${GeoMath.formatCoord(lat)}, ${GeoMath.formatCoord(lng)}"
        spotDao.insertSpot(
            LocationSpotEntity(
                name = name.trim().ifEmpty { "Titik Koordinat" },
                subtitle = subtitle,
                latitude = lat,
                longitude = lng,
                isPreset = false,
                isFavorite = isFavorite,
                lastUsedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun recordTeleportHistory(lat: Double, lng: Double, label: String? = null) {
        val coordText = "${GeoMath.formatCoord(lat)}, ${GeoMath.formatCoord(lng)}"
        spotDao.insertSpot(
            LocationSpotEntity(
                name = label?.takeIf { it.isNotBlank() } ?: "Teleportasi Cepat",
                subtitle = coordText,
                latitude = lat,
                longitude = lng,
                isPreset = false,
                isFavorite = false,
                lastUsedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun toggleFavorite(spot: LocationSpotEntity) {
        spotDao.updateFavorite(spot.id, !spot.isFavorite)
    }

    suspend fun touchSpot(spot: LocationSpotEntity) {
        spotDao.touchLastUsed(spot.id, System.currentTimeMillis())
    }

    suspend fun deleteSpot(spotId: Int) {
        spotDao.deleteById(spotId)
    }

    suspend fun saveLastCoordinates(lat: Double, lng: Double) {
        preferencesManager.saveLastCoordinates(lat, lng)
    }

    suspend fun saveSpeed(speedKmh: Float) {
        preferencesManager.saveSpeed(speedKmh)
    }

    suspend fun saveNaturalDrift(enabled: Boolean) {
        preferencesManager.saveNaturalDrift(enabled)
    }

    suspend fun saveDarkTheme(enabled: Boolean) {
        preferencesManager.saveDarkTheme(enabled)
    }

    suspend fun searchPlaces(query: String): Result<List<SearchPlaceResult>> {
        val directCoords = GeoMath.parseCoordinates(query)
        if (directCoords != null) {
            return Result.success(
                listOf(
                    SearchPlaceResult(
                        displayName = "Koordinat Langsung (${GeoMath.formatCoord(directCoords.latitude)}, ${GeoMath.formatCoord(directCoords.longitude)})",
                        latitude = directCoords.latitude,
                        longitude = directCoords.longitude,
                        category = "Koordinat"
                    )
                )
            )
        }
        return runCatching {
            nominatimService.searchPlaces(query.trim()).mapNotNull { dto ->
                val lat = dto.lat.toDoubleOrNull() ?: return@mapNotNull null
                val lng = dto.lon.toDoubleOrNull() ?: return@mapNotNull null
                SearchPlaceResult(
                    displayName = dto.displayName,
                    latitude = lat,
                    longitude = lng,
                    category = dto.type?.replaceFirstChar { it.uppercase() } ?: "Lokasi"
                )
            }
        }
    }
}
