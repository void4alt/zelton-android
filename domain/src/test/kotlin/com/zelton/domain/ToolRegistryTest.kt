package com.zelton.domain

import com.zelton.domain.model.ToolCategory
import com.zelton.domain.model.ToolDefinition
import com.zelton.domain.model.ToolExecutionRequest
import com.zelton.domain.model.ToolExecutionResult
import com.zelton.domain.model.ToolInputType
import com.zelton.domain.model.ToolOutputType
import com.zelton.domain.model.ToolSortOption
import com.zelton.domain.model.ZeltonTool
import com.zelton.domain.registry.ToolRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import javax.inject.Provider

class ToolRegistryTest {
    private var instantiatedCount = 0

    private val d1 = ToolDefinition(
        id = "json_fmt",
        name = "JSON Formatter",
        shortDescription = "Format and pretty-print JSON payloads",
        category = ToolCategory.DEVELOPER,
        tags = listOf("json", "pretty"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        popularRank = 2,
        addedOrder = 1,
        supportedExtensions = listOf("json")
    )
    private val d2 = ToolDefinition(
        id = "img_cmp",
        name = "Alpha Compressor",
        shortDescription = "Compress images locally",
        category = ToolCategory.IMAGE,
        tags = listOf("image", "compress"),
        inputType = ToolInputType.IMAGE,
        outputType = ToolOutputType.IMAGE,
        popularRank = 1,
        addedOrder = 5,
        supportedExtensions = listOf("jpg", "png")
    )
    private val d3 = ToolDefinition(
        id = "csv_json",
        name = "CSV to JSON",
        shortDescription = "Convert tabular CSV to JSON",
        category = ToolCategory.DATA,
        tags = listOf("csv", "table"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        popularRank = 3,
        addedOrder = 10,
        supportedExtensions = listOf("csv")
    )

    private fun dummyTool(def: ToolDefinition): ZeltonTool = object : ZeltonTool {
        override val definition = def
        override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit) =
            ToolExecutionResult.TextOutput("ok")
    }

    @Test
    fun lazyRegistryDoesNotInstantiateEnginesAtStartup() {
        val registry = ToolRegistry(
            descriptors = setOf(d1, d2),
            providers = mapOf(
                d1.id to Provider { instantiatedCount++; dummyTool(d1) },
                d2.id to Provider { instantiatedCount++; dummyTool(d2) }
            )
        )
        assertEquals(2, registry.count())
        assertEquals(0, instantiatedCount)
        assertEquals(d1, registry.getDescriptor(d1.id))
        assertNull(registry.getDescriptor("missing"))
        assertNull(registry.getTool("missing"))
        registry.getTool(d1.id)
        assertEquals(1, instantiatedCount)
    }

    @Test
    fun filterSortCountAndSuggestWorkAccurately() {
        val registry = ToolRegistry(setOf(d1, d2, d3), emptyMap())

        val counts = registry.countByCategory()
        assertEquals(ToolCategory.entries.size, counts.size)
        assertEquals(1, counts[ToolCategory.DEVELOPER])
        assertEquals(1, counts[ToolCategory.IMAGE])
        assertEquals(1, counts[ToolCategory.DATA])
        assertEquals(0, counts[ToolCategory.AUDIO])

        val popular = registry.filter(sort = ToolSortOption.POPULAR)
        assertEquals(listOf("img_cmp", "json_fmt", "csv_json"), popular.map { it.id })

        val alpha = registry.filter(sort = ToolSortOption.ALPHABETICAL)
        assertEquals("Alpha Compressor", alpha.first().name)

        val recentAdded = registry.filter(sort = ToolSortOption.RECENTLY_ADDED)
        assertEquals(listOf("csv_json", "img_cmp", "json_fmt"), recentAdded.map { it.id })

        val recentUsed = registry.filter(
            sort = ToolSortOption.RECENTLY_USED,
            recentOrder = listOf("csv_json", "json_fmt")
        )
        assertEquals(listOf("csv_json", "json_fmt", "img_cmp"), recentUsed.map { it.id })

        val byTag = registry.filter(query = "  PRETTY ")
        assertEquals(listOf("json_fmt"), byTag.map { it.id })

        val byDesc = registry.filter(query = "tabular")
        assertEquals(listOf("csv_json"), byDesc.map { it.id })

        val byCategoryAndFav = registry.filter(
            category = ToolCategory.DEVELOPER,
            favoritesOnly = true,
            favoriteIds = setOf("json_fmt", "img_cmp")
        )
        assertEquals(listOf("json_fmt"), byCategoryAndFav.map { it.id })

        val byExt = registry.suggestForInput(".PNG", "image/png")
        assertTrue(byExt.any { it.id == "img_cmp" })
        assertFalse(byExt.any { it.id == "json_fmt" })

        val byJsonMime = registry.suggestForInput(null, "application/json")
        assertTrue(byJsonMime.any { it.id == "json_fmt" && it.category == ToolCategory.DEVELOPER })
        assertTrue(byJsonMime.any { it.id == "csv_json" && it.category == ToolCategory.DATA })

        assertTrue(registry.suggestForInput("xyz", "application/octet-stream").isEmpty())
    }

    @Test
    fun executionRequestOptionHelpersHandleValidAndFallbackValues() {
        val req = ToolExecutionRequest(
            options = mapOf(
                "str" to "custom",
                "flagTrue" to "true",
                "flagInvalid" to "yes",
                "intFromFloat" to "72.0",
                "floatVal" to "1.5",
                "badNum" to "nan-ish"
            )
        )
        assertEquals("custom", req.optionString("str", "def"))
        assertEquals("def", req.optionString("missing", "def"))
        assertTrue(req.optionBoolean("flagTrue", false))
        assertFalse(req.optionBoolean("flagInvalid", false))
        assertEquals(72, req.optionInt("intFromFloat", 10))
        assertEquals(10, req.optionInt("badNum", 10))
        assertEquals(1.5f, req.optionFloat("floatVal", 0f), 0.001f)
        assertEquals(2.5f, req.optionFloat("badNum", 2.5f), 0.001f)
    }

    @Test
    fun getAllDescriptorsAndMimeSuggestionsWorkAcrossCategories() {
        val pdfDef = ToolDefinition(
            id = "pdf_merge",
            name = "Merge PDF",
            shortDescription = "Combine PDFs",
            category = ToolCategory.PDF,
            inputType = ToolInputType.MULTI_PDF,
            outputType = ToolOutputType.PDF,
            popularRank = 4,
            supportedExtensions = listOf("pdf")
        )
        val audioDef = ToolDefinition(
            id = "audio_trim",
            name = "Audio Trim",
            shortDescription = "Trim audio",
            category = ToolCategory.AUDIO,
            inputType = ToolInputType.AUDIO,
            outputType = ToolOutputType.AUDIO,
            popularRank = 5
        )
        val videoDef = ToolDefinition(
            id = "video_trim",
            name = "Video Trim",
            shortDescription = "Trim video",
            category = ToolCategory.VIDEO,
            inputType = ToolInputType.VIDEO,
            outputType = ToolOutputType.VIDEO,
            popularRank = 6
        )
        val textDef = ToolDefinition(
            id = "text_count",
            name = "Word Count",
            shortDescription = "Count words",
            category = ToolCategory.TEXT,
            inputType = ToolInputType.TEXT,
            outputType = ToolOutputType.STATS,
            popularRank = 7
        )

        val registry = ToolRegistry(
            descriptors = setOf(d1, d2, d3, pdfDef, audioDef, videoDef, textDef),
            providers = emptyMap()
        )
        assertEquals(
            listOf("img_cmp", "json_fmt", "csv_json", "pdf_merge", "audio_trim", "video_trim", "text_count"),
            registry.getAllDescriptors().map { it.id }
        )
        assertEquals(listOf("pdf_merge"), registry.suggestForInput(null, "application/pdf").map { it.id })
        assertEquals(listOf("audio_trim"), registry.suggestForInput(null, "audio/mpeg").map { it.id })
        assertEquals(listOf("video_trim"), registry.suggestForInput(null, "video/mp4").map { it.id })
        assertEquals(setOf("json_fmt", "text_count"), registry.suggestForInput(null, "text/plain").map { it.id }.toSet())
        assertEquals(listOf("json_fmt"), registry.filter(query = "developer").map { it.id })
    }
}
