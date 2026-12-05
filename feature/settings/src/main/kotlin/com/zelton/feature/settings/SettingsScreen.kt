package com.zelton.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.zelton.core.io.SafFileHelper
import com.zelton.designsystem.components.ZeltonSurfaceCard
import com.zelton.domain.model.ThemeMode
import com.zelton.domain.registry.ToolRegistry
import com.zelton.domain.repository.PreferencesRepository
import com.zelton.domain.repository.UserPreferences
import com.zelton.domain.repository.WorkspaceRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val preferencesRepository: PreferencesRepository,
    private val workspaceRepository: WorkspaceRepository,
    private val safFileHelper: SafFileHelper,
    private val toolRegistry: ToolRegistry
) : ViewModel() {

    val preferences: StateFlow<UserPreferences> = preferencesRepository.preferences.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = UserPreferences()
    )

    val toolCount: Int get() = toolRegistry.count()

    fun cacheBytes(): Long = safFileHelper.cacheUsageBytes()

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferencesRepository.setThemeMode(mode) }
    }

    fun setOfflineOnlyMode(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setOfflineOnlyMode(enabled) }
    }

    fun setAutoCleanTempFiles(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setAutoCleanTempFiles(enabled) }
    }

    fun clearCache(onDone: (Long) -> Unit) {
        viewModelScope.launch {
            safFileHelper.clearAllCachedFiles()
            onDone(safFileHelper.cacheUsageBytes())
        }
    }

    fun clearAllData(onDone: (Long) -> Unit) {
        viewModelScope.launch {
            safFileHelper.clearAllCachedFiles()
            workspaceRepository.clearAllWorkspaceData()
            onDone(safFileHelper.cacheUsageBytes())
        }
    }
}

@Composable
fun SettingsScreen(
    appVersionName: String = "1.0.0",
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    var cacheBytes by remember { mutableLongStateOf(viewModel.cacheBytes()) }
    var showLicenses by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(text = "Settings", style = MaterialTheme.typography.headlineMedium)
        }

        item {
            ZeltonSurfaceCard {
                Text("Appearance", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = prefs.themeMode == mode,
                            onClick = { viewModel.setThemeMode(mode) },
                            label = { Text(mode.label) }
                        )
                    }
                }
            }
        }

        item {
            ZeltonSurfaceCard {
                Text("Offline & Privacy", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Offline-only mode", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            "Blocks optional network calls (HTTP execution, FX sync)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = prefs.offlineOnlyMode,
                        onCheckedChange = viewModel::setOfflineOnlyMode
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Auto-clean temporary files", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            "Removes intermediate working copies after tool runs",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = prefs.autoCleanTempFiles,
                        onCheckedChange = viewModel::setAutoCleanTempFiles
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    "Zelton processes files on-device via Android Storage Access Framework, Media3, PdfBox-Android, and Kotlin. No analytics, accounts, or hidden uploads.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            ZeltonSurfaceCard {
                Text("Storage management", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Temporary cache & exports: ${SafFileHelper.formatBytes(cacheBytes)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = { viewModel.clearCache { cacheBytes = it } }) {
                        Text("Clear cache")
                    }
                    Button(onClick = { viewModel.clearAllData { cacheBytes = it } }) {
                        Text("Reset local data")
                    }
                }
            }
        }

        item {
            ZeltonSurfaceCard {
                Text("About Zelton", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Version $appVersionName · ${viewModel.toolCount} registered utilities",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = { showLicenses = true }) {
                    Text("Open-source licenses")
                }
            }
        }
    }

    if (showLicenses) {
        AlertDialog(
            onDismissRequest = { showLicenses = false },
            title = { Text("Open-Source Licenses") },
            text = {
                Text(
                    "Zelton uses:\n" +
                        "• Jetpack Compose, Material 3, Room, DataStore, Navigation, WorkManager, CameraX, Media3 (Apache 2.0)\n" +
                        "• Kotlin & Kotlinx Coroutines / Serialization (Apache 2.0)\n" +
                        "• Dagger Hilt (Apache 2.0)\n" +
                        "• PdfBox-Android (Apache 2.0)\n" +
                        "• ZXing Core (Apache 2.0)\n" +
                        "• Coil (Apache 2.0)\n" +
                        "• OkHttp (Apache 2.0)"
                )
            },
            confirmButton = {
                TextButton(onClick = { showLicenses = false }) { Text("Close") }
            }
        )
    }
}
