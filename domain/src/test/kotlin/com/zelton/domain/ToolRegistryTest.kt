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
import org.junit.Assert.assertTrue
import org.junit.Test
import javax.inject.Provider

class ToolRegistryTest {
    private var instantiatedCount = 0

    private val d1 = ToolDefinition(
        id = "json_fmt",
        name = "JSON Formatter",
        shortDescription = "Format JSON",
        category = ToolCategory.DEVELOPER,
        tags = listOf("json"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        popularRank = 2,
        addedOrder = 1,
        supportedExtensions = listOf("json")
    )
    private val d2 = ToolDefinition(
        id = "img_cmp",
        name = "Alpha Compressor",
        shortDescription = "Compress images",
        category = ToolCategory.IMAGE,
        tags = listOf("image", "compress"),
        inputType = ToolInputType.IMAGE,
        outputType = ToolOutputType.IMAGE,
        popularRank = 1,
        addedOrder = 5,
        supportedExtensions = listOf("jpg", "png")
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
        registry.getTool(d1.id)
        assertEquals(1, instantiatedCount)
    }

    @Test
    fun filterSortAndSuggestWorkAccurately() {
        val registry = ToolRegistry(setOf(d1, d2), emptyMap())
        val alpha = registry.filter(sort = ToolSortOption.ALPHABETICAL)
        assertEquals("Alpha Compressor", alpha.first().name)

        val favOnly = registry.filter(favoritesOnly = true, favoriteIds = setOf("json_fmt"))
        assertEquals(listOf("json_fmt"), favOnly.map { it.id })

        val byExt = registry.suggestForInput("png", "image/png")
        assertTrue(byExt.any { it.id == "img_cmp" })
        assertFalse(byExt.any { it.id == "json_fmt" })
    }
}
