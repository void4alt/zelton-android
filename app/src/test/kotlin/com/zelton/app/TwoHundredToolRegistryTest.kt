package com.zelton.app

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.zelton.core.io.SafFileHelper
import com.zelton.domain.model.ToolCategory
import com.zelton.domain.model.ToolDefinition
import com.zelton.domain.registry.ToolRegistry
import com.zelton.tools.audio.AudioDescriptors
import com.zelton.tools.data.DataDescriptors
import com.zelton.tools.developer.DevDescriptors
import com.zelton.tools.documents.DocumentDescriptors
import com.zelton.tools.files.FileDescriptors
import com.zelton.tools.gps.GpsDescriptors
import com.zelton.tools.image.ImageDescriptors
import com.zelton.tools.pdf.PdfDescriptors
import com.zelton.tools.student.StudentDescriptors
import com.zelton.tools.text.TextDescriptors
import com.zelton.tools.utilities.UtilityDescriptors
import com.zelton.tools.video.VideoDescriptors
import dagger.hilt.internal.GeneratedComponentManagerHolder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import javax.inject.Provider
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class TwoHundredToolRegistryTest {

    @Test
    fun totalRegisteredToolsMustEqualExactly200AcrossAll12Categories() {
        val allDescriptors: List<ToolDefinition> =
            ImageDescriptors.all +
                PdfDescriptors.all +
                DocumentDescriptors.all +
                DevDescriptors.all +
                StudentDescriptors.all +
                TextDescriptors.all +
                DataDescriptors.all +
                AudioDescriptors.all +
                VideoDescriptors.all +
                GpsDescriptors.all +
                UtilityDescriptors.all +
                FileDescriptors.all

        assertEquals("Expected exact 200 tools total", 200, allDescriptors.size)
        assertEquals("All 200 tool IDs must be unique", 200, allDescriptors.map { it.id }.toSet().size)
        assertEquals("All 200 tool names must be unique", 200, allDescriptors.map { it.name }.toSet().size)

        val registry = ToolRegistry(allDescriptors.toSet(), emptyMap())
        assertEquals(200, registry.count())

        val counts = registry.countByCategory()
        assertEquals(12, ToolCategory.entries.size)
        ToolCategory.entries.forEach { cat ->
            assertTrue("Category $cat must not be empty", (counts[cat] ?: 0) > 0)
        }
        assertEquals(32, counts[ToolCategory.IMAGE])
        assertEquals(18, counts[ToolCategory.PDF])
        assertEquals(6, counts[ToolCategory.DOCUMENTS])
        assertEquals(39, counts[ToolCategory.DEVELOPER])
        assertEquals(25, counts[ToolCategory.STUDENT])
        assertEquals(13, counts[ToolCategory.TEXT])
        assertEquals(19, counts[ToolCategory.DATA])
        assertEquals(10, counts[ToolCategory.AUDIO])
        assertEquals(10, counts[ToolCategory.VIDEO])
        assertEquals(6, counts[ToolCategory.GPS])
        assertEquals(15, counts[ToolCategory.UTILITIES])
        assertEquals(7, counts[ToolCategory.FILES])

        // Check suggestions for newly added extensions
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val saf = SafFileHelper(ctx)
        assertEquals("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", SafFileHelper.inferMimeType("sheet.xlsx"))
        assertEquals("application/vnd.openxmlformats-officedocument.wordprocessingml.document", SafFileHelper.inferMimeType("doc.docx"))
        assertTrue(registry.suggestForInput("xlsx", null).any { it.id == "data_excel_to_json" })
        assertTrue(registry.suggestForInput("docx", null).any { it.id == "doc_docx_to_pdf" })
        assertTrue(registry.suggestForInput("svg", "image/svg+xml").any { it.id == "dev_svg_to_png" })
        assertTrue(registry.getRelatedTools("gps_geotag_live").isNotEmpty())
        assertTrue(saf.cacheUsageBytes() >= 0L)
    }

    @Test
    @Suppress("UNCHECKED_CAST")
    fun realHiltSingletonComponentBindsAll200DescriptorsAndToolProviders() {
        val app = ApplicationProvider.getApplicationContext<ZeltonApplication>()
        val component = (app as GeneratedComponentManagerHolder).generatedComponent()
        val regProvider = component.javaClass.getDeclaredField("toolRegistryProvider")
            .apply { isAccessible = true }
            .get(component) as Provider<ToolRegistry>
        val hiltRegistry = regProvider.get()
        assertEquals("Hilt ToolRegistry must contain exactly 200 tools", 200, hiltRegistry.count())
        val descriptors = hiltRegistry.getAllDescriptors()
        assertEquals(200, descriptors.size)
        descriptors.forEach { def ->
            val tool = hiltRegistry.getTool(def.id)
            assertNotNull("Hilt provider missing for ${def.id}", tool)
            assertEquals(def.id, tool!!.definition.id)
        }
    }
}
