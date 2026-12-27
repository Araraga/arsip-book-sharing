package com.example.arsip.ui.map

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.arsip.data.BooksRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import org.osmdroid.util.GeoPoint
import javax.inject.Inject

@HiltViewModel
class MapPickerViewModel @Inject constructor(
    private val booksRepo: BooksRepository
) : ViewModel() {
    var accountCityPoint by mutableStateOf<GeoPoint?>(null)
        private set
    var accountCityLabel by mutableStateOf("")
        private set

    init {
        viewModelScope.launch {
            val (addr, lat, lng) = booksRepo.getMyAddress()
            accountCityLabel = addr
            if (lat != null && lng != null && (lat != 0.0 || lng != 0.0)) {
                accountCityPoint = GeoPoint(lat, lng)
            } else if (addr.isNotBlank()) {
                accountCityPoint = geocodeAddressText(addr)
            }
        }
    }
}
