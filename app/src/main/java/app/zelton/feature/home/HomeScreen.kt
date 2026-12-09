package app.zelton.feature.home

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.zelton.designsystem.BeeMascot
import app.zelton.designsystem.BeeState
import app.zelton.designsystem.BrandMark
import app.zelton.designsystem.Caramel
import app.zelton.designsystem.DeepEspresso
import app.zelton.designsystem.GoldenAmber
import app.zelton.designsystem.HoneyBrush
import app.zelton.designsystem.HoneyGradientCard
import app.zelton.designsystem.HoneycombDecoration
import app.zelton.designsystem.PixelBadge
import app.zelton.designsystem.PixelDaisy
import app.zelton.designsystem.PixelFlower
import app.zelton.designsystem.PixelNumberStyle
import app.zelton.designsystem.PixelSparkle
import app.zelton.designsystem.PollenField
import app.zelton.designsystem.PixelSearchBar
import app.zelton.designsystem.SectionHeader
import app.zelton.designsystem.SilkscreenFamily
import app.zelton.designsystem.ToolCard
import app.zelton.designsystem.ZCard
import app.zelton.designsystem.ZeltonGreen
import app.zelton.designsystem.iconForCategory
import app.zelton.domain.ToolCategory
import app.zelton.domain.ToolRegistry
import app.zelton.core.share.ShareInbox
import app.zelton.domain.ToolSpec
import app.zelton.feature.tool.ToolViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlin.math.roundToInt

@Composable
fun HomeScreen(
    onOpenTool: (String) -> Unit,
    onExplore: (String, String) -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val toolViewModel: ToolViewModel = hiltViewModel()
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var importSuggestions by remember { mutableStateOf<List<ToolSpec>?>(null) }
    var beeState by remember { mutableStateOf(BeeState.WELCOME) }
    var beeGlide by remember { mutableFloatStateOf(0f) }
    val listState = rememberLazyListState()
    val glide by animateFloatAsState(
        targetValue = beeGlide,
        animationSpec = tween(durationMillis = 600, easing = LinearOutSlowInEasing),
        label = "bee-glide"
    )

    val shared by ShareInbox.incoming.collectAsStateWithLifecycle()
    LaunchedEffect(shared) {
        val incoming = shared ?: return@LaunchedEffect
        val mime = if (incoming.mime == "*/*" || incoming.mime == "application/octet-stream") {
            context.contentResolver.getType(incoming.uri) ?: incoming.mime
        } else {
            incoming.mime
        }
        importSuggestions = suggestTools(mime)
        ShareInbox.consume()
    }

    LaunchedEffect(Unit) {
        delay(1700)
        if (beeState == BeeState.WELCOME && !listState.isScrollInProgress) {
            beeState = BeeState.IDLE
        }
    }

    LaunchedEffect(listState) {
        var lastPosition = 0
        snapshotFlow {
            listState.isScrollInProgress to
                (listState.firstVisibleItemIndex * 100_000 + listState.firstVisibleItemScrollOffset)
        }.collectLatest { (scrolling, position) ->
            if (beeState == BeeState.WELCOME) {
                lastPosition = position
                return@collectLatest
            }
            if (scrolling) {
                beeState = BeeState.FLYING
                val delta = position - lastPosition
                if (delta != 0) {
                    beeGlide = (beeGlide + delta * 0.04f).coerceIn(-16f, 16f)
                }
            } else {
                delay(650)
                beeState = BeeState.IDLE
                beeGlide = 0f
            }
            lastPosition = position
        }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val mime = context.contentResolver.getType(uri) ?: "*/*"
            importSuggestions = suggestTools(mime)
        }
    }

    LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BrandMark(46.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "ZELTON",
                        style = TextStyle(fontFamily = SilkscreenFamily, fontSize = 22.sp, letterSpacing = 1.sp),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        "PIXEL HONEY STUDIO",
                        style = MaterialTheme.typography.labelSmall,
                        color = Caramel
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        state.totalTools.toString(),
                        style = PixelNumberStyle,
                        color = GoldenAmber
                    )
                    Text(
                        "TOOLS",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            HoneyGradientCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) {
                Box(Modifier.fillMaxWidth().height(228.dp)) {
                    HoneycombDecoration(
                        modifier = Modifier.fillMaxSize(),
                        color = DeepEspresso,
                        alpha = 0.10f,
                        cell = 26.dp
                    )
                    PollenField(
                        modifier = Modifier.fillMaxSize(),
                        count = 22,
                        seed = 7,
                        tint = DeepEspresso,
                        alpha = 0.10f
                    )
                    BeeMascot(
                        state = beeState,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(end = 12.dp, top = 8.dp)
                            .offset {
                                IntOffset(
                                    x = (glide * density).roundToInt(),
                                    y = (-glide / 3f * density).roundToInt()
                                )
                            }
                            .size(124.dp)
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(start = 18.dp, end = 96.dp)
                    ) {
                        Text(
                            greetingForNow() + "  ·  THE HIVE IS OPEN",
                            style = MaterialTheme.typography.labelSmall,
                            color = DeepEspresso.copy(alpha = 0.62f),
                            letterSpacing = 1.sp
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "POCKET-SIZED TOOLS,\nFRESH FROM THE HIVE.",
                            style = TextStyle(
                                fontFamily = SilkscreenFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                lineHeight = 25.sp
                            ),
                            color = DeepEspresso
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            ToolRegistry.count.toString() + " local utilities for images, PDFs, code, data and everyday maths.",
                            style = MaterialTheme.typography.bodySmall,
                            color = DeepEspresso.copy(alpha = 0.78f)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 14.dp, bottom = 10.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            PixelDaisy(Modifier.size(16.dp), alpha = 0.85f)
                            PixelFlower(Modifier.size(20.dp), alpha = 0.9f)
                            PixelSparkle(Modifier.size(10.dp), alpha = 0.7f)
                        }
                    }
                }
            }
        }

        item {
            PixelSearchBar(
                value = query,
                onValueChange = { query = it },
                placeholder = "Search tools, formats and tasks",
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                trailing = {
                    Box(
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(DeepEspresso)
                            .clickable { onExplore(query, "") }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text("GO", style = MaterialTheme.typography.labelLarge, color = GoldenAmber)
                    }
                }
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ZCard(onClick = { picker.launch(arrayOf("*/*")) }, modifier = Modifier.weight(1f)) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(HoneyBrush),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = DeepEspresso, modifier = Modifier.size(19.dp))
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("Import a file", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Match tools to any file",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                ZCard(onClick = { onOpenTool("calculator") }, modifier = Modifier.width(118.dp)) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(HoneyBrush),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Calculate, contentDescription = null, tint = DeepEspresso, modifier = Modifier.size(19.dp))
                        }
                        Spacer(Modifier.width(8.dp))
                        Text("Calc", style = MaterialTheme.typography.titleSmall)
                    }
                }
            }
            Row(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(RoundedCornerShape(50))
                        .background(ZeltonGreen)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    "Local-first processing - no account - no upload",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (state.recents.isNotEmpty()) {
            item { SectionHeader("Recently used") }
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(state.recents, key = { it.spec.id }) { recent ->
                        MiniToolCard(recent.spec) { onOpenTool(recent.spec.id) }
                    }
                }
            }
        }

        if (state.favorites.isNotEmpty()) {
            item { SectionHeader("Favorites", actionLabel = "Explore", onAction = { onExplore("", "FAVORITES") }) }
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(state.favorites, key = { it.id }) { spec ->
                        MiniToolCard(spec) { onOpenTool(spec.id) }
                    }
                }
            }
        }

        item { SectionHeader("Popular tools", actionLabel = "Explore all", onAction = { onExplore("", "") }) }
        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                state.popular.take(6).chunked(2).forEach { pair ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(bottom = 12.dp)
                    ) {
                        pair.forEach { spec ->
                            Box(Modifier.weight(1f)) {
                                ToolCard(
                                    spec = spec,
                                    isFavorite = state.favorites.any { it.id == spec.id },
                                    onClick = { onOpenTool(spec.id) },
                                    onToggleFavorite = {
                                        toolViewModel.toggleFavorite(spec.id, state.favorites.none { it.id == spec.id })
                                    }
                                )
                            }
                        }
                        if (pair.size == 1) Box(Modifier.weight(1f))
                    }
                }
            }
        }

        item { SectionHeader("Browse categories") }
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(ToolCategory.entries) { category ->
                    ZCard(onClick = { onExplore("", category.name) }, modifier = Modifier.width(152.dp)) {
                        Column(Modifier.padding(14.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(HoneyBrush),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    iconForCategory(category),
                                    contentDescription = null,
                                    tint = DeepEspresso,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(category.displayName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                ToolRegistry.byCategory(category).size.toString() + " tools",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        item {
            HoneyGradientCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BeeMascot(state = BeeState.SUCCESS, modifier = Modifier.size(64.dp))
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            "EVERYTHING STAYS LOCAL",
                            style = MaterialTheme.typography.titleSmall,
                            color = DeepEspresso
                        )
                        Text(
                            "Your files are processed on-device. No accounts, no tracking, no uploads.",
                            style = MaterialTheme.typography.bodySmall,
                            color = DeepEspresso.copy(alpha = 0.78f)
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }

    importSuggestions?.let { suggestions ->
        AlertDialog(
            onDismissRequest = { importSuggestions = null },
            title = { Text("Tools for this file", style = MaterialTheme.typography.headlineSmall) },
            text = {
                Column {
                    if (suggestions.isEmpty()) {
                        Text("No matching local tools for this file type yet.")
                    }
                    suggestions.forEach { spec ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    importSuggestions = null
                                    onOpenTool(spec.id)
                                }
                                .padding(vertical = 10.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(HoneyBrush),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    iconForCategory(spec.category),
                                    contentDescription = null,
                                    tint = DeepEspresso,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Text(spec.title, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    importSuggestions = null
                    onExplore("", "")
                }) { Text("Browse all tools") }
            }
        )
    }
}

private fun greetingForNow(): String {
    return when (java.time.LocalTime.now().hour) {
        in 5..11 -> "GOOD MORNING"
        in 12..16 -> "GOOD AFTERNOON"
        in 17..21 -> "GOOD EVENING"
        else -> "UP LATE WITH THE HIVE"
    }
}

private fun suggestTools(mime: String): List<ToolSpec> {
    val ids = when {
        mime.startsWith("image/") -> listOf("image-compress", "image-convert", "image-to-pdf", "image-metadata", "image-bg-remove")
        mime == "application/pdf" -> listOf("pdf-merge", "pdf-to-images", "pdf-extract-text", "pdf-compress", "pdf-metadata")
        mime.startsWith("audio/") -> listOf("audio-trim", "audio-convert", "audio-metadata", "audio-waveform", "audio-speed")
        mime.startsWith("video/") -> listOf("video-trim", "video-compress", "video-thumbnail", "video-gif", "video-metadata")
        mime.contains("csv") -> listOf("csv-to-json", "csv-viewer", "sql-insert", "csv-clean", "csv-split")
        mime.contains("json") -> listOf("json-format", "json-tree", "json-to-csv", "data-validate", "json-minify")
        mime.startsWith("text/") -> listOf("text-word-count", "text-case", "text-find-replace", "text-diff", "hash-generate")
        else -> emptyList()
    }
    return ids.mapNotNull { ToolRegistry.byId[it] }
}

@Composable
private fun MiniToolCard(spec: ToolSpec, onClick: () -> Unit) {
    ZCard(onClick = onClick, modifier = Modifier.width(160.dp)) {
        Column(Modifier.padding(14.dp)) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(HoneyBrush),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    iconForCategory(spec.category),
                    contentDescription = null,
                    tint = DeepEspresso,
                    modifier = Modifier.size(17.dp)
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(spec.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                spec.category.displayName.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = Caramel
            )
        }
    }
}
