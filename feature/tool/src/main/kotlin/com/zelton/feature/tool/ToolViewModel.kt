package com.zelton.feature.tool

import android.content.ClipData
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zelton.core.coroutines.DispatcherProvider
import com.zelton.core.io.SafFileHelper
import com.zelton.core.io.UriFileMetadata
import com.zelton.domain.model.GeneratedFile
import com.zelton.domain.model.RecentFileRecord
import com.zelton.domain.model.ToolDefinition
import com.zelton.domain.model.ToolExecutionRequest
import com.zelton.domain.model.ToolExecutionResult
import com.zelton.domain.model.ToolInputType
import com.zelton.domain.model.ToolOption
import com.zelton.domain.registry.ToolRegistry
import com.zelton.domain.repository.PreferencesRepository
import com.zelton.domain.repository.WorkspaceRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject

data class ToolScreenState(
    val definition: ToolDefinition? = null,
    val isFavorite: Boolean = false,
    val offlineOnlyMode: Boolean = false,
    val relatedTools: List<ToolDefinition> = emptyList(),
    val textInput: String = "",
    val selectedFiles: List<UriFileMetadata> = emptyList(),
    val options: Map<String, String> = emptyMap(),
    val isRunning: Boolean = false,
    val progress: Float = 0f,
    val progressMessage: String = "",
    val result: ToolExecutionResult? = null,
    val statusMessage: String? = null
)

@HiltViewModel
class ToolViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val registry: ToolRegistry,
    private val workspaceRepository: WorkspaceRepository,
    private val preferencesRepository: PreferencesRepository,
    private val safFileHelper: SafFileHelper,
    private val dispatchers: DispatcherProvider,
    @ApplicationContext private val appContext: Context
) : ViewModel() {

    private val toolId: String = checkNotNull(savedStateHandle["toolId"])
    private val initialUri: String? = savedStateHandle["initialUri"]

    private val _uiState = MutableStateFlow(ToolScreenState())
    val uiState: StateFlow<ToolScreenState> = _uiState.asStateFlow()

    private var liveJob: Job? = null
    private var runJob: Job? = null
    private var pendingExportText: ToolExecutionResult.TextOutput? = null
    private var pendingExportFile: GeneratedFile? = null
    private var pendingBatchFiles: List<GeneratedFile> = emptyList()
    private var pendingBatchFolderName: String = "zelton_extracted"

    init {
        val def = registry.getDescriptor(toolId)
        val defaults = def?.options?.associate { opt ->
            opt.key to when (opt) {
                is ToolOption.SelectOption -> opt.defaultValue
                is ToolOption.ToggleOption -> opt.defaultValue.toString()
                is ToolOption.SliderOption -> opt.defaultValue.toString()
                is ToolOption.TextOption -> opt.defaultValue
            }
        }.orEmpty()

        _uiState.update {
            it.copy(
                definition = def,
                relatedTools = registry.getRelatedTools(toolId),
                options = defaults
            )
        }

        viewModelScope.launch {
            workspaceRepository.observeFavoriteIds().collect { favs ->
                _uiState.update { it.copy(isFavorite = toolId in favs) }
            }
        }
        viewModelScope.launch {
            preferencesRepository.preferences.collect { prefs ->
                _uiState.update { it.copy(offlineOnlyMode = prefs.offlineOnlyMode) }
            }
        }
        if (!initialUri.isNullOrBlank()) {
            if (def?.inputType == ToolInputType.TEXT) {
                loadTextFromUri(initialUri)
            } else {
                addInputUris(listOf(initialUri))
            }
        }
    }

    fun toggleFavorite() {
        viewModelScope.launch { workspaceRepository.toggleFavorite(toolId) }
    }

    fun onTextInputChanged(text: String) {
        _uiState.update { it.copy(textInput = text, statusMessage = null) }
        scheduleLivePreviewIfSupported()
    }

    fun loadSample() {
        val sample = _uiState.value.definition?.sampleInput ?: return
        onTextInputChanged(sample)
        runNow()
    }

    fun loadTextFromUri(uriString: String) {
        viewModelScope.launch {
            runCatching {
                withContext(dispatchers.io) {
                    val meta = safFileHelper.inspectUri(uriString)
                    val content = safFileHelper.readText(uriString)
                    workspaceRepository.recordRecentFile(
                        RecentFileRecord(
                            uri = uriString,
                            displayName = meta.displayName,
                            mimeType = meta.mimeType,
                            sizeBytes = meta.sizeBytes,
                            lastOpenedMillis = System.currentTimeMillis()
                        )
                    )
                    content
                }
            }.onSuccess { content ->
                onTextInputChanged(content)
            }.onFailure { err ->
                _uiState.update {
                    it.copy(result = ToolExecutionResult.Error(err.message ?: "Unable to read file"))
                }
            }
        }
    }

    fun addInputUris(uris: List<String>, replaceExisting: Boolean = false) {
        viewModelScope.launch {
            val metas = withContext(dispatchers.io) {
                uris.mapNotNull { uri ->
                    runCatching {
                        safFileHelper.inspectUri(uri).also { meta ->
                            workspaceRepository.recordRecentFile(
                                RecentFileRecord(
                                    uri = uri,
                                    displayName = meta.displayName,
                                    mimeType = meta.mimeType,
                                    sizeBytes = meta.sizeBytes,
                                    lastOpenedMillis = System.currentTimeMillis()
                                )
                            )
                        }
                    }.getOrNull()
                }
            }
            _uiState.update { current ->
                if (metas.isEmpty() && uris.isNotEmpty()) {
                    current.copy(
                        result = ToolExecutionResult.Error(
                            "Unable to open selected file. Permission may have expired — pick the file again."
                        )
                    )
                } else {
                    val updated = if (replaceExisting) metas else current.selectedFiles + metas
                    current.copy(selectedFiles = updated, statusMessage = null)
                }
            }
        }
    }

    fun removeInputFile(index: Int) {
        _uiState.update { state ->
            val list = state.selectedFiles.toMutableList()
            if (index in list.indices) list.removeAt(index)
            state.copy(selectedFiles = list)
        }
    }

    fun moveInputFile(fromIndex: Int, toIndex: Int) {
        _uiState.update { state ->
            val list = state.selectedFiles.toMutableList()
            if (fromIndex in list.indices && toIndex in list.indices) {
                val item = list.removeAt(fromIndex)
                list.add(toIndex, item)
            }
            state.copy(selectedFiles = list)
        }
    }

    fun onOptionChanged(key: String, value: String) {
        _uiState.update { state ->
            state.copy(options = state.options + (key to value), statusMessage = null)
        }
        scheduleLivePreviewIfSupported()
    }

    private fun scheduleLivePreviewIfSupported() {
        val state = _uiState.value
        val def = state.definition ?: return
        if (!def.supportsLivePreview || def.specialUiKey != null) return
        val prevLive = liveJob
        val prevRun = runJob
        liveJob = viewModelScope.launch {
            withContext(NonCancellable) {
                prevLive?.cancelAndJoin()
                prevRun?.cancelAndJoin()
            }
            delay(250)
            executeInternal(recordHistory = false)
        }
    }

    fun runNow() {
        val prevLive = liveJob
        val prevRun = runJob
        runJob = viewModelScope.launch {
            withContext(NonCancellable) {
                prevLive?.cancelAndJoin()
                prevRun?.cancelAndJoin()
            }
            executeInternal(recordHistory = true)
        }
    }

    private suspend fun executeInternal(recordHistory: Boolean) {
        val state = _uiState.value
        val def = state.definition ?: return
        val tool = registry.getTool(def.id)
        if (tool == null) {
            _uiState.update {
                it.copy(result = ToolExecutionResult.Error("Tool processor unavailable for ${def.name}"))
            }
            return
        }

        if (def.requiresNetwork && state.offlineOnlyMode && state.options["sendLive"] == "true") {
            _uiState.update {
                it.copy(
                    result = ToolExecutionResult.Error(
                        "Offline-only mode is enabled in Settings. Disable it to send live network requests."
                    )
                )
            }
            return
        }

        _uiState.update {
            it.copy(isRunning = true, progress = 0f, progressMessage = "Processing…")
        }

        val request = ToolExecutionRequest(
            textInput = state.textInput,
            inputUris = state.selectedFiles.map { it.uriString },
            options = state.options
        )

        val executionResult = try {
            withContext(dispatchers.default) {
                tool.execute(request) { p, msg ->
                    _uiState.update { it.copy(progress = p, progressMessage = msg) }
                }
            }
        } catch (ce: CancellationException) {
            _uiState.update { it.copy(isRunning = false, progress = 0f, progressMessage = "") }
            throw ce
        } catch (t: Throwable) {
            ToolExecutionResult.Error(t.message ?: "Unexpected processing failure")
        } finally {
            withContext(NonCancellable) {
                runCatching {
                    val autoClean = preferencesRepository.preferences.first().autoCleanTempFiles
                    if (autoClean) {
                        withContext(dispatchers.io) { safFileHelper.clearWorkTempFiles() }
                    }
                }
            }
        }

        _uiState.update {
            it.copy(
                isRunning = false,
                progress = 1f,
                progressMessage = "",
                result = executionResult
            )
        }

        if (recordHistory && executionResult !is ToolExecutionResult.Error) {
            val summary = when (executionResult) {
                is ToolExecutionResult.TextOutput ->
                    executionResult.stats.firstOrNull()?.let { "${it.label}: ${it.value}" }
                        ?: "Generated ${executionResult.text.length} chars"
                is ToolExecutionResult.FileOutput ->
                    executionResult.files.firstOrNull()?.let {
                        "${executionResult.files.size} file(s) · ${SafFileHelper.formatBytes(it.sizeBytes)}"
                    } ?: executionResult.message
                is ToolExecutionResult.Error -> ""
            }
            workspaceRepository.recordToolUsed(def.id, def.name, summary)
        }
    }

    fun prepareTextExport(output: ToolExecutionResult.TextOutput) {
        pendingExportText = output
        pendingExportFile = null
    }

    fun prepareFileExport(file: GeneratedFile) {
        pendingExportFile = file
        pendingExportText = null
    }

    fun prepareBatchFolderExport(files: List<GeneratedFile>, folderName: String) {
        pendingBatchFiles = files
        pendingBatchFolderName = folderName.ifBlank { "zelton_extracted" }
        pendingExportText = null
        pendingExportFile = null
    }

    fun prepareZipDownload(
        files: List<GeneratedFile>,
        zipName: String,
        onZipReadyForSave: (GeneratedFile) -> Unit
    ) {
        if (files.isEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(statusMessage = "Packing ${files.size} file(s) into ZIP…") }
            runCatching {
                withContext(dispatchers.io) {
                    safFileHelper.createZipArchiveFromGeneratedFiles(files, zipName)
                }
            }.onSuccess { zipFile ->
                prepareFileExport(zipFile)
                onZipReadyForSave(zipFile)
            }.onFailure { err ->
                _uiState.update { it.copy(statusMessage = "ZIP creation failed: ${err.message}") }
            }
        }
    }

    fun completePendingExport(targetUriString: String?) {
        val textOut = pendingExportText
        val fileOut = pendingExportFile
        pendingExportText = null
        pendingExportFile = null
        if (targetUriString.isNullOrBlank()) return
        if (textOut != null) exportTextToUri(textOut.text, targetUriString)
        if (fileOut != null) exportFileToUri(fileOut, targetUriString)
    }

    fun completePendingBatchFolderExport(parentTreeUriString: String?) {
        val files = pendingBatchFiles
        val folderName = pendingBatchFolderName
        pendingBatchFiles = emptyList()
        if (parentTreeUriString.isNullOrBlank() || files.isEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(statusMessage = "Saving ${files.size} file(s) to \"$folderName\"...") }
            runCatching {
                withContext(dispatchers.io) {
                    safFileHelper.saveFilesToNewFolder(parentTreeUriString, folderName, files)
                }
            }.onSuccess { res ->
                _uiState.update {
                    it.copy(statusMessage = "Saved ${res.savedCount} file(s) to \"${res.folderName}\"")
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(statusMessage = "Folder save failed: ${err.message}")
                }
            }
        }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    fun showStatusMessage(message: String) {
        _uiState.update { it.copy(statusMessage = message) }
    }

    fun exportTextToUri(text: String, targetUriString: String) {
        viewModelScope.launch {
            runCatching {
                withContext(dispatchers.io) {
                    safFileHelper.writeTextToSafUri(text, targetUriString)
                }
            }.onSuccess {
                _uiState.update { it.copy(statusMessage = "Exported successfully") }
            }.onFailure { err ->
                _uiState.update { it.copy(statusMessage = "Export failed: ${err.message}") }
            }
        }
    }

    fun exportFileToUri(file: GeneratedFile, targetUriString: String) {
        viewModelScope.launch {
            runCatching {
                val target = File(file.filePath)
                require(target.exists() && target.isFile) { "Output file is no longer available" }
                withContext(dispatchers.io) {
                    safFileHelper.writeToSafUri(target, targetUriString)
                }
            }.onSuccess {
                _uiState.update { it.copy(statusMessage = "Saved ${file.displayName}") }
            }.onFailure { err ->
                _uiState.update { it.copy(statusMessage = "Save failed: ${err.message}") }
            }
        }
    }

    fun shareTextOutput(
        output: ToolExecutionResult.TextOutput,
        toolId: String,
        onIntentReady: (Intent) -> Unit
    ) {
        viewModelScope.launch {
            if (output.text.length <= 64_000) {
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, output.text)
                }
                onIntentReady(intent)
                return@launch
            }
            runCatching {
                withContext(dispatchers.io) {
                    val file = safFileHelper.createOutputFile("zelton_${toolId}.${output.extension}")
                    file.writeText(output.text, Charsets.UTF_8)
                    val uri = FileProvider.getUriForFile(
                        appContext,
                        "${appContext.packageName}.fileprovider",
                        file
                    )
                    Intent(Intent.ACTION_SEND).apply {
                        type = output.mimeType.ifBlank { "text/plain" }
                        putExtra(Intent.EXTRA_STREAM, uri)
                        clipData = ClipData.newUri(appContext.contentResolver, file.name, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                }
            }.onSuccess { intent ->
                onIntentReady(intent)
            }.onFailure { err ->
                _uiState.update { it.copy(statusMessage = err.message ?: "Unable to share output") }
            }
        }
    }

    fun buildShareFileIntent(file: GeneratedFile): Intent? {
        return runCatching {
            val target = File(file.filePath)
            require(target.exists() && target.isFile)
            val uri = FileProvider.getUriForFile(
                appContext,
                "${appContext.packageName}.fileprovider",
                target
            )
            Intent(Intent.ACTION_SEND).apply {
                type = file.mimeType.ifBlank { "*/*" }
                putExtra(Intent.EXTRA_STREAM, uri)
                clipData = ClipData.newUri(appContext.contentResolver, file.displayName, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }.getOrNull()
    }

    fun reset() {
        liveJob?.cancel()
        runJob?.cancel()
        pendingExportText = null
        pendingExportFile = null
        pendingBatchFiles = emptyList()
        pendingBatchFolderName = "zelton_extracted"
        val defaults = _uiState.value.definition?.options?.associate { opt ->
            opt.key to when (opt) {
                is ToolOption.SelectOption -> opt.defaultValue
                is ToolOption.ToggleOption -> opt.defaultValue.toString()
                is ToolOption.SliderOption -> opt.defaultValue.toString()
                is ToolOption.TextOption -> opt.defaultValue
            }
        }.orEmpty()
        _uiState.update {
            it.copy(
                textInput = "",
                selectedFiles = emptyList(),
                options = defaults,
                isRunning = false,
                progress = 0f,
                progressMessage = "",
                result = null,
                statusMessage = null
            )
        }
    }
}
