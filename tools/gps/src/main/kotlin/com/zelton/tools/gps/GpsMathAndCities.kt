package com.zelton.tools.gps

import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

data class OfflinePlace(
    val name: String,
    val region: String,
    val latitude: Double,
    val longitude: Double
)

object OfflinePlacesIndex {
    val places: List<OfflinePlace> = listOf(
        OfflinePlace("Mumbai", "Maharashtra, India", 19.0760, 72.8777),
        OfflinePlace("Pune", "Maharashtra, India", 18.5204, 73.8567),
        OfflinePlace("New Delhi", "Delhi, India", 28.6139, 77.2090),
        OfflinePlace("Bengaluru", "Karnataka, India", 12.9716, 77.5946),
        OfflinePlace("Hyderabad", "Telangana, India", 17.3850, 78.4867),
        OfflinePlace("Chennai", "Tamil Nadu, India", 13.0827, 80.2707),
        OfflinePlace("Kolkata", "West Bengal, India", 22.5726, 88.3639),
        OfflinePlace("Ahmedabad", "Gujarat, India", 23.0225, 72.5714),
        OfflinePlace("Jaipur", "Rajasthan, India", 26.9124, 75.7873),
        OfflinePlace("Nagpur", "Maharashtra, India", 21.1458, 79.0882),
        OfflinePlace("Nashik", "Maharashtra, India", 19.9975, 73.7898),
        OfflinePlace("Lonavala", "Maharashtra, India", 18.7557, 73.4091),
        OfflinePlace("Gateway of India", "Mumbai, India", 18.9220, 72.8347),
        OfflinePlace("Taj Mahal", "Agra, India", 27.1751, 78.0421),
        OfflinePlace("New York", "NY, USA", 40.7128, -74.0060),
        OfflinePlace("San Francisco", "CA, USA", 37.7749, -122.4194),
        OfflinePlace("Seattle", "WA, USA", 47.6062, -122.3321),
        OfflinePlace("Austin", "TX, USA", 30.2672, -97.7431),
        OfflinePlace("London", "United Kingdom", 51.5072, -0.1276),
        OfflinePlace("Paris", "France", 48.8566, 2.3522),
        OfflinePlace("Berlin", "Germany", 52.5200, 13.4050),
        OfflinePlace("Zurich", "Switzerland", 47.3769, 8.5417),
        OfflinePlace("Dubai", "UAE", 25.2048, 55.2708),
        OfflinePlace("Singapore", "Singapore", 1.3521, 103.8198),
        OfflinePlace("Tokyo", "Japan", 35.6762, 139.6503),
        OfflinePlace("Seoul", "South Korea", 37.5665, 126.9780),
        OfflinePlace("Sydney", "Australia", -33.8688, 151.2093),
        OfflinePlace("Toronto", "Canada", 43.6532, -79.3832),
        OfflinePlace("Sao Paulo", "Brazil", -23.5505, -46.6333),
        OfflinePlace("Cairo", "Egypt", 30.0444, 31.2357)
    )

    fun search(query: String): List<OfflinePlace> {
        val q = query.trim().lowercase(Locale.ROOT)
        if (q.isEmpty()) return places
        return places.filter {
            it.name.lowercase(Locale.ROOT).contains(q) || it.region.lowercase(Locale.ROOT).contains(q)
        }
    }
}

data class UtmCoordinate(
    val zone: Int,
    val hemisphere: Char,
    val easting: Double,
    val northing: Double
)

object GpsGeodesy {
    private const val WGS84_A = 6378137.0
    private const val WGS84_F = 1.0 / 298.257223563
    private const val WGS84_E2 = 2 * WGS84_F - WGS84_F * WGS84_F

    fun parseLatLonPair(input: String): Pair<Double, Double>? {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return null
        val dmsSplit = trimmed.split(';').takeIf { it.size == 2 } ?: trimmed.split(',').takeIf { it.size == 2 }
        if (dmsSplit != null) {
            val lat = parseSingleCoord(dmsSplit[0], isLat = true)
            val lon = parseSingleCoord(dmsSplit[1], isLat = false)
            if (lat != null && lon != null) return lat to lon
        }
        val spaceParts = trimmed.split(Regex("\\s+")).filter { it.isNotBlank() }
        if (spaceParts.size == 2) {
            val lat = spaceParts[0].toDoubleOrNull()
            val lon = spaceParts[1].toDoubleOrNull()
            if (lat != null && lon != null && lat in -90.0..90.0 && lon in -180.0..180.0) {
                return lat to lon
            }
        }
        return null
    }

    fun parseSingleCoord(raw: String, isLat: Boolean): Double? {
        val t = raw.trim()
        t.toDoubleOrNull()?.let { d ->
            val ok = if (isLat) d in -90.0..90.0 else d in -180.0..180.0
            return if (ok) d else null
        }
        val dirMatch = Regex("[NSEW]", RegexOption.IGNORE_CASE).findAll(t).lastOrNull()?.value?.uppercase(Locale.ROOT)
        val nums = Regex("[-+]?\\d+(?:\\.\\d+)?").findAll(t).mapNotNull { it.value.toDoubleOrNull() }.toList()
        if (nums.isEmpty() || nums.size > 3) return null
        val sign = when (dirMatch) {
            "S", "W" -> -1.0
            "N", "E" -> 1.0
            else -> if (nums[0] < 0) -1.0 else 1.0
        }
        val deg = abs(nums[0])
        val min = nums.getOrElse(1) { 0.0 }
        val sec = nums.getOrElse(2) { 0.0 }
        if (min >= 60.0 || sec >= 60.0 || min < 0.0 || sec < 0.0) return null
        val dd = sign * (deg + min / 60.0 + sec / 3600.0)
        val maxAbs = if (isLat) 90.0 else 180.0
        return if (abs(dd) <= maxAbs) dd else null
    }

    fun toDms(value: Double, isLat: Boolean): String {
        val dir = if (isLat) (if (value >= 0) "N" else "S") else (if (value >= 0) "E" else "W")
        val absVal = abs(value)
        val d = floor(absVal).toInt()
        val mFull = (absVal - d) * 60.0
        val m = floor(mFull).toInt()
        val s = (mFull - m) * 60.0
        return String.format(Locale.US, "%d° %02d' %05.2f\" %s", d, m, s, dir)
    }

    fun toDdm(value: Double, isLat: Boolean): String {
        val dir = if (isLat) (if (value >= 0) "N" else "S") else (if (value >= 0) "E" else "W")
        val absVal = abs(value)
        val d = floor(absVal).toInt()
        val m = (absVal - d) * 60.0
        return String.format(Locale.US, "%d° %07.4f' %s", d, m, dir)
    }

    fun toUtm(latDeg: Double, lonDeg: Double): UtmCoordinate {
        val safeLat = latDeg.coerceIn(-80.0, 84.0)
        val zone = (floor((lonDeg + 180.0) / 6.0).toInt() + 1).coerceIn(1, 60)
        val lon0 = Math.toRadians(((zone - 1) * 6 - 180 + 3).toDouble())
        val lat = Math.toRadians(safeLat)
        val lon = Math.toRadians(lonDeg)
        val k0 = 0.9996
        val ep2 = WGS84_E2 / (1.0 - WGS84_E2)
        val n = WGS84_A / sqrt(1.0 - WGS84_E2 * sin(lat).pow(2))
        val t = tan(lat).pow(2)
        val c = ep2 * cos(lat).pow(2)
        val a = cos(lat) * (lon - lon0)
        val m = WGS84_A * (
            (1.0 - WGS84_E2 / 4.0 - 3.0 * WGS84_E2.pow(2) / 64.0 - 5.0 * WGS84_E2.pow(3) / 256.0) * lat -
                (3.0 * WGS84_E2 / 8.0 + 3.0 * WGS84_E2.pow(2) / 32.0 + 45.0 * WGS84_E2.pow(3) / 1024.0) * sin(2 * lat) +
                (15.0 * WGS84_E2.pow(2) / 256.0 + 45.0 * WGS84_E2.pow(3) / 1024.0) * sin(4 * lat) -
                (35.0 * WGS84_E2.pow(3) / 3072.0) * sin(6 * lat)
            )
        val easting = k0 * n * (
            a + (1.0 - t + c) * a.pow(3) / 6.0 +
                (5.0 - 18.0 * t + t * t + 72.0 * c - 58.0 * ep2) * a.pow(5) / 120.0
            ) + 500000.0
        var northing = k0 * (
            m + n * tan(lat) * (
                a * a / 2.0 +
                    (5.0 - t + 9.0 * c + 4.0 * c * c) * a.pow(4) / 24.0 +
                    (61.0 - 58.0 * t + t * t + 600.0 * c - 330.0 * ep2) * a.pow(6) / 720.0
                )
            )
        val hemi = if (latDeg >= 0) 'N' else 'S'
        if (latDeg < 0) northing += 10_000_000.0
        return UtmCoordinate(zone, hemi, easting, northing)
    }

    fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0088
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
        return 2.0 * r * atan2(sqrt(a), sqrt(1.0 - a))
    }

    fun initialBearingDeg(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val p1 = Math.toRadians(lat1)
        val p2 = Math.toRadians(lat2)
        val dL = Math.toRadians(lon2 - lon1)
        val y = sin(dL) * cos(p2)
        val x = cos(p1) * sin(p2) - sin(p1) * cos(p2) * cos(dL)
        return ((Math.toDegrees(atan2(y, x)) % 360.0) + 360.0) % 360.0
    }

    fun compassDirection(bearing: Double): String {
        val dirs = listOf("N", "NNE", "NE", "ENE", "E", "ESE", "SE", "SSE", "S", "SSW", "SW", "WSW", "W", "WNW", "NW", "NNW")
        val idx = ((bearing + 11.25) / 22.5).toInt() % 16
        return dirs[idx]
    }
}
