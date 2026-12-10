package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.model.MockSystemStatus
import com.example.data.model.SpoofState
import com.example.location.GeoMath
import com.example.location.LocationSpoofEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class MockLocationService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var notificationJob: Job? = null
    private var floatingOverlay: FloatingJoystickOverlay? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        floatingOverlay = FloatingJoystickOverlay(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                LocationSpoofEngine.stopEngine(this)
                floatingOverlay?.hide()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_TOGGLE_PAUSE -> {
                LocationSpoofEngine.togglePaused()
                updateNotification(LocationSpoofEngine.state.value)
                floatingOverlay?.updateState()
            }
            ACTION_SHOW_OVERLAY -> {
                LocationSpoofEngine.setFloatingOverlayRequested(true)
                if (!LocationSpoofEngine.state.value.isRunning) {
                    LocationSpoofEngine.startEngine(this)
                }
                startForegroundWithState(LocationSpoofEngine.state.value)
                floatingOverlay?.show()
            }
            ACTION_HIDE_OVERLAY -> {
                LocationSpoofEngine.setFloatingOverlayRequested(false)
                floatingOverlay?.hide()
            }
            else -> {
                LocationSpoofEngine.startEngine(this)
                startForegroundWithState(LocationSpoofEngine.state.value)
                if (LocationSpoofEngine.state.value.floatingOverlayRequested) {
                    floatingOverlay?.show()
                }
                startNotificationTicker()
            }
        }
        return START_STICKY
    }

    private fun startForegroundWithState(state: SpoofState) {
        val hasLocationPerm = androidx.core.content.ContextCompat.checkSelfPermission(
            this,
            android.Manifest.permission.ACCESS_FINE_LOCATION
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED ||
            androidx.core.content.ContextCompat.checkSelfPermission(
                this,
                android.Manifest.permission.ACCESS_COARSE_LOCATION
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED

        if (!hasLocationPerm) {
            // Cannot legally call startForeground(FOREGROUND_SERVICE_TYPE_LOCATION) on Android 14+ without location permission;
            // keep LocationSpoofEngine running in local preview without FGS crash.
            stopSelf()
            return
        }

        val notification = buildNotification(state)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        } catch (_: SecurityException) {
            stopSelf()
        }
    }

    private fun startNotificationTicker() {
        if (notificationJob?.isActive == true) return
        notificationJob = serviceScope.launch {
            while (isActive && LocationSpoofEngine.state.value.isRunning) {
                val state = LocationSpoofEngine.state.value
                updateNotification(state)
                if (state.floatingOverlayRequested && floatingOverlay?.isShowing == true) {
                    floatingOverlay?.updateState()
                } else if (!state.floatingOverlayRequested && floatingOverlay?.isShowing == true) {
                    floatingOverlay?.hide()
                }
                delay(1000L)
            }
        }
    }

    private fun updateNotification(state: SpoofState) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIFICATION_ID, buildNotification(state))
    }

    private fun buildNotification(state: SpoofState): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val pauseIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, MockLocationService::class.java).setAction(ACTION_TOGGLE_PAUSE),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = PendingIntent.getService(
            this,
            2,
            Intent(this, MockLocationService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = when {
            state.isPaused -> "GeoDrift Dijeda"
            state.systemStatus == MockSystemStatus.SYSTEM_ACTIVE -> getString(R.string.notif_title_system)
            else -> getString(R.string.notif_title_local)
        }
        val coords = "${GeoMath.formatCoord(state.latitude)}, ${GeoMath.formatCoord(state.longitude)}"
        val speedLabel = "${state.speedKmh.toInt()} km/j"

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setContentTitle(title)
            .setContentText("$coords • $speedLabel")
            .setContentIntent(openAppIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .addAction(
                0,
                if (state.isPaused) getString(R.string.action_resume_spoof) else getString(R.string.action_pause_spoof),
                pauseIntent
            )
            .addAction(0, getString(R.string.action_stop_spoof), stopIntent)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notif_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notif_channel_desc)
            }
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        notificationJob?.cancel()
        floatingOverlay?.hide()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val CHANNEL_ID = "geodrift_location_channel"
        private const val NOTIFICATION_ID = 4102

        const val ACTION_START = "com.example.action.START"
        const val ACTION_STOP = "com.example.action.STOP"
        const val ACTION_TOGGLE_PAUSE = "com.example.action.TOGGLE_PAUSE"
        const val ACTION_SHOW_OVERLAY = "com.example.action.SHOW_OVERLAY"
        const val ACTION_HIDE_OVERLAY = "com.example.action.HIDE_OVERLAY"

        fun start(context: Context) {
            val intent = Intent(context, MockLocationService::class.java).setAction(ACTION_START)
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, MockLocationService::class.java))
        }

        fun showOverlay(context: Context) {
            val intent = Intent(context, MockLocationService::class.java).setAction(ACTION_SHOW_OVERLAY)
            ContextCompat.startForegroundService(context, intent)
        }

        fun hideOverlay(context: Context) {
            val intent = Intent(context, MockLocationService::class.java).setAction(ACTION_HIDE_OVERLAY)
            context.startService(intent)
        }
    }
}
