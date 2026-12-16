package com.example.mototrack.ui.screens

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.XYTileSource
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker

import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

import com.example.mototrack.viewmodel.TrackerViewModel
import com.example.mototrack.viewmodel.LocationData

@Composable
fun MapInterfaceScreen(viewModel: TrackerViewModel) {
    val locationState by viewModel.locationState.collectAsState()
    val context = LocalContext.current

    var isInitialLoad by remember { mutableStateOf(true) }

    LaunchedEffect(locationState) {
        if (isInitialLoad) {
            isInitialLoad = false
        } else {
            triggerVibration(context)
        }
    }

    Scaffold(
        containerColor = Color(0xFFF2F6F9)
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = paddingValues.calculateBottomPadding())
        ) {
            HeaderBanner()
            Spacer(modifier = Modifier.height(16.dp))
            LastLocationCard(locationState)
            Spacer(modifier = Modifier.height(16.dp))

            MapCard(
                lat = locationState.latitude,
                lon = locationState.longitude,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun HeaderBanner() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp))
            .background(Color(0xFF1C64F2))
            .statusBarsPadding()
            .padding(top = 24.dp, bottom = 24.dp, start = 24.dp, end = 24.dp)
    ) {
        Column {
            Text(
                text = "Live Tracking",
                color = Color.White,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Keep eye on your motorcycle.",
                color = Color.White.copy(alpha = 0.8f),
                fontSize = 14.sp
            )
        }
    }
}

@Composable
fun LastLocationCard(locationData: LocationData) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.LocationOn, contentDescription = null, tint = Color(0xFF1C64F2))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "LAST LOCATION", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }

                Surface(
                    color = Color(0xFFE2FBD7),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color(0xFF45BF0F))
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = "Live", color = Color(0xFF45BF0F), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Info, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))

                Text(
                    text = "Updated: ${formatDateTime(locationData.lastUpdated)}",
                    color = Color.DarkGray,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                CoordinateBox(label = "LATITUDE", value = String.format("%.5f°", locationData.latitude), modifier = Modifier.weight(1f))
                CoordinateBox(label = "LONGITUDE", value = String.format("%.5f°", locationData.longitude), modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
fun CoordinateBox(label: String, value: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFFF9FAFB))
            .padding(12.dp)
    ) {
        Column {
            Text(text = label, color = Color.Gray, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = value, color = Color.Black, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun MapCard(lat: Double, lon: Double, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                Configuration.getInstance().userAgentValue = "MotoTrackApp/1.0 (${ctx.packageName})"
                val osmFrance = XYTileSource(
                    "OpenStreetMapFrance",
                    0,
                    20,
                    256,
                    ".png",
                    arrayOf(
                        "https://a.tile.openstreetmap.fr/osmfr/",
                        "https://b.tile.openstreetmap.fr/osmfr/",
                        "https://c.tile.openstreetmap.fr/osmfr/"
                    )
                )
                MapView(ctx).apply {
                    setTileSource(osmFrance)
                    setUseDataConnection(true)
                    isTilesScaledToDpi = false
                    tilesScaleFactor = 1.5f
                    setMultiTouchControls(true)
                    minZoomLevel = 4.0
                    maxZoomLevel = 22.0
                    controller.setZoom(17.0)
                    controller.setCenter(GeoPoint(lat, lon))
                    onResume()
                }
            },
            update = { view ->
                val geoPoint = GeoPoint(lat, lon)
                view.controller.animateTo(geoPoint)

                view.overlays.clear()
                val marker = Marker(view)
                marker.position = geoPoint
                marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                view.overlays.add(marker)
                view.invalidate()
            },
            onRelease = { view ->
                view.onPause()
                view.onDetach()
            }
        )
    }
}

@Composable
fun CustomBottomNavigation() {
    NavigationBar(
        containerColor = Color.White,
        contentColor = Color.Gray
    ) {
        NavigationBarItem(
            selected = true,
            onClick = { },
            icon = { Icon(Icons.Default.LocationOn, contentDescription = "Map") },
            label = { Text("Map") },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = Color(0xFF1C64F2),
                selectedTextColor = Color(0xFF1C64F2),
                indicatorColor = Color(0xFFE1EAFE)
            )
        )
        NavigationBarItem(
            selected = false,
            onClick = { },
            icon = { Icon(Icons.Default.Refresh, contentDescription = "History") },
            label = null
        )
        NavigationBarItem(
            selected = false,
            onClick = { },
            icon = { Icon(Icons.Default.Info, contentDescription = "Info") },
            label = null
        )
        NavigationBarItem(
            selected = false,
            onClick = { },
            icon = { Icon(Icons.Default.Settings, contentDescription = "Settings") },
            label = null
        )
    }
}

@Suppress("DEPRECATION")
fun triggerVibration(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
        val vibrator = vibratorManager.defaultVibrator
        vibrator.vibrate(VibrationEffect.createOneShot(300, VibrationEffect.DEFAULT_AMPLITUDE))
    } else {
        val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createOneShot(300, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            vibrator.vibrate(300)
        }
    }
}

fun formatDateTime(rawString: String): String {
    if (rawString == "Just now" || rawString.isBlank()) return rawString

    val formats = listOf(
        "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
        "yyyy-MM-dd'T'HH:mm:ss'Z'",
        "M/d/yyyy H:mm:ss",
        "MM/dd/yyyy HH:mm:ss",
        "M/d/yyyy h:mm:ss a",
        "MM/dd/yyyy hh:mm:ss a",
        "MMM d, yyyy h:mm:ss a",
        "yyyy-MM-dd HH:mm:ss"
    )

    for (format in formats) {
        try {
            val sdf = SimpleDateFormat(format, Locale.getDefault())
            if (format.endsWith("'Z'")) {
                sdf.timeZone = TimeZone.getTimeZone("UTC")
            }
            val date = sdf.parse(rawString)
            if (date != null) {
                val outputFormat = SimpleDateFormat("MMM dd, yyyy • hh:mm a", Locale.getDefault())
                return outputFormat.format(date)
            }
        } catch (e: Exception) {
        }
    }

    return rawString
}