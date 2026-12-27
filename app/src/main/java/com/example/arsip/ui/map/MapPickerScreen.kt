@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.example.arsip.ui.map

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.example.arsip.ui.components.ArsipSearchBar
import com.example.arsip.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker

@Composable
fun MapPickerScreen(
    nav: NavController,
    vm: MapPickerViewModel = hiltViewModel()
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { Configuration.getInstance().userAgentValue = ctx.packageName }

    var point by remember { mutableStateOf(GeoPoint(-6.200000, 106.816666)) }
    var hasCenteredOnAccount by remember { mutableStateOf(false) }
    var address by remember { mutableStateOf<String?>(null) }
    var loadingLocation by remember { mutableStateOf(false) }

    var searchQuery by remember { mutableStateOf("") }
    var suggestions by remember { mutableStateOf<List<PlaceSuggestion>>(emptyList()) }
    var loadingSuggest by remember { mutableStateOf(false) }

    // Center on user's account city once loaded
    LaunchedEffect(vm.accountCityPoint) {
        val accPoint = vm.accountCityPoint
        if (accPoint != null && !hasCenteredOnAccount) {
            hasCenteredOnAccount = true
            point = accPoint
            address = vm.accountCityLabel.ifBlank { reverseGeocodeClean(accPoint.latitude, accPoint.longitude) }
        }
    }

    val moveToCurrentGps: () -> Unit = {
        scope.launch {
            loadingLocation = true
            val gps = fetchDeviceLocation(ctx)
            if (gps != null) {
                point = gps
                address = reverseGeocodeClean(gps.latitude, gps.longitude)
            }
            loadingLocation = false
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        if (perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        ) {
            moveToCurrentGps()
        }
    }

    LaunchedEffect(searchQuery) {
        val q = searchQuery.trim()
        if (q.length < 2) {
            suggestions = emptyList()
            return@LaunchedEffect
        }
        loadingSuggest = true
        delay(280)
        suggestions = runCatching { searchPlacesIndonesia(q) }.getOrElse { emptyList() }
        loadingSuggest = false
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Clean CartoDB Voyager Map
        CleanPickerMap(
            modifier = Modifier.fillMaxSize(),
            context = ctx,
            center = point,
            onPick = { gp ->
                point = gp
                scope.launch {
                    address = reverseGeocodeClean(gp.latitude, gp.longitude)
                }
            }
        )

        // Top Floating Header + Search
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .size(48.dp)
                        .shadow(8.dp, CircleShape)
                        .clickable { nav.navigateUp() },
                    shape = CircleShape,
                    color = SurfaceWhite
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali",
                            tint = TextPrimary
                        )
                    }
                }

                ArsipSearchBar(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = "Cari kota atau lokasi...",
                    modifier = Modifier.weight(1f)
                )
            }

            // Quick chips: Lokasi Saya & Kota Akun
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AssistChip(
                    onClick = {
                        val hasPerm = ContextCompat.checkSelfPermission(
                            ctx, Manifest.permission.ACCESS_FINE_LOCATION
                        ) == PackageManager.PERMISSION_GRANTED
                        if (hasPerm) {
                            moveToCurrentGps()
                        } else {
                            permissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        }
                    },
                    label = {
                        Text(
                            if (loadingLocation) "Mencari GPS..." else "Lokasi Saat Ini",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    leadingIcon = {
                        Icon(
                            Icons.Default.MyLocation,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = BrandPrimary
                        )
                    },
                    colors = AssistChipDefaults.assistChipColors(containerColor = SurfaceWhite),
                    border = BorderStroke(1.dp, BorderLight),
                    shape = RoundedCornerShape(50)
                )

                vm.accountCityPoint?.let { accPoint ->
                    AssistChip(
                        onClick = {
                            point = accPoint
                            address = vm.accountCityLabel.ifBlank { null }
                            scope.launch {
                                if (address.isNullOrBlank()) {
                                    address = reverseGeocodeClean(accPoint.latitude, accPoint.longitude)
                                }
                            }
                        },
                        label = {
                            Text(
                                "Kota Akun",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        },
                        leadingIcon = {
                            Icon(
                                Icons.Default.LocationCity,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = BrandPrimary
                            )
                        },
                        colors = AssistChipDefaults.assistChipColors(containerColor = SurfaceWhite),
                        border = BorderStroke(1.dp, BorderLight),
                        shape = RoundedCornerShape(50)
                    )
                }
            }

            // Suggestions dropdown
            if (loadingSuggest || suggestions.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    shadowElevation = 12.dp,
                    color = SurfaceWhite,
                    border = BorderStroke(1.dp, BorderLight),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (loadingSuggest) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = BrandPrimary)
                            Spacer(Modifier.width(12.dp))
                            Text("Mencari lokasi...", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 260.dp)
                        ) {
                            items(suggestions) { s ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            val gp = GeoPoint(s.lat, s.lon)
                                            point = gp
                                            searchQuery = ""
                                            suggestions = emptyList()
                                            address = listOf(s.primary, s.secondary)
                                                .filter { it.isNotBlank() }
                                                .joinToString(", ")
                                        }
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(BrandPrimarySoft),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Default.LocationOn,
                                            contentDescription = null,
                                            tint = BrandPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            s.primary,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = TextPrimary
                                        )
                                        if (s.secondary.isNotBlank()) {
                                            Text(
                                                s.secondary,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                                HorizontalDivider(color = BorderLight)
                            }
                        }
                    }
                }
            }
        }

        // Bottom Confirmation Card
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(16.dp)
                .shadow(16.dp, RoundedCornerShape(24.dp)),
            shape = RoundedCornerShape(24.dp),
            color = SurfaceWhite,
            border = BorderStroke(1.dp, BorderLight)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(BrandPrimarySoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = BrandPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "Lokasi Terpilih",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                        Text(
                            text = address ?: "Ketuk peta untuk memilih titik lokasi",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = {
                        nav.previousBackStackEntry?.savedStateHandle?.set("picked_lat", point.latitude)
                        nav.previousBackStackEntry?.savedStateHandle?.set("picked_lng", point.longitude)
                        nav.previousBackStackEntry?.savedStateHandle?.set("picked_address", address ?: "")
                        nav.navigateUp()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BrandPrimary)
                ) {
                    Text(
                        "Gunakan Lokasi Ini",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun CleanPickerMap(
    modifier: Modifier,
    context: Context,
    center: GeoPoint,
    onPick: (GeoPoint) -> Unit
) {
    val defaultPin = remember { createDefaultPinDrawable(context) }

    AndroidView(
        modifier = modifier.clipToBounds(),
        factory = {
            MapView(context).apply {
                setTileSource(CleanMapTileSource)
                setMultiTouchControls(true)
                controller.setZoom(14.0)
                controller.setCenter(center)

                val marker = Marker(this).apply {
                    position = center
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    icon = defaultPin
                }
                overlays.add(marker)
                tag = marker

                val events = object : MapEventsReceiver {
                    override fun singleTapConfirmedHelper(p: GeoPoint): Boolean {
                        (tag as Marker).position = p
                        onPick(p)
                        invalidate()
                        return true
                    }
                    override fun longPressHelper(p: GeoPoint) = false
                }
                overlays.add(MapEventsOverlay(events))
            }
        },
        update = { map ->
            val m = map.tag as Marker
            if (m.position != center) {
                m.position = center
                map.controller.animateTo(center)
                map.invalidate()
            }
        }
    )
}
