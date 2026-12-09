package app.zelton.feature.library

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.zelton.designsystem.BeeMascot
import app.zelton.designsystem.BeeState
import app.zelton.designsystem.Caramel
import app.zelton.designsystem.DeepEspresso
import app.zelton.designsystem.EmptyState
import app.zelton.designsystem.GoldenAmber
import app.zelton.designsystem.HoneyBrush
import app.zelton.designsystem.SectionHeader
import app.zelton.designsystem.ZCard
import app.zelton.designsystem.ZeltonGreen
import app.zelton.designsystem.ZeltonRed
import app.zelton.designsystem.formatRelativeTime
import app.zelton.designsystem.formatSize
import app.zelton.designsystem.iconForCategory
import app.zelton.domain.ToolRegistry
import java.io.File

@Composable
fun LibraryScreen(
    onOpenTool: (String) -> Unit,
    viewModel: LibraryViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var confirmClear by remember { mutableStateOf(false) }

    fun share(path: String, mime: String, name: String) {
        try {
            val file = File(path)
            if (!file.exists()) return
            val uri = FileProvider.getUriForFile(context, context.packageName + ".files", file)
            val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                type = mime
                putExtra(android.content.Intent.EXTRA_STREAM, uri)
                putExtra(android.content.Intent.EXTRA_TITLE, name)
                addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(android.content.Intent.createChooser(intent, "Share " + name))
        } catch (_: Exception) {
        }
    }

    val empty = state.favorites.isEmpty() && state.recents.isEmpty() &&
        state.exports.isEmpty() && state.history.isEmpty()

    LazyColumn(Modifier.fillMaxSize()) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("LIBRARY", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "Favorites, recents and local processing history",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                BeeMascot(
                    state = if (empty) BeeState.EMPTY else BeeState.IDLE,
                    modifier = Modifier.size(58.dp)
                )
            }
        }

        item { SectionHeader("Favorites") }
        if (state.favorites.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Rounded.Star,
                    title = "No favorites yet",
                    message = "Open any tool and tap the star to pin it here."
                )
            }
        } else {
            item {
                Column(Modifier.padding(horizontal = 20.dp)) {
                    state.favorites.forEach { spec ->
                        LibraryRow(
                            title = spec.title,
                            subtitle = spec.category.displayName,
                            toolPointer = { Icon(iconForCategory(spec.category), contentDescription = null, tint = DeepEspresso, modifier = Modifier.size(18.dp)) },
                            trailing = null,
                            onClick = { onOpenTool(spec.id) }
                        )
                    }
                }
            }
        }

        item { SectionHeader("Recently used") }
        if (state.recents.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Rounded.History,
                    title = "Nothing on the bench yet",
                    message = "Tools you run will show up here, newest first."
                )
            }
        } else {
            item {
                Column(Modifier.padding(horizontal = 20.dp)) {
                    state.recents.take(12).forEach { recent ->
                        LibraryRow(
                            title = recent.spec.title,
                            subtitle = reformat(recent.lastUsedAt) + "  ·  " + recent.useCount + " run(s)",
                            toolPointer = { Icon(iconForCategory(recent.spec.category), contentDescription = null, tint = DeepEspresso, modifier = Modifier.size(18.dp)) },
                            trailing = null,
                            onClick = { onOpenTool(recent.spec.id) }
                        )
                    }
                }
            }
        }

        item { SectionHeader("Recent files") }
        if (state.exports.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Rounded.FolderZip,
                    title = "No exported files",
                    message = "Outputs you save or share are listed here while the cache holds them."
                )
            }
        } else {
            item {
                Column(Modifier.padding(horizontal = 20.dp)) {
                    state.exports.take(20).forEach { export ->
                        LibraryRow(
                            title = export.name,
                            subtitle = formatSize(export.sizeBytes) + "  ·  " + reformat(export.createdAt),
                            toolPointer = { Icon(Icons.Rounded.FolderZip, contentDescription = null, tint = DeepEspresso, modifier = Modifier.size(18.dp)) },
                            trailing = {
                                IconButton(onClick = { share(export.localPath, export.mime, export.name) }) {
                                    Icon(Icons.Rounded.Share, contentDescription = "Share", tint = Caramel, modifier = Modifier.size(18.dp))
                                }
                            },
                            onClick = {
                                ToolRegistry.byId[export.toolId]?.let { onOpenTool(it.id) }
                            }
                        )
                    }
                }
            }
        }

        item {
            SectionHeader(
                "History",
                actionLabel = "Clear",
                onAction = { confirmClear = true }
            )
        }
        if (state.history.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Rounded.History,
                    title = "No history",
                    message = "Local history records which tool ran and whether it succeeded."
                )
            }
        } else {
            items(state.history.take(60), key = { it.id }) { entry ->
                ZCard(
                    onClick = { ToolRegistry.byId[entry.toolId]?.let { onOpenTool(it.id) } },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 5.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(HoneyBrush),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                if (entry.ok) Icons.Rounded.CheckCircle else Icons.Rounded.Error,
                                contentDescription = null,
                                tint = if (entry.ok) ZeltonGreen else ZeltonRed,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(entry.title, style = MaterialTheme.typography.titleSmall)
                            Text(
                                entry.summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            reformat(entry.createdAt),
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldenAmber
                        )
                    }
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Clear history?") },
            text = { Text("This removes local usage history and export records. Saved files on your device are not touched.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.clearHistory()
                    confirmClear = false
                }) { Text("Clear", color = ZeltonRed) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun LibraryRow(
    title: String,
    subtitle: String,
    toolPointer: @Composable () -> Unit,
    trailing: (@Composable () -> Unit)?,
    onClick: () -> Unit
) {
    ZCard(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(HoneyBrush),
                contentAlignment = Alignment.Center
            ) { toolPointer() }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = Caramel,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            trailing?.invoke()
        }
    }
}

private fun reformat(timestamp: Long): String = formatRelativeTime(timestamp)
