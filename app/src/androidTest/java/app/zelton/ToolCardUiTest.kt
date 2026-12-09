package app.zelton

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.zelton.designsystem.ToolCard
import app.zelton.designsystem.ZeltonTheme
import app.zelton.domain.ToolRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ToolCardUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun toolCardShowsTitleAndCategory() {
        val spec = ToolRegistry.byId.getValue("image-compress")
        composeRule.setContent {
            ZeltonTheme {
                ToolCard(spec = spec, isFavorite = false, onClick = {}, onToggleFavorite = {})
            }
        }
        composeRule.onNodeWithText("Image Compressor").assertIsDisplayed()
        composeRule.onNodeWithText("IMAGES").assertIsDisplayed()
    }
}
