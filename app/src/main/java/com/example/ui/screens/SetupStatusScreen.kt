package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeveloperMode
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.PermissionSnapshot
import com.example.location.MockPermissionHelper
import com.example.ui.theme.MonoCoordTextStyle

@Composable
fun SetupStatusScreen(
    permissions: PermissionSnapshot,
    naturalDriftEnabled: Boolean,
    darkThemeEnabled: Boolean,
    onRequestLocation: () -> Unit,
    onRequestNotification: () -> Unit,
    onOpenDevOptions: () -> Unit,
    onCopyAdbCommand: () -> Unit,
    onOpenOverlaySettings: () -> Unit,
    onToggleNaturalDrift: () -> Unit,
    onToggleDarkTheme: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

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
                Text(
                    text = stringResource(R.string.setup_title),
                    style = MaterialTheme.typography.headlineMedium
                )
            }

            // Hero Radar Banner Card
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(140.dp)
                                .clip(MaterialTheme.shapes.large)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_radar_banner_1796863682093),
                                contentDescription = "Ilustrasi radar telemetry GPS",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Surface(
                                color = Color.Black.copy(alpha = 0.55f),
                                modifier = Modifier.fillMaxSize()
                            ) {}
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(14.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.setup_banner_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (permissions.hasMockAppOps) {
                                        "Status: Mock Location Diotorisasi Sistem"
                                    } else {
                                        "Status: Simulasi Lokal (Otorisasi Sistem Belum Aktif)"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (permissions.hasMockAppOps) Color(0xFF00E5A3) else Color(0xFFFFB020)
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.setup_banner_body),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Opsi alternatif selain menu Opsi Pengembang: jalankan 1 baris perintah ADB dari komputer atau gunakan perangkat Root/LSPosed agar sistem mengizinkan injeksi lokasi tanpa membuka menu pengembang berulang kali.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // 1. Mock Location Authorization Card
            item {
                PermissionCard(
                    title = stringResource(R.string.setup_check_mock),
                    subtitle = if (permissions.hasMockAppOps) {
                        "Aktif! Titik lokasi GeoDrift dikirim ke Google Maps & aplikasi lain secara real-time."
                    } else {
                        "Pilih GeoDrift di Opsi Pengembang > Aplikasi lokasi palsu, atau jalankan perintah ADB di bawah."
                    },
                    icon = Icons.Filled.DeveloperMode,
                    isGranted = permissions.hasMockAppOps,
                    extraContent = {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = MockPermissionHelper.adbCommand(context),
                                style = MonoCoordTextStyle,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onOpenDevOptions,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("open_dev_options_button")
                            ) {
                                Text(stringResource(R.string.setup_btn_dev_options))
                            }
                            OutlinedButton(
                                onClick = onCopyAdbCommand,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("copy_adb_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ContentCopy,
                                    contentDescription = stringResource(R.string.setup_btn_copy_adb),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("ADB")
                            }
                        }
                    }
                )
            }

            // 2. Device Location Permission
            item {
                PermissionCard(
                    title = stringResource(R.string.setup_check_location),
                    subtitle = "Digunakan untuk membaca posisi GPS awal perangkat dan menyelaraskan FusedLocationProvider.",
                    icon = Icons.Filled.GpsFixed,
                    isGranted = permissions.hasFineLocation,
                    extraContent = {
                        if (!permissions.hasFineLocation) {
                            Button(
                                onClick = onRequestLocation,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("grant_location_button")
                            ) {
                                Text(stringResource(R.string.setup_btn_grant))
                            }
                        }
                    }
                )
            }

            // 3. Notification Permission
            item {
                PermissionCard(
                    title = stringResource(R.string.setup_check_notification),
                    subtitle = "Menampilkan notifikasi kontrol cepat (Jeda/Hentikan) saat aplikasi berjalan di latar belakang.",
                    icon = Icons.Filled.NotificationsActive,
                    isGranted = permissions.hasNotification,
                    extraContent = {
                        if (!permissions.hasNotification) {
                            Button(
                                onClick = onRequestNotification,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("grant_notification_button")
                            ) {
                                Text(stringResource(R.string.setup_btn_grant))
                            }
                        }
                    }
                )
            }

            // 4. Floating Overlay Permission (Optional)
            item {
                PermissionCard(
                    title = stringResource(R.string.setup_check_overlay),
                    subtitle = "Memungkinkan joystick melayang di atas aplikasi lain untuk navigasi mulus tanpa berpindah layar.",
                    icon = Icons.Filled.Layers,
                    isGranted = permissions.hasOverlay,
                    extraContent = {
                        OutlinedButton(
                            onClick = onOpenOverlaySettings,
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("setup_overlay_button")
                        ) {
                            Text(
                                if (permissions.hasOverlay) "Pengaturan Overlay Aktif" else stringResource(R.string.setup_btn_overlay)
                            )
                        }
                    }
                )
            }

            // Simulation & Appearance Preferences
            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Waves,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Simulasi Drift Alami (±0.3m)",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "Menambah variasi mikro realistis pada koordinat statis.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = naturalDriftEnabled,
                                onCheckedChange = { onToggleNaturalDrift() },
                                modifier = Modifier.testTag("switch_natural_drift")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DarkMode,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Tema Radar Gelap",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "Tampilan peta & kontrol gelap kontras tinggi.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = darkThemeEnabled,
                                onCheckedChange = { onToggleDarkTheme() },
                                modifier = Modifier.testTag("switch_dark_theme")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    isGranted: Boolean,
    extraContent: @Composable () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (isGranted) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isGranted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = if (isGranted) Icons.Filled.CheckCircle else Icons.Filled.WarningAmber,
                    contentDescription = if (isGranted) stringResource(R.string.setup_granted) else stringResource(R.string.setup_pending),
                    tint = if (isGranted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary
                )
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            extraContent()
        }
    }
}
