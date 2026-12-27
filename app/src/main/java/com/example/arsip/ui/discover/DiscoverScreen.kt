@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.example.arsip.ui.discover

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.ViewList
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.arsip.data.Book
import com.example.arsip.ui.components.ArsipSearchBar
import com.example.arsip.ui.components.BookListCard
import com.example.arsip.ui.components.EmptyStateCard
import com.example.arsip.ui.map.CleanMapTileSource
import com.example.arsip.ui.map.createBookPinDrawable
import com.example.arsip.ui.map.createDefaultPinDrawable
import com.example.arsip.ui.map.fetchDeviceLocation
import com.example.arsip.ui.theme.*
import kotlinx.coroutines.launch
import org.osmdroid.config.Configuration
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker

@Composable
fun DiscoverScreen(
    onClickBook: (String) -> Unit,
    vm: DiscoverViewModel = hiltViewModel()
) {
    val items by vm.filtered.collectAsState()
    val categories by vm.categories.collectAsState()
    val sort by vm.sort.collectAsState()
    val query by vm.query.collectAsState()
    val selectedCategory by vm.selectedCategory.collectAsState()

    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { Configuration.getInstance().userAgentValue = ctx.packageName }

    var showMap by remember { mutableStateOf(false) }
    var selectedBookOnMap by remember { mutableStateOf<Book?>(null) }
    var loadingGps by remember { mutableStateOf(false) }

    val moveToCurrentGps: () -> Unit = {
        scope.launch {
            loadingGps = true
            val gps = fetchDeviceLocation(ctx)
            if (gps != null) {
                vm.switchToGps(gps)
            }
            loadingGps = false
        }
    }

    val gpsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        if (perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        ) {
            moveToCurrentGps()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgCanvas)
            .statusBarsPadding()
    ) {
        // Header + Mode Toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Jelajah Buku",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Text(
                    text = if (vm.accountCityLabel.isNotBlank())
                        "Area ${vm.accountCityLabel}"
                    else
                        "Temukan buku dari seluruh komunitas",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }

            // Segmented Daftar / Peta toggle
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SurfaceSubtle,
                border = BorderStroke(1.dp, BorderLight)
            ) {
                Row(modifier = Modifier.padding(3.dp)) {
                    ViewModeButton(
                        icon = Icons.Default.ViewList,
                        label = "Daftar",
                        selected = !showMap,
                        onClick = { showMap = false }
                    )
                    ViewModeButton(
                        icon = Icons.Default.Map,
                        label = "Peta",
                        selected = showMap,
                        onClick = {
                            showMap = true
                            vm.sort.value = DiscoverSort.NEAREST
                        }
                    )
                }
            }
        }

        // Search Bar
        ArsipSearchBar(
            query = query,
            onQueryChange = { vm.query.value = it },
            placeholder = "Cari judul, penulis, atau kota...",
            modifier = Modifier.padding(horizontal = 20.dp)
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Filter & Sort Row
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 20.dp)
        ) {
            item {
                SortMenu(current = sort, onChange = { vm.sort.value = it })
            }
            item {
                CategoryMenu(
                    selected = selectedCategory,
                    onChange = { vm.selectedCategory.value = it },
                    categories = categories
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (showMap) {
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
                    .shadow(8.dp, RoundedCornerShape(24.dp), spotColor = Color.Black.copy(alpha = 0.08f)),
                shape = RoundedCornerShape(24.dp),
                color = SurfaceWhite,
                border = BorderStroke(1.dp, BorderLight)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(24.dp))
                        .clipToBounds()
                ) {
                    val mapCenter = remember(vm.activeLat, vm.activeLng) {
                        val la = vm.activeLat
                        val ln = vm.activeLng
                        if (la != null && ln != null && (la != 0.0 || ln != 0.0)) {
                            GeoPoint(la, ln)
                        } else {
                            GeoPoint(-6.200000, 106.816666)
                        }
                    }

                    DiscoverCleanMap(
                        books = items,
                        center = mapCenter,
                        onSelectBook = { book -> selectedBookOnMap = book }
                    )

                    // Floating Location Switcher Chips (Kota Akun / Lokasi Saat Ini)
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AssistChip(
                            onClick = {
                                val hasPerm = ContextCompat.checkSelfPermission(
                                    ctx, Manifest.permission.ACCESS_FINE_LOCATION
                                ) == PackageManager.PERMISSION_GRANTED
                                if (hasPerm) {
                                    moveToCurrentGps()
                                } else {
                                    gpsLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_FINE_LOCATION,
                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                        )
                                    )
                                }
                            },
                            label = {
                                Text(
                                    if (loadingGps) "Mencari GPS..." else "Lokasi Saat Ini",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (vm.usingGps) Color.White else TextPrimary
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.MyLocation,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = if (vm.usingGps) Color.White else BrandPrimary
                                )
                            },
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = if (vm.usingGps) BrandPrimary else SurfaceWhite
                            ),
                            border = BorderStroke(1.dp, if (vm.usingGps) BrandPrimary else BorderLight),
                            shape = RoundedCornerShape(50)
                        )

                        if (vm.accountLat != null && vm.accountLng != null) {
                            AssistChip(
                                onClick = { vm.switchToAccountCity() },
                                label = {
                                    Text(
                                        vm.accountCityLabel.ifBlank { "Kota Akun" },
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (!vm.usingGps) Color.White else TextPrimary
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.LocationCity,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = if (!vm.usingGps) Color.White else BrandPrimary
                                    )
                                },
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = if (!vm.usingGps) BrandPrimary else SurfaceWhite
                                ),
                                border = BorderStroke(1.dp, if (!vm.usingGps) BrandPrimary else BorderLight),
                                shape = RoundedCornerShape(50)
                            )
                        }
                    }

                    // Floating Book Preview Card on Marker Tap
                    androidx.compose.animation.AnimatedVisibility(
                        visible = selectedBookOnMap != null,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(12.dp)
                    ) {
                        selectedBookOnMap?.let { book ->
                            Box(modifier = Modifier.fillMaxWidth()) {
                                BookListCard(
                                    book = book,
                                    locationLabel = vm.formatLocationLabel(book),
                                    onClick = { onClickBook(book.id) }
                                )
                                Surface(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = (-6).dp, y = 6.dp)
                                        .size(26.dp)
                                        .clickable { selectedBookOnMap = null },
                                    shape = CircleShape,
                                    color = SurfaceSubtle
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Default.Close,
                                            contentDescription = "Tutup",
                                            tint = TextSecondary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            if (items.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyStateCard(
                        icon = Icons.Default.MenuBook,
                        title = "Buku tidak ditemukan",
                        subtitle = "Coba ubah kata kunci pencarian atau pilih kategori lain."
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    itemsIndexed(
                        items = items,
                        key = { idx, b -> "${b.id}_$idx" }
                    ) { _, book ->
                        BookListCard(
                            book = book,
                            locationLabel = vm.formatLocationLabel(book),
                            onClick = { onClickBook(book.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ViewModeButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(11.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(11.dp),
        color = if (selected) SurfaceWhite else Color.Transparent,
        shadowElevation = if (selected) 2.dp else 0.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) BrandPrimary else TextSecondary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) BrandPrimary else TextSecondary
            )
        }
    }
}

@Composable
private fun SortMenu(current: DiscoverSort, onChange: (DiscoverSort) -> Unit) {
    val expanded = remember { mutableStateOf(false) }
    Box {
        Surface(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .clickable { expanded.value = true },
            shape = RoundedCornerShape(50),
            color = SurfaceWhite,
            border = BorderStroke(1.dp, BorderLight)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Default.Sort, contentDescription = null, tint = BrandPrimary, modifier = Modifier.size(16.dp))
                Text(
                    text = when (current) {
                        DiscoverSort.NEWEST -> "Terbaru"
                        DiscoverSort.NEAREST -> "Terdekat"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary
                )
            }
        }
        DropdownMenu(expanded = expanded.value, onDismissRequest = { expanded.value = false }) {
            DropdownMenuItem(text = { Text("Terbaru") }, onClick = { onChange(DiscoverSort.NEWEST); expanded.value = false })
            DropdownMenuItem(text = { Text("Terdekat") }, onClick = { onChange(DiscoverSort.NEAREST); expanded.value = false })
        }
    }
}

@Composable
private fun CategoryMenu(selected: String, onChange: (String) -> Unit, categories: List<String>) {
    val expanded = remember { mutableStateOf(false) }
    val isActive = selected.isNotBlank()
    Box {
        Surface(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .clickable { expanded.value = true },
            shape = RoundedCornerShape(50),
            color = if (isActive) BrandPrimary else SurfaceWhite,
            border = BorderStroke(1.dp, if (isActive) BrandPrimary else BorderLight)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    Icons.Default.Explore,
                    contentDescription = null,
                    tint = if (isActive) Color.White else BrandPrimary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = if (selected.isBlank()) "Semua Kategori" else selected,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isActive) Color.White else TextPrimary
                )
            }
        }
        DropdownMenu(expanded = expanded.value, onDismissRequest = { expanded.value = false }) {
            DropdownMenuItem(text = { Text("Semua Kategori") }, onClick = { onChange(""); expanded.value = false })
            categories.forEach { c ->
                DropdownMenuItem(text = { Text(c) }, onClick = { onChange(c); expanded.value = false })
            }
        }
    }
}

@Composable
private fun DiscoverCleanMap(
    books: List<Book>,
    center: GeoPoint,
    onSelectBook: (Book) -> Unit
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var lastCenter by remember { mutableStateOf<GeoPoint?>(null) }
    val defaultPin = remember { createDefaultPinDrawable(ctx) }
    val pinCache = remember { mutableStateMapOf<String, android.graphics.drawable.Drawable>() }

    // Preload circular book cover pins asynchronously
    LaunchedEffect(books) {
        books.forEach { book ->
            val url = book.imageUrls.firstOrNull()
            if (!url.isNullOrBlank() && !pinCache.containsKey(book.id)) {
                launch {
                    pinCache[book.id] = createBookPinDrawable(ctx, url)
                }
            }
        }
    }

    val cachedPinsSnapshot = pinCache.toMap()

    AndroidView(
        modifier = Modifier
            .fillMaxSize()
            .clipToBounds(),
        factory = {
            MapView(ctx).apply {
                setTileSource(CleanMapTileSource)
                setMultiTouchControls(true)
                controller.setZoom(13.0)
                controller.setCenter(center)
                lastCenter = center
                tag = mutableListOf<Marker>()
            }
        },
        update = { map ->
            if (lastCenter != center) {
                map.controller.animateTo(center)
                lastCenter = center
            }

            (map.tag as? MutableList<Marker>)?.forEach { m -> map.overlays.remove(m) }
            val stored = mutableListOf<Marker>()
            books.forEach { b ->
                val la = b.lat
                val ln = b.lng
                if (la != null && ln != null) {
                    val m = Marker(map).apply {
                        position = GeoPoint(la, ln)
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                        icon = cachedPinsSnapshot[b.id] ?: defaultPin
                        title = b.title
                        setOnMarkerClickListener { _, _ ->
                            onSelectBook(b)
                            true
                        }
                    }
                    map.overlays.add(m)
                    stored.add(m)
                }
            }
            map.tag = stored
            map.invalidate()
        }
    )
}
