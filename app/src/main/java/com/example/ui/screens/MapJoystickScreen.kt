package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DirectionsBike
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.EditLocationAlt
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.MockSystemStatus
import com.example.data.model.SearchPlaceResult
import com.example.data.model.SpeedPreset
import com.example.data.model.SpoofState
import com.example.location.GeoMath
import com.example.ui.MainUiState
import com.example.ui.components.JoystickControlPad
import com.example.ui.components.OsmMapView
import com.example.ui.theme.MonoCoordTextStyle

@Composable
fun MapJoystickScreen(
    uiState: MainUiState,
    spoofState: SpoofState,
    onSearchQueryChange: (String) -> Unit,
    onSearchSubmit: () -> Unit,
    onClearSearch: () -> Unit,
    onSelectSearchResult: (SearchPlaceResult) -> Unit,
    onMapTap: (Double, Double) -> Unit,
    onMapLongPress: (Double, Double) -> Unit,
    onRecenter: () -> Unit,
    onSnapRealGps: () -> Unit,
    onOpenCoordsDialog: () -> Unit,
    onOpenSaveSpotDialog: () -> Unit,
    onOpenSetupTab: () -> Unit,
    onToggleSpoof: () -> Unit,
    onTogglePause: () -> Unit,
    onJoystickChange: (Float, Float) -> Unit,
    onSpeedChange: (Float) -> Unit,
    onToggleLockHeading: () -> Unit,
    onToggleFloatingOverlay: () -> Unit,
    onToggleJoystickExpanded: () -> Unit,
    onToggleRoutePanel: () -> Unit,
    onToggleRoutePlayback: () -> Unit,
    onClearRoute: () -> Unit,
    onToggleRouteLoop: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    var zoomActionTrigger by remember { mutableStateOf(0L to 0) }

    Box(modifier = modifier.fillMaxSize()) {
        // Full-bleed interactive OpenStreetMap
        OsmMapView(
            latitude = spoofState.latitude,
            longitude = spoofState.longitude,
            bearingDegrees = spoofState.bearingDegrees,
            isRunning = spoofState.isRunning,
            systemStatus = spoofState.systemStatus,
            routePoints = spoofState.routePoints,
            darkTheme = uiState.darkThemeEnabled,
            recenterTrigger = uiState.recenterTrigger,
            zoomActionTrigger = zoomActionTrigger,
            onMapTap = onMapTap,
            onMapLongPress = onMapLongPress,
            modifier = Modifier.fillMaxSize()
        )

        // Top Floating Search + Status Pill
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .widthIn(max = 620.dp)
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SearchAndStatusHeader(
                query = uiState.searchQuery,
                isSearching = uiState.isSearching,
                spoofState = spoofState,
                onQueryChange = onSearchQueryChange,
                onSearchSubmit = {
                    focusManager.clearFocus()
                    onSearchSubmit()
                },
                onClear = onClearSearch,
                onStatusBadgeClick = onOpenSetupTab
            )

            // Search Error or Results Dropdown
            if (uiState.searchError != null) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.errorContainer,
                    tonalElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = uiState.searchError,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            if (uiState.searchResults.isNotEmpty()) {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    LazyColumn(
                        modifier = Modifier.height(
                            (uiState.searchResults.size * 58).coerceAtMost(240).dp
                        )
                    ) {
                        items(uiState.searchResults) { place ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .clickable {
                                        focusManager.clearFocus()
                                        onSelectSearchResult(place)
                                    }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.GpsFixed,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = place.displayName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${GeoMath.formatCoord(place.latitude)}, ${GeoMath.formatCoord(place.longitude)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                        }
                    }
                }
            }
        }

        // Right-side Map Tool Stack
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 12.dp, bottom = 140.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            MapToolButton(
                icon = Icons.Filled.Add,
                contentDesc = stringResource(R.string.action_zoom_in),
                testTag = "map_zoom_in",
                onClick = { zoomActionTrigger = System.nanoTime() to 1 }
            )
            MapToolButton(
                icon = Icons.Filled.Remove,
                contentDesc = stringResource(R.string.action_zoom_out),
                testTag = "map_zoom_out",
                onClick = { zoomActionTrigger = System.nanoTime() to -1 }
            )
            MapToolButton(
                icon = Icons.Filled.GpsFixed,
                contentDesc = stringResource(R.string.action_recenter),
                testTag = "map_recenter",
                onClick = onRecenter
            )
            MapToolButton(
                icon = Icons.Filled.MyLocation,
                contentDesc = stringResource(R.string.action_real_gps),
                testTag = "map_real_gps",
                onClick = onSnapRealGps
            )
            MapToolButton(
                icon = Icons.Filled.EditLocationAlt,
                contentDesc = stringResource(R.string.action_manual_coords),
                testTag = "map_manual_coords",
                onClick = onOpenCoordsDialog
            )
            MapToolButton(
                icon = Icons.Filled.BookmarkAdd,
                contentDesc = stringResource(R.string.action_pin_current),
                testTag = "map_save_pin",
                onClick = onOpenSaveSpotDialog
            )
        }

        // Bottom Floating Telemetry & Joystick Deck
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .widthIn(max = 620.dp)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Optional Route Simulation Bar
            AnimatedVisibility(
                visible = uiState.routePanelExpanded || spoofState.routePoints.isNotEmpty(),
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                RouteSimulationCard(
                    pointCount = spoofState.routePoints.size,
                    isPlaying = spoofState.isRoutePlaying,
                    isLooping = spoofState.routeLoop,
                    onTogglePlay = onToggleRoutePlayback,
                    onToggleLoop = onToggleRouteLoop,
                    onClear = onClearRoute
                )
            }

            // Main Control Deck Card
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                tonalElevation = 6.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Telemetry Header Row (Coords + Expand/Collapse Joystick + Route Toggle)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${GeoMath.formatCoord(spoofState.latitude)}, ${GeoMath.formatCoord(spoofState.longitude)}",
                                style = MonoCoordTextStyle,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${spoofState.speedKmh.toInt()} ${stringResource(R.string.label_speed_unit)}  •  ${spoofState.bearingDegrees.toInt()}°  •  ${spoofState.altitudeMeters.toInt()}m",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            IconButton(
                                onClick = onToggleRoutePanel,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("toggle_route_panel")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Route,
                                    contentDescription = stringResource(R.string.route_mode_title),
                                    tint = if (uiState.routePanelExpanded || spoofState.routePoints.isNotEmpty()) {
                                        MaterialTheme.colorScheme.secondary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                            IconButton(
                                onClick = onToggleJoystickExpanded,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("toggle_joystick_deck")
                            ) {
                                Icon(
                                    imageVector = if (uiState.joystickExpanded) Icons.Filled.KeyboardArrowDown else Icons.Filled.KeyboardArrowUp,
                                    contentDescription = stringResource(R.string.joystick_title),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    // Expandable Joystick + Speed Controls
                    AnimatedVisibility(
                        visible = uiState.joystickExpanded,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                JoystickControlPad(
                                    onVectorChange = onJoystickChange,
                                    isActive = spoofState.isRunning && !spoofState.isPaused,
                                    padSize = 136.dp
                                )

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    // Speed Preset Chips
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        SpeedPresetChip(
                                            label = stringResource(R.string.speed_walk),
                                            icon = Icons.Filled.DirectionsWalk,
                                            selected = spoofState.speedKmh <= 6f,
                                            onClick = { onSpeedChange(SpeedPreset.WALK.speedKmh) },
                                            testTag = "speed_walk"
                                        )
                                        SpeedPresetChip(
                                            label = stringResource(R.string.speed_jog),
                                            icon = Icons.Filled.DirectionsRun,
                                            selected = spoofState.speedKmh in 6.1f..16f,
                                            onClick = { onSpeedChange(SpeedPreset.JOG.speedKmh) },
                                            testTag = "speed_jog"
                                        )
                                        SpeedPresetChip(
                                            label = stringResource(R.string.speed_bike),
                                            icon = Icons.Filled.DirectionsBike,
                                            selected = spoofState.speedKmh in 16.1f..35f,
                                            onClick = { onSpeedChange(SpeedPreset.BIKE.speedKmh) },
                                            testTag = "speed_bike"
                                        )
                                        SpeedPresetChip(
                                            label = stringResource(R.string.speed_car),
                                            icon = Icons.Filled.DirectionsCar,
                                            selected = spoofState.speedKmh > 35f,
                                            onClick = { onSpeedChange(SpeedPreset.CAR.speedKmh) },
                                            testTag = "speed_car"
                                        )
                                    }

                                    // Fine speed slider
                                    Slider(
                                        value = spoofState.speedKmh,
                                        onValueChange = onSpeedChange,
                                        valueRange = 1f..120f,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("speed_slider")
                                    )

                                    // Lock Direction & Floating Overlay Quick Toggles
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        FilterChip(
                                            selected = spoofState.lockHeading,
                                            onClick = onToggleLockHeading,
                                            label = {
                                                Text(
                                                    text = if (spoofState.lockHeading) {
                                                        stringResource(R.string.joystick_lock_on)
                                                    } else {
                                                        stringResource(R.string.joystick_lock_off)
                                                    },
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = if (spoofState.lockHeading) Icons.Filled.Lock else Icons.Filled.LockOpen,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("chip_lock_heading")
                                        )

                                        FilterChip(
                                            selected = spoofState.floatingOverlayRequested,
                                            onClick = onToggleFloatingOverlay,
                                            label = {
                                                Text(
                                                    text = "Overlay",
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Filled.PictureInPictureAlt,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("chip_floating_overlay")
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Primary Start / Pause / Stop Action Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val buttonColor by animateColorAsState(
                            targetValue = if (spoofState.isRunning) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            label = "startStopColor"
                        )

                        Button(
                            onClick = onToggleSpoof,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = buttonColor,
                                contentColor = if (spoofState.isRunning) {
                                    MaterialTheme.colorScheme.onError
                                } else {
                                    MaterialTheme.colorScheme.onPrimary
                                }
                            ),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("primary_spoof_toggle_button")
                        ) {
                            Icon(
                                imageVector = if (spoofState.isRunning) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                contentDescription = null
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (spoofState.isRunning) {
                                    stringResource(R.string.action_stop_spoof)
                                } else {
                                    stringResource(R.string.action_start_spoof)
                                },
                                fontWeight = FontWeight.Bold
                            )
                        }

                        if (spoofState.isRunning) {
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .height(50.dp)
                                    .minimumInteractiveComponentSize()
                                    .clip(MaterialTheme.shapes.medium)
                                    .clickable(onClick = onTogglePause)
                                    .testTag("pause_resume_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (spoofState.isPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                                        contentDescription = if (spoofState.isPaused) {
                                            stringResource(R.string.action_resume_spoof)
                                        } else {
                                            stringResource(R.string.action_pause_spoof)
                                        },
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchAndStatusHeader(
    query: String,
    isSearching: Boolean,
    spoofState: SpoofState,
    onQueryChange: (String) -> Unit,
    onSearchSubmit: () -> Unit,
    onClear: () -> Unit,
    onStatusBadgeClick: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Search Input Bar
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
            tonalElevation = 6.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = stringResource(R.string.action_search),
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(10.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text(
                            text = stringResource(R.string.search_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { onSearchSubmit() }),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("search_location_input")
                    )
                }
                if (isSearching) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp
                    )
                } else if (query.isNotEmpty()) {
                    IconButton(
                        onClick = onClear,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("clear_search_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.action_clear_search)
                        )
                    }
                } else {
                    IconButton(
                        onClick = onSearchSubmit,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("submit_search_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Explore,
                            contentDescription = stringResource(R.string.action_search),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Live GPS Mode Status Pill (Tappable to open Setup & System Diagnostics)
        val (badgeText, badgeContainer, badgeContent, badgeIcon) = when {
            !spoofState.isRunning -> Quad(
                stringResource(R.string.status_idle),
                MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                MaterialTheme.colorScheme.onSurfaceVariant,
                Icons.Outlined.Info
            )
            spoofState.systemStatus == MockSystemStatus.SYSTEM_ACTIVE -> Quad(
                stringResource(R.string.status_system_active),
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.95f),
                MaterialTheme.colorScheme.onPrimaryContainer,
                Icons.Filled.VerifiedUser
            )
            else -> Quad(
                stringResource(R.string.status_local_sim),
                MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.95f),
                MaterialTheme.colorScheme.onTertiaryContainer,
                Icons.Filled.Gamepad
            )
        }

        Surface(
            shape = CircleShape,
            color = badgeContainer,
            border = BorderStroke(1.dp, badgeContent.copy(alpha = 0.35f)),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(CircleShape)
                .clickable(onClick = onStatusBadgeClick)
                .testTag("status_pill_button")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(badgeContent)
                )
                Icon(
                    imageVector = badgeIcon,
                    contentDescription = null,
                    tint = badgeContent,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelMedium,
                    color = badgeContent,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun RouteSimulationCard(
    pointCount: Int,
    isPlaying: Boolean,
    isLooping: Boolean,
    onTogglePlay: () -> Unit,
    onToggleLoop: () -> Unit,
    onClear: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${stringResource(R.string.route_mode_title)} ($pointCount titik)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.secondary
                )
                Text(
                    text = stringResource(R.string.route_add_hint),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(
                    onClick = onToggleLoop,
                    modifier = Modifier.testTag("route_loop_button")
                ) {
                    Text(if (isLooping) "Loop: On" else "Loop: Off")
                }
                IconButton(
                    onClick = onTogglePlay,
                    enabled = pointCount >= 2,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("route_play_button")
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                        contentDescription = stringResource(R.string.route_play),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = onClear,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("route_clear_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = stringResource(R.string.route_clear),
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
private fun MapToolButton(
    icon: ImageVector,
    contentDesc: String,
    testTag: String,
    onClick: () -> Unit
) {
    SmallFloatingActionButton(
        onClick = onClick,
        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDesc,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun SpeedPresetChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, maxLines = 1) },
        leadingIcon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
        },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer
        ),
        modifier = Modifier.testTag(testTag)
    )
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
