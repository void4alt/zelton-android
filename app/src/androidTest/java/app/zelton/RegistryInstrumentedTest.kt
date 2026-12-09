package app.zelton

import androidx.test.ext.junit.runners.AndroidJUnit4
import app.zelton.domain.ToolCategory
import app.zelton.domain.ToolRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RegistryInstrumentedTest {

    @Test
    fun registryHasUniqueIds() {
        val ids = ToolRegistry.all.map { it.id }
        assertEquals(ids.size, ids.distinct().size)
    }

    @Test
    fun everyToolBelongsToCategoryAndHasDescription() {
        ToolRegistry.all.forEach { spec ->
            assertTrue(spec.description.isNotBlank())
            assertTrue(ToolCategory.entries.contains(spec.category))
        }
    }

    @Test
    fun searchFindsToolsByKeyword() {
        assertTrue(ToolRegistry.search("pdf").isNotEmpty())
        assertTrue(ToolRegistry.search("json").any { it.id == "json-format" })
    }

    @Test
    fun popularIdsExist() {
        ToolRegistry.popularIds.forEach { id ->
            assertTrue(ToolRegistry.byId.containsKey(id))
        }
    }
}
