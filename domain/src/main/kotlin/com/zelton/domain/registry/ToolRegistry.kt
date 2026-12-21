package com.zelton.domain.registry

import com.zelton.domain.model.ToolCategory
import com.zelton.domain.model.ToolDefinition
import com.zelton.domain.model.ToolSortOption
import com.zelton.domain.model.ZeltonTool
import javax.inject.Inject
import javax.inject.Provider
import javax.inject.Singleton

/**
 * Lazy-loading registry for Zelton tools.
 * Tool metadata descriptors are indexed separately from heavy processor instances,
 * instantiating a [ZeltonTool] only when its screen or execution is requested.
 */
@Singleton
class ToolRegistry @Inject constructor(
    private val descriptors: Set<@JvmSuppressWildcards ToolDefinition>,
    private val providers: Map<String, @JvmSuppressWildcards Provider<ZeltonTool>>
) {
    private val descriptorMap: Map<String, ToolDefinition> by lazy {
        descriptors.associateBy { it.id }
    }

    fun getAllDescriptors(): List<ToolDefinition> =
        descriptorMap.values.sortedWith(compareBy({ it.popularRank }, { it.name }))

    fun getDescriptor(toolId: String): ToolDefinition? = descriptorMap[toolId]

    fun getTool(toolId: String): ZeltonTool? = providers[toolId]?.get()

    fun count(): Int = descriptorMap.size

    fun countByCategory(): Map<ToolCategory, Int> =
        ToolCategory.entries.associateWith { cat ->
            descriptorMap.values.count { it.category == cat }
        }

    fun filter(
        query: String = "",
        category: ToolCategory? = null,
        sort: ToolSortOption = ToolSortOption.POPULAR,
        favoritesOnly: Boolean = false,
        favoriteIds: Set<String> = emptySet(),
        recentOrder: List<String> = emptyList()
    ): List<ToolDefinition> {
        val trimmed = query.trim().lowercase()
        val recentIndex = recentOrder.withIndex().associate { (idx, id) -> id to idx }

        val filtered = descriptorMap.values.asSequence()
            .filter { category == null || it.category == category }
            .filter { !favoritesOnly || it.id in favoriteIds }
            .filter { def ->
                if (trimmed.isEmpty()) true
                else def.name.lowercase().contains(trimmed) ||
                    def.shortDescription.lowercase().contains(trimmed) ||
                    def.category.displayName.lowercase().contains(trimmed) ||
                    def.tags.any { tag -> tag.lowercase().contains(trimmed) }
            }

        val comparator = when (sort) {
            ToolSortOption.POPULAR -> compareBy<ToolDefinition>({ it.popularRank }, { it.name })
            ToolSortOption.ALPHABETICAL -> compareBy<ToolDefinition> { it.name.lowercase() }
            ToolSortOption.RECENTLY_ADDED -> compareByDescending<ToolDefinition> { it.addedOrder }
                .thenBy { it.name }
            ToolSortOption.RECENTLY_USED -> compareBy<ToolDefinition>(
                { recentIndex[it.id] ?: Int.MAX_VALUE },
                { it.popularRank },
                { it.name }
            )
        }

        return filtered.sortedWith(comparator).toList()
    }

    fun getRelatedTools(toolId: String, limit: Int = 4): List<ToolDefinition> {
        val current = descriptorMap[toolId] ?: return emptyList()
        val explicit = current.relatedToolIds.mapNotNull { descriptorMap[it] }.filter { it.id != toolId }
        if (explicit.size >= limit) return explicit.take(limit)
        val sameCat = descriptorMap.values
            .filter { it.id != toolId && it.category == current.category && explicit.none { e -> e.id == it.id } }
            .sortedBy { it.popularRank }
        return (explicit + sameCat).take(limit)
    }

    fun suggestForInput(extension: String?, mimeType: String?): List<ToolDefinition> {
        val ext = extension?.trimStart('.')?.lowercase().orEmpty()
        val mime = mimeType?.lowercase().orEmpty()
        return descriptorMap.values.filter { def ->
            val extMatch = ext.isNotEmpty() && def.supportedExtensions.any { it.equals(ext, ignoreCase = true) }
            val mimeMatch = when {
                mime.startsWith("image/") -> def.category == ToolCategory.IMAGE ||
                    (def.category == ToolCategory.GPS && (mime.contains("jpeg") || mime.contains("jpg") || def.id == "gps_geotag_custom" || def.id == "gps_exif_viewer"))
                mime == "application/pdf" -> def.category == ToolCategory.PDF || def.id == "doc_pdf_to_docx"
                mime.contains("wordprocessingml") || ext == "docx" -> def.category == ToolCategory.DOCUMENTS
                mime.contains("spreadsheetml") || ext == "xlsx" || ext == "tsv" -> def.category == ToolCategory.DATA
                mime.contains("svg") || ext == "svg" -> def.id == "dev_svg_optimizer" || def.id == "dev_svg_to_png"
                mime.startsWith("audio/") -> def.category == ToolCategory.AUDIO
                mime.startsWith("video/") -> def.category == ToolCategory.VIDEO
                mime.contains("json") || mime.contains("csv") ->
                    def.category == ToolCategory.DATA || def.category == ToolCategory.DEVELOPER
                mime.startsWith("text/") ->
                    def.category == ToolCategory.TEXT || def.category == ToolCategory.DEVELOPER
                else -> false
            }
            extMatch || mimeMatch
        }.sortedBy { it.popularRank }
    }
}
