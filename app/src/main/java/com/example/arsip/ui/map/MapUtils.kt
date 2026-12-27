package com.example.arsip.ui.map

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.location.LocationManager
import androidx.core.graphics.drawable.toBitmap
import coil.ImageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase
import org.osmdroid.util.GeoPoint
import org.osmdroid.util.MapTileIndex
import java.net.URLEncoder
import kotlin.coroutines.resume
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Clean, modern ArcGIS World Street Map tile source (no API key required).
 */
object CleanMapTileSource : OnlineTileSourceBase(
    "ArcGISWorldStreetMap",
    0,
    19,
    256,
    "",
    arrayOf(
        "https://server.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer/tile/"
    )
) {
    override fun getTileURLString(pMapTileIndex: Long): String {
        val z = MapTileIndex.getZoom(pMapTileIndex)
        val x = MapTileIndex.getX(pMapTileIndex)
        val y = MapTileIndex.getY(pMapTileIndex)
        return "$baseUrl$z/$y/$x"
    }
}

private val pinImageLoaderCache = java.util.WeakHashMap<Context, ImageLoader>()

private fun getPinImageLoader(context: Context): ImageLoader {
    val appCtx = context.applicationContext
    return synchronized(pinImageLoaderCache) {
        pinImageLoaderCache.getOrPut(appCtx) { ImageLoader(appCtx) }
    }
}

fun createDefaultPinDrawable(context: Context): Drawable {
    return buildCircularPinDrawable(context, null)
}

suspend fun createBookPinDrawable(context: Context, imageUrl: String?): Drawable {
    if (imageUrl.isNullOrBlank()) {
        return withContext(Dispatchers.Main) { buildCircularPinDrawable(context, null) }
    }
    val bitmap = withContext(Dispatchers.IO) {
        runCatching {
            val req = ImageRequest.Builder(context)
                .data(imageUrl)
                .size(160, 160)
                .allowHardware(false)
                .build()
            val result = getPinImageLoader(context).execute(req)
            if (result is SuccessResult) {
                result.drawable.toBitmap(160, 160, Bitmap.Config.ARGB_8888)
            } else {
                null
            }
        }.getOrNull()
    }
    return buildCircularPinDrawable(context, bitmap)
}

private fun buildCircularPinDrawable(context: Context, coverBitmap: Bitmap?): Drawable {
    val density = context.resources.displayMetrics.density
    val circleSize = (46 * density).toInt()
    val pointerHeight = (10 * density).toInt()
    val shadowPad = (4 * density).toInt()
    val width = circleSize + shadowPad * 2
    val height = circleSize + pointerHeight + shadowPad * 2

    val output = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(output)

    val cx = width / 2f
    val cy = shadowPad + circleSize / 2f
    val outerRadius = circleSize / 2f
    val borderWidth = 3f * density
    val innerRadius = outerRadius - borderWidth

    // Subtle drop shadow
    val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(45, 25, 20, 60)
        style = Paint.Style.FILL
    }
    canvas.drawCircle(cx, cy + 2f * density, outerRadius, shadowPaint)

    // Pointer triangle at bottom
    val brandColor = Color.parseColor("#5B4FE9")
    val pointerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = brandColor
        style = Paint.Style.FILL
    }
    val pointerPath = Path().apply {
        moveTo(cx - 7f * density, cy + outerRadius - 3f * density)
        lineTo(cx + 7f * density, cy + outerRadius - 3f * density)
        lineTo(cx, height - shadowPad.toFloat())
        close()
    }
    canvas.drawPath(pointerPath, pointerPaint)

    // Outer brand ring + white ring
    val outerRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = brandColor
        style = Paint.Style.FILL
    }
    canvas.drawCircle(cx, cy, outerRadius, outerRingPaint)

    val whiteRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.FILL
    }
    canvas.drawCircle(cx, cy, outerRadius - 1.5f * density, whiteRingPaint)

    if (coverBitmap != null) {
        val scaled = centerCropSquare(coverBitmap, (innerRadius * 2).toInt().coerceAtLeast(1))
        val shader = BitmapShader(scaled, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        val matrix = android.graphics.Matrix().apply {
            setTranslate(cx - innerRadius, cy - innerRadius)
        }
        shader.setLocalMatrix(matrix)
        val imgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.shader = shader
        }
        canvas.drawCircle(cx, cy, innerRadius, imgPaint)
    } else {
        val fallbackBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F0EEFF")
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx, cy, innerRadius, fallbackBg)

        // Minimal book glyph in center
        val bookPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = brandColor
            style = Paint.Style.FILL
        }
        val bw = innerRadius * 0.78f
        val bh = innerRadius * 0.92f
        val left = cx - bw / 2f
        val top = cy - bh / 2f
        canvas.drawRoundRect(left, top, left + bw, top + bh, 3f * density, 3f * density, bookPaint)
        val spinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            strokeWidth = 1.6f * density
        }
        canvas.drawLine(left + bw * 0.28f, top + 3f * density, left + bw * 0.28f, top + bh - 3f * density, spinePaint)
    }

    return BitmapDrawable(context.resources, output)
}

private fun centerCropSquare(src: Bitmap, size: Int): Bitmap {
    val minDim = minOf(src.width, src.height)
    val x = (src.width - minDim) / 2
    val y = (src.height - minDim) / 2
    val cropped = Bitmap.createBitmap(src, x, y, minDim, minDim)
    return Bitmap.createScaledBitmap(cropped, size, size, true)
}

@SuppressLint("MissingPermission")
suspend fun fetchDeviceLocation(context: Context): GeoPoint? = suspendCancellableCoroutine { cont ->
    val fused = LocationServices.getFusedLocationProviderClient(context)
    val cts = CancellationTokenSource()
    cont.invokeOnCancellation { cts.cancel() }

    fused.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.token)
        .addOnSuccessListener { loc ->
            if (loc != null) {
                cont.resume(GeoPoint(loc.latitude, loc.longitude))
            } else {
                // Fallback to last known location
                fused.lastLocation
                    .addOnSuccessListener { last ->
                        if (last != null) {
                            cont.resume(GeoPoint(last.latitude, last.longitude))
                        } else {
                            cont.resume(fallbackLocationManager(context))
                        }
                    }
                    .addOnFailureListener { cont.resume(fallbackLocationManager(context)) }
            }
        }
        .addOnFailureListener {
            cont.resume(fallbackLocationManager(context))
        }
}

@SuppressLint("MissingPermission")
private fun fallbackLocationManager(context: Context): GeoPoint? {
    return runCatching {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val gps = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)
        val net = lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
        val best = gps ?: net
        best?.let { GeoPoint(it.latitude, it.longitude) }
    }.getOrNull()
}

data class PlaceSuggestion(
    val primary: String,
    val secondary: String,
    val lat: Double,
    val lon: Double
)

private val sharedMapHttpClient by lazy { OkHttpClient() }

suspend fun searchPlacesIndonesia(query: String): List<PlaceSuggestion> = withContext(Dispatchers.IO) {
    val encoded = URLEncoder.encode(query, Charsets.UTF_8.name())
    // Photon API with Indonesia center bias (-2.5, 118.0)
    val photonUrl = "https://photon.komoot.io/api/?q=$encoded&limit=8&lat=-6.2&lon=106.8"
    val photonResults = runCatching {
        val req = Request.Builder()
            .url(photonUrl)
            .header("User-Agent", "ArsipBookApp/1.0")
            .build()
        sharedMapHttpClient.newCall(req).execute().use { res ->
            if (!res.isSuccessful) return@use emptyList()
            val features = JSONObject(res.body?.string() ?: "{}").optJSONArray("features")
                ?: return@use emptyList()
            buildList {
                for (i in 0 until features.length()) {
                    val f = features.getJSONObject(i)
                    val props = f.optJSONObject("properties") ?: continue
                    val countryCode = props.optString("countrycode")
                    if (countryCode.isNotBlank() && !countryCode.equals("ID", ignoreCase = true)) continue
                    val coords = f.getJSONObject("geometry").getJSONArray("coordinates")
                    val name = props.optString("name").ifBlank {
                        props.optString("city").ifBlank { props.optString("state") }
                    }
                    if (name.isBlank()) continue
                    val secondary = listOf(
                        props.optString("city"),
                        props.optString("county"),
                        props.optString("state")
                    ).filter { it.isNotBlank() && !it.equals(name, ignoreCase = true) }
                        .distinct()
                        .joinToString(", ")
                    add(
                        PlaceSuggestion(
                            primary = name,
                            secondary = secondary,
                            lat = coords.getDouble(1),
                            lon = coords.getDouble(0)
                        )
                    )
                }
            }
        }
    }.getOrElse { emptyList() }

    if (photonResults.isNotEmpty()) return@withContext photonResults

    // Fallback to Nominatim Indonesia
    val nomUrl = "https://nominatim.openstreetmap.org/search?format=jsonv2&addressdetails=1&countrycodes=id&limit=8&accept-language=id&q=$encoded"
    runCatching {
        val req = Request.Builder()
            .url(nomUrl)
            .header("User-Agent", "ArsipBookApp/1.0")
            .build()
        sharedMapHttpClient.newCall(req).execute().use { res ->
            if (!res.isSuccessful) return@use emptyList()
            val arr = JSONArray(res.body?.string() ?: "[]")
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val addr = o.optJSONObject("address")
                    val primary = addr?.optString("city")?.takeIf { it.isNotBlank() }
                        ?: addr?.optString("town")?.takeIf { it.isNotBlank() }
                        ?: o.optString("display_name").split(",").firstOrNull()?.trim().orEmpty()
                    val secondary = listOfNotNull(
                        addr?.optString("county")?.takeIf { it.isNotBlank() },
                        addr?.optString("state")?.takeIf { it.isNotBlank() }
                    ).joinToString(", ")
                    add(
                        PlaceSuggestion(
                            primary = primary,
                            secondary = secondary,
                            lat = o.getString("lat").toDouble(),
                            lon = o.getString("lon").toDouble()
                        )
                    )
                }
            }
        }
    }.getOrElse { emptyList() }
}

suspend fun reverseGeocodeClean(lat: Double, lon: Double): String? = withContext(Dispatchers.IO) {
    val url = "https://nominatim.openstreetmap.org/reverse?format=jsonv2&lat=$lat&lon=$lon&accept-language=id"
    runCatching {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "ArsipBookApp/1.0")
            .build()
        sharedMapHttpClient.newCall(req).execute().use { res ->
            if (!res.isSuccessful) return@use null
            val obj = JSONObject(res.body?.string() ?: return@use null)
            val addr = obj.optJSONObject("address")
            if (addr != null) {
                val city = addr.optString("city").ifBlank {
                    addr.optString("town").ifBlank {
                        addr.optString("county").ifBlank { addr.optString("municipality") }
                    }
                }
                val suburb = addr.optString("suburb").ifBlank { addr.optString("village") }
                val state = addr.optString("state")
                val parts = listOf(suburb, city, state).filter { it.isNotBlank() }.distinct()
                if (parts.isNotEmpty()) return@use parts.joinToString(", ")
            }
            obj.optString("display_name").takeIf { it.isNotBlank() }
        }
    }.getOrNull()
}

suspend fun geocodeAddressText(query: String): GeoPoint? = withContext(Dispatchers.IO) {
    if (query.isBlank()) return@withContext null
    val results = searchPlacesIndonesia(query)
    results.firstOrNull()?.let { GeoPoint(it.lat, it.lon) }
}

fun calculateDistanceKm(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
    val earthRadius = 6371.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLng = Math.toRadians(lng2 - lng1)
    val a = sin(dLat / 2) * sin(dLat / 2) +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
        sin(dLng / 2) * sin(dLng / 2)
    val c = 2 * atan2(sqrt(a), sqrt(1 - a))
    return earthRadius * c
}
