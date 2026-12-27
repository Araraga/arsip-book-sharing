package com.example.arsip.ui.home

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.arsip.data.Book
import com.example.arsip.data.BooksRepository
import com.example.arsip.data.ProfileRepository
import com.example.arsip.ui.map.calculateDistanceKm
import com.example.arsip.ui.map.geocodeAddressText
import com.google.android.gms.maps.model.LatLng
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HomeState(
    val userName: String = "User",
    val userCity: String = "",
    val userPhotoUrl: String? = null,
    val searchQuery: String = "",
    val selectedFilter: String = "terdekat",
    val radiusKm: Float = 25f,
    val userLocation: LatLng? = null,
    val allBooks: List<Book> = emptyList(),
    val nearbyBooks: List<Book> = emptyList(),
    val highlightedBooks: List<Book> = emptyList(),
    val isLoading: Boolean = true,
    val errorMessage: String? = null
) {
    fun calculateDistance(book: Book): String {
        val area = book.addressText.split(",").firstOrNull()?.trim()?.ifBlank { null }
            ?: "Lokasi tidak diketahui"

        if (userLocation == null || book.lat == null || book.lng == null) {
            return area
        }

        val distance = calculateDistanceKm(
            userLocation.latitude,
            userLocation.longitude,
            book.lat,
            book.lng
        )

        val distanceString = when {
            distance < 1.0 -> "${(distance * 1000).toInt()} m"
            distance < 10.0 -> String.format("%.1f km", distance)
            else -> "${distance.toInt()} km"
        }

        return "$area • $distanceString"
    }
}

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val booksRepository: BooksRepository,
    private val profileRepository: ProfileRepository
) : ViewModel() {

    private val _state = MutableStateFlow(HomeState())
    val state: StateFlow<HomeState> = _state.asStateFlow()

    init {
        loadUserProfile()
        loadBooks()
    }

    private fun loadUserProfile() {
        viewModelScope.launch {
            profileRepository.meFlow()
                .catch { e ->
                    Log.e("HomeViewModel", "Error loading profile", e)
                    emit(null)
                }
                .collectLatest { userProfile ->
                    var userLocation = userProfile?.let { profile ->
                        if (profile.latitude != 0.0 || profile.longitude != 0.0) {
                            LatLng(profile.latitude, profile.longitude)
                        } else {
                            null
                        }
                    }

                    val cityLabel = userProfile?.address
                        ?.split(",")
                        ?.firstOrNull()
                        ?.trim()
                        .orEmpty()

                    if (userLocation == null && !userProfile?.address.isNullOrBlank()) {
                        val gp = runCatching { geocodeAddressText(userProfile!!.address) }.getOrNull()
                        if (gp != null) {
                            userLocation = LatLng(gp.latitude, gp.longitude)
                        }
                    }

                    _state.update {
                        it.copy(
                            userName = userProfile?.displayName?.takeIf { n -> n.isNotBlank() && n != "-" } ?: "Pembaca",
                            userCity = cityLabel,
                            userPhotoUrl = userProfile?.photoUrl?.takeIf { u -> u.isNotBlank() },
                            userLocation = userLocation
                        )
                    }
                    applyFilters()
                }
        }
    }

    fun loadBooks() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, errorMessage = null) }

            booksRepository.allBooksFlow()
                .catch { e ->
                    Log.e("HomeViewModel", "Error loading books", e)
                    emit(emptyList())
                }
                .collectLatest { books ->
                    val filtered = filterBooks(books)
                    _state.update { currentState ->
                        currentState.copy(
                            allBooks = books,
                            nearbyBooks = filtered,
                            highlightedBooks = books.filter { it.isAvailable }.take(6),
                            isLoading = false,
                            errorMessage = null
                        )
                    }
                }
        }
    }

    fun onSearchQueryChange(query: String) {
        _state.update { it.copy(searchQuery = query) }
        applyFilters()
    }

    fun onFilterSelect(filter: String) {
        _state.update { it.copy(selectedFilter = filter) }
        applyFilters()
    }

    fun onLocationPermissionGranted() {
        loadUserProfile()
    }

    private fun applyFilters() {
        runCatching {
            val currentState = _state.value
            val filtered = filterBooks(currentState.allBooks)
            _state.update { it.copy(nearbyBooks = filtered) }
        }
    }

    private fun filterBooks(books: List<Book>): List<Book> {
        val currentState = _state.value
        val currentUserId = booksRepository.getCurrentUserId()

        var filteredBooks = books.filter { it.ownerId != currentUserId && it.isAvailable }

        if (currentState.searchQuery.isNotBlank()) {
            val query = currentState.searchQuery.lowercase()
            filteredBooks = filteredBooks.filter { book ->
                book.title.lowercase().contains(query) ||
                    book.author.lowercase().contains(query) ||
                    book.category.lowercase().contains(query) ||
                    book.desc.lowercase().contains(query) ||
                    book.addressText.lowercase().contains(query)
            }
        }

        val userLocation = currentState.userLocation
        if (userLocation != null && currentState.selectedFilter == "terdekat") {
            filteredBooks = filteredBooks.filter { book ->
                if (book.lat != null && book.lng != null) {
                    calculateDistanceKm(
                        userLocation.latitude,
                        userLocation.longitude,
                        book.lat,
                        book.lng
                    ) <= 25.0
                } else {
                    false
                }
            }.sortedBy { book ->
                if (book.lat != null && book.lng != null) {
                    calculateDistanceKm(
                        userLocation.latitude,
                        userLocation.longitude,
                        book.lat,
                        book.lng
                    )
                } else {
                    Double.MAX_VALUE
                }
            }
        } else if (currentState.selectedFilter == "terbaru") {
            filteredBooks = filteredBooks.sortedByDescending {
                runCatching { it.createdAt.toDate().time }.getOrDefault(0L)
            }
        }

        return filteredBooks
    }
}
