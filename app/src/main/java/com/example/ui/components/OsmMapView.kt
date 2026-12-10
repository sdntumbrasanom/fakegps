package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.model.LatLngPoint
import com.example.data.model.MockSystemStatus
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import java.io.File

@Composable
fun OsmMapView(
    latitude: Double,
    longitude: Double,
    bearingDegrees: Float,
    isRunning: Boolean,
    systemStatus: MockSystemStatus,
    routePoints: List<LatLngPoint>,
    darkTheme: Boolean,
    recenterTrigger: Long,
    zoomActionTrigger: Pair<Long, Int>,
    onMapTap: (Double, Double) -> Unit,
    onMapLongPress: (Double, Double) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    remember {
        Configuration.getInstance().apply {
            userAgentValue = context.packageName
            osmdroidBasePath = File(context.filesDir, "osmdroid")
            osmdroidTileCache = File(context.cacheDir, "osmdroid_tiles")
        }
        true
    }

    var mapViewRef by remember { mutableStateOf<MapView?>(null) }
    var markerRef by remember { mutableStateOf<Marker?>(null) }
    var routeLineRef by remember { mutableStateOf<Polyline?>(null) }
    var lastRecenterHandled by remember { mutableLongStateOf(0L) }
    var lastZoomHandled by remember { mutableLongStateOf(0L) }
    var lastBeaconKey by remember { mutableStateOf<Pair<Boolean, MockSystemStatus>?>(null) }

    val darkTileFilter = remember {
        val invertMatrix = floatArrayOf(
            -0.88f, 0f, 0f, 0f, 232f,
            0f, -0.85f, 0f, 0f, 236f,
            0f, 0f, -0.78f, 0f, 244f,
            0f, 0f, 0f, 1f, 0f
        )
        ColorMatrixColorFilter(ColorMatrix(invertMatrix))
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapViewRef?.onResume()
                Lifecycle.Event.ON_PAUSE -> mapViewRef?.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(recenterTrigger) {
        if (recenterTrigger != 0L && recenterTrigger != lastRecenterHandled) {
            lastRecenterHandled = recenterTrigger
            mapViewRef?.controller?.animateTo(GeoPoint(latitude, longitude))
        }
    }

    LaunchedEffect(zoomActionTrigger) {
        val (triggerId, delta) = zoomActionTrigger
        if (triggerId != 0L && triggerId != lastZoomHandled) {
            lastZoomHandled = triggerId
            if (delta > 0) mapViewRef?.controller?.zoomIn()
            else if (delta < 0) mapViewRef?.controller?.zoomOut()
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            MapView(ctx).apply {
                setTileSource(TileSourceFactory.MAPNIK)
                setMultiTouchControls(true)
                zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
                controller.setZoom(16.5)
                controller.setCenter(GeoPoint(latitude, longitude))

                val eventsOverlay = MapEventsOverlay(object : MapEventsReceiver {
                    override fun singleTapConfirmedHelper(p: GeoPoint?): Boolean {
                        p?.let { onMapTap(it.latitude, it.longitude) }
                        return true
                    }

                    override fun longPressHelper(p: GeoPoint?): Boolean {
                        p?.let { onMapLongPress(it.latitude, it.longitude) }
                        return true
                    }
                })
                overlays.add(eventsOverlay)

                val polyline = Polyline(this).apply {
                    outlinePaint.color = android.graphics.Color.parseColor("#38BDF8")
                    outlinePaint.strokeWidth = 9f
                }
                overlays.add(polyline)
                routeLineRef = polyline

                val marker = Marker(this).apply {
                    position = GeoPoint(latitude, longitude)
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                    icon = createBeaconDrawable(ctx, isRunning, systemStatus)
                    setInfoWindow(null)
                }
                overlays.add(marker)
                markerRef = marker
                lastBeaconKey = isRunning to systemStatus
                mapViewRef = this
            }
        },
        update = { mapView ->
            mapView.overlayManager.tilesOverlay.setColorFilter(
                if (darkTheme) darkTileFilter else null
            )

            val currentGeo = GeoPoint(latitude, longitude)
            val beaconKey = isRunning to systemStatus
            markerRef?.let { marker ->
                marker.position = currentGeo
                marker.rotation = -bearingDegrees
                if (lastBeaconKey != beaconKey) {
                    lastBeaconKey = beaconKey
                    marker.icon = createBeaconDrawable(context, isRunning, systemStatus)
                }
            }

            routeLineRef?.let { line ->
                val geoPoints = routePoints.map { GeoPoint(it.latitude, it.longitude) }
                try {
                    line.setPoints(geoPoints)
                } catch (_: NullPointerException) {
                    // Re-create polyline safely if its internal LinearRing was detached
                    mapView.overlays.remove(line)
                    val freshLine = Polyline(mapView).apply {
                        outlinePaint.color = android.graphics.Color.parseColor("#38BDF8")
                        outlinePaint.strokeWidth = 9f
                        setPoints(geoPoints)
                    }
                    mapView.overlays.add(1.coerceAtMost(mapView.overlays.size), freshLine)
                    routeLineRef = freshLine
                }
            }

            // Smoothly pan map if active joystick/route moves pin outside viewport
            if (isRunning) {
                val box = mapView.boundingBox
                if (!box.contains(currentGeo)) {
                    mapView.controller.animateTo(currentGeo)
                }
            }
            mapView.invalidate()
        },
        onRelease = { mapView ->
            markerRef = null
            routeLineRef = null
            mapViewRef = null
            mapView.onDetach()
        }
    )
}

private fun createBeaconDrawable(
    context: Context,
    isRunning: Boolean,
    status: MockSystemStatus
): Drawable {
    val density = context.resources.displayMetrics.density
    val sizePx = (44f * density).toInt().coerceAtLeast(64)
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val cx = sizePx / 2f
    val cy = sizePx / 2f

    val primaryHex = when {
        !isRunning -> "#38BDF8"
        status == MockSystemStatus.SYSTEM_ACTIVE -> "#00E5A3"
        else -> "#FFB020"
    }
    val primaryColor = android.graphics.Color.parseColor(primaryHex)

    val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = primaryColor
        alpha = 52
        style = Paint.Style.FILL
    }
    canvas.drawCircle(cx, cy, sizePx * 0.44f, haloPaint)

    val conePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = primaryColor
        style = Paint.Style.FILL
    }
    val path = Path().apply {
        moveTo(cx, sizePx * 0.08f)
        lineTo(cx - sizePx * 0.14f, cy - sizePx * 0.10f)
        lineTo(cx + sizePx * 0.14f, cy - sizePx * 0.10f)
        close()
    }
    canvas.drawPath(path, conePaint)

    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        style = Paint.Style.FILL
    }
    canvas.drawCircle(cx, cy, sizePx * 0.22f, borderPaint)

    val corePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = primaryColor
        style = Paint.Style.FILL
    }
    canvas.drawCircle(cx, cy, sizePx * 0.16f, corePaint)

    return BitmapDrawable(context.resources, bitmap)
}
