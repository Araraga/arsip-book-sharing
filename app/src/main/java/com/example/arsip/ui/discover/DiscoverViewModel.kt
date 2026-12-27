package com.example.arsip.ui.discover

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.arsip.data.Book
import com.example.arsip.data.BooksRepository
import com.example.arsip.ui.map.calculateDistanceKm
import com.example.arsip.ui.map.geocodeAddressText
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import org.osmdroid.util.GeoPoint
import javax.inject.Inject

enum class DiscoverSort { NEWEST, NEAREST }

@HiltViewModel
class DiscoverViewModel @Inject constructor(
    private val repo: BooksRepository
) : ViewModel() {
    val allBooks: StateFlow<List<Book>> = repo.allBooksFlow()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val query = MutableStateFlow("")
    val selectedCategory = MutableStateFlow("")
    val sort = MutableStateFlow(DiscoverSort.NEWEST)

    // Account city location
    var accountLat by mutableStateOf<Double?>(null)
    var accountLng by mutableStateOf<Double?>(null)
    var accountCityLabel by mutableStateOf("")

    // Active map center (defaults to account city, can switch to GPS)
    var activeLat by mutableStateOf<Double?>(null)
    var activeLng by mutableStateOf<Double?>(null)
    var usingGps by mutableStateOf(false)

    val categories: StateFlow<List<String>> = allBooks.map { list ->
        list.map { it.category }.filter { it.isNotBlank() }.distinct().sorted()
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val filtered: StateFlow<List<Book>> = combine(allBooks, query, selectedCategory, sort) { books, q, cat, s ->
        var res = books.asSequence()
            .filter { it.isAvailable }
            .filter {
                val qq = q.trim().lowercase()
                if (qq.isBlank()) true else
                    it.title.lowercase().contains(qq) ||
                        it.author.lowercase().contains(qq) ||
                        it.category.lowercase().contains(qq) ||
                        it.addressText.lowercase().contains(qq)
            }
            .filter {
                val c = cat.trim()
                if (c.isBlank()) true else it.category.equals(c, ignoreCase = true)
            }

        res = when (s) {
            DiscoverSort.NEWEST -> res.sortedByDescending {
                runCatching { it.createdAt.toDate().time }.getOrDefault(0L)
            }
            DiscoverSort.NEAREST -> res.sortedWith(compareBy { bookDistanceKm(it) ?: Double.MAX_VALUE })
        }

        res.toList()
    }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    fun bookDistanceKm(b: Book): Double? {
        val la = b.lat ?: return null
        val ln = b.lng ?: return null
        val ula = activeLat ?: accountLat ?: return null
        val uln = activeLng ?: accountLng ?: return null
        return calculateDistanceKm(ula, uln, la, ln)
    }

    fun formatLocationLabel(b: Book): String {
        val city = b.addressText.split(",").firstOrNull()?.trim()?.ifBlank { null } ?: "Lokasi"
        val dist = bookDistanceKm(b) ?: return city
        val distText = when {
            dist < 1.0 -> "${(dist * 1000).toInt()} m"
            dist < 10.0 -> String.format("%.1f km", dist)
            else -> "${dist.toInt()} km"
        }
        return "$city • $distText"
    }

    fun switchToGps(gps: GeoPoint) {
        activeLat = gps.latitude
        activeLng = gps.longitude
        usingGps = true
    }

    fun switchToAccountCity() {
        if (accountLat != null && accountLng != null) {
            activeLat = accountLat
            activeLng = accountLng
            usingGps = false
        }
    }

    init {
        viewModelScope.launch {
            runCatching { repo.getMyAddress() }
                .onSuccess { (addr, la, ln) ->
                    accountCityLabel = addr.split(",").firstOrNull()?.trim().orEmpty()
                    if (la != null && ln != null && (la != 0.0 || ln != 0.0)) {
                        accountLat = la
                        accountLng = ln
                        if (!usingGps) {
                            activeLat = la
                            activeLng = ln
                        }
                    } else if (addr.isNotBlank()) {
                        val gp = geocodeAddressText(addr)
                        if (gp != null) {
                            accountLat = gp.latitude
                            accountLng = gp.longitude
                            if (!usingGps) {
                                activeLat = gp.latitude
                                activeLng = gp.longitude
                            }
                        }
                    }
                }
        }
    }
}
