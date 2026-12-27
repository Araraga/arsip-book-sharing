package com.example.arsip.ui.auth

import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.arsip.data.AuthRepository
import com.example.arsip.data.IndonesiaCityRepository
import com.example.arsip.data.IndonesianCity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val repo: AuthRepository,
    private val cityRepo: IndonesiaCityRepository
) : ViewModel() {
    var isRegister by mutableStateOf(false)
    var email by mutableStateOf("")
    var pass by mutableStateOf("")
    var name by mutableStateOf("")
    var phoneNumber by mutableStateOf("")

    // City-only registration state
    var cityQuery by mutableStateOf("")
    var selectedCity by mutableStateOf<IndonesianCity?>(null)
    var citySuggestions by mutableStateOf<List<IndonesianCity>>(emptyList())
    var loadingCities by mutableStateOf(false)
    var cityLoadError by mutableStateOf<String?>(null)

    var lat by mutableStateOf<Double?>(null)
    var lng by mutableStateOf<Double?>(null)
    var busy by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)

    private var searchJob: Job? = null

    fun preloadCities() {
        viewModelScope.launch {
            if (cityRepo.getAllCities().isEmpty()) {
                cityLoadError = "Gagal memuat daftar kota. Periksa koneksi internet."
            } else {
                cityLoadError = null
            }
        }
    }

    fun onCityQueryChange(query: String) {
        cityQuery = query
        if (selectedCity?.displayName != query) {
            selectedCity = null
            lat = null
            lng = null
        }
        searchJob?.cancel()
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            citySuggestions = emptyList()
            loadingCities = false
            return
        }
        searchJob = viewModelScope.launch {
            loadingCities = true
            delay(180)
            val results = runCatching { cityRepo.searchCities(trimmed) }.getOrElse { emptyList() }
            citySuggestions = results
            loadingCities = false
            cityLoadError = if (results.isEmpty() && cityRepo.getAllCities().isEmpty()) {
                "Gagal memuat daftar kota Indonesia"
            } else {
                null
            }
        }
    }

    fun onCitySelected(city: IndonesianCity) {
        selectedCity = city
        cityQuery = city.displayName
        citySuggestions = emptyList()
        error = null
        viewModelScope.launch {
            val coords = cityRepo.geocodeCity(city)
            if (coords != null && selectedCity?.id == city.id) {
                lat = coords.first
                lng = coords.second
            }
        }
    }

    fun submit(onAuthed: () -> Unit) = viewModelScope.launch {
        error = validate()
        if (error != null) return@launch
        busy = true
        runCatching {
            if (isRegister) {
                val city = selectedCity ?: error("Pilih kota dari daftar")
                var resolvedLat = lat
                var resolvedLng = lng
                if (resolvedLat == null || resolvedLng == null) {
                    val coords = cityRepo.geocodeCity(city)
                    resolvedLat = coords?.first
                    resolvedLng = coords?.second
                }
                repo.register(
                    email.trim(),
                    pass,
                    name.trim(),
                    phoneNumber.trim(),
                    city.displayName,
                    resolvedLat,
                    resolvedLng
                )
            } else {
                repo.login(email.trim(), pass)
            }
        }.onSuccess { onAuthed() }
            .onFailure { e -> error = toHumanMessage(e) }
        busy = false
    }

    fun guest(onAuthed: () -> Unit) = viewModelScope.launch {
        busy = true
        runCatching { repo.guest() }
            .onSuccess { onAuthed() }
            .onFailure { e -> error = toHumanMessage(e) }
        busy = false
    }

    private fun validate(): String? {
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) return "Email tidak valid"
        if (pass.length < 6) return "Password minimal 6 karakter"
        if (isRegister && name.isBlank()) return "Nama tidak boleh kosong"
        if (isRegister && phoneNumber.isBlank()) return "Nomor WhatsApp tidak boleh kosong"
        if (isRegister && selectedCity == null) return "Pilih kota dari daftar kota Indonesia yang tersedia"
        return null
    }

    private fun toHumanMessage(e: Throwable): String {
        val msg = e.message ?: return "Terjadi kesalahan"
        return when {
            msg.contains("INVALID_LOGIN_CREDENTIALS", true) -> "Email atau password salah"
            msg.contains("WEAK_PASSWORD", true) -> "Password terlalu lemah (min 6)"
            msg.contains("EMAIL_EXISTS", true) || msg.contains("email address is already in use", true) -> "Email sudah terdaftar"
            msg.contains("TOO_MANY_REQUESTS", true) -> "Terlalu banyak percobaan. Coba lagi nanti."
            else -> msg
        }
    }
}
