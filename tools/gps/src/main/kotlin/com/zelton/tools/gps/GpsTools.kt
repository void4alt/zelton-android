package com.zelton.tools.gps

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import androidx.exifinterface.media.ExifInterface
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.zelton.core.io.SafFileHelper
import com.zelton.domain.model.GeneratedFile
import com.zelton.domain.model.StatItem
import com.zelton.domain.model.ToolCategory
import com.zelton.domain.model.ToolDefinition
import com.zelton.domain.model.ToolExecutionRequest
import com.zelton.domain.model.ToolExecutionResult
import com.zelton.domain.model.ToolInputType
import com.zelton.domain.model.ToolOption
import com.zelton.domain.model.ToolOutputType
import com.zelton.domain.model.ZeltonTool
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.ElementsIntoSet
import dagger.multibindings.IntoMap
import dagger.multibindings.StringKey
import java.io.File
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject
import kotlin.math.abs

object GpsDescriptors {
    val geotagLive = ToolDefinition(
        id = "gps_geotag_live",
        name = "GPS Geotag Photo Studio (Live)",
        shortDescription = "Capture or pick a photo, lock live device GPS & embed verified EXIF coordinates",
        category = ToolCategory.GPS,
        tags = listOf("gps", "geotag", "exif", "camera", "location", "photo"),
        inputType = ToolInputType.IMAGE,
        outputType = ToolOutputType.IMAGE,
        popularRank = 5,
        addedOrder = 185,
        supportedExtensions = listOf("jpg", "jpeg", "png", "webp"),
        specialUiKey = "gps_geotag_studio",
        options = listOf(
            ToolOption.TextOption("latitude", "Latitude (-90..90)", "18.5204", "18.5204"),
            ToolOption.TextOption("longitude", "Longitude (-180..180)", "73.8567", "73.8567"),
            ToolOption.TextOption("altitude", "Altitude (meters, optional)", "560", ""),
            ToolOption.TextOption("datetime", "Capture Timestamp (YYYY:MM:DD HH:MM:SS)", "", ""),
            ToolOption.ToggleOption("convertNonJpeg", "Convert PNG/WebP to JPEG for standard EXIF GPS", true),
            ToolOption.ToggleOption("stamp", "Burn GPS Map Camera banner onto photo", false),
            ToolOption.SelectOption("stampTheme", "Banner Theme", listOf("dark", "light", "honey"), "dark"),
            ToolOption.ToggleOption("showMiniMap", "Show mini-map thumbnail in banner", true)
        ),
        actionLabel = "Write Verified GPS EXIF",
        usageGuide = "Mode 1 uses device GPS + Camera/Gallery with explicit confirmation and read-back EXIF verification. Switch tabs inside Studio for Custom Map Pinning or Existing EXIF Editing.",
        supportedFormatsLabel = "JPEG native EXIF GPS · PNG/WebP auto-convertible to JPEG",
        relatedToolIds = listOf("gps_geotag_custom", "gps_exif_viewer", "gps_location_qr")
    )

    val geotagCustom = ToolDefinition(
        id = "gps_geotag_custom",
        name = "Custom Location Geotagger",
        shortDescription = "Pin any map coordinate, search cities, edit date/altitude or remove photo GPS tags",
        category = ToolCategory.GPS,
        tags = listOf("gps", "map", "custom", "geotag", "exif", "privacy"),
        inputType = ToolInputType.IMAGE,
        outputType = ToolOutputType.IMAGE,
        popularRank = 6,
        addedOrder = 186,
        supportedExtensions = listOf("jpg", "jpeg", "png", "webp"),
        specialUiKey = "gps_geotag_studio",
        options = listOf(
            ToolOption.TextOption("latitude", "Latitude (-90..90)", "19.0760", "19.0760"),
            ToolOption.TextOption("longitude", "Longitude (-180..180)", "72.8777", "72.8777"),
            ToolOption.TextOption("altitude", "Altitude (meters, optional)", "", ""),
            ToolOption.TextOption("datetime", "EXIF DateTime (YYYY:MM:DD HH:MM:SS)", "", ""),
            ToolOption.ToggleOption("stripGps", "Remove all GPS tags instead of writing", false),
            ToolOption.ToggleOption("convertNonJpeg", "Convert PNG/WebP to JPEG for standard EXIF GPS", true),
            ToolOption.ToggleOption("stamp", "Burn GPS Map Camera banner onto photo", false),
            ToolOption.SelectOption("stampTheme", "Banner Theme", listOf("dark", "light", "honey"), "dark"),
            ToolOption.ToggleOption("showMiniMap", "Show mini-map thumbnail in banner", true)
        ),
        actionLabel = "Apply Custom Geotag",
        usageGuide = "Drag the map pin, search offline cities/landmarks (or live OSM when online), or switch to Existing EXIF Editor to inspect/strip GPS tags.",
        supportedFormatsLabel = "JPEG native EXIF GPS · PNG/WebP warning + JPEG export option",
        relatedToolIds = listOf("gps_geotag_live", "gps_exif_viewer", "gps_coord_convert")
    )

    val coordConvert = ToolDefinition(
        id = "gps_coord_convert",
        name = "GPS Coordinate Converter",
        shortDescription = "Convert coordinates between Decimal Degrees, DMS, DDM and UTM Zone/Easting/Northing",
        category = ToolCategory.GPS,
        tags = listOf("gps", "coordinates", "dms", "utm", "dd", "convert"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 23,
        addedOrder = 187,
        sampleInput = "18.5204, 73.8567",
        actionLabel = "Convert Coordinates",
        usageGuide = "Enter lat, lon in Decimal Degrees (18.5204, 73.8567) or DMS (18°31'13.4\"N, 73°51'24.1\"E).",
        relatedToolIds = listOf("gps_distance", "gps_location_qr", "gps_geotag_custom")
    )

    val distanceCalc = ToolDefinition(
        id = "gps_distance",
        name = "GPS Distance Calculator",
        shortDescription = "Compute Haversine geodesic distance (km, mi, nm) & compass bearing between two points",
        category = ToolCategory.GPS,
        tags = listOf("gps", "distance", "haversine", "bearing", "geo"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 27,
        addedOrder = 188,
        sampleInput = "19.0760, 72.8777",
        options = listOf(
            ToolOption.TextOption("destination", "Destination Lat, Lon", "18.5204, 73.8567", "18.5204, 73.8567")
        ),
        actionLabel = "Calculate Distance",
        usageGuide = "Enter Origin 'lat, lon' in the input box and Destination 'lat, lon' in Options.",
        relatedToolIds = listOf("gps_coord_convert", "gps_location_qr", "gps_geotag_custom")
    )

    val locationQr = ToolDefinition(
        id = "gps_location_qr",
        name = "Location QR Code Generator",
        shortDescription = "Generate scannable geo: URI, Google Maps or OpenStreetMap QR PNGs offline",
        category = ToolCategory.GPS,
        tags = listOf("gps", "qr", "location", "map", "share"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.IMAGE,
        popularRank = 29,
        addedOrder = 189,
        sampleInput = "18.5204, 73.8567",
        options = listOf(
            ToolOption.SelectOption("format", "QR URI Format", listOf("Standard geo: URI", "OpenStreetMap Link", "Google Maps Link"), "Standard geo: URI"),
            ToolOption.TextOption("label", "Pin Label (optional)", "Pune", "Pune")
        ),
        actionLabel = "Generate Location QR",
        usageGuide = "Enter coordinates 'lat, lon' and pick geo: URI or map link format to generate a crisp 640×640 QR PNG.",
        relatedToolIds = listOf("gps_coord_convert", "gps_distance", "dev_qr_gen")
    )

    val exifViewer = ToolDefinition(
        id = "gps_exif_viewer",
        name = "Photo EXIF & GPS Viewer",
        shortDescription = "Inspect photo EXIF camera metadata, GPS coordinates, altitude & optionally strip GPS",
        category = ToolCategory.GPS,
        tags = listOf("exif", "gps", "metadata", "photo", "privacy", "remove"),
        inputType = ToolInputType.IMAGE,
        outputType = ToolOutputType.TEXT,
        popularRank = 18,
        addedOrder = 190,
        supportedExtensions = listOf("jpg", "jpeg", "png", "webp"),
        options = listOf(
            ToolOption.ToggleOption("stripGps", "Also export copy with GPS tags removed", false)
        ),
        actionLabel = "Inspect Photo EXIF",
        usageGuide = "Select any image to read camera Make/Model, resolution, capture timestamp, and GPS coordinates.",
        relatedToolIds = listOf("gps_geotag_custom", "gps_geotag_live", "image_metadata")
    )

    val all = listOf(geotagLive, geotagCustom, coordConvert, distanceCalc, locationQr, exifViewer)
}

data class ExifInspectionReport(
    val width: Int,
    val height: Int,
    val formatLabel: String,
    val supportsStandardGpsExif: Boolean,
    val make: String?,
    val model: String?,
    val dateTimeOriginal: String?,
    val latitude: Double?,
    val longitude: Double?,
    val altitudeMeters: Double?,
    val gpsDateStamp: String?,
    val gpsTimeStamp: String?
)

data class GeotagWriteOutcome(
    val outputFile: GeneratedFile,
    val verifiedLatitude: Double?,
    val verifiedLongitude: Double?,
    val strippedGps: Boolean,
    val convertedFromFormat: String?
)

object GpsExifEngine {
    private val exifDateFormat = DateTimeFormatter.ofPattern("yyyy:MM:dd HH:mm:ss", Locale.US)
        .withZone(ZoneOffset.UTC)
    private val gpsDateFormat = DateTimeFormatter.ofPattern("yyyy:MM:dd", Locale.US)
        .withZone(ZoneOffset.UTC)
    private val gpsTimeFormat = DateTimeFormatter.ofPattern("HH:mm:ss", Locale.US)
        .withZone(ZoneOffset.UTC)

    fun isJpegFile(file: File): Boolean {
        val head = ByteArray(3)
        val n = runCatching { file.inputStream().use { it.read(head) } }.getOrDefault(0)
        return n >= 3 && (head[0].toInt() and 0xFF) == 0xFF && (head[1].toInt() and 0xFF) == 0xD8 && (head[2].toInt() and 0xFF) == 0xFF
    }

    fun inspectFile(file: File, mimeHint: String = ""): ExifInspectionReport {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        val isJpeg = isJpegFile(file)
        val fmt = when {
            isJpeg -> "JPEG"
            mimeHint.contains("png", true) || file.extension.equals("png", true) -> "PNG"
            mimeHint.contains("webp", true) || file.extension.equals("webp", true) -> "WebP"
            else -> bounds.outMimeType?.substringAfter('/')?.uppercase(Locale.ROOT) ?: "Image"
        }
        val exif = ExifInterface(file.absolutePath)
        val latLong = exif.latLong
        val alt = exif.getAltitude(Double.NaN).takeIf { !it.isNaN() }
        return ExifInspectionReport(
            width = bounds.outWidth.coerceAtLeast(exif.getAttributeInt(ExifInterface.TAG_IMAGE_WIDTH, 0)),
            height = bounds.outHeight.coerceAtLeast(exif.getAttributeInt(ExifInterface.TAG_IMAGE_LENGTH, 0)),
            formatLabel = fmt,
            supportsStandardGpsExif = isJpeg,
            make = exif.getAttribute(ExifInterface.TAG_MAKE),
            model = exif.getAttribute(ExifInterface.TAG_MODEL),
            dateTimeOriginal = exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL)
                ?: exif.getAttribute(ExifInterface.TAG_DATETIME),
            latitude = latLong?.getOrNull(0),
            longitude = latLong?.getOrNull(1),
            altitudeMeters = alt,
            gpsDateStamp = exif.getAttribute(ExifInterface.TAG_GPS_DATESTAMP),
            gpsTimeStamp = exif.getAttribute(ExifInterface.TAG_GPS_TIMESTAMP)
        )
    }

    private val preservedCameraTags = listOf(
        ExifInterface.TAG_MAKE,
        ExifInterface.TAG_MODEL,
        ExifInterface.TAG_SOFTWARE,
        ExifInterface.TAG_ARTIST,
        ExifInterface.TAG_COPYRIGHT,
        ExifInterface.TAG_EXPOSURE_TIME,
        ExifInterface.TAG_F_NUMBER,
        ExifInterface.TAG_PHOTOGRAPHIC_SENSITIVITY,
        ExifInterface.TAG_FOCAL_LENGTH,
        ExifInterface.TAG_FOCAL_LENGTH_IN_35MM_FILM,
        ExifInterface.TAG_WHITE_BALANCE,
        ExifInterface.TAG_FLASH
    )

    fun writeOrStripGps(
        saf: SafFileHelper,
        inputUri: String,
        latitude: Double?,
        longitude: Double?,
        altitudeMeters: Double?,
        dateTimeOriginal: String?,
        placeNote: String?,
        stripGps: Boolean,
        convertNonJpeg: Boolean,
        burnLocationStamp: Boolean = false,
        stampTheme: String = "dark",
        mapLayer: String = "street",
        offlineOnlyMode: Boolean = false,
        accuracyMeters: Float? = null,
        showMiniMap: Boolean = true,
        showCoords: Boolean = true,
        showTimestamp: Boolean = true
    ): GeotagWriteOutcome {
        val meta = saf.inspectUri(inputUri)
        val srcTemp = saf.copyUriToTempFile(inputUri, "gps_src_")
        try {
            val sourceIsJpeg = isJpegFile(srcTemp)
            if (!sourceIsJpeg && !convertNonJpeg) {
                throw IllegalArgumentException(
                    "Selected image is not JPEG (${meta.extension.uppercase(Locale.ROOT).ifBlank { meta.mimeType }}). Standard EXIF GPS blocks require JPEG; enable JPEG conversion to embed verified GPS metadata."
                )
            }

            val base = meta.displayName.substringBeforeLast('.').ifBlank { "geotagged_photo" }
            val outName = if (stripGps) "${base}_nogps.jpg" else "${base}_geotagged.jpg"
            val outFile = saf.createOutputFile(outName)
            var convertedFrom: String? = null

            val shouldBurnStamp = burnLocationStamp && !stripGps
            val preservedCameraValues = mutableMapOf<String, String>()
            var srcOrientation = ExifInterface.ORIENTATION_NORMAL

            if (sourceIsJpeg && shouldBurnStamp) {
                val srcExif = ExifInterface(srcTemp.absolutePath)
                srcOrientation = srcExif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
                for (tag in preservedCameraTags) {
                    srcExif.getAttribute(tag)?.let { preservedCameraValues[tag] = it }
                }
            }

            if (stripGps) {
                if (sourceIsJpeg) {
                    srcTemp.copyTo(outFile, overwrite = true)
                } else {
                    val bmp = BitmapFactory.decodeFile(srcTemp.absolutePath)
                        ?: throw IllegalArgumentException("Unable to decode image file")
                    try {
                        outFile.outputStream().use { os ->
                            if (!bmp.compress(Bitmap.CompressFormat.JPEG, 98, os)) {
                                throw IllegalStateException("Failed to encode image as JPEG")
                            }
                        }
                        convertedFrom = meta.extension.uppercase(Locale.ROOT).ifBlank { "Non-JPEG" }
                    } finally {
                        bmp.recycle()
                    }
                }
                val exif = ExifInterface(outFile.absolutePath)
                val gpsTags = listOf(
                    ExifInterface.TAG_GPS_LATITUDE,
                    ExifInterface.TAG_GPS_LATITUDE_REF,
                    ExifInterface.TAG_GPS_LONGITUDE,
                    ExifInterface.TAG_GPS_LONGITUDE_REF,
                    ExifInterface.TAG_GPS_ALTITUDE,
                    ExifInterface.TAG_GPS_ALTITUDE_REF,
                    ExifInterface.TAG_GPS_DATESTAMP,
                    ExifInterface.TAG_GPS_TIMESTAMP,
                    ExifInterface.TAG_GPS_PROCESSING_METHOD
                )
                gpsTags.forEach { exif.setAttribute(it, null) }
                exif.saveAttributes()

                val verify = ExifInterface(outFile.absolutePath)
                if (verify.latLong != null) {
                    outFile.delete()
                    throw IllegalStateException("EXIF GPS strip verification failed: GPS tags still present on read-back")
                }
                return GeotagWriteOutcome(
                    outputFile = GeneratedFile(outFile.absolutePath, outFile.name, "image/jpeg", outFile.length()),
                    verifiedLatitude = null,
                    verifiedLongitude = null,
                    strippedGps = true,
                    convertedFromFormat = convertedFrom
                )
            }

            val lat = latitude ?: throw IllegalArgumentException("Latitude is required")
            val lon = longitude ?: throw IllegalArgumentException("Longitude is required")
            require(lat in -90.0..90.0 && lat.isFinite()) { "Latitude must be between -90 and 90" }
            require(lon in -180.0..180.0 && lon.isFinite()) { "Longitude must be between -180 and 180" }

            val now = Instant.now()
            val dt = dateTimeOriginal?.trim()?.takeIf { it.isNotEmpty() } ?: exifDateFormat.format(now)

            if (shouldBurnStamp) {
                val decoded = BitmapFactory.decodeFile(srcTemp.absolutePath)
                    ?: throw IllegalArgumentException("Unable to decode image file")
                val upright = GpsStampRenderer.applyExifOrientation(decoded, srcOrientation)
                try {
                    GpsStampRenderer.drawLocationBanner(
                        bitmap = upright,
                        latitude = lat,
                        longitude = lon,
                        altitudeMeters = altitudeMeters,
                        dateTimeOriginal = dateTimeOriginal,
                        placeNote = placeNote,
                        style = GpsStampStyle(
                            theme = stampTheme,
                            mapLayer = mapLayer,
                            offlineOnlyMode = offlineOnlyMode,
                            accuracyMeters = accuracyMeters,
                            showMiniMap = showMiniMap,
                            showCoords = showCoords,
                            showTimestamp = showTimestamp
                        )
                    )
                    outFile.outputStream().use { os ->
                        if (!upright.compress(Bitmap.CompressFormat.JPEG, 95, os)) {
                            throw IllegalStateException("Failed to encode stamped image as JPEG")
                        }
                    }
                    if (!sourceIsJpeg) {
                        convertedFrom = meta.extension.uppercase(Locale.ROOT).ifBlank { "Non-JPEG" }
                    }
                } finally {
                    upright.recycle()
                }
            } else if (sourceIsJpeg) {
                srcTemp.copyTo(outFile, overwrite = true)
            } else {
                val bmp = BitmapFactory.decodeFile(srcTemp.absolutePath)
                    ?: throw IllegalArgumentException("Unable to decode image file")
                try {
                    outFile.outputStream().use { os ->
                        if (!bmp.compress(Bitmap.CompressFormat.JPEG, 98, os)) {
                            throw IllegalStateException("Failed to encode image as JPEG")
                        }
                    }
                    convertedFrom = meta.extension.uppercase(Locale.ROOT).ifBlank { "Non-JPEG" }
                } finally {
                    bmp.recycle()
                }
            }

            val exif = ExifInterface(outFile.absolutePath)
            if (shouldBurnStamp) {
                for ((tag, value) in preservedCameraValues) {
                    exif.setAttribute(tag, value)
                }
                exif.setAttribute(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL.toString())
            }
            exif.setLatLong(lat, lon)
            if (altitudeMeters != null && altitudeMeters.isFinite()) {
                exif.setAltitude(altitudeMeters)
            }
            exif.setAttribute(ExifInterface.TAG_DATETIME_ORIGINAL, dt)
            exif.setAttribute(ExifInterface.TAG_GPS_DATESTAMP, gpsDateFormat.format(now))
            exif.setAttribute(ExifInterface.TAG_GPS_TIMESTAMP, gpsTimeFormat.format(now))
            if (!placeNote.isNullOrBlank()) {
                exif.setAttribute(ExifInterface.TAG_IMAGE_DESCRIPTION, placeNote.trim())
            }
            exif.saveAttributes()

            // Verified read-back: confirm coordinates actually persisted in saved JPEG EXIF
            val verifyExif = ExifInterface(outFile.absolutePath)
            val readBack = verifyExif.latLong
            if (readBack == null || abs(readBack[0] - lat) > 0.001 || abs(readBack[1] - lon) > 0.001) {
                outFile.delete()
                throw IllegalStateException("EXIF GPS read-back verification failed")
            }

            return GeotagWriteOutcome(
                outputFile = GeneratedFile(outFile.absolutePath, outFile.name, "image/jpeg", outFile.length()),
                verifiedLatitude = readBack[0],
                verifiedLongitude = readBack[1],
                strippedGps = false,
                convertedFromFormat = convertedFrom
            )
        } finally {
            srcTemp.delete()
        }
    }
}

class GpsGeotagLiveTool @Inject constructor(private val saf: SafFileHelper) : ZeltonTool {
    override val definition = GpsDescriptors.geotagLive
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val uri = request.inputUris.firstOrNull() ?: return ToolExecutionResult.Error("Select or capture a photo first")
        val lat = request.optionString("latitude", "").trim().toDoubleOrNull()
            ?: return ToolExecutionResult.Error("Valid latitude is required (-90..90)")
        val lon = request.optionString("longitude", "").trim().toDoubleOrNull()
            ?: return ToolExecutionResult.Error("Valid longitude is required (-180..180)")
        val alt = request.options["altitude"]?.trim()?.takeIf { it.isNotEmpty() }?.toDoubleOrNull()
        val dt = request.options["datetime"]
        val convert = request.optionBoolean("convertNonJpeg", true)
        val stamp = request.optionBoolean("stamp", false)
        val stampTheme = request.optionString("stampTheme", "dark")
        val showMiniMap = request.optionBoolean("showMiniMap", true)
        return try {
            onProgress(0.4f, "Embedding & verifying EXIF GPS…")
            val res = GpsExifEngine.writeOrStripGps(
                saf = saf,
                inputUri = uri,
                latitude = lat,
                longitude = lon,
                altitudeMeters = alt,
                dateTimeOriginal = dt,
                placeNote = null,
                stripGps = false,
                convertNonJpeg = convert,
                burnLocationStamp = stamp,
                stampTheme = stampTheme,
                showMiniMap = showMiniMap
            )
            val note = res.convertedFromFormat?.let { " (converted from $it to JPEG)" }.orEmpty()
            ToolExecutionResult.FileOutput(
                files = listOf(res.outputFile),
                stats = listOf(
                    StatItem("Verified Lat", String.format(Locale.US, "%.5f", res.verifiedLatitude ?: lat)),
                    StatItem("Verified Lon", String.format(Locale.US, "%.5f", res.verifiedLongitude ?: lon))
                ),
                message = "Verified EXIF GPS saved$note"
            )
        } catch (e: Exception) {
            ToolExecutionResult.Error(e.message ?: "GPS geotagging failed")
        }
    }
}

class GpsGeotagCustomTool @Inject constructor(private val saf: SafFileHelper) : ZeltonTool {
    override val definition = GpsDescriptors.geotagCustom
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val uri = request.inputUris.firstOrNull() ?: return ToolExecutionResult.Error("Select a photo first")
        val strip = request.optionBoolean("stripGps", false)
        val convert = request.optionBoolean("convertNonJpeg", true)
        val stamp = request.optionBoolean("stamp", false)
        val stampTheme = request.optionString("stampTheme", "dark")
        val showMiniMap = request.optionBoolean("showMiniMap", true)
        val lat = request.optionString("latitude", "").trim().toDoubleOrNull()
        val lon = request.optionString("longitude", "").trim().toDoubleOrNull()
        val alt = request.options["altitude"]?.trim()?.takeIf { it.isNotEmpty() }?.toDoubleOrNull()
        val dt = request.options["datetime"]
        if (!strip && (lat == null || lon == null)) {
            return ToolExecutionResult.Error("Provide valid latitude and longitude, or enable GPS removal")
        }
        return try {
            onProgress(0.4f, if (strip) "Stripping GPS tags…" else "Writing & verifying EXIF GPS…")
            val res = GpsExifEngine.writeOrStripGps(
                saf = saf,
                inputUri = uri,
                latitude = lat,
                longitude = lon,
                altitudeMeters = alt,
                dateTimeOriginal = dt,
                placeNote = null,
                stripGps = strip,
                convertNonJpeg = convert,
                burnLocationStamp = stamp,
                stampTheme = stampTheme,
                showMiniMap = showMiniMap
            )
            if (res.strippedGps) {
                ToolExecutionResult.FileOutput(
                    files = listOf(res.outputFile),
                    stats = listOf(StatItem("GPS Tags", "Removed")),
                    message = "Verified: GPS EXIF tags removed"
                )
            } else {
                ToolExecutionResult.FileOutput(
                    files = listOf(res.outputFile),
                    stats = listOf(
                        StatItem("Verified Lat", String.format(Locale.US, "%.5f", res.verifiedLatitude ?: 0.0)),
                        StatItem("Verified Lon", String.format(Locale.US, "%.5f", res.verifiedLongitude ?: 0.0))
                    ),
                    message = "Verified custom EXIF GPS embedded"
                )
            }
        } catch (e: Exception) {
            ToolExecutionResult.Error(e.message ?: "Custom geotag failed")
        }
    }
}

class GpsCoordConvertTool @Inject constructor() : ZeltonTool {
    override val definition = GpsDescriptors.coordConvert
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val (lat, lon) = GpsGeodesy.parseLatLonPair(request.textInput)
            ?: return ToolExecutionResult.Error("Enter valid coordinates e.g. '18.5204, 73.8567' or DMS")
        val utm = GpsGeodesy.toUtm(lat, lon)
        val out = buildString {
            appendLine("Decimal Degrees (DD):")
            appendLine("  ${String.format(Locale.US, "%.6f", lat)}, ${String.format(Locale.US, "%.6f", lon)}")
            appendLine()
            appendLine("Degrees Minutes Seconds (DMS):")
            appendLine("  ${GpsGeodesy.toDms(lat, true)}, ${GpsGeodesy.toDms(lon, false)}")
            appendLine()
            appendLine("Degrees Decimal Minutes (DDM):")
            appendLine("  ${GpsGeodesy.toDdm(lat, true)}, ${GpsGeodesy.toDdm(lon, false)}")
            appendLine()
            appendLine("UTM (WGS84):")
            appendLine("  Zone ${utm.zone}${utm.hemisphere}  E ${String.format(Locale.US, "%.2f", utm.easting)} m  N ${String.format(Locale.US, "%.2f", utm.northing)} m")
            appendLine()
            appendLine("geo: URI: geo:${String.format(Locale.US, "%.6f,%.6f", lat, lon)}")
        }.trimEnd()
        return ToolExecutionResult.TextOutput(
            text = out,
            stats = listOf(StatItem("UTM", "${utm.zone}${utm.hemisphere}"))
        )
    }
}

class GpsDistanceTool @Inject constructor() : ZeltonTool {
    override val definition = GpsDescriptors.distanceCalc
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val (lat1, lon1) = GpsGeodesy.parseLatLonPair(request.textInput)
            ?: return ToolExecutionResult.Error("Enter valid origin 'lat, lon'")
        val (lat2, lon2) = GpsGeodesy.parseLatLonPair(request.optionString("destination", ""))
            ?: return ToolExecutionResult.Error("Enter valid destination 'lat, lon'")
        val km = GpsGeodesy.haversineKm(lat1, lon1, lat2, lon2)
        val miles = km * 0.62137119
        val nm = km * 0.5399568
        val bearing = GpsGeodesy.initialBearingDeg(lat1, lon1, lat2, lon2)
        val compass = GpsGeodesy.compassDirection(bearing)
        val out = buildString {
            appendLine("Origin: ${String.format(Locale.US, "%.5f, %.5f", lat1, lon1)}")
            appendLine("Destination: ${String.format(Locale.US, "%.5f, %.5f", lat2, lon2)}")
            appendLine()
            appendLine("Great-Circle Distance (Haversine):")
            appendLine("• Kilometers: ${String.format(Locale.US, "%.3f", km)} km (${String.format(Locale.US, "%.1f", km * 1000)} m)")
            appendLine("• Miles: ${String.format(Locale.US, "%.3f", miles)} mi")
            appendLine("• Nautical Miles: ${String.format(Locale.US, "%.3f", nm)} nmi")
            appendLine("• Initial Bearing: ${String.format(Locale.US, "%.1f", bearing)}° ($compass)")
        }.trimEnd()
        return ToolExecutionResult.TextOutput(
            text = out,
            stats = listOf(
                StatItem("Distance", String.format(Locale.US, "%.2f km", km)),
                StatItem("Bearing", String.format(Locale.US, "%.0f° %s", bearing, compass))
            )
        )
    }
}

class GpsLocationQrTool @Inject constructor(private val saf: SafFileHelper) : ZeltonTool {
    override val definition = GpsDescriptors.locationQr
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val (lat, lon) = GpsGeodesy.parseLatLonPair(request.textInput)
            ?: return ToolExecutionResult.Error("Enter valid coordinates 'lat, lon'")
        val format = request.optionString("format", "Standard geo: URI")
        val label = request.optionString("label", "").trim()
        val latStr = String.format(Locale.US, "%.6f", lat)
        val lonStr = String.format(Locale.US, "%.6f", lon)
        val payload = when {
            format.startsWith("OpenStreetMap") -> "https://www.openstreetmap.org/?mlat=$latStr&mlon=$lonStr#map=16/$latStr/$lonStr"
            format.startsWith("Google") -> "https://maps.google.com/?q=$latStr,$lonStr"
            else -> if (label.isNotEmpty()) "geo:$latStr,$lonStr?q=$latStr,$lonStr(${label})" else "geo:$latStr,$lonStr"
        }

        val size = 640
        val matrix = QRCodeWriter().encode(
            payload,
            BarcodeFormat.QR_CODE,
            size,
            size,
            mapOf(EncodeHintType.MARGIN to 2)
        )
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(size * size)
        for (y in 0 until size) {
            for (x in 0 until size) {
                pixels[y * size + x] = if (matrix[x, y]) Color.BLACK else Color.WHITE
            }
        }
        bmp.setPixels(pixels, 0, size, 0, 0, size, size)
        val out = saf.createOutputFile("location_qr.png")
        try {
            out.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        } finally {
            bmp.recycle()
        }
        return ToolExecutionResult.FileOutput(
            files = listOf(GeneratedFile(out.absolutePath, out.name, "image/png", out.length())),
            stats = listOf(StatItem("Payload", payload.take(28))),
            message = "Location QR PNG ready"
        )
    }
}

class GpsExifViewerTool @Inject constructor(private val saf: SafFileHelper) : ZeltonTool {
    override val definition = GpsDescriptors.exifViewer
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val uri = request.inputUris.firstOrNull() ?: return ToolExecutionResult.Error("Select an image to inspect")
        val strip = request.optionBoolean("stripGps", false)
        val meta = saf.inspectUri(uri)
        val temp = saf.copyUriToTempFile(uri, "gps_view_")
        return try {
            val info = GpsExifEngine.inspectFile(temp, meta.mimeType)
            if (strip) {
                val stripped = GpsExifEngine.writeOrStripGps(
                    saf = saf,
                    inputUri = uri,
                    latitude = null,
                    longitude = null,
                    altitudeMeters = null,
                    dateTimeOriginal = null,
                    placeNote = null,
                    stripGps = true,
                    convertNonJpeg = true
                )
                return ToolExecutionResult.FileOutput(
                    files = listOf(stripped.outputFile),
                    stats = listOf(StatItem("GPS", "Stripped")),
                    message = "Exported GPS-clean photo (${stripped.outputFile.displayName})"
                )
            }
            val text = buildString {
                appendLine("File: ${meta.displayName}")
                appendLine("Format: ${info.formatLabel} (${info.width} × ${info.height} px · ${SafFileHelper.formatBytes(meta.sizeBytes)})")
                appendLine("Standard GPS EXIF Support: ${if (info.supportsStandardGpsExif) "Yes (JPEG)" else "Limited (${info.formatLabel} — convert to JPEG to embed EXIF GPS)"}")
                appendLine("Camera: ${listOfNotNull(info.make, info.model).joinToString(" ").ifBlank { "Unavailable" }}")
                appendLine("Capture Date: ${info.dateTimeOriginal ?: "Unavailable"}")
                appendLine()
                if (info.latitude != null && info.longitude != null) {
                    appendLine("GPS Coordinates Found:")
                    appendLine("• Decimal: ${String.format(Locale.US, "%.6f, %.6f", info.latitude, info.longitude)}")
                    appendLine("• DMS: ${GpsGeodesy.toDms(info.latitude, true)}, ${GpsGeodesy.toDms(info.longitude, false)}")
                    appendLine("• Altitude: ${info.altitudeMeters?.let { String.format(Locale.US, "%.1f m", it) } ?: "Unavailable"}")
                    appendLine("• GPS Timestamp: ${listOfNotNull(info.gpsDateStamp, info.gpsTimeStamp).joinToString(" ").ifBlank { "Unavailable" }}")
                } else {
                    appendLine("GPS Coordinates: None embedded in EXIF")
                }
            }.trimEnd()
            ToolExecutionResult.TextOutput(
                text = text,
                stats = listOf(
                    StatItem("Format", info.formatLabel),
                    StatItem("GPS", if (info.latitude != null) "Present" else "None")
                )
            )
        } catch (e: Exception) {
            ToolExecutionResult.Error("Unable to inspect photo EXIF: ${e.message}")
        } finally {
            temp.delete()
        }
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class GpsToolsBindModule {
    @Binds @IntoMap @StringKey("gps_geotag_live") abstract fun b1(t: GpsGeotagLiveTool): ZeltonTool
    @Binds @IntoMap @StringKey("gps_geotag_custom") abstract fun b2(t: GpsGeotagCustomTool): ZeltonTool
    @Binds @IntoMap @StringKey("gps_coord_convert") abstract fun b3(t: GpsCoordConvertTool): ZeltonTool
    @Binds @IntoMap @StringKey("gps_distance") abstract fun b4(t: GpsDistanceTool): ZeltonTool
    @Binds @IntoMap @StringKey("gps_location_qr") abstract fun b5(t: GpsLocationQrTool): ZeltonTool
    @Binds @IntoMap @StringKey("gps_exif_viewer") abstract fun b6(t: GpsExifViewerTool): ZeltonTool
}

@Module
@InstallIn(SingletonComponent::class)
object GpsDescriptorsModule {
    @Provides
    @ElementsIntoSet
    fun provideGpsDescriptors(): Set<ToolDefinition> = GpsDescriptors.all.toSet()
}
