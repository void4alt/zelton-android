package com.zelton.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.SettingsBrightness
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.zelton.core.io.SafFileHelper
import com.zelton.designsystem.components.LocalStatusBadge
import com.zelton.designsystem.components.ZeltonBeeLogoMark
import com.zelton.designsystem.components.ZeltonCard
import com.zelton.designsystem.components.ZeltonCategoryChip
import com.zelton.designsystem.components.ZeltonConfirmDialog
import com.zelton.designsystem.components.ZeltonContentDialog
import com.zelton.designsystem.components.ZeltonOutlinedButton
import com.zelton.designsystem.components.ZeltonPrimaryButton
import com.zelton.designsystem.components.ZeltonSnackbarHost
import com.zelton.designsystem.components.ZeltonTextButton
import com.zelton.designsystem.dimensions.ZeltonSpacing
import com.zelton.designsystem.theme.ZeltonTheme
import com.zelton.domain.model.ThemeMode
import com.zelton.domain.registry.ToolRegistry
import com.zelton.domain.repository.PreferencesRepository
import com.zelton.domain.repository.UserPreferences
import com.zelton.domain.repository.WorkspaceRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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

    private val _cacheBytes = MutableStateFlow(0L)
    val cacheBytes: StateFlow<Long> = _cacheBytes.asStateFlow()

    val toolCount: Int get() = toolRegistry.count()

    fun refreshCacheBytes() {
        viewModelScope.launch {
            _cacheBytes.value = withContext(Dispatchers.IO) { safFileHelper.cacheUsageBytes() }
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferencesRepository.setThemeMode(mode) }
    }

    fun setOfflineOnlyMode(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setOfflineOnlyMode(enabled) }
    }

    fun setAutoCleanTempFiles(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setAutoCleanTempFiles(enabled) }
    }

    fun clearCache(onDone: () -> Unit) {
        viewModelScope.launch {
            _cacheBytes.value = withContext(Dispatchers.IO) {
                safFileHelper.clearAllCachedFiles()
                safFileHelper.cacheUsageBytes()
            }
            onDone()
        }
    }

    fun clearAllData(onDone: () -> Unit) {
        viewModelScope.launch {
            _cacheBytes.value = withContext(Dispatchers.IO) {
                safFileHelper.clearAllCachedFiles()
                workspaceRepository.clearAllWorkspaceData()
                safFileHelper.cacheUsageBytes()
            }
            onDone()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    appVersionName: String = "1.0.0",
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val colors = ZeltonTheme.colors
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val cacheBytes by viewModel.cacheBytes.collectAsStateWithLifecycle()
    var showLicenses by rememberSaveable { mutableStateOf(false) }
    var showResetConfirm by rememberSaveable { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        viewModel.refreshCacheBytes()
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshCacheBytes()
    }

    val switchColors = SwitchDefaults.colors(
        checkedThumbColor = colors.onPrimaryAccent,
        checkedTrackColor = colors.primaryAccent,
        checkedBorderColor = colors.primaryAccent,
        uncheckedThumbColor = colors.textMuted,
        uncheckedTrackColor = colors.surfaceElevated,
        uncheckedBorderColor = colors.border
    )

    Scaffold(
        snackbarHost = { ZeltonSnackbarHost(hostState = snackbarHostState) },
        containerColor = colors.backgroundPrimary
    ) { scaffoldPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(scaffoldPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = ZeltonSpacing.settingsWidthMax)
                    .fillMaxSize(),
                contentPadding = PaddingValues(ZeltonSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.md)
            ) {
                item {
                    Text(
                        text = "Settings",
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.textPrimary
                    )
                }

                item {
                    ZeltonCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Appearance",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary
                        )
                        Spacer(Modifier.height(ZeltonSpacing.xs))
                        Text(
                            text = "Choose Dark Obsidian, Light Ivory, or follow your system theme.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary
                        )
                        Spacer(Modifier.height(ZeltonSpacing.md))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm),
                            verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
                        ) {
                            ThemeMode.entries.forEach { mode ->
                                val icon = when (mode) {
                                    ThemeMode.DARK -> Icons.Outlined.DarkMode
                                    ThemeMode.LIGHT -> Icons.Outlined.LightMode
                                    ThemeMode.SYSTEM -> Icons.Outlined.SettingsBrightness
                                }
                                ZeltonCategoryChip(
                                    label = mode.label,
                                    selected = prefs.themeMode == mode,
                                    onClick = { viewModel.setThemeMode(mode) },
                                    leadingIcon = icon
                                )
                            }
                        }
                    }
                }

                item {
                    ZeltonCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Offline & Privacy",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary
                            )
                            LocalStatusBadge(requiresNetwork = false)
                        }
                        Spacer(Modifier.height(ZeltonSpacing.md))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .toggleable(
                                    value = prefs.offlineOnlyMode,
                                    role = Role.Switch,
                                    onValueChange = viewModel::setOfflineOnlyMode
                                )
                                .padding(vertical = ZeltonSpacing.xs),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Offline-only mode",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = "Blocks optional network calls (HTTP execution, FX sync)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textSecondary
                                )
                            }
                            Spacer(Modifier.width(ZeltonSpacing.md))
                            Switch(
                                checked = prefs.offlineOnlyMode,
                                onCheckedChange = null,
                                colors = switchColors
                            )
                        }
                        Spacer(Modifier.height(ZeltonSpacing.sm))
                        HorizontalDivider(
                            thickness = ZeltonSpacing.borderWidth,
                            color = colors.borderSubtle
                        )
                        Spacer(Modifier.height(ZeltonSpacing.sm))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .toggleable(
                                    value = prefs.autoCleanTempFiles,
                                    role = Role.Switch,
                                    onValueChange = viewModel::setAutoCleanTempFiles
                                )
                                .padding(vertical = ZeltonSpacing.xs),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Auto-clean temporary files",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = "Removes intermediate working copies after tool runs",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textSecondary
                                )
                            }
                            Spacer(Modifier.width(ZeltonSpacing.md))
                            Switch(
                                checked = prefs.autoCleanTempFiles,
                                onCheckedChange = null,
                                colors = switchColors
                            )
                        }
                        Spacer(Modifier.height(ZeltonSpacing.md))
                        Text(
                            text = "Zelton processes files on-device via Android Storage Access Framework, Media3, PdfBox-Android, and Kotlin. No analytics, accounts, or hidden uploads.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary
                        )
                    }
                }

                item {
                    ZeltonCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Storage management",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary
                        )
                        Spacer(Modifier.height(ZeltonSpacing.xs))
                        Text(
                            text = "Temporary cache & exports: ${SafFileHelper.formatBytes(cacheBytes)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary
                        )
                        Spacer(Modifier.height(ZeltonSpacing.md))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm),
                            verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
                        ) {
                            ZeltonOutlinedButton(
                                text = "Clear cache",
                                onClick = {
                                    viewModel.clearCache {
                                        scope.launch {
                                            snackbarHostState.currentSnackbarData?.dismiss()
                                            snackbarHostState.showSnackbar("Temporary cache cleared")
                                        }
                                    }
                                }
                            )
                            ZeltonPrimaryButton(
                                text = "Reset local data",
                                onClick = { showResetConfirm = true }
                            )
                        }
                    }
                }

                item {
                    ZeltonCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ZeltonBeeLogoMark(
                                size = 40.dp,
                                contentDescription = "Zelton"
                            )
                            Spacer(Modifier.width(ZeltonSpacing.md))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "About Zelton",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary
                                )
                                Spacer(Modifier.height(ZeltonSpacing.xs))
                                Text(
                                    text = "Version $appVersionName · ${viewModel.toolCount} registered utilities",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textSecondary
                                )
                            }
                        }
                        Spacer(Modifier.height(ZeltonSpacing.sm))
                        ZeltonTextButton(
                            text = "Open-source licenses",
                            onClick = { showLicenses = true }
                        )
                    }
                }
            }
        }
    }

    if (showResetConfirm) {
        ZeltonConfirmDialog(
            title = "Reset local data?",
            message = "This clears all cached exports, favorites, recent tools, recent files, and processing history.",
            confirmLabel = "Reset",
            dismissLabel = "Cancel",
            isDestructive = true,
            icon = Icons.Rounded.DeleteForever,
            onConfirm = {
                showResetConfirm = false
                viewModel.clearAllData {
                    scope.launch {
                        snackbarHostState.currentSnackbarData?.dismiss()
                        snackbarHostState.showSnackbar("Local workspace data reset")
                    }
                }
            },
            onDismiss = { showResetConfirm = false }
        )
    }

    if (showLicenses) {
        ZeltonContentDialog(
            title = "Open-Source Licenses",
            dismissLabel = "Close",
            onDismiss = { showLicenses = false }
        ) {
            Text(
                text = "Zelton uses:\n" +
                    "• Jetpack Compose, Material 3, Room, DataStore, Navigation, WorkManager, CameraX, Media3 (Apache 2.0)\n" +
                    "• Kotlin & Kotlinx Coroutines / Serialization (Apache 2.0)\n" +
                    "• Dagger Hilt (Apache 2.0)\n" +
                    "• PdfBox-Android (Apache 2.0)\n" +
                    "• ZXing Core (Apache 2.0)\n" +
                    "• Coil (Apache 2.0)\n" +
                    "• OkHttp (Apache 2.0)",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary
            )
        }
    }
}
