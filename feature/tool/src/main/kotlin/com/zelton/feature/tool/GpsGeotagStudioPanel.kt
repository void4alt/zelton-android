package com.zelton.feature.tool

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.os.CancellationSignal
import android.os.Looper
import android.view.MotionEvent
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.EditLocationAlt
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.zelton.core.io.SafFileHelper
import com.zelton.designsystem.components.ZeltonCard
import com.zelton.designsystem.components.ZeltonCategoryChip
import com.zelton.designsystem.components.ZeltonErrorBanner
import com.zelton.designsystem.components.ZeltonOutlinedButton
import com.zelton.designsystem.components.ZeltonPrimaryButton
import com.zelton.designsystem.components.ZeltonSecondaryButton
import com.zelton.designsystem.dimensions.ZeltonSpacing
import com.zelton.designsystem.theme.ZeltonTheme
import com.zelton.designsystem.typography.ZeltonMonoStyle
import com.zelton.domain.model.GeneratedFile
import com.zelton.tools.gps.ExifInspectionReport
import com.zelton.tools.gps.GeotagWriteOutcome
import com.zelton.tools.gps.GpsExifEngine
import com.zelton.tools.gps.GpsGeodesy
import com.zelton.tools.gps.GpsStampRenderer
import com.zelton.tools.gps.OfflinePlacesIndex
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import java.io.File
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun GpsGeotagStudioPanel(
    initialToolId: String,
    offlineOnlyMode: Boolean,
    initialSelectedUri: String?,
    onSaveFile: (GeneratedFile) -> Unit,
    onShareFile: (GeneratedFile) -> Unit,
    onViewFile: (GeneratedFile) -> Unit,
    onShowMessage: (String, Boolean) -> Unit
) {
    val context = LocalContext.current
    val colors = ZeltonTheme.colors
    val scope = rememberCoroutineScope()
    val saf = remember(context) { SafFileHelper(context.applicationContext) }

    var activeMode by rememberSaveable(initialToolId) {
        mutableIntStateOf(if (initialToolId == "gps_geotag_live") 0 else 1)
    }
    var selectedPhotoUri by rememberSaveable { mutableStateOf(initialSelectedUri) }
    var photoReport by remember { mutableStateOf<ExifInspectionReport?>(null) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    var latInput by rememberSaveable { mutableStateOf("18.5204") }
    var lonInput by rememberSaveable { mutableStateOf("73.8567") }
    var altInput by rememberSaveable { mutableStateOf("") }
    var dateTimeInput by rememberSaveable { mutableStateOf("") }
    var placeNoteInput by rememberSaveable { mutableStateOf("Pune, Maharashtra, India") }
    var lastAutoPlaceNote by rememberSaveable { mutableStateOf("Pune, Maharashtra, India") }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var convertNonJpeg by rememberSaveable { mutableStateOf(true) }
    var confirmLiveWrite by rememberSaveable { mutableStateOf(true) }
    var burnLocationStamp by rememberSaveable { mutableStateOf(true) }
    var stampTheme by rememberSaveable { mutableStateOf("dark") }
    var showMiniMap by rememberSaveable { mutableStateOf(true) }
    var showCoords by rememberSaveable { mutableStateOf(true) }
    var showTimestamp by rememberSaveable { mutableStateOf(true) }
    var mapLayer by rememberSaveable(offlineOnlyMode) {
        mutableStateOf(if (offlineOnlyMode) "offline" else "street")
    }
    var flyRequest by remember { mutableStateOf(FlyToRequest(seq = 0, latitude = 18.5204, longitude = 73.8567, zoom = 12)) }

    var gpsFixStatus by rememberSaveable { mutableStateOf<String?>(null) }
    var gpsAccuracyMeters by rememberSaveable { mutableStateOf<Float?>(null) }
    var isFetchingGps by remember { mutableStateOf(false) }
    var isReverseGeocoding by remember { mutableStateOf(false) }
    var isWriting by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var writeOutcome by remember { mutableStateOf<GeotagWriteOutcome?>(null) }
    var searchResultsExpanded by remember { mutableStateOf(false) }
    var isSearchingOnline by remember { mutableStateOf(false) }
    var onlineSearchHits by remember { mutableStateOf<List<MapSearchHit>>(emptyList()) }
    var onlineSearchNotice by remember { mutableStateOf<String?>(null) }

    val effectiveLayer = if (offlineOnlyMode) "offline" else mapLayer
    val stampMapLayer = if (offlineOnlyMode || effectiveLayer == "offline") "offline" else "satellite"
    val requestFlyTo = { lat: Double, lon: Double, zoom: Int ->
        flyRequest = FlyToRequest(seq = flyRequest.seq + 1, latitude = lat, longitude = lon, zoom = zoom)
    }

    LaunchedEffect(initialSelectedUri) {
        if (!initialSelectedUri.isNullOrBlank() && selectedPhotoUri == null) {
            selectedPhotoUri = initialSelectedUri
        }
    }

    LaunchedEffect(selectedPhotoUri) {
        val uri = selectedPhotoUri
        if (uri.isNullOrBlank()) {
            photoReport = null
            return@LaunchedEffect
        }
        photoReport = withContext(Dispatchers.IO) {
            runCatching {
                val meta = saf.inspectUri(uri)
                val tmp = saf.copyUriToTempFile(uri, "gps_inspect_")
                try {
                    GpsExifEngine.inspectFile(tmp, meta.mimeType)
                } finally {
                    tmp.delete()
                }
            }.getOrNull()
        }
    }

    val pickPhotoLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            selectedPhotoUri = uri.toString()
            writeOutcome = null
            errorMessage = null
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        val capUri = pendingCameraUri
        if (success && capUri != null) {
            selectedPhotoUri = capUri.toString()
            writeOutcome = null
            errorMessage = null
        }
    }

    val launchCamera = {
        runCatching {
            val file = saf.createTempFile("cam_geotag_", "jpg")
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            pendingCameraUri = uri
            takePictureLauncher.launch(uri)
        }.onFailure { err ->
            errorMessage = "Unable to launch camera: ${err.message}"
        }
    }

    val cameraPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) launchCamera()
        else onShowMessage("Camera permission denied", true)
    }

    val fetchLiveLocation = {
        scope.launch {
            isFetchingGps = true
            errorMessage = null
            gpsFixStatus = "Acquiring live GPS fix…"
            val fix = acquireDeviceLocation(context)
            isFetchingGps = false
            if (fix != null) {
                latInput = String.format(Locale.US, "%.6f", fix.latitude)
                lonInput = String.format(Locale.US, "%.6f", fix.longitude)
                if (fix.hasAltitude()) altInput = String.format(Locale.US, "%.1f", fix.altitude)
                gpsAccuracyMeters = if (fix.hasAccuracy()) fix.accuracy else null
                gpsFixStatus = "GPS locked via ${fix.provider ?: "location"}" +
                    (gpsAccuracyMeters?.let { " (±${it.toInt()} m)" } ?: "")
                requestFlyTo(fix.latitude, fix.longitude, 15)
                if (!offlineOnlyMode && (placeNoteInput == lastAutoPlaceNote || placeNoteInput.isBlank())) {
                    scope.launch {
                        isReverseGeocoding = true
                        val resolved = withContext(Dispatchers.IO) {
                            GpsStampRenderer.queryNominatimReverse(fix.latitude, fix.longitude)
                        }
                        isReverseGeocoding = false
                        if (!resolved.isNullOrBlank()) {
                            placeNoteInput = resolved
                            lastAutoPlaceNote = resolved
                        }
                    }
                }
            } else {
                gpsFixStatus = "Unable to obtain GPS fix. Ensure Location is enabled or use Map & Search mode."
            }
        }
    }

    val locationPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) fetchLiveLocation()
        else onShowMessage("Location permission is required for Live GPS Mode", true)
    }

    val parsedLat = latInput.trim().toDoubleOrNull()?.coerceIn(-90.0, 90.0) ?: 18.5204
    val parsedLon = lonInput.trim().toDoubleOrNull()?.coerceIn(-180.0, 180.0) ?: 73.8567

    val triggerReverseGeocode: (Double, Double, Boolean) -> Unit = { lat, lon, force ->
        if (!offlineOnlyMode && (force || placeNoteInput == lastAutoPlaceNote || placeNoteInput.isBlank())) {
            scope.launch {
                isReverseGeocoding = true
                val resolved = withContext(Dispatchers.IO) {
                    GpsStampRenderer.queryNominatimReverse(lat, lon)
                }
                isReverseGeocoding = false
                if (!resolved.isNullOrBlank()) {
                    placeNoteInput = resolved
                    lastAutoPlaceNote = resolved
                }
            }
        }
    }

    LaunchedEffect(searchQuery, offlineOnlyMode) {
        val trimmed = searchQuery.trim()
        if (offlineOnlyMode || trimmed.length < 3 || !searchResultsExpanded) {
            if (trimmed.length < 3) {
                onlineSearchHits = emptyList()
                onlineSearchNotice = null
            }
            isSearchingOnline = false
            return@LaunchedEffect
        }
        delay(450L)
        isSearchingOnline = true
        onlineSearchNotice = null
        val hits = withContext(Dispatchers.IO) { queryNominatim(trimmed) }
        onlineSearchHits = hits
        isSearchingOnline = false
        if (hits.isEmpty()) {
            onlineSearchNotice = "No online matches; offline index results shown above."
        }
    }

    val runImmediateSearch = {
        val trimmed = searchQuery.trim()
        if (trimmed.isNotEmpty()) {
            searchResultsExpanded = true
            if (!offlineOnlyMode && trimmed.length >= 2) {
                scope.launch {
                    isSearchingOnline = true
                    onlineSearchNotice = null
                    val hits = withContext(Dispatchers.IO) { queryNominatim(trimmed) }
                    onlineSearchHits = hits
                    isSearchingOnline = false
                    if (hits.isEmpty()) {
                        onlineSearchNotice = "No online matches; offline index results shown above."
                    }
                }
            }
        }
    }

    val selectSearchHit: (MapSearchHit) -> Unit = { hit ->
        latInput = String.format(Locale.US, "%.6f", hit.latitude)
        lonInput = String.format(Locale.US, "%.6f", hit.longitude)
        val resolvedPlace = hit.subtitle.ifBlank { hit.title }
        placeNoteInput = resolvedPlace
        lastAutoPlaceNote = resolvedPlace
        searchResultsExpanded = false
        onlineSearchNotice = null
        requestFlyTo(hit.latitude, hit.longitude, 14)
    }

    Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.md)) {
        // 3-Mode Selector
        Surface(
            shape = ZeltonTheme.shapes.input,
            color = colors.surfaceCard,
            border = BorderStroke(ZeltonSpacing.borderWidth, colors.border)
        ) {
            TabRow(
                selectedTabIndex = activeMode,
                containerColor = colors.surfaceCard,
                contentColor = colors.primaryAccent
            ) {
                Tab(
                    selected = activeMode == 0,
                    onClick = { activeMode = 0 },
                    text = { Text("Live GPS", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                )
                Tab(
                    selected = activeMode == 1,
                    onClick = { activeMode = 1 },
                    text = { Text("Map", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                )
                Tab(
                    selected = activeMode == 2,
                    onClick = { activeMode = 2 },
                    text = { Text("EXIF Edit", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                )
            }
        }

        // Photo Source Card (shared across all 3 modes)
        ZeltonCard(modifier = Modifier.fillMaxWidth()) {
            Text("Photo Source", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            Spacer(Modifier.height(ZeltonSpacing.sm))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
            ) {
                ZeltonSecondaryButton(
                    text = "Pick Photo",
                    onClick = { pickPhotoLauncher.launch(arrayOf("image/*")) },
                    leadingIcon = Icons.Rounded.PhotoLibrary,
                    modifier = Modifier.weight(1f)
                )
                ZeltonOutlinedButton(
                    text = "Camera",
                    onClick = {
                        val hasCam = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                            PackageManager.PERMISSION_GRANTED
                        if (hasCam) launchCamera() else cameraPermLauncher.launch(Manifest.permission.CAMERA)
                    },
                    leadingIcon = Icons.Rounded.CameraAlt,
                    modifier = Modifier.weight(1f)
                )
            }

            selectedPhotoUri?.let { uriStr ->
                Spacer(Modifier.height(ZeltonSpacing.md))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(225.dp)
                        .clip(ZeltonTheme.shapes.input)
                        .background(colors.backgroundSecondary)
                ) {
                    AsyncImage(
                        model = Uri.parse(uriStr),
                        contentDescription = "Selected photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    if (burnLocationStamp) {
                        LiveGpsBannerPreviewOverlay(
                            placeNote = placeNoteInput,
                            latitude = parsedLat,
                            longitude = parsedLon,
                            altitudeMeters = altInput.trim().toDoubleOrNull(),
                            dateTimeOriginal = dateTimeInput,
                            stampTheme = stampTheme,
                            offlineOnlyMode = offlineOnlyMode,
                            stampMapLayer = stampMapLayer,
                            showMiniMap = showMiniMap,
                            showCoords = showCoords,
                            showTimestamp = showTimestamp,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(horizontal = 4.dp, vertical = 4.dp)
                        )
                    }
                }
                photoReport?.let { rep ->
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    Text(
                        text = "${rep.formatLabel} · ${rep.width}×${rep.height} px" +
                            (rep.latitude?.let { lat -> " · Existing GPS: ${String.format(Locale.US, "%.4f, %.4f", lat, rep.longitude ?: 0.0)}" } ?: " · No existing GPS"),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary
                    )
                    if (!rep.supportsStandardGpsExif) {
                        Spacer(Modifier.height(ZeltonSpacing.sm))
                        Surface(
                            shape = ZeltonTheme.shapes.input,
                            color = colors.warningContainer,
                            border = BorderStroke(ZeltonSpacing.borderWidth, colors.warning.copy(alpha = 0.5f))
                        ) {
                            Column(modifier = Modifier.padding(ZeltonSpacing.sm)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Warning, null, tint = colors.warning, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(ZeltonSpacing.xs))
                                    Text(
                                        text = "${rep.formatLabel} lacks standard EXIF GPS blocks",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.warning,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Convert to 98% JPEG to embed verified EXIF GPS",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Switch(checked = convertNonJpeg, onCheckedChange = { convertNonJpeg = it })
                                }
                            }
                        }
                    }
                }
            }
        }

        // Mode-specific Controls
        when (activeMode) {
            0 -> {
                ZeltonCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Mode 1 · Live Device GPS", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Spacer(Modifier.height(ZeltonSpacing.xs))
                    Text(
                        text = "Requests runtime location permission only when you tap Lock Live GPS. Requires your explicit confirmation before writing EXIF tags.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                    Spacer(Modifier.height(ZeltonSpacing.md))
                    ZeltonPrimaryButton(
                        text = if (isFetchingGps) "Acquiring GPS…" else "Lock Live GPS Coordinates",
                        onClick = {
                            val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                            val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                            if (fine || coarse) fetchLiveLocation()
                            else locationPermLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                        },
                        enabled = !isFetchingGps,
                        isLoading = isFetchingGps,
                        leadingIcon = Icons.Rounded.MyLocation,
                        modifier = Modifier.fillMaxWidth()
                    )
                    gpsFixStatus?.let { status ->
                        Spacer(Modifier.height(ZeltonSpacing.sm))
                        Text(status, style = MaterialTheme.typography.labelMedium, color = colors.primaryAccent)
                    }
                    Spacer(Modifier.height(ZeltonSpacing.md))
                    GpsSearchableMapSection(
                        latitude = parsedLat,
                        longitude = parsedLon,
                        offlineOnlyMode = offlineOnlyMode,
                        effectiveLayer = effectiveLayer,
                        onLayerSelected = { mapLayer = it },
                        searchQuery = searchQuery,
                        onSearchQueryChange = {
                            searchQuery = it
                            searchResultsExpanded = it.isNotBlank()
                        },
                        searchResultsExpanded = searchResultsExpanded,
                        isSearchingOnline = isSearchingOnline,
                        onlineSearchHits = onlineSearchHits,
                        onlineSearchNotice = onlineSearchNotice,
                        onTriggerSearch = runImmediateSearch,
                        onClearSearch = {
                            searchQuery = ""
                            searchResultsExpanded = false
                            onlineSearchHits = emptyList()
                            onlineSearchNotice = null
                        },
                        onSelectHit = selectSearchHit,
                        flyRequest = flyRequest,
                        onCenterPin = { requestFlyTo(parsedLat, parsedLon, 15) },
                        onCoordinatePicked = { lat, lon ->
                            latInput = String.format(Locale.US, "%.6f", lat)
                            lonInput = String.format(Locale.US, "%.6f", lon)
                            triggerReverseGeocode(lat, lon, false)
                        }
                    )
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = confirmLiveWrite, onCheckedChange = { confirmLiveWrite = it })
                        Text(
                            text = "I confirm embedding these coordinates into photo EXIF",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textPrimary
                        )
                    }
                }
            }

            1 -> {
                ZeltonCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Mode 2 · Map & Location Search", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    GpsSearchableMapSection(
                        latitude = parsedLat,
                        longitude = parsedLon,
                        offlineOnlyMode = offlineOnlyMode,
                        effectiveLayer = effectiveLayer,
                        onLayerSelected = { mapLayer = it },
                        searchQuery = searchQuery,
                        onSearchQueryChange = {
                            searchQuery = it
                            searchResultsExpanded = it.isNotBlank()
                        },
                        searchResultsExpanded = searchResultsExpanded,
                        isSearchingOnline = isSearchingOnline,
                        onlineSearchHits = onlineSearchHits,
                        onlineSearchNotice = onlineSearchNotice,
                        onTriggerSearch = runImmediateSearch,
                        onClearSearch = {
                            searchQuery = ""
                            searchResultsExpanded = false
                            onlineSearchHits = emptyList()
                            onlineSearchNotice = null
                        },
                        onSelectHit = selectSearchHit,
                        flyRequest = flyRequest,
                        onCenterPin = { requestFlyTo(parsedLat, parsedLon, 15) },
                        onCoordinatePicked = { lat, lon ->
                            latInput = String.format(Locale.US, "%.6f", lat)
                            lonInput = String.format(Locale.US, "%.6f", lon)
                            triggerReverseGeocode(lat, lon, false)
                        }
                    )
                }
            }

            else -> {
                ZeltonCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Mode 3 · Existing Photo EXIF Inspector & Editor", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    val rep = photoReport
                    if (rep == null) {
                        Text("Pick a photo above to inspect or strip its EXIF & GPS tags.", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    } else {
                        Surface(
                            shape = ZeltonTheme.shapes.input,
                            color = colors.backgroundSecondary,
                            border = BorderStroke(ZeltonSpacing.borderWidth, colors.border)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(ZeltonSpacing.md),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text("Format: ${rep.formatLabel} · ${rep.width}×${rep.height} px", style = ZeltonMonoStyle, color = colors.textPrimary)
                                Text("Camera: ${listOfNotNull(rep.make, rep.model).joinToString(" ").ifBlank { "Unavailable" }}", style = ZeltonMonoStyle, color = colors.textSecondary)
                                Text("Captured: ${rep.dateTimeOriginal ?: "Unavailable"}", style = ZeltonMonoStyle, color = colors.textSecondary)
                                if (rep.latitude != null && rep.longitude != null) {
                                    Text(
                                        text = "GPS: ${String.format(Locale.US, "%.6f, %.6f", rep.latitude, rep.longitude)}",
                                        style = ZeltonMonoStyle,
                                        color = colors.primaryAccent
                                    )
                                    Text(
                                        text = "DMS: ${GpsGeodesy.toDms(rep.latitude!!, true)}, ${GpsGeodesy.toDms(rep.longitude!!, false)}",
                                        style = ZeltonMonoStyle,
                                        color = colors.textSecondary
                                    )
                                } else {
                                    Text("GPS: No coordinates present", style = ZeltonMonoStyle, color = colors.textMuted)
                                }
                            }
                        }
                        Spacer(Modifier.height(ZeltonSpacing.md))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
                        ) {
                            if (rep.latitude != null && rep.longitude != null) {
                                ZeltonOutlinedButton(
                                    text = "Load into Fields",
                                    onClick = {
                                        latInput = String.format(Locale.US, "%.6f", rep.latitude)
                                        lonInput = String.format(Locale.US, "%.6f", rep.longitude)
                                        rep.altitudeMeters?.let { altInput = String.format(Locale.US, "%.1f", it) }
                                        rep.dateTimeOriginal?.let { dateTimeInput = it }
                                    },
                                    leadingIcon = Icons.Rounded.EditLocationAlt,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            ZeltonOutlinedButton(
                                text = "Remove GPS Tags",
                                onClick = {
                                    val uri = selectedPhotoUri ?: return@ZeltonOutlinedButton
                                    scope.launch {
                                        isWriting = true
                                        errorMessage = null
                                        val res = withContext(Dispatchers.IO) {
                                            runCatching {
                                                GpsExifEngine.writeOrStripGps(
                                                    saf = saf,
                                                    inputUri = uri,
                                                    latitude = null,
                                                    longitude = null,
                                                    altitudeMeters = null,
                                                    dateTimeOriginal = null,
                                                    placeNote = null,
                                                    stripGps = true,
                                                    convertNonJpeg = convertNonJpeg
                                                )
                                            }
                                        }
                                        isWriting = false
                                        res.onSuccess { writeOutcome = it }
                                            .onFailure { errorMessage = it.message }
                                    }
                                },
                                enabled = !isWriting,
                                leadingIcon = Icons.Rounded.DeleteForever,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // Coordinate & EXIF Fields Card
        ZeltonCard(modifier = Modifier.fillMaxWidth()) {
            Text("Target EXIF Metadata", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            Spacer(Modifier.height(ZeltonSpacing.sm))
            Row(horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)) {
                OutlinedTextField(
                    value = latInput,
                    onValueChange = { latInput = it },
                    label = { Text("Latitude") },
                    singleLine = true,
                    textStyle = ZeltonMonoStyle,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = lonInput,
                    onValueChange = { lonInput = it },
                    label = { Text("Longitude") },
                    singleLine = true,
                    textStyle = ZeltonMonoStyle,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(ZeltonSpacing.sm))
            Row(horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)) {
                OutlinedTextField(
                    value = altInput,
                    onValueChange = { altInput = it },
                    label = { Text("Altitude (m)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = dateTimeInput,
                    onValueChange = { dateTimeInput = it },
                    label = { Text("Date (YYYY:MM:DD HH:MM:SS)") },
                    singleLine = true,
                    modifier = Modifier.weight(1.4f)
                )
            }
            Spacer(Modifier.height(ZeltonSpacing.sm))
            OutlinedTextField(
                value = placeNoteInput,
                onValueChange = { placeNoteInput = it },
                label = { Text(if (isReverseGeocoding) "Place / Address (looking up…)" else "Place / Description Note") },
                trailingIcon = if (!offlineOnlyMode) {
                    {
                        IconButton(onClick = { triggerReverseGeocode(parsedLat, parsedLon, true) }) {
                            Icon(Icons.Rounded.MyLocation, contentDescription = "Lookup address", tint = colors.primaryAccent)
                        }
                    }
                } else null,
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(ZeltonSpacing.md))
            Surface(
                shape = ZeltonTheme.shapes.input,
                color = colors.backgroundSecondary,
                border = BorderStroke(ZeltonSpacing.borderWidth, colors.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(ZeltonSpacing.sm),
                    verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.xs)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Show GPS Map Banner on Photo",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.textPrimary
                            )
                            Text(
                                text = "Burns translucent map card + verified EXIF GPS",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary
                            )
                        }
                        Switch(checked = burnLocationStamp, onCheckedChange = { burnLocationStamp = it })
                    }
                    if (burnLocationStamp) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.xs),
                            verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.xs)
                        ) {
                            ZeltonCategoryChip(
                                label = "Dark Glass",
                                selected = stampTheme == "dark",
                                onClick = { stampTheme = "dark" }
                            )
                            ZeltonCategoryChip(
                                label = "Classic White",
                                selected = stampTheme == "light",
                                onClick = { stampTheme = "light" }
                            )
                            ZeltonCategoryChip(
                                label = "Honey Studio",
                                selected = stampTheme == "honey",
                                onClick = { stampTheme = "honey" }
                            )
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.xs),
                            verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.xs)
                        ) {
                            ZeltonCategoryChip(
                                label = "Mini-Map",
                                selected = showMiniMap,
                                onClick = { showMiniMap = !showMiniMap }
                            )
                            ZeltonCategoryChip(
                                label = "Lat/Lon",
                                selected = showCoords,
                                onClick = { showCoords = !showCoords }
                            )
                            ZeltonCategoryChip(
                                label = "Date/Time",
                                selected = showTimestamp,
                                onClick = { showTimestamp = !showTimestamp }
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(ZeltonSpacing.md))
            ZeltonPrimaryButton(
                text = if (isWriting) "Rendering & Verifying EXIF…" else "Embed & Verify GPS EXIF",
                onClick = {
                    val uri = selectedPhotoUri
                    if (uri.isNullOrBlank()) {
                        errorMessage = "Select or capture a photo first"
                        return@ZeltonPrimaryButton
                    }
                    if (activeMode == 0 && !confirmLiveWrite) {
                        errorMessage = "Confirm embedding live GPS coordinates first"
                        return@ZeltonPrimaryButton
                    }
                    val lat = latInput.trim().toDoubleOrNull()
                    val lon = lonInput.trim().toDoubleOrNull()
                    if (lat == null || lon == null || lat !in -90.0..90.0 || lon !in -180.0..180.0) {
                        errorMessage = "Enter valid Latitude (-90..90) and Longitude (-180..180)"
                        return@ZeltonPrimaryButton
                    }
                    val alt = altInput.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()
                    scope.launch {
                        isWriting = true
                        errorMessage = null
                        val res = withContext(Dispatchers.IO) {
                            runCatching {
                                GpsExifEngine.writeOrStripGps(
                                    saf = saf,
                                    inputUri = uri,
                                    latitude = lat,
                                    longitude = lon,
                                    altitudeMeters = alt,
                                    dateTimeOriginal = dateTimeInput.trim().ifEmpty { null },
                                    placeNote = placeNoteInput.trim().ifEmpty { null },
                                    stripGps = false,
                                    convertNonJpeg = convertNonJpeg,
                                    burnLocationStamp = burnLocationStamp,
                                    stampTheme = stampTheme,
                                    mapLayer = stampMapLayer,
                                    offlineOnlyMode = offlineOnlyMode,
                                    accuracyMeters = gpsAccuracyMeters,
                                    showMiniMap = showMiniMap,
                                    showCoords = showCoords,
                                    showTimestamp = showTimestamp
                                )
                            }
                        }
                        isWriting = false
                        res.onSuccess { writeOutcome = it }
                            .onFailure { errorMessage = it.message }
                    }
                },
                enabled = !isWriting,
                isLoading = isWriting,
                leadingIcon = Icons.Rounded.AddLocationAlt,
                modifier = Modifier.fillMaxWidth()
            )
        }

        errorMessage?.let { err ->
            ZeltonErrorBanner(message = err)
        }

        writeOutcome?.let { outcome ->
            ZeltonCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Verified, null, tint = colors.success, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(ZeltonSpacing.xs))
                    Text(
                        text = if (outcome.strippedGps) "Verified: GPS EXIF Tags Removed" else "Verified EXIF GPS Embedded",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.success
                    )
                }
                Spacer(Modifier.height(ZeltonSpacing.sm))
                AsyncImage(
                    model = File(outcome.outputFile.filePath),
                    contentDescription = "Stamped geotagged photo output",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .clip(ZeltonTheme.shapes.input)
                        .background(colors.backgroundSecondary)
                )
                Spacer(Modifier.height(ZeltonSpacing.sm))
                if (!outcome.strippedGps && outcome.verifiedLatitude != null && outcome.verifiedLongitude != null) {
                    Text(
                        text = "Read-back check passed: ${String.format(Locale.US, "%.6f, %.6f", outcome.verifiedLatitude, outcome.verifiedLongitude)}",
                        style = ZeltonMonoStyle,
                        color = colors.textPrimary
                    )
                }
                outcome.convertedFromFormat?.let { fmt ->
                    Text(
                        text = "Converted from $fmt to JPEG so standard EXIF GPS tags persist cleanly.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
                Spacer(Modifier.height(ZeltonSpacing.md))
                FileOutputActionRow(
                    file = outcome.outputFile,
                    onSave = { onSaveFile(outcome.outputFile) },
                    onShare = { onShareFile(outcome.outputFile) },
                    onView = { onViewFile(outcome.outputFile) }
                )
            }
        }
    }
}

@Composable
private fun LiveGpsBannerPreviewOverlay(
    placeNote: String,
    latitude: Double,
    longitude: Double,
    altitudeMeters: Double?,
    dateTimeOriginal: String,
    stampTheme: String,
    offlineOnlyMode: Boolean,
    stampMapLayer: String,
    showMiniMap: Boolean,
    showCoords: Boolean,
    showTimestamp: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = when (stampTheme) {
        "light" -> BannerPreviewColors(
            bg = Color(0xEBFFFFFF),
            border = Color(0x240F172A),
            title = Color(0xFF0F172A),
            body = Color(0xFF334155),
            miniMapBg = Color(0xFFE2E8F0),
            miniMapGrid = Color(0xFFCBD5E1),
            miniMapBorder = Color(0x220F172A),
            bluePin = Color(0xFF2563EB),
            greenCal = Color(0xFF16A34A)
        )
        "honey" -> BannerPreviewColors(
            bg = Color(0xE324170F),
            border = Color(0x44FFC83D),
            title = Color(0xFFFFF7E6),
            body = Color(0xFFFDE68A),
            miniMapBg = Color(0xFF1A110B),
            miniMapGrid = Color(0xFF3D291C),
            miniMapBorder = Color(0x22FFC83D),
            bluePin = Color(0xFF3B82F6),
            greenCal = Color(0xFF22C55E)
        )
        else -> BannerPreviewColors(
            bg = Color(0xEE050507),
            border = Color(0x24FFFFFF),
            title = Color.White,
            body = Color(0xFFE5E7EB),
            miniMapBg = Color(0xFF0E1726),
            miniMapGrid = Color(0xFF1E293B),
            miniMapBorder = Color(0x18FFFFFF),
            bluePin = Color(0xFF3B82F6),
            greenCal = Color(0xFF22C55E)
        )
    }

    val miniMapBitmap by produceState<Bitmap?>(
        initialValue = null,
        latitude,
        longitude,
        offlineOnlyMode,
        stampMapLayer,
        showMiniMap
    ) {
        value = if (showMiniMap && !offlineOnlyMode && stampMapLayer != "offline") {
            withContext(Dispatchers.IO) {
                GpsStampRenderer.fetchCenteredMiniMapBitmap(latitude, longitude, stampMapLayer)
            }
        } else null
    }

    val (headline, fullAddress) = remember(placeNote, latitude, longitude) {
        GpsStampRenderer.splitHeadlineAndAddress(placeNote, latitude, longitude)
    }
    val altPart = if (altitudeMeters != null && altitudeMeters.isFinite()) {
        String.format(Locale.US, " · Alt %.0fm", altitudeMeters)
    } else ""

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.End
    ) {
        // Protruding top-right GPS tab ONLY
        Surface(
            shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 0.dp, bottomEnd = 0.dp),
            color = palette.bg,
            border = BorderStroke(0.8.dp, palette.border)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Canvas(modifier = Modifier.size(13.dp)) {
                    val w = size.width
                    val h = size.height
                    val topY = h * 0.25f
                    val botY = h * 0.95f
                    val fold = h * 0.10f
                    val p1 = Path().apply {
                        moveTo(0f, topY + fold); lineTo(w * 0.34f, topY)
                        lineTo(w * 0.34f, botY - fold); lineTo(0f, botY); close()
                    }
                    val p2 = Path().apply {
                        moveTo(w * 0.34f, topY); lineTo(w * 0.67f, topY + fold)
                        lineTo(w * 0.67f, botY); lineTo(w * 0.34f, botY - fold); close()
                    }
                    val p3 = Path().apply {
                        moveTo(w * 0.67f, topY + fold); lineTo(w, topY)
                        lineTo(w, botY); lineTo(w * 0.67f, botY); close()
                    }
                    drawPath(p1, Color(0xFF4ADE80))
                    drawPath(p2, Color(0xFF38BDF8))
                    drawPath(p3, Color(0xFF22C55E))
                    val cx = w * 0.5f
                    val r = w * 0.21f
                    val headY = h * 0.28f
                    drawCircle(Color(0xFFEF4444), radius = r, center = Offset(cx, headY))
                    val tip = Path().apply {
                        moveTo(cx - r * 0.85f, headY + r * 0.35f)
                        lineTo(cx, h * 0.72f)
                        lineTo(cx + r * 0.85f, headY + r * 0.35f)
                        close()
                    }
                    drawPath(tip, Color(0xFFEF4444))
                    drawCircle(Color(0xFF111827), radius = r * 0.38f, center = Offset(cx, headY))
                }
                Text(
                    text = "GPS",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.title
                )
            }
        }

        // Main bottom card directly flush beneath the tab
        Surface(
            shape = RoundedCornerShape(topStart = 9.dp, topEnd = 0.dp, bottomStart = 9.dp, bottomEnd = 9.dp),
            color = palette.bg,
            border = BorderStroke(0.8.dp, palette.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (showMiniMap) {
                    Box(
                        modifier = Modifier
                            .width(92.dp)
                            .height(70.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(palette.miniMapBg)
                    ) {
                        val bmp = miniMapBitmap
                        if (bmp != null) {
                            val imgBmp = remember(bmp) { bmp.asImageBitmap() }
                            Image(
                                bitmap = imgBmp,
                                contentDescription = "Live mini-map",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                for (i in 1..4) {
                                    val x = size.width * i / 5f
                                    drawLine(palette.miniMapGrid, Offset(x, 0f), Offset(x, size.height), 1f)
                                }
                                for (i in 1..3) {
                                    val y = size.height * i / 4f
                                    drawLine(palette.miniMapGrid, Offset(0f, y), Offset(size.width, y), 1f)
                                }
                                drawCircle(palette.bluePin.copy(alpha = 0.4f), radius = size.height * 0.24f, style = Stroke(1.5f))
                            }
                        }
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val r = size.height * 0.185f
                            val headY = cy - r * 0.45f
                            drawOval(
                                color = Color.Black.copy(alpha = 0.45f),
                                topLeft = Offset(cx - r * 0.65f, cy + r * 0.9f),
                                size = androidx.compose.ui.geometry.Size(r * 1.3f, r * 0.42f)
                            )
                            val pin = Path().apply {
                                moveTo(cx - r * 0.88f, headY + r * 0.34f)
                                lineTo(cx, cy + r * 1.15f)
                                lineTo(cx + r * 0.88f, headY + r * 0.34f)
                                close()
                            }
                            drawPath(pin, Color(0xFFEF4444))
                            drawCircle(Color(0xFFEF4444), radius = r, center = Offset(cx, headY))
                            drawPath(pin, Color(0xFF991B1B), style = Stroke(1f))
                            drawCircle(Color(0xFF111827), radius = r * 0.38f, center = Offset(cx, headY))
                        }
                        Surface(
                            shape = RoundedCornerShape(7.dp),
                            color = Color.Transparent,
                            border = BorderStroke(0.8.dp, palette.miniMapBorder),
                            modifier = Modifier.fillMaxSize()
                        ) {}
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    // Row 1: Headline (no icon)
                    Text(
                        text = headline,
                        fontSize = 12.sp,
                        lineHeight = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.title,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    // Row 2: Blue pin + Full Address (up to 2 lines)
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        PreviewPinDot(color = palette.bluePin, modifier = Modifier.padding(top = 1.dp).size(11.dp))
                        Text(
                            text = fullAddress,
                            fontSize = 9.sp,
                            lineHeight = 11.sp,
                            color = palette.body,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    // Row 3: Blue pin + Lat/Long
                    if (showCoords) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            PreviewPinDot(color = palette.bluePin, modifier = Modifier.size(11.dp))
                            Text(
                                text = String.format(Locale.US, "Lat %.4f°  |  Long %.4f°%s", latitude, longitude, altPart),
                                fontSize = 9.sp,
                                lineHeight = 11.sp,
                                color = palette.body,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    // Row 4: Green calendar + Timestamp
                    if (showTimestamp) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            PreviewCalendarDot(color = palette.greenCal, modifier = Modifier.size(11.dp))
                            Text(
                                text = GpsStampRenderer.formatDisplayTimestamp(dateTimeOriginal.ifBlank { null }),
                                fontSize = 9.sp,
                                lineHeight = 11.sp,
                                color = palette.body,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviewPinDot(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val r = size.minDimension * 0.36f
        val headY = size.height * 0.38f
        val pin = Path().apply {
            moveTo(cx - r * 0.88f, headY + r * 0.34f)
            lineTo(cx, size.height * 0.94f)
            lineTo(cx + r * 0.88f, headY + r * 0.34f)
            close()
        }
        drawPath(pin, color)
        drawCircle(color, radius = r, center = Offset(cx, headY))
        drawCircle(Color(0xFF0B1120), radius = r * 0.36f, center = Offset(cx, headY))
    }
}

@Composable
private fun PreviewCalendarDot(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = (w * 0.12f).coerceAtLeast(1f)
        val topY = h * 0.15f
        drawRoundRect(
            color = color,
            topLeft = Offset(stroke * 0.5f, topY),
            size = androidx.compose.ui.geometry.Size(w - stroke, h - topY - stroke * 0.5f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.15f, w * 0.15f),
            style = Stroke(stroke)
        )
        drawLine(color, Offset(stroke * 0.5f, h * 0.42f), Offset(w - stroke * 0.5f, h * 0.42f), stroke)
        drawLine(color, Offset(w * 0.3f, 0f), Offset(w * 0.3f, topY + stroke), stroke)
        drawLine(color, Offset(w * 0.7f, 0f), Offset(w * 0.7f, topY + stroke), stroke)
    }
}

private data class BannerPreviewColors(
    val bg: Color,
    val border: Color,
    val title: Color,
    val body: Color,
    val miniMapBg: Color,
    val miniMapGrid: Color,
    val miniMapBorder: Color,
    val bluePin: Color,
    val greenCal: Color
)

private data class FlyToRequest(
    val seq: Int,
    val latitude: Double,
    val longitude: Double,
    val zoom: Int
)

private data class MapSearchHit(
    val title: String,
    val subtitle: String,
    val latitude: Double,
    val longitude: Double,
    val isOffline: Boolean
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GpsSearchableMapSection(
    latitude: Double,
    longitude: Double,
    offlineOnlyMode: Boolean,
    effectiveLayer: String,
    onLayerSelected: (String) -> Unit,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    searchResultsExpanded: Boolean,
    isSearchingOnline: Boolean,
    onlineSearchHits: List<MapSearchHit>,
    onlineSearchNotice: String?,
    onTriggerSearch: () -> Unit,
    onClearSearch: () -> Unit,
    onSelectHit: (MapSearchHit) -> Unit,
    flyRequest: FlyToRequest,
    onCenterPin: () -> Unit,
    onCoordinatePicked: (Double, Double) -> Unit
) {
    val colors = ZeltonTheme.colors
    val focusManager = LocalFocusManager.current
    val offlineHits = remember(searchQuery) {
        if (searchQuery.isBlank()) emptyList()
        else OfflinePlacesIndex.search(searchQuery).take(4).map { place ->
            MapSearchHit(
                title = place.name,
                subtitle = "${place.region} · Offline",
                latitude = place.latitude,
                longitude = place.longitude,
                isOffline = true
            )
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = { Text("Search place or address...", maxLines = 1, overflow = TextOverflow.Ellipsis) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "Search") },
            trailingIcon = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = {
                            focusManager.clearFocus()
                            onClearSearch()
                        }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                    if (!offlineOnlyMode && searchQuery.trim().length >= 2) {
                        IconButton(onClick = {
                            focusManager.clearFocus()
                            onTriggerSearch()
                        }) {
                            Icon(Icons.Rounded.Search, contentDescription = "Search map", tint = colors.primaryAccent)
                        }
                    }
                }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = {
                focusManager.clearFocus()
                onTriggerSearch()
            }),
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = ZeltonTheme.shapes.input
        )

        if (searchResultsExpanded && searchQuery.isNotBlank()) {
            val combinedHits = offlineHits + onlineSearchHits
            Surface(
                shape = ZeltonTheme.shapes.input,
                color = colors.backgroundSecondary,
                border = BorderStroke(ZeltonSpacing.borderWidth, colors.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (isSearchingOnline) {
                        Text(
                            text = "Searching OpenStreetMap…",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.primaryAccent,
                            modifier = Modifier.padding(horizontal = ZeltonSpacing.md, vertical = ZeltonSpacing.sm)
                        )
                    }
                    combinedHits.forEachIndexed { index, hit ->
                        if (index > 0 || isSearchingOnline) {
                            HorizontalDivider(color = colors.border.copy(alpha = 0.5f))
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    focusManager.clearFocus()
                                    onSelectHit(hit)
                                }
                                .padding(horizontal = ZeltonSpacing.md, vertical = ZeltonSpacing.sm),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocationOn,
                                contentDescription = null,
                                tint = if (hit.isOffline) colors.textSecondary else colors.primaryAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = hit.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (hit.isOffline) hit.subtitle else "${hit.subtitle} · OSM",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    if (!isSearchingOnline && combinedHits.isEmpty()) {
                        Text(
                            text = onlineSearchNotice ?: "No matching places found.",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary,
                            modifier = Modifier.padding(horizontal = ZeltonSpacing.md, vertical = ZeltonSpacing.sm)
                        )
                    } else if (!isSearchingOnline && onlineSearchNotice != null && onlineSearchHits.isEmpty()) {
                        HorizontalDivider(color = colors.border.copy(alpha = 0.5f))
                        Text(
                            text = onlineSearchNotice,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted,
                            modifier = Modifier.padding(horizontal = ZeltonSpacing.md, vertical = ZeltonSpacing.xs)
                        )
                    }
                }
            }
        } else {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.xs),
                verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.xs)
            ) {
                OfflinePlacesIndex.places.take(6).forEach { place ->
                    ZeltonCategoryChip(
                        label = place.name,
                        selected = false,
                        onClick = {
                            onSelectHit(
                                MapSearchHit(
                                    title = place.name,
                                    subtitle = "${place.name}, ${place.region}",
                                    latitude = place.latitude,
                                    longitude = place.longitude,
                                    isOffline = true
                                )
                            )
                        }
                    )
                }
            }
        }

        // Map Layer Chips
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.xs),
            verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.xs)
        ) {
            if (!offlineOnlyMode) {
                ZeltonCategoryChip(
                    label = "Street",
                    selected = effectiveLayer == "street",
                    onClick = { onLayerSelected("street") }
                )
                ZeltonCategoryChip(
                    label = "Satellite",
                    selected = effectiveLayer == "satellite",
                    onClick = { onLayerSelected("satellite") }
                )
                ZeltonCategoryChip(
                    label = "Offline",
                    selected = effectiveLayer == "offline",
                    onClick = { onLayerSelected("offline") }
                )
            } else {
                ZeltonCategoryChip(
                    label = "Offline Map (Zero-network)",
                    selected = true,
                    onClick = {}
                )
            }
        }

        if (effectiveLayer != "offline" && !offlineOnlyMode) {
            LeafletOsmMapView(
                latitude = latitude,
                longitude = longitude,
                layer = effectiveLayer,
                flyRequest = flyRequest,
                onCenterPin = onCenterPin,
                onCoordinatePicked = onCoordinatePicked
            )
        } else {
            InteractiveOfflineCoordinateMap(
                latitude = latitude,
                longitude = longitude,
                flySeq = flyRequest.seq,
                onCenterPin = onCenterPin,
                onCoordinatePicked = onCoordinatePicked
            )
        }
    }
}

@Composable
private fun MapFloatingButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    tint: Color? = null
) {
    val colors = ZeltonTheme.colors
    Surface(
        shape = CircleShape,
        color = colors.surfaceCard.copy(alpha = 0.94f),
        border = BorderStroke(ZeltonSpacing.borderWidth, colors.border),
        shadowElevation = 4.dp,
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint ?: colors.textPrimary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun InteractiveOfflineCoordinateMap(
    latitude: Double,
    longitude: Double,
    flySeq: Int,
    onCenterPin: () -> Unit,
    onCoordinatePicked: (Double, Double) -> Unit
) {
    val colors = ZeltonTheme.colors
    var zoom by remember { mutableFloatStateOf(1f) }
    var panLon by remember { mutableFloatStateOf(0f) }
    var panLat by remember { mutableFloatStateOf(0f) }

    val latestOnPicked by rememberUpdatedState(onCoordinatePicked)

    LaunchedEffect(flySeq) {
        if (flySeq > 0) {
            zoom = zoom.coerceAtLeast(4f)
            val lonSpan = 360f / zoom
            val latSpan = 180f / zoom
            panLon = longitude.toFloat().coerceIn(-180f + lonSpan / 2f, 180f - lonSpan / 2f)
            panLat = latitude.toFloat().coerceIn(-90f + latSpan / 2f, 90f - latSpan / 2f)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(340.dp)
            .clip(ZeltonTheme.shapes.input)
            .background(Color(0xFF0E1726))
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val lonSpan = 360.0 / zoom
                    val latSpan = 180.0 / zoom
                    val minLon = (panLon - lonSpan / 2.0).coerceIn(-180.0, 180.0 - lonSpan)
                    val maxLat = (panLat + latSpan / 2.0).coerceIn(-90.0 + latSpan, 90.0)
                    val lon = (minLon + (offset.x / size.width) * lonSpan).coerceIn(-180.0, 180.0)
                    val lat = (maxLat - (offset.y / size.height) * latSpan).coerceIn(-90.0, 90.0)
                    latestOnPicked(lat, lon)
                }
            }
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoomChange, _ ->
                    val newZoom = (zoom * zoomChange).coerceIn(1f, 32f)
                    val newLonSpan = 360f / newZoom
                    val newLatSpan = 180f / newZoom
                    zoom = newZoom
                    if (newZoom <= 1.02f) {
                        panLon = 0f
                        panLat = 0f
                    } else {
                        val dLon = -(pan.x / size.width) * newLonSpan
                        val dLat = (pan.y / size.height) * newLatSpan
                        panLon = (panLon + dLon).coerceIn(-180f + newLonSpan / 2f, 180f - newLonSpan / 2f)
                        panLat = (panLat + dLat).coerceIn(-90f + newLatSpan / 2f, 90f - newLatSpan / 2f)
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val lonSpan = 360f / zoom
            val latSpan = 180f / zoom
            val minLon = (panLon - lonSpan / 2f).coerceIn(-180f, 180f - lonSpan)
            val maxLat = (panLat + latSpan / 2f).coerceIn(-90f + latSpan, 90f)

            fun toX(lon: Float): Float = ((lon - minLon) / lonSpan) * size.width
            fun toY(lat: Float): Float = ((maxLat - lat) / latSpan) * size.height

            // Graticule grid
            val gridColor = Color(0xFF1E293B)
            val step = if (zoom >= 8f) 10 else 30
            for (gLon in -180..180 step step) {
                val gx = toX(gLon.toFloat())
                if (gx in 0f..size.width) drawLine(gridColor, Offset(gx, 0f), Offset(gx, size.height), 1f)
            }
            for (gLat in -60..60 step step) {
                val gy = toY(gLat.toFloat())
                if (gy in 0f..size.height) drawLine(gridColor, Offset(0f, gy), Offset(size.width, gy), 1f)
            }

            // Simplified continental outlines for spatial orientation
            val landColor = Color(0xFF1E3A5F)
            val landStroke = Color(0xFF38BDF8).copy(alpha = 0.35f)
            val continents = listOf(
                listOf(-165f to 65f, -125f to 50f, -110f to 25f, -80f to 25f, -70f to 45f, -95f to 65f),
                listOf(-80f to 10f, -60f to 10f, -35f to -6f, -55f to -35f, -70f to -54f, -78f to -20f),
                listOf(-10f to 36f, 28f to 36f, 40f to 65f, -10f to 60f),
                listOf(-17f to 15f, 10f to 35f, 42f to 12f, 35f to -25f, 18f to -35f, 10f to 0f),
                listOf(30f to 68f, 140f to 65f, 140f to 35f, 105f to 10f, 80f to 8f, 68f to 23f, 38f to 35f),
                listOf(114f to -22f, 142f to -12f, 153f to -28f, 138f to -36f, 115f to -34f)
            )
            continents.forEach { poly ->
                val path = Path().apply {
                    poly.forEachIndexed { idx, (lo, la) ->
                        val px = toX(lo); val py = toY(la)
                        if (idx == 0) moveTo(px, py) else lineTo(px, py)
                    }
                    close()
                }
                drawPath(path, landColor)
                drawPath(path, landStroke, style = Stroke(width = 1.5f))
            }

            // Active pin
            val px = toX(longitude.toFloat())
            val py = toY(latitude.toFloat())
            drawCircle(Color(0xFFF59E0B).copy(alpha = 0.28f), radius = 24f, center = Offset(px, py))
            drawCircle(Color(0xFFF59E0B), radius = 9f, center = Offset(px, py))
            drawCircle(Color.White, radius = 4f, center = Offset(px, py))
        }

        // Top-left offline hint
        Surface(
            shape = ZeltonTheme.shapes.small,
            color = colors.surfaceCard.copy(alpha = 0.88f),
            border = BorderStroke(ZeltonSpacing.borderWidth, colors.border),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(ZeltonSpacing.sm)
        ) {
            Text(
                text = "Offline map · Pinch to zoom, drag to pan, tap to pin",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary,
                modifier = Modifier.padding(horizontal = ZeltonSpacing.sm, vertical = 4.dp)
            )
        }

        // Bottom-left coordinate + zoom pill
        Surface(
            shape = ZeltonTheme.shapes.small,
            color = colors.surfaceCard.copy(alpha = 0.92f),
            border = BorderStroke(ZeltonSpacing.borderWidth, colors.border),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(ZeltonSpacing.sm)
        ) {
            Text(
                text = "${String.format(Locale.US, "%.4f, %.4f", latitude, longitude)} · ${String.format(Locale.US, "%.1fx", zoom)}",
                style = ZeltonMonoStyle,
                color = colors.textPrimary,
                modifier = Modifier.padding(horizontal = ZeltonSpacing.sm, vertical = 4.dp)
            )
        }

        // Bottom-right floating +, -, Center controls
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(ZeltonSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            MapFloatingButton(
                icon = Icons.Rounded.MyLocation,
                contentDescription = "Center on pin",
                tint = colors.primaryAccent,
                onClick = {
                    val targetZoom = zoom.coerceAtLeast(4f)
                    zoom = targetZoom
                    val lonSpan = 360f / targetZoom
                    val latSpan = 180f / targetZoom
                    panLon = longitude.toFloat().coerceIn(-180f + lonSpan / 2f, 180f - lonSpan / 2f)
                    panLat = latitude.toFloat().coerceIn(-90f + latSpan / 2f, 90f - latSpan / 2f)
                    onCenterPin()
                }
            )
            MapFloatingButton(
                icon = Icons.Rounded.Add,
                contentDescription = "Zoom in",
                onClick = {
                    val newZoom = (zoom * 1.6f).coerceAtMost(32f)
                    val lonSpan = 360f / newZoom
                    val latSpan = 180f / newZoom
                    zoom = newZoom
                    panLon = longitude.toFloat().coerceIn(-180f + lonSpan / 2f, 180f - lonSpan / 2f)
                    panLat = latitude.toFloat().coerceIn(-90f + latSpan / 2f, 90f - latSpan / 2f)
                }
            )
            MapFloatingButton(
                icon = Icons.Rounded.Remove,
                contentDescription = "Zoom out",
                onClick = {
                    val newZoom = (zoom / 1.6f).coerceAtLeast(1f)
                    zoom = newZoom
                    if (newZoom <= 1.02f) {
                        panLon = 0f
                        panLat = 0f
                    } else {
                        val lonSpan = 360f / newZoom
                        val latSpan = 180f / newZoom
                        panLon = panLon.coerceIn(-180f + lonSpan / 2f, 180f - lonSpan / 2f)
                        panLat = panLat.coerceIn(-90f + latSpan / 2f, 90f - latSpan / 2f)
                    }
                }
            )
        }
    }
}

@SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility")
@Composable
private fun LeafletOsmMapView(
    latitude: Double,
    longitude: Double,
    layer: String,
    flyRequest: FlyToRequest,
    onCenterPin: () -> Unit,
    onCoordinatePicked: (Double, Double) -> Unit
) {
    val colors = ZeltonTheme.colors
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var currentZoom by remember { mutableIntStateOf(12) }
    var tileError by remember { mutableStateOf(false) }
    var lastHandledFlySeq by remember { mutableIntStateOf(flyRequest.seq) }
    val latestLayer by rememberUpdatedState(layer)
    val latestLat by rememberUpdatedState(latitude)
    val latestLon by rememberUpdatedState(longitude)

    val html = remember {
        """
        <!doctype html>
        <html>
        <head>
          <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no">
          <link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css"/>
          <script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
          <style>
            html, body { margin: 0; padding: 0; width: 100%; height: 100%; background: #0e1726; overflow: hidden; }
            #map { position: fixed; inset: 0; width: 100vw; height: 100vh; background: #0e1726; touch-action: none; }
          </style>
        </head>
        <body>
          <div id="map"></div>
          <script>
            var map = L.map('map', {
              center: [$latitude, $longitude],
              zoom: 12,
              zoomControl: false,
              attributionControl: false,
              touchZoom: true,
              dragging: true,
              doubleClickZoom: true,
              scrollWheelZoom: true
            });

            function syncMapSize() {
              if (window.map) window.map.invalidateSize(true);
            }
            window.addEventListener('resize', syncMapSize);
            if (typeof ResizeObserver !== 'undefined') {
              new ResizeObserver(syncMapSize).observe(document.getElementById('map'));
            }
            setTimeout(syncMapSize, 150);
            setTimeout(syncMapSize, 500);

            var errorCount = 0;
            function attachTileEvents(tl) {
              tl.on('tileerror', function() {
                errorCount++;
                if (errorCount >= 3 && window.ZeltonMap) window.ZeltonMap.onTileError(true);
              });
              tl.on('tileload', function() {
                errorCount = 0;
                if (window.ZeltonMap) window.ZeltonMap.onTileError(false);
              });
              return tl;
            }

            var streetLayer = attachTileEvents(L.tileLayer('https://server.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer/tile/{z}/{y}/{x}', {
              maxZoom: 19
            }));
            var satelliteLayer = attachTileEvents(L.tileLayer('https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/{z}/{y}/{x}', {
              maxZoom: 19
            }));

            var currentLayer = ('$layer' === 'satellite') ? satelliteLayer : streetLayer;
            currentLayer.addTo(map);

            var marker = L.marker([$latitude, $longitude], {draggable: true}).addTo(map);
            marker.on('dragend', function(e) {
              var p = e.target.getLatLng();
              if (window.ZeltonMap) window.ZeltonMap.onPick(p.lat, p.lng);
            });
            map.on('click', function(e) {
              marker.setLatLng(e.latlng);
              if (window.ZeltonMap) window.ZeltonMap.onPick(e.latlng.lat, e.latlng.lng);
            });
            map.on('zoomend', function() {
              if (window.ZeltonMap) window.ZeltonMap.onZoomChanged(map.getZoom());
            });

            window.setZeltonLayer = function(name) {
              syncMapSize();
              var next = (name === 'satellite') ? satelliteLayer : streetLayer;
              if (currentLayer === next) return;
              if (currentLayer) map.removeLayer(currentLayer);
              currentLayer = next;
              errorCount = 0;
              currentLayer.addTo(map);
            };

            window.setZeltonPin = function(lat, lon, zoom) {
              if (!window.map || !window.marker) return;
              syncMapSize();
              var cur = marker.getLatLng();
              var moved = Math.abs(cur.lat - lat) > 0.00005 || Math.abs(cur.lng - lon) > 0.00005;
              if (moved) {
                marker.setLatLng([lat, lon]);
              }
              if (typeof zoom === 'number' && zoom > 0) {
                map.flyTo([lat, lon], zoom, { duration: 0.65 });
              } else if (moved) {
                map.flyTo([lat, lon], map.getZoom(), { duration: 0.45 });
              }
            };

            window.zeltonZoomIn = function() { if (window.map) map.zoomIn(); };
            window.zeltonZoomOut = function() { if (window.map) map.zoomOut(); };
            window.zeltonInvalidateSize = syncMapSize;
          </script>
        </body>
        </html>
        """.trimIndent()
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(340.dp)
            .clip(ZeltonTheme.shapes.input)
    ) {
        AndroidView(
            factory = { ctx ->
                WebView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.allowFileAccess = false
                    settings.allowContentAccess = false
                    setOnTouchListener { v, event ->
                        when (event.actionMasked) {
                            MotionEvent.ACTION_DOWN,
                            MotionEvent.ACTION_POINTER_DOWN,
                            MotionEvent.ACTION_MOVE -> v.parent?.requestDisallowInterceptTouchEvent(true)
                            MotionEvent.ACTION_UP,
                            MotionEvent.ACTION_CANCEL -> v.parent?.requestDisallowInterceptTouchEvent(false)
                        }
                        false
                    }
                    webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView?, url: String?) {
                            super.onPageFinished(view, url)
                            view?.evaluateJavascript(
                                "if (window.zeltonInvalidateSize) window.zeltonInvalidateSize();" +
                                    "if (window.setZeltonLayer) window.setZeltonLayer('${latestLayer}');" +
                                    "if (window.setZeltonPin) window.setZeltonPin($latestLat, $latestLon, null);",
                                null
                            )
                        }
                    }
                    addJavascriptInterface(
                        object {
                            @JavascriptInterface
                            fun onPick(lat: Double, lon: Double) {
                                post { onCoordinatePicked(lat, lon) }
                            }

                            @JavascriptInterface
                            fun onZoomChanged(zoom: Int) {
                                post { currentZoom = zoom }
                            }

                            @JavascriptInterface
                            fun onTileError(hasError: Boolean) {
                                post { tileError = hasError }
                            }
                        },
                        "ZeltonMap"
                    )
                    loadDataWithBaseURL("https://zelton.local/", html, "text/html", "UTF-8", null)
                    webViewRef = this
                }
            },
            update = { wv ->
                webViewRef = wv
                wv.evaluateJavascript("if (window.setZeltonLayer) window.setZeltonLayer('$layer');", null)
                if (flyRequest.seq != lastHandledFlySeq) {
                    lastHandledFlySeq = flyRequest.seq
                    wv.evaluateJavascript(
                        "if (window.setZeltonPin) window.setZeltonPin(${flyRequest.latitude}, ${flyRequest.longitude}, ${flyRequest.zoom});",
                        null
                    )
                } else {
                    wv.evaluateJavascript(
                        "if (window.setZeltonPin) window.setZeltonPin($latitude, $longitude, null);",
                        null
                    )
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        if (tileError) {
            Surface(
                shape = ZeltonTheme.shapes.small,
                color = colors.surfaceCard.copy(alpha = 0.92f),
                border = BorderStroke(ZeltonSpacing.borderWidth, colors.warning.copy(alpha = 0.6f)),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(ZeltonSpacing.sm)
            ) {
                Text(
                    text = "Map tiles unavailable · Tap Offline chip for built-in map",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.warning,
                    modifier = Modifier.padding(horizontal = ZeltonSpacing.sm, vertical = 4.dp)
                )
            }
        }

        // Bottom-left live coordinates + zoom pill
        Surface(
            shape = ZeltonTheme.shapes.small,
            color = colors.surfaceCard.copy(alpha = 0.92f),
            border = BorderStroke(ZeltonSpacing.borderWidth, colors.border),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(ZeltonSpacing.sm)
        ) {
            Text(
                text = "${String.format(Locale.US, "%.4f, %.4f", latitude, longitude)} · z$currentZoom",
                style = ZeltonMonoStyle,
                color = colors.textPrimary,
                modifier = Modifier.padding(horizontal = ZeltonSpacing.sm, vertical = 4.dp)
            )
        }

        // Bottom-right Google-Maps-style floating controls
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(ZeltonSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            MapFloatingButton(
                icon = Icons.Rounded.MyLocation,
                contentDescription = "Center on pin",
                tint = colors.primaryAccent,
                onClick = {
                    webViewRef?.evaluateJavascript("if (window.setZeltonPin) window.setZeltonPin($latitude, $longitude, 15);", null)
                    onCenterPin()
                }
            )
            MapFloatingButton(
                icon = Icons.Rounded.Add,
                contentDescription = "Zoom in",
                onClick = { webViewRef?.evaluateJavascript("if (window.zeltonZoomIn) window.zeltonZoomIn();", null) }
            )
            MapFloatingButton(
                icon = Icons.Rounded.Remove,
                contentDescription = "Zoom out",
                onClick = { webViewRef?.evaluateJavascript("if (window.zeltonZoomOut) window.zeltonZoomOut();", null) }
            )
        }
    }
}

@SuppressLint("MissingPermission")
private suspend fun acquireDeviceLocation(context: Context): Location? {
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
    val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    val hasCoarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
    if (!hasFine && !hasCoarse) return null

    val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
        .filter { runCatching { lm.isProviderEnabled(it) }.getOrDefault(false) }

    val active = withTimeoutOrNull(7_000L) {
        suspendCancellableCoroutine<Location?> { cont ->
            val provider = providers.firstOrNull() ?: LocationManager.GPS_PROVIDER
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val cs = CancellationSignal()
                cont.invokeOnCancellation { cs.cancel() }
                runCatching {
                    lm.getCurrentLocation(provider, cs, context.mainExecutor) { loc ->
                        if (cont.isActive) cont.resume(loc)
                    }
                }.onFailure {
                    if (cont.isActive) cont.resume(null)
                }
            } else {
                val listener = object : LocationListener {
                    override fun onLocationChanged(location: Location) {
                        lm.removeUpdates(this)
                        if (cont.isActive) cont.resume(location)
                    }
                }
                cont.invokeOnCancellation { lm.removeUpdates(listener) }
                runCatching {
                    lm.requestLocationUpdates(provider, 0L, 0f, listener, Looper.getMainLooper())
                }.onFailure {
                    if (cont.isActive) cont.resume(null)
                }
            }
        }
    }
    if (active != null) return active
    return providers.firstNotNullOfOrNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }
        ?: runCatching { lm.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER) }.getOrNull()
}

private fun queryNominatim(query: String): List<MapSearchHit> {
    return runCatching {
        val client = OkHttpClient.Builder()
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(6, TimeUnit.SECONDS)
            .build()
        val encoded = URLEncoder.encode(query, "UTF-8")
        val req = Request.Builder()
            .url("https://nominatim.openstreetmap.org/search?format=json&limit=5&q=$encoded")
            .header("User-Agent", "ZeltonAndroid/1.0")
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return emptyList()
            val body = resp.body?.string() ?: return emptyList()
            val arr = JSONArray(body)
            val hits = mutableListOf<MapSearchHit>()
            for (i in 0 until minOf(arr.length(), 5)) {
                val obj = arr.getJSONObject(i)
                val displayName = obj.optString("display_name", query)
                val title = displayName.substringBefore(',').trim().ifEmpty { displayName }
                hits.add(
                    MapSearchHit(
                        title = title,
                        subtitle = displayName,
                        latitude = obj.getDouble("lat"),
                        longitude = obj.getDouble("lon"),
                        isOffline = false
                    )
                )
            }
            hits
        }
    }.getOrElse { emptyList() }
}
