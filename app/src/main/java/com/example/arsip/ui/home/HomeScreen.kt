@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.example.arsip.ui.home

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.example.arsip.ui.components.*
import com.example.arsip.ui.theme.*

@Composable
fun HomeScreen(
    onClickBook: (String) -> Unit,
    onAddBook: () -> Unit,
    vm: HomeViewModel = hiltViewModel()
) {
    val state by vm.state.collectAsState()
    val context = LocalContext.current

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        if (permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        ) {
            vm.onLocationPermissionGranted()
        }
    }

    LaunchedEffect(Unit) {
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPermission) {
            vm.onLocationPermissionGranted()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgCanvas)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 96.dp)
        ) {
            // Editorial Greeting Header
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            if (state.userCity.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = BrandPrimarySoft
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Default.LocationOn,
                                            contentDescription = null,
                                            tint = BrandPrimary,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = state.userCity,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = BrandPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                            }

                            Text(
                                text = "Halo, ${state.userName}",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "Temukan buku menarik di sekitarmu",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }

                        Spacer(Modifier.width(12.dp))

                        Surface(
                            modifier = Modifier
                                .size(50.dp)
                                .shadow(6.dp, CircleShape, spotColor = BrandPrimary.copy(alpha = 0.2f)),
                            shape = CircleShape,
                            color = BrandPrimarySoft,
                            border = BorderStroke(2.dp, SurfaceWhite)
                        ) {
                            if (!state.userPhotoUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = state.userPhotoUrl,
                                    contentDescription = "Avatar",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = state.userName.firstOrNull()?.uppercase() ?: "A",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = BrandPrimary
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(18.dp))

                    ArsipSearchBar(
                        query = state.searchQuery,
                        onQueryChange = { vm.onSearchQueryChange(it) },
                        placeholder = "Cari judul, penulis, atau kategori..."
                    )
                }
            }

            // Filter Pills
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(horizontal = 20.dp)
                ) {
                    item {
                        HomeFilterPill(
                            label = "Terdekat",
                            icon = Icons.Default.LocationOn,
                            selected = state.selectedFilter == "terdekat",
                            onClick = {
                                val hasPermission = ContextCompat.checkSelfPermission(
                                    context, Manifest.permission.ACCESS_FINE_LOCATION
                                ) == PackageManager.PERMISSION_GRANTED
                                if (hasPermission) {
                                    vm.onFilterSelect("terdekat")
                                } else {
                                    vm.onFilterSelect("terdekat")
                                    locationPermissionLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_FINE_LOCATION,
                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                        )
                                    )
                                }
                            }
                        )
                    }
                    item {
                        HomeFilterPill(
                            label = "Terbaru",
                            icon = Icons.Default.Schedule,
                            selected = state.selectedFilter == "terbaru",
                            onClick = { vm.onFilterSelect("terbaru") }
                        )
                    }
                    item {
                        HomeFilterPill(
                            label = "Semua",
                            icon = Icons.Default.AutoAwesome,
                            selected = state.selectedFilter == "semua",
                            onClick = { vm.onFilterSelect("semua") }
                        )
                    }
                }
                Spacer(Modifier.height(22.dp))
            }

            // Highlighted Books Carousel
            if (state.highlightedBooks.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "Pilihan Terbaik",
                        subtitle = "Koleksi populer siap dipinjam",
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                    Spacer(Modifier.height(14.dp))
                }

                item {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        contentPadding = PaddingValues(horizontal = 20.dp)
                    ) {
                        items(
                            items = state.highlightedBooks,
                            key = { "feat_${it.id}" }
                        ) { book ->
                            FeaturedBookCard(
                                book = book,
                                onClick = { onClickBook(book.id) }
                            )
                        }
                    }
                    Spacer(Modifier.height(26.dp))
                }
            }

            // Nearby Books Section
            item {
                SectionHeader(
                    title = when (state.selectedFilter) {
                        "terdekat" -> "Buku di Sekitar"
                        "terbaru" -> "Baru Ditambahkan"
                        else -> "Semua Koleksi"
                    },
                    subtitle = "${state.nearbyBooks.size} buku tersedia untuk dipinjam",
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
                Spacer(Modifier.height(12.dp))
            }

            if (state.isLoading) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = BrandPrimary, strokeWidth = 3.dp)
                    }
                }
            } else if (state.nearbyBooks.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Default.MenuBook,
                        title = "Belum ada buku ditemukan",
                        subtitle = if (state.selectedFilter == "terdekat")
                            "Coba pilih filter 'Semua' atau 'Terbaru', atau bagikan bukumu sendiri!"
                        else
                            "Bagikan buku koleksimu untuk mulai membangun komunitas membaca.",
                        actionLabel = if (state.selectedFilter == "terdekat") "Lihat Semua Buku" else "Bagikan Buku",
                        onAction = {
                            if (state.selectedFilter == "terdekat") vm.onFilterSelect("semua")
                            else onAddBook()
                        },
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                }
            } else {
                itemsIndexed(
                    items = state.nearbyBooks,
                    key = { index, book -> "${book.id}_$index" }
                ) { _, book ->
                    BookListCard(
                        book = book,
                        locationLabel = state.calculateDistance(book),
                        onClick = { onClickBook(book.id) },
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // Modern Extended FAB
        FloatingActionButton(
            onClick = onAddBook,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 16.dp)
                .shadow(12.dp, RoundedCornerShape(18.dp), spotColor = BrandPrimary.copy(alpha = 0.35f)),
            containerColor = BrandPrimary,
            contentColor = Color.White,
            shape = RoundedCornerShape(18.dp)
        ) {
            Icon(
                Icons.Default.Add,
                contentDescription = "Tambah Buku",
                modifier = Modifier.size(26.dp)
            )
        }
    }
}

@Composable
private fun HomeFilterPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(50),
        color = if (selected) BrandPrimary else SurfaceWhite,
        border = if (selected) null else BorderStroke(1.dp, BorderLight)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) Color.White else BrandPrimary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) Color.White else TextPrimary
            )
        }
    }
}
