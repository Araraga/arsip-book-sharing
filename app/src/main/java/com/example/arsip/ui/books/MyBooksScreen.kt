package com.example.arsip.ui.books

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.arsip.ui.components.BookListCard
import com.example.arsip.ui.components.EmptyStateCard
import com.example.arsip.ui.theme.*

@Composable
fun MyBooksScreen(
    onClickBook: (String) -> Unit,
    onAddBook: () -> Unit = {},
    vm: MyBooksViewModel = hiltViewModel()
) {
    val items by vm.items.collectAsState()
    val loading by vm.loading.collectAsState()
    var filter by remember { mutableStateOf("all") }

    val filteredItems = remember(items, filter) {
        when (filter) {
            "available" -> items.filter { it.isAvailable }
            "borrowed" -> items.filter { !it.isAvailable }
            else -> items
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgCanvas)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Buku Saya",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Text(
                    text = "Kelola koleksi buku yang kamu bagikan",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = BrandPrimarySoft
            ) {
                Text(
                    text = "${items.size} Buku",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = BrandPrimary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 20.dp)
        ) {
            item {
                MyBookFilterChip("Semua", filter == "all") { filter = "all" }
            }
            item {
                MyBookFilterChip("Tersedia", filter == "available") { filter = "available" }
            }
            item {
                MyBookFilterChip("Dipinjam", filter == "borrowed") { filter = "borrowed" }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        when {
            loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = BrandPrimary, strokeWidth = 3.dp)
            }
            filteredItems.isEmpty() -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                EmptyStateCard(
                    icon = Icons.Default.LibraryBooks,
                    title = if (items.isEmpty()) "Belum ada buku" else "Tidak ada buku di filter ini",
                    subtitle = if (items.isEmpty())
                        "Tambahkan buku pertamamu untuk mulai berbagi dengan pembaca lain."
                    else
                        "Coba pilih filter status lainnya.",
                    actionLabel = if (items.isEmpty()) "Tambah Buku" else null,
                    onAction = if (items.isEmpty()) onAddBook else null
                )
            }
            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    itemsIndexed(
                        items = filteredItems,
                        key = { idx, book -> "${book.id}_$idx" }
                    ) { _, book ->
                        BookListCard(
                            book = book,
                            locationLabel = book.addressText.split(",").firstOrNull()?.trim(),
                            showStatus = true,
                            onClick = { onClickBook(book.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MyBookFilterChip(
    label: String,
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
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) Color.White else TextPrimary,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )
    }
}
