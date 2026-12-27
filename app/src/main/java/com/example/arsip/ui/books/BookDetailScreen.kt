package com.example.arsip.ui.books

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.example.arsip.R
import com.example.arsip.ui.components.CategoryPill
import com.example.arsip.ui.theme.*
import java.net.URLEncoder

@Composable
fun BookDetailScreen(
    navController: NavController,
    bookId: String,
    vm: BookDetailViewModel = hiltViewModel()
) {
    val book by vm.book.collectAsState()
    val owner by vm.owner.collectAsState()
    val isOwner by remember { derivedStateOf { vm.isOwner } }
    val context = LocalContext.current
    var showDeleteDialog by remember { mutableStateOf(false) }

    fun openWhatsApp(phoneNumber: String, bookTitle: String) {
        runCatching {
            val message = "Halo, saya tertarik meminjam buku \"$bookTitle\" yang Anda tawarkan di Arsip. Apakah masih tersedia?"
            val encodedMessage = URLEncoder.encode(message, "UTF-8")
            val formattedPhone = phoneNumber.replace("+", "").replace("-", "").replace(" ", "")
            val internationalPhone = if (formattedPhone.startsWith("08")) {
                "62${formattedPhone.substring(1)}"
            } else {
                formattedPhone
            }
            val whatsappUrl = "https://wa.me/$internationalPhone?text=$encodedMessage"
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(whatsappUrl)))
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Hapus Buku", fontWeight = FontWeight.Bold) },
            text = { Text("Apakah Anda yakin ingin menghapus buku '${book?.title}'? Aksi ini tidak dapat dibatalkan.") },
            confirmButton = {
                Button(
                    onClick = {
                        vm.deleteBook { navController.popBackStack() }
                        showDeleteDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusUnavailableText),
                    shape = RoundedCornerShape(12.dp)
                ) { Text("Hapus", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Batal", fontWeight = FontWeight.Medium)
                }
            },
            shape = RoundedCornerShape(22.dp),
            containerColor = SurfaceWhite
        )
    }

    book?.let { currentBook ->
        Scaffold(
            containerColor = BgCanvas,
            contentWindowInsets = WindowInsets(0, 0, 0, 0)
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(BgCanvas)
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 32.dp)
                ) {
                // Hero Cover
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(380.dp)
                    ) {
                        AsyncImage(
                            model = currentBook.imageUrls.firstOrNull(),
                            contentDescription = "Sampul buku",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color.Black.copy(alpha = 0.35f),
                                            Color.Transparent,
                                            Color.Black.copy(alpha = 0.82f)
                                        )
                                    )
                                )
                        )

                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(start = 20.dp, end = 20.dp, bottom = 36.dp)
                        ) {
                            if (currentBook.category.isNotBlank()) {
                                CategoryPill(
                                    category = currentBook.category,
                                    containerColor = BrandPrimary,
                                    contentColor = Color.White
                                )
                                Spacer(Modifier.height(10.dp))
                            }
                            Text(
                                text = currentBook.title,
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            if (currentBook.author.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "oleh ${currentBook.author}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White.copy(alpha = 0.88f)
                                )
                            }
                        }
                    }
                }

                // Overlapping Rounded Content Sheet
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .offset(y = (-20).dp)
                            .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                            .background(BgCanvas)
                            .padding(horizontal = 20.dp, vertical = 22.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Availability Card
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            color = SurfaceWhite,
                            border = BorderStroke(1.dp, BorderLight)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (currentBook.isAvailable) StatusAvailableBg else StatusUnavailableBg
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (currentBook.isAvailable) Icons.Default.CheckCircle else Icons.Default.Cancel,
                                        contentDescription = null,
                                        tint = if (currentBook.isAvailable) StatusAvailableText else StatusUnavailableText,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                Spacer(Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Status Ketersediaan",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TextSecondary
                                    )
                                    Text(
                                        text = if (currentBook.isAvailable) "Tersedia untuk dipinjam" else "Sedang dipinjam",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (currentBook.isAvailable) StatusAvailableText else StatusUnavailableText
                                    )
                                }
                                if (isOwner) {
                                    Switch(
                                        checked = currentBook.isAvailable,
                                        onCheckedChange = { vm.toggleAvailability(it) },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = Color.White,
                                            checkedTrackColor = StatusAvailableText,
                                            uncheckedThumbColor = Color.White,
                                            uncheckedTrackColor = StatusUnavailableText
                                        )
                                    )
                                }
                            }
                        }

                        // Synopsis Card
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            color = SurfaceWhite,
                            border = BorderStroke(1.dp, BorderLight)
                        ) {
                            Column(modifier = Modifier.padding(18.dp)) {
                                Text(
                                    text = "Tentang Buku",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = currentBook.desc.ifBlank { "Tidak ada deskripsi tersedia untuk buku ini." },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                        }

                        // Location Card
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            color = BrandPrimarySoft,
                            border = BorderStroke(1.dp, BrandPrimary.copy(alpha = 0.15f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                        .background(SurfaceWhite),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.LocationOn,
                                        contentDescription = null,
                                        tint = BrandPrimary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Spacer(Modifier.width(14.dp))
                                Column {
                                    Text(
                                        text = "Lokasi Buku",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = BrandPrimary
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = currentBook.addressText.ifBlank { "Lokasi belum dicantumkan" },
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = TextPrimary
                                    )
                                }
                            }
                        }

                        // Owner Card + WhatsApp CTA (di bawah Lokasi Buku)
                        if (!isOwner) {
                            val ownerProfile = owner
                            val ownerLoaded = vm.ownerLoaded
                            val resolvedName = ownerProfile?.displayName?.takeIf { it.isNotBlank() && it != "-" }
                                ?: currentBook.ownerName.takeIf { it.isNotBlank() && it != "-" }
                            val phone = ownerProfile?.phoneNumber?.trim()?.takeIf { it.isNotBlank() }
                                ?: currentBook.ownerPhone.trim()
                            val photo = ownerProfile?.photoUrl?.takeIf { it.isNotBlank() }
                                ?: currentBook.ownerPhotoUrl.takeIf { it.isNotBlank() }
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(20.dp),
                                color = SurfaceWhite,
                                border = BorderStroke(1.dp, BorderLight)
                            ) {
                                Column(modifier = Modifier.padding(18.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        AsyncImage(
                                            model = photo,
                                            contentDescription = "Foto Pemilik",
                                            modifier = Modifier
                                                .size(52.dp)
                                                .clip(CircleShape)
                                                .background(BrandPrimarySoft),
                                            contentScale = ContentScale.Crop
                                        )
                                        Spacer(Modifier.width(14.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Pemilik Buku",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextSecondary
                                            )
                                            Text(
                                                text = when {
                                                    resolvedName != null -> resolvedName
                                                    !ownerLoaded -> "Memuat pemilik..."
                                                    else -> "Pengguna Arsip"
                                                },
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = TextPrimary
                                            )
                                            if (phone.isNotBlank()) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(
                                                        Icons.Default.Phone,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(14.dp),
                                                        tint = TextSecondary
                                                    )
                                                    Spacer(Modifier.width(4.dp))
                                                    Text(
                                                        text = phone,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = TextSecondary
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Spacer(Modifier.height(14.dp))

                                    if (phone.isNotBlank()) {
                                        Button(
                                            onClick = { openWhatsApp(phone, currentBook.title) },
                                            enabled = currentBook.isAvailable,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(50.dp),
                                            shape = RoundedCornerShape(14.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = WhatsAppGreen,
                                                disabledContainerColor = StatusMutedBg,
                                                disabledContentColor = StatusMutedText
                                            )
                                        ) {
                                            Icon(
                                                painter = painterResource(id = R.drawable.ic_whatsapp_vector),
                                                contentDescription = "WhatsApp",
                                                modifier = Modifier.size(20.dp),
                                                tint = if (currentBook.isAvailable) Color.White else StatusMutedText
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = if (currentBook.isAvailable)
                                                    "Hubungi Pemilik via WhatsApp"
                                                else
                                                    "Buku Sedang Dipinjam",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = if (currentBook.isAvailable) Color.White else StatusMutedText
                                            )
                                        }
                                    } else if (ownerLoaded) {
                                        Surface(
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(12.dp),
                                            color = SurfaceSubtle
                                        ) {
                                            Text(
                                                text = "Nomor WhatsApp pemilik belum tersedia",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextSecondary,
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

                // Floating Top Action Bar
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        modifier = Modifier
                            .size(44.dp)
                            .shadow(8.dp, CircleShape)
                            .clickable { navController.popBackStack() },
                        shape = CircleShape,
                        color = SurfaceWhite.copy(alpha = 0.94f)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Kembali",
                                tint = TextPrimary
                            )
                        }
                    }

                    if (isOwner) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Surface(
                                modifier = Modifier
                                    .size(44.dp)
                                    .shadow(8.dp, CircleShape)
                                    .clickable { navController.navigate("edit/$bookId") },
                                shape = CircleShape,
                                color = BrandPrimary
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Default.Edit,
                                        contentDescription = "Edit",
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Surface(
                                modifier = Modifier
                                    .size(44.dp)
                                    .shadow(8.dp, CircleShape)
                                    .clickable { showDeleteDialog = true },
                                shape = CircleShape,
                                color = StatusUnavailableText
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = "Hapus",
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    } ?: run {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(BgCanvas),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator(color = BrandPrimary, strokeWidth = 3.dp)
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "Memuat detail buku...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }
    }
}
