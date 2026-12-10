package com.example.ui

import android.annotation.SuppressLint
import android.app.Application
import android.content.Context
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.LocationRepository
import com.example.data.local.GeoDriftDatabase
import com.example.data.local.LocationSpotEntity
import com.example.data.local.PreferencesManager
import com.example.data.model.LatLngPoint
import com.example.data.model.PermissionSnapshot
import com.example.data.model.SearchPlaceResult
import com.example.data.model.SpoofState
import com.example.data.remote.NominatimService
import com.example.location.LocationSpoofEngine
import com.example.location.MockPermissionHelper
import com.example.service.MockLocationService
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class MainTab {
    MAP_JOYSTICK,
    SAVED_SPOTS,
    SETUP_STATUS
}

data class MainUiState(
    val activeTab: MainTab = MainTab.MAP_JOYSTICK,
    val searchQuery: String = "",
    val isSearching: Boolean = false,
    val searchResults: List<SearchPlaceResult> = emptyList(),
    val searchError: String? = null,
    val joystickExpanded: Boolean = true,
    val routePanelExpanded: Boolean = false,
    val showCoordinateDialog: Boolean = false,
    val showSaveSpotDialog: Boolean = false,
    val showOverlayPermissionDialog: Boolean = false,
    val permissions: PermissionSnapshot = PermissionSnapshot(),
    val darkThemeEnabled: Boolean = true,
    val recenterTrigger: Long = 0L,
    val toastMessage: String? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext: Context = application.applicationContext
    private val repository: LocationRepository

    val spoofState: StateFlow<SpoofState> = LocationSpoofEngine.state

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    val savedSpots: StateFlow<List<LocationSpotEntity>>

    init {
        val db = GeoDriftDatabase.getInstance(appContext)
        val prefs = PreferencesManager(appContext)
        val api = NominatimService.create()
        repository = LocationRepository(db.locationSpotDao(), prefs, api)

        savedSpots = repository.allSpots.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        viewModelScope.launch {
            repository.ensureSeededPresets()
            val settings = repository.userSettings.first()
            LocationSpoofEngine.initializePosition(
                lat = settings.lastLatitude,
                lng = settings.lastLongitude,
                speedKmh = settings.speedKmh,
                naturalDrift = settings.naturalDriftEnabled
            )
            _uiState.update {
                it.copy(
                    darkThemeEnabled = settings.darkThemeEnabled,
                    recenterTrigger = System.currentTimeMillis()
                )
            }
            refreshPermissions()
        }
    }

    fun refreshPermissions() {
        _uiState.update {
            it.copy(permissions = MockPermissionHelper.snapshot(appContext))
        }
    }

    fun selectTab(tab: MainTab) {
        refreshPermissions()
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun toggleJoystickExpanded() {
        _uiState.update { it.copy(joystickExpanded = !it.joystickExpanded) }
    }

    fun toggleRoutePanel() {
        _uiState.update { it.copy(routePanelExpanded = !it.routePanelExpanded) }
    }

    fun toggleDarkTheme() {
        val next = !_uiState.value.darkThemeEnabled
        _uiState.update { it.copy(darkThemeEnabled = next) }
        viewModelScope.launch { repository.saveDarkTheme(next) }
    }

    fun setSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query, searchError = null) }
    }

    fun submitSearch() {
        val query = _uiState.value.searchQuery.trim()
        if (query.isEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSearching = true, searchError = null) }
            val result = repository.searchPlaces(query)
            result.onSuccess { places ->
                _uiState.update {
                    it.copy(
                        isSearching = false,
                        searchResults = places,
                        searchError = if (places.isEmpty()) "Lokasi tidak ditemukan" else null
                    )
                }
            }.onFailure {
                _uiState.update {
                    it.copy(
                        isSearching = false,
                        searchError = "Gagal mencari lokasi. Periksa koneksi atau masukkan format lat, lng."
                    )
                }
            }
        }
    }

    fun clearSearchResults() {
        _uiState.update { it.copy(searchQuery = "", searchResults = emptyList(), searchError = null) }
    }

    fun selectSearchResult(place: SearchPlaceResult) {
        teleportTo(place.latitude, place.longitude, label = place.displayName.substringBefore(","))
        clearSearchResults()
    }

    fun teleportTo(lat: Double, lng: Double, label: String? = null) {
        LocationSpoofEngine.teleportTo(lat, lng)
        _uiState.update {
            it.copy(
                activeTab = MainTab.MAP_JOYSTICK,
                recenterTrigger = System.currentTimeMillis()
            )
        }
        viewModelScope.launch {
            repository.saveLastCoordinates(lat, lng)
            if (label != null) {
                repository.recordTeleportHistory(lat, lng, label)
            }
        }
    }

    fun jumpToSavedSpot(spot: LocationSpotEntity) {
        LocationSpoofEngine.teleportTo(spot.latitude, spot.longitude)
        _uiState.update {
            it.copy(
                activeTab = MainTab.MAP_JOYSTICK,
                recenterTrigger = System.currentTimeMillis()
            )
        }
        viewModelScope.launch {
            repository.saveLastCoordinates(spot.latitude, spot.longitude)
            repository.touchSpot(spot)
        }
    }

    fun toggleSpotFavorite(spot: LocationSpotEntity) {
        viewModelScope.launch { repository.toggleFavorite(spot) }
    }

    fun deleteSpot(spot: LocationSpotEntity) {
        viewModelScope.launch { repository.deleteSpot(spot.id) }
    }

    fun saveCurrentSpot(name: String) {
        val current = spoofState.value
        viewModelScope.launch {
            repository.saveCustomSpot(name, current.latitude, current.longitude, isFavorite = true)
            _uiState.update {
                it.copy(
                    showSaveSpotDialog = false,
                    toastMessage = "Koordinat disematkan ke daftar"
                )
            }
        }
    }

    fun startOrStopSpoof() {
        if (spoofState.value.isRunning) {
            MockLocationService.stop(appContext)
            LocationSpoofEngine.stopEngine(appContext)
            val current = spoofState.value
            viewModelScope.launch {
                repository.saveLastCoordinates(current.latitude, current.longitude)
            }
        } else {
            if (MockPermissionHelper.hasAnyLocationPermission(appContext)) {
                MockLocationService.start(appContext)
            } else {
                LocationSpoofEngine.startEngine(appContext)
            }
            refreshPermissions()
        }
    }

    fun togglePauseSpoof() {
        LocationSpoofEngine.togglePaused()
    }

    fun updateJoystick(x: Float, y: Float) {
        LocationSpoofEngine.setJoystickVector(x, y)
    }

    fun setSpeedKmh(speedKmh: Float) {
        LocationSpoofEngine.setSpeedKmh(speedKmh)
        viewModelScope.launch { repository.saveSpeed(speedKmh) }
    }

    fun toggleLockHeading() {
        LocationSpoofEngine.setLockHeading(!spoofState.value.lockHeading)
    }

    fun toggleNaturalDrift() {
        val next = !spoofState.value.naturalDriftEnabled
        LocationSpoofEngine.setNaturalDrift(next)
        viewModelScope.launch { repository.saveNaturalDrift(next) }
    }

    fun toggleFloatingOverlay() {
        if (spoofState.value.floatingOverlayRequested) {
            MockLocationService.hideOverlay(appContext)
        } else {
            if (!MockPermissionHelper.hasAnyLocationPermission(appContext)) {
                _uiState.update { it.copy(toastMessage = "Berikan izin lokasi terlebih dahulu untuk mode Overlay") }
                return
            }
            if (Settings.canDrawOverlays(appContext)) {
                MockLocationService.showOverlay(appContext)
            } else {
                _uiState.update { it.copy(showOverlayPermissionDialog = true) }
            }
        }
    }

    fun dismissOverlayPermissionDialog() {
        _uiState.update { it.copy(showOverlayPermissionDialog = false) }
    }

    fun openCoordinateDialog(show: Boolean) {
        _uiState.update { it.copy(showCoordinateDialog = show) }
    }

    fun openSaveSpotDialog(show: Boolean) {
        _uiState.update { it.copy(showSaveSpotDialog = show) }
    }

    fun recenterMap() {
        _uiState.update { it.copy(recenterTrigger = System.currentTimeMillis()) }
    }

    fun addRouteWaypoint(lat: Double, lng: Double) {
        LocationSpoofEngine.addRouteWaypoint(LatLngPoint(lat, lng))
        _uiState.update {
            it.copy(
                routePanelExpanded = true,
                toastMessage = "Titik rute ditambahkan (${spoofState.value.routePoints.size} titik)"
            )
        }
    }

    fun toggleRoutePlayback() {
        if (!spoofState.value.isRunning) {
            if (MockPermissionHelper.hasAnyLocationPermission(appContext)) {
                MockLocationService.start(appContext)
            } else {
                LocationSpoofEngine.startEngine(appContext)
            }
        }
        LocationSpoofEngine.toggleRoutePlayback()
    }

    fun clearRoute() {
        LocationSpoofEngine.clearRoute()
    }

    fun toggleRouteLoop() {
        LocationSpoofEngine.setRouteLoop(!spoofState.value.routeLoop)
    }

    @SuppressLint("MissingPermission")
    fun snapToRealDeviceLocation() {
        refreshPermissions()
        if (!_uiState.value.permissions.hasFineLocation) {
            _uiState.update { it.copy(toastMessage = "Berikan izin lokasi perangkat terlebih dahulu") }
            return
        }
        val client = LocationServices.getFusedLocationProviderClient(appContext)
        client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
            .addOnSuccessListener { loc ->
                if (loc != null) {
                    teleportTo(loc.latitude, loc.longitude)
                } else {
                    _uiState.update { it.copy(toastMessage = "Lokasi asli belum tersedia di perangkat") }
                }
            }
            .addOnFailureListener {
                _uiState.update { it.copy(toastMessage = "Gagal membaca GPS perangkat") }
            }
    }

    fun consumeToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }
}
