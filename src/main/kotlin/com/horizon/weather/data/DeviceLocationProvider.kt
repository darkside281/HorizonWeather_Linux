package com.horizon.weather.data

import com.horizon.weather.model.SavedLocation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

class DeviceLocationProvider {

    private val json = Json { ignoreUnknownKeys = true }

    suspend fun getCurrentLocation(): SavedLocation = withContext(Dispatchers.IO) {
        val ipLoc = fetchIpLocation()
            ?: error("Could not detect network location. Search for a city or enter coordinates manually.")
        // Refine locality label using Nominatim if possible
        runCatching { reverseGeocode(ipLoc.latitude, ipLoc.longitude) }
            .getOrDefault(ipLoc)
    }

    suspend fun reverseGeocode(lat: Double, lon: Double): SavedLocation = withContext(Dispatchers.IO) {
        val label = runCatching {
            val url = "https://nominatim.openstreetmap.org/reverse?format=jsonv2&lat=$lat&lon=$lon&zoom=16&addressdetails=1"
            val body = httpGet(url)
            val dto = json.decodeFromString<NominatimResponse>(body)
            val addr = dto.address
            val locality = addr?.town
                ?: addr?.village
                ?: addr?.hamlet
                ?: addr?.suburb
                ?: addr?.neighbourhood
                ?: addr?.cityDistrict
                ?: addr?.borough
                ?: addr?.municipality
                ?: addr?.city
                ?: addr?.county
                ?: dto.name
                ?: "Current Location"
            val region = listOfNotNull(
                addr?.county?.takeIf { !it.equals(locality, ignoreCase = true) },
                addr?.state?.takeIf { !it.equals(locality, ignoreCase = true) },
                addr?.country,
            ).distinct().take(2).joinToString(", ")
            locality to region
        }.getOrNull()

        SavedLocation(
            name = label?.first ?: String.format(Locale.US, "%.2f, %.2f", lat, lon),
            region = label?.second?.ifBlank { "Location" } ?: "Location",
            latitude = lat,
            longitude = lon,
        )
    }

    private fun fetchIpLocation(): SavedLocation? = runCatching {
        val body = httpGet("https://get.geojs.io/v1/ip/geo.json")
        val dto = json.decodeFromString<GeoJsResponse>(body)
        val lat = dto.latitude?.toDoubleOrNull() ?: return null
        val lon = dto.longitude?.toDoubleOrNull() ?: return null
        val region = listOfNotNull(dto.region, dto.country).filter { it.isNotBlank() }.joinToString(", ")
        SavedLocation(
            name = dto.city?.ifBlank { null } ?: "My Location",
            region = region.ifBlank { "Network Location" },
            latitude = lat,
            longitude = lon,
        )
    }.getOrNull()

    private fun httpGet(urlString: String): String {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 6000
            readTimeout = 6000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "HorizonWeatherLinux/1.0")
        }
        return try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) error("HTTP $code")
            text
        } finally {
            conn.disconnect()
        }
    }
}

@Serializable
private data class NominatimResponse(
    val name: String? = null,
    val address: NominatimAddress? = null,
)

@Serializable
private data class NominatimAddress(
    val city: String? = null,
    val town: String? = null,
    val village: String? = null,
    val hamlet: String? = null,
    val suburb: String? = null,
    val neighbourhood: String? = null,
    @SerialName("city_district") val cityDistrict: String? = null,
    val borough: String? = null,
    val municipality: String? = null,
    val county: String? = null,
    val state: String? = null,
    val country: String? = null,
)

@Serializable
private data class GeoJsResponse(
    val city: String? = null,
    val region: String? = null,
    val country: String? = null,
    val latitude: String? = null,
    val longitude: String? = null,
)
