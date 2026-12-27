package com.example.arsip.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import javax.inject.Inject
import javax.inject.Singleton

data class IndonesianCity(
    val id: String,
    val name: String,
    val provinceName: String
) {
    val displayName: String
        get() = if (provinceName.isNotBlank()) "$name, $provinceName" else name
}

@Singleton
class IndonesiaCityRepository @Inject constructor(
    private val client: OkHttpClient
) {
    private val mutex = Mutex()
    private var cachedCities: List<IndonesianCity>? = null

    suspend fun getAllCities(): List<IndonesianCity> {
        cachedCities?.let { if (it.isNotEmpty()) return it }
        return mutex.withLock {
            cachedCities?.let { if (it.isNotEmpty()) return@withLock it }
            val fetched = fetchAllCitiesFromApi()
            if (fetched.isNotEmpty()) {
                cachedCities = fetched
            }
            fetched
        }
    }

    suspend fun searchCities(query: String, limit: Int = 12): List<IndonesianCity> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return emptyList()
        val all = getAllCities()
        return all.filter {
            it.name.lowercase().contains(q) || it.provinceName.lowercase().contains(q)
        }.sortedWith(
            compareBy<IndonesianCity> {
                !it.name.lowercase().removePrefix("kota ").removePrefix("kabupaten ").startsWith(q)
            }.thenBy { it.name }
        ).take(limit)
    }

    suspend fun geocodeCity(city: IndonesianCity): Pair<Double, Double>? = withContext(Dispatchers.IO) {
        val queries = listOf(
            "${city.name}, ${city.provinceName}, Indonesia",
            "${city.name.removePrefix("Kota ").removePrefix("Kabupaten ")}, Indonesia"
        )
        for (q in queries) {
            val encoded = URLEncoder.encode(q, Charsets.UTF_8.name())
            // Try Photon first (fast, clean), then Nominatim
            val photonUrl = "https://photon.komoot.io/api/?q=$encoded&limit=1"
            val photonResult = runCatching {
                val req = Request.Builder()
                    .url(photonUrl)
                    .header("User-Agent", "ArsipBookApp/1.0")
                    .build()
                client.newCall(req).execute().use { res ->
                    if (!res.isSuccessful) return@use null
                    val features = JSONObject(res.body?.string() ?: "{}").optJSONArray("features")
                        ?: return@use null
                    if (features.length() == 0) return@use null
                    val coords = features.getJSONObject(0)
                        .getJSONObject("geometry")
                        .getJSONArray("coordinates")
                    // GeoJSON is [lon, lat]
                    Pair(coords.getDouble(1), coords.getDouble(0))
                }
            }.getOrNull()
            if (photonResult != null) return@withContext photonResult

            val nomUrl = "https://nominatim.openstreetmap.org/search?format=jsonv2&countrycodes=id&limit=1&q=$encoded"
            val nomResult = runCatching {
                val req = Request.Builder()
                    .url(nomUrl)
                    .header("User-Agent", "ArsipBookApp/1.0")
                    .build()
                client.newCall(req).execute().use { res ->
                    if (!res.isSuccessful) return@use null
                    val arr = JSONArray(res.body?.string() ?: "[]")
                    if (arr.length() == 0) return@use null
                    val obj = arr.getJSONObject(0)
                    Pair(obj.getString("lat").toDouble(), obj.getString("lon").toDouble())
                }
            }.getOrNull()
            if (nomResult != null) return@withContext nomResult
        }
        null
    }

    private suspend fun fetchAllCitiesFromApi(): List<IndonesianCity> = withContext(Dispatchers.IO) {
        val baseUrls = listOf(
            "https://emsifa.github.io/api-wilayah-indonesia/api",
            "https://www.emsifa.com/api-wilayah-indonesia/api"
        )
        for (base in baseUrls) {
            val result = runCatching {
                val provinces = fetchJsonArray("$base/provinces.json")
                if (provinces.length() == 0) return@runCatching emptyList()
                coroutineScope {
                    (0 until provinces.length()).map { i ->
                        val provObj = provinces.getJSONObject(i)
                        val provId = provObj.getString("id")
                        val provName = toTitleCase(provObj.getString("name"))
                        async(Dispatchers.IO) {
                            runCatching {
                                val regencies = fetchJsonArray("$base/regencies/$provId.json")
                                (0 until regencies.length()).map { j ->
                                    val reg = regencies.getJSONObject(j)
                                    IndonesianCity(
                                        id = reg.getString("id"),
                                        name = toTitleCase(reg.getString("name")),
                                        provinceName = provName
                                    )
                                }
                            }.getOrElse { emptyList() }
                        }
                    }.awaitAll().flatten().sortedBy { it.name }
                }
            }.getOrElse { emptyList() }

            if (result.isNotEmpty()) return@withContext result
        }
        emptyList()
    }

    private fun fetchJsonArray(url: String): JSONArray {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "ArsipBookApp/1.0")
            .build()
        client.newCall(req).execute().use { res ->
            if (!res.isSuccessful) return JSONArray()
            return JSONArray(res.body?.string() ?: "[]")
        }
    }

    private fun toTitleCase(raw: String): String {
        return raw.lowercase()
            .split(" ")
            .filter { it.isNotBlank() }
            .joinToString(" ") { word ->
                when (word) {
                    "dki" -> "DKI"
                    "di" -> "DI"
                    else -> word.replaceFirstChar { it.titlecase() }
                }
            }
    }
}
