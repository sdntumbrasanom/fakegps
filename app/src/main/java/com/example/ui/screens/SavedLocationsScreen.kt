package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.LocationSpotEntity
import com.example.location.GeoMath
import com.example.ui.theme.MonoCoordTextStyle

@Composable
fun SavedLocationsScreen(
    spots: List<LocationSpotEntity>,
    currentLat: Double,
    currentLng: Double,
    onJumpToSpot: (LocationSpotEntity) -> Unit,
    onToggleFavorite: (LocationSpotEntity) -> Unit,
    onDeleteSpot: (LocationSpotEntity) -> Unit,
    onSaveCurrentClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val favorites = spots.filter { it.isFavorite }
    val presets = spots.filter { it.isPreset && !it.isFavorite }
    val recents = spots.filter { !it.isPreset && !it.isFavorite }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.saved_title),
                            style = MaterialTheme.typography.headlineMedium
                        )
                        Text(
                            text = "Posisi saat ini: ${GeoMath.formatCoord(currentLat)}, ${GeoMath.formatCoord(currentLng)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Button(
                        onClick = onSaveCurrentClick,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("pin_current_spot_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.BookmarkAdd,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Sematkan")
                    }
                }
            }

            if (favorites.isNotEmpty()) {
                item {
                    SectionLabel(title = stringResource(R.string.saved_favorites_header))
                }
                items(favorites, key = { "fav_${it.id}" }) { spot ->
                    SpotCard(
                        spot = spot,
                        onJump = { onJumpToSpot(spot) },
                        onToggleFav = { onToggleFavorite(spot) },
                        onDelete = if (!spot.isPreset) { { onDeleteSpot(spot) } } else null
                    )
                }
            }

            if (recents.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(4.dp))
                    SectionLabel(title = stringResource(R.string.saved_recent_header))
                }
                items(recents, key = { "rec_${it.id}" }) { spot ->
                    SpotCard(
                        spot = spot,
                        onJump = { onJumpToSpot(spot) },
                        onToggleFav = { onToggleFavorite(spot) },
                        onDelete = { onDeleteSpot(spot) }
                    )
                }
            }

            if (presets.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(4.dp))
                    SectionLabel(title = stringResource(R.string.saved_presets_header))
                }
                items(presets, key = { "pre_${it.id}" }) { spot ->
                    SpotCard(
                        spot = spot,
                        onJump = { onJumpToSpot(spot) },
                        onToggleFav = { onToggleFavorite(spot) },
                        onDelete = null
                    )
                }
            }

            if (spots.isEmpty()) {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Public,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(40.dp)
                            )
                            Text(
                                text = "Belum ada lokasi tersimpan",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Sematkan titik GPS favorit Anda agar bisa berpindah lokasi dalam satu ketukan.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold
    )
}

@Composable
private fun SpotCard(
    spot: LocationSpotEntity,
    onJump: () -> Unit,
    onToggleFav: () -> Unit,
    onDelete: (() -> Unit)?
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onJump)
            .testTag("spot_card_${spot.id}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(42.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.LocationOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(9.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = spot.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = spot.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${GeoMath.formatCoord(spot.latitude)}, ${GeoMath.formatCoord(spot.longitude)}",
                    style = MonoCoordTextStyle,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            IconButton(
                onClick = onToggleFav,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("fav_toggle_${spot.id}")
            ) {
                Icon(
                    imageVector = if (spot.isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    contentDescription = "Favorit",
                    tint = if (spot.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (onDelete != null) {
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("delete_spot_${spot.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = "Hapus",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            } else {
                IconButton(
                    onClick = onJump,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("jump_spot_${spot.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.NearMe,
                        contentDescription = stringResource(R.string.action_jump_here),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}
