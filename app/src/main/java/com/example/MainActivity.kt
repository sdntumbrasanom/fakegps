package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.location.MockPermissionHelper
import com.example.ui.MainTab
import com.example.ui.MainViewModel
import com.example.ui.components.CoordinateInputDialog
import com.example.ui.components.OverlayPermissionDialog
import com.example.ui.components.SaveSpotDialog
import com.example.ui.screens.MapJoystickScreen
import com.example.ui.screens.SavedLocationsScreen
import com.example.ui.screens.SetupStatusScreen
import com.example.ui.theme.GeoDriftTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GeoDriftApp()
        }
    }
}

@Composable
fun GeoDriftApp(viewModel: MainViewModel = viewModel()) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val spoofState by viewModel.spoofState.collectAsStateWithLifecycle()
    val savedSpots by viewModel.savedSpots.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val locationPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.refreshPermissions()
        scope.launch {
            snackbarHostState.showSnackbar(
                if (granted) "Izin lokasi perangkat diberikan" else "Izin lokasi perangkat ditolak"
            )
        }
    }

    val notificationPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.refreshPermissions()
        scope.launch {
            snackbarHostState.showSnackbar(
                if (granted) "Izin notifikasi diberikan" else "Izin notifikasi ditolak"
            )
        }
    }

    val startSpoofPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        viewModel.refreshPermissions()
        val locGranted = results[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            results[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (locGranted) {
            viewModel.startOrStopSpoof()
        } else {
            scope.launch {
                snackbarHostState.showSnackbar(
                    "Izin lokasi diperlukan agar layanan GPS dapat berjalan di latar belakang."
                )
            }
        }
    }

    // Re-check permissions whenever returning from Android Settings (Developer Options / Overlay)
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(uiState.toastMessage) {
        val msg = uiState.toastMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeToast()
        }
    }

    // Ensure system Back button returns from secondary tabs to Map & Joystick screen
    if (uiState.activeTab != MainTab.MAP_JOYSTICK) {
        BackHandler {
            viewModel.selectTab(MainTab.MAP_JOYSTICK)
        }
    }

    GeoDriftTheme(darkTheme = uiState.darkThemeEnabled) {
        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                NavigationBar {
                    NavigationBarItem(
                        selected = uiState.activeTab == MainTab.MAP_JOYSTICK,
                        onClick = { viewModel.selectTab(MainTab.MAP_JOYSTICK) },
                        icon = {
                            Icon(
                                imageVector = if (uiState.activeTab == MainTab.MAP_JOYSTICK) {
                                    Icons.Filled.Explore
                                } else {
                                    Icons.Outlined.Explore
                                },
                                contentDescription = stringResource(R.string.tab_map_joystick)
                            )
                        },
                        label = { Text(stringResource(R.string.tab_map_joystick)) },
                        modifier = Modifier.testTag("nav_tab_map")
                    )
                    NavigationBarItem(
                        selected = uiState.activeTab == MainTab.SAVED_SPOTS,
                        onClick = { viewModel.selectTab(MainTab.SAVED_SPOTS) },
                        icon = {
                            Icon(
                                imageVector = if (uiState.activeTab == MainTab.SAVED_SPOTS) {
                                    Icons.Filled.Bookmarks
                                } else {
                                    Icons.Outlined.Bookmarks
                                },
                                contentDescription = stringResource(R.string.tab_locations)
                            )
                        },
                        label = { Text(stringResource(R.string.tab_locations)) },
                        modifier = Modifier.testTag("nav_tab_saved")
                    )
                    NavigationBarItem(
                        selected = uiState.activeTab == MainTab.SETUP_STATUS,
                        onClick = { viewModel.selectTab(MainTab.SETUP_STATUS) },
                        icon = {
                            Icon(
                                imageVector = if (uiState.activeTab == MainTab.SETUP_STATUS) {
                                    Icons.Filled.Tune
                                } else {
                                    Icons.Outlined.Tune
                                },
                                contentDescription = stringResource(R.string.tab_setup)
                            )
                        },
                        label = { Text(stringResource(R.string.tab_setup)) },
                        modifier = Modifier.testTag("nav_tab_setup")
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when (uiState.activeTab) {
                    MainTab.MAP_JOYSTICK -> {
                        MapJoystickScreen(
                            uiState = uiState,
                            spoofState = spoofState,
                            onSearchQueryChange = viewModel::setSearchQuery,
                            onSearchSubmit = viewModel::submitSearch,
                            onClearSearch = viewModel::clearSearchResults,
                            onSelectSearchResult = viewModel::selectSearchResult,
                            onMapTap = { lat, lng -> viewModel.teleportTo(lat, lng) },
                            onMapLongPress = viewModel::addRouteWaypoint,
                            onRecenter = viewModel::recenterMap,
                            onSnapRealGps = {
                                if (!uiState.permissions.hasFineLocation) {
                                    locationPermLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                                } else {
                                    viewModel.snapToRealDeviceLocation()
                                }
                            },
                            onOpenCoordsDialog = { viewModel.openCoordinateDialog(true) },
                            onOpenSaveSpotDialog = { viewModel.openSaveSpotDialog(true) },
                            onOpenSetupTab = { viewModel.selectTab(MainTab.SETUP_STATUS) },
                            onToggleSpoof = {
                                if (!spoofState.isRunning) {
                                    val permsToRequest = buildList {
                                        if (!uiState.permissions.hasFineLocation) {
                                            add(Manifest.permission.ACCESS_FINE_LOCATION)
                                            add(Manifest.permission.ACCESS_COARSE_LOCATION)
                                        }
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !uiState.permissions.hasNotification) {
                                            add(Manifest.permission.POST_NOTIFICATIONS)
                                        }
                                    }
                                    if (permsToRequest.isNotEmpty() && !uiState.permissions.hasFineLocation) {
                                        startSpoofPermLauncher.launch(permsToRequest.toTypedArray())
                                    } else {
                                        if (permsToRequest.isNotEmpty()) {
                                            notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        }
                                        viewModel.startOrStopSpoof()
                                    }
                                } else {
                                    viewModel.startOrStopSpoof()
                                }
                            },
                            onTogglePause = viewModel::togglePauseSpoof,
                            onJoystickChange = viewModel::updateJoystick,
                            onSpeedChange = viewModel::setSpeedKmh,
                            onToggleLockHeading = viewModel::toggleLockHeading,
                            onToggleFloatingOverlay = viewModel::toggleFloatingOverlay,
                            onToggleJoystickExpanded = viewModel::toggleJoystickExpanded,
                            onToggleRoutePanel = viewModel::toggleRoutePanel,
                            onToggleRoutePlayback = viewModel::toggleRoutePlayback,
                            onClearRoute = viewModel::clearRoute,
                            onToggleRouteLoop = viewModel::toggleRouteLoop
                        )
                    }

                    MainTab.SAVED_SPOTS -> {
                        SavedLocationsScreen(
                            spots = savedSpots,
                            currentLat = spoofState.latitude,
                            currentLng = spoofState.longitude,
                            onJumpToSpot = viewModel::jumpToSavedSpot,
                            onToggleFavorite = viewModel::toggleSpotFavorite,
                            onDeleteSpot = viewModel::deleteSpot,
                            onSaveCurrentClick = { viewModel.openSaveSpotDialog(true) }
                        )
                    }

                    MainTab.SETUP_STATUS -> {
                        SetupStatusScreen(
                            permissions = uiState.permissions,
                            naturalDriftEnabled = spoofState.naturalDriftEnabled,
                            darkThemeEnabled = uiState.darkThemeEnabled,
                            onRequestLocation = {
                                locationPermLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                            },
                            onRequestNotification = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            },
                            onOpenDevOptions = {
                                val openedDev = MockPermissionHelper.openDeveloperSettings(context)
                                if (!openedDev) {
                                    scope.launch {
                                        snackbarHostState.showSnackbar(
                                            "Opsi Pengembang belum aktif. Ketuk 'Nomor Versi / Build Number' 7x di Tentang Ponsel."
                                        )
                                    }
                                }
                            },
                            onCopyAdbCommand = {
                                MockPermissionHelper.copyAdbCommand(context)
                                scope.launch {
                                    snackbarHostState.showSnackbar("Perintah ADB disalin ke clipboard")
                                }
                            },
                            onOpenOverlaySettings = {
                                MockPermissionHelper.openOverlaySettings(context)
                            },
                            onToggleNaturalDrift = viewModel::toggleNaturalDrift,
                            onToggleDarkTheme = viewModel::toggleDarkTheme
                        )
                    }
                }
            }
        }

        if (uiState.showCoordinateDialog) {
            CoordinateInputDialog(
                initialLat = spoofState.latitude,
                initialLng = spoofState.longitude,
                onConfirm = { lat, lng ->
                    viewModel.openCoordinateDialog(false)
                    viewModel.teleportTo(lat, lng, label = "Koordinat Manual")
                },
                onDismiss = { viewModel.openCoordinateDialog(false) }
            )
        }

        if (uiState.showSaveSpotDialog) {
            SaveSpotDialog(
                latitude = spoofState.latitude,
                longitude = spoofState.longitude,
                onConfirm = viewModel::saveCurrentSpot,
                onDismiss = { viewModel.openSaveSpotDialog(false) }
            )
        }

        if (uiState.showOverlayPermissionDialog) {
            OverlayPermissionDialog(
                onOpenSettings = {
                    viewModel.dismissOverlayPermissionDialog()
                    MockPermissionHelper.openOverlaySettings(context)
                },
                onDismiss = viewModel::dismissOverlayPermissionDialog
            )
        }
    }
}
