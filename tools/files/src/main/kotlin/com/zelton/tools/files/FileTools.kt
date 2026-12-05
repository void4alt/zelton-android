package com.zelton.tools.files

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
import dagger.multibindings.IntoMap
import dagger.multibindings.IntoSet
import dagger.multibindings.StringKey
import java.io.File
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.inject.Inject

object FileDescriptors {
    val zipTool = ToolDefinition(
        id = "files_zip",
        name = "ZIP Creator & Extractor",
        shortDescription = "Bundle multiple files into a ZIP archive or extract an existing ZIP",
        category = ToolCategory.FILES,
        tags = listOf("zip", "archive", "compress", "extract"),
        inputType = ToolInputType.FILE,
        outputType = ToolOutputType.FILE,
        popularRank = 7,
        supportedExtensions = listOf("zip"),
        options = listOf(
            ToolOption.SelectOption("mode", "Action", listOf("Create ZIP", "Extract ZIP"), "Create ZIP")
        ),
        actionLabel = "Run ZIP Tool"
    )

    val inspector = ToolDefinition(
        id = "files_inspector",
        name = "File Inspector & Checksum",
        shortDescription = "Inspect file MIME, extension, byte size, MD5 and SHA-256 checksums",
        category = ToolCategory.FILES,
        tags = listOf("file", "hash", "sha256", "md5", "inspect"),
        inputType = ToolInputType.FILE,
        outputType = ToolOutputType.TEXT,
        popularRank = 19,
        actionLabel = "Inspect File"
    )

    val all = listOf(zipTool, inspector)
}

class ZipArchiveTool @Inject constructor(private val saf: SafFileHelper) : ZeltonTool {
    override val definition = FileDescriptors.zipTool
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        if (request.inputUris.isEmpty()) return ToolExecutionResult.Error("Select one or more files")
        val mode = request.optionString("mode", "Create ZIP")
        return if (mode == "Extract ZIP") {
            val uri = request.inputUris.first()
            val extracted = mutableListOf<GeneratedFile>()
            saf.openInputStream(uri)?.use { stream ->
                ZipInputStream(stream).use { zis ->
                    var entry = zis.nextEntry
                    while (entry != null) {
                        if (!entry.isDirectory) {
                            // Guard against zip slip traversal
                            val safeName = File(entry.name).name.ifBlank { "entry_${extracted.size}" }
                            val out = saf.createOutputFile(safeName)
                            out.outputStream().use { fos -> zis.copyTo(fos) }
                            extracted.add(GeneratedFile(out.absolutePath, out.name, "application/octet-stream", out.length()))
                        }
                        zis.closeEntry()
                        entry = zis.nextEntry
                    }
                }
            } ?: return ToolExecutionResult.Error("Cannot open ZIP file")
            if (extracted.isEmpty()) ToolExecutionResult.Error("ZIP archive contained no files")
            else ToolExecutionResult.FileOutput(extracted, stats = listOf(StatItem("Extracted", extracted.size.toString())), message = "Extracted ${extracted.size} file(s)")
        } else {
            val outZip = saf.createOutputFile("zelton_archive.zip")
            val usedNames = HashSet<String>()
            ZipOutputStream(outZip.outputStream()).use { zos ->
                request.inputUris.forEachIndexed { idx, uri ->
                    val meta = saf.inspectUri(uri)
                    var entryName = meta.displayName
                    if (!usedNames.add(entryName)) {
                        entryName = "${idx + 1}_$entryName"
                    }
                    zos.putNextEntry(ZipEntry(entryName))
                    saf.openInputStream(uri)?.use { it.copyTo(zos) }
                    zos.closeEntry()
                }
            }
            ToolExecutionResult.FileOutput(
                files = listOf(GeneratedFile(outZip.absolutePath, outZip.name, "application/zip", outZip.length())),
                stats = listOf(StatItem("Files", request.inputUris.size.toString()), StatItem("Archive Size", SafFileHelper.formatBytes(outZip.length()))),
                message = "Created ZIP with ${request.inputUris.size} file(s)"
            )
        }
    }
}

class FileInspectorTool @Inject constructor(private val saf: SafFileHelper) : ZeltonTool {
    override val definition = FileDescriptors.inspector
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val uri = request.inputUris.firstOrNull() ?: return ToolExecutionResult.Error("Select a file to inspect")
        val meta = saf.inspectUri(uri)
        val md5 = MessageDigest.getInstance("MD5")
        val sha256 = MessageDigest.getInstance("SHA-256")
        var countedBytes = 0L
        saf.openInputStream(uri)?.use { stream ->
            val buf = ByteArray(8192)
            while (true) {
                val read = stream.read(buf)
                if (read <= 0) break
                countedBytes += read
                md5.update(buf, 0, read)
                sha256.update(buf, 0, read)
            }
        } ?: return ToolExecutionResult.Error("Cannot read selected file")
        val md5Hex = md5.digest().joinToString("") { "%02x".format(it) }
        val shaHex = sha256.digest().joinToString("") { "%02x".format(it) }
        val report = buildString {
            appendLine("Name: ${meta.displayName}")
            appendLine("Extension: ${meta.extension.ifBlank { "-" }}")
            appendLine("MIME: ${meta.mimeType}")
            appendLine("Size: ${SafFileHelper.formatBytes(countedBytes)} ($countedBytes bytes)")
            appendLine("MD5: $md5Hex")
            append("SHA-256: $shaHex")
        }
        return ToolExecutionResult.TextOutput(
            text = report,
            stats = listOf(StatItem("Size", SafFileHelper.formatBytes(countedBytes)), StatItem("MIME", meta.mimeType))
        )
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class FileToolsBindModule {
    @Binds @IntoMap @StringKey("files_zip") abstract fun b1(t: ZipArchiveTool): ZeltonTool
    @Binds @IntoMap @StringKey("files_inspector") abstract fun b2(t: FileInspectorTool): ZeltonTool
}

@Module
@InstallIn(SingletonComponent::class)
object FileDescriptorsModule {
    @Provides @IntoSet fun d1(): ToolDefinition = FileDescriptors.zipTool
    @Provides @IntoSet fun d2(): ToolDefinition = FileDescriptors.inspector
}
