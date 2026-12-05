package com.zelton.app

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.zelton.core.io.SafFileHelper
import com.zelton.designsystem.theme.ZeltonTheme
import com.zelton.domain.model.ToolCategory
import com.zelton.domain.model.ToolDefinition
import com.zelton.domain.registry.ToolRegistry
import com.zelton.tools.audio.AudioDescriptors
import com.zelton.tools.data.DataDescriptors
import com.zelton.tools.developer.DevDescriptors
import com.zelton.tools.files.FileDescriptors
import com.zelton.tools.image.ImageDescriptors
import com.zelton.tools.pdf.PdfDescriptors
import com.zelton.tools.text.TextDescriptors
import com.zelton.tools.utilities.UtilityDescriptors
import com.zelton.tools.video.VideoDescriptors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ZeltonAppTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun allCategoriesHaveRegisteredDescriptors() {
        val allDescriptors: List<ToolDefinition> =
            ImageDescriptors.all +
                PdfDescriptors.all +
                DevDescriptors.all +
                TextDescriptors.all +
                DataDescriptors.all +
                AudioDescriptors.all +
                VideoDescriptors.all +
                UtilityDescriptors.all +
                FileDescriptors.all

        assertEquals(104, allDescriptors.size)
        val uniqueIds = allDescriptors.map { it.id }.toSet()
        assertEquals(104, uniqueIds.size)

        val registry = ToolRegistry(allDescriptors.toSet(), emptyMap())
        val counts = registry.countByCategory()
        ToolCategory.entries.forEach { cat ->
            assertTrue("Category $cat must have tools", (counts[cat] ?: 0) > 0)
        }
    }

    @Test
    fun zeltonThemeAndOnboardingRenderAndAdvance() {
        var completed = false
        composeRule.setContent {
            ZeltonTheme(darkTheme = true) {
                com.zelton.navigation.ZeltonNavHost(
                    showOnboarding = true,
                    onCompleteOnboarding = { completed = true },
                    appVersionName = "1.0.0"
                )
            }
        }
        composeRule.onNodeWithText("Local-First Utilities").assertIsDisplayed()
        composeRule.onNodeWithText("Next").performClick()
        composeRule.onNodeWithText("Universal File Import").assertIsDisplayed()
        composeRule.onNodeWithText("Skip").performClick()
        assertTrue(completed)
    }

    @Test
    fun safFileHelperFormatsBytesCorrectly() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val saf = SafFileHelper(ctx)
        assertTrue(saf.cacheUsageBytes() >= 0L)
        assertEquals("512 B", SafFileHelper.formatBytes(512))
        assertEquals("1.0 KB", SafFileHelper.formatBytes(1024))
    }
}
