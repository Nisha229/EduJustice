package com.example.edujusticeai.ui.screens

import android.annotation.SuppressLint
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.edujusticeai.ui.components.BrandScaffold
import kotlinx.coroutines.launch
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.views.MapView
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polygon

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GeoRiskScreen(onBack: () -> Unit) {
    BrandScaffold(title = "Safety Map", onBack = onBack) { padding ->
        MapContent(padding)
    }
}

@SuppressLint("ClickableViewAccessibility")
@Composable
private fun MapContent(padding: PaddingValues) {
    val ctx = LocalContext.current
    var mapView by remember { mutableStateOf<MapView?>(null) }
    var hasLocation by remember { mutableStateOf(false) }
    val snack = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
        onResult = { res ->
            val granted = res[android.Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                    res[android.Manifest.permission.ACCESS_COARSE_LOCATION] == true
            hasLocation = granted
            if (granted) {
                mapView?.let { mv ->
                    val overlay = MyLocationNewOverlay(GpsMyLocationProvider(ctx), mv)
                    overlay.enableMyLocation()
                    overlay.enableFollowLocation()
                    overlay.runOnFirstFix {
                        val loc = overlay.myLocation
                        if (loc != null) {
                            mv.controller.setCenter(GeoPoint(loc.latitude, loc.longitude))
                        }
                    }
                    mv.overlays.add(overlay)
                    mv.invalidate()
                }
            } else {
                // Feedback on denial
                scope.launch { snack.showSnackbar("Location permission denied") }
            }
        }
    )
    LaunchedEffect(Unit) {
        Configuration.getInstance().userAgentValue = ctx.packageName
    }

    Box(modifier = Modifier
        .padding(padding)
        .fillMaxSize()) {
        SnackbarHost(snack, modifier = Modifier.align(Alignment.TopCenter))
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { context ->
                MapView(context).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    setTileSource(TileSourceFactory.MAPNIK)
                    // Restore last position if available
                    val sp = context.getSharedPreferences("map_prefs", 0)
                    val lat = sp.getFloat("lat", 28.6139f).toDouble()
                    val lon = sp.getFloat("lon", 77.2090f).toDouble()
                    val zoom = sp.getFloat("zoom", 15f).toDouble()
                    controller.setZoom(zoom)
                    controller.setCenter(GeoPoint(lat, lon))
                    setMultiTouchControls(true)
                    mapView = this
                    // Demo overlays
                    val safe = Marker(this)
                    safe.position = GeoPoint(lat + 0.002, lon + 0.002)
                    safe.title = "Safe Zone"
                    safe.icon = null // default marker
                    overlays.add(safe)

                    val unsafe = Polygon(this)
                    unsafe.fillColor = 0x44E74C3C
                    unsafe.outlinePaint.color = android.graphics.Color.RED
                    unsafe.points = listOf(
                        GeoPoint(lat + 0.003, lon - 0.003),
                        GeoPoint(lat + 0.006, lon - 0.003),
                        GeoPoint(lat + 0.006, lon - 0.006),
                        GeoPoint(lat + 0.003, lon - 0.006)
                    )
                    overlays.add(unsafe)
                }
            },
            update = { /* no-op for now */ }
        )

        // Legend (top-left)
        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(16.dp)
                .background(MaterialTheme.colorScheme.surface, shape = MaterialTheme.shapes.medium)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            LegendItem(color = Color(0xFF2ECC71), label = "Safe")
            LegendItem(color = Color(0xFFE74C3C), label = "Unsafe")
        }

        // FAB (bottom-right)
        FloatingActionButton(
            onClick = {
                if (!hasLocation) {
                    permissionLauncher.launch(arrayOf(
                        android.Manifest.permission.ACCESS_FINE_LOCATION,
                        android.Manifest.permission.ACCESS_COARSE_LOCATION
                    ))
                } else {
                    mapView?.let { mv ->
                        val overlays = mv.overlays
                        if (overlays.none { it is MyLocationNewOverlay }) {
                            val overlay = MyLocationNewOverlay(GpsMyLocationProvider(ctx), mv)
                            overlay.enableMyLocation()
                            overlay.enableFollowLocation()
                            overlays.add(overlay)
                        }
                    }
                }
            },
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
            containerColor = MaterialTheme.colorScheme.tertiary
        ) {
            Text("Go")
        }
        // Persist on dispose
        DisposableEffect(Unit) {
            onDispose {
                mapView?.let { mv ->
                    val c = mv.mapCenter as? GeoPoint
                    val z = mv.zoomLevelDouble
                    val sp = ctx.getSharedPreferences("map_prefs", 0).edit()
                    if (c != null) {
                        sp.putFloat("lat", c.latitude.toFloat())
                        sp.putFloat("lon", c.longitude.toFloat())
                    }
                    sp.putFloat("zoom", z.toFloat())
                    sp.apply()
                }
            }
        }
    }
}

@Composable
private fun LegendItem(color: Color, label: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(12.dp).background(color, shape = CircleShape))
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}
